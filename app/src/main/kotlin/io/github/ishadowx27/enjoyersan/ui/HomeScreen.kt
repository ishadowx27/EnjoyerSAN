package io.github.ishadowx27.enjoyersan.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.ishadowx27.enjoyersan.EnjoyerApp

/** Home's tabs keep their place while you open posts and come back. */
class HomeState {
    var tab by mutableIntStateOf(0)
    val latest = Feed("", "Latest")
    val popular = Feed("order:popularity", "Popular")
    private var favoritesFor: String? = null
    private var _favorites: Feed? = null

    fun favorites(user: String): Feed {
        if (favoritesFor != user || _favorites == null) {
            favoritesFor = user
            _favorites = Feed("fav:$user", "Favorites")
        }
        return _favorites!!
    }

    var updateAvailable by mutableStateOf<io.github.ishadowx27.enjoyersan.data.GithubRelease?>(null)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(home: HomeState, onCheckUpdate: () -> Unit) {
    val nav = LocalNav.current
    val user by EnjoyerApp.app.session.user.collectAsState()
    // Latest, Favorites, then Popular at the far right.
    val tabs = listOf("Latest", "Favorites", "Popular")

    // Back on another tab returns to Latest first.
    BackHandler(enabled = home.tab != 0) { home.tab = 0 }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("EnjoyerSAN", fontWeight = FontWeight.SemiBold) },
                actions = {
                    IconButton(onClick = { nav.push(Route.Search()) }) { Icon(Icons.Filled.Search, "Search") }
                    IconButton(onClick = {
                        when (home.tab) {
                            0 -> home.latest.refresh()
                            1 -> user?.let { home.favorites(it).refresh() }
                            else -> home.popular.refresh()
                        }
                    }) { Icon(Icons.Filled.Refresh, "Refresh") }
                    IconButton(onClick = onCheckUpdate) {
                        Icon(
                            Icons.Filled.SystemUpdate,
                            "Check for updates",
                            tint = if (home.updateAvailable != null) Accent else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = { nav.push(Route.Settings) }) { Icon(Icons.Filled.Settings, "Settings") }
                },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            TabRow(selectedTabIndex = home.tab) {
                tabs.forEachIndexed { i, label ->
                    Tab(selected = home.tab == i, onClick = { home.tab = i }, text = { Text(label) })
                }
            }
            when (home.tab) {
                0 -> FeedGrid(home.latest)
                1 -> {
                    val u = user
                    if (u == null) {
                        Column(
                            Modifier.fillMaxSize().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "Log in to your Sankaku account to see your favorites here.",
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            )
                            Row { Button(onClick = { nav.push(Route.Login) }) { Text("Log in") } }
                        }
                    } else {
                        FeedGrid(home.favorites(u))
                    }
                }
                else -> FeedGrid(home.popular)
            }
        }
    }
}
