package com.hibernicus.saber.capability

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TierClassifierTest {

    private fun gyro(minDelay: Int = 5_000, res: Float = 0.001f, power: Float = 0.5f, virtual: Boolean = false) =
        SensorSpec(SensorKind.GYRO, minDelay, res, power, virtual)

    private fun accel(res: Float = 0.005f) = SensorSpec(SensorKind.ACCEL, 5_000, res, 0.2f)
    private fun rv() = SensorSpec(SensorKind.ROTATION_VECTOR, 5_000, 0.01f, 0.3f)
    private fun goodCams() = CameraCapability(true, true, true, 25f, 25f)
    private fun noCams() = CameraCapability(false, false, false, 0f, 0f)

    private fun probe(sensors: List<SensorSpec>, cams: CameraCapability = noCams(), refresh: Float = 60f, partial: Boolean = false) =
        DeviceProbe(sensors, cams, refresh, 34, partial)

    @Test fun flagshipIsA() {
        val r = TierClassifier.classify(probe(listOf(gyro(), accel(), rv(), SensorSpec(SensorKind.PRESSURE, 200_000, 0.1f, 0.02f)), goodCams(), 120f))
        assertEquals(Tier.A, r.tier)
        assertTrue(Flag.BAROMETER in r.flags)
        assertTrue(Flag.HIGH_REFRESH in r.flags)
    }

    @Test fun slowGyroDropsToB() {
        val r = TierClassifier.classify(probe(listOf(gyro(12_000, 0.01f, 2f), accel(0.02f))))
        assertEquals(Tier.B, r.tier)
        assertTrue(Flag.BORDERLINE in r.flags)
    }

    @Test fun starvedConcurrencyIsNotA() {
        val r = TierClassifier.classify(probe(listOf(gyro(), accel()), CameraCapability(true, true, true, 6f, 24f)))
        assertEquals(Tier.B, r.tier)
    }

    @Test fun unverifiedConcurrencyIsNotA() {
        val r = TierClassifier.classify(probe(listOf(gyro(), accel()), CameraCapability(true, false, true, 25f, 25f)))
        assertEquals(Tier.B, r.tier)
    }

    @Test fun rotationVectorOnlyIsC() {
        val r = TierClassifier.classify(probe(listOf(rv(), accel())))
        assertEquals(Tier.C, r.tier)
    }

    @Test fun verySlowGyroIsC() {
        assertEquals(Tier.C, TierClassifier.classify(probe(listOf(gyro(25_000), accel()))).tier)
    }

    @Test fun accelerometerOnlyIsD() {
        assertEquals(Tier.D, TierClassifier.classify(probe(listOf(accel()))).tier)
    }

    @Test fun nothingIsE() {
        assertEquals(Tier.E, TierClassifier.classify(probe(emptyList())).tier)
    }

    @Test fun virtualSensorsIgnored() {
        assertEquals(Tier.C, TierClassifier.classify(probe(listOf(gyro(virtual = true), accel(), rv()))).tier)
    }

    @Test fun partialIsProvisional() {
        assertTrue(TierClassifier.classify(probe(listOf(gyro(), accel()), goodCams(), partial = true)).provisional)
    }

    @Test fun deterministic() {
        val p = probe(listOf(gyro(), accel(), rv()))
        assertEquals(TierClassifier.classify(p), TierClassifier.classify(p))
    }
}
