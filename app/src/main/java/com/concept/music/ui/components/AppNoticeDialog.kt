package com.concept.music.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.concept.music.data.remote.AppNoticeItem
import com.concept.music.ui.theme.ConceptCyanAccent
import com.concept.music.ui.theme.ConceptPrimary
import com.concept.music.ui.theme.ConceptVioletAccent
import kotlin.math.cos
import kotlin.math.sin

/**
 * 远程公告弹窗：内容来自仓库 config/notice.json。
 * 视觉：渐变玻璃卡 + 巡游流光边 + 顶部脉冲光晕 + 稀疏星尘上浮 + 弹性进场。
 * 弹一次即按 id 记已读；「关于」页可手动回看。
 */
@Composable
fun AppNoticeDialog(notice: AppNoticeItem?, onDismiss: () -> Unit) {
    if (notice == null) return
    val context = LocalContext.current
    var visible by remember(notice.id) { mutableStateOf(false) }
    LaunchedEffect(notice.id) { visible = true }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)) +
                    scaleIn(
                        initialScale = 0.50f,
                        animationSpec = spring(dampingRatio = 0.52f, stiffness = 240f)
                    )
            ) {
                NoticeCard(notice = notice, onDismiss = onDismiss, context = context)
            }
        }
    }
}

@Composable
private fun NoticeCard(notice: AppNoticeItem, onDismiss: () -> Unit, context: Context) {
    val transition = rememberInfiniteTransition(label = "notice_fx")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6200, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7600, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    // 斜向扫光：每 3.6s 从左上扫到右下，一次只占三成时间，其余留白
    val sweepLight by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep_light"
    )
    // 图标外环双弧反向绕行
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "orbit"
    )

    // 入场一次性同心波纹：从中部向外扩散两圈，营造"由小长大"的展开感
    val ringBurst = remember { Animatable(0f) }
    LaunchedEffect(notice.id) {
        ringBurst.snapTo(0f)
        ringBurst.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
    }

    val shape = RoundedCornerShape(26.dp)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceText = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        surfaceColor,
                        surfaceColor,
                        ConceptPrimary.copy(alpha = 0.06f)
                    )
                )
            )
            // 巡游流光边：只让渐变绕行，不动卡片几何
            .drawWithContent {
                drawContent()
                rotate(degrees = sweep, pivot = center) {
                    drawRoundRect(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            0.10f to ConceptPrimary.copy(alpha = 0.85f),
                            0.20f to ConceptCyanAccent.copy(alpha = 0.55f),
                            0.30f to Color.Transparent,
                            1f to Color.Transparent,
                            center = center
                        ),
                        style = Stroke(width = 1.6.dp.toPx()),
                        cornerRadius = CornerRadius(26.dp.toPx())
                    )
                }
            }
    ) {
        // 入场波纹：两圈同心圆环由小到大扩散淡出
        if (ringBurst.value < 1f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val p = ringBurst.value
                val maxR = kotlin.math.hypot(size.width / 2f, size.height / 2f)
                for (i in 0 until 2) {
                    val phase = ((p - i * 0.16f) / 0.84f).coerceIn(0f, 1f)
                    if (phase <= 0f || phase >= 1f) continue
                    val radius = maxR * (0.18f + 0.92f * phase)
                    drawCircle(
                        color = (if (i == 0) ConceptPrimary else ConceptCyanAccent)
                            .copy(alpha = (1f - phase) * 0.30f),
                        radius = radius,
                        center = Offset(size.width / 2f, size.height * 0.32f),
                        style = Stroke(width = (2.4f - 1.4f * phase).dp.toPx())
                    )
                }
            }
        }

        // 斜向扫光：一条柔和高光带定时掠过卡片
        Canvas(modifier = Modifier.matchParentSize()) {
            val phase = (sweepLight * 3f) % 1f
            if (phase <= 1f) {
                val bandW = size.width * 0.45f
                val travel = (size.width + bandW * 2f) * phase - bandW * 1.5f
                drawRect(
                    brush = Brush.linearGradient(
                        0f to Color.Transparent,
                        0.45f to Color.White.copy(alpha = 0.09f),
                        0.55f to ConceptCyanAccent.copy(alpha = 0.07f),
                        1f to Color.Transparent,
                        start = Offset(travel, 0f),
                        end = Offset(travel + bandW, size.height * 0.85f)
                    )
                )
            }
        }

        // 顶部装饰：径向光晕 + 稀疏星尘
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val haloRadius = size.width * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ConceptPrimary.copy(alpha = 0.22f * pulse),
                        ConceptVioletAccent.copy(alpha = 0.10f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = Offset(size.width * 0.5f, 0f)
            )
            val dots = 20
            for (i in 0 until dots) {
                val phase = (i * 0.717f + drift) % 1f
                val angle = i * 2.399f
                val radiusX = size.width * (0.12f + 0.36f * ((i * 0.37f) % 1f))
                val x = size.width * 0.5f + radiusX * cos(angle).toFloat()
                val y = 18.dp.toPx() + (size.height - 30.dp.toPx()) * phase
                val alpha = (0.10f + 0.28f * (1f - phase)) * pulse
                val r = (1.1f + 1.5f * ((i * 0.53f) % 1f)).dp.toPx()
                drawCircle(
                    color = if (i % 3 == 0) ConceptCyanAccent.copy(alpha = alpha)
                    else ConceptPrimary.copy(alpha = alpha),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center) {
                    // 图标外脉冲环
                    Canvas(modifier = Modifier.size(52.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(
                                    ConceptPrimary.copy(alpha = 0.26f * pulse),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension / 2f
                        )
                        val stroke = 1.4.dp.toPx()
                        rotate(degrees = orbit, pivot = center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    0f to Color.Transparent,
                                    0.22f to ConceptPrimary.copy(alpha = 0.85f),
                                    0.34f to Color.Transparent,
                                    1f to Color.Transparent,
                                    center = center
                                ),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke),
                                topLeft = Offset(stroke, stroke),
                                size = Size(size.width - stroke * 2f, size.height - stroke * 2f)
                            )
                        }
                        rotate(degrees = -orbit * 1.4f, pivot = center) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    0f to Color.Transparent,
                                    0.18f to ConceptCyanAccent.copy(alpha = 0.75f),
                                    0.30f to Color.Transparent,
                                    1f to Color.Transparent,
                                    center = center
                                ),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = stroke * 0.9f),
                                topLeft = Offset(stroke * 2.2f, stroke * 2.2f),
                                size = Size(size.width - stroke * 4.4f, size.height - stroke * 4.4f)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(ConceptPrimary, ConceptCyanAccent)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "公告",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = ConceptPrimary
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ConceptCyanAccent.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = "官方",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ConceptCyanAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = notice.title,
                fontSize = 19.sp,
                lineHeight = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = onSurfaceText
            )

            if (notice.body.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = notice.body,
                    fontSize = 13.sp,
                    lineHeight = 20.5.sp,
                    color = subText,
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 主按钮：加 QQ 群（群号来自公告 JSON，点击直接拉起 QQ 群卡片）
            if (notice.groupQq.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ConceptPrimary, ConceptVioletAccent, ConceptCyanAccent),
                                start = Offset(600f * (1f - (orbit / 360f)), 0f),
                                end = Offset(600f * (2f - (orbit / 360f)), 220f)
                            )
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { openQqGroup(context, notice.groupQq) }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = notice.groupText.ifBlank { "加 QQ 群 ${notice.groupQq}" },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (notice.actionUrl.isNotBlank()) {
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(notice.actionUrl))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }) {
                        Text(
                            text = notice.actionText.ifBlank { "去看看" },
                            fontSize = 13.sp,
                            color = ConceptPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ConceptPrimary.copy(alpha = 0.12f),
                    modifier = Modifier.clickable(onClick = onDismiss)
                ) {
                    Text(
                        text = "知道了",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = ConceptPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

/** 拉起 QQ 群卡片；QQ 未安装或跳转失败时把群号复制到剪贴板并提示 */
private fun openQqGroup(context: Context, qq: String) {
    val ok = runCatching {
        context.startActivity(
            Intent(
                Intent.ACTION_VIEW,
                Uri.parse("mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$qq&card_type=group&source=qrcode")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)
    if (!ok) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("QQ群", qq))
        }
        Toast.makeText(context, "群号已复制：$qq（打开 QQ 搜索加群）", Toast.LENGTH_LONG).show()
    }
}
