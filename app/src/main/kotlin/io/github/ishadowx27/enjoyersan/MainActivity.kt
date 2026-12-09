package io.github.ishadowx27.enjoyersan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.Alignment
import io.github.ishadowx27.enjoyersan.ui.LocalSnack
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ishadowx27.enjoyersan.data.GithubRelease
import io.github.ishadowx27.enjoyersan.ui.EnjoyerTheme
import io.github.ishadowx27.enjoyersan.ui.BatchDialog
import io.github.ishadowx27.enjoyersan.ui.DetailScreen
import io.github.ishadowx27.enjoyersan.ui.HistoryScreen
import io.github.ishadowx27.enjoyersan.ui.MainScreen
import io.github.ishadowx27.enjoyersan.ui.ProfileScreen
import io.github.ishadowx27.enjoyersan.ui.HomeState
import io.github.ishadowx27.enjoyersan.ui.LocalNav
import io.github.ishadowx27.enjoyersan.ui.LoginScreen
import io.github.ishadowx27.enjoyersan.ui.Navigator
import io.github.ishadowx27.enjoyersan.ui.ProvideSaver
import io.github.ishadowx27.enjoyersan.ui.ResultsScreen
import io.github.ishadowx27.enjoyersan.ui.Route
import io.github.ishadowx27.enjoyersan.ui.SearchScreen
import io.github.ishadowx27.enjoyersan.ui.SettingsScreen
import io.github.ishadowx27.enjoyersan.ui.SettingsSectionScreen
import io.github.ishadowx27.enjoyersan.ui.ViewerScreen
import io.github.ishadowx27.enjoyersan.ui.toast
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            EnjoyerTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
private fun AppRoot() {
    val app = EnjoyerApp.app
    val nav = remember { Navigator() }
    val home = remember { HomeState() }
    val scope = rememberCoroutineScope()
    val holder = rememberSaveableStateHolder()
    var dialog by remember { mutableStateOf<GithubRelease?>(null) }

    fun checkUpdate(manual: Boolean) {
        scope.launch {
            try {
                val release = app.updater.check()
                home.updateAvailable = release
                when {
                    release == null -> if (manual) toast("You have the latest version")
                    manual || app.prefs.skipVersion.value != release.tagName -> dialog = release
                }
            } catch (e: Exception) {
                if (manual) toast(e.message ?: "Update check failed")
            }
        }
    }

    LaunchedEffect(Unit) {
        if (app.prefs.checkUpdatesOnStart.value) checkUpdate(manual = false)
    }

    // Back always goes to the previous page; only Home's back leaves the app.
    BackHandler(enabled = nav.stack.size > 1) { nav.back() }

    val snack = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalNav provides nav, LocalSnack provides snack) {
      Box(Modifier.fillMaxSize()) {
        ProvideSaver {
            val route = nav.current
            holder.SaveableStateProvider(key = "${nav.stack.size}:${route.hashCode()}") {
                when (route) {
                    Route.Main -> MainScreen(home, onCheckUpdate = { checkUpdate(manual = true) })
                    is Route.Search -> SearchScreen(route.initial)
                    is Route.Results -> ResultsScreen(route.feed)
                    is Route.Detail -> DetailScreen(route.feed, route.start)
                    is Route.Viewer -> ViewerScreen(route.feed, route.start)
                    Route.Profile -> ProfileScreen(home)
                    Route.History -> HistoryScreen()
                    Route.Settings -> SettingsScreen()
                    is Route.SettingsSection -> SettingsSectionScreen(route.section, onCheckUpdate = { checkUpdate(manual = true) })
                    Route.Login -> LoginScreen()
                }
            }
        }
        // Above the bottom tabs, so Undo is easy to reach.
        SnackbarHost(
            snack,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 76.dp),
        )
      }
    }

    dialog?.let { release -> UpdateDialog(release, onDismiss = { dialog = null }) }
    BatchDialog()
}

@Composable
private fun UpdateDialog(release: GithubRelease, onDismiss: () -> Unit) {
    val app = EnjoyerApp.app
    val scope = rememberCoroutineScope()
    var progress by remember { mutableStateOf<Float?>(null) }
    AlertDialog(
        onDismissRequest = { if (progress == null) onDismiss() },
        title = { Text("EnjoyerSAN ${release.tagName} is out") },
        text = {
            Column {
                Text(
                    release.body?.trim().orEmpty().ifBlank { "A new version is ready." },
                    modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                )
                progress?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) }
            }
        },
        confirmButton = {
            TextButton(enabled = progress == null, onClick = {
                if (!app.updater.canInstall()) {
                    toast("Allow EnjoyerSAN to install apps, then tap Install update again")
                    app.updater.openInstallPermission()
                    return@TextButton
                }
                progress = 0f
                scope.launch {
                    try {
                        app.updater.downloadAndInstall(release) { p -> progress = p }
                        onDismiss()
                    } catch (e: Exception) {
                        toast(e.message ?: "Update failed")
                        progress = null
                    }
                }
            }) { Text("Install update") }
        },
        dismissButton = {
            TextButton(enabled = progress == null, onClick = {
                app.prefs.skipVersion.value = release.tagName
                onDismiss()
            }) { Text("Later") }
        },
    )
}
