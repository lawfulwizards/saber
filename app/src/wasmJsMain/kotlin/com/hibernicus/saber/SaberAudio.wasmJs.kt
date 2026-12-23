package com.hibernicus.saber

@JsFun("""(fill) => {
  const C = window.AudioContext || window.webkitAudioContext;
  if (!C) return;
  if (!window.__saberCtx) {
    window.__saberCtx = new C();
    const n = window.__saberCtx.createScriptProcessor(2048, 1, 1);
    n.onaudioprocess = e => fill(e.outputBuffer.getChannelData(0));
    n.connect(window.__saberCtx.destination);
    window.__saberNode = n;
  }
  window.__saberCtx.resume();
}""")
private external fun jsStart(fill: (FloatArray) -> Unit)

@JsFun("""() => { if (window.__saberCtx) window.__saberCtx.suspend(); }""")
private external fun jsStop()

actual class SaberAudio {
    private val dsp = SaberDsp()
    actual fun start() = jsStart { buf -> dsp.renderBlock(buf, buf.size) }
    actual fun stop() = jsStop()
    actual fun ignite() = dsp.ignite()
    actual fun retract() = dsp.retract()
    actual fun swing(intensity: Float) = dsp.swing(intensity)
    actual fun whip(power: Float) = dsp.whip(power)
    actual fun clash() = dsp.clash()
}
