package dev.marzahn.sankaku.api

import dev.marzahn.sankaku.api.dto.PostDto

/** No longer filters content. All posts available on the site are shown. */
object YouthGuard {
  fun allows(post: PostDto): Boolean = true
}
