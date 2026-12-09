package dev.marzahn.sankaku.api

import dev.marzahn.sankaku.api.dto.PostDto

/**
 * EnjoyerSAN: always on, not a setting. Sexual or suggestive posts (rating q or e) tagged as
 * showing children or child-like characters are never shown, opened or saved.
 */
object YouthGuard {
  private val youthTags = setOf(
    "loli", "lolicon", "shota", "shotacon", "toddler", "child", "children", "kid", "juvenile",
    "young", "younger", "teenage", "teenager", "underage", "aged_down", "minor",
  )

  fun allows(post: PostDto): Boolean {
    if (post.rating == "s" || post.rating == "g") return true
    return post.tagNames.none { it.lowercase() in youthTags }
  }
}
