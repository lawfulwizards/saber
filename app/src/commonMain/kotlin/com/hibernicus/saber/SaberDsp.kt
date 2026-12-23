package com.hibernicus.saber

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class SaberDsp {

    private companion object {
        const val RATE = 44100
        const val TWO_PI = 2.0 * PI
    }

    private var humTarget = 0f
    private var humGain = 0f
    private var p1 = 0.0
    private var p2 = 0.0
    private var p3 = 0.0
    private var lp = 0f
    private var swingEnv = 0f
    private var svfLow = 0f
    private var svfBand = 0f
    private var whipEnv = 0f
    private var whipLow = 0f
    private var whipBand = 0f
    private var clashEnv = 0f
    private var clashPhase = 0.0
    private val rnd = Random(0x5ABE)

    fun ignite() { humTarget = 0.34f }
    fun retract() { humTarget = 0f }
    fun swing(i: Float) { swingEnv = min(1f, swingEnv + i) }
    fun whip(i: Float) { whipEnv = maxOf(whipEnv, i) }
    fun clash() { clashEnv = 1f }

    fun renderBlock(out: FloatArray, frames: Int) {
        for (n in 0 until frames) {
            humGain += (humTarget - humGain) * 0.0009f
            p1 += TWO_PI * 61.5 / RATE
            p2 += TWO_PI * 92.8 / RATE
            p3 += TWO_PI * 124.1 / RATE
            if (p1 > TWO_PI) p1 -= TWO_PI
            if (p2 > TWO_PI) p2 -= TWO_PI
            if (p3 > TWO_PI) p3 -= TWO_PI

            var hum = (sin(p1) * 0.5 + sin(p2) * 0.3 + sin(p3) * 0.2).toFloat()
            hum += (sin(p1 * 3.0) * 0.14).toFloat()
            lp += (hum - lp) * 0.22f
            hum = lp * humGain

            val noise = rnd.nextFloat() * 2f - 1f

            swingEnv *= 0.99993f
            val fA = 2f * sin(PI * (420f + 1500f * swingEnv) / RATE).toFloat()
            svfLow += fA * svfBand
            svfBand += fA * (noise - svfLow - 0.9f * svfBand)
            val swing = svfBand * swingEnv * 0.5f

            whipEnv *= 0.9994f
            val fW = 2f * sin(PI * (900f + 2400f * whipEnv) / RATE).toFloat()
            whipLow += fW * whipBand
            whipBand += fW * (noise - whipLow - 0.28f * whipBand)
            val whip = whipBand * whipEnv * 0.55f

            clashEnv *= 0.99972f
            clashPhase += TWO_PI * (4600.0 - 3900.0 * (1.0 - clashEnv)) / RATE
            if (clashPhase > TWO_PI) clashPhase -= TWO_PI
            val clash = (noise * 0.62f + sin(clashPhase).toFloat() * 0.38f) * clashEnv * clashEnv

            out[n] = (hum + swing + whip + clash).coerceIn(-1f, 1f)
        }
    }
}
