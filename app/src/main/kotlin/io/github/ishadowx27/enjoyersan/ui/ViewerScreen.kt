package io.github.ishadowx27.enjoyersan.ui

import android.view.ViewGroup
import androidx.annotation.OptIn as AndroidOptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Post
import io.github.ishadowx27.enjoyersan.data.SankakuApi
import io.github.ishadowx27.enjoyersan.data.Tag
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage

@Composable
fun ViewerScreen(feed: Feed, start: Int) {
    val nav = LocalNav.current
    val app = EnjoyerApp.app
    val saver = LocalSaver.current
    val scope = rememberCoroutineScope()
    val shown = feed.shown()
    val user by app.session.user.collectAsState()
    val left by app.prefs.leftHanded.flow.collectAsState()
    val pager = rememberPagerState(initialPage = start.coerceIn(0, (shown.size - 1).coerceAtLeast(0))) { shown.size }
    var chrome by remember { mutableStateOf(true) }
    var infoFor by remember { mutableStateOf<Post?>(null) }

    LaunchedEffect(pager.currentPage, shown.size) {
        if (pager.currentPage >= shown.size - 5) feed.loadMore()
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (shown.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            HorizontalPager(state = pager, beyondViewportPageCount = 1, key = { shown.getOrNull(it)?.id ?: it }) { page ->
                val post = shown.getOrNull(page) ?: return@HorizontalPager
                if (post.isVideo) {
                    VideoPage(post, active = pager.currentPage == page, onTap = { chrome = !chrome })
                } else {
                    ImagePage(post, onTap = { chrome = !chrome }, onLongPress = { saver.save(post) })
                }
            }
        }

        val post = shown.getOrNull(pager.currentPage)
        AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).statusBarsPadding().padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { nav.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
                Text(
                    if (shown.isEmpty()) "" else "${pager.currentPage + 1} / ${shown.size}${if (feed.ended) "" else "+"}",
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { nav.home() }) { Icon(Icons.Filled.Home, "Home", tint = Color.White) }
            }
        }
        if (post != null) {
            AnimatedVisibility(chrome, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
                Row(
                    Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.5f)).navigationBarsPadding().padding(8.dp),
                    horizontalArrangement = if (left) Arrangement.Start else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ratingLabel = when (post.rating) { "e" -> "Explicit"; "q" -> "Questionable"; else -> "Safe" }
                    if (!left) {
                        Text(
                            ratingLabel,
                            color = RatingColors.of(post.rating),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                        )
                    }
                    IconButton(onClick = { infoFor = post }) { Icon(Icons.Filled.Info, "Tags and info", tint = Color.White) }
                    IconButton(onClick = {
                        if (user == null) {
                            toast("Log in to use favorites")
                            nav.push(Route.Login)
                        } else {
                            val want = !post.isFavorited
                            feed.replace(post.copy(isFavorited = want, favCount = post.favCount + if (want) 1 else -1))
                            scope.launch {
                                try {
                                    app.api.setFavorite(post.id, want)
                                } catch (e: Exception) {
                                    feed.replace(post)
                                    toast(e.message ?: "Couldn't change favorite")
                                }
                            }
                        }
                    }) {
                        Icon(
                            if (post.isFavorited) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            "Favorite",
                            tint = if (post.isFavorited) Color(0xFFFF4D6D) else Color.White,
                        )
                    }
                    IconButton(onClick = { saver.save(post) }) { Icon(Icons.Filled.Download, "Save original", tint = Color.White) }
                    if (left) {
                        Text(
                            ratingLabel,
                            color = RatingColors.of(post.rating),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f).padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }

    infoFor?.let { p -> InfoSheet(p, onDismiss = { infoFor = null }) }
}

@Composable
private fun ImagePage(post: Post, onTap: () -> Unit, onLongPress: () -> Unit) {
    val original by EnjoyerApp.app.prefs.originalInViewer.flow.collectAsState()
    val url = if (original || post.isGif) post.fileUrl ?: post.sampleUrl else post.sampleUrl ?: post.fileUrl
    Box(Modifier.fillMaxSize()) {
        // The small preview shows at once while the big picture loads on top of it.
        AsyncImage(model = post.thumbUrl(), contentDescription = null, modifier = Modifier.fillMaxSize())
        ZoomableAsyncImage(
            model = url,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            onClick = { onTap() },
            onLongClick = { onLongPress() },
        )
    }
}

@AndroidOptIn(UnstableApi::class)
@Composable
private fun VideoPage(post: Post, active: Boolean, onTap: () -> Unit) {
    val context = LocalContext.current
    val prefs = EnjoyerApp.app.prefs
    val autoplay by prefs.autoplayVideos.flow.collectAsState()
    val muted by prefs.muteVideos.flow.collectAsState()
    val url = post.fileUrl ?: post.sampleUrl
    if (url == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Log in to watch this video", color = Color.White)
        }
        return
    }
    val player = remember(url) {
        val source = DefaultHttpDataSource.Factory()
            .setUserAgent(SankakuApi.USER_AGENT)
            .setDefaultRequestProperties(mapOf("Referer" to "${SankakuApi.SITE}/"))
            .setAllowCrossProtocolRedirects(true)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(source))
            .build().apply {
                setMediaItem(MediaItem.fromUri(url))
                repeatMode = Player.REPEAT_MODE_ONE
                prepare()
            }
    }
    LaunchedEffect(active, autoplay) { player.playWhenReady = active && autoplay }
    LaunchedEffect(muted) { player.volume = if (muted) 0f else 1f }
    DisposableEffect(player) { onDispose { player.release() } }
    Box(Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    this.player = player
                    useController = true
                    setControllerVisibilityListener(PlayerView.ControllerVisibilityListener { onTap() })
                }
            },
            update = { it.player = player },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun InfoSheet(post: Post, onDismiss: () -> Unit) {
    val app = EnjoyerApp.app
    var tags by remember(post.id) { mutableStateOf(post.tags) }
    var loading by remember(post.id) { mutableStateOf(true) }
    LaunchedEffect(post.id) {
        runCatching { app.api.tags(post.id) }.onSuccess { if (it.isNotEmpty()) tags = it }
        loading = false
    }
    // Names that only come as plain text are listed as General.
    val all = remember(tags, post.tagNames) {
        val known = tags.map { it.tagName }.toSet()
        tags + post.tagNames.filter { it !in known }.map { Tag(tagNameRaw = it) }
    }
    val order = listOf(1, 2, 3, 4, 5, 8, 9, 0)
    val grouped = remember(all) { all.groupBy { it.type }.toSortedMap(compareBy<Int> { order.indexOf(it).let { i -> if (i < 0) 99 else i } }) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            val size = post.fileSize?.let { "%.1f MB".format(it / 1_048_576.0) } ?: ""
            Text("${post.width} × ${post.height}  ${post.ext.uppercase()}  $size", style = MaterialTheme.typography.bodyMedium)
            Text(
                "♥ ${post.favCount}   ★ ${post.totalScore}   by ${post.author?.displayName ?: post.author?.name ?: "?"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Text(
                "Tap a tag to search it. Hold it to favorite or block it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
            )
            if (loading) CircularProgressIndicator(Modifier.padding(8.dp).height(20.dp))
            grouped.forEach { (_, list) ->
                Label(list.first().typeName)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    list.forEach { TagChip(it, onDismiss) }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TagChip(tag: Tag, closeSheet: () -> Unit) {
    val nav = LocalNav.current
    val prefs = EnjoyerApp.app.prefs
    val favorites by prefs.favoriteTags.flow.collectAsState()
    val blocked by prefs.blockedTags.flow.collectAsState()
    var menu by remember { mutableStateOf(false) }
    val name = tag.tagName
    val starred = name in favorites
    val color = when (tag.type) {
        1 -> Color(0xFFFFB74D)
        3 -> Color(0xFFCE93D8)
        4 -> Color(0xFF81C784)
        2 -> Color(0xFFF06292)
        else -> MaterialTheme.colorScheme.onSurface
    }
    Box {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).combinedClickable(
                onClick = {
                    closeSheet()
                    nav.search(name)
                },
                onLongClick = { menu = true },
            ),
        ) {
            Text(
                (if (starred) "★ " else "") + name,
                color = if (name in blocked) MaterialTheme.colorScheme.outline else color,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (starred) "Remove from favorite tags" else "Add to favorite tags") },
                onClick = {
                    prefs.favoriteTags.value = if (starred) favorites - name else favorites + name
                    menu = false
                },
            )
            DropdownMenuItem(
                text = { Text(if (name in blocked) "Unblock tag" else "Block tag") },
                onClick = {
                    prefs.blockedTags.value = if (name in blocked) blocked - name else blocked + name
                    menu = false
                },
            )
        }
    }
}
