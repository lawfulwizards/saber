package com.hibernicus.saber

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

private val impact = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)

actual fun vibrate(ms: Long) { impact.prepare(); impact.impactOccurred() }

@Composable
actual fun PlatformChrome() { DisposableEffect(Unit) { onDispose { } } }
