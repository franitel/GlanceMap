package com.glancemap.glancemapwearos.presentation.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

/**
 * Wrist-raise gesture sensor constant (TYPE_WRIST_TILT_GESTURE = 22).
 * Available on Wear OS 3+ (API 30+).
 */
private const val SENSOR_TYPE_WRIST_TILT_GESTURE = 22

/**
 * Wakes the screen when the user raises their wrist while a recording is active.
 * Uses TYPE_WRIST_TILT_GESTURE sensor when available.
 */
@Composable
internal fun WristRaiseWakeEffect(
    isRecordingActive: Boolean,
    onWristRaise: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    DisposableEffect(activity, view, isRecordingActive) {
        val window = activity?.window
        var sensorManager: SensorManager? = null
        var wristListener: SensorEventListener? = null

        // Register TYPE_WRIST_TILT_GESTURE sensor (API 30+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                sensorManager =
                    context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
                val wristSensor =
                    sensorManager?.getDefaultSensor(SENSOR_TYPE_WRIST_TILT_GESTURE)
                if (wristSensor != null) {
                    wristListener =
                        object : SensorEventListener {
                            override fun onSensorChanged(event: SensorEvent) {
                                // event.values[0] == 1.0f means wrist raised
                                if (
                                    event.sensor.type == SENSOR_TYPE_WRIST_TILT_GESTURE &&
                                    event.values.isNotEmpty() &&
                                    event.values[0] == 1.0f &&
                                    isRecordingActive
                                ) {
                                    window?.addFlags(
                                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
                                    )
                                    onWristRaise()
                                }
                            }

                            override fun onAccuracyChanged(
                                sensor: Sensor,
                                accuracy: Int,
                            ) {}
                        }
                    sensorManager.registerListener(
                        wristListener!!,
                        wristSensor,
                        SensorManager.SENSOR_DELAY_NORMAL,
                    )
                }
            } catch (_: Exception) {
                // Sensor not available
            }
        }

        onDispose {
            sensorManager?.unregisterListener(wristListener)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
