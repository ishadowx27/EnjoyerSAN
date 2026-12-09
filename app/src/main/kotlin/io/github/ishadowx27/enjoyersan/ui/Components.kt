package io.github.ishadowx27.enjoyersan.ui

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Post
import kotlin.math.sqrt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Top bar for every screen below the main tabs: back, title, then actions and a home button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubTopBar(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    val nav = LocalNav.current
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold) },
        navigationIcon = {
            IconButton(onClick = { nav.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        },
        actions = {
            actions()
            HomeButton()
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

@Composable
fun HomeButton() {
    val nav = LocalNav.current
    FilledTonalIconButton(onClick = { nav.home() }, modifier = Modifier.padding(end = 4.dp)) {
        Icon(Icons.Filled.Home, "Home")
    }
}

fun toast(text: String) = Toast.makeText(EnjoyerApp.app, text, Toast.LENGTH_SHORT).show()

/** Saving originals: asks for the folder the first time, then remembers it. */
class SaveController(val save: (Post) -> Unit, val saveAll: (List<Post>, String?) -> Unit)

val LocalSaver = staticCompositionLocalOf<SaveController> { error("no saver") }

@Composable
fun ProvideSaver(content: @Composable () -> Unit) {
    val app = EnjoyerApp.app
    val scope = rememberCoroutineScope()
    val pending = remember { mutableStateOf<(() -> Unit)?>(null) }

    fun doSave(post: Post) {
        scope.launch {
            try {
                val name = app.downloader.save(post)
                toast("Saved $name")
            } catch (e: Exception) {
                toast(e.message ?: "Couldn't save")
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        val then = pending.value
        pending.value = null
        if (uri != null) {
            app.downloader.setFolder(uri)
            then?.invoke()
        }
    }

    fun withFolder(action: () -> Unit) {
        if (app.downloader.hasFolder()) {
            action()
        } else {
            pending.value = action
            toast("Pick a folder for your saves")
            picker.launch(app.prefs.saveFolder.value?.let(Uri::parse))
        }
    }

    val saver = remember {
        SaveController(
            save = { post -> withFolder { doSave(post) } },
            saveAll = { posts, zip ->
                withFolder {
                    hideBatch = false
                    app.startBatch(posts, zip)
                }
            },
        )
    }
    CompositionLocalProvider(LocalSaver provides saver, content = content)
}

/** The picture used for a preview tile (AVIF previews need Android 12 or newer). */
fun Post.thumbUrl(): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) previewUrl ?: sampleUrl else sampleUrl ?: previewUrl

/** A soft moving shine shown while a picture loads. */
fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer-x",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val shine = MaterialTheme.colorScheme.surfaceContainerHighest
    drawWithContent {
        val w = size.width
        drawRect(
            Brush.linearGradient(
                listOf(base, shine, base),
                start = Offset(w * x - w, 0f),
                end = Offset(w * x, size.height),
            ),
        )
        drawContent()
    }
}

/**
 * Marks on preview pictures only: a plain ribbon across the top-left corner (green safe,
 * yellow questionable, red explicit) and, for videos and GIFs, a blue ▶ triangle in the corner above it.
 */
fun Modifier.ratingMarks(post: Post, ribbons: Boolean, playCorner: Boolean, bandDp: Int): Modifier {
    val animated = playCorner && post.isAnimated
    if (!ribbons && !animated) return this
    return drawWithContent {
        drawContent()
        val band = bandDp.coerceIn(8, 28).dp.toPx()
        clipRect {
            if (ribbons) drawRibbon(band, RatingColors.of(post.rating))
            if (animated) drawPlayCorner(band)
        }
    }
}

private fun DrawScope.drawRibbon(band: Float, color: Color) {
    val reach = band * 2.6f
    val offset = reach / sqrt(2f)
    rotate(-45f, pivot = Offset.Zero) {
        drawRect(Color.Black.copy(alpha = 0.35f), Offset(-reach * 2, offset - band / 2 - 1f), Size(reach * 4, band + 2f))
        drawRect(color, Offset(-reach * 2, offset - band / 2), Size(reach * 4, band))
    }
}

private fun DrawScope.drawPlayCorner(band: Float) {
    val leg = band * 2.6f - band / sqrt(2f)
    drawPath(
        Path().apply {
            moveTo(0f, 0f)
            lineTo(leg, 0f)
            lineTo(0f, leg)
            close()
        },
        RatingColors.Animated,
    )
    val cx = leg / 3f
    val cy = leg / 3f
    val r = leg * 0.16f
    drawPath(
        Path().apply {
            moveTo(cx - r * 0.7f, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx - r * 0.7f, cy + r)
            close()
        },
        Color.White,
    )
}

/** Links to pictures expire after a few hours; this fetches a fresh copy of the post once. */
private val refreshed = HashSet<String>()

fun refreshExpired(post: Post, feed: Feed?) {
    if (!refreshed.add(post.id)) return
    val app = EnjoyerApp.app
    app.scope.launch {
        val fresh = runCatching { app.api.post(post.id) }.getOrNull() ?: return@launch
        feed?.replace(fresh)
        app.library.refresh(fresh)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostTile(post: Post, feed: Feed?, modifier: Modifier = Modifier, fixedSize: Boolean = false, onOpen: () -> Unit) {
    val prefs = EnjoyerApp.app.prefs
    val saver = LocalSaver.current
    val ribbons by prefs.ribbons.flow.collectAsState()
    val playCorner by prefs.playCorner.flow.collectAsState()
    val band by prefs.ribbonSize.flow.collectAsState()
    val left by prefs.leftHanded.flow.collectAsState()
    var loaded by remember(post.id) { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier
            .then(if (fixedSize) Modifier else Modifier.fillMaxWidth().aspectRatio(post.aspect))
            .clip(shape)
            .then(if (loaded) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh) else Modifier.shimmer())
            .combinedClickable(onClick = onOpen, onLongClick = { saver.save(post) }),
    ) {
        AsyncImage(
            model = post.thumbUrl(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { loaded = true },
            onError = { refreshExpired(post, feed) },
            modifier = Modifier.fillMaxSize().ratingMarks(post, ribbons, playCorner, band),
        )
        // One tap saves the original.
        FilledTonalIconButton(
            onClick = { saver.save(post) },
            modifier = Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd).padding(6.dp).size(32.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.45f),
                contentColor = Color.White,
            ),
        ) {
            Icon(Icons.Filled.Download, "Save original", modifier = Modifier.size(18.dp))
        }
    }
}

/** A grid of posts that loads more as you near the end; pictures load only as they come into view. */
@Composable
fun FeedGrid(
    feed: Feed,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
) {
    val nav = LocalNav.current
    val columns by EnjoyerApp.app.prefs.gridColumns.flow.collectAsState()
    val shown = feed.shown()
    val state = rememberLazyStaggeredGridState()

    LaunchedEffect(feed) {
        if (feed.posts.isEmpty() && !feed.loading) feed.loadMore()
    }
    LaunchedEffect(feed, state) {
        snapshotFlow {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= state.layoutInfo.totalItemsCount - 10
        }.distinctUntilChanged().collect { nearEnd ->
            if (nearEnd && feed.error == null) feed.loadMore()
        }
    }
    // When filters hide a whole page, keep loading until there is something to show.
    LaunchedEffect(feed, shown.size, feed.loading) {
        if (!feed.loading && shown.size < 12 && feed.posts.isNotEmpty() && feed.error == null) feed.loadMore()
    }

    LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(columns.coerceIn(1, 5)),
        state = state,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalItemSpacing = 8.dp,
    ) {
        if (header != null) {
            item(span = StaggeredGridItemSpan.FullLine) { header() }
        }
        if (shown.isEmpty() && feed.loading) {
            // Placeholder tiles while the first page loads.
            items(8) { i ->
                Box(
                    Modifier.fillMaxWidth().aspectRatio(if (i % 3 == 0) 0.65f else 0.8f)
                        .clip(RoundedCornerShape(14.dp)).shimmer(),
                )
            }
        }
        itemsIndexed(shown, key = { _, p -> p.id }) { index, post ->
            PostTile(post, feed) { nav.push(Route.Detail(feed, index)) }
        }
        item(span = StaggeredGridItemSpan.FullLine) {
            FeedFooter(feed, shown.isEmpty())
        }
    }
}

@Composable
fun FeedFooter(feed: Feed, empty: Boolean) {
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
        when {
            feed.loading && !empty -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(Modifier.size(28.dp))
                if (feed.query.needsLocalCheck && feed.scanned > 0) {
                    Text("Looked through ${feed.scanned} posts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                }
            }
            feed.error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val rare = feed.query.needsLocalCheck && feed.scanned > 0
                Text(feed.error ?: "", textAlign = TextAlign.Center, color = if (rare) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.error)
                if (rare) Text("Looked through ${feed.scanned} posts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                FilledTonalButton(onClick = { feed.loadMore() }, modifier = Modifier.padding(top = 8.dp)) {
                    Text(if (rare) "Keep searching" else "Try again")
                }
            }
            feed.ended && empty -> Text("Nothing here", color = MaterialTheme.colorScheme.outline)
            feed.ended -> Text("That's everything", color = MaterialTheme.colorScheme.outline)
        }
    }
}

/** Top-bar button that saves every post of a list, as a ZIP or into the folder. */
@Composable
fun SaveAllButton(feed: Feed, name: String) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) { Icon(Icons.Filled.SaveAlt, "Save all") }
    if (open) SaveAllDialog(feed, name) { open = false }
}

@Composable
private fun SaveAllDialog(feed: Feed, name: String, onDismiss: () -> Unit) {
    val saver = LocalSaver.current
    val shown = feed.shown()
    var loadingAll by remember { mutableStateOf(false) }
    // Optionally load the rest of the list first (up to a limit, to be kind to Sankaku).
    LaunchedEffect(loadingAll, feed.loading, shown.size) {
        if (loadingAll && !feed.ended && !feed.loading && feed.error == null && shown.size < MAX_SAVE_ALL) feed.loadMore()
    }
    val ready = !loadingAll || feed.ended || shown.size >= MAX_SAVE_ALL || feed.error != null
    val list = shown.take(MAX_SAVE_ALL)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save all") },
        text = {
            Column {
                Text("${list.size} posts${if (feed.ended) "" else " loaded so far"}. Save their originals:")
                if (!feed.ended && !loadingAll) {
                    TextButton(onClick = { loadingAll = true }) { Text("Load the rest first (up to $MAX_SAVE_ALL)") }
                }
                if (loadingAll && !ready) {
                    LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        enabled = ready && list.isNotEmpty(),
                        onClick = {
                            saver.saveAll(list, name)
                            onDismiss()
                        },
                    ) { Text("Into a ZIP") }
                    OutlinedButton(
                        enabled = ready && list.isNotEmpty(),
                        onClick = {
                            saver.saveAll(list, null)
                            onDismiss()
                        },
                    ) { Text("Into the folder") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

const val MAX_SAVE_ALL = 500

/** When you hide the progress pop-up, it comes back only when the save finishes. */
var hideBatch by mutableStateOf(false)

/** Progress pop-up for a running "save all". */
@Composable
fun BatchDialog() {
    val app = EnjoyerApp.app
    val b = app.batch ?: return
    if (hideBatch && !b.finished) return
    fun close() {
        app.batch = null
        hideBatch = false
    }
    AlertDialog(
        onDismissRequest = { if (b.finished) close() else hideBatch = true },
        title = { Text(if (b.finished) "Saved" else "Saving…") },
        text = {
            Column {
                LinearProgressIndicator(
                    progress = { if (b.total == 0) 1f else b.done.toFloat() / b.total },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text("${b.done} of ${b.total}${if (b.failed > 0) " · ${b.failed} failed" else ""}")
                if (b.finished && b.target.isNotEmpty()) Text("Into ${b.target}", color = MaterialTheme.colorScheme.outline)
                if (!b.finished) Text("You can keep browsing; saving keeps going.", color = MaterialTheme.colorScheme.outline)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (b.finished) close() else hideBatch = true }) {
                Text(if (b.finished) "Done" else "Hide")
            }
        },
        dismissButton = {
            if (!b.finished) TextButton(onClick = { app.cancelBatch() }) { Text("Stop") }
        },
    )
}

/** A rounded section card used across the app. */
@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) { content() }
}

@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(CircleShape).background(color.copy(alpha = 0.18f)).padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

/** Short messages with an action (like Undo) at the bottom of the screen. */
val LocalSnack = staticCompositionLocalOf<androidx.compose.material3.SnackbarHostState> { error("no snackbar") }

/** Blocks a tag right away (posts with it disappear at once), with Undo. Unblocks if already blocked. */
fun blockTagNow(name: String, snack: androidx.compose.material3.SnackbarHostState) {
    val prefs = EnjoyerApp.app.prefs
    val blocked = prefs.blockedTags.value
    val wasBlocked = name in blocked
    prefs.blockedTags.value = if (wasBlocked) blocked - name else blocked + name
    EnjoyerApp.app.scope.launch {
        snack.currentSnackbarData?.dismiss()
        val result = snack.showSnackbar(
            message = (if (wasBlocked) "Unblocked " else "Blocked ") + name.replace('_', ' '),
            actionLabel = "Undo",
            duration = androidx.compose.material3.SnackbarDuration.Short,
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            val now = prefs.blockedTags.value
            prefs.blockedTags.value = if (wasBlocked) now + name else now - name
        }
    }
}

/** Follow or unfollow a tag or a whole search; followed ones make up Space and lead Home. */
fun toggleFollow(query: String, snack: androidx.compose.material3.SnackbarHostState) {
    val prefs = EnjoyerApp.app.prefs
    val q = query.trim().lowercase().replace(Regex("\\s+"), " ")
    if (q.isEmpty()) return
    val followed = prefs.followedTags.value
    val was = q in followed
    prefs.followedTags.value = if (was) followed - q else followed + q
    EnjoyerApp.app.scope.launch {
        snack.currentSnackbarData?.dismiss()
        snack.showSnackbar((if (was) "Unfollowed " else "Following ") + q.replace('_', ' '), duration = androidx.compose.material3.SnackbarDuration.Short)
    }
}
