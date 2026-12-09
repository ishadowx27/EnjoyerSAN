package io.github.ishadowx27.enjoyersan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

sealed interface Route {
    data object Main : Route
    data class Search(val initial: String = "") : Route
    data class Results(val feed: Feed) : Route
    data class Detail(val feed: Feed, val start: Int) : Route
    data class Viewer(val feed: Feed, val start: Int) : Route
    data object Profile : Route
    data object History : Route
    data object Settings : Route
    data class SettingsSection(val section: Section) : Route
    data object Login : Route
}

class Navigator {
    val stack = mutableStateListOf<Route>(Route.Main)
    val current: Route get() = stack.last()

    fun push(route: Route) {
        stack.add(route)
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun home() {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun search(tags: String) = push(Route.Results(Feed(tags.trim())))
}

val LocalNav = staticCompositionLocalOf<Navigator> { error("no navigator") }

/** A list of posts, loaded page by page as you scroll. */
open class Feed(val tags: String, val title: String = tags.ifBlank { "Latest" }) {
    protected val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    protected val api get() = EnjoyerApp.app.api

    val posts = mutableStateListOf<Post>()
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var ended by mutableStateOf(false)
        protected set
    private var next: String? = null
    private var job: Job? = null

    /** Fetches the next page; sets [ended] when there's no more. */
    protected open suspend fun fetchNext(): List<Post> {
        val page = api.posts(tags, next)
        next = page.meta.next
        if (next == null || page.data.isEmpty()) ended = true
        return page.data
    }

    protected open fun reset() {
        next = null
    }

    fun loadMore() {
        if (loading || ended) return
        loading = true
        error = null
        job = scope.launch {
            try {
                val fresh = fetchNext()
                val known = posts.mapTo(HashSet()) { it.id }
                posts.addAll(fresh.filter { it.id !in known })
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                error = e.message ?: "Couldn't load"
            } finally {
                loading = false
            }
        }
    }

    fun refresh() {
        job?.cancel()
        loading = false
        posts.clear()
        reset()
        ended = false
        error = null
        loadMore()
    }

    fun replace(post: Post) {
        val i = posts.indexOfFirst { it.id == post.id }
        if (i >= 0) posts[i] = post
    }
}

/**
 * Home: posts from the tags you like most (your starred tags, then the artists, series and
 * characters you open and favorite most), mixed together. Shows Popular until it knows your taste.
 */
class ForYouFeed : Feed("", "Home") {
    private var cursors = mutableMapOf<String, String?>()
    private var finished = mutableSetOf<String>()
    private var tagsInUse: List<String> = emptyList()
    private var fallback: String? = null
    private var fallbackStarted = false

    override fun reset() {
        cursors = mutableMapOf()
        finished = mutableSetOf()
        tagsInUse = emptyList()
        fallback = null
        fallbackStarted = false
    }

    override suspend fun fetchNext(): List<Post> {
        val app = EnjoyerApp.app
        if (tagsInUse.isEmpty()) {
            tagsInUse = app.library.topTags(app.prefs.favoriteTags.value, app.prefs.blockedTags.value, 6)
        }
        val active = tagsInUse.filter { it !in finished }
        if (active.isEmpty()) {
            // Nothing learned yet (or every tag ran out): show what's popular.
            if (fallbackStarted && fallback == null) {
                ended = true
                return emptyList()
            }
            val page = api.posts("order:popularity", fallback, 30)
            fallbackStarted = true
            fallback = page.meta.next
            return page.data
        }
        val pages = coroutineScope {
            active.map { tag ->
                async { runCatching { api.posts(tag, cursors[tag], 12) }.getOrNull()?.let { tag to it } }
            }.awaitAll().filterNotNull()
        }
        if (pages.isEmpty()) throw java.io.IOException("Couldn't load")
        pages.forEach { (tag, page) ->
            cursors[tag] = page.meta.next
            if (page.meta.next == null || page.data.isEmpty()) finished += tag
        }
        // Take turns between tags so no single tag floods the page.
        val lists = pages.map { it.second.data }
        val mixed = mutableListOf<Post>()
        val longest = lists.maxOfOrNull { it.size } ?: 0
        for (i in 0 until longest) lists.forEach { l -> l.getOrNull(i)?.let(mixed::add) }
        return mixed
    }
}

/** Recently viewed posts (kept on the phone), shown like any other list. */
class HistoryFeed : Feed("", "Recently viewed") {
    override suspend fun fetchNext(): List<Post> {
        ended = true
        return EnjoyerApp.app.library.history.value
    }
}

/** The posts of a feed that your filters allow, updated when settings change. */
@Composable
fun Feed.shown(): List<Post> {
    val prefs = EnjoyerApp.app.prefs
    val filters = EnjoyerApp.app.filters
    val blocked by prefs.blockedTags.flow.collectAsState()
    val s by prefs.showSafe.flow.collectAsState()
    val q by prefs.showQuestionable.flow.collectAsState()
    val e by prefs.showExplicit.flow.collectAsState()
    return remember(this, blocked, s, q, e) { derivedStateOf { posts.filter(filters::visible) } }.value
}
