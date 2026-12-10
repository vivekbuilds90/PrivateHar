package com.example.privateharapp

import com.example.privateharapp.data.ActivityType
import com.example.privateharapp.data.ClassificationResult
import com.example.privateharapp.data.HarClassifier
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class TestScenario(
    val name: String,
    val description: String,
    val expected: ActivityType,
    val generator: () -> FloatArray
)

class HarClassifierTest {

    private lateinit var classifier: HarClassifier

    @Before
    fun setUp() {
        classifier = HarClassifier()
    }

    @After
    fun tearDown() {
        classifier.close()
    }

    private fun buildSensorWindow(
        accX: FloatArray,
        accY: FloatArray,
        accZ: FloatArray,
        gyroX: FloatArray,
        gyroY: FloatArray,
        gyroZ: FloatArray
    ): FloatArray {
        val window = FloatArray(6 * 128)
        System.arraycopy(accX, 0, window, 0 * 128, 128)
        System.arraycopy(accY, 0, window, 1 * 128, 128)
        System.arraycopy(accZ, 0, window, 2 * 128, 128)
        System.arraycopy(gyroX, 0, window, 3 * 128, 128)
        System.arraycopy(gyroY, 0, window, 4 * 128, 128)
        System.arraycopy(gyroZ, 0, window, 5 * 128, 128)
        return window
    }

    @Test
    fun testScenario1_Standing_UprightVerticalLowMovement() {
        // Scenario 1: Standing (phone held upright/vertical, low movement)
        val ax = FloatArray(128)
        val ay = FloatArray(128)
        val az = FloatArray(128)
        val gx = FloatArray(128)
        val gy = FloatArray(128)
        val gz = FloatArray(128)

        for (t in 0 until 128) {
            val time = t * 0.02
            ax[t] = (0.02 * sin(time * 2.0)).toFloat()
            ay[t] = (-0.98 + 0.02 * cos(time * 1.5)).toFloat() // Upright gravity aligned with Y
            az[t] = (0.06 * sin(time * 1.8)).toFloat()
            gx[t] = (0.005 * cos(time)).toFloat()
            gy[t] = (0.005 * sin(time)).toFloat()
            gz[t] = (0.002 * cos(time)).toFloat()
        }

        val window = buildSensorWindow(ax, ay, az, gx, gy, gz)
        val result = classifier.classify(window)

        assertNotNull("Classification result should not be null", result)
        println("Scenario 1 [Standing]: Predicted = ${result!!.topActivity.label} (Confidence: ${"%.1f".format(result.topConfidence)}%)")
        assertEquals(ActivityType.STANDING, result.topActivity)
    }

    @Test
    fun testScenario2_Sitting_AngledAt45DegreesLowMovement() {
        // Scenario 2: Sitting (phone angled at 45 degrees on a lap/desk, low movement)
        val ax = FloatArray(128)
        val ay = FloatArray(128)
        val az = FloatArray(128)
        val gx = FloatArray(128)
        val gy = FloatArray(128)
        val gz = FloatArray(128)

        for (t in 0 until 128) {
            val time = t * 0.02
            // 45 degrees angle: gravity split between Y and Z
            ax[t] = (0.02 * sin(time * 1.5)).toFloat()
            ay[t] = (-0.707 + 0.015 * cos(time * 1.2)).toFloat()
            az[t] = (0.707 + 0.015 * sin(time * 1.2)).toFloat()
            gx[t] = (0.004 * sin(time)).toFloat()
            gy[t] = (0.004 * cos(time)).toFloat()
            gz[t] = (0.002 * sin(time)).toFloat()
        }

        val window = buildSensorWindow(ax, ay, az, gx, gy, gz)
        val result = classifier.classify(window)

        assertNotNull("Classification result should not be null", result)
        println("Scenario 2 [Sitting]: Predicted = ${result!!.topActivity.label} (Confidence: ${"%.1f".format(result.topConfidence)}%)")
        assertEquals(ActivityType.SITTING, result.topActivity)
    }

    @Test
    fun testScenario3_LyingDown_PhoneCompletelyFlatZeroMovement() {
        // Scenario 3: Lying Down (phone completely flat, zero movement)
        val ax = FloatArray(128)
        val ay = FloatArray(128)
        val az = FloatArray(128)
        val gx = FloatArray(128)
        val gy = FloatArray(128)
        val gz = FloatArray(128)

        for (t in 0 until 128) {
            ax[t] = 0.0f
            ay[t] = 0.0f
            az[t] = 0.99f // Flat on surface: pure Z gravity
            gx[t] = 0.0f
            gy[t] = 0.0f
            gz[t] = 0.0f
        }

        val window = buildSensorWindow(ax, ay, az, gx, gy, gz)
        val result = classifier.classify(window)

        assertNotNull("Classification result should not be null", result)
        println("Scenario 3 [Lying Down]: Predicted = ${result!!.topActivity.label} (Confidence: ${"%.1f".format(result.topConfidence)}%)")
        assertEquals(ActivityType.LYING_DOWN, result.topActivity)
    }

    @Test
    fun testScenario4_Walking_ModerateRhythmicStepMotion() {
        // Scenario 4: Walking (moderate rhythmic step motion at ~1.8 Hz)
        val ax = FloatArray(128)
        val ay = FloatArray(128)
        val az = FloatArray(128)
        val gx = FloatArray(128)
        val gy = FloatArray(128)
        val gz = FloatArray(128)

        for (t in 0 until 128) {
            val time = t * 0.02
            val phase = 2.0 * PI * 1.8 * time
            ax[t] = (0.12 * sin(phase * 0.5)).toFloat()
            ay[t] = (-0.75 + 0.35 * sin(phase)).toFloat()
            az[t] = (0.35 + 0.25 * cos(phase)).toFloat()
            gx[t] = (0.45 * sin(phase)).toFloat()
            gy[t] = (0.35 * cos(phase)).toFloat()
            gz[t] = (0.15 * sin(phase * 0.5)).toFloat()
        }

        val window = buildSensorWindow(ax, ay, az, gx, gy, gz)
        val result = classifier.classify(window)

        assertNotNull("Classification result should not be null", result)
        println("Scenario 4 [Walking]: Predicted = ${result!!.topActivity.label} (Confidence: ${"%.1f".format(result.topConfidence)}%)")
        assertEquals(ActivityType.WALKING, result.topActivity)
    }

    @Test
    fun testScenario5_Running_HighImpactRapidStepCadence() {
        // Scenario 5: Running (high-impact rapid step cadence at ~2.8 Hz)
        val ax = FloatArray(128)
        val ay = FloatArray(128)
        val az = FloatArray(128)
        val gx = FloatArray(128)
        val gy = FloatArray(128)
        val gz = FloatArray(128)

        for (t in 0 until 128) {
            val time = t * 0.02
            val phase = 2.0 * PI * 2.8 * time
            ax[t] = (0.30 * sin(phase * 0.5)).toFloat()
            ay[t] = (-0.70 + 0.95 * sin(phase) + 0.35 * sin(phase * 2.0)).toFloat()
            az[t] = (0.30 + 0.80 * cos(phase)).toFloat()
            gx[t] = (1.40 * sin(phase)).toFloat()
            gy[t] = (0.95 * cos(phase)).toFloat()
            gz[t] = (0.50 * sin(phase * 0.5)).toFloat()
        }

        val window = buildSensorWindow(ax, ay, az, gx, gy, gz)
        val result = classifier.classify(window)

        assertNotNull("Classification result should not be null", result)
        println("Scenario 5 [Running]: Predicted = ${result!!.topActivity.label} (Confidence: ${"%.1f".format(result.topConfidence)}%)")
        assertEquals(ActivityType.RUNNING, result.topActivity)
    }

    @Test
    fun testAllFiveScenariosSummary() {
        println("=========================================================================================")
        println("               HUMAN ACTIVITY RECOGNITION 5-SCENARIO VERIFICATION TEST                   ")
        println("=========================================================================================")

        val scenarios = listOf(
            TestScenario("1. Standing", "Phone held upright/vertical, low movement", ActivityType.STANDING) {
                val ax = FloatArray(128); val ay = FloatArray(128); val az = FloatArray(128)
                val gx = FloatArray(128); val gy = FloatArray(128); val gz = FloatArray(128)
                for (t in 0 until 128) {
                    val time = t * 0.02
                    ax[t] = (0.02 * sin(time * 2.0)).toFloat()
                    ay[t] = (-0.98 + 0.02 * cos(time * 1.5)).toFloat()
                    az[t] = (0.06 * sin(time * 1.8)).toFloat()
                    gx[t] = (0.005 * cos(time)).toFloat()
                    gy[t] = (0.005 * sin(time)).toFloat()
                    gz[t] = (0.002 * cos(time)).toFloat()
                }
                buildSensorWindow(ax, ay, az, gx, gy, gz)
            },
            TestScenario("2. Sitting", "Phone angled at 45 deg on lap/desk, low movement", ActivityType.SITTING) {
                val ax = FloatArray(128); val ay = FloatArray(128); val az = FloatArray(128)
                val gx = FloatArray(128); val gy = FloatArray(128); val gz = FloatArray(128)
                for (t in 0 until 128) {
                    val time = t * 0.02
                    ax[t] = (0.02 * sin(time * 1.5)).toFloat()
                    ay[t] = (-0.707 + 0.015 * cos(time * 1.2)).toFloat()
                    az[t] = (0.707 + 0.015 * sin(time * 1.2)).toFloat()
                    gx[t] = (0.004 * sin(time)).toFloat()
                    gy[t] = (0.004 * cos(time)).toFloat()
                    gz[t] = (0.002 * sin(time)).toFloat()
                }
                buildSensorWindow(ax, ay, az, gx, gy, gz)
            },
            TestScenario("3. Lying Down", "Phone completely flat, zero movement", ActivityType.LYING_DOWN) {
                val ax = FloatArray(128); val ay = FloatArray(128); val az = FloatArray(128)
                val gx = FloatArray(128); val gy = FloatArray(128); val gz = FloatArray(128)
                for (t in 0 until 128) {
                    ax[t] = 0.0f; ay[t] = 0.0f; az[t] = 0.99f
                    gx[t] = 0.0f; gy[t] = 0.0f; gz[t] = 0.0f
                }
                buildSensorWindow(ax, ay, az, gx, gy, gz)
            },
            TestScenario("4. Walking", "Moderate rhythmic step motion (~1.8 Hz cadence)", ActivityType.WALKING) {
                val ax = FloatArray(128); val ay = FloatArray(128); val az = FloatArray(128)
                val gx = FloatArray(128); val gy = FloatArray(128); val gz = FloatArray(128)
                for (t in 0 until 128) {
                    val time = t * 0.02
                    val phase = 2.0 * PI * 1.8 * time
                    ax[t] = (0.12 * sin(phase * 0.5)).toFloat()
                    ay[t] = (-0.75 + 0.35 * sin(phase)).toFloat()
                    az[t] = (0.35 + 0.25 * cos(phase)).toFloat()
                    gx[t] = (0.45 * sin(phase)).toFloat()
                    gy[t] = (0.35 * cos(phase)).toFloat()
                    gz[t] = (0.15 * sin(phase * 0.5)).toFloat()
                }
                buildSensorWindow(ax, ay, az, gx, gy, gz)
            },
            TestScenario("5. Running", "High-impact rapid step cadence (~2.8 Hz cadence)", ActivityType.RUNNING) {
                val ax = FloatArray(128); val ay = FloatArray(128); val az = FloatArray(128)
                val gx = FloatArray(128); val gy = FloatArray(128); val gz = FloatArray(128)
                for (t in 0 until 128) {
                    val time = t * 0.02
                    val phase = 2.0 * PI * 2.8 * time
                    ax[t] = (0.30 * sin(phase * 0.5)).toFloat()
                    ay[t] = (-0.70 + 0.95 * sin(phase) + 0.35 * sin(phase * 2.0)).toFloat()
                    az[t] = (0.30 + 0.80 * cos(phase)).toFloat()
                    gx[t] = (1.40 * sin(phase)).toFloat()
                    gy[t] = (0.95 * cos(phase)).toFloat()
                    gz[t] = (0.50 * sin(phase * 0.5)).toFloat()
                }
                buildSensorWindow(ax, ay, az, gx, gy, gz)
            }
        )

        for (scenario in scenarios) {
            val window = scenario.generator()
            val result = classifier.classify(window)
            assertNotNull(result)
            val pass = result!!.topActivity == scenario.expected
            println(String.format("%-15s | Expected: %-12s | Predicted: %-12s | Conf: %5.1f%% | Status: %s",
                scenario.name, scenario.expected.label, result.topActivity.label, result.topConfidence, if (pass) "PASS" else "FAIL"))
            assertEquals(scenario.expected, result.topActivity)
        }
        println("=========================================================================================")
    }
}
