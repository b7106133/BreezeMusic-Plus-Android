package com.concept.music.data.kugou

import com.concept.music.data.model.AudioQuality
import com.concept.music.data.model.Song
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * 跨平台扩展音源（网易云 / 酷我）。
 *
 * 这两个源都是免登录的公开通道，实测可返回真实直链：
 *  - 网易云：api/search/get 搜索 → api/song/enhance/player/url 取直链（最高 320k）；
 *  - 酷我：search.kuwo.cn 搜索 → antiserver convert_url 取直链（br=320kmp3）。
 *
 * 只做「同曲判定」后才使用：标题互相包含 + 歌手有交集 + 时长差 ≤ 4s，避免抓到同名错歌。
 * 调用方会把这里的结果与酷狗自有扩展源结果一起按实际码率排序，音质高的优先播放。
 */
private const val EXT_UA =
    "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

private val extClient: okhttp3.OkHttpClient by lazy {
    NetworkClientProvider.baseClient.newBuilder()
        .callTimeout(7, TimeUnit.SECONDS)
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()
}

private val lenientGson = GsonBuilder().setLenient().create()

private fun extGet(url: String, referer: String? = null): String? = runCatching {
    val builder = Request.Builder().url(url).header("User-Agent", EXT_UA)
    if (!referer.isNullOrBlank()) builder.header("Referer", referer)
    extClient.newCall(builder.build()).execute().use { resp ->
        if (!resp.isSuccessful) null else resp.body?.string()
    }
}.getOrNull()

private fun enc(raw: String): String = URLEncoder.encode(raw, "UTF-8")

private fun normalizedKey(raw: String): String = raw.lowercase()
    .replace(Regex("[（(\\[【][^)）\\]】]{0,30}[)）\\]】]"), "")
    .replace(Regex("[\\s·・\\-—_/,，、'\"!！?？]"), "")
    .trim()

private fun artistTokens(raw: String): Set<String> = raw.split('/', ',', '，', '、', '&', ';')
    .map { normalizedKey(it) }
    .filter { it.isNotBlank() }
    .toSet()

private fun isSameTrack(
    song: Song,
    candTitle: String,
    candArtist: String,
    candDurationMs: Long
): Boolean {
    val mineTitle = normalizedKey(song.title)
    val candTitleKey = normalizedKey(candTitle)
    if (mineTitle.isBlank() || candTitleKey.isBlank()) return false
    val titleHit = candTitleKey == mineTitle || candTitleKey.contains(mineTitle) || mineTitle.contains(candTitleKey)
    if (!titleHit) return false

    val mineArtists = artistTokens(song.artist)
    val candArtists = artistTokens(candArtist)
    if (mineArtists.isNotEmpty() && candArtists.isNotEmpty()) {
        if (mineArtists.intersect(candArtists).isEmpty()) return false
    }

    if (song.durationMs > 30_000L && candDurationMs > 30_000L) {
        if (kotlin.math.abs(song.durationMs - candDurationMs) > 4_000L) return false
    }
    return true
}

private fun probeStreamKbps(url: String, durationMs: Long): Long {
    val head = runCatching {
        val req = Request.Builder().url(url)
            .header("User-Agent", EXT_UA)
            .header("Range", "bytes=0-0")
            .build()
        extClient.newCall(req).execute().use { resp ->
            val total = resp.header("Content-Range")
                ?.substringAfterLast('/', "")
                ?.toLongOrNull()
                ?: resp.header("Content-Length")?.toLongOrNull()
            total
        }
    }.getOrNull() ?: return 0L
    if (head <= 0L || durationMs <= 0L) return 0L
    return ((head * 8.0) / (durationMs / 1000.0) / 1000.0).toLong()
}

private fun qualityOfKbps(kbps: Long): AudioQuality = when {
    kbps >= 850 -> AudioQuality.LOSSLESS
    kbps >= 250 -> AudioQuality.HIGH
    else -> AudioQuality.STANDARD
}

/** 网易云：搜索同曲 → 取最高可用直链（未登录一般 320k / 128k，无无损）。 */
private suspend fun neteaseCandidate(song: Song, keyword: String): PlaybackResult? = withContext(Dispatchers.IO) {
    val searchRaw = extGet(
        "https://music.163.com/api/search/get?s=${enc(keyword)}&type=1&limit=10&offset=0",
        referer = "https://music.163.com/"
    ) ?: return@withContext null
    val songs = runCatching {
        lenientGson.fromJson(searchRaw, JsonObject::class.java)
            ?.obj("result")?.arr("songs")
    }.getOrNull() ?: return@withContext null

    val picked = songs.firstOrNull { el ->
        val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@firstOrNull false
        val artistsArr = o.arr("artists")
        val artistName = artistsArr?.joinToString("/") { a ->
            a.takeIf { it.isJsonObject }?.asJsonObject?.text("name").orEmpty()
        }.orEmpty()
        isSameTrack(
            song = song,
            candTitle = o.text("name").orEmpty(),
            candArtist = artistName,
            candDurationMs = (o.number("duration") ?: 0).toLong()
        )
    }?.asJsonObject ?: return@withContext null

    val id = picked.number("id") ?: return@withContext null
    val raw = extGet(
        "https://music.163.com/api/song/enhance/player/url?ids=%5B$id%5D&br=320000",
        referer = "https://music.163.com/"
    ) ?: return@withContext null
    val entry = runCatching {
        lenientGson.fromJson(raw, JsonObject::class.java)?.arr("data")?.firstOrNull()?.asJsonObject
    }.getOrNull() ?: return@withContext null

    val url = entry.text("url")?.takeIf { it.startsWith("http") } ?: return@withContext null
    val size = (entry.number("size") ?: 0).toLong()
    val br = (entry.number("br") ?: 0).toLong()
    val durMs = song.durationMs.takeIf { it > 0L } ?: (picked.number("duration") ?: 0).toLong()
    val kbps = when {
        br >= 300_000L -> 320L
        br in 180_000L..299_999L -> 192L
        br in 120_000L..179_999L -> 128L
        else -> probeStreamKbps(url, durMs).takeIf { it > 0L } ?: 128L
    }
    PlaybackResult(
        url = url,
        actualQuality = qualityOfKbps(kbps),
        bitrateKbps = kbps.toInt(),
        fileSizeByte = size,
        isFreePart = false,
        resolvedHash = "ne_$id",
        sourceLabel = "网易云"
    )
}

/** 酷我：搜索同曲 → antiserver 取 320k mp3 直链（失败退 128k）。 */
private suspend fun kuwoCandidate(song: Song, keyword: String): PlaybackResult? = withContext(Dispatchers.IO) {
    val searchRaw = extGet(
        "http://search.kuwo.cn/r.s?all=${enc(keyword)}&ft=music&itemset=web_2013&client=kt&pn=0&rn=10&rformat=json&encoding=utf8"
    ) ?: return@withContext null
    val list = runCatching {
        lenientGson.fromJson(searchRaw.replace('\'', '"'), JsonObject::class.java)?.arr("abslist")
    }.getOrNull() ?: return@withContext null

    val picked = list.firstOrNull { el ->
        val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: return@firstOrNull false
        val durSec = (o.text("DURATION") ?: o.number("DURATION")?.toString() ?: "0").toLongOrNull() ?: 0L
        isSameTrack(
            song = song,
            candTitle = o.text("SONGNAME") ?: o.text("NAME").orEmpty(),
            candArtist = o.text("ARTIST").orEmpty(),
            candDurationMs = durSec * 1000L
        )
    }?.asJsonObject ?: return@withContext null

    val rid = picked.text("MUSICRID")?.takeIf { it.isNotBlank() }
        ?: picked.text("DC_TARGETID")?.takeIf { it.isNotBlank() }?.let { "MUSIC_$it" }
        ?: return@withContext null

    for (tier in listOf("320kmp3" to 320L, "128kmp3" to 128L)) {
        val rawUrl = extGet(
            "https://antiserver.kuwo.cn/anti.s?type=convert_url&br=${tier.first}&format=mp3&response=url&rid=$rid"
        )?.trim().orEmpty()
        if (!rawUrl.startsWith("http")) continue
        val durMs = song.durationMs.takeIf { it > 0L }
            ?: ((picked.text("DURATION")?.toLongOrNull() ?: 0L) * 1000L)
        val probed = probeStreamKbps(rawUrl, durMs)
        val kbps = when {
            probed in 100L..600L -> probed
            else -> tier.second
        }
        return@withContext PlaybackResult(
            url = rawUrl,
            actualQuality = qualityOfKbps(kbps),
            bitrateKbps = kbps.toInt(),
            fileSizeByte = 0L,
            isFreePart = false,
            resolvedHash = "kw_${rid.removePrefix("MUSIC_")}",
            sourceLabel = "酷我"
        )
    }
    null
}


private const val VKEYS_MUSIC_BASE = "https://api.vkeys.cn/v2/music"

/**
 * 大牌音源优先级：数字越小越靠前。酷狗是本家（有 Hi-Res / 蝰蛇母带），
 * 其后按「大牌 + 最高标称音质」排：QQ 音乐（臻品母带/SQ） → 网易云（320k 实测） → 酷我（320k 实测）。
 */
internal fun externalSourceRank(source: String): Int = when (source) {
    "酷狗" -> 0
    "QQ音乐" -> 1
    "网易云" -> 2
    "酷我" -> 3
    else -> 9
}

/** "4分59秒" → 毫秒 */
private fun parseIntervalMs(raw: String): Long {
    val min = Regex("(\\d+)分").find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
    val sec = Regex("(\\d+)秒").find(raw)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
    if (min == 0L && sec == 0L) return 0L
    return (min * 60 + sec) * 1000L
}

/**
 * QQ 音乐：走公开聚合通道搜索（可返回臻品母带/SQ 标称音质）。
 * 该通道只提供曲目信息不提供直链，播放时用「同曲匹配」回落网易云 / 酷我取真实音源，
 * 所以这里只负责搜索与来源标识。
 */
private fun searchTencentSongs(keyword: String, limit: Int): List<Song> {
    val raw = extGet("$VKEYS_MUSIC_BASE/tencent?word=${enc(keyword)}&num=$limit") ?: return emptyList()
    val data = runCatching {
        lenientGson.fromJson(raw, JsonObject::class.java)?.arr("data")
    }.getOrNull() ?: return emptyList()
    val out = ArrayList<Song>(data.size())
    for (el in data) {
        val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
        val id = o.number("id")?.toLong() ?: continue
        val title = o.text("song").orEmpty()
        if (title.isBlank()) continue
        val singer = o.text("singer").orEmpty().ifBlank { "未知歌手" }
        out.add(
            Song(
                id = "tx_$id",
                title = title,
                artist = singer,
                album = o.text("album").orEmpty(),
                coverUrl = o.text("cover").orEmpty(),
                durationMs = parseIntervalMs(o.text("interval").orEmpty()),
                quality = "",
                isVip = o.text("pay").orEmpty().contains("付费"),
                externalSource = "QQ音乐"
            )
        )
    }
    return out
}

/**
 * 跨平台搜索：把网易云 / 酷我里能搜到的同名同歌手的歌也拉出来，带上来源标识一起展示。
 * 只做展示与试听，不写入酷狗曲库；播放时由 [resolveExternalSourcePlayback] 择优取直链。
 */
internal suspend fun searchExternalSongs(keyword: String, limitPerSource: Int = 10): List<Song> =
    withContext(Dispatchers.IO) {
        val kw = keyword.trim()
        if (kw.isBlank()) return@withContext emptyList()
        val out = ArrayList<Song>(limitPerSource * 4)
        suspendRunCatching { searchTencentSongs(kw, limitPerSource) }.getOrNull()?.let(out::addAll)
        suspendRunCatching { searchNeteaseSongs(kw, limitPerSource) }.getOrNull()?.let(out::addAll)
        suspendRunCatching { searchKuwoSongs(kw, limitPerSource) }.getOrNull()?.let(out::addAll)
        out.distinctBy { it.id }.sortedBy { externalSourceRank(it.externalSource) }
    }

private fun searchNeteaseSongs(keyword: String, limit: Int): List<Song> {
    val raw = extGet(
        "https://music.163.com/api/search/get?s=${enc(keyword)}&type=1&limit=$limit&offset=0",
        referer = "https://music.163.com/"
    ) ?: return emptyList()
    val songs = runCatching {
        lenientGson.fromJson(raw, JsonObject::class.java)?.obj("result")?.arr("songs")
    }.getOrNull() ?: return emptyList()
    val out = ArrayList<Song>(songs.size())
    for (el in songs) {
        val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
        val id = o.number("id")?.toLong() ?: continue
        val title = o.text("name").orEmpty()
        if (title.isBlank()) continue
        val artist = o.arr("artists")?.joinToString("/") { a ->
            a.takeIf { it.isJsonObject }?.asJsonObject?.text("name").orEmpty()
        }.orEmpty().ifBlank { "未知歌手" }
        val albumObj = o.obj("album")
        out.add(
            Song(
                id = "ne_$id",
                title = title,
                artist = artist,
                album = albumObj?.text("name").orEmpty(),
                coverUrl = albumObj?.text("picUrl").orEmpty(),
                durationMs = (o.number("duration") ?: 0).toLong(),
                quality = "",
                externalSource = "网易云"
            )
        )
    }
    return out
}

private fun searchKuwoSongs(keyword: String, limit: Int): List<Song> {
    val raw = extGet(
        "http://search.kuwo.cn/r.s?all=${enc(keyword)}&ft=music&itemset=web_2013&client=kt&pn=0&rn=$limit&rformat=json&encoding=utf8"
    ) ?: return emptyList()
    val list = runCatching {
        lenientGson.fromJson(raw.replace('\'', '"'), JsonObject::class.java)?.arr("abslist")
    }.getOrNull() ?: return emptyList()
    val out = ArrayList<Song>(list.size())
    for (el in list) {
        val o = el.takeIf { it.isJsonObject }?.asJsonObject ?: continue
        val title = o.text("SONGNAME") ?: o.text("NAME").orEmpty()
        if (title.isBlank()) continue
        val rid = o.text("MUSICRID")?.takeIf { it.isNotBlank() }
            ?: o.text("DC_TARGETID")?.takeIf { it.isNotBlank() }?.let { "MUSIC_$it" }
            ?: continue
        val durSec = (o.text("DURATION") ?: o.number("DURATION")?.toString() ?: "0").toLongOrNull() ?: 0L
        out.add(
            Song(
                id = "kw_${rid.removePrefix("MUSIC_")}",
                title = title.replace("&nbsp;", " ").trim(),
                artist = o.text("ARTIST").orEmpty().ifBlank { "未知歌手" },
                album = o.text("ALBUM").orEmpty(),
                coverUrl = "",
                durationMs = durSec * 1000L,
                quality = "",
                externalSource = "酷我"
            )
        )
    }
    return out
}

/**
 * 聚合两个跨平台源，返回实际码率最高的那个；都没有同曲命中则返回 null。
 */
internal suspend fun MusicApiRepository.resolveExternalSourcePlayback(song: Song): PlaybackResult? {
    if (song.isLocalSong) return null
    if (song.title.isBlank() || song.title == "未知歌曲") return null
    val keyword = listOf(song.title.trim(), song.artist.trim())
        .filter { it.isNotBlank() && it != "未知歌手" && it != "群星" }
        .joinToString(" ")
    if (keyword.isBlank()) return null

    val candidates = mutableListOf<PlaybackResult>()
    suspendRunCatching { neteaseCandidate(song, keyword) }.getOrNull()?.let(candidates::add)
    suspendRunCatching { kuwoCandidate(song, keyword) }.getOrNull()?.let(candidates::add)
    return candidates.maxByOrNull { it.bitrateKbps }
}
