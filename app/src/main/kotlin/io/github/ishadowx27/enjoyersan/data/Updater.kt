package io.github.ishadowx27.enjoyersan.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import io.github.ishadowx27.enjoyersan.BuildConfig
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Updates come only from EnjoyerSAN's own GitHub releases. */
class Updater(private val context: Context, private val http: OkHttpClient, private val api: SankakuApi) {

    val currentVersion: String get() = BuildConfig.VERSION_NAME

    /** Returns the newest release if it is not the version you have, else null. */
    suspend fun check(): GithubRelease? = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://api.github.com/repos/$REPO/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .build()
        val body = http.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Update check failed (${resp.code})")
            resp.body?.string().orEmpty()
        }
        val release = api.json.decodeFromString(GithubRelease.serializer(), body)
        if (release.tagName.removePrefix("v") == currentVersion) null else release
    }

    fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission() {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Downloads the release's APK, reporting progress 0..1, then opens Android's installer. */
    suspend fun downloadAndInstall(release: GithubRelease, progress: (Float) -> Unit) {
        val asset = release.assets.firstOrNull { it.name.endsWith(".apk") } ?: throw IOException("This release has no APK")
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "update").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val out = File(dir, "EnjoyerSAN-update.apk")
            http.newCall(Request.Builder().url(asset.url).build()).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Download failed (${resp.code})")
                val body = resp.body ?: throw IOException("Empty download")
                val total = body.contentLength().takeIf { it > 0 } ?: asset.size
                body.byteStream().use { input ->
                    out.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            if (total > 0) progress((done.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            out
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    companion object {
        const val REPO = "ishadowx27/EnjoyerSAN"
    }
}
