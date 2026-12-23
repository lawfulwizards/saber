package com.hibernicus.saber

import androidx.compose.runtime.Composable

expect class SaberAudio() {
    fun start()
    fun stop()
    fun ignite()
    fun retract()
    fun swing(intensity: Float)
    fun whip(power: Float)
    fun clash()
}

expect class AttitudeSensor(
    onAttitude: (FloatArray) -> Unit,
    onGyro: (Vec3) -> Unit,
    onJerk: (Float) -> Unit
) {
    fun start()
    fun stop()
}

expect fun vibrate(ms: Long)

@Composable
expect fun PlatformChrome()
