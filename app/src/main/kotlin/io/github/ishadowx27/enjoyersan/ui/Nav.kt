package io.github.ishadowx27.enjoyersan.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Post
import io.github.ishadowx27.enjoyersan.data.Query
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

/**
 * A list of posts for a search, loaded page by page as you scroll.
 * The search runs mostly in the app (see [Query]): any number of terms.
 */
open class Feed(val tags: String, val title: String = tags.ifBlank { "Latest" }) {
    protected val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    protected val api get() = EnjoyerApp.app.api
    val query = Query(tags)

    val posts = mutableStateListOf<Post>()
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        protected set
    var ended by mutableStateOf(false)
        protected set
    /** Posts looked at so far, to show progress on rare searches. */
    var scanned by mutableStateOf(0)
        protected set
    private var next: String? = null
    private var anchor: String? = null
    private var anchorReady = false
    private var job: Job? = null

    /** Picks the one tag sent to Sankaku: the include with the fewest posts. */
    private suspend fun resolveAnchor() {
        if (anchorReady) return
        anchor = when {
            query.includes.isEmpty() && query.types.size == 1 && query.types.first() in setOf("video", "gif") ->
                "file_type:${query.types.first()}"
            query.includes.size <= 1 -> query.includes.firstOrNull()
            else -> coroutineScope {
                query.includes.map { t -> async { t to (api.tagCount(t) ?: Int.MAX_VALUE) } }.awaitAll()
            }.minByOrNull { it.second }?.first
        }
        anchorReady = true
    }

    /** Fetches the next posts; sets [ended] when there's no more. */
    protected open suspend fun fetchNext(): List<Post> {
        resolveAnchor()
        val server = query.serverTags(anchor)
        // Rare combinations may need many pages; look through up to 10 pages per step.
        repeat(10) {
            val page = api.posts(server, next, 40)
            next = page.meta.next
            scanned += page.data.size
            if (next == null || page.data.isEmpty()) ended = true
            val found = page.data.filter { query.matches(it, anchor) }
            if (found.isNotEmpty() || ended) return found
        }
        throw KeepSearching()
    }

    class KeepSearching : Exception("No matches in the last 400 posts")

    protected open fun reset() {
        next = null
        scanned = 0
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

    open fun refresh() {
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
 * Pages of 10 posts with Previous / Next, for Liked. Only the page you're on is loaded.
 * Sankaku pages by "where the last page ended", so earlier page starts are remembered.
 */
class PagedFeed(tags: String, title: String, private val pageSize: Int = 10) : Feed(tags, title) {
    /** cursors[i] is where page i starts (page 0 starts at the beginning). */
    private val cursors = mutableListOf<String?>(null)
    var page by mutableStateOf(0)
        private set
    var hasNext by mutableStateOf(true)
        private set
    var busy by mutableStateOf(false)
        private set
    var pageError by mutableStateOf<String?>(null)
        private set

    init {
        ended = true // The grid never asks for more; pages are changed with the buttons.
    }

    override suspend fun fetchNext(): List<Post> {
        ended = true
        return emptyList()
    }

    override fun refresh() {
        while (cursors.size > 1) cursors.removeAt(cursors.lastIndex)
        open(0)
    }

    fun open(target: Int) {
        if (busy || target < 0) return
        busy = true
        pageError = null
        scope.launch {
            try {
                // Walk forward to learn where the wanted page starts, if it isn't known yet.
                while (cursors.size <= target) {
                    val last = cursors.size - 1
                    val p = api.posts(tags, cursors[last], pageSize)
                    if (p.meta.next == null || p.data.isEmpty()) break
                    cursors += p.meta.next
                }
                val real = target.coerceAtMost(cursors.size - 1)
                val p = api.posts(tags, cursors[real], pageSize)
                if (cursors.size == real + 1 && p.meta.next != null && p.data.isNotEmpty()) cursors += p.meta.next
                hasNext = p.meta.next != null && p.data.isNotEmpty()
                posts.clear()
                posts.addAll(p.data)
                page = real
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                pageError = e.message ?: "Couldn't load"
            } finally {
                busy = false
            }
        }
    }

    fun reload() = open(page)
}

/**
 * Home: posts about your interests: the tags you follow, then the artists, series and characters
 * you like and open most (learned from your Sankaku likes too), mixed together.
 */
class ForYouFeed : Feed("", "Home") {
    private var cursors = mutableMapOf<String, String?>()
    private var finished = mutableSetOf<String>()
    private var tagsInUse: List<String> = emptyList()
    var noInterests by mutableStateOf(false)
        private set

    override fun reset() {
        cursors = mutableMapOf()
        finished = mutableSetOf()
        tagsInUse = emptyList()
        noInterests = false
    }

    override suspend fun fetchNext(): List<Post> {
        val app = EnjoyerApp.app
        if (tagsInUse.isEmpty()) {
            app.library.learnFromLikes()
            tagsInUse = app.library.topTags(app.prefs.followedTags.value, app.prefs.blockedTags.value, 8)
            if (tagsInUse.isEmpty()) {
                noInterests = true
                ended = true
                return emptyList()
            }
        }
        val active = tagsInUse.filter { it !in finished }
        if (active.isEmpty()) {
            ended = true
            return emptyList()
        }
        val pages = coroutineScope {
            active.map { tag ->
                async { runCatching { api.posts(tag, cursors[tag], 10) }.getOrNull()?.let { tag to it } }
            }.awaitAll().filterNotNull()
        }
        if (pages.isEmpty()) throw java.io.IOException("Couldn't load")
        pages.forEach { (tag, page) ->
            cursors[tag] = page.meta.next
            if (page.meta.next == null || page.data.isEmpty()) finished += tag
        }
        // Take turns between interests so no single one floods the page.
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

/**
 * Related posts for a post, like the site's "related" list: Sankaku's recommendations for that
 * post when it has them, otherwise more from the same artist, character or series.
 */
class RelatedFeed(private val post: Post, private val details: () -> List<io.github.ishadowx27.enjoyersan.data.Tag>) :
    Feed("", "Related posts") {
    private var server: String? = null
    private var cursor: String? = null

    override fun reset() {
        server = null
        cursor = null
    }

    override suspend fun fetchNext(): List<Post> {
        if (server == null) {
            val rec = runCatching { api.posts("recommended_for_post:${post.id}", null, 30) }.getOrNull()
            val recPosts = rec?.data.orEmpty().filter { it.id != post.id }
            if (recPosts.isNotEmpty()) {
                server = "recommended_for_post:${post.id}"
                cursor = rec?.meta?.next
                if (cursor == null) ended = true
                return recPosts
            }
            val tags = details().ifEmpty { post.tags }
            val pick = tags.firstOrNull { it.type == 1 } ?: tags.firstOrNull { it.type == 4 } ?: tags.firstOrNull { it.type == 3 }
            server = pick?.tagName ?: run {
                ended = true
                return emptyList()
            }
        }
        val page = api.posts(server!!, cursor, 30)
        cursor = page.meta.next
        if (cursor == null || page.data.isEmpty()) ended = true
        return page.data.filter { it.id != post.id }
    }
}

/** A post's parent (if it has one) followed by its children. */
class FamilyFeed(private val post: Post) : Feed("", "Parent and child posts") {
    private var cursor: String? = null
    private var started = false

    override fun reset() {
        cursor = null
        started = false
    }

    override suspend fun fetchNext(): List<Post> {
        val out = mutableListOf<Post>()
        if (!started) {
            started = true
            post.parentId?.let { id -> runCatching { api.post(id) }.getOrNull()?.let(out::add) }
        }
        if (post.hasChildren) {
            val page = api.posts("parent:${post.id}", cursor, 30)
            cursor = page.meta.next
            if (cursor == null || page.data.isEmpty()) ended = true
            out += page.data.filter { it.id != post.id }
        } else {
            ended = true
        }
        return out
    }
}
