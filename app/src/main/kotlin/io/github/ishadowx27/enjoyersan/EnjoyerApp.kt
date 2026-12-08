package io.github.ishadowx27.enjoyersan

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import io.github.ishadowx27.enjoyersan.data.Downloader
import io.github.ishadowx27.enjoyersan.data.Filters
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
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { http }))
                add(AnimatedImageDecoder.Factory())
            }
            .crossfade(true)
            .build()

    companion object {
        lateinit var app: EnjoyerApp
            private set
    }
}
