package io.github.ishadowx27.enjoyersan.data

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Saves originals into the folder you picked once. */
class Downloader(
    private val context: Context,
    private val http: OkHttpClient,
    private val prefs: Prefs,
    private val api: SankakuApi,
) {
    fun hasFolder(): Boolean {
        val uri = prefs.saveFolder.value ?: return false
        val granted = context.contentResolver.persistedUriPermissions.any { it.uri.toString() == uri && it.isWritePermission }
        return granted && DocumentFile.fromTreeUri(context, Uri.parse(uri))?.canWrite() == true
    }

    fun folderName(): String? {
        val uri = prefs.saveFolder.value ?: return null
        return DocumentFile.fromTreeUri(context, Uri.parse(uri))?.name
    }

    fun setFolder(uri: Uri) {
        val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        context.contentResolver.takePersistableUriPermission(uri, flags)
        prefs.saveFolder.value = uri.toString()
    }

    fun fileName(post: Post): String {
        val base = when (prefs.fileNamePattern.value) {
            1 -> {
                val artist = post.tags.firstOrNull { it.type == 1 }?.tagName
                if (artist != null) "${post.id}_${sanitize(artist)}" else post.id
            }
            2 -> post.md5 ?: post.id
            else -> post.id
        }
        return "$base.${post.ext}"
    }

    /** Downloads the original file. Returns the saved file name. */
    suspend fun save(post: Post): String = withContext(Dispatchers.IO) {
        if (!Filters.youthGuard(post)) throw IOException("This post can't be saved.")
        val folder = prefs.saveFolder.value?.let { DocumentFile.fromTreeUri(context, Uri.parse(it)) }
            ?: throw IOException("Pick a save folder first")
        // Links expire after a while, so fetch a fresh one when needed.
        val url = post.fileUrl ?: api.post(post.id)?.fileUrl
            ?: throw IOException("Sankaku doesn't give this original (log in to see it)")
        val name = fileName(post)
        folder.findFile(name)?.let { if (it.length() > 0) return@withContext name else it.delete() }
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(post.ext) ?: "application/octet-stream"
        val file = folder.createFile(mime, name) ?: throw IOException("Can't write to the save folder")
        try {
            http.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Download failed (${resp.code})")
                val body = resp.body ?: throw IOException("Empty download")
                context.contentResolver.openOutputStream(file.uri)?.use { out ->
                    body.byteStream().copyTo(out)
                } ?: throw IOException("Can't write to the save folder")
            }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        name
    }

    private fun sanitize(s: String) = s.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60)
}
