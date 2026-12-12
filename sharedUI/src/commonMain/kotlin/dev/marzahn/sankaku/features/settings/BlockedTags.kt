package dev.marzahn.sankaku.features.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.marzahn.sankaku.BLOCKED_FILE
import dev.marzahn.sankaku.api.LocalBlocks
import dev.marzahn.sankaku.data.TextFile
import org.koin.compose.koinInject

internal const val BlockedTagsHelp =
  "Posts with any of these tags are hidden everywhere, right away. As many as you like; they stay on this phone. " +
    "To block from a post, open a tag's menu and choose Block tag. Use underscores for one tag (blue_sky); " +
    "words with spaces (tag1 tag2) hide only posts that have all of them."

/** EnjoyerSAN: your own blocked tags, with no limit. */
@Composable
internal fun BlockedTagsSettings(file: TextFile = koinInject(BLOCKED_FILE)) {
  LocalBlocks.attach(file)
  val blocked by LocalBlocks.tags.collectAsState()
  val hiddenRatings by LocalBlocks.hiddenRatings.collectAsState()
  // Switch a rating off and its posts disappear everywhere (all three off: nothing shows, for privacy).
  SwitchRow("Show safe posts", null, "s" !in hiddenRatings, { LocalBlocks.setRatingShown("s", it) })
  SwitchRow("Show questionable posts", null, "q" !in hiddenRatings, { LocalBlocks.setRatingShown("q", it) })
  SwitchRow(
    "Show explicit posts",
    "Turn these off before using the app around others. With all three off, no posts show anywhere.",
    "e" !in hiddenRatings,
    { LocalBlocks.setRatingShown("e", it) },
  )
  var text by remember { mutableStateOf("") }
  fun add() {
    if (text.isNotBlank()) LocalBlocks.block(text)
    text = ""
  }
  Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(BlockedTagsHelp, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        singleLine = true,
        placeholder = { Text("Tag to block") },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { add() }),
        modifier = Modifier.weight(1f),
      )
      FilledTonalButton(onClick = { add() }) { Text("Block") }
    }
    if (blocked.isEmpty()) {
      Text("No blocked tags yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    blocked.sorted().forEach { tag ->
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(tag.replace('_', ' '), modifier = Modifier.weight(1f))
        TextButton(onClick = { LocalBlocks.unblock(tag) }) { Text("Unblock") }
      }
    }
  }
}
