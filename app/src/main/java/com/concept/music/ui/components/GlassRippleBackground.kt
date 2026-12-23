package com.concept.music.ui.components

import android.os.Build
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.concept.music.service.AudioRhythmTelemetry
import kotlin.math.hypot
import kotlin.math.pow

/**
 * 第五款播放背景：全玻璃水波（Glass Ripple）
 *
 * 与其余四款"光雾/极光/光晕/星尘"完全不同的材质语言：整屏是一块覆盖在封面之上的
 * 磨砂玻璃板——底层封面被大半径高斯虚化后透上来，上层由三组元素叠加而不互相打架：
 *
 * 1. **水波环**：以画面下方 0.62h 为源心，5 圈相位错开的等距水滴涟漪逐环外扩，
 *    半径随相位线性增长、亮度按 (1-phase)^2.2 衰减（模拟水面能量耗散），
 *    环线用径向渐变描边而非纯色，靠近源心亮、外缘透明，避免"同心圆靶纸"的廉价感；
 * 2. **节拍注入**：播放中接入 AudioRhythmTelemetry 的 beatImpulse，鼓点落下时涟漪
 *    亮度和描边粗细同步鼓起，暂停/无声时自动衰减为纯呼吸节奏；
 * 3. **玻璃高光**：一道 22° 倾斜的柔光扫过 + 左上角大面积冷调辉光 + 四边 1dp 玻璃倒角，
 *    配合帧率无关的时间积分，120Hz 下也不抖动。
 *
 * 性能设计：整屏只用 1 个 Canvas + 1 个 AsyncImage，无 AGSL/RuntimeShader、无离屏 FBO、
 * 无 Bitmap 烘焙；封面虚化交给 RenderEffect（API 31+）在 GPU 侧一次完成，
 * API 26–30 自动退化为纯渐变玻璃（不 blur，不额外分配位图）。所有动画状态都是
 * 普通 Float 变量，绘制期读取，0 次 Recomposition。
 */
@Composable
internal fun GlassRippleBackground(
    coverUrl: String,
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

    // 单帧积分时钟 + 节拍包络（都是普通变量，绘制期读取，不触发重组）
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
                    timeSec += dt
                    val impulse = if (
                        latestPlaying &&
                        AudioRhythmTelemetry.isActive()
                    ) {
                        AudioRhythmTelemetry.beatImpulse.coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    // 快起慢落：鼓点 60ms 内鼓到位，随后 ~400ms 指数回落，视觉上才像水面被砸了一下
                    beatEnvelope += (impulse - beatEnvelope) * if (impulse > beatEnvelope) 0.55f else 0.12f
                    beatEnvelope = beatEnvelope.coerceIn(0f, 1f)
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().clipToBounds()) {
        // 1. 磨砂玻璃底：虚化封面（GPU RenderEffect，API 31+）
        if (coverUrl.isNotEmpty()) {
            val bgModel = remember(coverUrl, context) {
                val normalized = normalizeKugouThumbUrl(coverUrl, "400").ifBlank { coverUrl }
                ImageRequest.Builder(context)
                    .data(normalized)
                    .size(400, 400)
                    .precision(coil.size.Precision.INEXACT)
                    .memoryCacheKey("${normalized}_s400_glass")
                    .diskCacheKey(normalized)
                    .allowHardware(false)
                    .crossfade(220)
                    .build()
            }
            AsyncImage(
                model = bgModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Low,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 放大 1.18 倍，抹掉虚化在四边产生的半透明溢出，避免边缘露底
                        scaleX = 1.18f
                        scaleY = 1.18f
                        alpha = 0.92f
                    }
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(radius = 46.dp)
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // 2. 玻璃染色 + 上下压暗 + 水波/高光
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 2.1 玻璃冷调染色（左上主色 → 右下强调色），让整屏统一成一块材质而不是"一张被糊掉的照片"
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        meshPrimary.copy(alpha = 0.34f),
                        meshSecondary.copy(alpha = 0.22f),
                        accentPrimary.copy(alpha = 0.18f),
                        accentSecondary.copy(alpha = 0.24f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // 2.2 玻璃顶面高光（左上角大面积柔光，制造"有厚度"的错觉）
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.12f),
                    radius = h * 0.62f
                )
            )

            // 2.3 暗幕：跟随歌词页/沉浸度平滑压暗，保证前景文字对比度
            val dim = latestDim.coerceIn(0f, 1f)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.10f + 0.26f * dim),
                        Color.Black.copy(alpha = 0.26f + 0.30f * dim),
                        Color.Black.copy(alpha = 0.12f + 0.34f * dim)
                    )
                )
            )

            // 2.4 水波环：源心在画面下方 62% 处，5 圈相位错开
            val sourceCenter = Offset(w * 0.5f, h * 0.62f)
            val maxRadius = hypot(w, h) * 0.66f
            val ringCount = 5
            val baseSpeed = 0.155f    // 每秒推进 0.155 个周期 ≈ 6.4s 一圈，慢到不吵
            val ringAlphaBoost = 0.34f + beatEnvelope * 0.46f
            for (i in 0 until ringCount) {
                val phase = ((timeSec * baseSpeed + i / ringCount.toFloat()) % 1f + 1f) % 1f
                val radius = maxRadius * (0.10f + phase * 0.90f)
                val fade = (1f - phase).pow(2.2f)
                val alpha = (fade * ringAlphaBoost).coerceIn(0f, 0.72f)
                if (alpha <= 0.004f) continue
                // 径向渐变描边：环的内侧更亮、外侧消散，模拟水面张力
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.55f),
                            accentSecondary.copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = sourceCenter,
                        radius = radius.coerceAtLeast(1f)
                    ),
                    radius = radius,
                    center = sourceCenter,
                    alpha = alpha,
                    style = Stroke(width = (1.3f + beatEnvelope * 1.1f).dp.toPx())
                )
            }

            // 2.5 源心处的玻璃水滴高光（涟漪的"落点"）
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f + beatEnvelope * 0.22f),
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = sourceCenter,
                    radius = (78.dp.toPx() + beatEnvelope * 26.dp.toPx())
                ),
                radius = 78.dp.toPx() + beatEnvelope * 26.dp.toPx(),
                center = sourceCenter,
                alpha = 0.85f
            )

            // 2.6 倾斜柔光扫过（22°，11.5s 一个循环），玻璃板的"反光面"
            val sweepCycle = (timeSec * 0.087f) % 1f
            val sweepX = (-0.5f + sweepCycle * 1.9f) * w
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.055f),
                        Color.White.copy(alpha = 0.10f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    start = Offset(sweepX, -h * 0.15f),
                    end = Offset(sweepX + w * 0.46f, h * 0.85f)
                ),
                size = Size(w, h)
            )

            // 2.7 玻璃倒角：四周 1dp 内亮外透，撑起"整块玻璃盖在封面上"的边界感
            val edge = 1.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.04f),
                        Color.White.copy(alpha = 0.12f)
                    )
                ),
                size = size,
                style = Stroke(width = edge * 2f)
            )
        }
    }
}
