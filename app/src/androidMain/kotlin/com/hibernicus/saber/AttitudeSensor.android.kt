package com.hibernicus.saber

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.abs
import kotlin.math.sqrt

@RequiresApi(Build.VERSION_CODES.CUPCAKE)
actual class AttitudeSensor actual constructor(
    private val onAttitude: (FloatArray) -> Unit,
    private val onGyro: (Vec3) -> Unit,
    private val onJerk: (Float) -> Unit
) : SensorEventListener {

    @RequiresApi(Build.VERSION_CODES.M)
    private val sm = appContext.getSystemService(SensorManager::class.java)
    @RequiresApi(Build.VERSION_CODES.M)
    private val attitude = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        ?: sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val gyro = sm.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    private val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val rot = FloatArray(9)
    private val g = Vec3()
    private var lastAccel = 0f

    actual fun start() {
        attitude?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        gyro?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
        accel?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }

    actual fun stop() = sm.unregisterListener(this)

    @RequiresApi(Build.VERSION_CODES.GINGERBREAD)
    override fun onSensorChanged(e: SensorEvent) {
        when (e.sensor.type) {
            Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                onAttitude(rot)
            }
            Sensor.TYPE_GYROSCOPE -> { g.set(e.values[0], e.values[1], e.values[2]); onGyro(g) }
            Sensor.TYPE_ACCELEROMETER -> {
                val v = e.values
                val m = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
                onJerk(abs(m - lastAccel))
                lastAccel = m
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
