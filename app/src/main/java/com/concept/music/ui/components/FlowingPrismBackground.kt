package com.concept.music.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.concept.music.service.AudioRhythmTelemetry
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 流动主题家族（PRISM / MAGMA）单 Canvas 渲染器。
 *
 * 设计取舍：
 * 1. 与 GlassRippleBackground 同一套「绘制期读取普通 Float 状态」的零重组范式，帧内只做几何计算；
 * 2. 不使用 AGSL / RenderEffect 离屏资源，切出即释放，低端机不会因 RenderThread 抖动掉帧；
 * 3. 节拍包络取自 AudioRhythmTelemetry，鼓点驱动棱镜转向与熔岩涌起，静止（暂停）时退化为纯缓慢漂移。
 */
@Composable
internal fun FlowingPrismBackground(
    variant: FlowThemeVariant,
    isPlaying: Boolean,
    dimAlpha: Float,
    meshPrimary: Color,
    meshSecondary: Color,
    accentPrimary: Color,
    accentSecondary: Color,
    renderActive: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val latestPlaying by rememberUpdatedState(isPlaying)
    val latestDim by rememberUpdatedState(dimAlpha)

    var timeSec by remember { mutableFloatStateOf(0f) }
    var beatEnvelope by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(renderActive) {
        if (!renderActive) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                } else {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNanos = nanos
                    timeSec += dt * if (latestPlaying) 1f else 0.3f
                    val impulse = if (latestPlaying && AudioRhythmTelemetry.isActive()) {
                        AudioRhythmTelemetry.beatImpulse.coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    // 快起慢落，和玻璃水波同一手感：鼓点 60ms 到位，约 400ms 回落
                    beatEnvelope += (impulse - beatEnvelope) * if (impulse > beatEnvelope) 0.55f else 0.12f
                    beatEnvelope = beatEnvelope.coerceIn(0f, 1f)
                }
            }
        }
    }

    val baseColor = lerp(meshPrimary, Color.Black, 0.55f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        lerp(baseColor, meshSecondary, 0.35f),
                        baseColor,
                        lerp(baseColor, Color.Black, 0.45f)
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = timeSec
            when (variant) {
                FlowThemeVariant.PRISM -> drawPrismFlow(t, beatEnvelope, meshPrimary, meshSecondary, accentPrimary, accentSecondary)
                FlowThemeVariant.MAGMA -> drawMagmaFlow(t, beatEnvelope, meshPrimary, meshSecondary, accentPrimary, accentSecondary)
            }
            val dim = latestDim.coerceIn(0f, 1f)
            if (dim > 0.01f) {
                drawRect(color = Color.Black.copy(alpha = dim * 0.72f))
            }
        }
    }
}

internal enum class FlowThemeVariant { PRISM, MAGMA }

private fun DrawScope.drawPrismFlow(
    t: Float,
    beat: Float,
    meshPrimary: Color,
    meshSecondary: Color,
    accentPrimary: Color,
    accentSecondary: Color
) {
    val w = size.width
    val h = size.height
    val center = Offset(w * 0.5f, h * 0.42f)
    val maxR = kotlin.math.hypot(w, h) * 0.62f

    // 1. 缓慢自转的三束棱镜光扇（sweepGradient 半透明叠加，形成色散叠加区）
    val beamCount = 3
    rotate(degrees = t * 9f + beat * 12f, pivot = center) {
        repeat(beamCount) { i ->
            val phase = i / beamCount.toFloat()
            val c1 = if (i % 2 == 0) accentPrimary else accentSecondary
            val c2 = if (i % 2 == 0) meshSecondary else meshPrimary
            val span = 58f
            val start = phase * 360f + sin(t * 0.35f + i) * 14f
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        c1.copy(alpha = 0.20f + beat * 0.10f),
                        c2.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                ),
                startAngle = start,
                sweepAngle = span,
                useCenter = true,
                topLeft = Offset(center.x - maxR, center.y - maxR),
                size = Size(maxR * 2f, maxR * 2f)
            )
        }
    }

    // 2. 三层同心棱镜环（细描边 + 高光弧，随时间反向错位旋转）
    repeat(3) { ring ->
        val r = maxR * (0.28f + ring * 0.17f)
        val rot = t * (12f + ring * 7f) * if (ring % 2 == 0) 1f else -1f
        rotate(degrees = rot, pivot = center) {
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        accentPrimary.copy(alpha = 0.34f),
                        Color.Transparent,
                        accentSecondary.copy(alpha = 0.30f),
                        Color.Transparent
                    )
                ),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f),
                style = Stroke(width = (1.4f + ring * 0.6f).dp.toPx())
            )
        }
    }

    // 3. 漂浮棱镜碎片（六边形化的小三角，随时间沿螺旋半径缓慢外移）
    val shards = 14
    repeat(shards) { i ->
        val seed = i * 0.618f
        val angle = (seed * 6.2831f) + t * (0.10f + (i % 3) * 0.03f)
        val radiusFactor = ((seed + t * 0.02f) % 1f)
        val r = maxR * (0.12f + radiusFactor * 0.78f)
        val px = center.x + cos(angle) * r
        val py = center.y + sin(angle) * r * 0.82f
        val alpha = (1f - radiusFactor) * 0.5f * (0.6f + beat * 0.4f)
        val shardColor = if (i % 2 == 0) accentPrimary else accentSecondary
        val s = (3f + (i % 4) * 1.6f).dp.toPx()
        rotate(degrees = t * 30f + i * 24f, pivot = Offset(px, py)) {
            drawPath(
                path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(px, py - s)
                    lineTo(px + s * 0.92f, py + s * 0.55f)
                    lineTo(px - s * 0.92f, py + s * 0.55f)
                    close()
                },
                color = shardColor.copy(alpha = alpha)
            )
        }
    }

    // 4. 中心玻璃棱镜核心高光
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = 0.16f + beat * 0.10f),
                accentPrimary.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = center,
            radius = maxR * 0.36f
        ),
        radius = maxR * 0.36f,
        center = center
    )
}

private fun DrawScope.drawMagmaFlow(
    t: Float,
    beat: Float,
    meshPrimary: Color,
    meshSecondary: Color,
    accentPrimary: Color,
    accentSecondary: Color
) {
    val w = size.width
    val h = size.height

    // 1. 五团熔融浆泡：暖色径向渐变相互叠压，缓慢上浮
    val blobs = 5
    repeat(blobs) { i ->
        val seed = i * 0.37f
        val cycle = ((seed + t * (0.035f + i * 0.006f)) % 1f)
        val cx = w * (0.12f + ((seed * 1.7f) % 0.78f)) + sin(t * 0.22f + i) * w * 0.035f
        val cy = h * (1.05f - cycle * 1.12f)
        val r = w * (0.30f + (i % 3) * 0.07f) * (0.85f + beat * 0.12f)
        val c = if (i % 2 == 0) accentPrimary else meshSecondary
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    c.copy(alpha = 0.34f),
                    lerp(c, meshPrimary, 0.6f).copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r
            ),
            radius = r,
            center = Offset(cx, cy)
        )
    }

    // 2. 熔岩裂纹：随节拍脉动的折线光带
    repeat(4) { band ->
        val yBase = h * (0.24f + band * 0.19f)
        val steps = 22
        val path = androidx.compose.ui.graphics.Path()
        for (s in 0..steps) {
            val fx = s / steps.toFloat()
            val x = w * fx
            val wobble = sin((fx * 6.2f + t * (0.16f + band * 0.03f)) * PI.toFloat()) * h * 0.035f
            val y = yBase + wobble
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    accentPrimary.copy(alpha = 0.24f + beat * 0.18f),
                    accentSecondary.copy(alpha = 0.20f + beat * 0.14f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = (1.2f + band * 0.5f).dp.toPx())
        )
    }

    // 3. 上浮火星
    val embers = 26
    repeat(embers) { i ->
        val seed = (i * 0.618f) % 1f
        val rise = ((seed + t * (0.05f + (i % 5) * 0.012f)) % 1f)
        val x = w * ((seed * 3.1f) % 1f) + sin(t * 0.25f + i) * 8.dp.toPx()
        val y = h * (1.02f - rise * 1.05f)
        val alpha = (1f - rise) * 0.55f
        drawCircle(
            color = accentPrimary.copy(alpha = alpha),
            radius = (0.9f + (i % 3) * 0.7f).dp.toPx(),
            center = Offset(x, y)
        )
    }
}
