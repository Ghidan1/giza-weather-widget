package com.ahmed.gizaweather.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.ahmed.gizaweather.data.ConditionKind
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class RainDrop(val xFrac: Float, val speed: Float, val len: Float, val offset: Float)
private data class SnowFlake(val xFrac: Float, val speed: Float, val radius: Float, val sway: Float, val phase: Float)
private data class CloudSpec(val xFrac: Float, val yFrac: Float, val speed: Float, val scale: Float)
private data class FogBand(val yFrac: Float, val speed: Float, val offset: Float)
private data class WindStreak(val yFrac: Float, val speed: Float, val offset: Float, val len: Float)

/**
 * Full animated weather scene. The scene changes with the current condition:
 * rotating sun rays when clear, drifting clouds when cloudy, falling rain
 * when rainy, falling snow when snowy, lightning flashes in storms, slow fog
 * bands in fog — plus fast wind streaks whenever the wind is strong.
 *
 * Driven by a per-frame clock; the particles are deterministic so the scene
 * never jumps when it recomposes.
 */
@Composable
fun AnimatedWeatherScene(
    kind: ConditionKind,
    windSpeed: Double,
    modifier: Modifier = Modifier,
) {
    var timeMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { frame -> timeMs = (frame - start) / 1_000_000 }
        }
    }

    val rainDrops = remember {
        List(42) { i ->
            val r = Random(i * 7919 + 13)
            RainDrop(
                xFrac = r.nextFloat(),
                speed = 0.45f + r.nextFloat() * 0.45f, // px per ms
                len = 14f + r.nextFloat() * 14f,
                offset = r.nextFloat() * 900f,
            )
        }
    }
    val snowFlakes = remember {
        List(30) { i ->
            val r = Random(i * 104729 + 7)
            SnowFlake(
                xFrac = r.nextFloat(),
                speed = 0.05f + r.nextFloat() * 0.07f,
                radius = 2.5f + r.nextFloat() * 3.5f,
                sway = 12f + r.nextFloat() * 22f,
                phase = r.nextFloat() * 6000f,
            )
        }
    }
    val clouds = remember {
        List(4) { i ->
            val r = Random(i * 15485863 + 101)
            CloudSpec(
                xFrac = r.nextFloat(),
                yFrac = 0.12f + r.nextFloat() * 0.42f,
                speed = 0.012f + r.nextFloat() * 0.016f,
                scale = 0.8f + r.nextFloat() * 0.9f,
            )
        }
    }
    val fogBands = remember {
        List(3) { i ->
            val r = Random(i * 32452843 + 55)
            FogBand(yFrac = 0.2f + i * 0.24f, speed = 0.008f + r.nextFloat() * 0.01f, offset = r.nextFloat())
        }
    }
    val windStreaks = remember {
        List(6) { i ->
            val r = Random(i * 49979687 + 3)
            WindStreak(
                yFrac = 0.1f + r.nextFloat() * 0.8f,
                speed = 0.35f + r.nextFloat() * 0.4f,
                offset = r.nextFloat() * 900f,
                len = 50f + r.nextFloat() * 60f,
            )
        }
    }

    val (topColor, bottomColor) = when (kind) {
        ConditionKind.SUNNY -> Color(0xFF2A6CB0) to Color(0xFF0B1220)
        ConditionKind.PARTLY -> Color(0xFF274B73) to Color(0xFF0B1220)
        ConditionKind.CLOUDY -> Color(0xFF3A4A63) to Color(0xFF0B1220)
        ConditionKind.FOG -> Color(0xFF4A5568) to Color(0xFF0B1220)
        ConditionKind.DRIZZLE, ConditionKind.RAIN -> Color(0xFF1E3A5F) to Color(0xFF0B1220)
        ConditionKind.SNOW -> Color(0xFF5A6B84) to Color(0xFF0B1220)
        ConditionKind.STORM -> Color(0xFF1A2233) to Color(0xFF0B1220)
    }
    val cloudColor = when (kind) {
        ConditionKind.STORM -> Color(0xFF3A4358)
        ConditionKind.CLOUDY -> Color(0xFF8FA3BD)
        else -> Color(0xFFDCE8F7)
    }
    val windFactor = 1f + (windSpeed / 40.0).toFloat()

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val t = timeMs.toFloat()

        drawRect(brush = Brush.verticalGradient(listOf(topColor, bottomColor)))

        when (kind) {
            ConditionKind.SUNNY -> drawSun(t, w * 0.5f, h * 0.46f, 1f)
            ConditionKind.PARTLY -> {
                drawSun(t, w * 0.78f, h * 0.3f, 0.62f)
                drawClouds(t, w, h, clouds, cloudColor, windFactor, count = 2)
            }
            ConditionKind.CLOUDY -> drawClouds(t, w, h, clouds, cloudColor, windFactor)
            ConditionKind.FOG -> {
                drawClouds(t, w, h, clouds, cloudColor, windFactor, count = 2)
                drawFog(t, w, h, fogBands)
            }
            ConditionKind.DRIZZLE, ConditionKind.RAIN -> {
                drawClouds(t, w, h, clouds, cloudColor, windFactor, count = 3, dark = true)
                drawRain(t, w, h, rainDrops)
            }
            ConditionKind.SNOW -> {
                drawClouds(t, w, h, clouds, cloudColor, windFactor, count = 3)
                drawSnow(t, w, h, snowFlakes)
            }
            ConditionKind.STORM -> {
                drawClouds(t, w, h, clouds, cloudColor, windFactor, count = 3, dark = true)
                drawRain(t, w, h, rainDrops)
                drawLightning(t, w, h)
            }
        }

        if (windSpeed >= 25) drawWindStreaks(t, w, h, windStreaks)
    }
}

private fun DrawScope.drawSun(t: Float, cx: Float, cy: Float, scale: Float) {
    val pulse = sin(t / 500.0).toFloat()
    val coreR = (34.dp.toPx() + pulse * 4.dp.toPx()) * scale
    val rotation = (t * 0.02f) % 360f
    drawCircle(Color(0x33FFD54A), radius = coreR * 1.9f, center = Offset(cx, cy))
    for (i in 0 until 12) {
        val a = Math.toRadians((i * 30f + rotation).toDouble())
        val r1 = coreR + 10.dp.toPx() * scale
        val r2 = coreR + 30.dp.toPx() * scale
        drawLine(
            color = Color(0xFFFFD54A),
            start = Offset(cx + cos(a).toFloat() * r1, cy + sin(a).toFloat() * r1),
            end = Offset(cx + cos(a).toFloat() * r2, cy + sin(a).toFloat() * r2),
            strokeWidth = 5.dp.toPx() * scale,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(Color(0xFFFFD54A), radius = coreR, center = Offset(cx, cy))
}

private fun DrawScope.drawClouds(
    t: Float,
    w: Float,
    h: Float,
    clouds: List<CloudSpec>,
    color: Color,
    windFactor: Float,
    count: Int = 4,
    dark: Boolean = false,
) {
    val travel = w + 260f
    clouds.take(count).forEach { c ->
        val x = ((c.xFrac * travel + t * c.speed * windFactor) % travel) - 130f
        val y = c.yFrac * h
        val s = c.scale
        val shade = if (dark) color.copy(alpha = 0.85f) else color.copy(alpha = 0.9f)
        drawCircle(shade, radius = 22f * s, center = Offset(x - 26f * s, y + 6f * s))
        drawCircle(shade, radius = 30f * s, center = Offset(x, y - 6f * s))
        drawCircle(shade, radius = 20f * s, center = Offset(x + 28f * s, y + 6f * s))
        drawRoundRect(
            color = shade,
            topLeft = Offset(x - 48f * s, y - 2f * s),
            size = Size(96f * s, 26f * s),
            cornerRadius = CornerRadius(13f * s, 13f * s),
        )
    }
}

private fun DrawScope.drawRain(t: Float, w: Float, h: Float, drops: List<RainDrop>) {
    val rainColor = Color(0xAA7FC4E8)
    drops.forEach { d ->
        val span = h + d.len
        val y = ((d.offset + t * d.speed) % span) - d.len
        val x = d.xFrac * w
        drawLine(
            color = rainColor,
            start = Offset(x, y),
            end = Offset(x - 3f, y + d.len),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSnow(t: Float, w: Float, h: Float, flakes: List<SnowFlake>) {
    flakes.forEach { f ->
        val span = h + 20f
        val y = ((f.phase + t * f.speed) % span) - 10f
        val x = f.xFrac * w + sin((t + f.phase) / 700.0).toFloat() * f.sway
        drawCircle(Color(0xE6F2FF), radius = f.radius, center = Offset(x, y))
    }
}

private fun DrawScope.drawFog(t: Float, w: Float, h: Float, bands: List<FogBand>) {
    val travel = w * 1.4f
    bands.forEach { b ->
        val x = ((b.offset * travel + t * b.speed) % travel) - w * 0.2f
        drawRoundRect(
            color = Color(0x1FFFFFFF),
            topLeft = Offset(x, b.yFrac * h),
            size = Size(w * 0.7f, 26.dp.toPx()),
            cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
        )
    }
}

private fun DrawScope.drawLightning(t: Float, w: Float, h: Float) {
    val cycle = t % 5000f
    val alpha = when {
        cycle < 120f -> 0.30f
        cycle < 260f -> 0.05f
        cycle < 380f -> 0.22f
        else -> 0f
    }
    if (alpha > 0f) drawRect(Color.White, alpha = alpha, size = Size(w, h))
}

private fun DrawScope.drawWindStreaks(t: Float, w: Float, h: Float, streaks: List<WindStreak>) {
    val travel = w + 200f
    streaks.forEach { s ->
        val x = ((s.offset + t * s.speed) % travel) - 100f
        val y = s.yFrac * h
        drawLine(
            color = Color(0x40FFFFFF),
            start = Offset(x, y),
            end = Offset(x + s.len, y),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
