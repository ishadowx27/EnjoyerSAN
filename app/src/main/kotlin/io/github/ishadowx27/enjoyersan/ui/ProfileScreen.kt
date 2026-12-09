package io.github.ishadowx27.enjoyersan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.InputChip
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import io.github.ishadowx27.enjoyersan.EnjoyerApp

/** Your page, opened from the round button at the top-left (like EnjoyerPXV's avatar). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(home: HomeState) {
    val nav = LocalNav.current
    val app = EnjoyerApp.app
    val user by app.session.user.collectAsState()
    val history by app.library.history.collectAsState()
    val starred by app.prefs.followedTags.flow.collectAsState()
    val snack = LocalSnack.current
    val blocked by app.prefs.blockedTags.flow.collectAsState()

    Scaffold(topBar = { SubTopBar("Profile") }) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape).background(if (user != null) Accent else MaterialTheme.colorScheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (user != null) {
                            Text(user!!.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Filled.Person, null)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 16.dp)) {
                        Text(user ?: "Not logged in", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (user != null) "Sankaku account" else "Log in to like posts and see them here",
                            color = MaterialTheme.colorScheme.outline,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (user == null) Button(onClick = { nav.push(Route.Login) }) { Text("Log in") }
                }
            }

            SectionCard {
                Column {
                    MenuRow(Icons.Filled.Favorite, "Liked posts", if (user == null) "Log in first" else null) {
                        if (user == null) {
                            nav.push(Route.Login)
                        } else {
                            nav.home()
                            home.tab = Tab.Liked
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    MenuRow(Icons.Filled.History, "Recently viewed", "${history.size} posts") { nav.push(Route.History) }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    MenuRow(Icons.Filled.Block, "Blocked tags", "${blocked.size}") { nav.push(Route.SettingsSection(Section.Filters)) }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    MenuRow(Icons.Filled.Settings, "Settings", null) { nav.push(Route.Settings) }
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    MenuRow(Icons.Filled.Info, "About", null) { nav.push(Route.SettingsSection(Section.About)) }
                }
            }

            SectionCard {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, null, tint = Accent)
                        Text("Followed tags", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 8.dp))
                    }
                    if (starred.isEmpty()) {
                        Text(
                            "Search a tag (or tap one on a post) and press Follow. Followed tags fill Space and lead Home.",
                            color = MaterialTheme.colorScheme.outline,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    } else {
                        FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            starred.sorted().forEach { tag ->
                                InputChip(
                                    selected = false,
                                    onClick = { nav.search(tag) },
                                    label = { Text(tag.replace('_', ' ')) },
                                    trailingIcon = {
                                        Icon(Icons.Filled.Close, "Unfollow", modifier = Modifier.size(18.dp).clickable { toggleFollow(tag, snack) })
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (user != null) {
                OutlinedButton(onClick = { app.session.clear() }, modifier = Modifier.fillMaxWidth()) { Text("Log out") }
            }
        }
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, detail: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(36.dp).clip(CircleShape).background(Accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Accent, modifier = Modifier.size(20.dp))
        }
        Text(title, modifier = Modifier.weight(1f).padding(start = 14.dp))
        if (detail != null) Text(detail, color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.bodySmall)
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
    }
}

/** Recently viewed posts, newest first. Kept on this phone (Sankaku doesn't share a viewing history). */
@Composable
fun HistoryScreen() {
    val app = EnjoyerApp.app
    val history by app.library.history.collectAsState()
    val feed = remember(history) { HistoryFeed() }
    var confirm by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            SubTopBar("Recently viewed") {
                if (history.isNotEmpty()) {
                    SaveAllButton(feed, "Recently viewed")
                    androidx.compose.material3.IconButton(onClick = { confirm = true }) { Icon(Icons.Filled.DeleteSweep, "Clear") }
                }
            }
        },
    ) { pad ->
        FeedGrid(feed, Modifier.padding(pad))
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Clear recently viewed?") },
            text = { Text("This only clears the list on this phone.") },
            confirmButton = {
                TextButton(onClick = {
                    app.library.clearHistory()
                    confirm = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}
