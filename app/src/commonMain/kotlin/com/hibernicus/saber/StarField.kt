package com.hibernicus.saber

import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class StarField(seed: Long = 0x5ABE12L) {
    val dirs: Array<Vec3>
    val bright: FloatArray
    val dust: Array<Vec3>

    init {
        val r = Random(seed)
        dirs = Array(420) {
            val t = r.nextFloat() * 6.2831855f
            val p = acos(2f * r.nextFloat() - 1f)
            Vec3(sin(p) * cos(t), cos(p), sin(p) * sin(t)).norm()
        }
        bright = FloatArray(420) { r.nextFloat() }
        dust = Array(44) {
            Vec3((r.nextFloat() - 0.5f) * 2.6f, (r.nextFloat() - 0.5f) * 2.6f, r.nextFloat() * 2.2f + 0.3f)
        }
    }
}
