package com.concept.music.data.remote

import android.content.Context
import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 一条远程公告：内容全部来自仓库里的 config/notice.json，
 * 改仓库那个 JSON 并 push，客户端下次启动就能看到，不需要重新发版。
 */
data class AppNoticeItem(
    val id: String,
    val title: String,
    val body: String,
    val level: String = "info",
    val actionText: String = "",
    val actionUrl: String = "",
    val groupQq: String = "",
    val groupText: String = ""
)

/**
 * 远程公告仓库：三通道（GitHub Raw / jsDelivr / ghfast 镜像）顺序兜底，
 * 成功内容写本地缓存，6 小时内不重复请求；已读公告按 id 记录，不再重复弹。
 */
object AppNoticeRepository {
    private const val REPO_OWNER = "b7106133"
    private const val REPO_NAME = "BreezeMusic-Plus-Android"
    private const val RAW_PATH = "https://raw.githubusercontent.com/$REPO_OWNER/$REPO_NAME/main/config/notice.json"

    private val channels = listOf(
        RAW_PATH,
        "https://gcore.jsdelivr.net/gh/$REPO_OWNER/$REPO_NAME@main/config/notice.json",
        "https://ghfast.top/$RAW_PATH"
    )

    private const val FALLBACK_GROUP_QQ = "722873920"

    private const val PREFS = "concept_notice_prefs"
    private const val KEY_READ_IDS = "read_ids"
    private const val KEY_LAST_FETCH = "last_fetch_ms"
    private const val KEY_CACHE = "cache_json"
    private const val MIN_FETCH_INTERVAL_MS = 6 * 60 * 60 * 1000L

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    /** 内置兜底公告：远程通道全挂时也能弹，保证「加 QQ 群 722873920」入口一定在 */
    private val builtIn = AppNoticeItem(
        id = "builtin-welcome-wechat-group",
        title = "欢迎使用酷狗音乐增强版",
        body = "问题反馈、定制需求、想加功能，直接加作者微信 T2Y3474，或者进 QQ 群 722873920 一起聊。\n设置 → 关于与反馈 → 关于，点「作者微信」即可复制号码。",
        groupQq = FALLBACK_GROUP_QQ,
        groupText = "加入 QQ 群 $FALLBACK_GROUP_QQ"
    )

    /** 待弹的未读公告 */
    private val _current = MutableStateFlow<AppNoticeItem?>(null)
    val current: StateFlow<AppNoticeItem?> = _current.asStateFlow()

    /** 最新一条公告（不论是否已读），供「关于」页回看 */
    private val _latest = MutableStateFlow<AppNoticeItem?>(null)
    val latest: StateFlow<AppNoticeItem?> = _latest.asStateFlow()

    /** 进「我的」页调用：命中缓存则立刻可用，超过 6 小时才真正走网络 */
    fun ensureLoaded(context: Context) = refresh(context, force = false)

    fun refresh(context: Context, force: Boolean = true) {
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (_latest.value == null) publishBuiltIn(sp)
        val cached = sp.getString(KEY_CACHE, null)
        if (!force) {
            cached?.let { publish(appCtx, sp, it) }
            if (System.currentTimeMillis() - sp.getLong(KEY_LAST_FETCH, 0L) < MIN_FETCH_INTERVAL_MS) return
        }
        scope.launch {
            val text = fetchFirstOk() ?: return@launch
            sp.edit()
                .putString(KEY_CACHE, text)
                .putLong(KEY_LAST_FETCH, System.currentTimeMillis())
                .apply()
            publish(appCtx, sp, text)
        }
    }

    fun markRead(context: Context, id: String) {
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ids = sp.getStringSet(KEY_READ_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        ids.add(id)
        sp.edit().putStringSet(KEY_READ_IDS, ids).apply()
        if (_current.value?.id == id) _current.value = null
    }

    /** 「关于」页手动回看最新公告：有缓存立刻弹，没有就拉一次再弹 */
    fun openLatest(context: Context) {
        val appCtx = context.applicationContext
        val sp = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (_latest.value == null) {
            sp.getString(KEY_CACHE, null)?.let { publish(appCtx, sp, it) }
        }
        _latest.value?.let {
            _current.value = it
            return
        }
        scope.launch {
            val text = fetchFirstOk() ?: return@launch
            sp.edit()
                .putString(KEY_CACHE, text)
                .putLong(KEY_LAST_FETCH, System.currentTimeMillis())
                .apply()
            publish(appCtx, sp, text)
            _latest.value?.let { _current.value = it }
        }
    }

    fun showLatestAgain() {
        _latest.value?.let { _current.value = it }
    }

    fun dismissDialog() {
        _current.value = null
    }

    private fun publishBuiltIn(sp: android.content.SharedPreferences) {
        _latest.value = builtIn
        val readIds = sp.getStringSet(KEY_READ_IDS, emptySet()) ?: emptySet()
        if (builtIn.id !in readIds && _current.value == null) _current.value = builtIn
    }

    private suspend fun fetchFirstOk(): String? {
        for (url in channels) {
            val body = withTimeoutOrNull(12_000) {
                runCatching {
                    val request = Request.Builder()
                        .url(url)
                        .header("Cache-Control", "no-cache")
                        .build()
                    client.newCall(request).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.string() else null
                    }
                }.getOrNull()
            }
            if (!body.isNullOrBlank() && body.trimStart().startsWith("{")) return body
        }
        return null
    }

    private fun publish(context: Context, sp: android.content.SharedPreferences, json: String) {
        val item = runCatching {
            val root = JsonParser.parseString(json).asJsonObject
            val items = root.getAsJsonArray("items") ?: return
            items.firstOrNull()?.asJsonObject?.let { obj ->
                AppNoticeItem(
                    id = obj.get("id")?.asString.orEmpty().ifBlank { obj.toString().hashCode().toString() },
                    title = obj.get("title")?.asString.orEmpty(),
                    body = obj.get("body")?.asString.orEmpty(),
                    level = obj.get("level")?.asString.orEmpty().ifBlank { "info" },
                    actionText = obj.get("actionText")?.asString.orEmpty(),
                    actionUrl = obj.get("actionUrl")?.asString.orEmpty(),
                    groupQq = obj.get("groupQq")?.asString.orEmpty(),
                    groupText = obj.get("groupText")?.asString.orEmpty()
                )
            }
        }.getOrNull() ?: return
        if (item.title.isBlank() && item.body.isBlank()) return
        _latest.value = item
        val readIds = sp.getStringSet(KEY_READ_IDS, emptySet()) ?: emptySet()
        val cur = _current.value
        if (item.id !in readIds && (cur == null || cur.id == builtIn.id)) {
            _current.value = item
        }
    }
}
