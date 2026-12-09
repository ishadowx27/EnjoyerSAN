package io.github.ishadowx27.enjoyersan.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Note
import io.github.ishadowx27.enjoyersan.data.Post
import io.github.ishadowx27.enjoyersan.data.Tag
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

/** Favorite or unfavorite on your Sankaku account, updating the list right away. */
fun toggleFavorite(post: Post, feed: Feed?, nav: Navigator) {
    val app = EnjoyerApp.app
    if (app.session.user.value == null) {
        toast("Log in to like posts")
        nav.push(Route.Login)
        return
    }
    val want = !post.isFavorited
    feed?.replace(post.copy(isFavorited = want, favCount = post.favCount + if (want) 1 else -1))
    if (want) app.library.favorited(post)
    app.scope.launch {
        try {
            app.api.setFavorite(post.id, want)
        } catch (e: Exception) {
            feed?.replace(post)
            toast(e.message ?: "Couldn't change like")
        }
    }
}

/** A post's page, like EnjoyerPXV's: the picture, then info with the like and download buttons beside it, then tags. */
@Composable
fun DetailScreen(feed: Feed, start: Int) {
    val nav = LocalNav.current
    val app = EnjoyerApp.app
    val shown = feed.shown()
    val pager = rememberPagerState(initialPage = start.coerceIn(0, (shown.size - 1).coerceAtLeast(0))) { shown.size }
    val post = shown.getOrNull(pager.currentPage)

    LaunchedEffect(pager.currentPage, shown.size) {
        if (pager.currentPage >= shown.size - 4) feed.loadMore()
    }
    LaunchedEffect(post?.id) { post?.let { app.library.viewed(it) } }

    Scaffold(
        topBar = {
            SubTopBar(if (shown.isEmpty()) "Post" else "${pager.currentPage + 1} / ${shown.size}${if (feed.ended) "" else "+"}") {
                if (post != null) PostMenu(post, onFullscreen = { nav.push(Route.Viewer(feed, pager.currentPage)) })
            }
        },
    ) { pad ->
        if (shown.isEmpty()) {
            Box(Modifier.padding(pad).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            HorizontalPager(
                state = pager,
                modifier = Modifier.padding(pad).fillMaxSize(),
                beyondViewportPageCount = 1,
                key = { shown.getOrNull(it)?.id ?: it },
            ) { page ->
                val p = shown.getOrNull(page) ?: return@HorizontalPager
                PostPage(p, feed, active = pager.currentPage == page, onFullscreen = { nav.push(Route.Viewer(feed, page)) })
            }
        }
    }
}

@Composable
private fun PostMenu(post: Post, onFullscreen: () -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val link = "https://chan.sankakucomplex.com/posts/${post.id}"
    IconButton(onClick = onFullscreen) { Icon(Icons.Filled.Fullscreen, "Full screen") }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Filled.MoreVert, "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Open in browser") }, onClick = {
                open = false
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
            })
            DropdownMenuItem(text = { Text("Copy link") }, onClick = {
                open = false
                copy(context, link)
                toast("Link copied")
            })
            DropdownMenuItem(text = { Text("Share link") }, onClick = {
                open = false
                context.startActivity(
                    Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link), null),
                )
            })
        }
    }
}

fun copy(context: Context, text: String) {
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("EnjoyerSAN", text))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PostPage(post: Post, feed: Feed, active: Boolean, onFullscreen: () -> Unit) {
    val app = EnjoyerApp.app
    val left by app.prefs.leftHanded.flow.collectAsState()
    var tags by remember(post.id) { mutableStateOf(post.tags) }
    var tagsLoading by remember(post.id) { mutableStateOf(true) }
    var notes by remember(post.id) { mutableStateOf<List<Note>?>(null) }
    var showNotes by remember(post.id) { mutableStateOf(false) }

    LaunchedEffect(post.id) {
        runCatching { app.api.tags(post.id) }.onSuccess { if (it.isNotEmpty()) tags = it }
        tagsLoading = false
    }
    LaunchedEffect(post.id, post.hasNotes) {
        if (post.hasNotes) notes = runCatching { app.api.notes(post.id) }.getOrNull()
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "media") {
            if (post.isVideo) {
                Box(
                    Modifier.fillMaxWidth().aspectRatio(post.aspectFull()).clip(RoundedCornerShape(20.dp)).background(Color.Black),
                ) { VideoPlayerBox(post, active, onTap = {}) }
            } else {
                PictureWithNotes(post, feed, if (showNotes) notes.orEmpty() else emptyList(), onOpen = onFullscreen)
            }
        }
        if (post.parentId != null || post.hasChildren) {
            item(key = "family") { FamilySection(post) }
        }
        item(key = "info") {
            SectionCard {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    if (left) {
                        StatsBox(post, feed)
                        VerticalDivider()
                    }
                    InfoColumn(
                        post,
                        tags,
                        notesAvailable = !notes.isNullOrEmpty(),
                        showNotes = showNotes,
                        onNotes = { showNotes = !showNotes },
                        modifier = Modifier.weight(1f),
                    )
                    if (!left) {
                        VerticalDivider()
                        StatsBox(post, feed)
                    }
                }
            }
        }
        item(key = "tags") {
            SectionCard { TagsCard(post, tags, tagsLoading) }
        }
        item(key = "related") { RelatedSection(post) { tags } }
        item(key = "date") {
            SectionCard {
                Column(Modifier.padding(16.dp)) {
                    Text("Posted", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                    Text(post.uploaded?.let { DateFormat.getDateTimeInstance().format(Date(it * 1000)) } ?: "Unknown")
                    val src = post.source?.takeIf { it.startsWith("http") }
                    if (src != null) {
                        val context = LocalContext.current
                        Spacer(Modifier.height(8.dp))
                        Text("Source", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                        Text(
                            src,
                            color = Accent,
                            maxLines = 2,
                            modifier = Modifier.clickable { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src))) },
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

fun Post.aspectFull(): Float = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.25f, 4f) else aspect

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PictureWithNotes(post: Post, feed: Feed, notes: List<Note>, onOpen: () -> Unit) {
    val saver = LocalSaver.current
    val original by EnjoyerApp.app.prefs.originalInViewer.flow.collectAsState()
    var loaded by remember(post.id) { mutableStateOf(false) }
    var openNote by remember(post.id) { mutableStateOf<Note?>(null) }
    val url = if (original || post.isGif) post.fileUrl ?: post.sampleUrl else post.sampleUrl ?: post.fileUrl
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(post.aspectFull())
            .clip(RoundedCornerShape(20.dp))
            .then(if (loaded) Modifier.background(Color.Black) else Modifier.shimmer())
            .combinedClickable(onClick = onOpen, onLongClick = { saver.save(post) }),
    ) {
        AsyncImage(model = post.thumbUrl(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            onSuccess = { loaded = true },
            onError = { refreshExpired(post, feed) },
            modifier = Modifier.fillMaxSize(),
        )
        // Translation notes: tappable boxes over the picture.
        if (notes.isNotEmpty() && post.width > 0 && post.height > 0) {
            val sx = maxWidth / post.width.toFloat()
            val sy = maxHeight / post.height.toFloat()
            notes.forEach { n ->
                Box(
                    Modifier
                        .offset(x = sx * n.x, y = sy * n.y)
                        .size(width = sx * n.w, height = sy * n.h)
                        .border(2.dp, Accent, RoundedCornerShape(4.dp))
                        .background(Accent.copy(alpha = if (openNote == n) 0.35f else 0.12f), RoundedCornerShape(4.dp))
                        .clickable { openNote = if (openNote == n) null else n },
                )
            }
            openNote?.let { n ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.95f),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp).heightIn(max = maxHeight * 0.6f)
                        .clickable { openNote = null },
                ) {
                    Text(n.body, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoColumn(
    post: Post,
    tags: List<Tag>,
    notesAvailable: Boolean,
    showNotes: Boolean,
    onNotes: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val nav = LocalNav.current
    val artists = tags.filter { it.type == 1 }
    val series = tags.filter { it.type == 3 }
    val characters = tags.filter { it.type == 4 }
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            post.id,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.clickable {
                copy(context, post.id)
                toast("Post ID copied")
            },
        )
        val title = (characters.take(2) + series.take(1)).joinToString(" · ") { it.label }
        Text(
            title.ifBlank { "Post ${post.id}" },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        if (artists.isNotEmpty()) {
            Text(
                "by " + artists.joinToString(", ") { it.label },
                color = Accent,
                modifier = Modifier.clickable { nav.search(artists.first().tagName) },
            )
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val ratingLabel = when (post.rating) { "e" -> "Explicit"; "q" -> "Questionable"; else -> "Safe" }
            Pill(ratingLabel, RatingColors.of(post.rating))
            Pill("${post.width}×${post.height}", MaterialTheme.colorScheme.secondary)
            Pill(post.ext.uppercase() + (post.fileSize?.let { " · %.1f MB".format(it / 1_048_576.0) } ?: ""), MaterialTheme.colorScheme.secondary)
            if (post.isVideo && post.videoDuration != null) Pill("%.0fs".format(post.videoDuration), RatingColors.Animated)
        }
        if (notesAvailable) {
            FilterChip(
                selected = showNotes,
                onClick = onNotes,
                label = { Text(if (showNotes) "Hide translation notes" else "Show translation notes") },
                leadingIcon = { Icon(Icons.Filled.Translate, null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
}

/** The stats box beside the info, like EnjoyerPXV: like (with its count) and download, stacked. */
@Composable
private fun StatsBox(post: Post, feed: Feed) {
    val nav = LocalNav.current
    val saver = LocalSaver.current
    Column(Modifier.width(92.dp).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
        StatButton(
            icon = if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            label = "${post.favCount}",
            tint = if (post.isFavorited) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.onSurface,
            container = if (post.isFavorited) Color(0xFFFF4D6D).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest,
            onClick = { toggleFavorite(post, feed, nav) },
        )
        HorizontalDivider(Modifier.padding(horizontal = 12.dp))
        var rating by remember(post.id) { mutableStateOf(false) }
        val mine = post.userVote?.takeIf { it in 1..5 }
        val average = if (post.voteCount > 0) post.totalScore.toFloat() / post.voteCount else null
        StatButton(
            icon = if (mine != null) Icons.Filled.Star else Icons.Filled.StarBorder,
            label = mine?.let { "You: $it" } ?: average?.let { "%.1f".format(it) } ?: "Rate",
            tint = if (mine != null) Color(0xFFFFC400) else MaterialTheme.colorScheme.onSurface,
            container = if (mine != null) Color(0xFFFFC400).copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHighest,
            onClick = {
                if (EnjoyerApp.app.session.user.value == null) {
                    toast("Log in to rate posts")
                    nav.push(Route.Login)
                } else {
                    rating = true
                }
            },
        )
        if (rating) StarDialog(post, feed) { rating = false }
        HorizontalDivider(Modifier.padding(horizontal = 12.dp))
        StatButton(
            icon = Icons.Filled.Download,
            label = "Save",
            tint = MaterialTheme.colorScheme.onPrimary,
            container = Accent,
            onClick = { saver.save(post) },
        )
    }
}

/** Sankaku's star rating: 1 to 5 stars, saved to your account. */
@Composable
private fun StarDialog(post: Post, feed: Feed, onDismiss: () -> Unit) {
    var pick by remember { mutableStateOf(post.userVote ?: 0) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate this post") },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { n ->
                    IconButton(onClick = { pick = n }) {
                        Icon(
                            if (n <= pick) Icons.Filled.Star else Icons.Filled.StarBorder,
                            "$n stars",
                            tint = Color(0xFFFFC400),
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(enabled = pick in 1..5, onClick = {
                val old = post
                val firstVote = post.userVote == null
                feed.replace(
                    post.copy(
                        userVote = pick,
                        voteCount = post.voteCount + if (firstVote) 1 else 0,
                        totalScore = post.totalScore - (post.userVote ?: 0) + pick,
                    ),
                )
                EnjoyerApp.app.scope.launch {
                    try {
                        EnjoyerApp.app.api.vote(post.id, pick)
                    } catch (e: Exception) {
                        feed.replace(old)
                        toast(e.message ?: "Couldn't save your rating")
                    }
                }
                onDismiss()
            }) { Text("Rate") }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun StatButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    container: Color,
    onClick: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(container), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = tint)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * Tags like on Sankaku: colored by kind, with post counts. Shows the 9 biggest tags first;
 * "Show all" opens every tag, grouped by kind in the site's order.
 */
@Composable
private fun TagsCard(post: Post, tags: List<Tag>, loading: Boolean) {
    var expanded by remember(post.id) { mutableStateOf(false) }
    val all = remember(tags, post.tagNames) {
        val known = tags.map { it.tagName }.toSet()
        (tags + post.tagNames.filter { it !in known }.map { Tag(tagNameRaw = it) }).distinctBy { it.tagName }
    }
    val top = remember(all) { all.sortedByDescending { it.postCount.takeIf { c -> c > 0 } ?: it.count }.take(9) }
    val grouped = remember(all) {
        all.groupBy { it.type }.toSortedMap(compareBy<Int> { TagColors.rank(it) })
            .mapValues { (_, l) -> l.sortedByDescending { it.postCount.takeIf { c -> c > 0 } ?: it.count } }
    }
    Column(Modifier.padding(vertical = 12.dp)) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Tags",
                style = MaterialTheme.typography.titleSmall,
                color = Accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text("${all.size}", color = MaterialTheme.colorScheme.outline, style = MaterialTheme.typography.labelMedium)
        }
        Text(
            "Tap to search · hold to block (Undo appears at the bottom)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        if (loading && tags.isEmpty()) CircularProgressIndicator(Modifier.padding(16.dp).size(20.dp))
        if (!expanded) {
            top.forEach { TagRow(it) }
        } else {
            grouped.forEach { (type, list) ->
                Text(
                    list.first().typeName,
                    style = MaterialTheme.typography.labelLarge,
                    color = TagColors.of(type),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 2.dp),
                )
                list.forEach { TagRow(it) }
            }
        }
        if (all.size > top.size) {
            androidx.compose.material3.FilledTonalButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(if (expanded) "Show fewer" else "Show all ${all.size} tags")
                Icon(
                    Icons.Filled.ExpandMore,
                    null,
                    modifier = Modifier.graphicsLayer { rotationZ = if (expanded) 180f else 0f },
                )
            }
        }
    }
}

/** One tag as a full-width row (easy to hit): colored name on the left, post count on the right. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TagRow(tag: Tag, onPicked: () -> Unit = {}) {
    val nav = LocalNav.current
    val snack = LocalSnack.current
    val prefs = EnjoyerApp.app.prefs
    val followed by prefs.followedTags.flow.collectAsState()
    val blocked by prefs.blockedTags.flow.collectAsState()
    val name = tag.tagName
    val isBlocked = name in blocked
    val isFollowed = name in followed
    val count = tag.postCount.takeIf { it > 0 } ?: tag.count
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .combinedClickable(
                onClick = {
                    onPicked()
                    nav.search(name)
                },
                onLongClick = { blockTagNow(name, snack) },
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(TagColors.of(tag.type)))
        Text(
            name.replace('_', ' '),
            color = if (isBlocked) MaterialTheme.colorScheme.outline else TagColors.of(tag.type),
            textDecoration = if (isBlocked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(start = 10.dp),
        )
        if (isFollowed) Text("✓ ", color = Accent)
        if (count > 0) {
            Text(
                formatCount(count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

fun formatCount(n: Int): String = when {
    n >= 1_000_000 -> "%.1fM".format(n / 1_000_000.0)
    n >= 10_000 -> "${n / 1000}k"
    n >= 1_000 -> "%.1fk".format(n / 1000.0)
    else -> "$n"
}

/**
 * Parent and child posts, folded away below the picture. Its title says what this post has:
 * a parent, children, or both.
 */
@Composable
private fun FamilySection(post: Post) {
    var open by remember(post.id) { mutableStateOf(false) }
    val feed = remember(post.id) { FamilyFeed(post) }
    val title = when {
        post.parentId != null && post.hasChildren -> "Parent and child posts"
        post.parentId != null -> "Parent post"
        else -> "Child posts"
    }
    SectionCard {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ExpandMore, if (open) "Close" else "Open", modifier = Modifier.graphicsLayer { rotationZ = if (open) 180f else 0f })
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(bottom = 14.dp)) { RowOfPosts(feed) }
            }
        }
    }
}

/** Related posts, folded away until you open it; nothing loads until then. */
@Composable
private fun RelatedSection(post: Post, tags: () -> List<Tag>) {
    var open by remember(post.id) { mutableStateOf(false) }
    val feed = remember(post.id) { RelatedFeed(post, tags) }
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 180f else 0f, label = "chevron")
    SectionCard {
        Column {
            Row(
                Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Related posts",
                    style = MaterialTheme.typography.titleSmall,
                    color = Accent,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Filled.ExpandMore,
                    if (open) "Close" else "Open",
                    modifier = Modifier.graphicsLayer { rotationZ = turn },
                )
            }
            AnimatedVisibility(open) {
                Column(Modifier.padding(bottom = 14.dp)) {
                    RowOfPosts(feed)
                }
            }
        }
    }
}
