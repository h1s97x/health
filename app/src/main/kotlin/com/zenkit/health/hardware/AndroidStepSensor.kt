package com.zenkit.health.hardware

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/**
 * 使用系统 `TYPE_STEP_COUNTER` 计步传感器。该传感器返回设备开机以来的累计步数，
 * 归零与跨天处理由领域层 StepCounterTracker 完成；本类只负责读取与生命周期。
 */
class AndroidStepSensor(context: Context) : StepSensor {
    private val appContext = context.applicationContext
    private val sensorManager: SensorManager? =
        appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepCounter: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private var listener: SensorEventListener? = null

    override val isAvailable: Boolean
        get() = stepCounter != null

    override fun start(onRawValue: (Float) -> Unit): Boolean {
        val manager = sensorManager ?: return false
        val sensor = stepCounter ?: return false
        stop()
        val eventListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
                val value = event.values.firstOrNull() ?: return
                onRawValue(value)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = runCatching {
            manager.registerListener(eventListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        }.getOrDefault(false)
        if (registered) {
            listener = eventListener
        } else {
            stop()
        }
        return registered
    }

    override fun stop() {
        listener?.let { active ->
            runCatching { sensorManager?.unregisterListener(active) }
        }
        listener = null
    }
}
