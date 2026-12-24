package com.concept.music.service

import android.media.audiofx.PresetReverb
import java.util.concurrent.atomic.AtomicInteger

enum class ReverbMode(
    val label: String,
    val preset: Short,
    val roomScale: Float,
    val decayFeedback: Float,
    val damping: Float,
    val wetMix: Float
) {
    NONE("无混响", PresetReverb.PRESET_NONE, 0f, 0f, 0f, 0f),
    SMALL_ROOM("小型房间", PresetReverb.PRESET_SMALLROOM, 0.52f, 0.44f, 0.42f, 0.18f),
    MEDIUM_ROOM("中型房间", PresetReverb.PRESET_MEDIUMROOM, 0.70f, 0.56f, 0.36f, 0.23f),
    LARGE_ROOM("大型房间", PresetReverb.PRESET_LARGEROOM, 0.86f, 0.66f, 0.32f, 0.27f),
    MEDIUM_HALL("音乐大厅", PresetReverb.PRESET_MEDIUMHALL, 1.00f, 0.74f, 0.28f, 0.31f),
    LARGE_HALL("混响礼堂", PresetReverb.PRESET_LARGEHALL, 1.18f, 0.81f, 0.24f, 0.36f),
    PLATE("录音室板式", PresetReverb.PRESET_PLATE, 0.78f, 0.76f, 0.18f, 0.29f)
}

/**
 * 发烧友级参量均衡器 (Parametric EQ) 单频段滤波器拓扑类型
 */
enum class PeqFilterType(val label: String, val shortTag: String, val desc: String) {
    PEAK("峰值对称 (Peak)", "PK", "标准钟形参量均衡，精准增减指定频点"),
    LOW_SHELF("低架搁架 (Low-Shelf)", "LS", "平滑抬升或衰减频点以下的全部低频"),
    HIGH_SHELF("高架搁架 (High-Shelf)", "HS", "平滑延伸或柔化频点以上的全部高频"),
    NOTCH("窄带陷波 (Notch)", "NT", "精准消除耳道谐振峰或驻波刺耳频点"),
    BAND_PASS("带通聚焦 (Band-Pass)", "BP", "温和聚焦频段能量并收敛两侧杂讯")
}

/**
 * 发烧友声学目标参考曲线（一键加载经典声学实验室目标频响）
 */
enum class AudiophileTargetCurve(
    val label: String,
    val subtitle: String,
    val tenBandMb: List<Int>,
    val tenBandQ: List<Float>,
    val tenBandTypes: List<PeqFilterType>
) {
    HARMAN_IE_2019(
        label = "哈曼曲线",
        subtitle = "Harman Target · 权威下潜与自然贴耳人声",
        tenBandMb = listOf(520, 440, 180, -80, -40, 140, 380, 420, 240, 180),
        tenBandQ = listOf(0.75f, 0.90f, 1.10f, 1.40f, 1.20f, 1.10f, 1.35f, 1.60f, 1.40f, 0.90f),
        tenBandTypes = listOf(
            PeqFilterType.LOW_SHELF, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK,
            PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.HIGH_SHELF
        )
    ),
    DIFFUSE_FIELD(
        label = "弥散场参考",
        subtitle = "Diffuse Field · 开阔声场与高器乐分离度",
        tenBandMb = listOf(120, 100, 60, 0, 80, 220, 360, 320, 280, 340),
        tenBandQ = listOf(0.80f, 1.00f, 1.20f, 1.20f, 1.10f, 1.15f, 1.30f, 1.50f, 1.30f, 0.85f),
        tenBandTypes = listOf(
            PeqFilterType.LOW_SHELF, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK,
            PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.HIGH_SHELF
        )
    ),
    VOCAL_SILK(
        label = "人声丝绒",
        subtitle = "中频密度强化 + 6kHz 齿音陷波柔化",
        tenBandMb = listOf(-140, -60, 80, 220, 340, 440, 380, -180, 160, 240),
        tenBandQ = listOf(0.90f, 1.10f, 1.20f, 1.00f, 0.95f, 1.05f, 1.25f, 2.80f, 1.40f, 0.90f),
        tenBandTypes = listOf(
            PeqFilterType.LOW_SHELF, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK,
            PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.HIGH_SHELF
        )
    ),
    SUB_AUDIOPHILE(
        label = "HiFi深潜低频",
        subtitle = "极低频 +6dB 弹性下潜 · 250Hz 净空防浑浊",
        tenBandMb = listOf(620, 540, 260, -160, -60, 60, 180, 240, 280, 320),
        tenBandQ = listOf(0.70f, 0.85f, 1.15f, 1.65f, 1.30f, 1.20f, 1.25f, 1.40f, 1.30f, 0.85f),
        tenBandTypes = listOf(
            PeqFilterType.LOW_SHELF, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK,
            PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.PEAK, PeqFilterType.HIGH_SHELF
        )
    ),
    STUDIO_MONITOR(
        label = "监听平直",
        subtitle = "0dB 录音室母带直通参考基准",
        tenBandMb = List(10) { 0 },
        tenBandQ = List(10) { 1.20f },
        tenBandTypes = List(10) { PeqFilterType.PEAK }
    )
}

/**
 * 用户自定义参量均衡存档槽位
 */
data class CustomPeqSlot(
    val slotIndex: Int,
    val name: String,
    val tenBandLevels: List<Int>,
    val tenBandQFactors: List<Float>,
    val tenBandCenterHz: List<Float>,
    val tenBandFilterTypes: List<PeqFilterType>,
    val preampGainDb: Float = 0f,
    val highPassHz: Int = 0,
    val lowPassHz: Int = 20000
)

/**
 * 实时音频频谱与律动遥测中心 (`AudioRhythmTelemetry`)：
 * 由 `ConceptMasteringAudioProcessor` 在音频渲染线程以零锁方式实时更新（即使音效处于 OFF 直通状态也会只读采样），
 * 供播放页「律动光晕 (RHYTHM_HALO)」背景与「参量均衡器」频谱分析仪实现跟不同歌曲同频共振的真实律动。
 */
object AudioRhythmTelemetry {
    /**
     * 车机独立包按需遥测门控：仅在前台可见且使用「律动光晕」背景时采样三频 RMS，
     * 切后台导航/熄屏或切换其他背景时直接跳过 PCM 能量计算以节省音频渲染线程 CPU。
     */
    private val activeConsumerCount = AtomicInteger(0)

    @Volatile var telemetrySamplingEnabled: Boolean = false

    @Volatile var onTelemetryActiveChanged: ((Boolean) -> Unit)? = null

    fun acquireConsumer() {
        if (activeConsumerCount.incrementAndGet() == 1) {
            telemetrySamplingEnabled = true
            onTelemetryActiveChanged?.invoke(true)
        } else if (!telemetrySamplingEnabled) {
            telemetrySamplingEnabled = true
            onTelemetryActiveChanged?.invoke(true)
        }
    }

    fun releaseConsumer() {
        val remaining = activeConsumerCount.updateAndGet { if (it > 0) it - 1 else 0 }
        val nextEnabled = remaining > 0
        if (telemetrySamplingEnabled != nextEnabled) {
            telemetrySamplingEnabled = nextEnabled
            onTelemetryActiveChanged?.invoke(nextEnabled)
        }
    }

    @Volatile var bassEnergy: Float = 0f
    @Volatile var midEnergy: Float = 0f
    @Volatile var highEnergy: Float = 0f
    @Volatile var overallLevel: Float = 0f
    @Volatile var beatImpulse: Float = 0f
    @Volatile var headroomGainDb: Float = 0f
    @Volatile var limiterGainReductionDb: Float = 0f
    @Volatile var lastUpdateMs: Long = 0L

    private val bins = FloatArray(10)

    fun updateBins(newBins: FloatArray) {
        val len = minOf(bins.size, newBins.size)
        for (i in 0 until len) {
            bins[i] = newBins[i].coerceIn(0f, 1f)
        }
    }

    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean =
        (nowMs - lastUpdateMs) in 0L..600L
}

/**
 * 酷狗蝰蛇音效六大分类体系（对齐酷狗官方蝰蛇音效开放平台与 KuGouMusicApi 音效模块）
 */
enum class ViperEffectCategory(val key: String, val label: String, val subtitle: String) {
    ALL("all", "全部音效", "酷狗蝰蛇全量声学矩阵"),
    FLAGSHIP("flagship", "官方旗舰", "亿级听友首选王牌音效"),
    SPATIAL_3D("spatial_3d", "3D空间", "全息声场与现场环绕还原"),
    RETRO_ANALOG("retro_analog", "复古介质", "黑胶母带、磁带与电子管胆味"),
    GENRE_VOCAL("genre_vocal", "曲风人声", "古风、民谣、ACG与电音特调"),
    DEVICE_CAR("device_car", "耳机车载", "针对耳机声学与车厢反射定制")
}

/**
 * 酷狗蝰蛇音效与专业均衡器预设全集
 * 保留全部原有枚举常量名以兼容单元测试，并扩充酷狗核心蝰蛇音效库与详细声学参数
 */
enum class EffectPreset(
    val label: String,
    val desc: String,
    val category: ViperEffectCategory = ViperEffectCategory.FLAGSHIP,
    val isEqPreset: Boolean = false,
    val usageBadge: String = "官方认证",
    val acousticTags: List<String> = listOf("蝰蛇DSP", "高解析"),
    val modeId: String = "0"
) {
    OFF(
        label = "关闭音效",
        desc = "原汁原味原生直通输出",
        category = ViperEffectCategory.FLAGSHIP,
        isEqPreset = true,
        usageBadge = "FastMixer直通",
        acousticTags = listOf("0音染", "Bit-Perfect")
    ),
    FLAT(
        label = "平直均衡",
        desc = "全频段 0dB 平直参考响应",
        category = ViperEffectCategory.FLAGSHIP,
        isEqPreset = true,
        usageBadge = "监听基准",
        acousticTags = listOf("平直响应", "参考级")
    ),

    // 1. 官方旗舰音效 (Flagship Viper)
    VIPER_3D(
        label = "3D丽音",
        desc = "环绕立体声场与晶莹高频泛音，给你极致听觉感受",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "5.4亿人使用",
        acousticTags = listOf("3D声场", "高频晶莹", "旗舰王牌"),
        modeId = "1001"
    ),
    VIPER_BASS(
        label = "超重低音",
        desc = "澎湃低频下潜与弹性瞬态冲击，低音浑厚不轰头",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "5.8亿人使用",
        acousticTags = listOf("深沉下潜", "低频动态", "节奏澎湃"),
        modeId = "1002"
    ),
    VIPER_VOCAL(
        label = "纯净人声",
        desc = "还原音频中每一个人声呼吸细节，中频温润贴耳",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "4.2亿人使用",
        acousticTags = listOf("人声贴耳", "齿音柔化", "通透中频"),
        modeId = "1003"
    ),
    VIPER_HIFI(
        label = "HiFi现场",
        desc = "逼真丰富的现场微动态与宽阔舞台结像感",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "3.1亿人使用",
        acousticTags = listOf("临场还原", "微动态", "高保真"),
        modeId = "1004"
    ),
    VIPER_PANORAMA_51(
        label = "5.1全景声",
        desc = "多声道球形全息影院声场，沉浸式环绕听感",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "2.5亿人使用",
        acousticTags = listOf("5.1多声道", "分轨空间", "影院包裹"),
        modeId = "1005"
    ),
    VIPER_BLACK_DIAMOND(
        label = "黑钻蝰蛇·母带",
        desc = "多重谐波修复技术，还原黑胶母带光泽与微细节",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "1.9亿人使用",
        acousticTags = listOf("谐波修复", "母带重塑", "VIP臻享"),
        modeId = "1006"
    ),
    VIPER_CLEAR_MASTER(
        label = "蝰蛇·超清母带",
        desc = "192kHz采样率声学补偿，展现极高频空气泛音",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "2.2亿人使用",
        acousticTags = listOf("192kHz感", "空气泛音", "超高解析"),
        modeId = "1007"
    ),

    // 2. 3D 空间与现场 (3D & Spatial)
    VIPER_3D_ROTATE(
        label = "3D旋转",
        desc = "声源360°环绕头部动态轨迹旋转，灵动空间漫游",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "1.6亿人使用",
        acousticTags = listOf("360°轨迹", "双耳渲染", "头部环绕"),
        modeId = "2001"
    ),
    VIPER_SURROUND(
        label = "全景环绕",
        desc = "360°沉浸式声场扩展，打破耳机头中效应",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "2.1亿人使用",
        acousticTags = listOf("全息声场", "消除头中感", "宽阔包裹"),
        modeId = "2002"
    ),
    VIPER_CONCERT(
        label = "大型演唱会",
        desc = "万人露天体育场恢弘声学反射与舞台纵深感",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "1.3亿人使用",
        acousticTags = listOf("万人场馆", "远场混响", "恢弘声场"),
        modeId = "2003"
    ),
    VIPER_LIVEHOUSE(
        label = "Livehouse前排",
        desc = "近场舞台监听与热烈低频空气感，犹如置身第一排",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "9400万人使用",
        acousticTags = listOf("近场舞台", "乐队现场", "鼓点扎实"),
        modeId = "2004"
    ),
    VIPER_STUDIO(
        label = "录音棚监听",
        desc = "近场声学消音室精准结像，还原混音师母带监听台",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "7600万人使用",
        acousticTags = listOf("精准结像", "近场监听", "三频均衡"),
        modeId = "2005"
    ),

    // 3. 复古与模拟介质 (Retro & Analog Media)
    VIPER_VINYL(
        label = "黑胶唱片",
        desc = "温润复古模拟偶次谐波，柔和顺滑耐听",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "1.8亿人使用",
        acousticTags = listOf("偶次谐波", "温润模拟", "黑胶声底"),
        modeId = "3001"
    ),
    VIPER_TAPE(
        label = "复古磁带机",
        desc = "80年代Walkman二氧化铬磁带微饱和与温暖中低频",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "1.1亿人使用",
        acousticTags = listOf("磁带饱和", "复古怀旧", "柔和顺滑"),
        modeId = "3002"
    ),
    VIPER_TUBE(
        label = "黄金胆机电子管",
        desc = "经典甲类真空电子管放大器润色，人声醇厚浓郁",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "8500万人使用",
        acousticTags = listOf("真空胆味", "醇厚中频", "柔和泛音"),
        modeId = "3003"
    ),
    VIPER_GRAMOPHONE(
        label = "岁月留声机",
        desc = "复古号角中频聚焦与老唱片温暖年代质感",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "5200万人使用",
        acousticTags = listOf("年代号角", "复古胶片", "叙事感"),
        modeId = "3004"
    ),

    // 4. 曲风与人声特调 (Genre & Vocal Special)
    VIPER_GUFENG(
        label = "声乐古风",
        desc = "强化竹笛古筝空灵泛音与国风戏腔清亮穿透力",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "1.4亿人使用",
        acousticTags = listOf("国风器乐", "戏腔清亮", "空灵余韵"),
        modeId = "4001"
    ),
    VIPER_FOLK(
        label = "民谣木吉他",
        desc = "突出木吉他拨弦箱体共鸣与温暖叙事男/女声",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "9600万人使用",
        acousticTags = listOf("原声吉他", "箱体共鸣", "温暖叙事"),
        modeId = "4002"
    ),
    VIPER_ACG(
        label = "ACG燃曲女毒",
        desc = "高密度瞬态响应与清甜高频延伸，专为二次元定制",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "8900万人使用",
        acousticTags = listOf("清甜女毒", "高速瞬态", "华丽高频"),
        modeId = "4003"
    ),
    VIPER_EDM(
        label = "电音俱乐部",
        desc = "极速超低频冲程与合成器高频空气感，燃爆节拍",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "1.5亿人使用",
        acousticTags = listOf("Sub-Bass", "电音冲击", "高频空气"),
        modeId = "4004"
    ),
    VIPER_RNB(
        label = "R&B丝滑律动",
        desc = "醇厚贝斯鼓点弹性与丝滑转音润色，律动感拉满",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "7300万人使用",
        acousticTags = listOf("律动贝斯", "丝滑人声", "氛围包裹"),
        modeId = "4005"
    ),

    // 5. 耳机与车载专属 (Headphone & Car Audio)
    VIPER_IEM(
        label = "入耳式耳塞特调",
        desc = "平滑耳道6kHz刺耳谐振峰，拓宽入耳式横向声场",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "1.1亿人使用",
        acousticTags = listOf("耳道补偿", "去齿音毛刺", "声场拓宽"),
        modeId = "5001"
    ),
    VIPER_HEADPHONE(
        label = "头戴式大耳声场",
        desc = "模拟开放式旗舰头戴大耳自然声场与顺滑三频",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "6800万人使用",
        acousticTags = listOf("开放式声场", "自然宽松", "大耳模拟"),
        modeId = "5002"
    ),
    VIPER_TWS(
        label = "TWS真无线增强",
        desc = "补偿蓝牙AAC/SBC高频衰减，强化低频下潜与凝聚力",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "1.7亿人使用",
        acousticTags = listOf("蓝牙补偿", "高频修复", "低频凝聚"),
        modeId = "5003"
    ),
    VIPER_CAR_LUXURY(
        label = "豪车柏林之声",
        desc = "针对车厢玻璃反射声学优化的皇帝位环绕声场",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "1.3亿人使用",
        acousticTags = listOf("车载皇帝位", "多扬声器", "座舱声学"),
        modeId = "5004"
    ),
    VIPER_CAR_SUBWOOFER(
        label = "车载重低音炮",
        desc = "强化车门与后备箱低音炮共鸣，高速行车依然澎湃",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "1.0亿人使用",
        acousticTags = listOf("车载低音炮", "胎噪补偿", "胸腔共鸣"),
        modeId = "5005"
    ),

    // 6. 专业均衡器曲风预设 (Professional Equalizer Presets)
    VIPER_DYNAMIC(
        label = "动态增强",
        desc = "宽动态瞬态强化，高低频两端延伸清晰有力",
        category = ViperEffectCategory.FLAGSHIP,
        isEqPreset = true,
        usageBadge = "动态母带",
        acousticTags = listOf("瞬态增强", "高低延伸")
    ),
    POP(
        label = "现代流行",
        desc = "人声与伴奏黄金比例，中频饱满自然",
        category = ViperEffectCategory.GENRE_VOCAL,
        isEqPreset = true,
        usageBadge = "流行首选",
        acousticTags = listOf("流行黄金比", "人声饱满")
    ),
    ROCK(
        label = "摇滚动感",
        desc = "经典V型频响曲线，架子鼓与电吉他冲击力强",
        category = ViperEffectCategory.GENRE_VOCAL,
        isEqPreset = true,
        usageBadge = "摇滚现场",
        acousticTags = listOf("V型曲线", "电吉他凌厉")
    ),
    EQ_CLASSICAL(
        label = "古典交响",
        desc = "宽广动态范围与高频泛音延伸，还原交响乐团层次",
        category = ViperEffectCategory.SPATIAL_3D,
        isEqPreset = true,
        usageBadge = "交响大厅",
        acousticTags = listOf("器乐分离", "泛音延伸")
    ),
    EQ_JAZZ(
        label = "慵懒爵士",
        desc = "突出萨克斯管光泽与低音提琴拨弦弹性",
        category = ViperEffectCategory.RETRO_ANALOG,
        isEqPreset = true,
        usageBadge = "爵士酒廊",
        acousticTags = listOf("管乐醇厚", "低音提琴")
    ),
    EQ_DANCE(
        label = "动感舞曲",
        desc = "强化60Hz底鼓冲击与10kHz打击乐脆度",
        category = ViperEffectCategory.GENRE_VOCAL,
        isEqPreset = true,
        usageBadge = "律动节拍",
        acousticTags = listOf("底鼓强化", "高频清脆")
    ),
    EQ_HIPHOP(
        label = "说唱嘻哈",
        desc = "厚重808 Sub-Bass下潜与人声中高频清晰咬字",
        category = ViperEffectCategory.GENRE_VOCAL,
        isEqPreset = true,
        usageBadge = "808重拍",
        acousticTags = listOf("808低频", "清晰咬字")
    ),
    EQ_ACOUSTIC(
        label = "原声纯音",
        desc = "自然温润的原声乐器频响，久听舒适通透",
        category = ViperEffectCategory.RETRO_ANALOG,
        isEqPreset = true,
        usageBadge = "自然耐听",
        acousticTags = listOf("原声器乐", "自然泛音")
    ),
    EQ_SOFT(
        label = "轻柔助眠",
        desc = "柔化中高频刺激感，营造松弛温暖的睡前听感",
        category = ViperEffectCategory.RETRO_ANALOG,
        isEqPreset = true,
        usageBadge = "深夜舒缓",
        acousticTags = listOf("高频柔化", "久听不累")
    ),
    // 8. 扩展声学库（v1.7 新增八款：游戏、影院、深夜、KTV、重金属、助眠、响度均衡、Lo-Fi）
    VIPER_GAMING(
        label = "游戏增强",
        desc = "脚步方位强化与枪声瞬态锐化，低频不闷、定位更准",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "听声辨位",
        acousticTags = listOf("脚步定位", "瞬态锐化", "低频收敛"),
        modeId = "3101"
    ),
    VIPER_MOVIE(
        label = "影院浸没",
        desc = "对白清晰前置与原声大动态包裹，客厅秒变影厅",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "观影首选",
        acousticTags = listOf("对白前置", "大动态", "环绕包裹"),
        modeId = "3102"
    ),
    VIPER_NIGHT(
        label = "深夜轻声",
        desc = "小音量等响补偿，低响度下低频与高频依然完整不塌陷",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "夜间护耳",
        acousticTags = listOf("等响补偿", "小音量完整", "柔化齿音"),
        modeId = "3103"
    ),
    VIPER_KTV(
        label = "KTV 人声",
        desc = "人声前推明亮、伴奏后撤，跟唱时口型与气息同步贴耳",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "跟唱专用",
        acousticTags = listOf("人声前推", "伴奏后撤", "气息清晰"),
        modeId = "3104"
    ),
    VIPER_METAL(
        label = "重金属",
        desc = "双踩鼓点冲击与失真吉他中高频咬合，密集段落不糊",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "重型曲风",
        acousticTags = listOf("双踩冲击", "中高咬合", "密度解析"),
        modeId = "3105"
    ),
    VIPER_ASMR(
        label = "助眠耳语",
        desc = "极致柔化高频毛刺、放大近场气声细节，久听不刺耳",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "ASMR/白噪",
        acousticTags = listOf("气声细节", "高频柔化", "近场贴耳"),
        modeId = "3106"
    ),
    VIPER_LOUDNESS(
        label = "响度均衡",
        desc = "跨曲目响度对齐，切歌不再忽大忽小，通勤地铁稳如一体",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "切歌不炸耳",
        acousticTags = listOf("响度对齐", "动态收敛", "通勤友好"),
        modeId = "3107"
    ),
    VIPER_LOFI_CHILL(
        label = "Lo-Fi 自习",
        desc = "暖磁带底噪与松弛高频滚降，长时间专注不疲劳",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "专注学习",
        acousticTags = listOf("磁带暖底", "高频滚降", "久听不累"),
        modeId = "3108"
    ),
    // ===================== v2.0 批量扩充音效库（44 款） =====================
    V2_HOLOGRAM_360(
        label = "全息360声场",
        desc = "四维球面结像与相位错位铺展，声音从前后左右包住双耳",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "全息新引擎",
        acousticTags = listOf("球面结像", "相位铺展", "四维包裹"),
        modeId = "2001"
    ),
    V2_ORBIT_8D(
        label = "8D轨道环绕",
        desc = "声源沿 8 字轨迹持续游走，沉浸到头皮发麻的动态环绕",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "全息新引擎",
        acousticTags = listOf("8字轨迹", "颅周游走", "动态环绕"),
        modeId = "2002"
    ),
    V2_BINAURAL_FOCUS(
        label = "双耳专注",
        desc = "双耳交叉馈送与低频锁定，构建降噪式专注声场",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "专注场景",
        acousticTags = listOf("交叉馈送", "低频锁定", "久听不累"),
        modeId = "2003"
    ),
    V2_DOME_THEATER(
        label = "穹顶剧院",
        desc = "穹顶式顶置反射与垂直声场加高，像坐在球幕影院正中",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "影院级",
        acousticTags = listOf("穹顶反射", "垂直加高", "包围感"),
        modeId = "2004"
    ),
    V2_CAVE_ECHO(
        label = "洞穴回声",
        desc = "石壁多次回弹与超长摇尾，空旷洞穴里的自然残响",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "氛围特调",
        acousticTags = listOf("长尾反射", "石壁回弹", "空旷"),
        modeId = "2005"
    ),
    V2_CATHEDRAL_CHOIR(
        label = "教堂圣咏",
        desc = "高穹顶圣殿混响与合唱扩散，庄严神圣的空间裹挟感",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "氛围特调",
        acousticTags = listOf("圣殿混响", "合唱扩散", "神圣"),
        modeId = "2006"
    ),
    V2_HELI_FLYOVER(
        label = "直升机掠过",
        desc = "低频轰鸣配合声像极速横掠，用来测试耳机声场极限",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "体感测试",
        acousticTags = listOf("极速掠过", "低频轰鸣", "方位剧变"),
        modeId = "2007"
    ),
    V2_MOVING_SOURCE(
        label = "移动声源",
        desc = "声源忽远忽近绕头移动，听觉空间被反复拉扯",
        category = ViperEffectCategory.SPATIAL_3D,
        usageBadge = "体感测试",
        acousticTags = listOf("轨迹环绕", "近远交替", "空间拉锯"),
        modeId = "2008"
    ),
    V2_DEEP_SUB(
        label = "地心超低频",
        desc = "35Hz 极深下潜配瞬态硬冲击，胸口共振的物理级低频",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "低频党",
        acousticTags = listOf("35Hz下潜", "瞬态硬冲", "胸腔共振"),
        modeId = "2009"
    ),
    V2_SUB_CANNON(
        label = "超级低音炮",
        desc = "低音炮级重炮冲击与低频延展，鼓点像敲在胸口",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "低频党",
        acousticTags = listOf("重炮冲击", "低频延展", "轰鸣"),
        modeId = "2010"
    ),
    V2_CLUB_SUB(
        label = "夜店重低音",
        desc = "夜店四拍低频轰鸣与舞池地板感，低频不糊不轰头",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "低频党",
        acousticTags = listOf("四拍冲击", "低频轰鸣", "舞池"),
        modeId = "2011"
    ),
    V2_CHEST_RESONANCE(
        label = "胸腔共振",
        desc = "低频谐波填充带来的真实胸腔体感，不是单纯加量",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "低频党",
        acousticTags = listOf("体感低频", "谐波填充", "厚重"),
        modeId = "2012"
    ),
    V2_IMAX_GIANT(
        label = "巨幕IMAX",
        desc = "巨幕纵深与水平加宽，家里也有影厅最后三排的爆棚感",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "影院级",
        acousticTags = listOf("巨幕纵深", "水平加宽", "爆棚"),
        modeId = "2013"
    ),
    V2_ARENA_LIVE(
        label = "体育场现场",
        desc = "超大容积混响与远场反射，万人合唱的体育场包裹",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "现场感",
        acousticTags = listOf("超大容积", "远场反射", "万人合唱"),
        modeId = "2014"
    ),
    V2_NIGHT_WHISPER(
        label = "夜语轻声",
        desc = "响度自适应抬升与齿音压制，深夜小音量也字字清晰",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "深夜模式",
        acousticTags = listOf("响度抬升", "齿音压制", "小音量清晰"),
        modeId = "2015"
    ),
    V2_SAFE_HEARING(
        label = "护耳均衡",
        desc = "限幅削峰与能量均衡，长时间大音量也不易疲劳刺痛",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "健康听音",
        acousticTags = listOf("限幅削峰", "能量均衡", "久听护耳"),
        modeId = "2016"
    ),
    V2_VOCAL_DOUBLE(
        label = "双耳人声",
        desc = "人声居中前推并做微延迟双耳复制，耳机里像贴脸在唱",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "人声控",
        acousticTags = listOf("人声前推", "双耳复制", "贴耳"),
        modeId = "2017"
    ),
    V2_ANCHOR_RADIO(
        label = "主播电台",
        desc = "近讲收音质感与低频收敛，主持人声音立体又耐听",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "人声控",
        acousticTags = listOf("近讲效应", "低频收敛", "齿音柔化"),
        modeId = "2018"
    ),
    V2_FEMALE_SOFT(
        label = "女声柔化",
        desc = "女声高频柔化与齿音抑制，尖利感全消只留空气感",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "人声控",
        acousticTags = listOf("高频柔化", "齿音抑制", "空气感"),
        modeId = "2019"
    ),
    V2_MALE_THICK(
        label = "男声厚度",
        desc = "男声中低频加厚与胸腔支撑，沉稳不闷、不糊",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "人声控",
        acousticTags = listOf("中低频加厚", "胸腔感", "沉稳"),
        modeId = "2020"
    ),
    V2_CHOIR_SPREAD(
        label = "合唱扩散",
        desc = "多点声源宽声像铺开，独唱听出几十人合唱的规模",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "人声控",
        acousticTags = listOf("多点声源", "宽声像", "堂响"),
        modeId = "2021"
    ),
    V2_RAP_ARTICULATION(
        label = "说唱咬字",
        desc = "咬字瞬态加强并做低频分离，快嘴每个字都卡在拍上",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "曲风特调",
        acousticTags = listOf("咬字加强", "低频分离", "律动"),
        modeId = "2022"
    ),
    V2_SYMPHONY_HALL(
        label = "交响大厅",
        desc = "长混响尾与宽阔堂响，音乐厅第十排黄金座位的听感",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "古典专属",
        acousticTags = listOf("长混响尾", "堂响", "黄金位"),
        modeId = "2023"
    ),
    V2_JAZZ_CLUB(
        label = "爵士小厅",
        desc = "木质小厅近场反射与铜管光泽，深夜酒馆的慵懒",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "曲风特调",
        acousticTags = listOf("木质反射", "近场", "铜管光泽"),
        modeId = "2024"
    ),
    V2_METAL_CORE(
        label = "金属核爆",
        desc = "双踩冲击与失真锐化，高频切割感强但不过刺",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "曲风特调",
        acousticTags = listOf("双踩冲击", "失真锐化", "高频切割"),
        modeId = "2025"
    ),
    V2_POSTROCK_SPACE(
        label = "后摇空间",
        desc = "巨大空间与超长摇尾，渐强段落在脑内缓慢铺满",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "曲风特调",
        acousticTags = listOf("巨大空间", "长摇尾", "渐强"),
        modeId = "2026"
    ),
    V2_CITY_POP(
        label = "城市流行",
        desc = "干净中频与甜美人声，贴合当下城市流行编曲",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "曲风特调",
        acousticTags = listOf("干净中频", "甜美人声", "现代"),
        modeId = "2027"
    ),
    V2_FOLK_HUT(
        label = "民谣小馆",
        desc = "木箱共鸣与指弹细节放大，小馆里的近场原声",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "曲风特调",
        acousticTags = listOf("木箱共鸣", "指弹细节", "近场"),
        modeId = "2028"
    ),
    V2_GUZHENG_CHIME(
        label = "古筝编钟",
        desc = "泛音延展与金石质感，古筝编钟的余韵更长更亮",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "国风专属",
        acousticTags = listOf("泛音延展", "金石质感", "清亮"),
        modeId = "2029"
    ),
    V2_SYNTH_NEON(
        label = "霓虹赛博",
        desc = "合成器锐化与霓虹高频光晕，夜行城市的电子脉冲",
        category = ViperEffectCategory.GENRE_VOCAL,
        usageBadge = "电音特调",
        acousticTags = listOf("合成器锐化", "霓虹光晕", "脉冲"),
        modeId = "2030"
    ),
    V2_CAR_SILENT(
        label = "静谧车厢",
        desc = "路噪掩蔽补偿与中频前推，车厢里小声也清楚不刺耳",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "车载定制",
        acousticTags = listOf("路噪掩蔽", "中频前推", "不刺耳"),
        modeId = "2031"
    ),
    V2_OPEN_BACK(
        label = "开放式耳机",
        desc = "针对开放式耳机漏音的补偿，低频补足且声场外扩",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "耳机特调",
        acousticTags = listOf("漏音补偿", "低频补足", "声场外扩"),
        modeId = "2032"
    ),
    V2_LAPTOP_SPK(
        label = "笔记本外放",
        desc = "小尺寸单元补偿与中频前推，笔电外放也能听清人声",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "外放特调",
        acousticTags = listOf("小单元补偿", "中频前推", "响度"),
        modeId = "2033"
    ),
    V2_PHONE_SPK(
        label = "手机外放",
        desc = "手机喇叭极限响度与低频收敛，外放不破音不刺耳",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "外放特调",
        acousticTags = listOf("极限响度", "低频收敛", "齿音压制"),
        modeId = "2034"
    ),
    V2_BONE_CONDUCTION(
        label = "骨传导",
        desc = "骨传导低频天生缺失的补偿，中频锁定更清楚",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "耳机特调",
        acousticTags = listOf("低频补偿", "中频锁定", "震动感"),
        modeId = "2035"
    ),
    V2_IN_EAR_MONITOR_PRO(
        label = "舞台耳返",
        desc = "舞台耳返级分离度与精准定位，长时间演出不疲劳",
        category = ViperEffectCategory.DEVICE_CAR,
        usageBadge = "专业监听",
        acousticTags = listOf("极高分离", "定位精准", "抗疲劳"),
        modeId = "2036"
    ),
    V2_SLEEP_WHITE(
        label = "睡眠白噪",
        desc = "极柔高频与低频收敛，睡前小声听不炸耳、不惊梦",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "睡眠场景",
        acousticTags = listOf("极柔高频", "低频收敛", "渐弱"),
        modeId = "2037"
    ),
    V2_SPORT_DRIVE(
        label = "运动激励",
        desc = "节奏强化与瞬态提亮，跑步时每一下都推着你往前",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "运动场景",
        acousticTags = listOf("节奏强化", "瞬态提亮", "肾上腺素"),
        modeId = "2038"
    ),
    V2_MOVIE_DIALOG(
        label = "电影对白",
        desc = "对白频段锁定与爆点抑制，爆炸场面下人话照样清楚",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "影院级",
        acousticTags = listOf("对白锁定", "爆点抑制", "清晰"),
        modeId = "2039"
    ),
    V2_GAME_FOOTSTEP(
        label = "游戏脚步",
        desc = "脚步频段突出与方位精准，枪声同时做柔化不刺耳",
        category = ViperEffectCategory.FLAGSHIP,
        usageBadge = "电竞特调",
        acousticTags = listOf("脚步突出", "方位精准", "枪声柔化"),
        modeId = "2040"
    ),
    V2_RETRO_RADIO(
        label = "昭和收音机",
        desc = "AM 带宽限制与中频凸起，老收音机里的昭和味道",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "复古介质",
        acousticTags = listOf("AM带宽", "中频凸起", "底噪暖化"),
        modeId = "2041"
    ),
    V2_8TRACK_TAPE(
        label = "八轨磁带",
        desc = "八轨带速抖动与高频滚降，磁带饱和的颗粒质感",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "复古介质",
        acousticTags = listOf("带速抖动", "高频滚降", "饱和"),
        modeId = "2042"
    ),
    V2_VINYL_WARM(
        label = "黑胶暖化",
        desc = "黑胶暖底噪与低频弹性，模拟味的温润包裹",
        category = ViperEffectCategory.RETRO_ANALOG,
        usageBadge = "复古介质",
        acousticTags = listOf("暖底噪", "低频弹性", "模拟味"),
        modeId = "2043"
    ),

    CUSTOM(
        label = "自定义调节",
        desc = "自由精调详细声学参数与多频段均衡推杆",
        category = ViperEffectCategory.FLAGSHIP,
        isEqPreset = true,
        usageBadge = "私人定制",
        acousticTags = listOf("自由精调", "专属曲线")
    )
}

/**
 * 酷狗 API 在线获取到的音效扩展元数据（对齐 KuGouMusicApi get_mode_info / get_model）
 */
data class ViperOnlineEffectMeta(
    val modeId: String,
    val name: String,
    val description: String,
    val usageText: String,
    val authorName: String = "酷狗声学实验室",
    val tuningSummary: String = ""
)

internal val TOP_DEFAULT_TEN_BAND_HZ: List<Float> = listOf(
    31.25f, 62.5f, 125.0f, 250.0f, 500.0f, 1000.0f, 2000.0f, 4000.0f, 8000.0f, 16000.0f
)
internal val TOP_DEFAULT_TEN_BAND_Q: List<Float> = List(10) { 1.20f }
internal val TOP_DEFAULT_TEN_BAND_TYPES: List<PeqFilterType> = List(10) { PeqFilterType.PEAK }

data class AudioEffectState(
    val isEnabled: Boolean = false,
    val currentPreset: EffectPreset = EffectPreset.OFF,
    val bassBoostStrength: Int = 0,          // 0 ~ 1000 (超重低音下潜 Sub-Bass)
    val bassPunchStrength: Int = 0,          // 0 ~ 1000 (低频瞬态弹性冲击 Mid-Bass Punch)
    val bassCutoffHz: Int = 60,              // 40 / 55 / 60 / 75 / 95 / 110 Hz (低频分频谐振中心频点)
    val virtualizerStrength: Int = 0,        // 0 ~ 1000 (3D 空间环绕宽度)
    val soundstageDepthStrength: Int = 0,    // 0 ~ 1000 (舞台纵深与前后声像距离感)
    val crossfeedStrength: Int = 0,          // 0 ~ 1000 (Bauer 双耳交叉馈送，自然消除耳机头中效应)
    val vocalClarityStrength: Int = 0,       // 0 ~ 1000 (人声通透与泛音激励)
    val deEsserStrength: Int = 200,          // 0 ~ 1000 (6.2kHz 人声齿音动态柔化抑制)
    val trebleAirStrength: Int = 0,          // 0 ~ 1000 (12kHz+ 极高频空气泛音激励)
    val analogWarmthStrength: Int = 0,       // 0 ~ 1000 (黑胶/胆机中低频温润度)
    val transientAttackStrength: Int = 0,    // 0 ~ 1000 (瞬态微动态与鼓点清晰度增强)
    val surroundRotationSpeed: Int = 0,      // 0 ~ 100 (3D 旋转/动态声场速率)
    val loudnessGainMb: Int = 0,             // 0 ~ 1500 mB (0 ~ 15 dB 动态响度增益)
    val preampGainDb: Float = 0f,            // -12f ~ +12f dB (专业参量均衡器前置增益)
    val channelBalance: Float = 0f,          // -1f (左) ~ +1f (右) 声像平衡
    val antiClippingEnabled: Boolean = true, // 双声道耦合真峰值包络限幅保护 + 智能余量管理
    val equalLoudnessCompensation: Boolean = false, // 夜间小音量等响度听感曲线补偿 (Fletcher-Munson)
    val volumeNormalizationEnabled: Boolean = false, // 跨曲目智能响度均衡（默认直通态关闭，启动后由设置持久化项同步）
    val reverbMode: ReverbMode = ReverbMode.NONE,
    val reverbWetMix: Int = 260,             // 0 ~ 1000 (混响干湿比)
    val reverbPreDelayMs: Int = 18,          // 0 ~ 80 ms (混响预延迟，拉开人声与混响反射)
    val reverbDamping: Int = 350,            // 0 ~ 1000 (混响高频吸收阻尼)
    val bandLevels: List<Int> = listOf(0, 0, 0, 0, 0),
    val tenBandLevels: List<Int> = List(10) { 0 },
    val tenBandQFactors: List<Float> = TOP_DEFAULT_TEN_BAND_Q,
    val tenBandCenterHz: List<Float> = TOP_DEFAULT_TEN_BAND_HZ,
    val tenBandFilterTypes: List<PeqFilterType> = TOP_DEFAULT_TEN_BAND_TYPES,
    val highPassCutoffHz: Int = 0,           // 0 = Off, 20..120 Hz 高通亚音速切除滤波 (HPF)
    val lowPassCutoffHz: Int = 20000,        // 8000..20000 Hz 低通滚降滤波 (LPF, 20000 = Off)
    val selectedPeqBandIndex: Int = 0,       // 0..9 当前选中的 PEQ 精调频段
    val isAbBypassActive: Boolean = false,   // 一键 A/B 原音对比瞬时旁路开关
    val customPeqSlots: List<CustomPeqSlot> = emptyList(),
    val onlineEffectMeta: Map<String, ViperOnlineEffectMeta> = emptyMap(),
    val syncingOnlineEffects: Boolean = false
)

/**
 * 64-bit 车载座舱实时声学叠加层配置（不污染用户日常 Viper 预设与自定义 PEQ 槽位）
 */
data class CarCabinDspOverlay(
    val active: Boolean = false,
    val mode: CarCabinAcousticMode = CarCabinAcousticMode.DIRECT_BYPASS,
    val leftChannelItdDelayMs: Float = 0f,
    val rightDistanceTrimDb: Float = 0f,
    val stageLiftDb: Float = 0f,
    val roadNoiseSubBoostDb: Float = 0f,
    val doorAntiBoomCutDb: Float = 0f,
    val stereoWidthBoost: Float = 0f
) {
    companion object {
        val Disabled = CarCabinDspOverlay(active = false)
    }
}

    internal fun AudioEffectManager.defaultBandsForPresetImpl(preset: EffectPreset): List<Int> = when (preset) {
        EffectPreset.OFF -> listOf(0, 0, 0, 0, 0)
        EffectPreset.FLAT -> listOf(0, 0, 0, 0, 0)
        EffectPreset.VIPER_3D -> listOf(60, 20, -40, 60, 90)
        EffectPreset.VIPER_VOCAL -> listOf(-120, 40, 140, 100, 30)
        EffectPreset.VIPER_BASS -> listOf(160, 90, -40, -60, 20)
        EffectPreset.VIPER_HIFI -> listOf(60, 20, 20, 60, 100)
        EffectPreset.VIPER_VINYL -> listOf(100, 40, 20, 20, -80)
        EffectPreset.VIPER_SURROUND -> listOf(60, 20, -30, 90, 120)
        EffectPreset.VIPER_DYNAMIC -> listOf(120, 60, 0, 60, 120)
        EffectPreset.ROCK -> listOf(100, 60, -80, 60, 100)
        EffectPreset.POP -> listOf(60, 60, 100, 60, 30)
        EffectPreset.VIPER_PANORAMA_51 -> listOf(90, 30, -20, 80, 110)
        EffectPreset.VIPER_BLACK_DIAMOND -> listOf(80, 40, 30, 70, 90)
        EffectPreset.VIPER_CLEAR_MASTER -> listOf(40, 20, 30, 90, 130)
        EffectPreset.VIPER_3D_ROTATE -> listOf(70, 10, -30, 80, 100)
        EffectPreset.VIPER_CONCERT -> listOf(110, 50, -20, 60, 90)
        EffectPreset.VIPER_LIVEHOUSE -> listOf(130, 70, 10, 50, 70)
        EffectPreset.VIPER_STUDIO -> listOf(20, 10, 20, 40, 50)
        EffectPreset.VIPER_TAPE -> listOf(90, 60, 30, -20, -70)
        EffectPreset.VIPER_TUBE -> listOf(80, 70, 80, 30, -40)
        EffectPreset.VIPER_GRAMOPHONE -> listOf(-160, -40, 150, 90, -140)
        EffectPreset.VIPER_GUFENG -> listOf(-40, 30, 110, 130, 90)
        EffectPreset.VIPER_FOLK -> listOf(40, 60, 90, 80, 40)
        EffectPreset.VIPER_ACG -> listOf(50, 10, 60, 130, 120)
        EffectPreset.VIPER_EDM -> listOf(180, 100, -60, 80, 140)
        EffectPreset.VIPER_RNB -> listOf(140, 90, 20, 60, 70)
        EffectPreset.VIPER_IEM -> listOf(50, 30, 20, -50, 80)
        EffectPreset.VIPER_HEADPHONE -> listOf(70, 40, 10, 50, 80)
        EffectPreset.VIPER_TWS -> listOf(110, 40, 10, 70, 110)
        EffectPreset.VIPER_CAR_LUXURY -> listOf(120, 60, 20, 70, 100)
        EffectPreset.VIPER_CAR_SUBWOOFER -> listOf(190, 110, -30, 40, 60)
        EffectPreset.EQ_CLASSICAL -> listOf(50, 20, -10, 60, 100)
        EffectPreset.EQ_JAZZ -> listOf(70, 50, 30, 50, 70)
        EffectPreset.EQ_DANCE -> listOf(150, 80, -40, 60, 110)
        EffectPreset.EQ_HIPHOP -> listOf(170, 90, 0, 50, 80)
        EffectPreset.EQ_ACOUSTIC -> listOf(40, 50, 60, 70, 60)
        EffectPreset.EQ_SOFT -> listOf(40, 30, 10, -40, -70)
        EffectPreset.VIPER_GAMING -> listOf(20, 10, 30, 120, 90)
        EffectPreset.VIPER_MOVIE -> listOf(110, 40, 90, 70, 60)
        EffectPreset.VIPER_NIGHT -> listOf(90, 20, -30, 40, 70)
        EffectPreset.VIPER_KTV -> listOf(-60, 30, 150, 110, 40)
        EffectPreset.VIPER_METAL -> listOf(60, 70, -50, 110, 130)
        EffectPreset.VIPER_ASMR -> listOf(40, 60, 80, -20, -110)
        EffectPreset.VIPER_LOUDNESS -> listOf(70, 30, 20, 40, 60)
        EffectPreset.VIPER_LOFI_CHILL -> listOf(90, 60, 20, -60, -160)
        EffectPreset.V2_HOLOGRAM_360 -> listOf(36, 10, 7, 11, 16)
        EffectPreset.V2_ORBIT_8D -> listOf(25, 6, 0, 5, 8)
        EffectPreset.V2_BINAURAL_FOCUS -> listOf(-3, -6, -2, -25, -36)
        EffectPreset.V2_DOME_THEATER -> listOf(39, 14, 4, 5, 8)
        EffectPreset.V2_CAVE_ECHO -> listOf(21, 4, -4, -16, -24)
        EffectPreset.V2_CATHEDRAL_CHOIR -> listOf(7, 0, 2, 0, 0)
        EffectPreset.V2_HELI_FLYOVER -> listOf(90, 32, -12, -8, -12)
        EffectPreset.V2_MOVING_SOURCE -> listOf(28, 8, 2, 2, 4)
        EffectPreset.V2_DEEP_SUB -> listOf(126, 58, -16, -14, -20)
        EffectPreset.V2_SUB_CANNON -> listOf(136, 70, -12, -16, -24)
        EffectPreset.V2_CLUB_SUB -> listOf(122, 62, -2, 8, 12)
        EffectPreset.V2_CHEST_RESONANCE -> listOf(111, 46, -9, -8, -12)
        EffectPreset.V2_IMAX_GIANT -> listOf(57, 22, 9, 2, 4)
        EffectPreset.V2_ARENA_LIVE -> listOf(50, 20, 4, 2, 4)
        EffectPreset.V2_NIGHT_WHISPER -> listOf(-14, -12, 19, -14, -20)
        EffectPreset.V2_SAFE_HEARING -> listOf(-7, -8, -2, -50, -72)
        EffectPreset.V2_VOCAL_DOUBLE -> listOf(-18, -4, 50, -5, -8)
        EffectPreset.V2_ANCHOR_RADIO -> listOf(-25, -10, 52, -16, -24)
        EffectPreset.V2_FEMALE_SOFT -> listOf(-21, -8, 43, 11, 16)
        EffectPreset.V2_MALE_THICK -> listOf(39, 10, 26, -19, -28)
        EffectPreset.V2_CHOIR_SPREAD -> listOf(7, 0, 14, 5, 8)
        EffectPreset.V2_RAP_ARTICULATION -> listOf(57, 26, 45, 0, 0)
        EffectPreset.V2_SYMPHONY_HALL -> listOf(7, 0, 2, 11, 16)
        EffectPreset.V2_JAZZ_CLUB -> listOf(18, 6, 2, -5, -8)
        EffectPreset.V2_METAL_CORE -> listOf(90, 56, 14, 36, 52)
        EffectPreset.V2_POSTROCK_SPACE -> listOf(18, 4, -2, 2, 4)
        EffectPreset.V2_CITY_POP -> listOf(18, 8, 26, 2, 4)
        EffectPreset.V2_FOLK_HUT -> listOf(10, 4, 16, 0, 0)
        EffectPreset.V2_GUZHENG_CHIME -> listOf(0, 2, 33, 30, 44)
        EffectPreset.V2_SYNTH_NEON -> listOf(86, 32, 14, 56, 80)
        EffectPreset.V2_CAR_SILENT -> listOf(21, 6, 33, -8, -12)
        EffectPreset.V2_OPEN_BACK -> listOf(57, 18, 2, 5, 8)
        EffectPreset.V2_LAPTOP_SPK -> listOf(39, 10, 36, -16, -24)
        EffectPreset.V2_PHONE_SPK -> listOf(18, 4, 43, -14, -20)
        EffectPreset.V2_BONE_CONDUCTION -> listOf(75, 22, 45, -25, -36)
        EffectPreset.V2_IN_EAR_MONITOR_PRO -> listOf(0, 2, 24, -2, -4)
        EffectPreset.V2_SLEEP_WHITE -> listOf(-21, -14, -19, -64, -92)
        EffectPreset.V2_SPORT_DRIVE -> listOf(75, 50, 9, 16, 24)
        EffectPreset.V2_MOVIE_DIALOG -> listOf(28, 10, 50, -8, -12)
        EffectPreset.V2_GAME_FOOTSTEP -> listOf(-7, 6, 36, 22, 32)
        EffectPreset.V2_RETRO_RADIO -> listOf(-36, -8, 14, -42, -60)
        EffectPreset.V2_8TRACK_TAPE -> listOf(21, 4, -24, -36, -52)
        EffectPreset.V2_VINYL_WARM -> listOf(25, 6, -21, -30, -44)
        EffectPreset.CUSTOM -> listOf(0, 0, 0, 0, 0)
    }

    /**
     * 针对 10 段参量均衡器 (31Hz ~ 16kHz, 单位 mB: -1000..+1000 即 -10dB..+10dB) 的高辨识度声学频响曲线
     */
    internal fun AudioEffectManager.defaultTenBandsForPresetImpl(preset: EffectPreset): List<Int> = when (preset) {
        EffectPreset.OFF, EffectPreset.FLAT -> List(10) { 0 }
        EffectPreset.VIPER_3D -> listOf(420, 340, 120, -140, -240, 80, 340, 520, 640, 680)
        EffectPreset.VIPER_BASS -> listOf(780, 700, 480, 180, -160, -240, -120, 80, 180, 220)
        EffectPreset.VIPER_VOCAL -> listOf(-420, -260, -60, 180, 420, 580, 640, 480, 260, 140)
        EffectPreset.VIPER_HIFI -> listOf(380, 300, 140, 60, 100, 180, 340, 500, 620, 660)
        EffectPreset.VIPER_PANORAMA_51 -> listOf(560, 460, 200, -80, -160, 120, 380, 540, 660, 700)
        EffectPreset.VIPER_BLACK_DIAMOND -> listOf(480, 400, 220, 100, 140, 240, 400, 520, 580, 520)
        EffectPreset.VIPER_CLEAR_MASTER -> listOf(280, 220, 120, 80, 160, 300, 480, 640, 760, 820)
        EffectPreset.VIPER_3D_ROTATE -> listOf(440, 320, 80, -160, -220, 140, 400, 560, 660, 640)
        EffectPreset.VIPER_SURROUND -> listOf(460, 360, 140, -120, -180, 160, 440, 600, 700, 720)
        EffectPreset.VIPER_CONCERT -> listOf(620, 520, 280, 40, -120, 140, 360, 500, 600, 580)
        EffectPreset.VIPER_LIVEHOUSE -> listOf(680, 580, 360, 140, 60, 180, 340, 460, 480, 420)
        EffectPreset.VIPER_STUDIO -> listOf(180, 140, 80, 60, 100, 180, 280, 360, 400, 380)
        EffectPreset.VIPER_VINYL -> listOf(460, 420, 320, 220, 160, 120, 40, -180, -380, -520)
        EffectPreset.VIPER_TAPE -> listOf(420, 460, 380, 260, 180, 80, -120, -280, -440, -580)
        EffectPreset.VIPER_TUBE -> listOf(400, 440, 380, 340, 360, 320, 200, 40, -160, -320)
        EffectPreset.VIPER_GRAMOPHONE -> listOf(-720, -540, -180, 320, 640, 720, 520, -120, -560, -780)
        EffectPreset.VIPER_GUFENG -> listOf(-220, -80, 120, 280, 480, 600, 660, 580, 480, 420)
        EffectPreset.VIPER_FOLK -> listOf(240, 320, 380, 320, 440, 520, 460, 360, 280, 220)
        EffectPreset.VIPER_ACG -> listOf(340, 260, 80, 120, 320, 540, 680, 740, 700, 640)
        EffectPreset.VIPER_EDM -> listOf(820, 740, 460, 80, -280, -220, 160, 480, 680, 760)
        EffectPreset.VIPER_RNB -> listOf(660, 600, 420, 180, 100, 240, 380, 440, 460, 400)
        EffectPreset.VIPER_IEM -> listOf(340, 280, 180, 100, 140, 180, -120, -320, 360, 520)
        EffectPreset.VIPER_HEADPHONE -> listOf(440, 360, 220, 100, 60, 160, 300, 420, 520, 540)
        EffectPreset.VIPER_TWS -> listOf(580, 480, 240, 60, 80, 220, 400, 540, 660, 700)
        EffectPreset.VIPER_CAR_LUXURY -> listOf(640, 540, 320, 120, 100, 240, 400, 520, 600, 620)
        EffectPreset.VIPER_CAR_SUBWOOFER -> listOf(860, 780, 540, 220, -140, -100, 140, 280, 360, 380)
        EffectPreset.VIPER_DYNAMIC -> listOf(580, 480, 260, 60, -40, 120, 320, 480, 600, 640)
        EffectPreset.ROCK -> listOf(560, 480, 280, -120, -360, -200, 220, 460, 580, 620)
        EffectPreset.POP -> listOf(320, 280, 340, 440, 520, 480, 380, 280, 220, 180)
        EffectPreset.EQ_CLASSICAL -> listOf(340, 280, 140, 0, -60, 80, 260, 420, 540, 600)
        EffectPreset.EQ_JAZZ -> listOf(400, 360, 260, 180, 140, 220, 320, 380, 420, 380)
        EffectPreset.EQ_DANCE -> listOf(720, 640, 400, 80, -220, -140, 180, 420, 580, 640)
        EffectPreset.EQ_HIPHOP -> listOf(780, 680, 440, 160, 0, 140, 320, 400, 460, 480)
        EffectPreset.EQ_ACOUSTIC -> listOf(260, 300, 340, 280, 360, 420, 440, 400, 360, 320)
        EffectPreset.EQ_SOFT -> listOf(280, 260, 200, 120, 40, -80, -220, -360, -480, -560)
        EffectPreset.VIPER_GAMING -> listOf(60, 40, 20, -60, -120, 100, 320, 420, 260, 120)
        EffectPreset.VIPER_MOVIE -> listOf(480, 400, 240, 120, 200, 360, 300, 220, 260, 320)
        EffectPreset.VIPER_NIGHT -> listOf(420, 340, 160, 20, -60, -120, 60, 220, 340, 420)
        EffectPreset.VIPER_KTV -> listOf(-220, -160, -40, 200, 460, 520, 420, 300, 200, 120)
        EffectPreset.VIPER_METAL -> listOf(280, 320, 220, -80, -260, -160, 260, 460, 480, 380)
        EffectPreset.VIPER_ASMR -> listOf(180, 240, 300, 260, 200, 120, -160, -420, -620, -760)
        EffectPreset.VIPER_LOUDNESS -> listOf(320, 260, 160, 80, 60, 120, 240, 320, 360, 340)
        EffectPreset.VIPER_LOFI_CHILL -> listOf(360, 300, 200, 120, 60, -100, -320, -520, -680, -820)
        EffectPreset.V2_HOLOGRAM_360 -> listOf(55, 45, 30, 0, 2, 3, 3, 24, 33, 36)
        EffectPreset.V2_ORBIT_8D -> listOf(22, 18, 12, -8, -12, -17, -15, 8, 11, 12)
        EffectPreset.V2_BINAURAL_FOCUS -> listOf(-66, -54, -36, -32, -17, -24, -21, -80, -110, -120)
        EffectPreset.V2_DOME_THEATER -> listOf(66, 54, 36, 8, -2, -3, -3, 8, 11, 12)
        EffectPreset.V2_CAVE_ECHO -> listOf(11, 9, 6, -12, -22, -31, -27, -56, -77, -84)
        EffectPreset.V2_CATHEDRAL_CHOIR -> listOf(-33, -27, -18, -20, -7, -10, -9, -8, -11, -12)
        EffectPreset.V2_HELI_FLYOVER -> listOf(220, 180, 120, 44, -37, -52, -45, -32, -44, -48)
        EffectPreset.V2_MOVING_SOURCE -> listOf(33, 27, 18, -4, -7, -10, -9, 0, 0, 0)
        EffectPreset.V2_DEEP_SUB -> listOf(330, 270, 180, 96, -47, -66, -57, -48, -66, -72)
        EffectPreset.V2_SUB_CANNON -> listOf(363, 297, 198, 120, -37, -52, -45, -56, -77, -84)
        EffectPreset.V2_CLUB_SUB -> listOf(319, 261, 174, 104, -17, -24, -21, 16, 22, 24)
        EffectPreset.V2_CHEST_RESONANCE -> listOf(286, 234, 156, 72, -32, -45, -39, -32, -44, -48)
        EffectPreset.V2_IMAX_GIANT -> listOf(121, 99, 66, 24, 7, 10, 9, 0, 0, 0)
        EffectPreset.V2_ARENA_LIVE -> listOf(99, 81, 54, 20, -2, -3, -3, 0, 0, 0)
        EffectPreset.V2_NIGHT_WHISPER -> listOf(-99, -81, -54, -44, 27, 38, 33, -48, -66, -72)
        EffectPreset.V2_SAFE_HEARING -> listOf(-77, -63, -42, -36, -17, -24, -21, -152, -209, -228)
        EffectPreset.V2_VOCAL_DOUBLE -> listOf(-110, -90, -60, -28, 92, 129, 111, -24, -33, -36)
        EffectPreset.V2_ANCHOR_RADIO -> listOf(-132, -108, -72, -40, 97, 136, 117, -56, -77, -84)
        EffectPreset.V2_FEMALE_SOFT -> listOf(-121, -99, -66, -36, 77, 108, 93, 24, 33, 36)
        EffectPreset.V2_MALE_THICK -> listOf(66, 54, 36, 0, 42, 59, 51, -64, -88, -96)
        EffectPreset.V2_CHOIR_SPREAD -> listOf(-33, -27, -18, -20, 17, 24, 21, 8, 11, 12)
        EffectPreset.V2_RAP_ARTICULATION -> listOf(121, 99, 66, 32, 82, 115, 99, -8, -11, -12)
        EffectPreset.V2_SYMPHONY_HALL -> listOf(-33, -27, -18, -20, -7, -10, -9, 24, 33, 36)
        EffectPreset.V2_JAZZ_CLUB -> listOf(0, 0, 0, -8, -7, -10, -9, -24, -33, -36)
        EffectPreset.V2_METAL_CORE -> listOf(220, 180, 120, 92, 17, 24, 21, 96, 132, 144)
        EffectPreset.V2_POSTROCK_SPACE -> listOf(0, 0, 0, -12, -17, -24, -21, 0, 0, 0)
        EffectPreset.V2_CITY_POP -> listOf(0, 0, 0, -4, 42, 59, 51, 0, 0, 0)
        EffectPreset.V2_FOLK_HUT -> listOf(-22, -18, -12, -12, 22, 31, 27, -8, -11, -12)
        EffectPreset.V2_GUZHENG_CHIME -> listOf(-55, -45, -30, -16, 57, 80, 69, 80, 110, 120)
        EffectPreset.V2_SYNTH_NEON -> listOf(209, 171, 114, 44, 17, 24, 21, 152, 209, 228)
        EffectPreset.V2_CAR_SILENT -> listOf(11, 9, 6, -8, 57, 80, 69, -32, -44, -48)
        EffectPreset.V2_OPEN_BACK -> listOf(121, 99, 66, 16, -7, -10, -9, 8, 11, 12)
        EffectPreset.V2_LAPTOP_SPK -> listOf(66, 54, 36, 0, 62, 87, 75, -56, -77, -84)
        EffectPreset.V2_PHONE_SPK -> listOf(0, 0, 0, -12, 77, 108, 93, -48, -66, -72)
        EffectPreset.V2_BONE_CONDUCTION -> listOf(176, 144, 96, 24, 82, 115, 99, -80, -110, -120)
        EffectPreset.V2_IN_EAR_MONITOR_PRO -> listOf(-55, -45, -30, -16, 37, 52, 45, -16, -22, -24)
        EffectPreset.V2_SLEEP_WHITE -> listOf(-121, -99, -66, -48, -52, -73, -63, -192, -264, -288)
        EffectPreset.V2_SPORT_DRIVE -> listOf(176, 144, 96, 80, 7, 10, 9, 40, 55, 60)
        EffectPreset.V2_MOVIE_DIALOG -> listOf(33, 27, 18, 0, 92, 129, 111, -32, -44, -48)
        EffectPreset.V2_GAME_FOOTSTEP -> listOf(-77, -63, -42, -8, 62, 87, 75, 56, 77, 84)
        EffectPreset.V2_RETRO_RADIO -> listOf(-165, -135, -90, -36, 17, 24, 21, -128, -176, -192)
        EffectPreset.V2_8TRACK_TAPE -> listOf(11, 9, 6, -12, -62, -87, -75, -112, -154, -168)
        EffectPreset.V2_VINYL_WARM -> listOf(22, 18, 12, -8, -57, -80, -69, -96, -132, -144)
        EffectPreset.CUSTOM -> expandFiveToTenBands(defaultBandsForPreset(EffectPreset.CUSTOM))
    }

    internal fun AudioEffectManager.expandFiveToTenBandsImpl(fiveBands: List<Int>): List<Int> {
        val b0 = fiveBands.getOrElse(0) { 0 }
        val b1 = fiveBands.getOrElse(1) { 0 }
        val b2 = fiveBands.getOrElse(2) { 0 }
        val b3 = fiveBands.getOrElse(3) { 0 }
        val b4 = fiveBands.getOrElse(4) { 0 }
        return listOf(
            b0,
            (b0 * 2 + b1) / 3,
            (b0 + b1 * 2) / 3,
            b1,
            (b1 + b2) / 2,
            b2,
            (b2 + b3) / 2,
            b3,
            (b3 + b4) / 2,
            b4
        )
    }

    internal fun AudioEffectManager.compressTenToFiveBandsImpl(tenBands: List<Int>): List<Int> {
        if (tenBands.size < 10) return defaultBandsForPreset(EffectPreset.FLAT)
        return listOf(
            (tenBands[0] + tenBands[1]) / 2,
            (tenBands[2] + tenBands[3]) / 2,
            (tenBands[4] + tenBands[5]) / 2,
            (tenBands[6] + tenBands[7]) / 2,
            (tenBands[8] + tenBands[9]) / 2
        )
    }

    internal fun AudioEffectManager.serializeBandsImpl(bands: List<Int>): String =
        (0 until 5).joinToString(",") { idx -> (bands.getOrNull(idx) ?: 0).coerceIn(-1000, 1000).toString() }

    internal fun AudioEffectManager.parseBandsStringImpl(raw: String?, fallbackPreset: EffectPreset = EffectPreset.OFF): List<Int> {
        if (!raw.isNullOrBlank()) {
            val parsed = raw.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(-1000, 1000) }
            if (parsed.size == 5) return parsed
        }
        return defaultBandsForPreset(fallbackPreset)
    }

    internal data class PresetDetailedProfile(
        val bass: Int,
        val punch: Int,
        val cutoffHz: Int,
        val virt: Int,
        val depth: Int,
        val crossfeed: Int,
        val clarity: Int,
        val deEsser: Int,
        val air: Int,
        val warmth: Int,
        val transientAttack: Int,
        val rotationSpeed: Int,
        val loudness: Int,
        val reverb: ReverbMode,
        val reverbWet: Int,
        val reverbPreDelay: Int,
        val reverbDamp: Int,
        val bands: List<Int>,
        val tenBands: List<Int>
    )

internal fun AudioEffectManager.profileForPresetImpl(preset: EffectPreset, currentState: AudioEffectState): PresetDetailedProfile {
        val bands = defaultBandsForPreset(preset)
        val tenBands = defaultTenBandsForPreset(preset)
        return when (preset) {
            EffectPreset.OFF -> PresetDetailedProfile(0, 0, 60, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, ReverbMode.NONE, 0, 15, 300, bands, tenBands)
            EffectPreset.FLAT -> PresetDetailedProfile(0, 0, 60, 0, 0, 0, 0, 150, 0, 0, 0, 0, 0, ReverbMode.NONE, 0, 15, 300, bands, tenBands)
            EffectPreset.VIPER_3D -> PresetDetailedProfile(360, 260, 60, 560, 420, 180, 460, 220, 340, 160, 240, 0, 260, ReverbMode.SMALL_ROOM, 220, 18, 340, bands, tenBands)
            EffectPreset.VIPER_VOCAL -> PresetDetailedProfile(60, 120, 85, 220, 180, 240, 680, 380, 260, 280, 160, 0, 220, ReverbMode.SMALL_ROOM, 180, 22, 420, bands, tenBands)
            EffectPreset.VIPER_BASS -> PresetDetailedProfile(720, 640, 55, 240, 220, 140, 220, 240, 180, 340, 480, 0, 340, ReverbMode.NONE, 0, 15, 350, bands, tenBands)
            EffectPreset.VIPER_HIFI -> PresetDetailedProfile(280, 320, 60, 460, 380, 220, 440, 240, 380, 240, 360, 0, 260, ReverbMode.MEDIUM_HALL, 260, 24, 300, bands, tenBands)
            EffectPreset.VIPER_PANORAMA_51 -> PresetDetailedProfile(420, 340, 55, 720, 640, 280, 420, 220, 360, 200, 280, 24, 320, ReverbMode.LARGE_HALL, 340, 28, 280, bands, tenBands)
            EffectPreset.VIPER_BLACK_DIAMOND -> PresetDetailedProfile(200, 280, 60, 260, 240, 200, 420, 260, 420, 380, 320, 0, 280, ReverbMode.SMALL_ROOM, 180, 18, 380, bands, tenBands)
            EffectPreset.VIPER_CLEAR_MASTER -> PresetDetailedProfile(220, 260, 60, 340, 260, 180, 680, 320, 680, 160, 420, 0, 260, ReverbMode.NONE, 0, 15, 300, bands, tenBands)
            EffectPreset.VIPER_3D_ROTATE -> PresetDetailedProfile(300, 240, 60, 780, 560, 120, 360, 220, 300, 140, 220, 72, 280, ReverbMode.MEDIUM_HALL, 280, 22, 320, bands, tenBands)
            EffectPreset.VIPER_SURROUND -> PresetDetailedProfile(360, 280, 60, 680, 580, 360, 380, 220, 320, 180, 240, 18, 300, ReverbMode.LARGE_HALL, 320, 26, 300, bands, tenBands)
            EffectPreset.VIPER_CONCERT -> PresetDetailedProfile(440, 360, 60, 680, 720, 220, 380, 240, 300, 240, 300, 0, 340, ReverbMode.LARGE_HALL, 380, 36, 260, bands, tenBands)
            EffectPreset.VIPER_LIVEHOUSE -> PresetDetailedProfile(480, 520, 60, 460, 400, 180, 420, 240, 260, 320, 460, 0, 320, ReverbMode.MEDIUM_ROOM, 250, 16, 360, bands, tenBands)
            EffectPreset.VIPER_STUDIO -> PresetDetailedProfile(140, 200, 60, 180, 220, 320, 480, 280, 320, 140, 300, 0, 160, ReverbMode.SMALL_ROOM, 140, 12, 460, bands, tenBands)
            EffectPreset.VIPER_VINYL -> PresetDetailedProfile(300, 220, 60, 240, 260, 260, 200, 360, 80, 680, 120, 0, 220, ReverbMode.SMALL_ROOM, 160, 18, 520, bands, tenBands)
            EffectPreset.VIPER_TAPE -> PresetDetailedProfile(340, 260, 75, 200, 220, 240, 180, 380, 60, 720, 140, 0, 240, ReverbMode.SMALL_ROOM, 150, 16, 560, bands, tenBands)
            EffectPreset.VIPER_TUBE -> PresetDetailedProfile(280, 240, 60, 260, 280, 240, 340, 340, 140, 780, 180, 0, 260, ReverbMode.SMALL_ROOM, 180, 20, 480, bands, tenBands)
            EffectPreset.VIPER_GRAMOPHONE -> PresetDetailedProfile(0, 80, 95, 100, 160, 300, 360, 420, 0, 640, 100, 0, 200, ReverbMode.SMALL_ROOM, 160, 14, 620, bands, tenBands)
            EffectPreset.VIPER_GUFENG -> PresetDetailedProfile(120, 160, 75, 440, 460, 220, 620, 300, 480, 240, 280, 0, 240, ReverbMode.MEDIUM_HALL, 280, 28, 300, bands, tenBands)
            EffectPreset.VIPER_FOLK -> PresetDetailedProfile(220, 280, 60, 300, 320, 280, 500, 280, 300, 440, 360, 0, 220, ReverbMode.SMALL_ROOM, 200, 20, 380, bands, tenBands)
            EffectPreset.VIPER_ACG -> PresetDetailedProfile(260, 440, 60, 380, 280, 180, 660, 360, 560, 140, 520, 0, 280, ReverbMode.NONE, 0, 12, 300, bands, tenBands)
            EffectPreset.VIPER_EDM -> PresetDetailedProfile(760, 720, 40, 520, 380, 140, 480, 260, 540, 200, 640, 0, 380, ReverbMode.LARGE_ROOM, 240, 20, 280, bands, tenBands)
            EffectPreset.VIPER_RNB -> PresetDetailedProfile(540, 480, 55, 380, 340, 220, 420, 300, 280, 440, 380, 0, 280, ReverbMode.SMALL_ROOM, 200, 18, 380, bands, tenBands)
            EffectPreset.VIPER_IEM -> PresetDetailedProfile(260, 240, 60, 460, 380, 480, 360, 520, 320, 280, 240, 0, 200, ReverbMode.NONE, 0, 15, 360, bands, tenBands)
            EffectPreset.VIPER_HEADPHONE -> PresetDetailedProfile(300, 280, 55, 520, 480, 560, 420, 260, 360, 300, 280, 0, 240, ReverbMode.SMALL_ROOM, 180, 18, 360, bands, tenBands)
            EffectPreset.VIPER_TWS -> PresetDetailedProfile(460, 420, 60, 420, 320, 320, 500, 280, 520, 220, 380, 0, 280, ReverbMode.NONE, 0, 15, 320, bands, tenBands)
            EffectPreset.VIPER_CAR_LUXURY -> PresetDetailedProfile(480, 440, 55, 600, 520, 200, 460, 260, 380, 340, 360, 0, 340, ReverbMode.MEDIUM_ROOM, 260, 22, 340, bands, tenBands)
            EffectPreset.VIPER_CAR_SUBWOOFER -> PresetDetailedProfile(800, 680, 40, 380, 340, 160, 300, 240, 220, 360, 520, 0, 380, ReverbMode.SMALL_ROOM, 180, 16, 400, bands, tenBands)
            EffectPreset.VIPER_DYNAMIC -> PresetDetailedProfile(440, 460, 60, 380, 300, 200, 460, 240, 400, 220, 540, 0, 320, ReverbMode.NONE, 0, 15, 320, bands, tenBands)
            EffectPreset.ROCK -> PresetDetailedProfile(400, 480, 60, 300, 280, 180, 400, 260, 340, 220, 500, 0, 280, ReverbMode.SMALL_ROOM, 180, 16, 360, bands, tenBands)
            EffectPreset.POP -> PresetDetailedProfile(260, 280, 60, 240, 220, 200, 440, 280, 280, 260, 280, 0, 220, ReverbMode.NONE, 0, 15, 340, bands, tenBands)
            EffectPreset.EQ_CLASSICAL -> PresetDetailedProfile(200, 180, 55, 440, 540, 280, 460, 200, 420, 220, 320, 0, 200, ReverbMode.MEDIUM_HALL, 300, 30, 280, bands, tenBands)
            EffectPreset.EQ_JAZZ -> PresetDetailedProfile(280, 260, 60, 320, 360, 280, 380, 260, 240, 480, 260, 0, 220, ReverbMode.SMALL_ROOM, 220, 20, 400, bands, tenBands)
            EffectPreset.EQ_DANCE -> PresetDetailedProfile(600, 580, 55, 360, 280, 160, 380, 240, 380, 180, 520, 0, 320, ReverbMode.NONE, 0, 15, 320, bands, tenBands)
            EffectPreset.EQ_HIPHOP -> PresetDetailedProfile(660, 560, 40, 300, 260, 180, 420, 280, 300, 280, 460, 0, 320, ReverbMode.NONE, 0, 15, 340, bands, tenBands)
            EffectPreset.EQ_ACOUSTIC -> PresetDetailedProfile(200, 220, 60, 260, 300, 300, 460, 260, 340, 360, 300, 0, 180, ReverbMode.SMALL_ROOM, 180, 18, 380, bands, tenBands)
            EffectPreset.EQ_SOFT -> PresetDetailedProfile(180, 100, 60, 200, 240, 380, 160, 440, 0, 480, 80, 0, 120, ReverbMode.NONE, 0, 15, 480, bands, tenBands)
            EffectPreset.VIPER_GAMING -> PresetDetailedProfile(120, 180, 70, 520, 380, 200, 560, 220, 420, 120, 520, 0, 240, ReverbMode.NONE, 0, 15, 320, bands, tenBands)
            EffectPreset.VIPER_MOVIE -> PresetDetailedProfile(420, 380, 50, 620, 560, 260, 520, 200, 300, 260, 340, 0, 320, ReverbMode.MEDIUM_HALL, 280, 26, 300, bands, tenBands)
            EffectPreset.VIPER_NIGHT -> PresetDetailedProfile(260, 120, 60, 220, 200, 240, 380, 460, 380, 340, 140, 0, 520, ReverbMode.NONE, 0, 15, 420, bands, tenBands)
            EffectPreset.VIPER_KTV -> PresetDetailedProfile(180, 220, 70, 260, 280, 220, 720, 380, 340, 240, 300, 0, 240, ReverbMode.SMALL_ROOM, 160, 18, 400, bands, tenBands)
            EffectPreset.VIPER_METAL -> PresetDetailedProfile(560, 620, 45, 300, 320, 160, 460, 300, 480, 200, 640, 0, 340, ReverbMode.NONE, 0, 15, 340, bands, tenBands)
            EffectPreset.VIPER_ASMR -> PresetDetailedProfile(120, 60, 80, 200, 240, 420, 240, 620, 40, 420, 80, 0, 120, ReverbMode.NONE, 0, 15, 520, bands, tenBands)
            EffectPreset.VIPER_LOUDNESS -> PresetDetailedProfile(400, 360, 55, 300, 260, 200, 420, 280, 360, 240, 420, 0, 600, ReverbMode.NONE, 0, 15, 360, bands, tenBands)
            EffectPreset.VIPER_LOFI_CHILL -> PresetDetailedProfile(300, 200, 65, 240, 260, 260, 220, 380, 20, 620, 160, 0, 200, ReverbMode.SMALL_ROOM, 180, 20, 560, bands, tenBands)
            EffectPreset.V2_HOLOGRAM_360 -> PresetDetailedProfile(400, 300, 60, 860, 760, 140, 460, 240, 380, 200, 280, 0, 300, ReverbMode.LARGE_HALL, 300, 30, 280, bands, tenBands)
            EffectPreset.V2_ORBIT_8D -> PresetDetailedProfile(340, 260, 60, 820, 620, 100, 400, 240, 340, 160, 240, 120, 280, ReverbMode.MEDIUM_HALL, 260, 22, 320, bands, tenBands)
            EffectPreset.V2_BINAURAL_FOCUS -> PresetDetailedProfile(180, 140, 55, 300, 420, 640, 380, 460, 120, 300, 160, 0, 220, ReverbMode.NONE, 0, 15, 460, bands, tenBands)
            EffectPreset.V2_DOME_THEATER -> PresetDetailedProfile(420, 340, 55, 780, 700, 240, 440, 220, 340, 240, 300, 0, 320, ReverbMode.LARGE_HALL, 360, 32, 260, bands, tenBands)
            EffectPreset.V2_CAVE_ECHO -> PresetDetailedProfile(320, 240, 65, 560, 620, 180, 360, 300, 180, 300, 220, 0, 240, ReverbMode.LARGE_HALL, 420, 40, 200, bands, tenBands)
            EffectPreset.V2_CATHEDRAL_CHOIR -> PresetDetailedProfile(240, 200, 55, 640, 720, 260, 420, 280, 300, 320, 240, 0, 220, ReverbMode.LARGE_HALL, 440, 44, 220, bands, tenBands)
            EffectPreset.V2_HELI_FLYOVER -> PresetDetailedProfile(700, 520, 40, 840, 560, 80, 300, 260, 240, 300, 560, 96, 320, ReverbMode.NONE, 0, 15, 380, bands, tenBands)
            EffectPreset.V2_MOVING_SOURCE -> PresetDetailedProfile(360, 280, 60, 800, 680, 120, 420, 240, 320, 180, 280, 84, 280, ReverbMode.MEDIUM_HALL, 280, 24, 320, bands, tenBands)
            EffectPreset.V2_DEEP_SUB -> PresetDetailedProfile(900, 780, 35, 320, 280, 120, 260, 260, 200, 320, 580, 0, 360, ReverbMode.NONE, 0, 15, 380, bands, tenBands)
            EffectPreset.V2_SUB_CANNON -> PresetDetailedProfile(960, 900, 40, 420, 320, 140, 300, 240, 180, 340, 640, 0, 380, ReverbMode.SMALL_ROOM, 180, 16, 400, bands, tenBands)
            EffectPreset.V2_CLUB_SUB -> PresetDetailedProfile(880, 820, 45, 460, 360, 160, 380, 260, 360, 240, 620, 0, 400, ReverbMode.MEDIUM_ROOM, 240, 20, 320, bands, tenBands)
            EffectPreset.V2_CHEST_RESONANCE -> PresetDetailedProfile(820, 660, 50, 300, 300, 180, 320, 280, 240, 420, 480, 0, 320, ReverbMode.NONE, 0, 15, 400, bands, tenBands)
            EffectPreset.V2_IMAX_GIANT -> PresetDetailedProfile(520, 420, 45, 760, 720, 260, 480, 220, 320, 260, 360, 0, 340, ReverbMode.LARGE_HALL, 380, 34, 280, bands, tenBands)
            EffectPreset.V2_ARENA_LIVE -> PresetDetailedProfile(480, 400, 50, 680, 640, 220, 440, 240, 320, 280, 340, 0, 340, ReverbMode.LARGE_HALL, 460, 46, 260, bands, tenBands)
            EffectPreset.V2_NIGHT_WHISPER -> PresetDetailedProfile(120, 80, 60, 240, 220, 320, 560, 520, 200, 300, 120, 0, 620, ReverbMode.NONE, 0, 15, 500, bands, tenBands)
            EffectPreset.V2_SAFE_HEARING -> PresetDetailedProfile(160, 120, 65, 220, 240, 300, 380, 600, -60, 360, 100, 0, 240, ReverbMode.NONE, 0, 15, 520, bands, tenBands)
            EffectPreset.V2_VOCAL_DOUBLE -> PresetDetailedProfile(100, 160, 80, 340, 340, 300, 820, 420, 260, 280, 200, 0, 240, ReverbMode.SMALL_ROOM, 160, 16, 420, bands, tenBands)
            EffectPreset.V2_ANCHOR_RADIO -> PresetDetailedProfile(60, 100, 90, 260, 300, 360, 840, 480, 180, 320, 120, 0, 260, ReverbMode.NONE, 0, 15, 480, bands, tenBands)
            EffectPreset.V2_FEMALE_SOFT -> PresetDetailedProfile(80, 120, 80, 280, 320, 340, 760, 560, 380, 240, 140, 0, 240, ReverbMode.SMALL_ROOM, 150, 16, 460, bands, tenBands)
            EffectPreset.V2_MALE_THICK -> PresetDetailedProfile(420, 300, 60, 260, 300, 280, 620, 380, 160, 520, 200, 0, 260, ReverbMode.SMALL_ROOM, 170, 18, 420, bands, tenBands)
            EffectPreset.V2_CHOIR_SPREAD -> PresetDetailedProfile(240, 200, 60, 620, 640, 280, 520, 300, 340, 300, 240, 0, 220, ReverbMode.LARGE_HALL, 360, 34, 300, bands, tenBands)
            EffectPreset.V2_RAP_ARTICULATION -> PresetDetailedProfile(520, 460, 50, 300, 280, 200, 780, 360, 300, 260, 540, 0, 300, ReverbMode.NONE, 0, 15, 360, bands, tenBands)
            EffectPreset.V2_SYMPHONY_HALL -> PresetDetailedProfile(240, 200, 55, 620, 680, 300, 420, 200, 380, 400, 260, 0, 200, ReverbMode.LARGE_HALL, 420, 42, 240, bands, tenBands)
            EffectPreset.V2_JAZZ_CLUB -> PresetDetailedProfile(300, 260, 60, 360, 420, 300, 420, 280, 260, 520, 240, 0, 220, ReverbMode.SMALL_ROOM, 220, 20, 420, bands, tenBands)
            EffectPreset.V2_METAL_CORE -> PresetDetailedProfile(700, 760, 40, 320, 300, 140, 520, 300, 560, 180, 720, 0, 340, ReverbMode.NONE, 0, 15, 340, bands, tenBands)
            EffectPreset.V2_POSTROCK_SPACE -> PresetDetailedProfile(300, 240, 55, 760, 820, 220, 380, 220, 320, 360, 240, 0, 240, ReverbMode.LARGE_HALL, 440, 48, 240, bands, tenBands)
            EffectPreset.V2_CITY_POP -> PresetDetailedProfile(300, 280, 60, 280, 260, 240, 620, 340, 320, 260, 300, 0, 260, ReverbMode.SMALL_ROOM, 160, 16, 400, bands, tenBands)
            EffectPreset.V2_FOLK_HUT -> PresetDetailedProfile(260, 240, 60, 300, 340, 300, 540, 240, 300, 480, 300, 0, 220, ReverbMode.SMALL_ROOM, 190, 18, 400, bands, tenBands)
            EffectPreset.V2_GUZHENG_CHIME -> PresetDetailedProfile(200, 220, 65, 480, 520, 260, 680, 320, 520, 300, 280, 0, 240, ReverbMode.MEDIUM_HALL, 300, 30, 320, bands, tenBands)
            EffectPreset.V2_SYNTH_NEON -> PresetDetailedProfile(680, 520, 45, 460, 340, 160, 520, 300, 700, 220, 620, 24, 320, ReverbMode.MEDIUM_HALL, 260, 20, 300, bands, tenBands)
            EffectPreset.V2_CAR_SILENT -> PresetDetailedProfile(320, 260, 60, 420, 360, 240, 680, 380, 240, 280, 220, 0, 300, ReverbMode.SMALL_ROOM, 140, 14, 400, bands, tenBands)
            EffectPreset.V2_OPEN_BACK -> PresetDetailedProfile(520, 380, 50, 620, 540, 180, 420, 260, 340, 300, 340, 0, 300, ReverbMode.MEDIUM_ROOM, 220, 18, 340, bands, tenBands)
            EffectPreset.V2_LAPTOP_SPK -> PresetDetailedProfile(420, 300, 65, 260, 240, 180, 700, 420, 180, 260, 240, 0, 420, ReverbMode.NONE, 0, 15, 440, bands, tenBands)
            EffectPreset.V2_PHONE_SPK -> PresetDetailedProfile(300, 240, 70, 220, 220, 200, 760, 560, 200, 240, 200, 0, 520, ReverbMode.NONE, 0, 15, 480, bands, tenBands)
            EffectPreset.V2_BONE_CONDUCTION -> PresetDetailedProfile(620, 420, 55, 380, 300, 220, 780, 460, 120, 300, 240, 0, 380, ReverbMode.NONE, 0, 15, 420, bands, tenBands)
            EffectPreset.V2_IN_EAR_MONITOR_PRO -> PresetDetailedProfile(200, 220, 60, 320, 300, 620, 600, 520, 280, 220, 200, 0, 200, ReverbMode.NONE, 0, 15, 420, bands, tenBands)
            EffectPreset.V2_SLEEP_WHITE -> PresetDetailedProfile(80, 60, 85, 160, 200, 380, 240, 680, -160, 420, 60, 0, 120, ReverbMode.SMALL_ROOM, 120, 14, 560, bands, tenBands)
            EffectPreset.V2_SPORT_DRIVE -> PresetDetailedProfile(620, 700, 45, 360, 300, 160, 480, 260, 420, 220, 680, 0, 360, ReverbMode.SMALL_ROOM, 160, 16, 320, bands, tenBands)
            EffectPreset.V2_MOVIE_DIALOG -> PresetDetailedProfile(360, 300, 60, 420, 380, 260, 820, 420, 240, 260, 300, 0, 380, ReverbMode.SMALL_ROOM, 160, 16, 380, bands, tenBands)
            EffectPreset.V2_GAME_FOOTSTEP -> PresetDetailedProfile(160, 260, 70, 560, 420, 240, 700, 300, 460, 140, 560, 0, 240, ReverbMode.NONE, 0, 15, 320, bands, tenBands)
            EffectPreset.V2_RETRO_RADIO -> PresetDetailedProfile(0, 120, 110, 180, 240, 320, 520, 420, 0, 640, 100, 0, 200, ReverbMode.SMALL_ROOM, 150, 14, 600, bands, tenBands)
            EffectPreset.V2_8TRACK_TAPE -> PresetDetailedProfile(320, 240, 75, 200, 220, 240, 200, 380, 40, 700, 140, 0, 220, ReverbMode.SMALL_ROOM, 150, 16, 560, bands, tenBands)
            EffectPreset.V2_VINYL_WARM -> PresetDetailedProfile(340, 260, 60, 240, 260, 280, 220, 340, 80, 720, 120, 0, 220, ReverbMode.SMALL_ROOM, 160, 18, 520, bands, tenBands)
            EffectPreset.CUSTOM -> {
                val cur = currentState
                PresetDetailedProfile(
                    cur.bassBoostStrength,
                    cur.bassPunchStrength,
                    cur.bassCutoffHz,
                    cur.virtualizerStrength,
                    cur.soundstageDepthStrength,
                    cur.crossfeedStrength,
                    cur.vocalClarityStrength,
                    cur.deEsserStrength,
                    cur.trebleAirStrength,
                    cur.analogWarmthStrength,
                    cur.transientAttackStrength,
                    cur.surroundRotationSpeed,
                    cur.loudnessGainMb,
                    cur.reverbMode,
                    cur.reverbWetMix,
                    cur.reverbPreDelayMs,
                    cur.reverbDamping,
                    cur.bandLevels,
                    cur.tenBandLevels.let { if (it.size == 10) it else expandFiveToTenBands(cur.bandLevels) }
                )
            }
        }
    }
