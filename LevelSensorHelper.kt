package com.infinix.camhelper

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class LevelSensorHelper(
    context: Context,
    private val onLevelChanged: (angleDeg: Float, isLevel: Boolean, isFlat: Boolean) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val sensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private var smoothX = 0f
    private var smoothY = 9.8f
    private var smoothZ = 0f
    private var isRunning = false

    fun start() {
        if (isRunning || sensor == null) return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        isRunning = true
    }

    fun stop() {
        if (!isRunning) return
        sensorManager.unregisterListener(this)
        isRunning = false
    }

    override fun onSensorChanged(event: SensorEvent) {
        val alpha = 0.22f
        smoothX += alpha * (event.values[0] - smoothX)
        smoothY += alpha * (event.values[1] - smoothY)
        smoothZ += alpha * (event.values[2] - smoothZ)

        val xyMag = sqrt(smoothX * smoothX + smoothY * smoothY)
        val isFlat = xyMag < 3.0f && abs(smoothZ) > 7.5f

        val angleRad = if (abs(smoothY) >= abs(smoothX)) {
            atan2(smoothX.toDouble(), smoothY.toDouble())
        } else {
            atan2(-smoothY.toDouble(), smoothX.toDouble())
        }

        var angleDeg = Math.toDegrees(angleRad).toFloat()
        if (angleDeg > 90f) angleDeg -= 180f
        if (angleDeg < -90f) angleDeg += 180f

        val isLevel = !isFlat && abs(angleDeg) <= 1.5f
        onLevelChanged(angleDeg, isLevel, isFlat)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
