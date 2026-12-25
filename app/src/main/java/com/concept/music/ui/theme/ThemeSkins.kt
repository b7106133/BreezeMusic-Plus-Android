package com.concept.music.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme

/**
 * 主题皮肤（Theme Skin）：与「深/浅/跟随系统」这一夜间模式开关正交，
 * 40 款皮肤各自决定 主色 / 次色 / 深色舞台底 / 深色卡面 / 浅色舞台底 / 浅色卡面 / 双光斑色，
 * 由 [ThemeManager] 持久化，经 [LocalThemeSkin] 下发给配色方案与全局舞台背景烘焙。
 */
enum class ThemeSkin(
    val label: String,
    val desc: String,
    val primary: Long,
    val secondary: Long,
    val darkBg: Long,
    val darkSurface: Long,
    val lightBg: Long,
    val lightSurface: Long,
    val glowA: Long,
    val glowB: Long
) {
    // ── 概念原味 · 8 ─────────────────────────────────────────────
    CONCEPT_BLUE("概念原味", "酷狗概念版标志性蓝", 0xFF3898FF, 0xFF00E5FF, 0xFF0A0E17, 0xFF141C2A, 0xFFF4F9FF, 0xFFFFFFFF, 0xFF2B6BFF, 0xFF00D9FF),
    ICE_MINT("概念冰薄荷", "冷冽薄荷与冰蓝渐变", 0xFF2CE5B5, 0xFF38C7FF, 0xFF07110F, 0xFF0F1F1D, 0xFFF2FFFB, 0xFFFFFFFF, 0xFF12C79B, 0xFF38C7FF),
    AURORA_VIOLET("极光紫罗兰", "紫青极光流动质感", 0xFF8B5CF6, 0xFF22D3EE, 0xFF0C0817, 0xFF171029, 0xFFF8F5FF, 0xFFFFFFFF, 0xFF7C3AED, 0xFF22D3EE),
    PEACH_SODA("蜜桃气泡", "蜜桃汽水的暖甜气息", 0xFFFF7A9C, 0xFFFFB25B, 0xFF170C10, 0xFF251318, 0xFFFFF6F7, 0xFFFFFFFF, 0xFFFF5C86, 0xFFFFB25B),
    LEMON_LIME("柠檬青柠", "高饱和柠绿活力场", 0xFF9BE01A, 0xFF33D6A6, 0xFF0C1206, 0xFF161F0C, 0xFFFAFFEF, 0xFFFFFFFF, 0xFF86D40A, 0xFF33D6A6),
    OCEAN_DEEP("深海静谧", "深邃海底幽蓝呼吸", 0xFF1B8FF0, 0xFF00C2A8, 0xFF050D18, 0xFF0C1A2B, 0xFFEFF8FF, 0xFFFFFFFF, 0xFF0B6BD6, 0xFF00C2A8),
    SUNSET_GLOW("落日熔金", "橘红落日熔金渐变", 0xFFFF7A45, 0xFFFFC861, 0xFF150A05, 0xFF24120A, 0xFFFFF6EF, 0xFFFFFFFF, 0xFFFF5E28, 0xFFFFC861),
    CHERRY_SODA("樱花汽水", "粉樱与奶白的少女感", 0xFFFF6B9D, 0xFFFFA8C5, 0xFF17080F, 0xFF26101A, 0xFFFFF4F8, 0xFFFFFFFF, 0xFFFF4D88, 0xFFFFA8C5),

    // ── 暗夜系 · 8 ───────────────────────────────────────────────
    MIDNIGHT_ONYX("午夜玄石", "纯黑背景高对比霓虹", 0xFF7C8BFF, 0xFF3EE0FF, 0xFF04050A, 0xFF0D1018, 0xFFF3F5FA, 0xFFFFFFFF, 0xFF4C5BFF, 0xFF3EE0FF),
    CARBON_GREY("碳纤维灰", "冷灰金属极客质感", 0xFF8E9AAB, 0xFF5AC8FA, 0xFF080A0D, 0xFF14181E, 0xFFF5F7FA, 0xFFFFFFFF, 0xFF546273, 0xFF5AC8FA),
    NEBULA_ROSE("星云玫瑰", "暗紫玫瑰星尘云雾", 0xFFE45BA8, 0xFF8B5CF6, 0xFF0E0710, 0xFF1A0E1C, 0xFFFDF3F9, 0xFFFFFFFF, 0xFFC93F8C, 0xFF8B5CF6),
    EMERALD_NIGHT("幽林翡翠", "深林翡翠绿微光", 0xFF12C48B, 0xFF7BE495, 0xFF040F0B, 0xFF0D1C15, 0xFFF2FBF6, 0xFFFFFFFF, 0xFF0AA574, 0xFF7BE495),
    BLOOD_MOON("血月绯红", "暗红热血高能场", 0xFFFF4D5E, 0xFFFF8A3D, 0xFF120406, 0xFF20090C, 0xFFFFF3F4, 0xFFFFFFFF, 0xFFE02436, 0xFFFF8A3D),
    DEEP_PURPLE("深空紫电", "紫电闪回的未来感", 0xFFA855F7, 0xFF38BDF8, 0xFF08040F, 0xFF130A1D, 0xFFF9F4FF, 0xFFFFFFFF, 0xFF9333EA, 0xFF38BDF8),
    STEEL_BLUE("钢青冷夜", "钢蓝金属冷光", 0xFF4A90E2, 0xFF7FD1FF, 0xFF060B12, 0xFF101925, 0xFFF1F7FF, 0xFFFFFFFF, 0xFF2D6FBF, 0xFF7FD1FF),
    GOLD_NOIR("黑金岁月", "纯黑鎏金高级感", 0xFFFFC857, 0xFFE3A008, 0xFF0A0906, 0xFF17140D, 0xFFFEFBF2, 0xFFFFFFFF, 0xFFD9A016, 0xFFE3A008),

    // ── 果冻糖果 · 8 ─────────────────────────────────────────────
    JELLY_MINT("果冻薄荷", "半透明果冻薄荷绿", 0xFF3EE6B0, 0xFFA7F3D0, 0xFF06120E, 0xFF0F2019, 0xFFF0FFF9, 0xFFFFFFFF, 0xFF16C79A, 0xFFA7F3D0),
    JELLY_GRAPE("果冻葡萄", "通透葡萄紫果冻", 0xFFB47CFF, 0xFFE9C4FF, 0xFF0D0716, 0xFF180E24, 0xFFF9F3FF, 0xFFFFFFFF, 0xFF9B5DFF, 0xFFE9C4FF),
    CANDY_MELON("糖果蜜瓜", "蜜瓜橙粉撞色", 0xFFFF9F7A, 0xFFFFD3A5, 0xFF150A05, 0xFF241209, 0xFFFFF7F0, 0xFFFFFFFF, 0xFFFF8A5E, 0xFFFFD3A5),
    SODA_BLUE("苏打汽水", "气泡蓝白清爽", 0xFF48B4FF, 0xFFB6E5FF, 0xFF050D14, 0xFF0D1822, 0xFFF2FAFF, 0xFFFFFFFF, 0xFF2E9BE8, 0xFFB6E5FF),
    MILK_TEA("奶茶焦糖", "焦糖奶盖暖调", 0xFFC68B59, 0xFFF0C39B, 0xFF100A06, 0xFF1C1310, 0xFFFFF9F2, 0xFFFFFFFF, 0xFFB0764A, 0xFFF0C39B),
    BUBBLE_PINK("泡泡草莓", "草莓泡泡糖粉", 0xFFFF7EB6, 0xFFFFC2DE, 0xFF160810, 0xFF24101B, 0xFFFFF4F9, 0xFFFFFFFF, 0xFFFF5C9E, 0xFFFFC2DE),
    MATCHA_LATTE("抹茶拿铁", "抹茶奶绿自然系", 0xFF7CB342, 0xFFC5E1A5, 0xFF0A0F05, 0xFF161E0F, 0xFFF8FCF2, 0xFFFFFFFF, 0xFF689D31, 0xFFC5E1A5),
    BLUEBERRY_YOGURT("蓝莓酸奶", "蓝莓酸奶淡紫蓝", 0xFF6D8BFF, 0xFFC7D4FF, 0xFF070A16, 0xFF101524, 0xFFF5F7FF, 0xFFFFFFFF, 0xFF5470E8, 0xFFC7D4FF),

    // ── 复古胶片 · 8 ─────────────────────────────────────────────
    RETRO_TAPE("八轨磁带", "磁带时代的暖棕颗粒", 0xFFD08C4A, 0xFF8C5A2B, 0xFF100B07, 0xFF1B130D, 0xFFFDF6EC, 0xFFFFFFFF, 0xFFB87333, 0xFF8C5A2B),
    VINYL_BLACK("黑胶年代", "黑胶唱片暖黑金", 0xFFE0B44C, 0xFF9A7A32, 0xFF080706, 0xFF14110C, 0xFFFCF8EF, 0xFFFFFFFF, 0xFFC79A34, 0xFF9A7A32),
    NEON_EIGHTIES("八十霓虹", "赛博霓虹紫粉", 0xFFFF2E93, 0xFF7B2EFF, 0xFF0A0410, 0xFF170A22, 0xFFFFF3FA, 0xFFFFFFFF, 0xFFE01C80, 0xFF7B2EFF),
    SEPIA_MORNING("泛黄晨光", "旧照片泛黄暖晨", 0xFFC9A227, 0xFFE5C687, 0xFF100E08, 0xFF1C1910, 0xFFFDFAF0, 0xFFFFFFFF, 0xFFAD8A1F, 0xFFE5C687),
    CASKET_GREEN("墨绿留声机", "墨绿留声机复古", 0xFF4E7D5B, 0xFF9CC5A1, 0xFF060C08, 0xFF0F1A12, 0xFFF4FAF6, 0xFFFFFFFF, 0xFF3E6B4A, 0xFF9CC5A1),
    DUSTY_BLUE("灰调蓝调", "布鲁斯灰蓝慵懒", 0xFF6699CC, 0xFFA8C0D8, 0xFF080B10, 0xFF121821, 0xFFF4F8FC, 0xFFFFFFFF, 0xFF4E7CA8, 0xFFA8C0D8),
    TOBACCO_RED("烟斗砖红", "砖红皮革暖调", 0xFFB84A3A, 0xFFD98A6A, 0xFF0F0706, 0xFF1D100D, 0xFFFFF5F1, 0xFFFFFFFF, 0xFF9E3A2C, 0xFFD98A6A),
    OLD_TERRACOTTA("陶土橘", "陶土手作质朴感", 0xFFCC7856, 0xFFE8B08C, 0xFF0F0805, 0xFF1C1109, 0xFFFFF7F2, 0xFFFFFFFF, 0xFFB2603F, 0xFFE8B08C),

    // ── 极简玻璃 · 8 ─────────────────────────────────────────────
    FROST_WHITE("磨砂纯白", "极简磨砂白玻璃", 0xFF6B7A90, 0xFFA5B3C7, 0xFF0A0C0F, 0xFF16191E, 0xFFF7F9FC, 0xFFFFFFFF, 0xFF8293AB, 0xFFA5B3C7),
    GLASS_SMOKE("雾面烟灰", "烟灰雾面玻璃层叠", 0xFF7D8794, 0xFFADB7C4, 0xFF0B0C0E, 0xFF17191C, 0xFFF6F7F9, 0xFFFFFFFF, 0xFF5F6B7A, 0xFFADB7C4),
    SOFT_CREAM("奶油柔白", "奶油米白柔光", 0xFFB09272, 0xFFDCC7AE, 0xFF0D0B08, 0xFF191510, 0xFFFFFCF6, 0xFFFFFFFF, 0xFF9C7C5C, 0xFFDCC7AE),
    INK_MINIMAL("墨黑极简", "墨黑线描极简", 0xFF4C5563, 0xFF8A94A3, 0xFF050608, 0xFF0E1013, 0xFFF4F5F7, 0xFFFFFFFF, 0xFF3C4450, 0xFF8A94A3),
    PALE_LAVENDER("淡紫雾", "淡紫雾面高级感", 0xFF9B8FD1, 0xFFCFC6F2, 0xFF09070F, 0xFF14101F, 0xFFF8F6FF, 0xFFFFFFFF, 0xFF7F72BC, 0xFFCFC6F2),
    PISTACHIO("开心果绿", "低调开心果奶绿", 0xFF93A87A, 0xFFC8D6B4, 0xFF0A0C08, 0xFF151812, 0xFFF8FBF4, 0xFFFFFFFF, 0xFF7B9265, 0xFFC8D6B4),
    CLOUD_GREY("云层灰", "云层柔灰极静", 0xFF88919C, 0xFFBCC4CE, 0xFF0A0B0D, 0xFF15171A, 0xFFF7F8FA, 0xFFFFFFFF, 0xFF6D7684, 0xFFBCC4CE),
    SILK_BEIGE("丝缎米", "丝缎米色温润", 0xFFC0A080, 0xFFE5D3BC, 0xFF0D0B09, 0xFF1A1611, 0xFFFFFBF5, 0xFFFFFFFF, 0xFFA98767, 0xFFE5D3BC),
    // ── 国风东方 · 5 ─────────────────────────────────────────────
    PORCELAIN_BLUE("青花瓷", "青花釉下钴蓝", 0xFF3A6FB0, 0xFF7FB2E5, 0xFF070C15, 0xFF101A28, 0xFFF6FAFF, 0xFFFFFFFF, 0xFF2C5C99, 0xFF7FB2E5),
    INK_WASH("水墨丹青", "浓淡墨色宣纸", 0xFF5C6B73, 0xFFA9B7BD, 0xFF080A0B, 0xFF12171A, 0xFFF7F8F8, 0xFFFFFFFF, 0xFF455158, 0xFFA9B7BD),
    VERMILION_SEAL("朱砂印", "朱砂印章红", 0xFFC0392B, 0xFFE67E22, 0xFF120504, 0xFF210B09, 0xFFFFF5F3, 0xFFFFFFFF, 0xFFA32C20, 0xFFE67E22),
    GLAZED_GOLD("琉璃金", "琉璃瓦鎏金黄", 0xFFD4A017, 0xFFF1C40F, 0xFF0D0A03, 0xFF1A1406, 0xFFFFFBF0, 0xFFFFFFFF, 0xFFB98A10, 0xFFF1C40F),
    CELADON_JADE("青瓷玉", "汝窑天青釉玉", 0xFF7FA99B, 0xFFB8D8CF, 0xFF060C0A, 0xFF0E1815, 0xFFF5FBF9, 0xFFFFFFFF, 0xFF649085, 0xFFB8D8CF),

    // ── 星海极光 · 6 ─────────────────────────────────────────────
    STARRY_SILVER("星河银", "银河银灰星尘", 0xFFB0BEC5, 0xFFCFD8DC, 0xFF05070A, 0xFF0D1116, 0xFFF6F8FA, 0xFFFFFFFF, 0xFF8FA0AA, 0xFFCFD8DC),
    AURORA_PINK("极光粉", "极光粉紫渐变", 0xFFFF6EC7, 0xFFB06BFF, 0xFF140611, 0xFF22101C, 0xFFFFF3FA, 0xFFFFFFFF, 0xFFE24FA8, 0xFFB06BFF),
    AURORA_TEAL("极夜青", "极夜翡翠绿光", 0xFF00BFA5, 0xFF4DD0E1, 0xFF03100E, 0xFF0A1A17, 0xFFF0FFFC, 0xFFFFFFFF, 0xFF00A18B, 0xFF4DD0E1),
    DEEP_SPACE_BLUE("深空蓝", "深空幽蓝星轨", 0xFF1E5AA8, 0xFF3E7BFA, 0xFF04070E, 0xFF0B1220, 0xFFF1F6FF, 0xFFFFFFFF, 0xFF154A8C, 0xFF3E7BFA),
    LUNAR_GREY("月面灰", "月面尘埃冷灰", 0xFF9AA5B1, 0xFFC3CBD3, 0xFF090A0C, 0xFF131518, 0xFFF6F7F8, 0xFFFFFFFF, 0xFF7E8996, 0xFFC3CBD3),
    COMET_WHITE("彗星白", "彗尾冷白流光", 0xFFDCE6F2, 0xFF8FB3D9, 0xFF080A0E, 0xFF121620, 0xFFFBFDFF, 0xFFFFFFFF, 0xFFB9CAE0, 0xFF8FB3D9),

    // ── 赛博电光 · 5 ─────────────────────────────────────────────
    CYBER_PURPLE("赛博紫", "赛博霓虹紫电", 0xFFB026FF, 0xFF00E5FF, 0xFF08030F, 0xFF13071D, 0xFFFAF2FF, 0xFFFFFFFF, 0xFF8E1BD9, 0xFF00E5FF),
    NEON_GREEN("霓虹绿", "荧光绿脉冲", 0xFF39FF14, 0xFF00E676, 0xFF040A02, 0xFF0B1407, 0xFFF4FFEF, 0xFFFFFFFF, 0xFF2BD90E, 0xFF00E676),
    ELECTRIC_BLUE("电光蓝", "电弧爆闪蓝", 0xFF00D0FF, 0xFF2B6BFF, 0xFF03080F, 0xFF0A121C, 0xFFF0FAFF, 0xFFFFFFFF, 0xFF00A8D6, 0xFF2B6BFF),
    LASER_ORANGE("激光橙", "激光橙红切割", 0xFFFF6B00, 0xFFFFC400, 0xFF120700, 0xFF1F0D02, 0xFFFFF7EE, 0xFFFFFFFF, 0xFFD95700, 0xFFFFC400),
    HOLO_IRIDESCENT("全息幻彩", "全息油膜幻彩", 0xFF8E7CFF, 0xFF5CE1E6, 0xFF0A0812, 0xFF151024, 0xFFF9F6FF, 0xFFFFFFFF, 0xFF6E5BE8, 0xFF5CE1E6),

    // ── 暖调自然 · 4 ─────────────────────────────────────────────
    ROSE_GOLD("玫瑰金", "香槟玫瑰金", 0xFFE0A899, 0xFFF5D0C5, 0xFF100A08, 0xFF1C1210, 0xFFFFF8F5, 0xFFFFFFFF, 0xFFC98C7C, 0xFFF5D0C5),
    FOREST_MOSS("森林苔", "苔藓森林绿", 0xFF4C6B3C, 0xFF8FBC6C, 0xFF070C05, 0xFF10170C, 0xFFF7FBF2, 0xFFFFFFFF, 0xFF3B5530, 0xFF8FBC6C),
    DUNE_SAND("沙丘金", "沙丘落日金", 0xFFC2A36B, 0xFFE8D3A9, 0xFF0E0B06, 0xFF1B1610, 0xFFFEFAF2, 0xFFFFFFFF, 0xFFA8884F, 0xFFE8D3A9),
    CHOCO_BROWN("巧克力", "可可深棕", 0xFF7B5544, 0xFFB08968, 0xFF0C0806, 0xFF17100C, 0xFFFDF7F3, 0xFFFFFFFF, 0xFF63412F, 0xFFB08968),
    // ── 炫酷能量 · 20 ────────────────────────────────────────────
    LIQUID_METAL("液态金属", "流银镜面液态金属", 0xFFB9C6D4, 0xFF6C7A8C, 0xFF07090C, 0xFF111419, 0xFFF8FAFC, 0xFFFFFFFF, 0xFF8FA0B3, 0xFFDDE7F2),
    LASER_AURORA("镭射紫青", "镭射镀膜紫青扫光", 0xFF9B5CFF, 0xFF00F0FF, 0xFF0A0614, 0xFF150C22, 0xFFFBF6FF, 0xFFFFFFFF, 0xFF7C3BFF, 0xFF00F0FF),
    LAVA_PULSE("熔岩脉冲", "熔岩裂口橙红脉冲", 0xFFFF4D1F, 0xFFFFB300, 0xFF110402, 0xFF200A04, 0xFFFFF4EE, 0xFFFFFFFF, 0xFFE03A10, 0xFFFFB300),
    GLACIER_AURORA("冰川极光", "冰川蓝绿极光层", 0xFF4FD1E0, 0xFF7C6BFF, 0xFF04090F, 0xFF0B1420, 0xFFF0FAFF, 0xFFFFFFFF, 0xFF2FB6C7, 0xFF7C6BFF),
    CYBER_AMBER("赛博琥珀", "琥珀橙光赛博灯带", 0xFFFFA000, 0xFFFFD54F, 0xFF100A02, 0xFF1D1307, 0xFFFFF8EC, 0xFFFFFFFF, 0xFFE08A00, 0xFFFFD54F),
    NEON_VIOLET("电紫脉冲", "高压电紫脉冲", 0xFF7A00FF, 0xFFD500F9, 0xFF07030F, 0xFF12061C, 0xFFF9F2FF, 0xFFFFFFFF, 0xFF6400D9, 0xFFD500F9),
    CRIMSON_ALERT("深红警报", "警报深红闪烁", 0xFFE53935, 0xFF8E0000, 0xFF0C0303, 0xFF190606, 0xFFFFF3F3, 0xFFFFFFFF, 0xFFC62828, 0xFF8E0000),
    TITANIUM("钛合金", "钛灰金属冷硬", 0xFF9EA7B3, 0xFF5C6672, 0xFF070809, 0xFF101214, 0xFFF7F8F9, 0xFFFFFFFF, 0xFF7C8794, 0xFFC3CBD3),
    ELECTRON_CYAN("电子青", "电子管青蓝辉光", 0xFF00E0FF, 0xFF0091EA, 0xFF03080F, 0xFF0A141F, 0xFFF0FBFF, 0xFFFFFFFF, 0xFF00B8D4, 0xFF0091EA),
    NEON_MAGENTA("霓虹玫红", "霓虹灯管玫红", 0xFFFF1F8B, 0xFFFF6EC7, 0xFF10030A, 0xFF1D0714, 0xFFFFF2F9, 0xFFFFFFFF, 0xFFE0006F, 0xFFFF6EC7),
    COSMIC_INDIGO("星际靛蓝", "星际靛蓝星轨", 0xFF3D5AFE, 0xFF7C4DFF, 0xFF04060F, 0xFF0A0F1F, 0xFFF1F4FF, 0xFFFFFFFF, 0xFF2A3FE0, 0xFF7C4DFF),
    AURORA_LIME("极光青柠", "青柠极光横扫", 0xFFC6FF00, 0xFF00E676, 0xFF0A0F02, 0xFF141C05, 0xFFFAFFEE, 0xFFFFFFFF, 0xFFA8DD00, 0xFF00E676),
    FLAME_EMBER("火焰余烬", "余烬橙红呼吸", 0xFFFF6D00, 0xFFD84315, 0xFF0E0502, 0xFF1B0A05, 0xFFFFF5EF, 0xFFFFFFFF, 0xFFE05B00, 0xFFD84315),
    BLUE_VIOLET_DREAM("蓝紫幻境", "蓝紫双色幻境", 0xFF5C6BFF, 0xFFB388FF, 0xFF05060F, 0xFF0D1020, 0xFFF4F5FF, 0xFFFFFFFF, 0xFF4553E0, 0xFFB388FF),
    DEEP_NEON("深海霓虹", "深海荧光霓虹", 0xFF00C2FF, 0xFF00FFC2, 0xFF02090F, 0xFF07141B, 0xFFEFFCFF, 0xFFFFFFFF, 0xFF00A3D9, 0xFF00FFC2),
    GOLD_PULSE("黄金脉冲", "纯金脉冲光泽", 0xFFFFC400, 0xFFFF8F00, 0xFF0C0902, 0xFF171204, 0xFFFFFBEF, 0xFFFFFFFF, 0xFFE0A800, 0xFFFF8F00),
    ICE_METAL("冰蓝金属", "冰蓝冷金属切面", 0xFF8FD8FF, 0xFF4A90E2, 0xFF05090F, 0xFF0C131C, 0xFFF6FBFF, 0xFFFFFFFF, 0xFF6FB7E0, 0xFF4A90E2),
    VIOLET_ENERGY("紫粉能量", "紫粉高能撞色", 0xFFB14BFF, 0xFFFF4FA3, 0xFF0A0410, 0xFF16071D, 0xFFFCF3FF, 0xFFFFFFFF, 0xFF9C33E6, 0xFFFF4FA3),
    ONYX_NEON("墨黑霓虹", "纯黑底霓虹线", 0xFF00E5FF, 0xFFFF2E93, 0xFF020304, 0xFF0A0B0D, 0xFFF4F6F8, 0xFFFFFFFF, 0xFF00C4D9, 0xFFFF2E93),
    EMERALD_CURRENT("翡翠电流", "翡翠绿电流脉冲", 0xFF00E676, 0xFF00B0FF, 0xFF020C07, 0xFF06170F, 0xFFF0FFF6, 0xFFFFFFFF, 0xFF00C853, 0xFF00B0FF);

    val primaryColor: Color get() = Color(primary)
    val secondaryColor: Color get() = Color(secondary)
    val glowAColor: Color get() = Color(glowA)
    val glowBColor: Color get() = Color(glowB)

    companion object {
        fun fromKey(key: String?): ThemeSkin =
            entries.firstOrNull { it.name == key } ?: CONCEPT_BLUE
    }
}

val LocalThemeSkin = staticCompositionLocalOf { ThemeSkin.CONCEPT_BLUE }

/**
 * 依皮肤即时合成浅色/深色配色方案：只替换主色、次色与舞台/卡面基底，其余语义色沿用工程基线，
 * 避免 40 套皮肤 × 全量语义色带来的维护与体积成本。
 */
fun ColorScheme.withSkin(isDark: Boolean, skin: ThemeSkin): ColorScheme {
    val base = this
    val primary = skin.primaryColor
    val secondary = skin.secondaryColor
    return base.copy(
        primary = primary,
        secondary = secondary,
        tertiary = secondary,
        background = Color(if (isDark) skin.darkBg else skin.lightBg),
        surface = Color(if (isDark) skin.darkSurface else skin.lightSurface),
        surfaceContainer = Color(if (isDark) skin.darkSurface else skin.lightSurface),
        surfaceContainerHigh = Color(
            if (isDark) lighten(skin.darkSurface, 0.06f) else darken(skin.lightSurface, 0.03f)
        ),
        surfaceContainerHighest = Color(
            if (isDark) lighten(skin.darkSurface, 0.11f) else darken(skin.lightSurface, 0.06f)
        ),
        primaryContainer = Color(
            if (isDark) darken(skin.primary and 0xFFFFFFFFL, 0.62f) else lighten(skin.primary, 0.78f)
        ),
        onPrimaryContainer = Color(if (isDark) lighten(skin.primary, 0.62f) else darken(skin.primary, 0.42f)),
        inversePrimary = Color(if (isDark) darken(skin.primary, 0.22f) else lighten(skin.primary, 0.24f))
    )
}

private fun lighten(argb: Long, amount: Float): Long {
    val a = (argb shr 24) and 0xFF
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val nr = (r + (255 - r) * amount).toLong().coerceIn(0, 255)
    val ng = (g + (255 - g) * amount).toLong().coerceIn(0, 255)
    val nb = (b + (255 - b) * amount).toLong().coerceIn(0, 255)
    return (a shl 24) or (nr shl 16) or (ng shl 8) or nb
}

private fun darken(argb: Long, amount: Float): Long {
    val a = (argb shr 24) and 0xFF
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val nr = (r * (1f - amount)).toLong().coerceIn(0, 255)
    val ng = (g * (1f - amount)).toLong().coerceIn(0, 255)
    val nb = (b * (1f - amount)).toLong().coerceIn(0, 255)
    return (a shl 24) or (nr shl 16) or (ng shl 8) or nb
}
