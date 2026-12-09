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
        val folder = folder() ?: throw IOException("Pick a save folder first")
        val name = fileName(post)
        folder.findFile(name)?.let { if (it.length() > 0) return@withContext name else it.delete() }
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(post.ext) ?: "application/octet-stream"
        val file = folder.createFile(mime, name) ?: throw IOException("Can't write to the save folder")
        try {
            val out = context.contentResolver.openOutputStream(file.uri) ?: throw IOException("Can't write to the save folder")
            out.use { stream -> fetchOriginal(post) { it.copyTo(stream) } }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        name
    }

    private fun folder(): DocumentFile? = prefs.saveFolder.value?.let { DocumentFile.fromTreeUri(context, Uri.parse(it)) }

    /**
     * Opens the original and hands its bytes to [write]. Picture links expire after a few hours,
     * so if a stored link no longer works, a fresh one is fetched and tried once more.
     */
    private suspend fun fetchOriginal(post: Post, write: (java.io.InputStream) -> Unit) {
        val first = post.fileUrl
        if (first != null) {
            val ok = http.newCall(Request.Builder().url(first).build()).execute().use { resp ->
                if (resp.isSuccessful) {
                    write(resp.body?.byteStream() ?: throw IOException("Empty download"))
                    true
                } else if (resp.code in listOf(401, 403, 404, 410)) {
                    false
                } else {
                    throw IOException("Download failed (${resp.code})")
                }
            }
            if (ok) return
        }
        val fresh = api.post(post.id)?.fileUrl ?: throw IOException("Sankaku doesn't give this original (log in to see it)")
        http.newCall(Request.Builder().url(fresh).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Download failed (${resp.code})")
            write(resp.body?.byteStream() ?: throw IOException("Empty download"))
        }
    }

    /** Progress of a "save all" job, for the progress pop-up. */
    data class BatchProgress(val done: Int, val total: Int, val failed: Int, val finished: Boolean, val target: String)

    /**
     * Saves many posts, either into one ZIP file named after the search or as separate files.
     * Posts already in the folder are skipped when saving as files.
     */
    suspend fun saveAll(
        posts: List<Post>,
        zipName: String?,
        progress: (BatchProgress) -> Unit,
    ): BatchProgress = withContext(Dispatchers.IO) {
        val list = posts.filter { Filters.youthGuard(it) }.distinctBy { it.id }
        val folder = folder() ?: throw IOException("Pick a save folder first")
        var done = 0
        var failed = 0
        val target: String
        if (zipName != null) {
            val name = sanitize(zipName).ifBlank { "EnjoyerSAN" } + ".zip"
            target = name
            folder.findFile(name)?.delete()
            val file = folder.createFile("application/zip", name) ?: throw IOException("Can't write to the save folder")
            val stream = context.contentResolver.openOutputStream(file.uri) ?: throw IOException("Can't write to the save folder")
            java.util.zip.ZipOutputStream(stream.buffered()).use { zip ->
                // Pictures and videos are already compressed; storing them is faster and the same size.
                zip.setLevel(java.util.zip.Deflater.NO_COMPRESSION)
                for (post in list) {
                    try {
                        val bytes = java.io.ByteArrayOutputStream()
                        fetchOriginal(post) { it.copyTo(bytes) }
                        zip.putNextEntry(java.util.zip.ZipEntry(fileName(post)))
                        bytes.writeTo(zip)
                        zip.closeEntry()
                    } catch (e: Exception) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        failed++
                    }
                    done++
                    progress(BatchProgress(done, list.size, failed, false, target))
                }
            }
        } else {
            target = folderName() ?: "your folder"
            for (post in list) {
                try {
                    save(post)
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    failed++
                }
                done++
                progress(BatchProgress(done, list.size, failed, false, target))
            }
        }
        BatchProgress(done, list.size, failed, true, target).also(progress)
    }

    private fun sanitize(s: String) = s.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(60)
}
