package com.rua.emergencysos.util

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import kotlin.math.sqrt

/** Detects three strong shakes within three seconds using the accelerometer. */
class ShakeDetector(private val onShake: () -> Unit) : SensorEventListener {

    private var lastShakeTime = 0L
    private var firstShakeTime = 0L
    private var shakeCount = 0

    override fun onSensorChanged(event: SensorEvent) {
        val gX = event.values[0] / GRAVITY
        val gY = event.values[1] / GRAVITY
        val gZ = event.values[2] / GRAVITY
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce > SHAKE_THRESHOLD) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTime < 400) return
            lastShakeTime = now
            if (shakeCount == 0 || now - firstShakeTime > 3000) {
                firstShakeTime = now
                shakeCount = 0
            }
            shakeCount++
            if (shakeCount >= 3) {
                shakeCount = 0
                onShake()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    companion object {
        private const val GRAVITY = 9.81f
        private const val SHAKE_THRESHOLD = 2.7f
    }
}
