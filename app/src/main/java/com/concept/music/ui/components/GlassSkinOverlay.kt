package com.concept.music.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.concept.music.service.AudioRhythmTelemetry
import com.concept.music.ui.theme.ConceptPrimary
import kotlin.math.sin

/**
 * 全局玻璃水波皮肤（界面层，不占用播放页背景位）。
 *
 * 与播放页的 GlassRippleBackground 同族但职责不同：
 * - 播放页版是「内容」——整屏磨砂封面 + 水波环，接管背景层；
 * - 本版是「覆膜」——叠在主界面之上的一层极低透明度玻璃涟漪与斜向柔光，
 *   不拦截触摸（Canvas 不消费事件）、不改变任何页面既有的布局与配色，
 *   只在视觉上把首页 / 曲库 / 设置等界面统一到同一套玻璃语汇。
 *
 * 透明度上限刻意压在 0.16，避免遮挡歌词、列表与深色主题下的文字可读性；
 * 帧时钟用普通 Float 状态，绘制期读取，0 次重组。
 */
@Composable
internal fun GlassSkinOverlay(
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    val latestPlaying by rememberUpdatedState(isPlaying)
    var timeSec by remember { mutableFloatStateOf(0f) }
    var beat by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                } else {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    lastNanos = nanos
                    timeSec += dt * if (latestPlaying) 1f else 0.3f
                    val impulse = if (AudioRhythmTelemetry.isActive()) {
                        AudioRhythmTelemetry.beatImpulse.coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    beat += (impulse - beat) * if (impulse > beat) 0.5f else 0.1f
                }
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = timeSec
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.58f)
        val maxR = kotlin.math.hypot(w, h) * 0.55f

        // 1. 四圈极淡涟漪，周期 9s，相位错开 0.25
        val ringCount = 4
        repeat(ringCount) { i ->
            val phase = ((t / 9f) + i / ringCount.toFloat()) % 1f
            val r = maxR * (0.16f + phase * 0.92f)
            val alpha = (1f - phase) * (1f - phase) * (0.13f + beat * 0.06f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha * 0.5f),
                        ConceptPrimary.copy(alpha = alpha * 0.7f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center,
                style = Stroke(width = (1.2f + i * 0.3f).dp.toPx())
            )
        }

        // 2. 斜向柔光扫过（18° 倾斜条带，17s 一轮）
        val sweepPhase = (t / 17f) % 1f
        val bandCenterX = w * (-0.4f + sweepPhase * 1.8f)
        val bandW = w * 0.45f
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.05f),
                    Color.Transparent
                ),
                start = Offset(bandCenterX - bandW, 0f),
                end = Offset(bandCenterX + bandW, h * 0.42f)
            ),
            topLeft = Offset(0f, 0f),
            size = Size(w, h)
        )

        // 3. 顶部冷调玻璃反光（随呼吸轻微位移）
        val glowY = h * (0.06f + sin(t * 0.12f) * 0.01f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFFBFE9FF).copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(w * 0.2f, glowY),
                radius = w * 0.75f
            ),
            radius = w * 0.75f,
            center = Offset(w * 0.2f, glowY)
        )
    }
}
