package io.github.ishadowx27.enjoyersan.ui

import android.view.ViewGroup
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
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

    LaunchedEffect(pager.currentPage, shown.size) {
        if (pager.currentPage >= shown.size - 5) feed.loadMore()
    }
    val current = shown.getOrNull(pager.currentPage)
    LaunchedEffect(current?.id) { current?.let { app.library.viewed(it) } }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (shown.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            HorizontalPager(state = pager, beyondViewportPageCount = 1, key = { shown.getOrNull(it)?.id ?: it }) { page ->
                val post = shown.getOrNull(page) ?: return@HorizontalPager
                if (post.isVideo) {
                    VideoPlayerBox(post, active = pager.currentPage == page, onTap = { chrome = !chrome })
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
            AnimatedVisibility(
                chrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(if (left) Alignment.BottomStart else Alignment.BottomEnd),
            ) {
                // A floating pill on the side of your thumb.
                Row(
                    Modifier.navigationBarsPadding().padding(16.dp).clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ratingLabel = when (post.rating) { "e" -> "Explicit"; "q" -> "Questionable"; else -> "Safe" }
                    if (!left) {
                        Text(
                            ratingLabel,
                            color = RatingColors.of(post.rating),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                    IconButton(onClick = { toggleFavorite(post, feed, nav) }) {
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
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                }
            }
        }
    }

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
fun VideoPlayerBox(post: Post, active: Boolean, onTap: () -> Unit) {
    val url = post.fileUrl ?: post.sampleUrl
    if (url == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Log in to watch this video", color = Color.White)
        }
        return
    }
    // Videos (MP4, WebM) never start by themselves, since they may have sound: tap ▶ to play.
    var started by remember(post.id) { mutableStateOf(false) }
    if (!started) {
        Box(
            Modifier.fillMaxSize().clickable { started = true },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = post.thumbUrl(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.size(72.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, "Play video", tint = Color.White, modifier = Modifier.size(44.dp))
            }
            post.videoDuration?.let { d ->
                Text(
                    "%d:%02d".format((d / 60).toInt(), (d % 60).toInt()),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        return
    }
    PlayingVideo(url, active, onTap)
}

@AndroidOptIn(UnstableApi::class)
@Composable
private fun PlayingVideo(url: String, active: Boolean, onTap: () -> Unit) {
    val context = LocalContext.current
    val muted by EnjoyerApp.app.prefs.muteVideos.flow.collectAsState()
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
    // Plays after your tap; pauses when you swipe to another post.
    LaunchedEffect(active) { player.playWhenReady = active }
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
