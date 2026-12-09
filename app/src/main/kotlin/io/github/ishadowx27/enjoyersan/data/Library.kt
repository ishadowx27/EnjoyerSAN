package io.github.ishadowx27.enjoyersan.data

import android.content.Context
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * What you looked at and liked, kept on the phone:
 * recently viewed posts, and how often tags show up in what you open and favorite
 * (used by Home to lean toward what you like and by Space for its rows).
 */
class Library(context: Context) {
    private val dir = File(context.filesDir, "library").apply { mkdirs() }
    private val historyFile = File(dir, "history.json")
    private val tagsFile = File(dir, "tag_weights.json")
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }

    private val _history = MutableStateFlow(load(historyFile, ListSerializer(Post.serializer())) ?: emptyList())
    val history: StateFlow<List<Post>> = _history.asStateFlow()

    private val _weights = MutableStateFlow(load(tagsFile, MapSerializer(String.serializer(), TagWeight.serializer())) ?: emptyMap())
    val weights: StateFlow<Map<String, TagWeight>> = _weights.asStateFlow()

    @Serializable
    data class TagWeight(val type: Int = 0, val score: Float = 0f)

    private fun <T> load(file: File, serializer: kotlinx.serialization.KSerializer<T>): T? =
        runCatching { if (file.exists()) json.decodeFromString(serializer, file.readText()) else null }.getOrNull()

    private fun <T> save(file: File, serializer: kotlinx.serialization.KSerializer<T>, value: T) {
        io.launch {
            runCatching {
                val tmp = File(file.path + ".tmp")
                tmp.writeText(json.encodeToString(serializer, value))
                tmp.renameTo(file)
            }
        }
    }

    /** Remembers that you opened a post. */
    fun viewed(post: Post) {
        if (!Filters.youthGuard(post)) return
        val list = listOf(post) + _history.value.filter { it.id != post.id }
        _history.value = list.take(MAX_HISTORY)
        save(historyFile, ListSerializer(Post.serializer()), _history.value)
        addWeights(post, 1f)
    }

    /** Puts a fresher copy (new picture links) of a post into history. */
    fun refresh(post: Post) {
        if (_history.value.none { it.id == post.id }) return
        _history.value = _history.value.map { if (it.id == post.id) post else it }
        save(historyFile, ListSerializer(Post.serializer()), _history.value)
    }

    fun clearHistory() {
        _history.value = emptyList()
        save(historyFile, ListSerializer(Post.serializer()), emptyList())
    }

    fun favorited(post: Post) = addWeights(post, 4f)

    private val learnedFile = File(dir, "likes_learned")

    /**
     * Learns your interests from the posts you liked on Sankaku (your newest 120 likes),
     * at most once a day, so Home knows your taste even on a new phone.
     */
    suspend fun learnFromLikes() {
        val app = EnjoyerApp.app
        val user = app.session.user.value ?: return
        val last = runCatching { learnedFile.readText().trim().toLong() }.getOrDefault(0L)
        if (System.currentTimeMillis() - last < 24 * 3600 * 1000L && _weights.value.isNotEmpty()) return
        var next: String? = null
        val liked = mutableListOf<Post>()
        for (i in 0 until 3) {
            val page = runCatching { app.api.posts("fav:$user", next, 40) }.getOrNull() ?: break
            liked += page.data
            next = page.meta.next ?: break
        }
        if (liked.isEmpty()) return
        liked.forEach { addWeights(it, 2f) }
        runCatching { learnedFile.writeText(System.currentTimeMillis().toString()) }
    }

    /** Artist, copyright and character tags count most; a few general tags count a little. */
    private fun addWeights(post: Post, amount: Float) {
        val map = _weights.value.toMutableMap()
        // Old scores fade slowly so recent tastes win.
        if (map.size > 600) {
            map.entries.sortedBy { it.value.score }.take(map.size - 500).forEach { map.remove(it.key) }
        }
        post.tags.forEach { tag ->
            val factor = when (tag.type) {
                1 -> 1.5f
                3, 4 -> 1.2f
                0 -> 0.25f
                else -> 0f
            }
            if (factor > 0f && tag.tagName.isNotBlank() && tag.tagName !in boringTags) {
                val old = map[tag.tagName]
                map[tag.tagName] = TagWeight(tag.type, (old?.score ?: 0f) * 0.98f + amount * factor)
            }
        }
        _weights.value = map
        save(tagsFile, MapSerializer(String.serializer(), TagWeight.serializer()), map)
    }

    /** Tags you like most: tags you follow first, then the most-weighted ones. */
    fun topTags(followed: Set<String>, blocked: Set<String>, count: Int): List<String> {
        val ranked = _weights.value.entries
            .sortedByDescending { it.value.score * if (it.value.type == 0) 0.6f else 1f }
            .map { it.key }
        return (followed.sorted() + ranked).distinct().filter { it !in blocked }.take(count)
    }

    companion object {
        const val MAX_HISTORY = 500
        private val boringTags = setOf(
            "female", "male", "1girl", "1boy", "solo", "original", "high_resolution", "very_high_resolution",
            "tagme", "ai-created", "absurdres", "highres", "looking_at_viewer", "light_skin", "simple_background",
        )
    }
}
