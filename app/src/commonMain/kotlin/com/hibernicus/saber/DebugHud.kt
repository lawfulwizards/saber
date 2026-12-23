package com.hibernicus.saber

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

class HudState {
    var visible by mutableStateOf(false)
    var gyroDeg by mutableFloatStateOf(0f)
    var jerk by mutableFloatStateOf(0f)
    var peak by mutableFloatStateOf(0f)
    var depth by mutableFloatStateOf(0f)
    var dtMs by mutableFloatStateOf(0f)
    var fps by mutableFloatStateOf(0f)
    var flash by mutableFloatStateOf(0f)
    var ext by mutableFloatStateOf(0f)
    var reversals by mutableIntStateOf(0)
    var clashes by mutableIntStateOf(0)
}

private const val GYRO_SCALE = 900f
private const val JERK_SCALE = 60f
private val LABEL = Color(0xFF9CA3AF)
private val VALUE = Color(0xFFF9FAFB)
private val WARN = Color(0xFFFF5252)
private val BAR = Color(0xFF3FA9FF)

private fun f1(v: Float) = ((v * 10f).roundToInt() / 10f).toString()
private fun mono(c: Color) = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = c)

@Composable
fun DebugHud(state: HudState, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color(0xCC05070A), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Meter("GYRO", f1(state.gyroDeg) + " deg/s", state.gyroDeg, 190f, GYRO_SCALE)
        Meter("JERK", f1(state.jerk) + " m/s2", state.jerk, 16f, JERK_SCALE)
        Meter("PEAK", f1(state.peak), state.peak, 190f, GYRO_SCALE)
        Row {
            BasicText("REV ${state.reversals}", style = mono(LABEL))
            Spacer(Modifier.width(12.dp))
            BasicText("CLASH ${state.clashes}", style = mono(LABEL))
        }
        Row {
            BasicText("DT ${f1(state.dtMs)} ms", style = mono(LABEL))
            Spacer(Modifier.width(12.dp))
            BasicText("FPS ${f1(state.fps)}", style = mono(LABEL))
        }
        Row {
            BasicText("FLASH ${f1(state.flash)}", style = mono(LABEL))
            Spacer(Modifier.width(12.dp))
            BasicText("EXT ${f1(state.ext)}", style = mono(LABEL))
        }
        BasicText("DEPTH ${f1(state.depth)}", style = mono(LABEL))
    }
}

@Composable
private fun Meter(label: String, value: String, raw: Float, threshold: Float, scale: Float) {
    val over = raw >= threshold
    BasicText("${label.padEnd(5)}$value", style = mono(if (over) WARN else VALUE))
    Canvas(Modifier.fillMaxWidth().height(4.dp)) {
        val r = CornerRadius(size.height / 2f)
        drawRoundRect(Color(0x33FFFFFF), cornerRadius = r)
        val frac = (raw / scale).coerceIn(0f, 1f)
        if (frac > 0f) drawRoundRect(if (over) WARN else BAR, size = Size(size.width * frac, size.height), cornerRadius = r)
        val tx = size.width * (threshold / scale).coerceIn(0f, 1f)
        drawLine(Color.White.copy(alpha = 0.65f), Offset(tx, 0f), Offset(tx, size.height), 1.dp.toPx())
    }
}
