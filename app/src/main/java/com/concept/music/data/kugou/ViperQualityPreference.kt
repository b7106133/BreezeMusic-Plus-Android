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

    /** 按偏好重排请求顺序：偏好档在前，其余按原顺序回落。 */
    fun orderedChannels(full: List<String>): List<String> {
        val head = load().channel
        if (head !in full) return full
        return (listOf(head) + full).distinct()
    }
}
