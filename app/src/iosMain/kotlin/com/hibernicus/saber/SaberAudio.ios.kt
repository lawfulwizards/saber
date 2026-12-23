package com.hibernicus.saber

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.FloatVar
import kotlinx.cinterop.reinterpret
import platform.AVFAudio.*
import platform.AVFoundation.AVAudioSession
import platform.AVFoundation.AVAudioSessionCategoryPlayback

@OptIn(ExperimentalForeignApi::class)
actual class SaberAudio {

    private val dsp = SaberDsp()
    private val engine = AVAudioEngine()
    private var node: AVAudioSourceNode? = null
    private val scratch = FloatArray(8192)

    actual fun start() {
        if (node != null) return
        val session = AVAudioSession.sharedInstance()
        session.setCategory(AVAudioSessionCategoryPlayback, null)
        session.setActive(true, null)
        val format = AVAudioFormat(standardFormatWithSampleRate = 44100.0, channels = 1u) ?: return
        val src = AVAudioSourceNode(format) { _, _, frames, abl ->
            val n = frames.toInt().coerceAtMost(scratch.size)
            dsp.renderBlock(scratch, n)
            val data = abl?.pointed?.mBuffers?.get(0)?.mData?.reinterpret<FloatVar>()
            if (data != null) for (i in 0 until n) data[i] = scratch[i]
            0
        }
        engine.attachNode(src)
        engine.connect(src, to = engine.mainMixerNode, format = format)
        engine.prepare()
        engine.startAndReturnError(null)
        node = src
    }

    actual fun stop() {
        node?.let { engine.detachNode(it) }
        node = null
        engine.stop()
        AVAudioSession.sharedInstance().setActive(false, null)
    }

    actual fun ignite() = dsp.ignite()
    actual fun retract() = dsp.retract()
    actual fun swing(intensity: Float) = dsp.swing(intensity)
    actual fun whip(power: Float) = dsp.whip(power)
    actual fun clash() = dsp.clash()
}
