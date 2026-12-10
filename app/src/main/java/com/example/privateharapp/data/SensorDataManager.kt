package com.example.privateharapp.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.ArrayDeque

data class SensorSnapshot(
    val accX: Float, // in g
    val accY: Float, // in g
    val accZ: Float, // in g
    val gyroX: Float, // in rad/s
    val gyroY: Float, // in rad/s
    val gyroZ: Float  // in rad/s
)

class SensorDataManager(private val context: Context) : SensorEventListener {

    companion object {
        private const val TAG = "SensorDataManager"
        private const val GRAVITY_STANDARD = 9.81f
        const val SAMPLING_RATE_HZ = 50
        const val SAMPLING_INTERVAL_MS = 20L // 50 Hz -> 20 ms
        const val SAMPLING_PERIOD_US = 20_000 // 20,000 microseconds
        const val WINDOW_SIZE = 128
        const val CHANNEL_COUNT = 6
    }

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var sensorThread: HandlerThread? = null
    private var sensorHandler: Handler? = null

    // Latest raw sensor values (thread-safe through volatile / locks)
    @Volatile private var latestAccX = 0f
    @Volatile private var latestAccY = 0f
    @Volatile private var latestAccZ = 9.81f

    @Volatile private var latestGyroX = 0f
    @Volatile private var latestGyroY = 0f
    @Volatile private var latestGyroZ = 0f

    @Volatile private var hasReceivedAcc = false
    @Volatile private var hasReceivedGyro = false

    // Sliding window of 128 samples: each sample is a 6-element array [acc_x, acc_y, acc_z, gyro_x, gyro_y, gyro_z]
    private val windowLock = Any()
    private val slidingWindow = ArrayDeque<FloatArray>(WINDOW_SIZE)

    private val _latestSnapshot = MutableStateFlow(SensorSnapshot(0f, 0f, 1f, 0f, 0f, 0f))
    val latestSnapshot: StateFlow<SensorSnapshot> = _latestSnapshot.asStateFlow()

    private val _bufferFillRatio = MutableStateFlow(0f)
    val bufferFillRatio: StateFlow<Float> = _bufferFillRatio.asStateFlow()

    private var samplingJob: Job? = null
    private val samplingScope = CoroutineScope(Dispatchers.Default)

    @Volatile var isRunning: Boolean = false
        private set

    fun start() {
        if (isRunning) return
        isRunning = true

        // Reset buffer
        synchronized(windowLock) {
            slidingWindow.clear()
        }
        _bufferFillRatio.value = 0f

        // Start dedicated handler thread for sensor events
        sensorThread = HandlerThread("SensorListenerThread").apply {
            start()
            sensorHandler = Handler(looper)
        }

        accelerometer?.let {
            sensorManager?.registerListener(this, it, SAMPLING_PERIOD_US, sensorHandler)
        }
        gyroscope?.let {
            sensorManager?.registerListener(this, it, SAMPLING_PERIOD_US, sensorHandler)
        }

        // Periodic 50 Hz sampler: pulls atomic snapshot every 20ms to guarantee exactly 50 Hz alignment
        samplingJob = samplingScope.launch {
            var simStep = 0f
            while (isActive && isRunning) {
                val accX: Float
                val accY: Float
                val accZ: Float
                val gyroX: Float
                val gyroY: Float
                val gyroZ: Float

                if (accelerometer == null && gyroscope == null) {
                    // Graceful emulator fallback when hardware sensors are missing
                    simStep += 0.1f
                    accX = (kotlin.math.sin(simStep.toDouble()) * 0.15f).toFloat()
                    accY = (kotlin.math.cos(simStep.toDouble()) * 0.15f).toFloat()
                    accZ = 1.0f + (kotlin.math.sin(simStep * 2.0).toFloat() * 0.1f)
                    gyroX = (kotlin.math.cos(simStep * 0.5).toFloat() * 0.05f)
                    gyroY = (kotlin.math.sin(simStep * 0.5).toFloat() * 0.05f)
                    gyroZ = (kotlin.math.sin(simStep.toDouble()).toFloat() * 0.02f)
                } else {
                    // Convert accelerometer m/s^2 to g by dividing by 9.81
                    accX = latestAccX / GRAVITY_STANDARD
                    accY = latestAccY / GRAVITY_STANDARD
                    accZ = latestAccZ / GRAVITY_STANDARD
                    gyroX = latestGyroX
                    gyroY = latestGyroY
                    gyroZ = latestGyroZ
                }

                val sample = floatArrayOf(accX, accY, accZ, gyroX, gyroY, gyroZ)
                _latestSnapshot.value = SensorSnapshot(accX, accY, accZ, gyroX, gyroY, gyroZ)

                var currentCount = 0
                synchronized(windowLock) {
                    if (slidingWindow.size >= WINDOW_SIZE) {
                        slidingWindow.removeFirst()
                    }
                    slidingWindow.addLast(sample)
                    currentCount = slidingWindow.size
                }
                _bufferFillRatio.value = currentCount / WINDOW_SIZE.toFloat()

                delay(SAMPLING_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        if (!isRunning) return
        isRunning = false

        samplingJob?.cancel()
        samplingJob = null

        sensorManager?.unregisterListener(this)
        sensorThread?.quitSafely()
        sensorThread = null
        sensorHandler = null
    }

    /**
     * Checks if a full window of 128 samples is collected.
     */
    fun isWindowReady(): Boolean {
        synchronized(windowLock) {
            return slidingWindow.size >= WINDOW_SIZE
        }
    }

    /**
     * Extracts a snapshot of the current 128-sample window formatted for ONNX Runtime.
     * Tensor input shape is [1, 6, 128].
     * Channel order: [acc_x, acc_y, acc_z, gyro_x, gyro_y, gyro_z]
     * Flattened layout: Channel 0 (128 values), Channel 1 (128 values)... Channel 5 (128 values).
     */
    fun extractTensorWindow(): FloatArray? {
        synchronized(windowLock) {
            if (slidingWindow.size < WINDOW_SIZE) return null

            val tensorBuffer = FloatArray(CHANNEL_COUNT * WINDOW_SIZE)
            val windowList = slidingWindow.toList() // 128 samples, each size 6

            for (channel in 0 until CHANNEL_COUNT) {
                val channelOffset = channel * WINDOW_SIZE
                for (timeStep in 0 until WINDOW_SIZE) {
                    tensorBuffer[channelOffset + timeStep] = windowList[timeStep][channel]
                }
            }

            return tensorBuffer
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                latestAccX = event.values[0]
                latestAccY = event.values[1]
                latestAccZ = event.values[2]
                hasReceivedAcc = true
            }
            Sensor.TYPE_GYROSCOPE -> {
                latestGyroX = event.values[0]
                latestGyroY = event.values[1]
                latestGyroZ = event.values[2]
                hasReceivedGyro = true
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No-op
    }
}
