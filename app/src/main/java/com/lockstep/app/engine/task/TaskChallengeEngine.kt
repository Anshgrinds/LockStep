package com.lockstep.app.engine.task

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.lockstep.app.data.model.MathDifficulty
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.sqrt
import kotlin.random.Random

data class MathProblem(
    val prompt: String,
    val expectedAnswer: Int
)

interface TaskVerifier {
    fun verifyQrOrPhotoPayload(scannedPayload: String, expectedPayload: String): Boolean
}

class LiveQrTaskVerifier : TaskVerifier {
    override fun verifyQrOrPhotoPayload(scannedPayload: String, expectedPayload: String): Boolean {
        if (expectedPayload.isBlank()) return scannedPayload.isNotBlank()
        return scannedPayload.trim().equals(expectedPayload.trim(), ignoreCase = true)
    }
}

class MockTaskVerifier : TaskVerifier {
    override fun verifyQrOrPhotoPayload(scannedPayload: String, expectedPayload: String): Boolean = true
}

object TaskChallengeEngine {

    fun generateMathProblems(difficulty: MathDifficulty): List<MathProblem> {
        return List(difficulty.problemCount) {
            when (difficulty) {
                MathDifficulty.EASY -> {
                    val a = Random.nextInt(11, 49)
                    val b = Random.nextInt(11, 49)
                    MathProblem("$a + $b", a + b)
                }
                MathDifficulty.MEDIUM -> {
                    val a = Random.nextInt(12, 35)
                    val b = Random.nextInt(3, 12)
                    val c = Random.nextInt(10, 40)
                    MathProblem("($a × $b) + $c", a * b + c)
                }
                MathDifficulty.HARD -> {
                    val a = Random.nextInt(15, 45)
                    val b = Random.nextInt(6, 18)
                    val c = Random.nextInt(25, 90)
                    MathProblem("($a × $b) - $c", a * b - c)
                }
            }
        }
    }

    fun isPhraseMatched(input: String, target: String): Boolean {
        return input.trim().equals(target.trim(), ignoreCase = false)
    }

    fun observeShakeCount(context: Context): Flow<Int> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (accelerometer == null) {
            close()
            return@callbackFlow
        }

        var count = 0
        var lastShakeTime = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (gForce > 2.25 && now - lastShakeTime > 280L) {
                    lastShakeTime = now
                    count++
                    trySend(count)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    /**
     * Counts push-ups using the device proximity sensor (place phone on floor under chest/chin).
     * Each transition from near (< maxRange) back to far counts 1 completed rep.
     */
    fun observeProximityPushupCount(context: Context): Flow<Int> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val proximity = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (proximity == null) {
            close()
            return@callbackFlow
        }

        val maxRange = proximity.maximumRange
        var isNear = false
        var reps = 0
        var lastRepTime = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val distance = event.values[0]
                val currentlyNear = distance < maxRange
                val now = System.currentTimeMillis()

                if (currentlyNear && !isNear) {
                    isNear = true
                } else if (!currentlyNear && isNear && now - lastRepTime > 500L) {
                    isNear = false
                    lastRepTime = now
                    reps++
                    trySend(reps)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, proximity, SensorManager.SENSOR_DELAY_NORMAL)
        awaitClose { sensorManager.unregisterListener(listener) }
    }
}
