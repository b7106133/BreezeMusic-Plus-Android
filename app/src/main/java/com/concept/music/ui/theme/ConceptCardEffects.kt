package com.concept.music.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 卡片边框动态特效：把头像挂件那套动效风格搬到卡片边框与线条上。
 * 纯绘制，不改变布局与点击区域，可叠在任意已绘制内容的卡片最外层。
 */
enum class ConceptCardEffect(val label: String) {
    NONE("无"),
    SWEEP_LIGHT("流光巡游"),
    STAR_DUST("星尘边"),
    ARC_PULSE("弧光脉冲"),
    ELECTRIC_LINE("电弧描边")
}

private fun pointOnRect(distance: Float, w: Float, h: Float): Offset {
    val perimeter = 2f * (w + h)
    var d = distance % perimeter
    if (d < 0f) d += perimeter
    val horizontal = w
    val vertical = h
    return when {
        d < horizontal -> Offset(d, 0f)
        d < horizontal + vertical -> Offset(w, d - horizontal)
        d < horizontal * 2 + vertical -> Offset(w - (d - horizontal - vertical), h)
        else -> Offset(0f, h - (d - horizontal * 2 - vertical))
    }
}

fun Modifier.conceptCardEffect(
    effect: ConceptCardEffect,
    accent: Color,
    cornerRadius: Dp = 18.dp,
    lineWidth: Dp = 1.3.dp
): Modifier = composed {
    if (effect == ConceptCardEffect.NONE) return@composed this
    // 全局开关默认关闭：边框旋转光点只在「动效与性能」里手动开启后才绘制
    if (!ConceptEffectSettings.enabled.value) return@composed this
    val transition = rememberInfiniteTransition(label = "cardEffect")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "cardEffectAngle"
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "cardEffectPhase"
    )
    val cornerPx = cornerRadius
    this.drawWithContent {
                drawContent()
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawWithContent
                val strokePx = lineWidth.toPx()
                val radiusPx = cornerPx.toPx()
                when (effect) {
                    ConceptCardEffect.SWEEP_LIGHT -> {
                        // 不再是大光球：三颗直径 ~9-13px 的小光点沿边框错落巡游
                        val perimeter = 2f * (w + h)
                        val glowRadius = (w.coerceAtMost(h) * 0.055f).coerceIn(6f, 13f)
                        repeat(3) { k ->
                            val spot = pointOnRect(perimeter * ((phase + k * 0.31f) % 1f), w, h)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = 0.26f), Color.Transparent),
                                    center = spot,
                                    radius = glowRadius * 2.2f
                                ),
                                radius = glowRadius * 2.2f,
                                center = spot
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.62f),
                                radius = glowRadius * 0.45f,
                                center = spot
                            )
                        }
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(accent.copy(alpha = 0.10f), accent.copy(alpha = 0.42f), accent.copy(alpha = 0.10f)),
                                start = Offset(0f, 0f),
                                end = Offset(w, h)
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = strokePx)
                        )
                    }
                    ConceptCardEffect.STAR_DUST -> {
                        drawRoundRect(
                            color = accent.copy(alpha = 0.22f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = strokePx)
                        )
                        val perimeter = 2f * (w + h)
                        repeat(14) { i ->
                            val d = perimeter * ((phase + i / 14f) % 1f)
                            val p = pointOnRect(d, w, h)
                            val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 1.1)).toFloat()
                            drawCircle(
                                color = Color.White.copy(alpha = twinkle * 0.85f),
                                radius = 1.5f + 1.2f * twinkle,
                                center = p
                            )
                        }
                    }
                    ConceptCardEffect.ARC_PULSE -> {
                        val segments = 3
                        repeat(segments) { i ->
                            val startAngle = angle + i * 120f
                            drawArc(
                                brush = Brush.sweepGradient(listOf(accent, accent.copy(alpha = 0.1f), accent)),
                                startAngle = startAngle,
                                sweepAngle = 26f,
                                useCenter = false,
                                topLeft = Offset(strokePx, strokePx),
                                size = Size(w - strokePx * 2, h - strokePx * 2),
                                style = Stroke(width = strokePx * 1.6f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    ConceptCardEffect.ELECTRIC_LINE -> {
                        val perimeter = 2f * (w + h)
                        var prev = pointOnRect(perimeter * phase, w, h)
                        repeat(7) { k ->
                            val p = pointOnRect(perimeter * ((phase + (k + 1) * 0.012f) % 1f), w, h)
                            val jitter = 1.6f * sin(phase * 10 * Math.PI + k).toFloat()
                            val normal = Offset(
                                (p.y - prev.y).let { if (abs(it) < 0.01f) 0f else jitter },
                                (p.x - prev.x).let { if (abs(it) < 0.01f) jitter else 0f }
                            )
                            drawLine(
                                color = accent.copy(alpha = 0.5f + 0.45f * ((7 - k) / 7f)),
                                start = prev + normal,
                                end = p + normal,
                                strokeWidth = strokePx * (1f + 0.5f * (7 - k) / 7f),
                                cap = StrokeCap.Round
                            )
                            prev = p
                        }
                        drawRoundRect(
                            color = accent.copy(alpha = 0.12f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radiusPx, radiusPx),
                            style = Stroke(width = strokePx)
                        )
                    }
                ConceptCardEffect.NONE -> Unit
        }
    }
}
