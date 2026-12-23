package com.hibernicus.saber

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine
import kotlin.concurrent.thread

actual class SaberAudio {

    private val dsp = SaberDsp()
    @Volatile private var running = false
    private var line: SourceDataLine? = null

    actual fun start() {
        if (running) return
        running = true
        val fmt = AudioFormat(44100f, 16, 1, true, false)
        line = AudioSystem.getSourceDataLine(fmt).apply { open(fmt, 16384); start() }
        thread(isDaemon = true, name = "saber-dsp") {
            val blk = FloatArray(256)
            val pcm = ByteArray(512)
            while (running) {
                dsp.renderBlock(blk, blk.size)
                for (i in blk.indices) {
                    val s = (blk[i] * 32000f).toInt().coerceIn(-32768, 32767)
                    pcm[i * 2] = (s and 0xFF).toByte()
                    pcm[i * 2 + 1] = ((s shr 8) and 0xFF).toByte()
                }
                runCatching { line?.write(pcm, 0, pcm.size) }
            }
        }
    }

    actual fun stop() {
        running = false
        line?.let { runCatching { it.drain(); it.stop(); it.close() } }
        line = null
    }

    actual fun ignite() = dsp.ignite()
    actual fun retract() = dsp.retract()
    actual fun swing(intensity: Float) = dsp.swing(intensity)
    actual fun whip(power: Float) = dsp.whip(power)
    actual fun clash() = dsp.clash()
}
