package com.concept.music.service

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/**
 * HD 音质增强实验室（官方蝰蛇音效链路之外的独立增强级）。
 *
 * 与 [ConceptMasteringAudioProcessor] 串接在其之后，只做四件官方「增强音质」里
 * 母带管线没有的事：
 *  1. 次谐波合成（Sub-Harmonic Synth）：从 120Hz 以下能量派生 30~70Hz 正弦，
 *     让小喇叭/耳机也能感到「下潜更深」的虚拟低频（官方 viper_blackdiamond 同思路）。
 *  2. 三段动态压缩（Multiband Compressor）：200Hz / 2.5kHz 两个分频点，
 *     提升密度与平均响度而不糊（官方「蝰蛇清晰」的量感来源）。
 *  3. M/S 立体声拓宽：只放侧信号、120Hz 以下强制单声道，声场变宽但不散低频。
 *  4. 4× 插值真峰值限幅：限制 ceiling 可调到 -0.3dB 而不削波。
 *
 * 全部参数来自 [HdEnhanceSettings]，默认关闭，关闭时零拷贝直通。
 */
@OptIn(UnstableApi::class)
class HdEnhanceAudioProcessor : BaseAudioProcessor() {

    private var sampleRate = 44100
    private var channelCount = 2

    // 一阶滤波状态
    private var lp120L = 0.0
    private var lp120R = 0.0
    private var lp120Side = 0.0
    private var lp200L = 0.0
    private var lp200R = 0.0
    private var lp2500L = 0.0
    private var lp2500R = 0.0
    private var subLowMid = 0.0

    // 包络与振荡器
    private var subEnv = 0.0
    private var subPhase = 0.0
    private var envLo = 0.0
    private var envMid = 0.0
    private var envHi = 0.0
    private var gainLo = 1.0
    private var gainMid = 1.0
    private var gainHi = 1.0
    private var tpGain = 1.0
    private var prevL = 0.0
    private var prevR = 0.0

    // 系数缓存
    private var a120 = 0.0
    private var a200 = 0.0
    private var a2500 = 0.0
    private var aSubEnv = 0.0
    private var aEnvFast = 0.0
    private var aEnvSlow = 0.0
    private var aTpRelease = 0.0

    private fun coeff(fc: Double) = 1.0 - exp(-2.0 * PI * fc / sampleRate)

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        sampleRate = inputAudioFormat.sampleRate.coerceIn(8000, 384000)
        channelCount = inputAudioFormat.channelCount
        a120 = coeff(120.0)
        a200 = coeff(200.0)
        a2500 = coeff(2500.0)
        aSubEnv = coeff(9.0)
        aEnvFast = coeff(30.0)
        aEnvSlow = coeff(3.0)
        aTpRelease = coeff(4.0)
        resetState()
        return inputAudioFormat
    }

    override fun onFlush() = resetState()

    override fun onReset() = resetState()

    private fun resetState() {
        lp120L = 0.0; lp120R = 0.0; lp120Side = 0.0
        lp200L = 0.0; lp200R = 0.0; lp2500L = 0.0; lp2500R = 0.0
        subLowMid = 0.0; subEnv = 0.0; subPhase = 0.0
        envLo = 0.0; envMid = 0.0; envHi = 0.0
        gainLo = 1.0; gainMid = 1.0; gainHi = 1.0
        tpGain = 1.0; prevL = 0.0; prevR = 0.0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return
        inputBuffer.order(ByteOrder.LITTLE_ENDIAN)

        val on = HdEnhanceSettings.enabled
        val subAmount = if (on) HdEnhanceSettings.subAmount else 0
        val compAmount = if (on) HdEnhanceSettings.compAmount else 0
        val width = if (on) HdEnhanceSettings.widthPercent else 100
        val ceiling = if (on) HdEnhanceSettings.ceilingLinear() else 1.0
        val subFreq = HdEnhanceSettings.subFreqHz.toDouble()
        val girlPower = subAmount / 100.0

        val encoding = inputAudioFormat.encoding
        val bytesPerSample = when (encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_FLOAT -> 4
            else -> -1
        }
        val active = on && channelCount == 2 && bytesPerSample > 0 &&
            (subAmount > 0 || compAmount > 0 || width != 100)
        val out = replaceOutputBuffer(remaining).order(ByteOrder.LITTLE_ENDIAN)
        if (!active) {
            out.put(inputBuffer)
            out.flip()
            return
        }

        val frames = remaining / (bytesPerSample * 2)
        val subInc = 2.0 * PI * subFreq / sampleRate
        val compRatio = 1.0 + compAmount / 25.0            // 1..5
        val compThr = 0.30 - compAmount * 0.0015           // 0.30 .. 0.15
        val makeup = 1.0 + compAmount * 0.0016             // 最高 +1.6x
        val sideGain = width / 100.0

        var i = 0
        while (i < frames) {
            var l: Double
            var r: Double
            if (encoding == C.ENCODING_PCM_16BIT) {
                l = inputBuffer.short / 32768.0
                r = inputBuffer.short / 32768.0
            } else {
                l = inputBuffer.float.toDouble()
                r = inputBuffer.float.toDouble()
            }

            // ---- 1. M/S 立体声拓宽（低频单声道保护）----
            if (width != 100) {
                var mid = (l + r) * 0.5
                var side = (l - r) * 0.5 * sideGain
                lp120Side += a120 * (side - lp120Side)
                side -= lp120Side           // side 只保留 120Hz 以上
                l = mid + side
                r = mid - side
                mid = 0.0
            }

            // ---- 2. 次谐波合成 ----
            if (subAmount > 0) {
                val mid = (l + r) * 0.5
                lp120L += a120 * (mid - lp120L)
                val low = lp120L
                subEnv += aSubEnv * (abs(low) - subEnv)
                subPhase += subInc
                if (subPhase > 2.0 * PI) subPhase -= 2.0 * PI
                val harmonics = sin(subPhase) * subEnv * girlPower * 0.9
                l += harmonics
                r += harmonics
            }

            // ---- 3. 三段动态压缩 ----
            if (compAmount > 0) {
                lp200L += a200 * (l - lp200L)
                lp200R += a200 * (r - lp200R)
                val loL = lp200L
                val loR = lp200R
                val midL = l - lp200L
                val midR = r - lp200R
                lp2500L += a2500 * (midL - lp2500L)
                lp2500R += a2500 * (midR - lp2500R)
                val mdL = lp2500L
                val mdR = lp2500R
                val hiL = midL - lp2500L
                val hiR = midR - lp2500R

                envLo = max(abs(loL), abs(loR)).coerceAtLeast(envLo * (1 - aEnvSlow))
                envMid = max(abs(mdL), abs(mdR)).coerceAtLeast(envMid * (1 - aEnvFast))
                envHi = max(abs(hiL), abs(hiR)).coerceAtLeast(envHi * (1 - aEnvSlow))

                gainLo = targetGain(envLo, compThr * 1.15, compRatio) * makeup
                gainMid = targetGain(envMid, compThr, compRatio) * makeup
                gainHi = targetGain(envHi, compThr * 0.85, compRatio * 0.8) * makeup

                l = loL * gainLo + mdL * gainMid + hiL * gainHi
                r = loR * gainLo + mdR * gainMid + hiR * gainHi
            }

            // ---- 4. 4× 插值真峰值限幅 ----
            val p1 = abs(prevL + (l - prevL) * 0.25)
            val p2 = abs(prevL + (l - prevL) * 0.5)
            val p3 = abs(prevL + (l - prevL) * 0.75)
            val q1 = abs(prevR + (r - prevR) * 0.25)
            val q2 = abs(prevR + (r - prevR) * 0.5)
            val q3 = abs(prevR + (r - prevR) * 0.75)
            val peak = max(max(max(p1, p2), max(p3, abs(l))), max(max(q1, q2), max(q3, abs(r))))
            if (peak > ceiling) {
                tpGain = (ceiling / peak).coerceAtLeast(0.2)
            } else {
                tpGain += aTpRelease * (1.0 - tpGain)
            }
            l *= tpGain
            r *= tpGain
            prevL = l
            prevR = r

            if (encoding == C.ENCODING_PCM_16BIT) {
                out.putShort((l.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort())
                out.putShort((r.coerceIn(-1.0, 1.0) * 32767.0).toInt().toShort())
            } else {
                out.putFloat(l.toFloat())
                out.putFloat(r.toFloat())
            }
            i++
        }
        out.flip()
    }

    private fun targetGain(env: Double, threshold: Double, ratio: Double): Double {
        if (env <= threshold || env <= 1e-6) return 1.0
        val over = env - threshold
        val limited = threshold + over / ratio
        return (limited / env).coerceIn(0.25, 1.0)
    }
}

/**
 * HD 增强参数（与官方蝰蛇音效参数同名的可调项），默认全关，持久化在 concept_ui_prefs。
 */
object HdEnhanceSettings {

    private const val PREFS = "concept_ui_prefs"
    private const val KEY_ENABLED = "hd_enhance_enabled"
    private const val KEY_SUB = "hd_enhance_sub"
    private const val KEY_SUB_FREQ = "hd_enhance_sub_freq"
    private const val KEY_COMP = "hd_enhance_comp"
    private const val KEY_WIDTH = "hd_enhance_width"
    private const val KEY_CEIL = "hd_enhance_ceiling"

    var enabled by mutableStateOf(false)
    var subAmount by mutableStateOf(0)          // 0..100 次谐波下潜量
    var subFreqHz by mutableStateOf(45)         // 30..70 Hz
    var compAmount by mutableStateOf(0)         // 0..100 三段压缩强度
    var widthPercent by mutableStateOf(100)     // 100..200 声场宽度
    var ceilingDb by mutableStateOf(-1f)        // -3..0 dB 真峰值上限

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        enabled = p.getBoolean(KEY_ENABLED, false)
        subAmount = p.getInt(KEY_SUB, 0).coerceIn(0, 100)
        subFreqHz = p.getInt(KEY_SUB_FREQ, 45).coerceIn(30, 70)
        compAmount = p.getInt(KEY_COMP, 0).coerceIn(0, 100)
        widthPercent = p.getInt(KEY_WIDTH, 100).coerceIn(100, 200)
        ceilingDb = p.getFloat(KEY_CEIL, -1f).coerceIn(-3f, 0f)
    }

    fun persist(enabled: Boolean = this.enabled, sub: Int = subAmount, subFreq: Int = subFreqHz,
        comp: Int = compAmount, width: Int = widthPercent, ceiling: Float = ceilingDb) {
        prefs?.edit()?.apply {
            putBoolean(KEY_ENABLED, enabled)
            putInt(KEY_SUB, sub.coerceIn(0, 100))
            putInt(KEY_SUB_FREQ, subFreq.coerceIn(30, 70))
            putInt(KEY_COMP, comp.coerceIn(0, 100))
            putInt(KEY_WIDTH, width.coerceIn(100, 200))
            putFloat(KEY_CEIL, ceiling.coerceIn(-3f, 0f))
        }?.apply()
    }

    /** ceilingDb -> 线性幅度 */
    fun ceilingLinear(): Double = Math.pow(10.0, ceilingDb / 20.0)
}
