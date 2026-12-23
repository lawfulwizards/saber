package com.hibernicus.saber.probe

import android.hardware.Sensor
import android.os.Build
import androidx.lifecycle.LifecycleOwner
import com.hibernicus.saber.CameraProbe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object FullProbe {

    suspend fun run(owner: LifecycleOwner): String {
        val sensors = SensorProbe.run()
        val cameras = CameraProbe().run(owner)

        return withContext(Dispatchers.Default) {
            buildString {
                append("{\n")
                append("  \"schema\": 1,\n")
                append("  \"model\": \"${Build.MANUFACTURER} ${Build.MODEL}\".esc(),\n")
                append("  \"apiLevel\": ${Build.VERSION.SDK_INT},\n")
                append("  \"sensorCount\": ${sensors.size},\n")
                append("  \"sensors\": [\n")
                sensors.forEachIndexed { i, s ->
                    append("    {\"type\":${s.type},\"stringType\":\"${s.stringType.esc()}\",")
                    append("\"name\":\"${s.name.esc()}\",\"vendor\":\"${s.vendor.esc()}\",")
                    append("\"minDelayUs\":${s.minDelayUs},\"resolution\":${s.resolution},")
                    append("\"powerMa\":${s.powerMa},\"maxRange\":${s.maxRange},")
                    append("\"reportingMode\":${s.reportingMode},\"derived\":${s.derived}}")
                    if (i < sensors.lastIndex) append(",")
                    append("\n")
                }
                append("  ],\n")
                append("  \"presence\": {\"gyro\":${SensorProbe.present(Sensor.TYPE_GYROSCOPE)},")
                append("\"accel\":${SensorProbe.present(Sensor.TYPE_ACCELEROMETER)},")
                append("\"pressure\":${SensorProbe.present(Sensor.TYPE_PRESSURE)},")
                append("\"magnetometer\":${SensorProbe.present(Sensor.TYPE_MAGNETIC_FIELD)}},\n")
                append("  \"cameras\": {\"concurrentSupported\":${cameras.concurrentSupported},")
                append("\"intrinsics\":${cameras.cameras.count { it.focalLengthPx > 0f }},")
                append("\"offsetNs\":${cameras.interCameraOffsetNs ?: -1},")
                append("\"fps\":\"${cameras.deliveredFps}\",\"size\":\"${cameras.deliveredSize}\"}\n")
                append("}")
            }
        }
    }

    private fun String.esc() = replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ")
}
