package com.concept.music.data.kugou

import android.content.Context
import android.content.SharedPreferences

/**
 * Hi-Res 档内的蝰蛇音源偏好。
 * 播放页「选择音质」把原来挤在一行的 Hi-Res / 蝰蛇母带 / 全景声拆成三档，
 * 这里只记住用户选的哪一档，真正请求时把对应通道排到最前。
 */
enum class ViperTier(val label: String, val channel: String) {
    HIRES("Hi-Res 24bit", "high"),
    TAPE("蝰蛇母带", "viper_tape"),
    ATMOS("蝰蛇全景声", "viper_atmos")
}

object ViperQualityPreference {
    private const val PREFS = "concept_viper_quality"
    private const val KEY = "tier"
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        }
    }

    fun load(): ViperTier {
        val raw = prefs?.getString(KEY, null) ?: return ViperTier.TAPE
        return ViperTier.entries.firstOrNull { it.name == raw } ?: ViperTier.TAPE
    }

    fun save(tier: ViperTier) {
        prefs?.edit()?.putString(KEY, tier.name)?.apply()
    }

    /**
     * 播放页/列表的音质标签：选了蝰蛇档就显示蝰蛇，不要还显示 Hi-Res。
     * 返回 null 表示不需要改写，沿用原标签。
     */
    fun displayFor(rawLabel: String, isEnglish: Boolean): String? {
        val looksHiRes = rawLabel.contains("Hi-Res", ignoreCase = true) ||
            rawLabel.contains("母带") ||
            rawLabel.contains("蝰蛇") ||
            rawLabel.equals("high", ignoreCase = true)
        if (!looksHiRes) return null
        return when (load()) {
            ViperTier.HIRES -> null
            ViperTier.TAPE -> if (isEnglish) "Viper Tape" else "蝰蛇母带"
            ViperTier.ATMOS -> if (isEnglish) "Viper Atmos" else "蝰蛇全景声"
        }
    }

    /** 按偏好重排请求顺序：偏好档在前，其余按原顺序回落。 */
    fun orderedChannels(full: List<String>): List<String> {
        val head = load().channel
        if (head !in full) return full
        return (listOf(head) + full).distinct()
    }
}
