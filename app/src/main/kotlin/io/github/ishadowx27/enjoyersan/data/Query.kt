package io.github.ishadowx27.enjoyersan.data

/**
 * A search, worked out mostly inside the app so it can have any number of terms.
 *
 * Only one tag (the rarest one you asked for) is sent to Sankaku; everything else is checked
 * here on each post. That is slower for rare combinations, but there is no limit on terms and
 * the results don't depend on how Sankaku's search treats them.
 *
 * Terms:
 *  - `tag` must be on the post, `-tag` must not be
 *  - `tag*` / `-tag*` match any tag starting with that text
 *  - `rating:s`, `rating:q`, `rating:e` (several allowed)
 *  - `type:image`, `type:video`, `type:gif`
 *  - `order:popularity` / `order:quality` choose Sankaku's sorting
 */
class Query(text: String) {
    val raw: String = text.trim().replace(Regex("\\s+"), " ")

    val includes = mutableListOf<String>()
    val excludes = mutableListOf<String>()
    val includePrefixes = mutableListOf<String>()
    val excludePrefixes = mutableListOf<String>()
    val ratings = mutableSetOf<String>()
    val types = mutableSetOf<String>()
    var order: String? = null
        private set

    init {
        raw.split(' ').filter { it.isNotBlank() }.forEach { word ->
            val t = word.lowercase()
            val neg = t.startsWith("-") && t.length > 1
            val body = if (neg) t.substring(1) else t
            when {
                body.startsWith("rating:") -> ratings += body.removePrefix("rating:").take(1)
                body.startsWith("type:") || body.startsWith("file_type:") -> types += body.substringAfter(':')
                body.startsWith("order:") -> order = body
                body.endsWith("*") && body.length > 1 -> (if (neg) excludePrefixes else includePrefixes) += body.dropLast(1)
                neg -> excludes += body
                else -> includes += body
            }
        }
    }

    val isEmpty: Boolean get() = raw.isEmpty()

    /** True when everything beyond the one tag sent to Sankaku is checked here. */
    val needsLocalCheck: Boolean
        get() = includes.size > 1 || excludes.isNotEmpty() || includePrefixes.isNotEmpty() ||
            excludePrefixes.isNotEmpty() || ratings.isNotEmpty() || types.isNotEmpty()

    /** What is sent to Sankaku: the given tag (the rarest include) and the sorting. */
    fun serverTags(anchor: String?): String = listOfNotNull(anchor, order).joinToString(" ")

    /**
     * Checks a post. [anchor] is the tag Sankaku already searched for, so it isn't checked again
     * (Sankaku also finds posts by a tag's other names, which the post's own list may not show).
     */
    fun matches(post: Post, anchor: String? = null): Boolean {
        val tags = post.allTagNames.toHashSet()
        if (tags.isEmpty()) return ratingAndTypeOk(post)
        if (includes.any { it != anchor && it !in tags }) return false
        if (excludes.any { it in tags }) return false
        if (includePrefixes.any { p -> tags.none { it.startsWith(p) } }) return false
        if (excludePrefixes.any { p -> tags.any { it.startsWith(p) } }) return false
        return ratingAndTypeOk(post)
    }

    private fun ratingAndTypeOk(post: Post): Boolean {
        if (ratings.isNotEmpty() && post.rating !in ratings) return false
        if (types.isNotEmpty()) {
            val type = when {
                post.isVideo -> "video"
                post.isGif -> "gif"
                else -> "image"
            }
            if (types.none { it == type || (it == "picture" && type == "image") }) return false
        }
        return true
    }
}
