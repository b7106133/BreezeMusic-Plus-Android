package com.concept.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.concept.music.data.vip.VipTier

/**
 * 三档会员徽章：畅听（青）/ 概念（紫蓝）/ 超级（金），各自独立图标与渐变，
 * 不再一律用同一个「VIP」字样。
 */
@Composable
fun VipTierBadge(
    tier: VipTier,
    modifier: Modifier = Modifier,
    compact: Boolean = true
) {
    if (tier == VipTier.FREE) return
    val colors: List<Color> = when (tier) {
        VipTier.CHANGTING -> listOf(Color(0xFF00C2B0), Color(0xFF12A8C8))
        VipTier.CONCEPT -> listOf(Color(0xFF7C5CFF), Color(0xFF4D7CFF))
        VipTier.SVIP -> listOf(Color(0xFFFFC341), Color(0xFFFF8A00))
        VipTier.FREE -> listOf(Color(0xFF9E9E9E), Color(0xFF757575))
    }
    val icon = when (tier) {
        VipTier.CHANGTING -> Icons.Rounded.Headphones
        VipTier.CONCEPT -> Icons.Rounded.AutoAwesome
        VipTier.SVIP -> Icons.Rounded.WorkspacePremium
        VipTier.FREE -> Icons.Rounded.Headphones
    }
    val textColor = if (tier == VipTier.SVIP) Color(0xFF3A2600) else Color.White
    Row(
        modifier = modifier
            .background(Brush.horizontalGradient(colors), RoundedCornerShape(if (compact) 6.dp else 9.dp))
            .padding(
                horizontal = if (compact) 5.dp else 8.dp,
                vertical = if (compact) 1.5.dp else 3.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tier.label,
            tint = textColor,
            modifier = Modifier.size(if (compact) 9.dp else 12.dp)
        )
        Text(
            text = tier.label,
            color = textColor,
            fontSize = if (compact) 9.5.sp else 11.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false
        )
    }
}
