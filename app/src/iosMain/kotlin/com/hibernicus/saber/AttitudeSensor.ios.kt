package com.hibernicus.saber

import kotlinx.cinterop.ExperimentalForeignApi
import platform.CoreMotion.CMMotionManager
import platform.CoreMotion.CMAttitudeReferenceFrameXArbitraryZVertical
import platform.Foundation.NSOperationQueue
import kotlin.math.abs
import kotlin.math.sqrt

@OptIn(ExperimentalForeignApi::class)
actual class AttitudeSensor(
    private val onAttitude: (FloatArray) -> Unit,
    private val onGyro: (Vec3) -> Unit,
    private val onJerk: (Float) -> Unit
) {

    private val mm = CMMotionManager()
    private val rot = FloatArray(9)
    private val g = Vec3()
    private var lastAccel = 0f

    actual fun start() {
        if (!mm.deviceMotionAvailable) return
        mm.deviceMotionUpdateInterval = 1.0 / 60.0
        mm.startDeviceMotionUpdatesUsingReferenceFrame(
            CMAttitudeReferenceFrameXArbitraryZVertical, NSOperationQueue.mainQueue
        ) { motion, _ ->
            val m = motion ?: return@startDeviceMotionUpdatesUsingReferenceFrame
            val q = m.attitude.quaternion
            val x = q.x.toFloat(); val y = q.y.toFloat(); val z = q.z.toFloat(); val w = q.w.toFloat()
            rot[0] = 1f - 2f * (y * y + z * z); rot[1] = 2f * (x * y - w * z); rot[2] = 2f * (x * z + w * y)
            rot[3] = 2f * (x * y + w * z); rot[4] = 1f - 2f * (x * x + z * z); rot[5] = 2f * (y * z - w * x)
            rot[6] = 2f * (x * z - w * y); rot[7] = 2f * (y * z + w * x); rot[8] = 1f - 2f * (x * x + y * y)
            onAttitude(rot)
            val rr = m.rotationRate
            g.set(rr.x.toFloat(), rr.y.toFloat(), rr.z.toFloat())
            onGyro(g)
            val ua = m.userAcceleration
            val mag = sqrt(ua.x * ua.x + ua.y * ua.y + ua.z * ua.z) * 9.80665
            onJerk(abs(mag - lastAccel))
            lastAccel = mag
        }
    }

    actual fun stop() = mm.stopDeviceMotionUpdates()
}
