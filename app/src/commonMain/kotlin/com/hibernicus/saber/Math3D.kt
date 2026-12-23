package com.hibernicus.saber

import kotlin.math.sqrt

class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(a: Float, b: Float, c: Float) { x = a; y = b; z = c }
    fun set(o: Vec3) = set(o.x, o.y, o.z)
    fun copy() = Vec3(x, y, z)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun len() = sqrt(x * x + y * y + z * z)
    fun norm(): Vec3 {
        val l = len()
        if (l > 1e-6f) { x /= l; y /= l; z /= l }
        return this
    }
}

object Mat3 {
    fun mul(m: FloatArray, v: Vec3, out: Vec3) = out.set(
        m[0] * v.x + m[1] * v.y + m[2] * v.z,
        m[3] * v.x + m[4] * v.y + m[5] * v.z,
        m[6] * v.x + m[7] * v.y + m[8] * v.z
    )
    fun mulT(m: FloatArray, v: Vec3, out: Vec3) = out.set(
        m[0] * v.x + m[3] * v.y + m[6] * v.z,
        m[1] * v.x + m[4] * v.y + m[7] * v.z,
        m[2] * v.x + m[5] * v.y + m[8] * v.z
    )
}
