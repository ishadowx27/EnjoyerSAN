package io.github.ishadowx27.enjoyersan.data

/** Decides which posts are shown. */
class Filters(private val prefs: Prefs) {

    fun visible(post: Post): Boolean {
        if (post.status != "active" && post.fileUrl == null && post.previewUrl == null) return false
        if (!youthGuard(post)) return false
        when (post.rating) {
            "s" -> if (!prefs.showSafe.value) return false
            "q" -> if (!prefs.showQuestionable.value) return false
            "e" -> if (!prefs.showExplicit.value) return false
        }
        val blocked = prefs.blockedTags.value
        if (blocked.isEmpty()) return true
        val tags = post.allTagNames.toHashSet()
        // A blocked entry with several words blocks posts that have all of them.
        return blocked.none { entry ->
            val parts = entry.trim().lowercase().split(' ').filter { it.isNotBlank() }
            parts.isNotEmpty() && parts.all { it in tags }
        }
    }

    companion object {
        /**
         * Always on, not a setting: sexual or suggestive posts (rating q or e) that are tagged as
         * showing children or child-like characters are never shown or saved.
         */
        private val youthTags = setOf(
            "loli", "lolicon", "shota", "shotacon", "toddler", "child", "children", "kid", "juvenile",
            "young", "younger", "teenage", "teenager", "underage", "aged_down", "petite_(loli)", "minor",
        )

        fun youthGuard(post: Post): Boolean {
            if (post.rating == "s") return true
            return post.allTagNames.none { it in youthTags }
        }
    }
}
