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
import kotlinx.coroutines.launch

sealed interface Route {
    data object Home : Route
    data class Search(val initial: String = "") : Route
    data class Results(val feed: Feed) : Route
    data class Viewer(val feed: Feed, val start: Int) : Route
    data object Settings : Route
    data class SettingsSection(val section: Section) : Route
    data object Login : Route
}

class Navigator {
    val stack = mutableStateListOf<Route>(Route.Home)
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

/** A list of posts for one search, loaded page by page as you scroll. */
class Feed(val tags: String, val title: String = tags.ifBlank { "Latest" }) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val api get() = EnjoyerApp.app.api

    val posts = mutableStateListOf<Post>()
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var ended by mutableStateOf(false)
        private set
    private var next: String? = null
    private var job: Job? = null

    fun loadMore() {
        if (loading || ended) return
        loading = true
        error = null
        job = scope.launch {
            try {
                val page = api.posts(tags, next)
                val known = posts.mapTo(HashSet()) { it.id }
                posts.addAll(page.data.filter { it.id !in known })
                next = page.meta.next
                if (next == null || page.data.isEmpty()) ended = true
            } catch (e: Exception) {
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
        next = null
        ended = false
        error = null
        loadMore()
    }

    fun replace(post: Post) {
        val i = posts.indexOfFirst { it.id == post.id }
        if (i >= 0) posts[i] = post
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
