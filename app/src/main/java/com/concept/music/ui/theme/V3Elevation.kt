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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    glow: Boolean = false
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
