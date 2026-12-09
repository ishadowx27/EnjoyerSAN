package dev.marzahn.sankaku.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.marzahn.sankaku.APP_VERSION
import dev.marzahn.sankaku.platformInstallUpdate
import dev.marzahn.sankaku.platformInstallsUpdates
import dev.marzahn.sankaku.platformOpenUrl
import dev.marzahn.sankaku.ui.components.UPDATE_AVAILABLE_DOT
import dev.marzahn.sankaku.update.AvailableUpdate
import dev.marzahn.sankaku.update.UpdateCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

internal const val CHECK_FOR_UPDATES = "Check for updates"

internal const val CheckForUpdatesHelp = "Once a day, asks GitHub whether a newer version exists."

internal fun updateAvailableLabel(update: AvailableUpdate): String = "$UPDATE_AVAILABLE_DOT · ${update.version}"

/**
 * Updates: check now, and install a new version from inside the app (EnjoyerSAN downloads the APK
 * from its GitHub release and opens Android's installer).
 */
@Composable
internal fun UpdatesRows(updates: UpdateCheck = koinInject(), open: (String) -> Unit = ::platformOpenUrl) {
  val enabled by updates.enabled.collectAsStateWithLifecycle()
  val available by updates.available.collectAsStateWithLifecycle()
  val scope = rememberCoroutineScope()
  var status by remember { mutableStateOf<String?>(null) }
  var busy by remember { mutableStateOf(false) }

  SwitchRow(CHECK_FOR_UPDATES, CheckForUpdatesHelp, enabled, updates::setEnabled)
  ActionRow(
    if (busy && available == null) "Checking…" else "Check now",
    help = status ?: "You have version $APP_VERSION",
    onClick = {
      if (busy) return@ActionRow
      busy = true
      scope.launch {
        val reached = updates.checkNow()
        status = when {
          !reached -> "Couldn't reach GitHub"
          updates.available.value == null -> "You have the latest version ($APP_VERSION)"
          else -> null
        }
        busy = false
      }
    },
  )
  available?.let { update ->
    val apk = update.apkUrl
    if (platformInstallsUpdates && apk != null) {
      ActionRow(
        if (busy) status ?: "Downloading…" else "Install update ${update.version}",
        help = "Downloads the new version and opens Android's installer. Your data stays.",
        onClick = {
          if (busy) return@ActionRow
          busy = true
          status = "Downloading…"
          scope.launch {
            try {
              platformInstallUpdate(apk) { p -> status = "Downloading… ${(p * 100).toInt()}%" }
              status = null
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              status = e.message ?: "Update failed"
            } finally {
              busy = false
            }
          }
        },
      )
    }
    ActionRow(updateAvailableLabel(update), help = "Opens the release page", onClick = { open(update.url) })
  }
}
