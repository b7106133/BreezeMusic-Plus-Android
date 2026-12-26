package com.concept.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.concept.music.service.HdEnhanceSettings
import com.concept.music.ui.theme.concept3DCard
import kotlin.math.roundToInt

/**
 * HD 增强实验室：官方蝰蛇链路之外的四项音质增强，默认全关。
 * 与母带引擎串接（PlaybackService.setAudioProcessors），改动即时生效。
 */
@Composable
fun HdEnhanceTab() {
    val enabled = HdEnhanceSettings.enabled
    val sub = HdEnhanceSettings.subAmount
    val subFreq = HdEnhanceSettings.subFreqHz
    val comp = HdEnhanceSettings.compAmount
    val width = HdEnhanceSettings.widthPercent
    val ceiling = HdEnhanceSettings.ceilingDb

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .concept3DCard(cornerRadius = 20.dp, isDark = true, accent = Color(0xFF7C5CFF))
                    .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF7C5CFF))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("HD 增强实验室", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "母带引擎之后的独立增强级：次谐波下潜 · 三段压缩 · 声场拓宽 · 真峰值限幅",
                            fontSize = 11.sp, color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            HdEnhanceSettings.enabled = it
                            HdEnhanceSettings.persist(enabled = it)
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (enabled) "已启用：四项按下方数值实时作用于播放链路" else "已关闭：PCM 零拷贝直通，音染为零",
                    fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.4f)
                )
            }
        }

        item {
            HdSliderCard(
                icon = { Icon(Icons.Rounded.Bolt, null, tint = Color(0xFFFF8A00)) },
                title = "次谐波下潜",
                desc = "从 120Hz 以下能量派生 ${subFreq}Hz 正弦，小喇叭与耳机也能感到更深的低频",
                value = sub, range = 0f..100f, suffix = "%"
            ) { v ->
                HdEnhanceSettings.enabled = true
                HdEnhanceSettings.subAmount = v
                HdEnhanceSettings.persist(enabled = true, sub = v)
            }
        }

        item {
            HdSliderCard(
                icon = { Icon(Icons.Rounded.Tune, null, tint = Color(0xFF00C2B0)) },
                title = "下潜频率",
                desc = "越低越沉、越吃功放余量；45Hz 是耳机与小音箱的折中点",
                value = subFreq, range = 30f..70f, suffix = " Hz"
            ) { v ->
                HdEnhanceSettings.subFreqHz = v
                HdEnhanceSettings.persist(subFreq = v)
            }
        }

        item {
            HdSliderCard(
                icon = { Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFFFC341)) },
                title = "三段动态压缩",
                desc = "200Hz / 2.5kHz 分频，提升密度与平均响度；过高会牺牲瞬态",
                value = comp, range = 0f..100f, suffix = "%"
            ) { v ->
                HdEnhanceSettings.enabled = true
                HdEnhanceSettings.compAmount = v
                HdEnhanceSettings.persist(enabled = true, comp = v)
            }
        }

        item {
            HdSliderCard(
                icon = { Icon(Icons.Rounded.SurroundSound, null, tint = Color(0xFF4D7CFF)) },
                title = "声场宽度",
                desc = "只放侧信号、120Hz 以下强制单声道，声场变宽而不散低频",
                value = width, range = 100f..200f, suffix = "%"
            ) { v ->
                HdEnhanceSettings.enabled = true
                HdEnhanceSettings.widthPercent = v
                HdEnhanceSettings.persist(enabled = true, width = v)
            }
        }

        item {
            HdSliderCard(
                icon = { Icon(Icons.Rounded.Bolt, null, tint = Color(0xFF00E0A0)) },
                title = "真峰值上限",
                desc = "4× 插值检测真实峰值；-0.3dB 最响且不削波，-3dB 最保守",
                value = (ceiling * 10).roundToInt(),
                range = -30f..0f,
                suffix = " dB",
                display = "%.1f dB".format(ceiling)
            ) { v ->
                HdEnhanceSettings.enabled = true
                HdEnhanceSettings.ceilingDb = v / 10f
                HdEnhanceSettings.persist(enabled = true, ceiling = v / 10f)
            }
        }

        item {
            Text(
                "说明：以上四项与「声场调音」「参量均衡」互不冲突，可叠加使用；" +
                    "若出现失真，先降次谐波下潜量，再降压缩强度。",
                fontSize = 10.5.sp,
                color = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun HdSliderCard(
    icon: @Composable () -> Unit,
    title: String,
    desc: String,
    value: Int,
    range: ClosedFloatingPointRange<Float>,
    suffix: String,
    display: String? = null,
    onChange: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .concept3DCard(cornerRadius = 18.dp, isDark = true, accent = Color(0xFF4D7CFF))
            .background(Color.White.copy(alpha = 0.045f), RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            icon()
            Spacer(Modifier.width(10.dp))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            Text(
                display ?: "$value$suffix",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.75f)
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(desc, fontSize = 10.5.sp, color = Color.White.copy(alpha = 0.42f))
        Slider(
            value = value.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range
        )
    }
}
