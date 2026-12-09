package io.github.ishadowx27.enjoyersan.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Post(
    val id: String,
    val rating: String = "s",
    val status: String = "active",
    val author: Author? = null,
    @SerialName("sample_url") val sampleUrl: String? = null,
    @SerialName("preview_url") val previewUrl: String? = null,
    @SerialName("file_url") val fileUrl: String? = null,
    @SerialName("preview_width") val previewWidth: Int? = null,
    @SerialName("preview_height") val previewHeight: Int? = null,
    val width: Int = 0,
    val height: Int = 0,
    @SerialName("file_size") val fileSize: Long? = null,
    @SerialName("file_ext") val fileExt: String? = null,
    @SerialName("file_type") val fileType: String? = null,
    @SerialName("is_favorited") val isFavorited: Boolean = false,
    @SerialName("fav_count") val favCount: Int = 0,
    @SerialName("total_score") val totalScore: Int = 0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val md5: String? = null,
    val source: String? = null,
    val tags: List<Tag> = emptyList(),
    @SerialName("tag_names") val tagNames: List<String> = emptyList(),
    @SerialName("video_duration") val videoDuration: Double? = null,
    @SerialName("has_notes") val hasNotes: Boolean = false,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("has_children") val hasChildren: Boolean = false,
    /** Your star rating of this post on Sankaku (1–5), if you gave one. */
    @SerialName("user_vote") val userVote: Int? = null,
    @SerialName("comment_count") val commentCount: Int = 0,
    /** When the post was uploaded (seconds), read from created_at. */
    val uploaded: Long? = null,
) {
    val isVideo: Boolean get() = fileType?.startsWith("video") == true
    val isGif: Boolean get() = fileType == "image/gif" || fileExt.equals("gif", ignoreCase = true)
    val isAnimated: Boolean get() = isVideo || isGif

    /** Every tag name on the post, lower case with underscores (the form searches use). */
    val allTagNames: List<String>
        get() = tagNames.ifEmpty { tags.map { it.tagName } }

    /** Aspect ratio for the preview tile. */
    val aspect: Float
        get() {
            val w = previewWidth ?: width
            val h = previewHeight ?: height
            return if (w > 0 && h > 0) (w.toFloat() / h).coerceIn(0.33f, 3f) else 0.75f
        }

    /** File extension for the original. */
    val ext: String
        get() = fileExt?.lowercase()
            ?: fileUrl?.substringBefore('?')?.substringAfterLast('.', "")?.lowercase()?.ifBlank { null }
            ?: "jpg"
}

@Serializable
data class Author(
    val id: String? = null,
    val name: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val avatar: String? = null,
)

/** A translation note: a box on the original picture with text in it. */
data class Note(val x: Float, val y: Float, val w: Float, val h: Float, val body: String)

@Serializable
data class Tag(
    val id: String? = null,
    val name: String? = null,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("name_ja") val nameJa: String? = null,
    val type: Int = 0,
    val count: Int = 0,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("tagName") val tagNameRaw: String? = null,
) {
    /** The searchable form: lower case with underscores. */
    val tagName: String
        get() = (tagNameRaw ?: name ?: nameEn ?: "").trim().lowercase().replace(' ', '_')

    val label: String get() = nameEn ?: name ?: tagName.replace('_', ' ')

    val typeName: String
        get() = when (type) {
            1 -> "Artist"
            2 -> "Studio"
            3 -> "Copyright"
            4 -> "Character"
            5 -> "Genre"
            8 -> "Medium"
            9 -> "Meta"
            else -> "General"
        }
}

@Serializable
data class PostPageMeta(val next: String? = null, val prev: String? = null)

@Serializable
data class PostPage(val meta: PostPageMeta = PostPageMeta(), val data: List<Post> = emptyList())

@Serializable
data class GithubAsset(
    val name: String,
    @SerialName("browser_download_url") val url: String,
    val size: Long = 0,
)

@Serializable
data class GithubRelease(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String,
    val assets: List<GithubAsset> = emptyList(),
)
