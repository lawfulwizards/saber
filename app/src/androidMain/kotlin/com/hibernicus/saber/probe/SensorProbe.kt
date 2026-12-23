package com.hibernicus.saber.probe

import android.hardware.Sensor
import android.hardware.SensorManager
import com.hibernicus.saber.appContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val DERIVED = setOf(
    Sensor.TYPE_GRAVITY, Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_ROTATION_VECTOR,
    Sensor.TYPE_GAME_ROTATION_VECTOR, Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR,
    Sensor.TYPE_SIGNIFICANT_MOTION, Sensor.TYPE_STEP_DETECTOR, Sensor.TYPE_STEP_COUNTER,
    Sensor.TYPE_POSE_6DOF, Sensor.TYPE_STATIONARY_DETECT, Sensor.TYPE_MOTION_DETECT
)

data class SensorRecord(
    val type: Int, val stringType: String, val name: String, val vendor: String,
    val version: Int, val minDelayUs: Int, val maxDelayUs: Int, val resolution: Float,
    val maxRange: Float, val powerMa: Float, val reportingMode: Int,
    val fifoMaxEventCount: Int, val wakeUp: Boolean, val derived: Boolean
)

object SensorProbe {

    suspend fun run(): List<SensorRecord> = withContext(Dispatchers.IO) {
        val sm = appContext.getSystemService(SensorManager::class.java) ?: return@withContext emptyList()
        sm.getSensorList(Sensor.TYPE_ALL).map { s ->
            SensorRecord(
                s.type, s.stringType.orEmpty(), s.name, s.vendor, s.version,
                s.minDelay, s.maxDelay, s.resolution, s.maximumRange, s.power,
                s.reportingMode, s.fifoMaxEventCount, s.isWakeUpSensor, s.type in DERIVED
            )
        }
    }

    suspend fun present(type: Int): Boolean = withContext(Dispatchers.IO) {
        appContext.getSystemService(SensorManager::class.java)?.getDefaultSensor(type) != null
    }
}
