package io.github.ishadowx27.enjoyersan

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.disk.directory
import io.github.ishadowx27.enjoyersan.data.Downloader
import io.github.ishadowx27.enjoyersan.data.Filters
import io.github.ishadowx27.enjoyersan.data.Library
import io.github.ishadowx27.enjoyersan.data.Post
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import io.github.ishadowx27.enjoyersan.data.Prefs
import io.github.ishadowx27.enjoyersan.data.SankakuApi
import io.github.ishadowx27.enjoyersan.data.Session
import io.github.ishadowx27.enjoyersan.data.Updater
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

class EnjoyerApp : Application(), SingletonImageLoader.Factory {

    lateinit var prefs: Prefs
    lateinit var session: Session
    lateinit var http: OkHttpClient
    lateinit var api: SankakuApi
    lateinit var filters: Filters
    lateinit var downloader: Downloader
    lateinit var updater: Updater
    lateinit var library: Library

    /** Work that keeps going when you leave a screen (like "save all"). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    /** The running or last "save all" job, shown as a pop-up. */
    var batch by mutableStateOf<Downloader.BatchProgress?>(null)
    private var batchJob: Job? = null

    fun startBatch(posts: List<Post>, zipName: String?) {
        if (batchJob?.isActive == true) {
            toastApp("A save is already running")
            return
        }
        batch = Downloader.BatchProgress(0, posts.size, 0, false, zipName ?: "")
        batchJob = scope.launch {
            try {
                downloader.saveAll(posts, zipName) { p -> scope.launch { batch = p } }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                batch = null
                toastApp(e.message ?: "Saving failed")
            }
        }
    }

    fun cancelBatch() {
        batchJob?.cancel()
        batch = null
    }

    private fun toastApp(text: String) = android.widget.Toast.makeText(this, text, android.widget.Toast.LENGTH_SHORT).show()

    override fun onCreate() {
        super.onCreate()
        app = this
        prefs = Prefs(this)
        session = Session(this)
        http = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request()
                val b = req.newBuilder()
                if (req.header("User-Agent") == null) b.header("User-Agent", SankakuApi.USER_AGENT)
                // Sankaku's picture servers expect to be opened from the site.
                if (req.url.host.endsWith("sankakucomplex.com") && req.header("Referer") == null) {
                    b.header("Referer", "${SankakuApi.SITE}/")
                }
                chain.proceed(b.build())
            }
            .build()
        api = SankakuApi(http, session)
        filters = Filters(prefs)
        downloader = Downloader(this, http, prefs, api)
        updater = Updater(this, http, api)
        library = Library(this)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { http }))
                add(AnimatedImageDecoder.Factory())
            }
            .crossfade(220)
            .memoryCache { coil3.memory.MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
            .diskCache {
                coil3.disk.DiskCache.Builder()
                    .directory(cacheDir.resolve("images"))
                    .maxSizeBytes(512L * 1024 * 1024)
                    .build()
            }
            .build()

    companion object {
        lateinit var app: EnjoyerApp
            private set
    }
}
