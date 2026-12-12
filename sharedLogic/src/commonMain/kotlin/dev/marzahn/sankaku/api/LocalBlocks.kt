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
  private var file: TextFile? = null

  fun attach(file: TextFile) {
    if (this.file != null) return
    this.file = file
    _tags.value = file.read().orEmpty().lines().map { normalize(it) }.filter { it.isNotEmpty() }.toSet()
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
    val clean = value.filter { it.isNotEmpty() }.toSet()
    _tags.value = clean
    runCatching { file?.write(clean.sorted().joinToString("\n")) }
  }

  fun allows(post: PostDto, blocked: Set<String> = _tags.value): Boolean {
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
