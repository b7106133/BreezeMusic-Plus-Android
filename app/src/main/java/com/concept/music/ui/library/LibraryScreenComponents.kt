package com.concept.music.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.concept.music.data.kugou.AccountProfile
import com.concept.music.data.model.*
import com.concept.music.ui.components.LibraryShortcutGlyph
import com.concept.music.ui.components.RefinedShortcutBadge
import com.concept.music.ui.components.rememberOptimizedAsyncImageModel
import com.concept.music.ui.components.AvatarFrameStore
import com.concept.music.ui.components.DynamicAvatar
import com.concept.music.ui.theme.ConceptCardEffect
import com.concept.music.ui.theme.conceptCardEffect
import com.concept.music.ui.theme.concept3DCard
import com.concept.music.ui.theme.conceptFlowingBorder
import com.concept.music.ui.theme.ConceptMintAccent
import com.concept.music.ui.theme.ConceptPrimary
import com.concept.music.ui.theme.LocalIsDarkTheme
import com.concept.music.ui.theme.VipGold
import com.concept.music.ui.theme.conceptElevatedSurfaceColor
import com.concept.music.ui.theme.conceptFloatingCardColor
import com.concept.music.ui.theme.softCardClickable
import com.concept.music.ui.theme.ConceptFluidRefreshIcon
import com.concept.music.ui.theme.softClickable

/**
 * 头像账号与听歌等级时长一体式融合名片卡：
 * - 上层：用户头像（右下角内嵌 Lv.xx 勋章）+ 昵称与 VIP 金标 + 账号管理胶囊
 * - 下层：内嵌式听歌等级进度与累计时长仪表舱 + 云端同步按钮
 */
@Composable
internal fun UnifiedProfileAndGradeCard(
    profile: AccountProfile?,
    isLoggedIn: Boolean,
    isVip: Boolean = false,
    userGrade: UserGradeInfo,
    isGradeSyncing: Boolean,
    onAccountAction: () -> Unit,
    onSyncGrade: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val isEn = com.concept.music.util.LocalIsEnglishUi.current
    val cardColor = conceptFloatingCardColor()
    val elevatedColor = conceptElevatedSurfaceColor()
    val mintAccent = if (isDark) Color(0xFF26DEBF) else ConceptMintAccent

    var syncClickSpin by remember { mutableIntStateOf(0) }

    val cardBrush = if (isDark) {
        Brush.linearGradient(
            listOf(Color(0xFF16243A), Color(0xFF131B2B))
        )
    } else {
        Brush.linearGradient(
            listOf(Color(0xFFFFFFFF), Color(0xFFF3F8FF))
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardColor,
        shadowElevation = if (isDark) 0.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .concept3DCard(
                cornerRadius = 22.dp,
                isDark = isDark,
                accent = ConceptPrimary,
                elevation = 1.1f,
                snow = true
            )
            .conceptFlowingBorder(
                cornerRadius = 22.dp,
                isDark = isDark,
                accent = ConceptPrimary,
                accent2 = mintAccent,
                strokeWidth = 1.8.dp,
                durationMs = 4600
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 上层：头像 + 昵称与 VIP 标识 + 极简文字链入口（去除胶囊按钮堆叠）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 头像 + 动态挂件：点头像直接开挂件面板（挂件 + 特效范围 + 重置）
                val avatarCtx = androidx.compose.ui.platform.LocalContext.current
                LaunchedEffect(avatarCtx) { AvatarFrameStore.load(avatarCtx) }
                var showFramePicker by remember { mutableStateOf(false) }
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.softClickable { showFramePicker = true },
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    DynamicAvatar(
                        avatarUrl = profile?.avatarUrl,
                        size = 54.dp,
                        style = AvatarFrameStore.style.value
                    )
                }
                if (showFramePicker) {
                    com.concept.music.ui.components.AvatarFramePickerDialog { showFramePicker = false }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = profile?.nickname ?: if (isEn) "Sign In" else "登录酷狗账号",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (isLoggedIn) {
                            // 三档会员各用自己的徽章与图标，不再统一显示「VIP」
                            val vipTierState = com.concept.music.data.vip.VipManager.vip.state
                                .collectAsState().value
                            val vipTier = com.concept.music.data.vip.VipTierResolver.of(true, vipTierState)
                            if (vipTier != com.concept.music.data.vip.VipTier.FREE) {
                                com.concept.music.ui.components.VipTierBadge(vipTier)
                            }
                            // VIP 徽章后面直接给「切换账号」，不用绕到右侧账号管理
                            Surface(
                                shape = CircleShape,
                                color = ConceptPrimary.copy(alpha = 0.12f),
                                modifier = Modifier.softClickable(onClick = onAccountAction)
                            ) {
                                Text(
                                    text = if (isEn) "Switch" else "切换账号",
                                    color = ConceptPrimary,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                                )
                            }
                        }
                    }

                    if (!isEn || !isLoggedIn) {
                        Text(
                            text = if (isEn) {
                                "Sign in to sync playlists"
                            } else if (isLoggedIn) {
                                "云端曲库与听歌等级已同步"
                            } else {
                                "登录同步云端歌单与听歌时长"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .softClickable(onClick = onAccountAction)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isEn) {
                            if (isLoggedIn) "Account" else "Sign In"
                        } else {
                            if (isLoggedIn) "账号管理" else "立即登录"
                        },
                        color = ConceptPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = ConceptPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
            )

            // 下层：开放式听歌等级与累计时长展示（仅展示账号等级与累计听歌时长，移除等级进度条）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = mintAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Lv.${userGrade.level}",
                        color = mintAccent,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    val listenTimeLabel = if (isEn) {
                        val totalMins = userGrade.effectiveListenMinutes.coerceAtLeast(0L)
                        if (totalMins < 60L) "·  ${totalMins}m" else "·  ${totalMins / 60L}h ${totalMins % 60L}m"
                    } else {
                        "·  累计听歌 ${userGrade.displayListenTimeText}"
                    }
                    Text(
                        text = listenTimeLabel,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .softClickable(enabled = !isGradeSyncing) {
                            syncClickSpin += 1
                            onSyncGrade()
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    ConceptFluidRefreshIcon(
                        tint = ConceptPrimary,
                        isRefreshing = isGradeSyncing,
                        spinTrigger = syncClickSpin,
                        modifier = Modifier.size(13.5.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isEn) {
                            if (isGradeSyncing) "Syncing" else "Sync"
                        } else {
                            if (isGradeSyncing) "同步中" else "同步云端"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ConceptPrimary,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
internal fun MediaShortcutCard(
    title: String,
    subtitle: String,
    glyph: LibraryShortcutGlyph,
    iconTint: Color,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val titleColor = if (isDark) Color.White else Color(0xFF101C2E)
    val subColor = if (isDark) Color.White.copy(alpha = 0.65f) else Color(0xFF4F6482)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = 70.dp)
            .concept3DCard(
                cornerRadius = 20.dp,
                isDark = isDark,
                accent = iconTint,
                elevation = 1.05f
            )
            .conceptFlowingBorder(
                cornerRadius = 20.dp,
                isDark = isDark,
                accent = iconTint,
                accent2 = iconTint.copy(alpha = 0.55f),
                strokeWidth = 1.5.dp,
                durationMs = 6200
            )
            .softCardClickable(shape = RoundedCornerShape(20.dp), onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(gradientColors))
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RefinedShortcutBadge(
                glyph = glyph,
                accentColor = iconTint,
                size = 34.dp
            )
            Spacer(modifier = Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                val isEnCard = com.concept.music.util.LocalIsEnglishUi.current
                if (isEnCard) {
                    com.concept.music.util.AdaptiveSingleLineText(
                        text = title,
                        color = titleColor,
                        maxFontSize = 14.sp,
                        minFontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = titleColor,
                            fontSize = 14.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = subColor,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
