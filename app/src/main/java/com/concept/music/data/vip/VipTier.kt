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
    /**
     * 判定顺序，完全对齐官方酷狗 22.0.0 的位掩码口径：
     * `com.kugou.android.useraccount.vippage.b2`（VipReportUtil$b.run 里映射成 vip_type）：
     *   h(t) = t>=0 && (t and 16) != 0  -> 4 超级VIP
     *   f(t) = t>=0 && (t and 8)  != 0  -> 3 豪华/概念档
     *   e(t) = t>=0 && (t and 1)  != 0  -> 2 畅听VIP（音乐包）
     *   否则                             -> 1 免费
     * 接口没下发 vip_user_type 时，才回退到 busi_vip 的 product_type 判定。
     */
    fun of(state: VipUiState): VipTier {
        VipTierOverride.tier.value?.let { return it }
        val snapshot = state.snapshot
        val hasSvip = snapshot.active("svip")
        val hasTvip = snapshot.active("tvip")
        val conceptMarked = snapshot.vipType == 6
        val userType = snapshot.vipUserType
        if (userType >= 0) {
            return when {
                (userType and 16) != 0 -> VipTier.SVIP
                (userType and 8) != 0 -> VipTier.CONCEPT
                (userType and 1) != 0 -> VipTier.CHANGTING
                conceptMarked -> VipTier.CONCEPT
                else -> VipTier.FREE
            }
        }
        // 接口没下发 vip_user_type 时，busi_vip 的 product_type 只有两档语义：
        //   pt=svip 有效 -> 「概念版权益」= 概念VIP（实测不是官方超级VIP）
        //   pt=tvip 有效 -> 畅听VIP
        // 超级VIP 只能由 vip_user_type & 16 证明，接口不给就一律不显示。
        return when {
            conceptMarked -> VipTier.CONCEPT
            hasSvip -> VipTier.CONCEPT
            hasTvip -> VipTier.CHANGTING
            snapshot.isVip -> VipTier.CHANGTING
            else -> VipTier.FREE
        }
    }

    /** 未登录一律视为免费用户。 */
    fun of(loggedIn: Boolean, state: VipUiState): VipTier =
        if (!loggedIn) VipTier.FREE else of(state)
}
