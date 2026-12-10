package com.example.activitytracker.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.activitytracker.services.MotionData
import com.example.activitytracker.services.MotionSensor
import java.util.Locale

@Composable
fun MotionSensorCard() {

    val context = LocalContext.current

    val sensor = remember(context) {
        MotionSensor(context)
    }

    val motionFlow = remember(sensor) {
        sensor.observeMotion()
    }

    val motion by motionFlow.collectAsStateWithLifecycle(
        initialValue = MotionData()
    )

    val background by animateColorAsState(
        targetValue = if (motion.moving) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        label = "motionColor"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = background
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = "Accelerometer",
                style = MaterialTheme.typography.titleMedium
            )

            if (!motion.available) {

                Text("Sensor unavailable")

            } else {

                Text(
                    text = if (motion.moving) {
                        "Movement detected"
                    } else {
                        "Device stationary"
                    }
                )

                Text(
                    String.format(
                        Locale.US,
                        "X: %.2f   Y: %.2f   Z: %.2f m/s²",
                        motion.x,
                        motion.y,
                        motion.z
                    )
                )
            }
        }
    }
}