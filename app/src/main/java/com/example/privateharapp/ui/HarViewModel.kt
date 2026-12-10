package com.example.privateharapp.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.privateharapp.data.ActivityType
import com.example.privateharapp.data.ClassificationResult
import com.example.privateharapp.data.HarClassifier
import com.example.privateharapp.data.SensorDataManager
import com.example.privateharapp.data.SensorSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.ArrayDeque

data class HarUiState(
    val isRunning: Boolean = false,
    val isModelLoaded: Boolean = false,
    val bufferProgress: Float = 0f, // 0.0 to 1.0
    val currentActivity: ActivityType = ActivityType.STANDING,
    val confidence: Float = 0f, // 0 to 100%
    val activityConfidences: List<Pair<ActivityType, Float>> = ActivityType.entries.map { it to 0f },
    val latestSensorSnapshot: SensorSnapshot = SensorSnapshot(0f, 0f, 1f, 0f, 0f, 0f),
    val inferenceTimeMs: Long = 0L,
    val totalInferences: Int = 0,
    val statusMessage: String = "Ready to start detection",
    // Local session tracking: seconds spent in each of the 7 activities
    val activitySeconds: Map<ActivityType, Float> = ActivityType.entries.associateWith { 0f },
    // Privacy-safe model sync animation and dialog states
    val isSyncingModel: Boolean = false,
    val showSyncCompleteDialog: Boolean = false
) {
    // Backward compatibility aliases
    val isSimulatingFederatedSync: Boolean get() = isSyncingModel
    val showFederatedDialog: Boolean get() = showSyncCompleteDialog
}

class HarViewModel(application: Application) : AndroidViewModel(application) {

    private val classifier = HarClassifier(application)
    private val sensorManager = SensorDataManager(application)

    private val _uiState = MutableStateFlow(
        HarUiState(
            isModelLoaded = classifier.isInitialized
        )
    )
    val uiState: StateFlow<HarUiState> = _uiState.asStateFlow()

    private var inferenceJob: Job? = null
    private var collectorJob: Job? = null

    // Window probability queue for smoothing predictions (last 3 inference windows)
    private val recentProbabilities = ArrayDeque<FloatArray>(3)
    private val activityDurations = ActivityType.entries.associateWith { 0f }.toMutableMap()

    init {
        // Observe buffer progress & real-time sensor snapshot
        collectorJob = viewModelScope.launch {
            launch {
                sensorManager.bufferFillRatio.collect { progress ->
                    _uiState.value = _uiState.value.copy(
                        bufferProgress = progress,
                        statusMessage = if (_uiState.value.isRunning) {
                            if (progress < 1.0f) {
                                "Buffering window: ${(progress * 128).toInt()} / 128 samples..."
                            } else {
                                "Calibrated active detection (smoothed across 3 windows)"
                            }
                        } else {
                            "Ready to start detection"
                        }
                    )
                }
            }

            launch {
                sensorManager.latestSnapshot.collect { snapshot ->
                    _uiState.value = _uiState.value.copy(
                        latestSensorSnapshot = snapshot
                    )
                }
            }
        }
    }

    fun toggleDetection() {
        if (_uiState.value.isRunning) {
            stopDetection()
        } else {
            startDetection()
        }
    }

    fun startDetection() {
        if (_uiState.value.isRunning) return

        recentProbabilities.clear()
        sensorManager.start()
        _uiState.value = _uiState.value.copy(
            isRunning = true,
            statusMessage = "Collecting 50 Hz sensor stream..."
        )

        // Run inference every 0.5 seconds once 128 readings are collected
        inferenceJob = viewModelScope.launch(Dispatchers.Default) {
            var inferenceCount = _uiState.value.totalInferences
            val numClasses = ActivityType.entries.size

            while (isActive && sensorManager.isRunning) {
                if (sensorManager.isWindowReady()) {
                    val windowTensor = sensorManager.extractTensorWindow()
                    if (windowTensor != null) {
                        val result: ClassificationResult? = classifier.classify(windowTensor)
                        if (result != null) {
                            inferenceCount++

                            // Smooth predictions by averaging calibrated probability vectors of last 3 windows
                            if (recentProbabilities.size >= 3) {
                                recentProbabilities.removeFirst()
                            }
                            recentProbabilities.addLast(result.probabilities)

                            val smoothedProbabilities = FloatArray(numClasses)
                            for (probs in recentProbabilities) {
                                for (i in 0 until numClasses) {
                                    if (i < probs.size) {
                                        smoothedProbabilities[i] += probs[i]
                                    }
                                }
                            }
                            val numWindows = recentProbabilities.size.toFloat()
                            for (i in 0 until numClasses) {
                                smoothedProbabilities[i] /= numWindows
                            }

                            // Choose top activity from smoothed probability vector
                            var bestIndex = 0
                            var highestSmoothedProb = smoothedProbabilities[0]
                            for (i in 1 until numClasses) {
                                if (smoothedProbabilities[i] > highestSmoothedProb) {
                                    highestSmoothedProb = smoothedProbabilities[i]
                                    bestIndex = i
                                }
                            }

                            val topActivity = ActivityType.fromId(bestIndex)
                            val topConfidence = highestSmoothedProb * 100f

                            val confidencesList = ActivityType.entries.map { activity ->
                                val prob = if (activity.id < smoothedProbabilities.size) {
                                    smoothedProbabilities[activity.id] * 100f
                                } else 0f
                                activity to prob
                            }

                            // Track seconds spent in each activity (each inference interval is 0.5s)
                            val currentSeconds = activityDurations[topActivity] ?: 0f
                            activityDurations[topActivity] = currentSeconds + 0.5f

                            _uiState.value = _uiState.value.copy(
                                currentActivity = topActivity,
                                confidence = topConfidence,
                                activityConfidences = confidencesList,
                                activitySeconds = activityDurations.toMap(),
                                inferenceTimeMs = result.inferenceTimeMs,
                                totalInferences = inferenceCount,
                                statusMessage = "Inference active (3-window smoothed, ${result.inferenceTimeMs} ms)"
                            )
                        }
                    }
                }
                delay(500L) // Inference every 0.5 seconds
            }
        }
    }

    fun stopDetection() {
        inferenceJob?.cancel()
        inferenceJob = null

        sensorManager.stop()
        recentProbabilities.clear()
        _uiState.value = _uiState.value.copy(
            isRunning = false,
            statusMessage = "Detection paused"
        )
    }

    /**
     * Reset local activity summary seconds
     */
    fun resetActivitySummary() {
        ActivityType.entries.forEach { activity ->
            activityDurations[activity] = 0f
        }
        _uiState.value = _uiState.value.copy(
            activitySeconds = ActivityType.entries.associateWith { 0f }
        )
    }

    /**
     * Requirement 3: Clean, privacy-safe model sync animation
     */
    fun syncModelImprovements() {
        if (_uiState.value.isSyncingModel) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncingModel = true)
            delay(1500L) // Brief 1.5-second privacy-safe update animation
            _uiState.value = _uiState.value.copy(
                isSyncingModel = false,
                showSyncCompleteDialog = true
            )
        }
    }

    fun dismissSyncDialog() {
        _uiState.value = _uiState.value.copy(showSyncCompleteDialog = false)
    }

    // Aliases
    fun simulateFederatedSync() = syncModelImprovements()
    fun dismissFederatedDialog() = dismissSyncDialog()

    override fun onCleared() {
        super.onCleared()
        stopDetection()
        collectorJob?.cancel()
        classifier.close()
    }
}
