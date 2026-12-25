package com.concept.music.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.graphics.drawscope.rotate as drawRotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import com.concept.music.ui.components.conceptSoftPopupShadow

/**
 * v3.0 立体质感层（Layered Elevation System）
 *
 * 设计目标：把原本「一坨平面色块 + 极淡外阴影」的卡片，升级成有真实光源的立体件：
 *  1. 外投影：复用工程内已过性能验证的 [conceptSoftPopupShadow]（GPU 烘焙柔影，120Hz 无额外分配）；
 *  2. 顶缘受光：卡面上沿 42% 高度叠一层自上而下的白色微渐变，模拟顶部主光源；
 *  3. 底缘暗部：卡面下沿叠一层自下而上的黑色微渐变，制造厚度感；
 *  4. 立体描边：1.1dp 渐变描边（左上亮 / 右下暗），让边缘在深色底上也能"立"起来；
 *  5. 选中态光晕：[glow] 为 true 时叠一圈 accent 呼吸外发光。
 *
 * 全链路只用 draw 阶段绘制，不引入离屏图层、不改布局尺寸，包体积零增长。
 */
@Composable
fun Modifier.concept3DCard(
    cornerRadius: Dp = 22.dp,
    isDark: Boolean,
    accent: Color,
    elevation: Float = 1f,
    glow: Boolean = false,
    snow: Boolean = false
): Modifier {
    val shadowed = if (isDark) {
        this.conceptSoftPopupShadow(
            cornerRadius = cornerRadius,
            isDark = true,
            ambientAlphaMultiplier = 0.92f * elevation
        )
    } else {
        this.conceptSoftPopupShadow(
            cornerRadius = cornerRadius,
            isDark = false,
            ambientAlphaMultiplier = 0.70f * elevation
        )
    }

    // 落雪只给点名的卡片开（每日推荐 / 猜你喜欢 / 搜索栏 / 登录名片卡），其余卡片保持干净
    val snowOn = snow && SnowEffectSettings.enabled.value
    val flakes = if (snowOn) {
        remember(snowOn, SnowEffectSettings.density.value) {
            val rnd = Random(System.nanoTime())
            List(SnowEffectSettings.density.value) {
                SnowFlake(
                    x = rnd.nextFloat(),
                    phase = rnd.nextFloat(),
                    speed = 0.55f + rnd.nextFloat() * 0.9f,
                    driftFreq = 0.6f + rnd.nextFloat() * 1.6f,
                    radiusDp = 0.7f + rnd.nextFloat() * 1.1f,
                    alpha = 0.28f + rnd.nextFloat() * 0.42f,
                    accentMix = rnd.nextInt(3) == 0
                )
            }
        }
    } else {
        emptyList()
    }
    val flowPhase = if (snowOn) {
        val snowTransition = rememberInfiniteTransition(label = "v3CardSnow")
        val p by snowTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing)
            ),
            label = "v3CardSnowPhase"
        )
        p
    } else 0f

    val glowAlpha = if (glow) {
        val transition = rememberInfiniteTransition(label = "v3CardGlow")
        val animated by transition.animateFloat(
            initialValue = 0.10f,
            targetValue = 0.26f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "v3CardGlowAlpha"
        )
        animated
    } else 0f

    return shadowed.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val r = cornerRadius.toPx()

        // 顶缘受光（自上而下 42%，白色 0.16 → 0）
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.13f else 0.30f),
                    Color.White.copy(alpha = 0f)
                ),
                startY = 0f,
                endY = h * 0.42f
            ),
            topLeft = Offset.Zero,
            size = Size(w, h * 0.42f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r)
        )

        // 底缘暗部（自下而上 30%，黑色 0.16 → 0）
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Black.copy(alpha = 0f),
                    Color.Black.copy(alpha = if (isDark) 0.22f else 0.11f)
                ),
                startY = h * 0.70f,
                endY = h
            ),
            topLeft = Offset(0f, h * 0.70f),
            size = Size(w, h * 0.30f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r)
        )

        // 立体描边：左上受光、右下背光
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.26f else 0.62f),
                    Color.White.copy(alpha = if (isDark) 0.05f else 0.16f),
                    Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(0.6f, 0.6f),
            size = Size(w - 1.2f, h - 1.2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            style = Stroke(width = 1.1.dp.toPx())
        )

        // 选中态呼吸光晕
        if (glowAlpha > 0f) {
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0f),
                        accent.copy(alpha = glowAlpha * 0.55f),
                        accent.copy(alpha = 0f)
                    ),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.72f
                ),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        // 零星落雪：每颗粒子自带随机横向位置 / 下落速度 / 相位，错落飘落（仅 snow=true 的卡片）
        if (snowOn) flakes.forEach { flake ->
            val t = (flowPhase * flake.speed + flake.phase) % 1f
            val y = t * h
            val drift = sin(t * 2f * PI.toFloat() * flake.driftFreq + flake.phase * 6.28f) * (w * 0.012f)
            val x = flake.x * w + drift
            // 上下各留 12% 做淡入淡出，避免雪粒凭空出现/消失
            val fade = when {
                t < 0.12f -> t / 0.12f
                t > 0.82f -> (1f - t) / 0.18f
                else -> 1f
            }
            val alpha = (fade * flake.alpha).coerceIn(0f, 1f)
            if (alpha <= 0.01f) return@forEach
            drawCircle(
                color = if (flake.accentMix) accent.copy(alpha = alpha * 0.55f) else Color.White.copy(alpha = alpha),
                radius = flake.radiusDp.dp.toPx(),
                center = Offset(x, y)
            )
        }

        // 极淡静态描边（取消原本沿对角扫过的高亮描边）
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.05f),
                    accent.copy(alpha = 0.12f),
                    accent.copy(alpha = 0.05f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(0.8f, 0.8f),
            size = Size(w - 1.6f, h - 1.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/** 一片雪：横向位置、相位、速度、漂移频率、半径、透明度。 */
private data class SnowFlake(
    val x: Float,
    val phase: Float,
    val speed: Float,
    val driftFreq: Float,
    val radiusDp: Float,
    val alpha: Float,
    val accentMix: Boolean
)

/** 沿矩形周长取点：从左上开始顺时针。 */
private fun pointOnRectPath(distance: Float, w: Float, h: Float): Offset {
    val perimeter = 2f * (w + h)
    var d = distance % perimeter
    if (d < 0f) d += perimeter
    return when {
        d < w -> Offset(d, 0f)
        d < w + h -> Offset(w, d - w)
        d < w * 2 + h -> Offset(w - (d - w - h), h)
        else -> Offset(0f, h - (d - w * 2 - h))
    }
}

/**
 * v3.0 呼吸式极光光晕（放在卡片/封面/弹层背后当独立背景层，命中区域不拦截触摸）
 *
 * @param color 主色（一般传封面取色 accent）
 * @param intensity 0f~1f 光晕强度
 */
@Composable
fun ConceptAuroraHalo(
    modifier: Modifier = Modifier,
    color: Color,
    intensity: Float = 0.5f,
    durationMs: Int = 7200
) {
    val transition = rememberInfiniteTransition(label = "v3AuroraHalo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "v3AuroraPhase"
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = intensity * (0.16f + 0.14f * phase)),
                        color.copy(alpha = intensity * 0.05f),
                        Color.Transparent
                    )
                )
            )
    )
}


/**
 * v3.2 流动光边：不旋转几何形状，只让一条线性渐变光带沿卡片轮廓巡游（0 溢出、0 离屏），
 * 再叠一层常驻「顶亮底暗」立体轮廓，保证静止时也有立体边缘。
 */
@Composable
fun Modifier.conceptFlowingBorder(
    cornerRadius: Dp = 20.dp,
    isDark: Boolean = true,
    accent: Color = Color(0xFF3898FF),
    accent2: Color = accent,
    strokeWidth: Dp = 1.6.dp,
    durationMs: Int = 5200,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    val transition = rememberInfiniteTransition(label = "v3FlowBorder")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "v3FlowBorderAngle"
    )
    val sweepAlpha = if (isDark) 0.85f else 0.70f
    return this.drawWithContent {
        drawContent()
        val r = cornerRadius.toPx()
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@drawWithContent
        val stroke = strokeWidth.toPx()

        // 常驻立体轮廓：顶部微亮、底部微暗，静止时卡片也有厚度
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isDark) 0.20f else 0.55f),
                    Color.Transparent,
                    Color.Black.copy(alpha = if (isDark) 0.22f else 0.08f)
                )
            ),
            topLeft = Offset(stroke * 0.35f, stroke * 0.35f),
            size = Size(w - stroke * 0.7f, h - stroke * 0.7f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            style = Stroke(width = stroke * 0.5f)
        )

        // 巡游光带：线性渐变轴随角度旋转，光带中心始终落在卡片轮廓上，绝不越界
        val rad = Math.toRadians(angle.toDouble())
        val dx = kotlin.math.cos(rad).toFloat()
        val dy = kotlin.math.sin(rad).toFloat()
        val center = Offset(w * 0.5f, h * 0.5f)
        val reach = kotlin.math.hypot(w * 0.5f, h * 0.5f).coerceAtLeast(1f)
        drawRoundRect(
            brush = Brush.linearGradient(
                0.00f to Color.Transparent,
                0.34f to accent.copy(alpha = 0f),
                0.46f to accent.copy(alpha = sweepAlpha),
                0.52f to accent2.copy(alpha = sweepAlpha * 0.9f),
                0.62f to accent.copy(alpha = 0f),
                1.00f to Color.Transparent,
                start = Offset(center.x + dx * reach, center.y + dy * reach),
                end = Offset(center.x - dx * reach, center.y - dy * reach)
            ),
            topLeft = Offset(stroke * 0.5f, stroke * 0.5f),
            size = Size(w - stroke, h - stroke),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r),
            style = Stroke(width = stroke)
        )
    }
}

/**
 * 我的页顶部「主题皮肤」速切条：40 款皮肤横滑点选，即时生效，无需进设置。
 */
@Composable
fun QuickSkinStrip(modifier: Modifier = Modifier) {
    val current = LocalThemeSkin.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = "主题",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        ThemeSkin.entries.forEach { skin ->
            val selected = skin == current
            Box(
                modifier = Modifier
                    .size(if (selected) 30.dp else 24.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(skin.primaryColor, skin.secondaryColor)))
                    .then(
                        if (selected) Modifier.conceptRing(
                            cornerRadius = 15.dp,
                            color = skin.primaryColor,
                            width = 2.dp
                        ) else Modifier
                    )
                    .clickable { ThemeManager.setSkin(ctx, skin) }
            )
        }
    }
}

/** 静态描边环（小圆点选中态用，无动画、不外溢） */
fun Modifier.conceptRing(cornerRadius: Dp, color: Color, width: Dp = 2.dp): Modifier =
    this.drawWithContent {
        drawContent()
        drawRoundRect(
            color = color,
            topLeft = Offset(width.toPx() * 0.5f, width.toPx() * 0.5f),
            size = Size(size.width - width.toPx(), size.height - width.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
            style = Stroke(width = width.toPx())
        )
    }
