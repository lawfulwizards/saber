package com.hibernicus.saber.capability

enum class SensorKind { GYRO, ACCEL, ROTATION_VECTOR, MAGNETOMETER, PRESSURE, AMBIENT_LIGHT, PROXIMITY, STEP_COUNTER, OTHER }

enum class Tier { A, B, C, D, E }

enum class Flag { BAROMETER, HIGH_REFRESH, CONCURRENT_VERIFIED, INTRINSICS_REPORTED, MAGNETOMETER, BORDERLINE }

data class SensorSpec(
    val kind: SensorKind,
    val minDelayUs: Int,
    val resolution: Float,
    val powerMa: Float,
    val virtual: Boolean = false
)

data class CameraCapability(
    val concurrentClaimed: Boolean,
    val concurrentVerified: Boolean,
    val intrinsicsReported: Boolean,
    val frontFps: Float,
    val rearFps: Float
)

data class DeviceProbe(
    val sensors: List<SensorSpec>,
    val cameras: CameraCapability,
    val refreshHz: Float = 60f,
    val apiLevel: Int,
    val partial: Boolean = false
)

data class TierResult(val tier: Tier, val rule: String, val flags: Set<Flag>, val provisional: Boolean)

object TierClassifier {

    private const val A_GYRO_DELAY = 5_000
    private const val A_GYRO_RES = 0.0015f
    private const val A_GYRO_POWER = 1.0f
    private const val A_ACCEL_RES = 0.01f
    private const val A_FPS = 20f

    private const val B_GYRO_DELAY = 10_000
    private const val B_GYRO_RES = 0.005f
    private const val B_GYRO_POWER = 3.0f
    private const val B_ACCEL_RES = 0.05f

    private const val C_GYRO_DELAY = 20_000

    fun classify(p: DeviceProbe): TierResult {
        val physical = p.sensors.filterNot { it.virtual }
        fun spec(k: SensorKind) = physical.firstOrNull { it.kind == k }
        fun has(k: SensorKind) = spec(k) != null

        val gyro = spec(SensorKind.GYRO)
        val accel = spec(SensorKind.ACCEL)
        val rotationVector = has(SensorKind.ROTATION_VECTOR)

        val flags = buildSet {
            if (has(SensorKind.PRESSURE)) add(Flag.BAROMETER)
            if (p.refreshHz >= 90f) add(Flag.HIGH_REFRESH)
            if (p.cameras.concurrentVerified) add(Flag.CONCURRENT_VERIFIED)
            if (p.cameras.intrinsicsReported) add(Flag.INTRINSICS_REPORTED)
            if (has(SensorKind.MAGNETOMETER)) add(Flag.MAGNETOMETER)
        }

        fun result(tier: Tier, rule: String, extra: Set<Flag> = emptySet()) =
            TierResult(tier, rule, flags + extra, p.partial)

        if (gyro == null && !rotationVector && accel == null) return result(Tier.E, "no motion sensors")
        if (gyro == null && !rotationVector) return result(Tier.D, "accelerometer only")
        if (gyro == null || gyro.minDelayUs > C_GYRO_DELAY) return result(Tier.C, "no usable gyroscope")

        val a = gyro.minDelayUs <= A_GYRO_DELAY && gyro.resolution <= A_GYRO_RES &&
            gyro.powerMa <= A_GYRO_POWER &&
            (accel?.resolution ?: Float.MAX_VALUE) <= A_ACCEL_RES &&
            p.cameras.concurrentVerified && p.cameras.intrinsicsReported &&
            p.cameras.frontFps >= A_FPS && p.cameras.rearFps >= A_FPS

        if (a) return result(Tier.A, "all A thresholds")

        val b = gyro.minDelayUs <= B_GYRO_DELAY && gyro.resolution <= B_GYRO_RES &&
            gyro.powerMa <= B_GYRO_POWER &&
            (accel?.resolution ?: Float.MAX_VALUE) <= B_ACCEL_RES

        if (b) {
            val borderline = !p.cameras.concurrentVerified || !p.cameras.intrinsicsReported
            return result(Tier.B, "B thresholds", if (borderline) setOf(Flag.BORDERLINE) else emptySet())
        }

        return result(Tier.B, "borderline", setOf(Flag.BORDERLINE))
    }
}
