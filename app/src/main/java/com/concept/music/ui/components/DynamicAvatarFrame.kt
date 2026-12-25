package com.concept.music.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlin.math.cos
import kotlin.math.sin

/**
 * 动态头像挂件：仿酷狗头像装饰的 12 款动态边框。
 * 纯 Compose Canvas 自绘，不依赖任何图片资源与线上接口，任意尺寸自适应。
 */
enum class AvatarFrameStyle(val label: String) {
    NONE("无挂件"),
    AURORA_RING("极光流环"),
    NEON_PULSE("霓虹脉冲"),
    STAR_ORBIT("星轨环绕"),
    SOUND_WAVE("音波律动"),
    SAKURA("樱落"),
    FLAME("炽焰"),
    LASER_SCAN("镭射扫描"),
    PARTICLE_DUST("星尘"),
    HEARTBEAT("心跳"),
    VINYL("黑胶"),
    HOLOGRAM("全息"),
    GOLD_SEAL("金印");

    val isAnimated: Boolean get() = this != NONE
}

/** 挂件选择持久化（按账号无关，全局一份）。 */
object AvatarFrameStore {
    private const val PREF = "concept_avatar_frame"
    private const val KEY = "style"

    val style = mutableStateOf(AvatarFrameStyle.AURORA_RING)

    fun load(context: Context) {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
        style.value = AvatarFrameStyle.entries.firstOrNull { it.name == raw } ?: AvatarFrameStyle.AURORA_RING
    }

    fun set(context: Context, next: AvatarFrameStyle) {
        style.value = next
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, next.name).apply()
    }
}

@Composable
fun DynamicAvatar(
    avatarUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    style: AvatarFrameStyle = AvatarFrameStore.style.value,
    fallback: (@Composable () -> Unit)? = null
) {
    val transition = rememberInfiniteTransition(label = "avatarFrame")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing)),
        label = "frameAngle"
    )
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "framePhase"
    )
    val breath by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "frameBreath"
    )

    val inner = if (style.isAnimated) size * 0.78f else size

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (style.isAnimated) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val outer = minOf(w, h) / 2f
                val ringRadius = outer * 0.86f
                val ringStroke = outer * 0.11f
                when (style) {
                    AvatarFrameStyle.AURORA_RING -> {
                        rotate(angle, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color(0xFF00E5FF),
                                        Color(0xFF7C4DFF),
                                        Color(0xFFFF4FA3),
                                        Color(0xFF00E5FF)
                                    )
                                ),
                                radius = ringRadius,
                                center = Offset(cx, cy),
                                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                            )
                        }
                        drawCircle(
                            color = Color(0xFF00E5FF).copy(alpha = 0.18f + 0.16f * (breath - 0.92f)),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 2.2f)
                        )
                    }
                    AvatarFrameStyle.NEON_PULSE -> {
                        drawCircle(
                            color = Color(0xFF00E676).copy(alpha = 0.85f),
                            radius = ringRadius * (0.94f + 0.06f * phase),
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke)
                        )
                        drawCircle(
                            color = Color(0xFF00E676).copy(alpha = 0.30f * (1f - phase)),
                            radius = ringRadius * (1.0f + 0.18f * phase),
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 0.8f)
                        )
                    }
                    AvatarFrameStyle.STAR_ORBIT -> {
                        drawCircle(
                            color = Color(0xFFB388FF).copy(alpha = 0.45f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.04f)
                        )
                        repeat(3) { i ->
                            val a = Math.toRadians((angle + i * 120f).toDouble())
                            drawCircle(
                                color = if (i == 0) Color(0xFFFFD54F) else Color(0xFFE1BEE7),
                                radius = outer * (if (i == 0) 0.085f else 0.06f),
                                center = Offset(cx + (cos(a) * ringRadius).toFloat(), cy + (sin(a) * ringRadius).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.SOUND_WAVE -> {
                        drawCircle(
                            color = Color(0xFF29B6F6).copy(alpha = 0.55f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.035f)
                        )
                        repeat(18) { i ->
                            val a = Math.toRadians((i * 20f).toDouble() - 90.0)
                            val amp = 0.5f + 0.5f * sin((phase * 2 * Math.PI + i * 0.55)).toFloat()
                            val len = outer * (0.10f + 0.16f * amp)
                            val r0 = ringRadius - len / 2f
                            val r1 = ringRadius + len / 2f
                            drawLine(
                                color = Color(0xFF29B6F6).copy(alpha = 0.35f + 0.55f * amp),
                                start = Offset(cx + (cos(a) * r0).toFloat(), cy + (sin(a) * r0).toFloat()),
                                end = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                                strokeWidth = outer * 0.045f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    AvatarFrameStyle.SAKURA -> {
                        drawCircle(
                            color = Color(0xFFFFB7C5).copy(alpha = 0.35f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.03f)
                        )
                        repeat(7) { i ->
                            val base = (i * 51.4f)
                            val t = (phase + i * 0.14f) % 1f
                            val a = Math.toRadians((base + t * 40f).toDouble())
                            val r = ringRadius * (0.96f - 0.10f * t)
                            drawCircle(
                                color = Color(0xFFFF8FA3).copy(alpha = 0.9f - 0.6f * t),
                                radius = outer * 0.055f,
                                center = Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.FLAME -> {
                        rotate(angle * 0.5f, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(Color(0xFFFF6D00), Color(0xFFFFD54F), Color(0xFFFF3D00), Color(0xFFFF6D00))
                                ),
                                radius = ringRadius,
                                center = Offset(cx, cy),
                                style = Stroke(width = ringStroke * 1.1f)
                            )
                        }
                        drawCircle(
                            color = Color(0xFFFF6D00).copy(alpha = 0.16f + 0.2f * (breath - 0.92f)),
                            radius = ringRadius * 1.02f,
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 2.4f)
                        )
                    }
                    AvatarFrameStyle.LASER_SCAN -> {
                        drawCircle(
                            color = Color(0xFF00E5FF).copy(alpha = 0.6f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.035f)
                        )
                        val scanY = cy - ringRadius + (2f * ringRadius) * phase
                        drawLine(
                            color = Color(0xFF00E5FF).copy(alpha = 0.9f),
                            start = Offset(cx - ringRadius * 0.92f, scanY),
                            end = Offset(cx + ringRadius * 0.92f, scanY),
                            strokeWidth = outer * 0.05f,
                            cap = StrokeCap.Round
                        )
                    }
                    AvatarFrameStyle.PARTICLE_DUST -> {
                        drawCircle(
                            color = Color(0xFF9E9E9E).copy(alpha = 0.30f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.03f)
                        )
                        repeat(12) { i ->
                            val a = Math.toRadians((i * 30f + angle * 0.4f).toDouble())
                            val rr = ringRadius * (0.98f + 0.05f * sin(phase * 2 * Math.PI + i))
                            val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 1.3)).toFloat()
                            drawCircle(
                                color = Color.White.copy(alpha = twinkle),
                                radius = outer * (0.03f + 0.02f * twinkle),
                                center = Offset(cx + (cos(a) * rr).toFloat(), cy + (sin(a) * rr).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.HEARTBEAT -> {
                        val beat = (0.5f + 0.5f * sin(phase * 4 * Math.PI)).toFloat()
                        val r = ringRadius * (0.94f + 0.10f * beat)
                        drawCircle(
                            color = Color(0xFFFF1744).copy(alpha = 0.9f),
                            radius = r,
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 0.9f)
                        )
                        drawCircle(
                            color = Color(0xFFFF1744).copy(alpha = 0.28f * (1f - beat)),
                            radius = r * 1.14f,
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 1.8f)
                        )
                    }
                    AvatarFrameStyle.VINYL -> {
                        drawCircle(
                            color = Color(0xFF212121),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 1.3f)
                        )
                        rotate(angle, pivot = Offset(cx, cy)) {
                            repeat(24) { i ->
                                val a = Math.toRadians((i * 15f).toDouble())
                                drawLine(
                                    color = Color.White.copy(alpha = 0.55f),
                                    start = Offset(cx + (cos(a) * ringRadius * 0.86f).toFloat(), cy + (sin(a) * ringRadius * 0.86f).toFloat()),
                                    end = Offset(cx + (cos(a) * ringRadius * 1.06f).toFloat(), cy + (sin(a) * ringRadius * 1.06f).toFloat()),
                                    strokeWidth = outer * 0.03f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        repeat(2) { i ->
                            val a = Math.toRadians((angle * 1.6f + i * 180f).toDouble())
                            drawCircle(
                                color = Color(0xFFFFD54F),
                                radius = outer * 0.05f,
                                center = Offset(cx + (cos(a) * ringRadius).toFloat(), cy + (sin(a) * ringRadius).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.HOLOGRAM -> {
                        rotate(angle, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFFF9AA2), Color(0xFFFFDAC1), Color(0xFFB5EAD7),
                                        Color(0xFFC7CEEA), Color(0xFFE2B6FF), Color(0xFFFF9AA2)
                                    )
                                ),
                                radius = ringRadius * (0.96f + 0.04f * phase),
                                center = Offset(cx, cy),
                                style = Stroke(width = ringStroke * 1.2f)
                            )
                        }
                    }
                    AvatarFrameStyle.GOLD_SEAL -> {
                        drawCircle(
                            brush = Brush.linearGradient(listOf(Color(0xFFFFE082), Color(0xFFC9A227))),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = ringStroke * 1.1f)
                        )
                        rotate(angle * 0.6f, pivot = Offset(cx, cy)) {
                            repeat(4) { i ->
                                val a = Math.toRadians((i * 90f).toDouble())
                                drawCircle(
                                    color = Color(0xFFFFF3C4),
                                    radius = outer * 0.065f,
                                    center = Offset(cx + (cos(a) * ringRadius).toFloat(), cy + (sin(a) * ringRadius).toFloat())
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.NONE -> Unit
                }
            }
        }

        if (avatarUrl.isNullOrBlank()) {
            if (fallback != null) {
                fallback()
            } else {
                Box(
                    modifier = Modifier
                        .size(inner)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            }
        } else {
            AsyncImage(
                model = rememberOptimizedAsyncImageModel(rawUrl = avatarUrl, sizePx = 156, targetCdnSize = "150"),
                contentDescription = "头像",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(inner)
                    .clip(CircleShape)
            )
        }
    }
}
