package com.concept.music.data.vip

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

/**
 * 会员档位「手动校正」。
 *
 * 为什么要它：官方酷狗按 `vip_user_type` 位掩码判档（16 超级 / 8 豪华概念 / 1 畅听），
 * 但 BreezeMusic 这套 vipinfo 接口在部分账号上不下发该字段，或者把概念VIP 塞进
 * product_type=svip 的条目里，单靠字段推断会出现「概念VIP 显示超级VIP」。
 * 自动判定拿不准时，允许用户按自己实际买的套餐钉死一档，避免长期显示错误。
 *
 * AUTO = 全部走接口推断；其余值直接覆盖显示。
 */
object VipTierOverride {

    private const val PREFS = "concept_ui_prefs"
    private const val KEY = "concept_vip_tier_override"

    /** null 表示自动 */
    val tier: MutableState<VipTier?> = mutableStateOf(null)

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        val raw = p.getString(KEY, null)
        tier.value = raw?.let { name -> VipTier.entries.firstOrNull { it.name == name } }
    }

    fun set(value: VipTier?) {
        tier.value = value
        prefs?.edit()?.apply {
            if (value == null) remove(KEY) else putString(KEY, value.name)
        }?.apply()
    }
}
