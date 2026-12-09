package io.github.ishadowx27.enjoyersan.data

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class ApiException(message: String) : IOException(message)

/** Talks to Sankaku's API (the same one sankaku.app uses). */
class SankakuApi(private val http: OkHttpClient, private val session: Session) {

    val json = Json {
        ignoreUnknownKeys = true
        // Sankaku sends some ids as numbers and others as text; accept both.
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private fun url(path: String, params: Map<String, String?> = emptyMap()): HttpUrl {
        val b = (ROOT + path).toHttpUrl().newBuilder()
        b.addQueryParameter("lang", "en")
        params.forEach { (k, v) -> if (v != null) b.addQueryParameter(k, v) }
        return b.build()
    }

    private fun request(url: HttpUrl, auth: Boolean = true): Request.Builder {
        val b = Request.Builder().url(url)
            .header("Accept", "application/vnd.sankaku.api+json;v=2")
            .header("Origin", SITE)
            .header("Referer", "$SITE/")
        if (auth) session.token?.let { b.header("Authorization", "Bearer $it") }
        return b
    }

    /** Sends a request; if the login expired, logs in again once and retries. */
    /** At most a few requests at once, so pages with many rows (Space) don't get refused. */
    private val gate = kotlinx.coroutines.sync.Semaphore(4)

    private suspend fun call(build: () -> Request): JsonElement = gate.withPermit { callNow(build) }

    private suspend fun callNow(build: () -> Request): JsonElement = withContext(Dispatchers.IO) {
        var retried = false
        var busyRetries = 0
        while (true) {
            val response = http.newCall(build()).execute()
            val body = response.use { it.body?.string().orEmpty() }
            val code = response.code
            val parsed = runCatching { json.parseToJsonElement(body) }.getOrNull()
            val errorCode = (parsed as? JsonObject)?.get("code")?.jsonPrimitive?.contentOrNull
            val failed = code >= 400 || (parsed as? JsonObject)?.get("success")?.jsonPrimitive?.contentOrNull == "false"
            val authProblem = code == 401 || errorCode?.let {
                it.endsWith("unauthorized") || it.endsWith("invalid-token") || it.endsWith("invalid_token")
            } == true
            if (failed && authProblem && !retried && relogin()) {
                retried = true
                continue
            }
            if (code == 429 && busyRetries < 3) {
                // Sankaku asks us to slow down: wait a moment and try again.
                busyRetries++
                kotlinx.coroutines.delay(1500L * busyRetries)
                continue
            }
            if (code == 429) throw ApiException("Sankaku says: too many requests. Wait a little and try again.")
            if (failed || parsed == null) {
                val reason = errorCode?.substringAfterLast("__")?.replace('-', ' ')?.replace('_', ' ')
                throw ApiException(reason ?: "Sankaku error $code")
            }
            return@withContext parsed
        }
        @Suppress("UNREACHABLE_CODE")
        error("unreachable")
    }

    private suspend fun relogin(): Boolean {
        val login = session.login ?: return false
        val password = session.password ?: return false
        return runCatching { login(login, password) }.isSuccess
    }

    /** Logs in and returns the account's user name. */
    suspend fun login(login: String, password: String): String = withContext(Dispatchers.IO) {
        val payload = buildJsonObject {
            put("login", login)
            put("password", password)
        }.toString()
        val req = request(url("/auth/token"), auth = false)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        val response = http.newCall(req).execute()
        val body = response.use { it.body?.string().orEmpty() }
        val obj = runCatching { json.parseToJsonElement(body).jsonObject }.getOrNull()
            ?: throw ApiException("Login failed (${response.code})")
        val token = obj["access_token"]?.jsonPrimitive?.contentOrNull
        if (token == null || obj["success"]?.jsonPrimitive?.contentOrNull == "false") {
            val err = obj["error"]?.jsonPrimitive?.contentOrNull ?: obj["code"]?.jsonPrimitive?.contentOrNull
            throw ApiException(err ?: "Wrong login or password")
        }
        val user = (obj["current_user"] as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull ?: login
        session.save(login, password, user, token)
        user
    }

    /** One page of posts for a tag search. [next] is the cursor from the previous page. */
    suspend fun posts(tags: String, next: String?, limit: Int = 40): PostPage {
        val el = call {
            request(url("/v2/posts/keyset", mapOf("tags" to tags.trim().ifBlank { null }, "limit" to "$limit", "next" to next))).build()
        }
        // Read posts one by one so a single odd post can't break the whole page.
        val obj = el as? JsonObject ?: throw ApiException("Unexpected answer from Sankaku")
        val meta = obj["meta"]?.let { runCatching { json.decodeFromJsonElement(PostPageMeta.serializer(), it) }.getOrNull() }
            ?: PostPageMeta()
        val data = (obj["data"] as? JsonArray).orEmpty().mapNotNull { decodePost(it) }
        return PostPage(meta, data)
    }

    suspend fun post(id: String): Post? {
        val el = call {
            request(url("/v2/posts", mapOf("tags" to "id_range:$id", "limit" to "1", "page" to "1"))).build()
        }
        val arr = (el as? JsonArray) ?: (el as? JsonObject)?.get("data")?.jsonArray ?: return null
        return arr.firstOrNull()?.let { decodePost(it) }
    }

    /** Reads one post; null if it can't be read. */
    fun decodePost(el: JsonElement): Post? = runCatching {
        val post = json.decodeFromJsonElement(Post.serializer(), el)
        val created = ((el as? JsonObject)?.get("created_at") as? JsonObject)?.get("s")?.jsonPrimitive?.contentOrNull?.toLongOrNull()
        if (created != null) post.copy(uploaded = created) else post
    }.getOrNull()

    /** Translation notes drawn on a post's picture. */
    suspend fun notes(postId: String): List<Note> {
        val el = call { request(url("/posts/$postId/notes")).build() }
        val arr = (el as? JsonArray) ?: (el as? JsonObject)?.get("data") as? JsonArray ?: return emptyList()
        fun JsonObject.num(k: String) = this[k]?.jsonPrimitive?.contentOrNull?.toFloatOrNull()
        return arr.mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            if (o["is_active"]?.jsonPrimitive?.contentOrNull == "false") return@mapNotNull null
            val body = o["body"]?.jsonPrimitive?.contentOrNull?.let(::stripHtml)?.trim().orEmpty()
            val x = o.num("x") ?: return@mapNotNull null
            val y = o.num("y") ?: return@mapNotNull null
            val w = o.num("width") ?: return@mapNotNull null
            val h = o.num("height") ?: return@mapNotNull null
            if (body.isEmpty()) null else Note(x, y, w, h, body)
        }
    }

    private fun stripHtml(s: String) = s
        .replace(Regex("(?i)<br\\s*/?>"), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'")

    /** All tags of a post (post lists only carry a few of them with details). */
    suspend fun tags(postId: String): List<Tag> {
        val out = mutableListOf<Tag>()
        var page = 1
        while (page <= 10) {
            val el = call { request(url("/posts/$postId/tags", mapOf("page" to "$page", "limit" to "100"))).build() }
            val arr = (el as? JsonObject)?.get("data")?.jsonArray ?: (el as? JsonArray) ?: break
            if (arr.isEmpty()) break
            arr.mapNotNullTo(out) { runCatching { json.decodeFromJsonElement(Tag.serializer(), it) }.getOrNull() }
            if (arr.size < 80) break
            page++
        }
        return out
    }

    /** Tag suggestions while typing. */
    suspend fun suggest(text: String): List<Tag> {
        if (text.isBlank()) return emptyList()
        val el = call {
            request(url("/tags/autosuggestCreating", mapOf("tag" to text.trim(), "target" to "post", "show_meta" to "1"))).build()
        }
        val arr = (el as? JsonArray) ?: return emptyList()
        return arr.mapNotNull { runCatching { json.decodeFromJsonElement(Tag.serializer(), it) }.getOrNull() }
    }

    private val countCache = HashMap<String, Int>()

    /** How many posts a tag has (used to pick the rarest tag of a search); null if unknown. */
    suspend fun tagCount(name: String): Int? {
        countCache[name]?.let { return it }
        val hit = runCatching { suggest(name) }.getOrNull()?.firstOrNull { it.tagName == name } ?: return null
        val n = hit.postCount.takeIf { it > 0 } ?: hit.count
        countCache[name] = n
        return n
    }

    /** Adds or removes a favorite on your Sankaku account. */
    suspend fun setFavorite(postId: String, favorite: Boolean) {
        call {
            val b = request(url("/posts/$postId/favorite"))
            if (favorite) b.post(ByteArray(0).toRequestBody(null)) else b.delete()
            b.build()
        }
    }

    /** Gives a post 1–5 stars on your Sankaku account. */
    suspend fun vote(postId: String, score: Int) {
        val body = buildJsonObject { put("score", score) }.toString()
        call {
            request(url("/posts/$postId/vote"))
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()
        }
    }

    /** Your Sankaku blacklist (each entry may hold several tags). */
    suspend fun blacklist(): List<String> {
        val out = mutableListOf<String>()
        var page = 1
        while (page < 20) {
            val el = call {
                request(url("/users/blacklist", mapOf("entity" to "tags", "page" to "$page", "limit" to "100"))).build()
            }
            val list = (el as? JsonObject)?.get("list")?.jsonArray ?: break
            list.forEach { item ->
                val tags = (item as? JsonObject)?.get("tags")?.jsonArray
                    ?.mapNotNull { (it as? JsonObject)?.get("tagName")?.jsonPrimitive?.contentOrNull ?: runCatching { it.jsonPrimitive.content }.getOrNull() }
                if (!tags.isNullOrEmpty()) out += tags.joinToString(" ")
            }
            if (list.size < 100) break
            page++
        }
        return out
    }

    companion object {
        const val ROOT = "https://sankakuapi.com"
        const val SITE = "https://sankaku.app"
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    }
}
