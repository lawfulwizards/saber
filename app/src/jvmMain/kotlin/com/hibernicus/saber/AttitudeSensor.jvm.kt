package com.hibernicus.saber

import java.awt.MouseInfo
import java.awt.Toolkit
import kotlin.concurrent.thread
import kotlin.math.cos
import kotlin.math.sin

actual class AttitudeSensor(
    private val onAttitude: (FloatArray) -> Unit,
    private val onGyro: (Vec3) -> Unit,
    private val onJerk: (Float) -> Unit
) {

    private val rot = FloatArray(9).also { it[0] = 1f; it[4] = 1f; it[8] = 1f }
    private val g = Vec3()
    @Volatile private var running = false

    actual fun start() {
        if (running) return
        running = true
        thread(isDaemon = true, name = "desktop-attitude") {
            val screen = Toolkit.getDefaultToolkit().screenSize
            var prevYaw = 0.0
            while (running) {
                val p = runCatching { MouseInfo.getPointerInfo()?.location }.getOrNull()
                if (p != null) {
                    val yaw = (p.x.toDouble() / screen.width - 0.5) * 1.4
                    val pitch = (p.y.toDouble() / screen.height - 0.5) * 1.4
                    val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch)
                    rot[0] = cy.toFloat(); rot[1] = 0f; rot[2] = sy.toFloat()
                    rot[3] = (sy * sp).toFloat(); rot[4] = cp.toFloat(); rot[5] = (-cy * sp).toFloat()
                    rot[6] = (-sy * cp).toFloat(); rot[7] = sp.toFloat(); rot[8] = (cy * cp).toFloat()
                    onAttitude(rot)
                    g.set(0f, ((yaw - prevYaw) * 18f).toFloat(), 0f)
                    onGyro(g)
                    onJerk(0f)
                    prevYaw = yaw
                }
                Thread.sleep(16)
            }
        }
    }

    actual fun stop() { running = false }
}
