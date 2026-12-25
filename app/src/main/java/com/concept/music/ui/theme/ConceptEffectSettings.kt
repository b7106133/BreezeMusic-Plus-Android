package com.concept.music.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

/**
 * 卡片边框动效（流光巡游 / 星尘 / 弧光 / 电弧）的全局开关。
 * 用户明确要求默认关闭：这类旋转光点铺在多个卡片上会让人眼花，需要时在
 * 「我的 → 设置 → 动效与性能」里手动开。
 */
object ConceptEffectSettings {

    private const val PREFS = "concept_ui_prefs"
    private const val KEY_ENABLED = "concept_card_effects"

    val enabled: MutableState<Boolean> = mutableStateOf(false)
    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        enabled.value = p.getBoolean(KEY_ENABLED, false)
    }

    fun setEnabled(value: Boolean) {
        enabled.value = value
        prefs?.edit()?.putBoolean(KEY_ENABLED, value)?.apply()
    }
}
