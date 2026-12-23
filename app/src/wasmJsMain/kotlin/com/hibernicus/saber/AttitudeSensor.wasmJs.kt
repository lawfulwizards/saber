package com.hibernicus.saber

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@JsFun("""(cb) => {
  window.addEventListener('devicemotion', e => {
    const r = e.rotationRate || {}, a = e.accelerationIncludingGravity || {};
    cb(r.alpha || 0, r.beta || 0, r.gamma || 0, a.x || 0, a.y || 0, a.z || 0);
  }, { passive: true });
}""")
private external fun jsMotion(cb: (Double, Double, Double, Double, Double, Double) -> Unit)

actual class AttitudeSensor(
    private val onAttitude: (FloatArray) -> Unit,
    private val onGyro: (Vec3) -> Unit,
    private val onJerk: (Float) -> Unit
) {

    private val rot = FloatArray(9).also { it[0] = 1f; it[4] = 1f; it[8] = 1f }
    private val g = Vec3()
    private var lastAccel = 0.0

    actual fun start() {
        jsMotion { _, beta, gamma, ax, ay, az ->
            val yaw = gamma * 0.0174
            val pitch = beta * 0.0174
            val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch)
            rot[0] = cy.toFloat(); rot[1] = 0f; rot[2] = sy.toFloat()
            rot[3] = (sy * sp).toFloat(); rot[4] = cp.toFloat(); rot[5] = (-cy * sp).toFloat()
            rot[6] = (-sy * cp).toFloat(); rot[7] = sp.toFloat(); rot[8] = (cy * cp).toFloat()
            onAttitude(rot)
            g.set(0f, (gamma * 0.0174).toFloat(), 0f)
            onGyro(g)
            val mag = sqrt(ax * ax + ay * ay + az * az)
            onJerk(abs(mag - lastAccel).toFloat())
            lastAccel = mag
        }
    }

    actual fun stop() {}
}
