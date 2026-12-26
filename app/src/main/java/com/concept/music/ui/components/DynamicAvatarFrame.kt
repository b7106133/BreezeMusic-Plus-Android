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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.concept.music.ui.theme.softClickable
import kotlin.math.cos
import kotlin.math.sin

/**
 * 动态头像挂件：仿酷狗头像装饰的 22 款动态边框（默认黑胶唱片）。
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
    GOLD_SEAL("金印"),
    DIAMOND("钻石棱镜"),
    COMET("彗星尾"),
    BUBBLE("气泡"),
    GALAXY("银河旋涡"),
    AURORA_WAVE("极光波纹"),
    RUNES("符环"),
    PRISM("棱镜折射"),
    SNOW("飘雪"),
    ELECTRIC("电弧"),
    RAINBOW("彩虹环"),
    NEBULA("星云"),
    PLASMA("等离子"),
    GOLD_RAIN("金雨"),
    WAVE_RING("音浪"),
    HOLO_SHARD("全息碎片"),
    SPIRIT_FIRE("幽灵火"),
    RIBBON("极光丝带"),
    GRID_PULSE("脉冲网格"),
    ORBIT_DOTS("双星轨道"),
    LIGHTNING_BALL("闪电球"),
    PETAL("花瓣"),
    RIPPLE("同心涟漪"),
    GHOST_VEIL("幽幕"),
    SPARKLE("钻石闪"),
    CHRISTMAS("圣诞树"),
    SNOWMAN("雪人"),
    FIREWORK("烟花"),
    RED_PACKET("红包"),
    RAIN_DROPS("细雨"),
    STORM_WIND("风雨"),
    THUNDER_STORM("雷电"),
    SNOWFALL("飘雪"),
    GALE("疾风"),
    CYCLONE("旋风"),
    RAINBOW_ARC("彩虹桥"),
    MIST("薄雾"),
    SUN_RAYS("阳光"),
    HAIL("冰雹");

    val isAnimated: Boolean get() = this != NONE
}

/** 挂件选择持久化（按账号无关，全局一份）。 */
object AvatarFrameStore {
    private const val PREF = "concept_avatar_frame"
    private const val KEY = "style"
    private const val KEY_SCALE = "scale"

    val style = mutableStateOf(AvatarFrameStyle.VINYL)

    /** 挂件绘制尺度：1.0 = 贴边，1.6 = 明显外扩（默认 1.22，解决“挂件不够明显”） */
    val scale = mutableStateOf(1.22f)

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val raw = p.getString(KEY, null)
        style.value = AvatarFrameStyle.entries.firstOrNull { it.name == raw } ?: AvatarFrameStyle.VINYL
        scale.value = p.getFloat(KEY_SCALE, 1.22f).coerceIn(1f, 1.6f)
    }

    fun set(context: Context, next: AvatarFrameStyle) {
        style.value = next
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putString(KEY, next.name).apply()
    }

    fun setScale(context: Context, value: Float) {
        val v = value.coerceIn(1f, 1.6f)
        scale.value = v
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putFloat(KEY_SCALE, v).apply()
    }

    /** 重置为出厂：黑胶挂件 + 默认尺度 */
    fun reset(context: Context) {
        style.value = AvatarFrameStyle.VINYL
        scale.value = 1.22f
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

@Composable
fun DynamicAvatar(
    avatarUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    style: AvatarFrameStyle = AvatarFrameStore.style.value,
    emphasis: Float = AvatarFrameStore.scale.value,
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

    val inner = if (style.isAnimated) size * 0.74f else size

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (style.isAnimated) {
            Canvas(modifier = Modifier.size(size * emphasis.coerceIn(1f, 1.6f))) {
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
                    AvatarFrameStyle.DIAMOND -> {
                        drawCircle(
                            color = Color(0xFFB3E5FC).copy(alpha = 0.45f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.03f)
                        )
                        rotate(angle, pivot = Offset(cx, cy)) {
                            repeat(4) { i ->
                                val a = Math.toRadians((i * 90f).toDouble())
                                val px = cx + (cos(a) * ringRadius).toFloat()
                                val py = cy + (sin(a) * ringRadius).toFloat()
                                val d = outer * 0.09f
                                drawLine(Color.White, Offset(px, py - d), Offset(px + d * 0.7f, py), strokeWidth = outer * 0.035f)
                                drawLine(Color.White, Offset(px + d * 0.7f, py), Offset(px, py + d), strokeWidth = outer * 0.035f)
                                drawLine(Color(0xFF81D4FA), Offset(px, py + d), Offset(px - d * 0.7f, py), strokeWidth = outer * 0.035f)
                                drawLine(Color(0xFF81D4FA), Offset(px - d * 0.7f, py), Offset(px, py - d), strokeWidth = outer * 0.035f)
                            }
                        }
                    }
                    AvatarFrameStyle.COMET -> {
                        drawCircle(
                            color = Color(0xFF90CAF9).copy(alpha = 0.28f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.025f)
                        )
                        val a = Math.toRadians(angle.toDouble())
                        val headX = cx + (cos(a) * ringRadius).toFloat()
                        val headY = cy + (sin(a) * ringRadius).toFloat()
                        repeat(6) { j ->
                            val ta = Math.toRadians((angle - j * 9f).toDouble())
                            drawCircle(
                                color = Color(0xFFE3F2FD).copy(alpha = 0.55f - j * 0.08f),
                                radius = outer * (0.055f - j * 0.007f),
                                center = Offset(cx + (cos(ta) * ringRadius).toFloat(), cy + (sin(ta) * ringRadius).toFloat())
                            )
                        }
                        drawCircle(color = Color.White, radius = outer * 0.07f, center = Offset(headX, headY))
                    }
                    AvatarFrameStyle.BUBBLE -> {
                        drawCircle(
                            color = Color(0xFF80DEEA).copy(alpha = 0.35f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.028f)
                        )
                        repeat(8) { i ->
                            val base = i * 45f
                            val t = (phase + i * 0.13f) % 1f
                            val a = Math.toRadians((base + t * 25f).toDouble())
                            val r = ringRadius * (0.98f + 0.06f * t)
                            drawCircle(
                                color = Color(0xFFB2EBF2).copy(alpha = 0.75f - 0.55f * t),
                                radius = outer * (0.05f + 0.03f * (1f - t)),
                                center = Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat()),
                                style = Stroke(width = outer * 0.012f)
                            )
                        }
                    }
                    AvatarFrameStyle.GALAXY -> {
                        rotate(-angle * 0.7f, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.sweepGradient(listOf(Color(0xFF311B92), Color(0xFF7C4DFF), Color(0xFF00BCD4), Color(0xFF311B92))),
                                radius = ringRadius,
                                center = Offset(cx, cy),
                                style = Stroke(width = ringStroke * 1.1f)
                            )
                            repeat(14) { i ->
                                val a = Math.toRadians((i * 25.7f).toDouble())
                                val rr = ringRadius * (0.72f + 0.05f * (i % 5))
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.35f + 0.4f * ((i % 3) / 3f)),
                                    radius = outer * 0.022f,
                                    center = Offset(cx + (cos(a) * rr).toFloat(), cy + (sin(a) * rr).toFloat())
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.AURORA_WAVE -> {
                        repeat(3) { i ->
                            val p = ((phase + i * 0.33f) % 1f)
                            drawCircle(
                                color = listOf(Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFFB388FF))[i].copy(alpha = 0.75f - 0.5f * p),
                                radius = ringRadius * (0.86f + 0.24f * p),
                                center = Offset(cx, cy),
                                style = Stroke(width = outer * 0.05f * (1f - 0.4f * p))
                            )
                        }
                    }
                    AvatarFrameStyle.RUNES -> {
                        drawCircle(
                            color = Color(0xFFFFD54F).copy(alpha = 0.30f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        rotate(angle * 0.5f, pivot = Offset(cx, cy)) {
                            repeat(12) { i ->
                                val a = Math.toRadians((i * 30f).toDouble())
                                val lit = 0.25f + 0.75f * (0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 0.9)).toFloat()
                                val r0 = ringRadius - outer * 0.09f
                                val r1 = ringRadius + outer * 0.09f
                                drawLine(
                                    color = Color(0xFFFFE082).copy(alpha = lit),
                                    start = Offset(cx + (cos(a) * r0).toFloat(), cy + (sin(a) * r0).toFloat()),
                                    end = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                                    strokeWidth = outer * 0.035f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.PRISM -> {
                        rotate(angle, pivot = Offset(cx, cy)) {
                            val colors = listOf(
                                Color(0xFFFF5252), Color(0xFFFFAB40), Color(0xFFFFEB3B),
                                Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFF7C4DFF)
                            )
                            colors.forEachIndexed { i, c ->
                                drawArc(
                                    color = c.copy(alpha = 0.9f),
                                    startAngle = i * 60f,
                                    sweepAngle = 56f,
                                    useCenter = false,
                                    topLeft = Offset(cx - ringRadius, cy - ringRadius),
                                    size = Size(ringRadius * 2, ringRadius * 2),
                                    style = Stroke(width = ringStroke, cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.SNOW -> {
                        drawCircle(
                            color = Color(0xFFE1F5FE).copy(alpha = 0.30f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.025f)
                        )
                        repeat(10) { i ->
                            val base = i * 36f
                            val t = (phase + i * 0.17f) % 1f
                            val a = Math.toRadians((base + t * 18f).toDouble())
                            val r = ringRadius * (1.04f - 0.22f * t)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.9f - 0.7f * t),
                                radius = outer * 0.035f,
                                center = Offset(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.ELECTRIC -> {
                        drawCircle(
                            color = Color(0xFF00E5FF).copy(alpha = 0.35f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.025f)
                        )
                        repeat(2) { arcIdx ->
                            val startA = Math.toRadians((angle + arcIdx * 180f).toDouble())
                            var prev = Offset(cx + (cos(startA) * ringRadius).toFloat(), cy + (sin(startA) * ringRadius).toFloat())
                            repeat(5) { k ->
                                val a = Math.toRadians((angle + arcIdx * 180f + (k + 1) * 9f).toDouble())
                                val jitter = 1f + 0.06f * sin(phase * 8 * Math.PI + k).toFloat()
                                val pt = Offset(
                                    cx + (cos(a) * ringRadius * jitter).toFloat(),
                                    cy + (sin(a) * ringRadius * jitter).toFloat()
                                )
                                drawLine(
                                    color = Color(0xFF84FFFF).copy(alpha = 0.95f - k * 0.12f),
                                    start = prev,
                                    end = pt,
                                    strokeWidth = outer * (0.045f - k * 0.005f),
                                    cap = StrokeCap.Round
                                )
                                prev = pt
                            }
                        }
                    }
                    AvatarFrameStyle.RAINBOW -> {
                        rotate(angle, pivot = Offset(cx, cy)) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(
                                        Color(0xFFFF5252), Color(0xFFFFAB40), Color(0xFFFFEB3B),
                                        Color(0xFF69F0AE), Color(0xFF40C4FF), Color(0xFF7C4DFF), Color(0xFFFF5252)
                                    )
                                ),
                                radius = ringRadius,
                                center = Offset(cx, cy),
                                style = Stroke(width = ringStroke * 1.15f)
                            )
                        }
                    }
                    AvatarFrameStyle.NEBULA -> {
                        rotate(angle * 0.35f, pivot = Offset(cx, cy)) {
                            repeat(3) { i ->
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF), Color(0xFFFF4081))[i].copy(alpha = 0.55f - i * 0.12f),
                                            Color.Transparent
                                        ),
                                        center = Offset(
                                            cx + (cos(Math.toRadians((angle + i * 120f).toDouble())) * ringRadius * 0.55f).toFloat(),
                                            cy + (sin(Math.toRadians((angle + i * 120f).toDouble())) * ringRadius * 0.55f).toFloat()
                                        ),
                                        radius = ringRadius * (0.95f - i * 0.15f)
                                    ),
                                    radius = ringRadius * (0.95f - i * 0.15f),
                                    center = Offset(
                                        cx + (cos(Math.toRadians((angle + i * 120f).toDouble())) * ringRadius * 0.55f).toFloat(),
                                        cy + (sin(Math.toRadians((angle + i * 120f).toDouble())) * ringRadius * 0.55f).toFloat()
                                    )
                                )
                            }
                        }
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.018f)
                        )
                    }
                    AvatarFrameStyle.PLASMA -> {
                        repeat(2) { i ->
                            val p = ((phase + i * 0.5f) % 1f)
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    listOf(Color(0xFF00E5FF), Color(0xFFAA00FF), Color(0xFF00E5FF))
                                ),
                                radius = ringRadius * (0.72f + 0.26f * p),
                                center = Offset(cx, cy),
                                style = Stroke(width = outer * 0.06f * (1f - p * 0.5f))
                            )
                        }
                        repeat(6) { i ->
                            val a = Math.toRadians((angle * 1.6f + i * 60f).toDouble())
                            drawCircle(
                                color = Color(0xFF84FFFF).copy(alpha = 0.9f),
                                radius = outer * 0.026f,
                                center = Offset(cx + (cos(a) * ringRadius).toFloat(), cy + (sin(a) * ringRadius).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.GOLD_RAIN -> {
                        drawCircle(
                            color = Color(0xFFFFD54F).copy(alpha = 0.30f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.028f)
                        )
                        repeat(12) { i ->
                            val t = (phase + i * 0.083f) % 1f
                            val x = cx + (((i * 37 % 100) / 100f - 0.5f) * ringRadius * 1.5f) + (sin(t * 6.28f + i).toFloat() * outer * 0.03f)
                            val y = cy - outer + t * outer * 2f
                            drawLine(
                                color = Color(0xFFFFE082).copy(alpha = 0.85f - 0.6f * t),
                                start = Offset(x, y),
                                end = Offset(x, y + outer * 0.09f),
                                strokeWidth = outer * 0.018f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    AvatarFrameStyle.WAVE_RING -> {
                        drawCircle(
                            color = Color(0xFF69F0AE).copy(alpha = 0.28f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        repeat(28) { i ->
                            val a = Math.toRadians((i * (360f / 28f)).toDouble())
                            val level = 0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 0.55).toFloat()
                            val inner = ringRadius - outer * (0.03f + 0.10f * level)
                            val outerR = ringRadius + outer * (0.03f + 0.10f * level)
                            drawLine(
                                color = Color(0xFFB9F6CA).copy(alpha = 0.55f + 0.4f * level),
                                start = Offset(cx + (cos(a) * inner).toFloat(), cy + (sin(a) * inner).toFloat()),
                                end = Offset(cx + (cos(a) * outerR).toFloat(), cy + (sin(a) * outerR).toFloat()),
                                strokeWidth = outer * 0.03f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    AvatarFrameStyle.HOLO_SHARD -> {
                        drawCircle(
                            color = Color(0xFFB2EBF2).copy(alpha = 0.22f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        rotate(-angle * 0.8f, pivot = Offset(cx, cy)) {
                            repeat(5) { i ->
                                val a = Math.toRadians((i * 72f).toDouble())
                                val r0 = ringRadius * 0.62f
                                val r1 = ringRadius * 1.02f
                                val half = Math.toRadians(14.0)
                                val p1 = Offset(cx + (cos(a - half) * r0).toFloat(), cy + (sin(a - half) * r0).toFloat())
                                val p2 = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat())
                                val p3 = Offset(cx + (cos(a + half) * r0).toFloat(), cy + (sin(a + half) * r0).toFloat())
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); close()
                                }
                                drawPath(
                                    path,
                                    brush = Brush.linearGradient(
                                        listOf(Color(0xFF80DEEA).copy(alpha = 0.55f), Color(0xFFE1F5FE).copy(alpha = 0.15f)),
                                        start = p1, end = p2
                                    )
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.SPIRIT_FIRE -> {
                        repeat(10) { i ->
                            val a = Math.toRadians((i * 36f + angle * 0.6f).toDouble())
                            val flick = 0.6f + 0.4f * sin(phase * 2 * Math.PI + i * 1.3).toFloat()
                            val rr = ringRadius * (0.94f + 0.06f * flick)
                            val rBase = outer * 0.05f * flick
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFF64DD17), Color(0xFF00BFA5).copy(alpha = 0.25f), Color.Transparent),
                                    center = Offset(cx + (cos(a) * rr).toFloat(), cy + (sin(a) * rr).toFloat()),
                                    radius = rBase * 2.6f
                                ),
                                radius = rBase * 2.6f,
                                center = Offset(cx + (cos(a) * rr).toFloat(), cy + (sin(a) * rr).toFloat())
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f * flick),
                                radius = rBase * 0.5f,
                                center = Offset(cx + (cos(a) * rr).toFloat(), cy + (sin(a) * rr).toFloat())
                            )
                        }
                    }
                    AvatarFrameStyle.RIBBON -> {
                        rotate(angle, pivot = Offset(cx, cy)) {
                            val colors = listOf(Color(0xFF00E5FF), Color(0xFF69F0AE), Color(0xFFB388FF), Color(0xFF00E5FF))
                            drawCircle(
                                brush = Brush.sweepGradient(colors),
                                radius = ringRadius * 0.94f,
                                center = Offset(cx, cy),
                                style = Stroke(width = outer * 0.05f, cap = StrokeCap.Round)
                            )
                            drawCircle(
                                brush = Brush.sweepGradient(colors.reversed()),
                                radius = ringRadius * 0.72f,
                                center = Offset(cx, cy),
                                style = Stroke(width = outer * 0.028f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    AvatarFrameStyle.GRID_PULSE -> {
                        drawCircle(
                            color = Color(0xFF40C4FF).copy(alpha = 0.22f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.018f)
                        )
                        repeat(3) { ring ->
                            val p = ((phase + ring * 0.33f) % 1f)
                            drawCircle(
                                color = Color(0xFF40C4FF).copy(alpha = 0.55f * (1f - p)),
                                radius = ringRadius * (0.35f + 0.7f * p),
                                center = Offset(cx, cy),
                                style = Stroke(width = outer * 0.03f * (1f - 0.6f * p))
                            )
                        }
                        rotate(angle * 0.4f, pivot = Offset(cx, cy)) {
                            repeat(8) { i ->
                                val a = Math.toRadians((i * 45f).toDouble())
                                val lit = 0.3f + 0.7f * (0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 0.8)).toFloat()
                                drawCircle(
                                    color = Color(0xFF84FFFF).copy(alpha = lit),
                                    radius = outer * 0.028f,
                                    center = Offset(cx + (cos(a) * ringRadius).toFloat(), cy + (sin(a) * ringRadius).toFloat())
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.ORBIT_DOTS -> {
                        drawCircle(
                            color = Color(0xFF90CAF9).copy(alpha = 0.30f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        repeat(2) { i ->
                            val dir = if (i == 0) 1f else -1f
                            val a = Math.toRadians((angle * dir + i * 180f).toDouble())
                            val rr = ringRadius * (0.78f + 0.22f * i)
                            val px = cx + (cos(a) * rr).toFloat()
                            val py = cy + (sin(a) * rr).toFloat()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color(0xFF448AFF).copy(alpha = 0.55f), Color.Transparent),
                                    center = Offset(px, py),
                                    radius = outer * 0.22f
                                ),
                                radius = outer * 0.22f,
                                center = Offset(px, py)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = outer * 0.055f,
                                center = Offset(px, py)
                            )
                        }
                        drawCircle(
                            color = Color(0xFFE3F2FD).copy(alpha = 0.75f),
                            radius = outer * 0.07f,
                            center = Offset(cx, cy)
                        )
                    }
                    AvatarFrameStyle.LIGHTNING_BALL -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFF59D).copy(alpha = 0.35f), Color(0xFF00E5FF).copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = ringRadius * 1.05f
                            ),
                            radius = ringRadius * 1.05f,
                            center = Offset(cx, cy)
                        )
                        repeat(4) { i ->
                            val start = Math.toRadians((angle * 1.7f + i * 90f).toDouble())
                            var prev = Offset(
                                cx + (cos(start) * ringRadius * 0.35f).toFloat(),
                                cy + (sin(start) * ringRadius * 0.35f).toFloat()
                            )
                            repeat(4) { k ->
                                val a = Math.toRadians((angle * 1.7f + i * 90f + (k + 1) * 11f).toDouble())
                                val rr = ringRadius * (0.35f + 0.18f * (k + 1))
                                val jitter = 1f + 0.08f * sin(phase * 9 * Math.PI + k + i).toFloat()
                                val pt = Offset(
                                    cx + (cos(a) * rr * jitter).toFloat(),
                                    cy + (sin(a) * rr * jitter).toFloat()
                                )
                                drawLine(
                                    color = Color(0xFFFFF176).copy(alpha = 0.9f - k * 0.15f),
                                    start = prev,
                                    end = pt,
                                    strokeWidth = outer * (0.035f - k * 0.005f),
                                    cap = StrokeCap.Round
                                )
                                prev = pt
                            }
                        }
                    }
                    AvatarFrameStyle.PETAL -> {
                        drawCircle(
                            color = Color(0xFFFFB3C1).copy(alpha = 0.28f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.022f)
                        )
                        rotate(angle * 0.5f, pivot = Offset(cx, cy)) {
                            repeat(8) { i ->
                                val a = Math.toRadians((i * 45f).toDouble())
                                val px = cx + (cos(a) * ringRadius).toFloat()
                                val py = cy + (sin(a) * ringRadius).toFloat()
                                val sway = sin(phase * 2 * Math.PI + i * 0.7).toFloat() * outer * 0.05f
                                drawOval(
                                    brush = Brush.radialGradient(
                                        listOf(Color(0xFFFFCDD2).copy(alpha = 0.9f), Color(0xFFF48FB1).copy(alpha = 0.25f)),
                                        center = Offset(px + sway, py),
                                        radius = outer * 0.10f
                                    ),
                                    topLeft = Offset(px - outer * 0.075f + sway, py - outer * 0.045f),
                                    size = androidx.compose.ui.geometry.Size(outer * 0.15f, outer * 0.09f)
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.RIPPLE -> {
                        repeat(4) { i ->
                            val t = ((phase + i * 0.25f) % 1f)
                            drawCircle(
                                color = Color(0xFF80D8FF).copy(alpha = 0.55f * (1f - t)),
                                radius = ringRadius * (0.30f + 0.72f * t),
                                center = Offset(cx, cy),
                                style = Stroke(width = outer * 0.045f * (1f - 0.7f * t))
                            )
                        }
                        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = outer * 0.05f, center = Offset(cx, cy))
                    }
                    AvatarFrameStyle.GHOST_VEIL -> {
                        rotate(angle * 0.3f, pivot = Offset(cx, cy)) {
                            repeat(3) { i ->
                                val sweep = 70f + i * 10f
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(Color.Transparent, Color(0xFFB39DDB).copy(alpha = 0.5f - i * 0.12f), Color.Transparent)
                                    ),
                                    startAngle = i * 120f + angle * 0.5f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    topLeft = Offset(cx - ringRadius * (0.98f - i * 0.08f), cy - ringRadius * (0.98f - i * 0.08f)),
                                    size = androidx.compose.ui.geometry.Size(ringRadius * 2 * (0.98f - i * 0.08f), ringRadius * 2 * (0.98f - i * 0.08f)),
                                    style = Stroke(width = outer * 0.09f)
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.SPARKLE -> {
                        drawCircle(
                            color = Color(0xFFB2EBF2).copy(alpha = 0.22f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.018f)
                        )
                        repeat(10) { i ->
                            val a = Math.toRadians((i * 36f + angle * 0.45f).toDouble())
                            val rr = ringRadius * if (i % 2 == 0) 0.98f else 0.72f
                            val px = cx + (cos(a) * rr).toFloat()
                            val py = cy + (sin(a) * rr).toFloat()
                            val flick = 0.35f + 0.65f * (0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 1.2)).toFloat()
                            val arm = outer * 0.075f * flick
                            drawLine(Color.White.copy(alpha = flick), Offset(px - arm, py), Offset(px + arm, py), strokeWidth = outer * 0.018f, cap = StrokeCap.Round)
                            drawLine(Color.White.copy(alpha = flick), Offset(px, py - arm), Offset(px, py + arm), strokeWidth = outer * 0.018f, cap = StrokeCap.Round)
                            drawCircle(color = Color(0xFFE0F7FA).copy(alpha = flick), radius = outer * 0.022f, center = Offset(px, py))
                        }
                    }
                    AvatarFrameStyle.CHRISTMAS -> {
                        // 底部雪地 + 三层树冠 + 顶部星 + 彩灯
                        drawCircle(
                            color = Color(0xFFE8F5E9).copy(alpha = 0.18f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        val treeGreen = Color(0xFF2E7D32)
                        val layers = listOf(0.95f to 0.34f, 0.72f to 0.30f, 0.50f to 0.26f)
                        layers.forEachIndexed { i, pair ->
                            val r = ringRadius * pair.first * 0.62f
                            val yTop = cy + ringRadius * (0.55f - 0.34f * (i + 1))
                            val yBottom = cy + ringRadius * (0.62f - 0.30f * i)
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(cx, yTop)
                                lineTo(cx + r, yBottom)
                                lineTo(cx - r, yBottom)
                                close()
                            }
                            drawPath(path, treeGreen.copy(alpha = 0.85f - i * 0.06f))
                        }
                        // 彩灯
                        repeat(9) { i ->
                            val lit = 0.4f + 0.6f * (0.5f + 0.5f * sin(phase * 2 * Math.PI + i * 0.9)).toFloat()
                            val a = Math.toRadians((i * 40f - 90f).toDouble())
                            val rr = ringRadius * 0.42f * (0.55f + (i % 3) * 0.18f)
                            drawCircle(
                                color = listOf(Color(0xFFFFD54F), Color(0xFFFF5252), Color(0xFF40C4FF))[i % 3].copy(alpha = lit),
                                radius = outer * 0.028f,
                                center = Offset(cx + (cos(a) * rr).toFloat(), cy + ringRadius * 0.2f + (sin(a) * rr * 0.5f).toFloat())
                            )
                        }
                        // 顶部星
                        val starY = cy - ringRadius * 0.62f
                        val starR = outer * 0.07f * (0.85f + 0.15f * sin(phase * 6).toFloat())
                        drawCircle(color = Color(0xFFFFEB3B), radius = starR, center = Offset(cx, starY))
                        drawCircle(color = Color(0xFFFFF59D).copy(alpha = 0.45f), radius = starR * 2.1f, center = Offset(cx, starY))
                    }
                    AvatarFrameStyle.SNOWMAN -> {
                        drawCircle(
                            color = Color(0xFFE3F2FD).copy(alpha = 0.16f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        val body = Color(0xFFFAFAFA)
                        drawCircle(color = body.copy(alpha = 0.92f), radius = ringRadius * 0.34f, center = Offset(cx, cy + ringRadius * 0.42f))
                        drawCircle(color = body.copy(alpha = 0.96f), radius = ringRadius * 0.24f, center = Offset(cx, cy - ringRadius * 0.06f))
                        // 眼睛 + 鼻子 + 扣子
                        drawCircle(color = Color(0xFF263238), radius = outer * 0.022f, center = Offset(cx - outer * 0.075f, cy - ringRadius * 0.12f))
                        drawCircle(color = Color(0xFF263238), radius = outer * 0.022f, center = Offset(cx + outer * 0.075f, cy - ringRadius * 0.12f))
                        val noseY = cy - ringRadius * 0.03f
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx, noseY - outer * 0.02f)
                            lineTo(cx + outer * 0.11f, noseY)
                            lineTo(cx, noseY + outer * 0.02f)
                            close()
                        }
                        drawPath(path, Color(0xFFFF7043))
                        repeat(3) { i ->
                            drawCircle(
                                color = Color(0xFF455A64),
                                radius = outer * 0.022f,
                                center = Offset(cx, cy + ringRadius * (0.28f + i * 0.16f))
                            )
                        }
                        // 围巾随相位轻摆
                        drawLine(
                            color = Color(0xFFE53935),
                            start = Offset(cx - ringRadius * 0.22f, cy + ringRadius * 0.10f),
                            end = Offset(cx + ringRadius * 0.22f, cy + ringRadius * 0.10f),
                            strokeWidth = outer * 0.06f,
                            cap = StrokeCap.Round
                        )
                    }
                    AvatarFrameStyle.FIREWORK -> {
                        val burst = 0.55f + 0.45f * (0.5f + 0.5f * sin(phase * 2 * Math.PI).toFloat())
                        repeat(14) { i ->
                            val a = Math.toRadians((i * (360f / 14f) + angle * 0.2f).toDouble())
                            val len = ringRadius * (0.45f + 0.5f * burst)
                            val startR = ringRadius * 0.18f
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color(0xFFFFD54F).copy(alpha = 0.95f * burst),
                                        Color(0xFFFF7043).copy(alpha = 0.10f)
                                    ),
                                    start = Offset(cx + (cos(a) * startR).toFloat(), cy + (sin(a) * startR).toFloat()),
                                    end = Offset(cx + (cos(a) * len).toFloat(), cy + (sin(a) * len).toFloat())
                                ),
                                start = Offset(cx + (cos(a) * startR).toFloat(), cy + (sin(a) * startR).toFloat()),
                                end = Offset(cx + (cos(a) * len).toFloat(), cy + (sin(a) * len).toFloat()),
                                strokeWidth = outer * 0.03f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color(0xFFFFF176).copy(alpha = 0.9f * burst),
                                radius = outer * 0.026f,
                                center = Offset(cx + (cos(a) * len).toFloat(), cy + (sin(a) * len).toFloat())
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.7f), Color.Transparent),
                                center = Offset(cx, cy), radius = outer * 0.30f
                            ),
                            radius = outer * 0.30f,
                            center = Offset(cx, cy)
                        )
                    }
                    AvatarFrameStyle.RED_PACKET -> {
                        drawCircle(
                            color = Color(0xFFFFCDD2).copy(alpha = 0.20f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        rotate(sin(phase * 2 * Math.PI).toFloat() * 6f, pivot = Offset(cx, cy)) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(Color(0xFFE53935), Color(0xFFB71C1C))),
                                topLeft = Offset(cx - ringRadius * 0.46f, cy - ringRadius * 0.58f),
                                size = androidx.compose.ui.geometry.Size(ringRadius * 0.92f, ringRadius * 1.16f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(outer * 0.12f, outer * 0.12f)
                            )
                            // 金色封口 + 福字圆章
                            drawRoundRect(
                                color = Color(0xFFFFD54F).copy(alpha = 0.92f),
                                topLeft = Offset(cx - ringRadius * 0.46f, cy - ringRadius * 0.30f),
                                size = androidx.compose.ui.geometry.Size(ringRadius * 0.92f, outer * 0.05f)
                            )
                            drawCircle(
                                color = Color(0xFFFFD54F),
                                radius = ringRadius * 0.20f,
                                center = Offset(cx, cy + ringRadius * 0.20f)
                            )
                            drawCircle(
                                color = Color(0xFFB71C1C),
                                radius = ringRadius * 0.11f,
                                center = Offset(cx, cy + ringRadius * 0.20f)
                            )
                        }
                    }
                    AvatarFrameStyle.RAIN_DROPS -> {
                        // 细雨：一圈内落下的细密雨丝，落地处泛起小水花
                        drawCircle(
                            color = Color(0xFF64B5F6).copy(alpha = 0.14f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.015f)
                        )
                        repeat(18) { i ->
                            val t = ((phase + i * 0.137f) % 1f)
                            val x = cx + (((i * 53) % 100) / 100f - 0.5f) * ringRadius * 1.5f
                            val yTop = cy - ringRadius * 0.95f + t * ringRadius * 1.75f
                            val len = ringRadius * (0.16f + 0.08f * (i % 3))
                            drawLine(
                                color = Color(0xFF90CAF9).copy(alpha = 0.30f + 0.45f * (1f - t)),
                                start = Offset(x, yTop),
                                end = Offset(x - ringRadius * 0.03f, yTop + len),
                                strokeWidth = outer * 0.022f,
                                cap = StrokeCap.Round
                            )
                            if (t > 0.82f) {
                                drawCircle(
                                    color = Color(0xFFB3E5FC).copy(alpha = 0.35f),
                                    radius = outer * 0.03f * (t - 0.82f) / 0.18f,
                                    center = Offset(x, yTop + len + outer * 0.02f),
                                    style = Stroke(width = outer * 0.012f)
                                )
                            }
                        }
                    }
                    AvatarFrameStyle.STORM_WIND -> {
                        // 风雨：斜雨 + 被吹动的风纹
                        drawCircle(
                            color = Color(0xFF4FC3F7).copy(alpha = 0.16f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        repeat(14) { i ->
                            val t = ((phase * 1.6f + i * 0.12f) % 1f)
                            val x = cx - ringRadius + t * ringRadius * 2f
                            val y = cy - ringRadius * 0.7f + ((i * 37) % 100) / 100f * ringRadius * 1.4f
                            drawLine(
                                color = Color(0xFF81D4FA).copy(alpha = 0.55f * (1f - t * 0.4f)),
                                start = Offset(x, y),
                                end = Offset(x - ringRadius * 0.20f, y + ringRadius * 0.18f),
                                strokeWidth = outer * 0.022f,
                                cap = StrokeCap.Round
                            )
                        }
                        repeat(3) { k ->
                            val wob = sin(phase * 2 * Math.PI + k).toFloat()
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(cx - ringRadius * 0.7f, cy + ringRadius * (0.35f + k * 0.22f))
                                cubicTo(
                                    cx - ringRadius * 0.2f, cy + ringRadius * (0.2f + k * 0.22f) + wob * outer * 0.05f,
                                    cx + ringRadius * 0.2f, cy + ringRadius * (0.5f + k * 0.22f) - wob * outer * 0.05f,
                                    cx + ringRadius * 0.7f, cy + ringRadius * (0.3f + k * 0.22f)
                                )
                            }
                            drawPath(
                                path,
                                Color(0xFFB3E5FC).copy(alpha = 0.30f + 0.12f * k),
                                style = Stroke(width = outer * 0.02f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    AvatarFrameStyle.THUNDER_STORM -> {
                        // 雷电：暗云 + 折线闪电 + 整环闪光
                        val flash = if ((phase * 6f % 1f) < 0.18f) 1f else 0.25f
                        drawCircle(
                            color = Color(0xFFFFF176).copy(alpha = 0.18f * flash),
                            radius = ringRadius * 1.02f,
                            center = Offset(cx, cy)
                        )
                        repeat(3) { k ->
                            drawCircle(
                                color = Color(0xFF546E7A).copy(alpha = 0.55f),
                                radius = ringRadius * (0.30f - k * 0.04f),
                                center = Offset(cx - ringRadius * (0.22f - k * 0.18f), cy - ringRadius * 0.42f + k * outer * 0.03f)
                            )
                        }
                        val bolt = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx + ringRadius * 0.06f, cy - ringRadius * 0.30f)
                            lineTo(cx - ringRadius * 0.10f, cy + ringRadius * 0.02f)
                            lineTo(cx + ringRadius * 0.02f, cy + ringRadius * 0.02f)
                            lineTo(cx - ringRadius * 0.08f, cy + ringRadius * 0.44f)
                            lineTo(cx + ringRadius * 0.16f, cy - ringRadius * 0.04f)
                            lineTo(cx + ringRadius * 0.04f, cy - ringRadius * 0.04f)
                            close()
                        }
                        drawPath(bolt, Color(0xFFFFEB3B).copy(alpha = 0.55f + 0.45f * flash))
                        drawCircle(
                            color = Color(0xFFB0BEC5).copy(alpha = 0.16f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                    }
                    AvatarFrameStyle.SNOWFALL -> {
                        // 飘雪：雪花旋转下落
                        drawCircle(
                            color = Color(0xFFE1F5FE).copy(alpha = 0.16f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.018f)
                        )
                        repeat(16) { i ->
                            val t = ((phase + i * 0.093f) % 1f)
                            val sway = sin(phase * 4 * Math.PI + i).toFloat() * outer * 0.05f
                            val x = cx + (((i * 61) % 100) / 100f - 0.5f) * ringRadius * 1.5f + sway
                            val y = cy - ringRadius + t * ringRadius * 2f
                            val r = outer * (0.016f + 0.012f * (i % 3))
                            val a = 0.35f + 0.55f * (1f - t)
                            rotate(angle * 0.3f + i * 24f, pivot = Offset(x, y)) {
                                repeat(3) { arm ->
                                    val rad = Math.toRadians((arm * 60f).toDouble())
                                    drawLine(
                                        color = Color.White.copy(alpha = a),
                                        start = Offset(x - (cos(rad) * r).toFloat(), y - (sin(rad) * r).toFloat()),
                                        end = Offset(x + (cos(rad) * r).toFloat(), y + (sin(rad) * r).toFloat()),
                                        strokeWidth = outer * 0.008f,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                    AvatarFrameStyle.GALE -> {
                        // 疾风：三道风纹环绕 + 前沿粒子
                        drawCircle(
                            color = Color(0xFF80DEEA).copy(alpha = 0.14f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        repeat(3) { k ->
                            val baseY = cy - ringRadius * 0.32f + k * ringRadius * 0.32f
                            rotate(sin(phase * 2 * Math.PI + k).toFloat() * 4f, pivot = Offset(cx, baseY)) {
                                val path = androidx.compose.ui.graphics.Path().apply {
                                    moveTo(cx - ringRadius * 0.85f, baseY)
                                    cubicTo(
                                        cx - ringRadius * 0.3f, baseY - outer * 0.10f,
                                        cx + ringRadius * 0.25f, baseY + outer * 0.10f,
                                        cx + ringRadius * 0.78f, baseY - outer * 0.02f
                                    )
                                }
                                drawPath(
                                    path,
                                    Color(0xFFB2EBF2).copy(alpha = 0.62f - k * 0.12f),
                                    style = Stroke(width = outer * 0.024f, cap = StrokeCap.Round)
                                )
                            }
                            val headX = cx + ringRadius * 0.78f
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f),
                                radius = outer * 0.022f,
                                center = Offset(headX, baseY - outer * 0.02f)
                            )
                        }
                    }
                    AvatarFrameStyle.CYCLONE -> {
                        // 旋风：三条螺旋臂绕心旋转
                        drawCircle(
                            color = Color(0xFF9FA8DA).copy(alpha = 0.14f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        repeat(3) { arm ->
                            val path = androidx.compose.ui.graphics.Path()
                            var first = true
                            repeat(26) { step ->
                                val t = step / 25f
                                val radius = ringRadius * (0.92f - t * 0.72f)
                                val theta = Math.toRadians(
                                    (angle * 1.6f + arm * 120f + t * 420f).toDouble()
                                )
                                val px = cx + (cos(theta) * radius).toFloat()
                                val py = cy + (sin(theta) * radius).toFloat()
                                if (first) {
                                    path.moveTo(px, py); first = false
                                } else path.lineTo(px, py)
                            }
                            drawPath(
                                path,
                                Color(0xFFB39DDB).copy(alpha = 0.55f - arm * 0.10f),
                                style = Stroke(width = outer * 0.026f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    AvatarFrameStyle.RAINBOW_ARC -> {
                        // 彩虹桥：七色同心弧，缓慢呼吸
                        val breathe = 0.75f + 0.25f * (0.5f + 0.5f * sin(phase * 2 * Math.PI).toFloat())
                        val colors = listOf(
                            Color(0xFFFF5252), Color(0xFFFF9800), Color(0xFFFFEB3B),
                            Color(0xFF4CAF50), Color(0xFF29B6F6), Color(0xFF3F51B5), Color(0xFF9C27B0)
                        )
                        colors.forEachIndexed { i, color ->
                            val inset = outer * (0.03f + i * 0.028f)
                            drawArc(
                                color = color.copy(alpha = 0.62f * breathe),
                                startAngle = 180f + 10f,
                                sweepAngle = 160f,
                                useCenter = false,
                                topLeft = Offset(cx - ringRadius + inset, cy - ringRadius + inset),
                                size = androidx.compose.ui.geometry.Size(
                                    (ringRadius - inset) * 2f, (ringRadius - inset) * 2f
                                ),
                                style = Stroke(width = outer * 0.022f, cap = StrokeCap.Round)
                            )
                        }
                    }
                    AvatarFrameStyle.MIST -> {
                        // 薄雾：三个大光斑缓慢漂移
                        repeat(3) { k ->
                            val t = (phase + k * 0.33f) % 1f
                            val x = cx + sin(t * 2 * Math.PI + k).toFloat() * ringRadius * 0.5f
                            val y = cy + cos(t * 2 * Math.PI + k * 1.3).toFloat() * ringRadius * 0.35f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                                    center = Offset(x, y),
                                    radius = ringRadius * 0.62f
                                ),
                                radius = ringRadius * 0.62f,
                                center = Offset(x, y)
                            )
                        }
                        drawCircle(
                            color = Color.White.copy(alpha = 0.12f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.018f)
                        )
                    }
                    AvatarFrameStyle.SUN_RAYS -> {
                        // 阳光：放射光线旋转 + 中心暖光
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFF59D).copy(alpha = 0.30f), Color.Transparent),
                                center = Offset(cx, cy),
                                radius = outer * 0.42f
                            ),
                            radius = outer * 0.42f,
                            center = Offset(cx, cy)
                        )
                        repeat(12) { i ->
                            val a = Math.toRadians((angle * 0.4f + i * 30f).toDouble())
                            val pulse = 0.7f + 0.3f * sin(phase * 2 * Math.PI + i * 0.7).toFloat()
                            val r1 = outer * 0.24f
                            val r2 = outer * 0.40f * pulse
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(Color(0xFFFFD54F).copy(alpha = 0.85f), Color(0xFFFFAB40).copy(alpha = 0.05f)),
                                    start = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                                    end = Offset(cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat())
                                ),
                                start = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1).toFloat()),
                                end = Offset(cx + (cos(a) * r2).toFloat(), cy + (sin(a) * r2).toFloat()),
                                strokeWidth = outer * 0.028f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = Color(0xFFFFE082).copy(alpha = 0.9f), radius = outer * 0.10f, center = Offset(cx, cy))
                    }
                    AvatarFrameStyle.HAIL -> {
                        // 冰雹：带拖尾的白色冰球砸下
                        drawCircle(
                            color = Color(0xFFB3E5FC).copy(alpha = 0.14f),
                            radius = ringRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = outer * 0.02f)
                        )
                        repeat(9) { i ->
                            val t = ((phase * 1.3f + i * 0.155f) % 1f)
                            val x = cx + (((i * 71) % 100) / 100f - 0.5f) * ringRadius * 1.35f
                            val y = cy - ringRadius + t * ringRadius * 2f
                            val r = outer * (if (i % 2 == 0) 0.030f else 0.022f)
                            drawLine(
                                color = Color.White.copy(alpha = 0.28f * (1f - t)),
                                start = Offset(x, y - r * 3.2f),
                                end = Offset(x, y),
                                strokeWidth = r * 1.1f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = Color.White.copy(alpha = 0.9f), radius = r, center = Offset(x, y))
                            drawCircle(
                                color = Color(0xFF81D4FA).copy(alpha = 0.6f),
                                radius = r,
                                center = Offset(x, y),
                                style = Stroke(width = outer * 0.008f)
                            )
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


/**
 * 头像挂件选择面板：点头像即开，网格选挂件 + 拖杆放大特效范围 + 一键重置。
 * 缩小头像、放大画布（emphasis），解决部分挂件在 54dp 头像上“看不见”的问题。
 */
@Composable
fun AvatarFramePickerDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(ctx) { AvatarFrameStore.load(ctx) }
    val current = AvatarFrameStore.style.value
    val scale = AvatarFrameStore.scale.value
    val avatarUrl = com.concept.music.data.vip.VipManager.accounts.state
        .collectAsState().value.profile?.avatarUrl

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                // 点击面板外任意位置即关闭，不用非得点「完成」
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    // 面板内部点击不穿透到遮罩，避免误关
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DynamicAvatar(
                            avatarUrl = avatarUrl,
                            size = 44.dp,
                            style = current,
                            emphasis = scale
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("头像挂件", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "当前：${current.label} · 特效范围 ${"%.2f".format(scale)}×",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = {
                            AvatarFrameStore.reset(ctx)
                        }) { Text("重置") }
                        TextButton(onClick = onDismiss) { Text("完成") }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("特效范围", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = scale,
                            onValueChange = { AvatarFrameStore.setScale(ctx, it) },
                            valueRange = 1f..1.6f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text("${"%.2f".format(scale)}×", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AvatarFrameStyle.entries.chunked(5)) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                row.forEach { frame ->
                                    val picked = frame == current
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(58.dp)
                                                .softClickable { AvatarFrameStore.set(ctx, frame) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            DynamicAvatar(
                                                avatarUrl = avatarUrl,
                                                size = 44.dp,
                                                style = frame,
                                                emphasis = scale
                                            )
                                        }
                                        Text(
                                            frame.label,
                                            fontSize = 8.5.sp,
                                            maxLines = 1,
                                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Normal,
                                            color = if (picked) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                repeat(5 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
