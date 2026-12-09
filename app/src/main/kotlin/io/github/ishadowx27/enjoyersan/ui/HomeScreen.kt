package io.github.ishadowx27.enjoyersan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.GithubRelease

/** The bottom tabs, in EnjoyerPXV's order: Home first, Popular (the ranking) at the far right. */
enum class Tab(val title: String, val icon: ImageVector) {
    Home("Home", Icons.Filled.Home),
    Liked("Liked", Icons.Filled.Favorite),
    Latest("Latest", Icons.Filled.Schedule),
    Space("Space", Icons.Filled.Star),
    Popular("Popular", Icons.Filled.LocalFireDepartment),
}

/** The tabs keep their place while you open posts and come back. */
class HomeState {
    var tab by mutableStateOf(Tab.Home)
    val forYou = ForYouFeed()

    /** Latest: everything newest first, or one kind of post. */
    var latestKind by mutableStateOf(0)
    val latestKinds = listOf("All" to "", "Pictures" to "type:image", "Videos" to "type:video", "GIFs" to "type:gif")
    private val latestFeeds = HashMap<Int, Feed>()
    val latest: Feed get() = latestFeeds.getOrPut(latestKind) { Feed(latestKinds[latestKind].second, "Latest") }

    val popular = Feed("order:popularity", "Popular")
    private var likedFor: String? = null
    private var _liked: PagedFeed? = null

    fun liked(user: String): PagedFeed {
        if (likedFor != user || _liked == null) {
            likedFor = user
            _liked = PagedFeed("fav:$user", "Liked")
        }
        return _liked!!
    }

    /** Space rows, created once per tag and kept. */
    val spaceRows = HashMap<String, Feed>()
    var updateAvailable by mutableStateOf<GithubRelease?>(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(home: HomeState, onCheckUpdate: () -> Unit) {
    val nav = LocalNav.current
    val user by EnjoyerApp.app.session.user.collectAsState()

    // Back on another tab returns to Home first.
    BackHandler(enabled = home.tab != Tab.Home) { home.tab = Tab.Home }

    val feed: Feed? = when (home.tab) {
        Tab.Home -> home.forYou
        Tab.Liked -> user?.let { home.liked(it) }
        Tab.Latest -> home.latest
        Tab.Popular -> home.popular
        Tab.Space -> null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(home.tab.title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = { ProfileButton(user) },
                actions = {
                    if (home.updateAvailable != null) {
                        IconButton(onClick = onCheckUpdate) { Icon(Icons.Filled.SystemUpdate, "Update ready", tint = Accent) }
                    }
                    if (feed != null) {
                        IconButton(onClick = { feed.refresh() }) { Icon(Icons.Filled.Refresh, "Refresh") }
                        if (home.tab != Tab.Home) {
                            SaveAllButton(feed, if (home.tab == Tab.Liked && feed is PagedFeed) "Liked page ${feed.page + 1}" else home.tab.title)
                        }
                    } else {
                        IconButton(onClick = { home.spaceRows.values.forEach { it.refresh() } }) { Icon(Icons.Filled.Refresh, "Refresh") }
                    }
                    FilledTonalIconButton(onClick = { nav.push(Route.Search()) }, modifier = Modifier.padding(end = 4.dp)) {
                        Icon(Icons.Filled.Search, "Search")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = home.tab == t,
                        onClick = {
                            if (home.tab == t) feed?.refresh() else home.tab = t
                        },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.title) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            indicatorColor = Accent,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (home.tab) {
                Tab.Liked -> if (feed !is PagedFeed) LoginPrompt("Log in to your Sankaku account to see the posts you liked.") else LikedPages(feed)
                Tab.Space -> SpaceScreen(home)
                Tab.Home -> if (home.forYou.noInterests) NoInterests() else FeedGrid(home.forYou, header = { ForYouHeader() })
                Tab.Latest -> {
                    val f = home.latest
                    FeedGrid(f, header = { LatestKinds(home) })
                }
                Tab.Popular -> FeedGrid(home.popular)
            }
        }
    }
}

@Composable
private fun ProfileButton(user: String?) {
    val nav = LocalNav.current
    IconButton(onClick = { nav.push(Route.Profile) }) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(if (user != null) Accent else MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (user != null) {
                Text(user.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Filled.Person, "Profile", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun ForYouHeader() {
    val app = EnjoyerApp.app
    val followed by app.prefs.followedTags.flow.collectAsState()
    val blocked by app.prefs.blockedTags.flow.collectAsState()
    val weights by app.library.weights.collectAsState()
    val top = remember(followed, blocked, weights) { app.library.topTags(followed, blocked, 8) }
    Text(
        "Your interests: " + top.joinToString(" · ") { it.replace('_', ' ') },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    )
}

@Composable
fun LoginPrompt(text: String) {
    val nav = LocalNav.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 16.dp))
        Button(onClick = { nav.push(Route.Login) }) { Text("Log in") }
    }
}

/** Space: a row of posts for each tag (or search) you follow. Each row loads only when you scroll to it. */
@Composable
private fun SpaceScreen(home: HomeState) {
    val app = EnjoyerApp.app
    val nav = LocalNav.current
    val snack = LocalSnack.current
    val followed by app.prefs.followedTags.flow.collectAsState()
    val list = remember(followed) { followed.sorted() }

    if (list.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Star, null, tint = Accent, modifier = Modifier.size(40.dp))
            Text(
                "Space shows the tags you follow.\n\nSearch for a tag (or tap one on a post) and press Follow at the top of its page.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(list, key = { it }) { tag ->
            val feed = home.spaceRows.getOrPut(tag) { Feed(tag) }
            SpaceRow(tag.replace('_', ' '), onAll = { nav.push(Route.Results(feed)) }, onUnfollow = { toggleFollow(tag, snack) }) {
                RowOfPosts(feed)
            }
        }
    }
}

@Composable
private fun SpaceRow(title: String, onAll: () -> Unit, onUnfollow: () -> Unit, content: @Composable () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onAll).padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Options") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Unfollow") }, onClick = {
                        menu = false
                        onUnfollow()
                    })
                }
            }
            TextButton(onClick = onAll) {
                Text("See all")
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
            }
        }
        content()
    }
}

@Composable
fun RowOfPosts(feed: Feed) {
    val nav = LocalNav.current
    val shown = feed.shown()
    val state = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(feed) { if (feed.posts.isEmpty() && !feed.loading) feed.loadMore() }
    // Load more as you swipe toward the end of the row.
    LaunchedEffect(feed, state) {
        androidx.compose.runtime.snapshotFlow {
            (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= state.layoutInfo.totalItemsCount - 4
        }.collect { near -> if (near && feed.posts.isNotEmpty() && feed.error == null) feed.loadMore() }
    }
    val err = feed.error
    if (shown.isEmpty() && err != null) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = { feed.loadMore() }) { Text("Try again") }
        }
        return
    }
    if (shown.isEmpty() && feed.ended) {
        Text("No posts", color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
        return
    }
    LazyRow(state = state, contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (shown.isEmpty()) {
            items(4) {
                Box(Modifier.width(140.dp).height(190.dp).clip(RoundedCornerShape(14.dp)).shimmer())
            }
        }
        itemsIndexed(shown, key = { _, p -> p.id }) { i, post ->
            PostTile(
                post,
                feed,
                modifier = Modifier.height(190.dp).width((190 * post.aspect).coerceIn(110f, 280f).dp),
                fixedSize = true,
            ) { nav.push(Route.Detail(feed, i)) }
        }
    }
}

@Composable
private fun NoInterests() {
    val user by EnjoyerApp.app.session.user.collectAsState()
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Filled.Home, null, tint = Accent, modifier = Modifier.size(40.dp))
        Text(
            "Home shows posts about your interests.\n\nFollow tags, like posts" +
                (if (user == null) " (log in to use your Sankaku likes)" else "") +
                " or open posts you enjoy, then refresh.",
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun LatestKinds(home: HomeState) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
        home.latestKinds.forEachIndexed { i, (label, _) ->
            FilterChip(selected = home.latestKind == i, onClick = { home.latestKind = i }, label = { Text(label) })
        }
    }
}

/** Liked posts, 10 per page, with Previous / Next. Only the page you're on is loaded. */
@Composable
private fun LikedPages(feed: PagedFeed) {
    LaunchedEffect(feed) { if (feed.posts.isEmpty() && !feed.busy) feed.open(0) }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
            when {
                feed.pageError != null && feed.posts.isEmpty() -> Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(feed.pageError ?: "", color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                    FilledTonalButton(onClick = { feed.reload() }, modifier = Modifier.padding(top = 8.dp)) { Text("Try again") }
                }
                else -> FeedGrid(feed)
            }
            if (feed.busy) LinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(enabled = !feed.busy && feed.page > 0, onClick = { feed.open(feed.page - 1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null)
                    Text("Previous")
                }
                Text(
                    "Page ${feed.page + 1}",
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(enabled = !feed.busy && feed.hasNext, onClick = { feed.open(feed.page + 1) }) {
                    Text("Next")
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
    }
}
