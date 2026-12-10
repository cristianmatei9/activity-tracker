package com.example.activitytracker.services

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.sqrt

data class MotionData(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val moving: Boolean = false,
    val available: Boolean = true
)

class MotionSensor(context: Context) {

    private val sensorManager =
        context.getSystemService(
            Context.SENSOR_SERVICE
        ) as SensorManager

    private val accelerometer =
        sensorManager.getDefaultSensor(
            Sensor.TYPE_ACCELEROMETER
        )

    fun observeMotion() = callbackFlow {

        if (accelerometer == null) {
            trySend(MotionData(available = false))
            close()
            return@callbackFlow
        }

        val listener = object : SensorEventListener {

            override fun onSensorChanged(
                event: SensorEvent
            ) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val magnitude = sqrt(
                    x * x + y * y + z * z
                )

                val moving = abs(
                    magnitude - SensorManager.GRAVITY_EARTH
                ) > 1.5f

                trySend(
                    MotionData(x, y, z, moving)
                )
            }

            override fun onAccuracyChanged(
                sensor: Sensor?,
                accuracy: Int
            ) {
            }
        }

        val registered = sensorManager.registerListener(
            listener,
            accelerometer,
            SensorManager.SENSOR_DELAY_UI
        )

        if (!registered) {
            trySend(MotionData(available = false))
            close()
            return@callbackFlow
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}