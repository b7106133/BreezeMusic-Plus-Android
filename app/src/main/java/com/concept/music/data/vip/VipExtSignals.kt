package com.concept.music.data.vip

import androidx.compose.runtime.mutableStateOf
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 官方个人中心接口里的「超级VIP 证据字段」缓存。
 *
 * 官方判超级VIP 根本不看 busi_vip（概念版内部反汇编直读，
 * `com.kugou.common.userCenter.protocol.a0$b.b(PersonalInfo)`）：
 *
 *   data.svip_end_time                  -> 超级VIP 到期时间
 *   data.ext_vip / data.union_vipinfo   -> SVIPExtInfo 对象（可能以 JSON 字符串下发）
 *       su_vip_end_time                 -> 超级VIP 到期（与上同源）
 *       user_type                       -> vipUserType 位掩码：16 超级 / 8 豪华概念 / 1 畅听
 *       user_y_type / svip_level / svip_score
 *
 * BreezMusic 的 /v1/get_union_vip 带 busi_type=concept，只下发概念版权益，
 * 永远拿不到超级VIP。所以超级VIP 只能从个人中心（get_my_info）这几项证明。
 */
object VipExtSignals {

    data class Signals(
        /** ext_vip.user_type：-1 表示接口没给 */
        val userType: Int = -1,
        /** svip_end_time / su_vip_end_time 原文 */
        val svipEndTime: String? = null,
        val vipType: Int = -1,
        val yType: Int = -1,
        /** 供权益中心一行展示：命中的原始 key */
        val source: String = ""
    )

    val signals = mutableStateOf(Signals())

    fun update(value: Signals) { signals.value = value }

    fun clear() { signals.value = Signals() }

    /** 宽松解析酷狗时间：yyyy-MM-dd HH:mm:ss / yyyy-MM-dd HH:mm / yyyy-MM-dd / 秒级时间戳。 */
    fun parseTime(raw: String?): Instant? {
        val s = raw?.trim()?.takeIf { it.isNotEmpty() && it != "0" && it != "null" } ?: return null
        s.toLongOrNull()?.let { v ->
            val sec = if (v > 10_000_000_000L) v / 1000 else v
            return if (sec > 0) Instant.ofEpochSecond(sec) else null
        }
        val zone = CHINA_ZONE
        listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy-MM-dd'T'HH:mm:ss").forEach { pattern ->
            runCatching { return LocalDateTime.parse(s, DateTimeFormatter.ofPattern(pattern)).atZone(zone).toInstant() }
        }
        runCatching { return LocalDate.parse(s.take(10)).atStartOfDay(zone).toInstant() }
        return null
    }

    /** 超级VIP 是否在有效期内（无时间或已过期都返回 false）。 */
    fun svipActive(now: Instant = Instant.now()): Boolean =
        parseTime(signals.value.svipEndTime)?.isAfter(now) == true
}

private val CHINA_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")
