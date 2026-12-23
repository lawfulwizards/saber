package com.hibernicus.saber

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

@JsFun("""(ms) => { if (navigator.vibrate) navigator.vibrate(ms); }""")
private external fun jsVibrate(ms: Int)

actual fun vibrate(ms: Long) { runCatching { jsVibrate(ms.toInt()) } }

@Composable
actual fun PlatformChrome() { DisposableEffect(Unit) { onDispose { } } }
