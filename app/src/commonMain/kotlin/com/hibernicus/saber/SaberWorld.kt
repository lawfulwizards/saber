package com.hibernicus.saber

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

class SaberWorld {

    private companion object {
        const val STIFF = 260f
        const val DAMP = 13f
        const val REVERSE_SPEED = 3.2f
        const val CLASH_JERK = 16f
    }

    private val clock = TimeSource.Monotonic
    private var reverseMark = clock.markNow()
    private var clashMark = clock.markNow()

    val blade = Vec3(0f, 1f, 0f)
    private val vel = Vec3()
    private val prevGyro = Vec3()
    private var prevSpeed = 0f

    var flash = 0f
        private set
    var ext = 0f
        private set
    var ignited = false
    var shakeX = 0f
        private set
    var shakeY = 0f
        private set

    var onReverse: ((Float) -> Unit)? = null
    var onClash: (() -> Unit)? = null

    fun toggle() { ignited = !ignited }

    fun step(dt: Float, hilt: Vec3, gyro: Vec3, jerk: Float) {
        val k = if (ignited) STIFF else STIFF * 0.55f
        vel.x += ((hilt.x - blade.x) * k - vel.x * DAMP) * dt
        vel.y += ((hilt.y - blade.y) * k - vel.y * DAMP) * dt
        vel.z += ((hilt.z - blade.z) * k - vel.z * DAMP) * dt
        blade.x += vel.x * dt; blade.y += vel.y * dt; blade.z += vel.z * dt
        blade.norm()

        val speed = gyro.len()
        if (gyro.dot(prevGyro) < -0.35f && speed > REVERSE_SPEED &&
            prevSpeed > REVERSE_SPEED && clock.markNow() - reverseMark > 170.milliseconds
        ) {
            reverseMark = clock.markNow()
            flash = 1f
            shakeX = (gyro.y * 0.9f).coerceIn(-26f, 26f)
            shakeY = (-gyro.x * 0.9f).coerceIn(-26f, 26f)
            onReverse?.invoke((speed / 9f).coerceIn(0.35f, 1f))
        }
        prevGyro.set(gyro)
        prevSpeed = speed

        if (jerk > CLASH_JERK && clock.markNow() - clashMark > 130.milliseconds) {
            clashMark = clock.markNow()
            flash = maxOf(flash, 0.85f)
            onClash?.invoke()
        }

        flash *= 0.80f
        shakeX *= 0.86f
        shakeY *= 0.86f
        ext += ((if (ignited) 1f else 0f) - ext) * (dt * 11f).coerceAtMost(1f)
    }
}
