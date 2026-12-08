package io.github.ishadowx27.enjoyersan.ui

import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Post
import kotlin.math.sqrt
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** Top bar for every screen below Home: back, title, a home button, then extra actions. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubTopBar(title: String, actions: @Composable RowScope.() -> Unit = {}) {
    val nav = LocalNav.current
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = { nav.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        },
        actions = {
            actions()
            IconButton(onClick = { nav.home() }) { Icon(Icons.Filled.Home, "Home") }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

fun toast(text: String) = Toast.makeText(EnjoyerApp.app, text, Toast.LENGTH_SHORT).show()

/** Saving originals: asks for the folder the first time, then remembers it. */
class SaveController(val save: (Post) -> Unit)

val LocalSaver = staticCompositionLocalOf<SaveController> { error("no saver") }

@Composable
fun ProvideSaver(content: @Composable () -> Unit) {
    val app = EnjoyerApp.app
    val scope = rememberCoroutineScope()
    val pending = remember { mutableStateOf<Post?>(null) }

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
        val post = pending.value
        pending.value = null
        if (uri != null) {
            app.downloader.setFolder(uri)
            if (post != null) doSave(post)
        }
    }
    val saver = remember {
        SaveController { post ->
            if (app.downloader.hasFolder()) {
                doSave(post)
            } else {
                pending.value = post
                toast("Pick a folder for your saves")
                picker.launch(app.prefs.saveFolder.value?.let(Uri::parse))
            }
        }
    }
    CompositionLocalProvider(LocalSaver provides saver, content = content)
}

/** The picture used for a preview tile (AVIF previews need Android 12 or newer). */
fun Post.thumbUrl(): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) previewUrl ?: sampleUrl else sampleUrl ?: previewUrl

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
    // A small white ▶ centered a third of the way along each leg.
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PostTile(post: Post, onOpen: () -> Unit) {
    val prefs = EnjoyerApp.app.prefs
    val saver = LocalSaver.current
    val ribbons by prefs.ribbons.flow.collectAsState()
    val playCorner by prefs.playCorner.flow.collectAsState()
    val band by prefs.ribbonSize.flow.collectAsState()
    val left by prefs.leftHanded.flow.collectAsState()
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(post.aspect)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .combinedClickable(onClick = onOpen, onLongClick = { saver.save(post) }),
    ) {
        AsyncImage(
            model = post.thumbUrl(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().ratingMarks(post, ribbons, playCorner, band),
        )
        // One tap saves the original.
        Box(
            Modifier
                .align(if (left) Alignment.BottomStart else Alignment.BottomEnd)
                .padding(6.dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .combinedClickable(onClick = { saver.save(post) }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Download, "Save original", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

/** A grid of posts that loads more as you near the end. */
@Composable
fun FeedGrid(feed: Feed, modifier: Modifier = Modifier, header: (@Composable () -> Unit)? = null) {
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
            last >= state.layoutInfo.totalItemsCount - 8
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
        contentPadding = PaddingValues(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalItemSpacing = 6.dp,
    ) {
        if (header != null) {
            item(span = StaggeredGridItemSpan.FullLine) { header() }
        }
        itemsIndexed(shown, key = { _, p -> p.id }) { index, post ->
            PostTile(post) { nav.push(Route.Viewer(feed, index)) }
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
            feed.loading -> CircularProgressIndicator(Modifier.size(28.dp))
            feed.error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(feed.error ?: "", textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { feed.loadMore() }) { Text("Try again") }
            }
            feed.ended && empty -> Text("Nothing here", color = MaterialTheme.colorScheme.outline)
            feed.ended -> Text("That's everything", color = MaterialTheme.colorScheme.outline)
        }
    }
}
