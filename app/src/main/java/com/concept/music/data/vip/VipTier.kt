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
        // 官方个人中心口径（概念版 a0$b.b 直读，最权威）：
        //   ext_vip.user_type 位掩码 16 超级 / 8 豪华概念 / 1 畅听
        //   svip_end_time / su_vip_end_time 未过期即为超级VIP
        val ext = VipExtSignals.signals.value
        if (ext.userType >= 0) {
            when {
                (ext.userType and 16) != 0 -> return VipTier.SVIP
                (ext.userType and 8) != 0 -> return VipTier.CONCEPT
                (ext.userType and 1) != 0 -> return VipTier.CHANGTING
            }
        }
        if (VipExtSignals.svipActive()) return VipTier.SVIP
        val snapshot = state.snapshot
        val userType = snapshot.vipUserType
        if (userType >= 0) {
            return when {
                (userType and 16) != 0 -> VipTier.SVIP
                (userType and 8) != 0 -> VipTier.CONCEPT
                (userType and 1) != 0 -> VipTier.CHANGTING
                snapshot.vipType == 6 -> VipTier.CONCEPT
                else -> VipTier.FREE
            }
        }
        // 官方概念版口径（com.kugou.common.useraccount.entity.BusiVip，v5.3.4 实测）：
        //   isVip()   = is_vip==1 && "svip"  -> getVipPriority()=100（最高档）
        //   isWkVip() = is_vip==1 && "wvip"  -> 90
        //   isCtVip() = is_vip==1 && "tvip"  -> 80（畅听）
        //   isQVip()  = is_vip==1 && "qvip"  -> 70
        // 官方把 svip 当最高优先级档，但同一条 svip 既承载超V年卡也承载概念版签到权益，
        // 靠 BusiVip.isPaidVip（1=付费/0=赠送）+ busiType 区分：
        val svip = snapshot.benefits.firstOrNull { it.type == "svip" && it.active }
        if (svip != null) {
            val busi = svip.busiType.lowercase()
            return when {
                busi.contains("concept") || busi.contains("gift") || busi.contains("daily") -> VipTier.CONCEPT
                svip.isPaidVip == 1 -> VipTier.SVIP
                svip.isPaidVip == 0 -> VipTier.CONCEPT
                else -> VipTier.SVIP
            }
        }
        if (snapshot.vipType == 6) return VipTier.CONCEPT
        if (snapshot.active("wvip")) return VipTier.SVIP
        if (snapshot.active("tvip")) return VipTier.CHANGTING
        if (snapshot.active("qvip")) return VipTier.CHANGTING
        return if (snapshot.isVip) VipTier.CHANGTING else VipTier.FREE
    }

    /** 未登录一律视为免费用户。 */
    fun of(loggedIn: Boolean, state: VipUiState): VipTier =
        if (!loggedIn) VipTier.FREE else of(state)
}
