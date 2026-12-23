package com.hibernicus.saber

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread

actual class SaberAudio {

    private val dsp = SaberDsp()
    @Volatile private var running = false
    private var track: AudioTrack? = null

    actual fun start() {
        if (running) return
        running = true
        val min = AudioTrack.getMinBufferSize(44100, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            .setAudioFormat(AudioFormat.Builder()
                .setSampleRate(44100)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
            .setBufferSizeInBytes(maxOf(min * 2, 4096))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build().also { it.play() }

        thread(name = "saber-dsp", isDaemon = true) {
            val blk = FloatArray(256)
            val pcm = ShortArray(256)
            while (running) {
                dsp.renderBlock(blk, blk.size)
                for (i in blk.indices) pcm[i] = (blk[i] * 32000f).toInt().toShort()
                runCatching { track?.write(pcm, 0, pcm.size) }
            }
        }
    }

    actual fun stop() {
        running = false
        track?.let { runCatching { it.pause(); it.flush(); it.release() } }
        track = null
    }

    actual fun ignite() = dsp.ignite()
    actual fun retract() = dsp.retract()
    actual fun swing(intensity: Float) = dsp.swing(intensity)
    actual fun whip(power: Float) = dsp.whip(power)
    actual fun clash() = dsp.clash()
}
