package com.concept.music.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.concept.music.service.PlaybackTempoManager
import com.concept.music.ui.theme.ConceptMotion
import com.concept.music.ui.theme.ConceptPrimary
import com.concept.music.ui.theme.conceptElevatedSurfaceColor
import com.concept.music.ui.theme.softClickable
import com.concept.music.util.LocalIsEnglishUi
import kotlin.math.roundToInt

/**
 * 变速变调面板（v1.0）
 *
 * 交互与工程要点：
 * 1. 变速与变调**互相解耦**：变速滑杆只改 speed，音高由 Sonic 锁死；变调滑杆只改 pitch，时长锁死；
 * 2. 两者皆为 1.0× / 0 半音时自动回退 `PlaybackParameters.DEFAULT`，Sonic 处理器整链短路，
 *    输出回到 Bit-Perfect 直通（面板顶部会显示"零损耗旁路中"）；
 * 3. 所有变更即时持久化 + 即时下发播放器，切歌 / 交叉淡变 / 后台播放全部继承，不会闪回 1.0×。
 */
@Composable
internal fun TempoPitchTab(modifier: Modifier = Modifier) {
    val speed by PlaybackTempoManager.speed.collectAsState()
    val semitones by PlaybackTempoManager.semitones.collectAsState()
    val isEnglish = LocalIsEnglishUi.current
    val neutral = PlaybackTempoManager.isNeutral

    val primaryText = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 状态条：原生旁路 / 实时处理
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = conceptElevatedSurfaceColor(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = if (neutral) ConceptPrimary.copy(alpha = 0.7f) else ConceptPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Time & Pitch" else "变速变调",
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (neutral) {
                            if (isEnglish) "Sonic bypassed · bit-perfect passthrough, zero extra CPU"
                            else "Sonic 已旁路 · 原生直通输出，零额外 CPU 占用"
                        } else {
                            if (isEnglish) "Sonic engaged · ${formatSpeed(speed)} · ${PlaybackTempoManager.semitoneLabel(semitones)}"
                            else "Sonic 实时处理中 · ${formatSpeed(speed)} · ${PlaybackTempoManager.semitoneLabel(semitones)}"
                        },
                        color = subText,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TempoPill(
                    text = if (isEnglish) "Reset" else "重置",
                    icon = Icons.Rounded.Refresh,
                    onClick = { PlaybackTempoManager.reset() },
                    emphasized = false
                )
            }
        }

        // 变速卡片
        TuningCard(
            title = if (isEnglish) "Playback Speed" else "播放速度",
            subtitle = if (isEnglish) {
                "Tempo only — pitch stays locked (0.5× – 2.0×)"
            } else {
                "只改时长不改音高，人声不变调（0.5× – 2.0×）"
            },
            valueText = formatSpeed(speed),
            accentAlpha = if (speed == 1f) 0.35f else 1f
        ) {
            Slider(
                value = speed,
                onValueChange = { PlaybackTempoManager.setSpeed(it) },
                valueRange = PlaybackTempoManager.MIN_SPEED..PlaybackTempoManager.MAX_SPEED,
                steps = 29,
                colors = tempoSliderColors(),
                modifier = Modifier.fillMaxWidth()
            )
            ChipsRow {
                listOf(0.5f, 0.75f, 0.9f, 1.0f, 1.1f, 1.25f, 1.5f, 2.0f).forEach { v ->
                TempoPill(
                    text = formatSpeed(v),
                    onClick = { PlaybackTempoManager.setSpeed(v) },
                    emphasized = kotlin.math.abs(speed - v) < 0.001f
                )
                }
            }
        }

        // 变调卡片
        TuningCard(
            title = if (isEnglish) "Pitch Shift" else "音调变调",
            subtitle = if (isEnglish) {
                "Pitch only — duration stays locked, ±12 semitones (one octave)"
            } else {
                "只改音高不改速度，±12 半音（一个八度）"
            },
            valueText = PlaybackTempoManager.semitoneLabel(semitones),
            accentAlpha = if (semitones == 0) 0.35f else 1f
        ) {
            Slider(
                value = semitones.toFloat(),
                onValueChange = { PlaybackTempoManager.setSemitones(it.roundToInt()) },
                valueRange = PlaybackTempoManager.MIN_SEMITONES.toFloat()..PlaybackTempoManager.MAX_SEMITONES.toFloat(),
                steps = 23,
                colors = tempoSliderColors(),
                modifier = Modifier.fillMaxWidth()
            )
            ChipsRow {
                listOf(-12, -7, -5, -2, 0, 2, 5, 7, 12).forEach { v ->
                TempoPill(
                    text = if (v == 0) (if (isEnglish) "0" else "原调")
                    else if (v > 0) "+$v" else "$v",
                    onClick = { PlaybackTempoManager.setSemitones(v) },
                    emphasized = semitones == v
                )
                }
            }
        }

        // 用法提示
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = conceptElevatedSurfaceColor().copy(alpha = 0.72f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isEnglish) "How it works" else "使用说明",
                    color = primaryText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                TempoHint(
                    if (isEnglish) "1.25× – 1.5× for podcasts / audiobooks; 0.75× for learning a song."
                    else "听书、播客常用 1.25×–1.5×；学歌、扒谱可降到 0.75× 慢放。"
                )
                TempoHint(
                    if (isEnglish) "±2 semitones suits slightly-off recordings; ±12 is a full octave."
                    else "±2 半音适合修正录音音高偏差，±12 为整整一个八度。"
                )
                TempoHint(
                    if (isEnglish) "Hardware / bit-perfect USB DAC passthrough is unaffected while at 1.0×."
                    else "回到 1.0× 且 0 半音即恢复硬件直通，不影响外部 DAC 与 Hi-Res 位深。"
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun TuningCard(
    title: String,
    subtitle: String,
    valueText: String,
    accentAlpha: Float,
    content: @Composable ColumnScope.() -> Unit
) {
    val primaryText = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant
    val accent by animateColorAsState(
        targetValue = ConceptPrimary.copy(alpha = accentAlpha),
        animationSpec = tween(220),
        label = "tempoCardAccent"
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = conceptElevatedSurfaceColor(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 16.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    color = primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ConceptPrimary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = valueText,
                        color = ConceptPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, color = subText, fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(modifier = Modifier.height(2.dp))
            content()
        }
    }
}

@Composable
private fun ChipsRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun TempoPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    emphasized: Boolean
) {
    val bg by animateColorAsState(
        targetValue = if (emphasized) ConceptPrimary else ConceptPrimary.copy(alpha = 0.10f),
        animationSpec = tween(180),
        label = "tempoPillBg"
    )
    val fg by animateColorAsState(
        targetValue = if (emphasized) androidx.compose.ui.graphics.Color.White else ConceptPrimary,
        animationSpec = tween(180),
        label = "tempoPillFg"
    )
    val scale by animateFloatAsState(
        targetValue = if (emphasized) 1.03f else 1f,
        animationSpec = ConceptMotion.expressiveSpring(),
        label = "tempoPillScale"
    )
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = bg,
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .softClickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = text,
                color = fg,
                fontSize = 11.5.sp,
                fontWeight = if (emphasized) FontWeight.ExtraBold else FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun TempoHint(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(11.dp)
                .alpha(0.75f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun tempoSliderColors() = SliderDefaults.colors(
    thumbColor = ConceptPrimary,
    activeTrackColor = ConceptPrimary,
    inactiveTrackColor = ConceptPrimary.copy(alpha = 0.16f),
    activeTickColor = androidx.compose.ui.graphics.Color.Transparent,
    inactiveTickColor = androidx.compose.ui.graphics.Color.Transparent
)

private fun formatSpeed(value: Float): String {
    val rounded = (value * 100).roundToInt()
    val intPart = rounded / 100
    val frac = rounded % 100
    return when {
        frac == 0 -> "$intPart.00×"
        frac % 10 == 0 -> "$intPart.${frac / 10}0×"
        else -> "$intPart.${if (frac < 10) "0$frac" else "$frac"}×"
    }
}

/**
 * 紧凑版「音效 · 变速」卡片（酷狗式同页排布）：
 * - 供音效预设宫格顶部复用，横向胶囊快捷档 + 细滑杆，纵向仅占约 190dp；
 * - 与完整 TempoPitchTab 共用同一 PlaybackTempoManager 状态，任一入口调整双端即时同步；
 * - 中性态（1.0× / 0 半音）显示「原生直通」角标，避免用户误以为 Sonic 还在跑。
 */
@Composable
internal fun CompactTempoPitchCard(modifier: Modifier = Modifier) {
    val speed by PlaybackTempoManager.speed.collectAsState()
    val semitones by PlaybackTempoManager.semitones.collectAsState()
    val isEnglish = LocalIsEnglishUi.current
    val neutral = PlaybackTempoManager.isNeutral
    val primaryText = MaterialTheme.colorScheme.onSurface
    val subText = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = conceptElevatedSurfaceColor(),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = ConceptPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isEnglish) "Tempo & Pitch" else "变速变调",
                    color = primaryText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (neutral) ConceptPrimary.copy(alpha = 0.14f) else ConceptPrimary.copy(alpha = 0.24f)
                ) {
                    Text(
                        text = if (neutral) {
                            if (isEnglish) "Native" else "原生直通"
                        } else {
                            if (isEnglish) "Sonic" else "Sonic 处理中"
                        },
                        color = ConceptPrimary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 速度
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isEnglish) "Speed" else "速度",
                    color = subText,
                    fontSize = 11.sp,
                    modifier = Modifier.width(34.dp)
                )
                Text(
                    text = formatSpeed(speed),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (isEnglish) "0.5x – 2.0x" else "0.5× – 2.0×",
                    color = subText.copy(alpha = 0.7f),
                    fontSize = 10.sp
                )
            }
            Slider(
                value = speed,
                onValueChange = { PlaybackTempoManager.setSpeed(it) },
                valueRange = PlaybackTempoManager.MIN_SPEED..PlaybackTempoManager.MAX_SPEED,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                colors = SliderDefaults.colors(
                    thumbColor = ConceptPrimary,
                    activeTrackColor = ConceptPrimary
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0.5f, 0.75f, 0.9f, 1.0f, 1.1f, 1.25f, 1.5f, 2.0f).forEach { v ->
                    val active = kotlin.math.abs(speed - v) < 0.011f
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) ConceptPrimary else ConceptPrimary.copy(alpha = 0.10f),
                        modifier = Modifier.softClickable { PlaybackTempoManager.setSpeed(v) }
                    ) {
                        Text(
                            text = if (v == 1.0f) "1.0×" else "${formatSpeed(v)}",
                            color = if (active) MaterialTheme.colorScheme.onPrimary else primaryText,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 音调
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isEnglish) "Pitch" else "音调",
                    color = subText,
                    fontSize = 11.sp,
                    modifier = Modifier.width(34.dp)
                )
                Text(
                    text = PlaybackTempoManager.semitoneLabel(semitones),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (isEnglish) "-12 – +12 semitones" else "−12 – +12 半音",
                    color = subText.copy(alpha = 0.7f),
                    fontSize = 10.sp
                )
            }
            Slider(
                value = semitones.toFloat(),
                onValueChange = { PlaybackTempoManager.setSemitones(it.roundToInt()) },
                valueRange = PlaybackTempoManager.MIN_SEMITONES.toFloat()..PlaybackTempoManager.MAX_SEMITONES.toFloat(),
                steps = (PlaybackTempoManager.MAX_SEMITONES - PlaybackTempoManager.MIN_SEMITONES - 1).coerceAtLeast(0),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
                colors = SliderDefaults.colors(
                    thumbColor = ConceptPrimary,
                    activeTrackColor = ConceptPrimary
                )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(-12, -7, -5, -2, 0, 2, 5, 7, 12).forEach { v ->
                    val active = semitones == v
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) ConceptPrimary else ConceptPrimary.copy(alpha = 0.10f),
                        modifier = Modifier.softClickable { PlaybackTempoManager.setSemitones(v) }
                    ) {
                        Text(
                            text = if (v == 0) {
                                if (isEnglish) "0" else "原调"
                            } else if (v > 0) "+$v" else "$v",
                            color = if (active) MaterialTheme.colorScheme.onPrimary else primaryText,
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
