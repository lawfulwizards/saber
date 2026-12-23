package com.hibernicus.saber

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

private val UP = Vec3(0f, 1f, 0f)
private val PALETTE = intArrayOf(
    0xFF3FA9FF.toInt(), 0xFF22C55E.toInt(), 0xFFA855F7.toInt(),
    0xFFEF4444.toInt(), 0xFFF59E0B.toInt(), 0xFFFFFFFF.toInt()
)

@Composable
fun SaberScreen() {
    val world = remember { SaberWorld() }
    val audio = remember { SaberAudio() }
    val stars = remember { StarField() }
    val attitude = remember { FloatArray(9).also { it[0] = 1f; it[4] = 1f; it[8] = 1f } }
    val gyro = remember { Vec3() }
    val jerk = remember { floatArrayOf(0f) }
    val hilt = remember { Vec3() }
    val depth = remember { Vec3() }
    val hud = remember { HudState() }

    var bladeColor by remember { mutableIntStateOf(PALETTE[0]) }
    var idx by remember { mutableIntStateOf(0) }
    var tick by remember { mutableLongStateOf(0L) }

    PlatformChrome()

    DisposableEffect(Unit) {
        audio.start()
        world.onReverse = { p -> audio.whip(p); vibrate((10 + p * 45).toLong()); hud.reversals++ }
        world.onClash = { audio.clash(); vibrate(40); hud.clashes++ }
        val s = AttitudeSensor(
            onAttitude = { m -> System.arraycopy(m, 0, attitude, 0, 9) },
            onGyro = { g ->
                gyro.set(g)
                val d = g.len() * 57.2958f
                if (d > 190f) audio.swing(((d - 190f) / 600f).coerceIn(0f, 1f))
            },
            onJerk = { j -> jerk[0] = j }
        )
        s.start()
        onDispose { s.stop(); audio.stop() }
    }

    LaunchedEffect(Unit) {
        var last = 0L
        var fps = 60f
        while (true) withFrameNanos { now ->
            val dt = if (last == 0L) 0.016f
            else ((now - last) / 1_000_000_000.0).toFloat().coerceIn(0.004f, 0.033f)
            last = now
            fps += (1f / dt - fps) * 0.08f
            hud.dtMs = dt * 1000f; hud.fps = fps; hud.flash = world.flash; hud.ext = world.ext
            Mat3.mulT(attitude, world.blade, depth); hud.depth = depth.z
            Mat3.mul(attitude, UP, hilt)
            world.step(dt, hilt, gyro, jerk[0])
            tick = now
        }
    }

    LaunchedEffect(Unit) {
        var s = 0L
        while (true) withFrameNanos { now ->
            if (now - s > 100_000_000L) {
                s = now
                val g = gyro.len() * 57.2958f
                hud.gyroDeg = g; hud.jerk = jerk[0]; hud.peak = maxOf(hud.peak * 0.97f, g)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().background(Color(0xFF04050A)).pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        world.toggle()
                        if (world.ignited) { audio.ignite(); vibrate(20) } else { audio.retract(); vibrate(8) }
                    },
                    onDoubleTap = { idx = (idx + 1) % PALETTE.size; bladeColor = PALETTE[idx] },
                    onLongPress = { hud.visible = !hud.visible }
                )
            }
        ) {
            tick
            drawScene(world, attitude, bladeColor, stars)
        }
        if (hud.visible) DebugHud(hud, Modifier.align(Alignment.TopStart).padding(12.dp))
    }
}

private fun DrawScope.drawScene(world: SaberWorld, rot: FloatArray, bladeColor: Int, stars: StarField) {
    val w = size.width
    val h = size.height
    val f = h * 0.40f
    val cx = w / 2f + world.shakeX
    val cy = h * 0.62f + world.shakeY
    val flash = world.flash
    val glow = 1f + flash * 7f
    val bc = Color(bladeColor)

    drawRect(Color(0xFF04050A))
    val tmp = Vec3()
    val sc = FloatArray(2)
    fun proj(p: Vec3): Boolean {
        if (p.z < 0.09f) return false
        sc[0] = cx + f * p.x / p.z
        sc[1] = cy - f * p.y / p.z
        return true
    }

    for (i in stars.dirs.indices) {
        Mat3.mulT(rot, stars.dirs[i], tmp)
        if (!proj(tmp)) continue
        val a = ((0.10f + stars.bright[i] * 0.5f) * glow).coerceIn(0f, 1f)
        drawRect(Color(190, 215, 255, (a * 255f).toInt().coerceIn(0, 255)), Offset(sc[0], sc[1]), Size(1.6f.dp.toPx(), 1.6f.dp.toPx()))
    }
    for (d in stars.dust) {
        Mat3.mulT(rot, d, tmp)
        if (!proj(tmp)) continue
        val a = (0.30f * glow).coerceIn(0f, 1f)
        drawCircle(Color(150, 180, 230, (a * 255f).toInt().coerceIn(0, 255)), 1.5f.dp.toPx(), Offset(sc[0], sc[1]))
    }

    val bc2 = Vec3()
    Mat3.mulT(rot, world.blade, bc2)
    val root = Vec3(0f, -0.42f, 0.60f)

    val hp = Path()
    var started = false
    for (i in 0..5) {
        tmp.set(root.x - bc2.x * 0.10f * i, root.y - bc2.y * 0.10f * i, root.z - bc2.z * 0.10f * i)
        if (!proj(tmp)) continue
        if (!started) { hp.moveTo(sc[0], sc[1]); started = true } else hp.lineTo(sc[0], sc[1])
    }
    if (started) {
        drawPath(hp, Color(0xFF2B3138), style = Stroke(26f.dp.toPx(), cap = StrokeCap.Round))
        drawPath(hp, Color(0xFF12161B), style = Stroke(9f.dp.toPx(), cap = StrokeCap.Butt))
    }

    if (world.ext > 0.01f) {
        val n = 14
        val len = 1.0f * world.ext
        val xs = FloatArray(n + 1); val ys = FloatArray(n + 1)
        val zs = FloatArray(n + 1); val ok = BooleanArray(n + 1)
        for (i in 0..n) {
            val t = i.toFloat() / n
            tmp.set(root.x + bc2.x * len * t, root.y + bc2.y * len * t, root.z + bc2.z * len * t)
            ok[i] = proj(tmp)
            if (ok[i]) { xs[i] = sc[0]; ys[i] = sc[1]; zs[i] = tmp.z }
        }
        val widths = floatArrayOf(52f, 32f, 18f, 9f)
        val alphas = floatArrayOf(0.15f, 0.30f, 0.55f, 0.88f)
        for (l in widths.indices) for (i in 0 until n) {
            if (!ok[i] || !ok[i + 1]) continue
            val d = (0.55f / ((zs[i] + zs[i + 1]) * 0.5f)).coerceIn(0.35f, 2.4f)
            drawLine(bc.copy(alpha = alphas[l]), Offset(xs[i], ys[i]), Offset(xs[i + 1], ys[i + 1]), widths[l].dp.toPx() * d, cap = StrokeCap.Round)
        }
        for (i in 0 until n) {
            if (!ok[i] || !ok[i + 1]) continue
            val d = (0.55f / ((zs[i] + zs[i + 1]) * 0.5f)).coerceIn(0.35f, 2.4f)
            drawLine(Color.White, Offset(xs[i], ys[i]), Offset(xs[i + 1], ys[i + 1]), 4.5f.dp.toPx() * d, cap = StrokeCap.Round)
        }
        if (ok[n]) drawCircle(Color.White, 2f.dp.toPx() + flash * 6f.dp.toPx(), Offset(xs[n], ys[n]))
    }

    if (flash > 0.01f) {
        val len = 1.0f * world.ext
        tmp.set(root.x + bc2.x * len, root.y + bc2.y * len, root.z + bc2.z * len)
        if (world.ext > 0.01f && proj(tmp)) {
            drawRect(brush = Brush.radialGradient(
                listOf(bc.copy(alpha = (0.12f + flash * 0.6f).coerceAtMost(1f)), Color.Transparent),
                center = Offset(sc[0], sc[1]), radius = (120f + flash * 900f).dp.toPx()
            ))
        }
        drawRect(Color.White.copy(alpha = flash * flash * 0.78f))
        drawCircle(Color(200, 235, 255, (flash * 130f).toInt().coerceIn(0, 255)),
            (1f - flash) * h * 0.95f, Offset(cx, cy - h * 0.2f), style = Stroke((2f + flash * 9f).dp.toPx()))
    }
}
