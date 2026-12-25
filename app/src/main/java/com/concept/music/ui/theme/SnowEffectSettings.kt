package com.concept.music.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf

/**
 * 卡片落雪动效的全局开关与密度。
 * 默认开启（低密度 10 颗），低端机可在设置里直接关掉，避免滚动时多卡片同时动画造成掉帧。
 */
object SnowEffectSettings {
    private const val PREFS = "concept_snow_effect"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_DENSITY = "density"

    val enabled = mutableStateOf(true)
    val density = mutableStateOf(10)

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        enabled.value = p.getBoolean(KEY_ENABLED, true)
        density.value = p.getInt(KEY_DENSITY, 10).coerceIn(4, 28)
    }

    fun setEnabled(value: Boolean) {
        enabled.value = value
        prefs?.edit()?.putBoolean(KEY_ENABLED, value)?.apply()
    }

    fun setDensity(value: Int) {
        val clamped = value.coerceIn(4, 28)
        density.value = clamped
        prefs?.edit()?.putInt(KEY_DENSITY, clamped)?.apply()
    }
}
