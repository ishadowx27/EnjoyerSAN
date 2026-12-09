package io.github.ishadowx27.enjoyersan.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Tag
import kotlinx.coroutines.delay

private val ratings = listOf("Any" to null, "Safe" to "rating:s", "Questionable" to "rating:q", "Explicit" to "rating:e")
private val kinds = listOf("Any" to null, "Pictures" to "type:image", "Videos" to "type:video", "GIFs" to "type:gif")
private val orders = listOf("Newest" to null, "Popular" to "order:popularity", "Best score" to "order:quality")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(initial: String) {
    val nav = LocalNav.current
    val app = EnjoyerApp.app
    val favorites by app.prefs.followedTags.flow.collectAsState()
    val recentRaw by app.prefs.recentSearches.flow.collectAsState()
    val recent = remember(recentRaw) { app.prefs.recentList() }

    var field by remember { mutableStateOf(TextFieldValue(initial, TextRange(initial.length))) }
    var rating by remember { mutableStateOf<String?>(null) }
    var order by remember { mutableStateOf<String?>(null) }
    var kind by remember { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf<List<Tag>>(emptyList()) }
    val focus = remember { FocusRequester() }

    val lastWord = field.text.substringAfterLast(' ')
    LaunchedEffect(lastWord) {
        if (lastWord.length < 2 || lastWord.contains(':')) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(250)
        suggestions = runCatching { app.api.suggest(lastWord.removePrefix("-")) }.getOrDefault(emptyList()).take(15)
    }
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun setWords(text: String) {
        field = TextFieldValue(text, TextRange(text.length))
    }

    fun addTag(tag: String) {
        val words = field.text.trim().split(' ').filter { it.isNotBlank() }.toMutableList()
        if (words.isNotEmpty() && field.text.isNotEmpty() && !field.text.endsWith(' ')) words.removeAt(words.lastIndex)
        val negate = lastWord.startsWith("-") && !field.text.endsWith(' ')
        words += if (negate) "-$tag" else tag
        setWords(words.joinToString(" ") + " ")
    }

    fun go(text: String = field.text) {
        val q = listOfNotNull(text.trim().ifBlank { null }, rating, kind, order).joinToString(" ")
        if (text.isNotBlank()) app.prefs.addRecent(text.trim())
        nav.search(q)
    }

    Scaffold(topBar = { SubTopBar("Search") }) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize()) {
            item {
                OutlinedTextField(
                    value = field,
                    onValueChange = { field = it },
                    modifier = Modifier.fillMaxWidth().padding(12.dp).focusRequester(focus),
                    placeholder = { Text("Any number of tags · -tag excludes · tag* matches the start") },
                    singleLine = true,
                    trailingIcon = {
                        Row {
                            if (field.text.isNotEmpty()) {
                                IconButton(onClick = { setWords("") }) { Icon(Icons.Filled.Clear, "Clear") }
                            }
                            IconButton(onClick = { go() }) { Icon(Icons.Filled.Search, "Search") }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { go() }),
                )
            }
            if (suggestions.isNotEmpty()) {
                items(suggestions, key = { "s" + (it.id ?: it.tagName) }) { tag ->
                    Row(
                        Modifier.fillMaxWidth().clickable { addTag(tag.tagName) }.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(tag.tagName)
                            Text(
                                "${tag.typeName} · ${tag.postCount.takeIf { it > 0 } ?: tag.count} posts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
                item { HorizontalDivider() }
            }
            item {
                Column(Modifier.padding(horizontal = 12.dp)) {
                    Label("Rating")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ratings.forEach { (label, value) ->
                            FilterChip(selected = rating == value, onClick = { rating = value }, label = { Text(label) })
                        }
                    }
                    Label("Kind")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        kinds.forEach { (label, value) ->
                            FilterChip(selected = kind == value, onClick = { kind = value }, label = { Text(label) })
                        }
                    }
                    Label("Sort")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        orders.forEach { (label, value) ->
                            FilterChip(selected = order == value, onClick = { order = value }, label = { Text(label) })
                        }
                    }
                    if (favorites.isNotEmpty()) {
                        Label("Followed")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            favorites.sorted().forEach { tag ->
                                AssistChip(
                                    onClick = { addTag(tag) },
                                    label = { Text(tag) },
                                    leadingIcon = { Icon(Icons.Filled.Star, null, tint = Accent) },
                                )
                            }
                        }
                    }
                    if (recent.isNotEmpty()) {
                        Label("Recent searches")
                    }
                }
            }
            items(recent, key = { "r$it" }) { q ->
                Text(
                    q,
                    Modifier.fillMaxWidth().clickable { go(q) }.padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 16.dp, bottom = 6.dp),
    )
}

@Composable
fun ResultsScreen(feed: Feed) {
    val nav = LocalNav.current
    Scaffold(
        topBar = {
            SubTopBar(feed.title.replace('_', ' ')) {
                val followed by EnjoyerApp.app.prefs.followedTags.flow.collectAsState()
                val snack = LocalSnack.current
                val key = feed.tags.trim().lowercase()
                if (key.isNotEmpty()) {
                    val on = key in followed
                    if (on) {
                        FilledTonalButton(onClick = { toggleFollow(key, snack) }) { Text("Following") }
                    } else {
                        Button(onClick = { toggleFollow(key, snack) }) { Text("Follow") }
                    }
                }
                IconButton(onClick = { nav.push(Route.Search(feed.tags + " ")) }) { Icon(Icons.Filled.Search, "Edit search") }
                SaveAllButton(feed, feed.tags.ifBlank { "Latest" })
            }
        },
    ) { pad ->
        FeedGrid(feed, Modifier.padding(pad))
    }
}
