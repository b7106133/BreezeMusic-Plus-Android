package com.concept.music.service

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.pow

/**
 * 全局变速 / 变调控制器（v1.0）。
 *
 * 处理链路的物理位置说明：
 * `PlaybackService` 构建 `DefaultAudioSink` 时显式调用了 `setEnableAudioTrackPlaybackParams(false)`，
 * 因此 Media3 不会把 speed 下沉到 AudioTrack 原生变速（那样会连音高一起拖拉，出现"磁带机"效应），
 * 而是统一由 DefaultAudioSink 内置的 SonicAudioProcessor 做时域重采样：
 * - `speed != 1f && pitch == 1f`：变速不变调（Sonic 拉伸时长，音高锁死）；
 * - `speed == 1f && pitch != 1f`：变调不变速（Sonic 重定音高，时长锁死）；
 * - 两者同时 != 1：时长与音高独立解耦（Sonic 的经典用法）。
 *
 * 零损耗旁路：当 speed == 1.0 且半音 == 0 时直接下发 `PlaybackParameters.DEFAULT`，
 * SonicAudioProcessor 在 `isActive()` 中即判定为非激活并整链短路，不产生任何重采样与额外 CPU 占用，
 * 也不改变默认输出的 Bit-Perfect 直通路径——这是"变速变调"做的第一层优化。
 *
 * 第二层优化（跨切歌/交叉淡变）：`DualDeckCrossfadePlayer.setPlaybackParameters()` 会把参数缓存进
 * `cachedPlaybackParameters`，副 deck 预加载、换槽、交叉淡变接管时自动继承同一组参数，
 * 因此切歌瞬间不会出现 1.0× 闪跳；交叉淡变的墙钟时长换算（computeWallDelayMs）也已经按当前 speed 折算。
 */
object PlaybackTempoManager {

    const val MIN_SPEED = 0.5f
    const val MAX_SPEED = 2.0f
    const val MIN_SEMITONES = -12
    const val MAX_SEMITONES = 12

    private const val PREFS_NAME = "breeze_playback_tempo"
    private const val KEY_SPEED = "tempo_speed"
    private const val KEY_SEMITONES = "tempo_semitones"

    private var prefs: SharedPreferences? = null

    private val _speed = MutableStateFlow(1f)
    val speed: StateFlow<Float> = _speed.asStateFlow()

    private val _semitones = MutableStateFlow(0)
    val semitones: StateFlow<Int> = _semitones.asStateFlow()

    private val _parameters = MutableStateFlow(PlaybackParameters.DEFAULT)
    val parameters: StateFlow<PlaybackParameters> = _parameters.asStateFlow()

    /** 是否处于 1.0× / 0 半音的原生直通态（Sonic 旁路） */
    val isNeutral: Boolean
        get() = _speed.value == 1f && _semitones.value == 0

    @Synchronized
    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = p
        _speed.value = sanitizeSpeed(p.getFloat(KEY_SPEED, 1f))
        _semitones.value = p.getInt(KEY_SEMITONES, 0).coerceIn(MIN_SEMITONES, MAX_SEMITONES)
        publishParameters(persist = false)
    }

    fun setSpeed(value: Float) {
        val safe = sanitizeSpeed(value)
        if (_speed.value == safe) return
        _speed.value = safe
        publishParameters(persist = true)
    }

    fun setSemitones(value: Int) {
        val safe = value.coerceIn(MIN_SEMITONES, MAX_SEMITONES)
        if (_semitones.value == safe) return
        _semitones.value = safe
        publishParameters(persist = true)
    }

    fun stepSpeed(delta: Float) = setSpeed(_speed.value + delta)

    fun stepSemitones(delta: Int) = setSemitones(_semitones.value + delta)

    fun reset() {
        val changed = _speed.value != 1f || _semitones.value != 0
        _speed.value = 1f
        _semitones.value = 0
        if (changed) publishParameters(persist = true) else publishParameters(persist = false)
    }

    /** 半音 → 频率倍数（十二平均律，A4=440Hz 基准） */
    fun pitchRatioOf(semitones: Int): Float =
        2.0.pow(semitones.coerceIn(MIN_SEMITONES, MAX_SEMITONES) / 12.0).toFloat()

    /** 半音对应的音名提示，例如 +3 → "C4→D#4" 仅用于 UI 文案 */
    fun semitoneLabel(semitones: Int): String = when {
        semitones == 0 -> "原调"
        semitones > 0 -> "+$semitones 半音"
        else -> "$semitones 半音"
    }

    /** 下发给播放器；player 为空时静默忽略（服务尚未起播） */
    fun applyTo(player: Player?) {
        val target = player ?: return
        runCatching { target.playbackParameters = _parameters.value }
    }

    private fun publishParameters(persist: Boolean) {
        val s = _speed.value
        val st = _semitones.value
        _parameters.value = if (s == 1f && st == 0) {
            PlaybackParameters.DEFAULT
        } else {
            // speed 与 pitch 严格解耦：pitch 只吃半音，speed 只吃倍速
            PlaybackParameters(s, pitchRatioOf(st))
        }
        if (persist) {
            prefs?.edit()
                ?.putFloat(KEY_SPEED, s)
                ?.putInt(KEY_SEMITONES, st)
                ?.apply()
        }
    }

    private fun sanitizeSpeed(raw: Float): Float {
        val clamped = raw.coerceIn(MIN_SPEED, MAX_SPEED)
        // 0.05× 步进对齐，避免浮点抖出 1.0000001 导致 Sonic 误判为非旁路态
        return (Math.round(clamped / 0.05f) * 0.05f).coerceIn(MIN_SPEED, MAX_SPEED)
    }
}
