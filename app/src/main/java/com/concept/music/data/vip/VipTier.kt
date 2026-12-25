package com.concept.music.data.vip

import com.concept.music.data.kugou.VipUiState

/**
 * 酷狗官方会员体系的三档，对齐酷狗 App：
 * - 畅听VIP（tvip / 音乐包）：SQ 无损与歌词等基础权益；
 * - 概念VIP（busi_type=concept，vip_type=6）：概念版专属，含部分 Hi-Res；
 * - 超级VIP（svip）：蝰蛇母带 / 蝰蛇全景声 / 24bit 母带下载。
 */
enum class VipTier(val label: String, val enLabel: String, val short: String) {
    FREE("普通用户", "Free", "免费"),
    CHANGTING("畅听VIP", "Listen VIP", "畅听"),
    CONCEPT("概念VIP", "Concept VIP", "概念"),
    SVIP("超级VIP", "Super VIP", "超级");

    val isSvip: Boolean get() = this == SVIP
    val isPaid: Boolean get() = this != FREE
}

object VipTierResolver {
    /** 解析顺序：超级VIP > 概念VIP > 畅听VIP > 免费。 */
    fun of(state: VipUiState): VipTier {
        val snapshot = state.snapshot
        val hasSvip = snapshot.active("svip")
        val hasTvip = snapshot.active("tvip")
        val conceptMarked = snapshot.vipType == 6
        return when {
            // 概念VIP 标记优先：概念版接口会把概念VIP 混在 svip 条目里下发
            conceptMarked && (hasTvip || snapshot.isVip) -> VipTier.CONCEPT
            hasSvip -> VipTier.SVIP
            hasTvip -> VipTier.CHANGTING
            snapshot.isVip -> VipTier.CHANGTING
            else -> VipTier.FREE
        }
    }

    /** 未登录一律视为免费用户。 */
    fun of(loggedIn: Boolean, state: VipUiState): VipTier =
        if (!loggedIn) VipTier.FREE else of(state)
}
