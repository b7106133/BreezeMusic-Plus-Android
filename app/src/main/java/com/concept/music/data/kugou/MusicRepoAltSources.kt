package com.concept.music.data.kugou

import com.concept.music.data.model.AudioQuality
import com.concept.music.data.model.Song
import com.google.gson.JsonObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * 扩展音源：酷狗体系内的三条公开通道，专门补 VIP 专属通道与 /v5/url 都拿不到链接的曲目。
 *
 * 1. m.kugou.com getSongInfo —— 移动 web 端免签名接口，覆盖大量版权受限曲目（通常 128k，部分给 320）。
 * 2. wwwapi.kugou.com play/getdata —— PC web 端全档直链，play_url 常带高码率。
 * 3. trackercdn i/v2 —— 经典 CDN 直取，key = md5(hash + "kgcloudv2")，不走 tracker 签名链。
 *
 * 三条通道按音质从高到低、hash 逐个尝试，命中即返回，交给 deduceQuality 反推真实音质。
 */
internal suspend fun MusicApiRepository.resolveAltSourcePlayback(
    song: Song,
    session: KugouSession?,
    preferredQuality: AudioQuality,
    knownSpecs: Map<AudioQuality, SongStreamSpec>
): PlaybackResult? {
    val d = device()
    val dfid = resolveEffectiveDfid()

    val tiers = when (preferredQuality) {
        AudioQuality.HI_RES -> listOf(AudioQuality.HI_RES, AudioQuality.LOSSLESS, AudioQuality.HIGH, AudioQuality.STANDARD)
        AudioQuality.LOSSLESS -> listOf(AudioQuality.LOSSLESS, AudioQuality.HIGH, AudioQuality.STANDARD)
        AudioQuality.HIGH -> listOf(AudioQuality.HIGH, AudioQuality.STANDARD)
        AudioQuality.STANDARD -> listOf(AudioQuality.STANDARD, AudioQuality.HIGH)
    }

    val candidates = LinkedHashSet<Pair<String, AudioQuality>>()
    for (tier in tiers) {
        when (tier) {
            AudioQuality.HI_RES -> song.hashHiRes.ifBlank { knownSpecs[AudioQuality.HI_RES]?.hash.orEmpty() }
            AudioQuality.LOSSLESS -> song.hashFlac.ifBlank { knownSpecs[AudioQuality.LOSSLESS]?.hash.orEmpty() }
            AudioQuality.HIGH -> song.hash320.ifBlank { knownSpecs[AudioQuality.HIGH]?.hash.orEmpty() }
            AudioQuality.STANDARD -> song.hash128.ifBlank {
                knownSpecs[AudioQuality.STANDARD]?.hash.orEmpty().ifBlank { song.hash }
            }
        }.trim().lowercase().takeIf { it.isNotBlank() }?.let { candidates.add(it to tier) }
    }
    song.hash.trim().lowercase().takeIf { it.isNotBlank() }?.let { candidates.add(it to AudioQuality.STANDARD) }
    val limited = candidates.toList().take(3)
    if (limited.isEmpty()) return null

    for ((hash, tier) in limited) {
        currentCoroutineContext().ensureActive()
        val qualityParam = when (tier) {
            AudioQuality.HI_RES -> "high"
            AudioQuality.LOSSLESS -> "flac"
            AudioQuality.HIGH -> "320"
            AudioQuality.STANDARD -> "128"
        }

        // 通道 1：移动 web 免签名
        val mobileResp = suspendRunCatching {
            transport.callAdvanced(
                path = "/app/i/getSongInfo.php",
                host = "https://m.kugou.com",
                session = session,
                query = linkedMapOf(
                    "cmd" to "playInfo",
                    "hash" to hash,
                    "album_id" to song.albumId.ifBlank { "0" },
                    "from" to "mkugou",
                    "mid" to d.mid,
                    "dfid" to dfid
                ),
                sign = false,
                includeDefaultParams = false
            )
        }.getOrNull()

        // 通道 2：PC web 全档
        val webResp = suspendRunCatching {
            transport.callAdvanced(
                path = "/yy/index.php",
                host = "https://wwwapi.kugou.com",
                session = session,
                query = linkedMapOf(
                    "r" to "play/getdata",
                    "hash" to hash,
                    "album_id" to song.albumId.ifBlank { "0" },
                    "album_audio_id" to song.albumAudioId.toString(),
                    "mid" to d.mid,
                    "dfid" to dfid,
                    "platid" to "4"
                ),
                sign = false,
                includeDefaultParams = false
            )
        }.getOrNull()

        // 通道 3：经典 CDN 直取
        val cdnResp = suspendRunCatching {
            transport.callAdvanced(
                path = "/i/v2/",
                host = "https://trackercdn.kugou.com",
                session = session,
                query = linkedMapOf(
                    "key" to KugouSigner.md5(hash + "kgcloudv2"),
                    "hash" to hash,
                    "pid" to "2",
                    "behavior" to "play",
                    "cmd" to "25",
                    "br" to qualityParam,
                    "album_id" to song.albumId.ifBlank { "0" },
                    "mid" to d.mid,
                    "dfid" to dfid
                ),
                sign = false,
                includeDefaultParams = false
            )
        }.getOrNull()

        for (resp in listOfNotNull(mobileResp, webResp, cdnResp)) {
            val dataObj = resp.data.obj("data") ?: resp.data
            val url = extractPlayUrl(dataObj) ?: extractPlayUrl(resp.data) ?: continue
            val fSize = dataObj.longVal("fileSize") ?: dataObj.longVal("file_size") ?: dataObj.longVal("filesize") ?: 0L
            val bRate = (dataObj.number("bitRate") ?: dataObj.number("bitrate") ?: 0).toLong()
            val ext = dataObj.text("extName") ?: dataObj.text("extname") ?: hashExtFallback(tier, url)
            val respDurRaw = (dataObj.number("timeLength") ?: dataObj.number("timelength") ?: 0).toLong()
            val respDurMs = if (respDurRaw in 1L..10_000L) respDurRaw * 1000L else respDurRaw
            val effectiveDurMs = song.durationMs.takeIf { it > 0L } ?: respDurMs
            val (q, kbps) = deduceQuality(url, bRate, fSize, effectiveDurMs, ext, tier, knownSpecs)
            val (cStart, cEnd) = extractClimaxRange(dataObj)
            return PlaybackResult(
                url = url,
                actualQuality = q,
                bitrateKbps = kbps,
                fileSizeByte = fSize,
                climaxStartMs = cStart,
                climaxEndMs = cEnd,
                isFreePart = false,
                resolvedHash = hash
            )
        }
    }
    return null
}

private fun hashExtFallback(tier: AudioQuality, url: String): String {
    val lower = url.lowercase()
    return when {
        lower.contains(".flac") -> "flac"
        lower.contains(".m4a") -> "m4a"
        lower.contains(".ogg") -> "ogg"
        tier == AudioQuality.LOSSLESS || tier == AudioQuality.HI_RES -> "flac"
        else -> "mp3"
    }
}

private fun JsonObject.numberOrNull(key: String): Number? = runCatching {
    get(key)?.takeIf { it.isJsonPrimitive }?.asNumber
}.getOrNull()
