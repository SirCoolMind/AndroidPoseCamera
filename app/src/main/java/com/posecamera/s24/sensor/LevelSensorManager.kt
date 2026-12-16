package com.posecamera.s24.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.posecamera.s24.model.LevelState
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

@Composable
fun rememberLevelState(enabled: Boolean): State<LevelState> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(LevelState()) }

    DisposableEffect(enabled, context) {
        if (!enabled) {
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensor == null) {
            return@DisposableEffect onDispose {}
        }

        var smoothRoll = 0f
        var smoothPitch = 0f
        val alpha = 0.15f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values[0]
                val gy = event.values[1]
                val gz = event.values[2]

                val roll = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()
                val horizontalMag = sqrt((gx * gx + gy * gy).toDouble())
                val pitch = Math.toDegrees(atan2(gz.toDouble(), horizontalMag)).toFloat()

                smoothRoll += alpha * (roll - smoothRoll)
                smoothPitch += alpha * (pitch - smoothPitch)

                val isLevel = abs(smoothRoll) <= 1.5f && abs(smoothPitch) <= 1.5f
                state.value = LevelState(
                    rollDegrees = smoothRoll,
                    pitchDegrees = smoothPitch,
                    isLevel = isLevel
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)

        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return state
}
