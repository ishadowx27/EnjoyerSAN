package dev.marzahn.sankaku.api

import dev.marzahn.sankaku.api.dto.PostDto
import dev.marzahn.sankaku.data.TextFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * EnjoyerSAN: your own blocked tags, kept on the phone. No limit on how many, and separate from
 * the Sankaku account blacklist (which has a rule limit). Posts with a blocked tag are hidden
 * everywhere, at once. An entry with several words ("tag1 tag2") hides posts that have all of them.
 */
object LocalBlocks {
  private val _tags = MutableStateFlow<Set<String>>(emptySet())
  val tags: StateFlow<Set<String>> = _tags.asStateFlow()

  /** Ratings switched off in Settings ("s", "q", "e"): their posts are hidden everywhere. */
  private val _hiddenRatings = MutableStateFlow<Set<String>>(emptySet())
  val hiddenRatings: StateFlow<Set<String>> = _hiddenRatings.asStateFlow()
  private var file: TextFile? = null

  fun attach(file: TextFile) {
    if (this.file != null) return
    this.file = file
    val lines = file.read().orEmpty().lines()
    _hiddenRatings.value = lines.filter { it.startsWith(RATING_LINE) }.map { it.removePrefix(RATING_LINE).trim() }.toSet()
    _tags.value = lines.filterNot { it.startsWith(RATING_LINE) }.map { normalize(it) }.filter { it.isNotEmpty() }.toSet()
  }

  /** Lower case; words separated by single spaces (one tag uses underscores, like on Sankaku). */
  fun normalize(tag: String): String = tag.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")

  fun isBlocked(tag: String): Boolean = normalize(tag) in _tags.value

  fun block(tag: String) = set(_tags.value + normalize(tag))

  fun unblock(tag: String) = set(_tags.value - normalize(tag))

  fun toggle(tag: String): Boolean {
    val now = !isBlocked(tag)
    if (now) block(tag) else unblock(tag)
    return now
  }

  private fun set(value: Set<String>) {
    _tags.value = value.filter { it.isNotEmpty() }.toSet()
    save()
  }

  fun showsRating(rating: String): Boolean = rating !in _hiddenRatings.value

  fun setRatingShown(rating: String, shown: Boolean) {
    _hiddenRatings.value = if (shown) _hiddenRatings.value - rating else _hiddenRatings.value + rating
    save()
  }

  private fun save() {
    val lines = _hiddenRatings.value.sorted().map { "$RATING_LINE$it" } + _tags.value.sorted()
    runCatching { file?.write(lines.joinToString("\n")) }
  }

  private const val RATING_LINE = "!hide-rating:"

  /** Sankaku's rating letter: s (safe; older posts say g), q, e. */
  private fun ratingOf(post: PostDto): String = when (post.rating?.lowercase()) {
    "q", "questionable" -> "q"
    "e", "explicit" -> "e"
    else -> "s"
  }

  fun allows(post: PostDto, blocked: Set<String> = _tags.value, hiddenRatings: Set<String> = _hiddenRatings.value): Boolean {
    if (hiddenRatings.isNotEmpty() && ratingOf(post) in hiddenRatings) return false
    if (blocked.isEmpty()) return true
    val names = post.tagNames.mapTo(HashSet()) { it.lowercase() }
    return blocked.none { entry ->
      val parts = entry.split(' ').filter { it.isNotEmpty() }
      parts.isNotEmpty() && parts.all { it in names }
    }
  }
}

/** Everything EnjoyerSAN never shows: the youth filter, then your blocked tags. */
internal fun shown(post: PostDto): Boolean = YouthGuard.allows(post) && LocalBlocks.allows(post)
