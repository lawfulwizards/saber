package com.hibernicus.saber

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import java.awt.Toolkit

actual fun vibrate(ms: Long) { runCatching { Toolkit.getDefaultToolkit().beep() } }

@Composable
actual fun PlatformChrome() { DisposableEffect(Unit) { onDispose { } } }
