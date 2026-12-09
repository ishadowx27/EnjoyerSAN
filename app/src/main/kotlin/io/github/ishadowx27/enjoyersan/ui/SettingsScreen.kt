package io.github.ishadowx27.enjoyersan.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import io.github.ishadowx27.enjoyersan.EnjoyerApp
import io.github.ishadowx27.enjoyersan.data.Setting
import io.github.ishadowx27.enjoyersan.data.Updater
import kotlinx.coroutines.launch

enum class Section(val title: String, val summary: String) {
    Account("Account", "Sankaku login"),
    Look("Look & layout", "Ribbons, columns, left-handed layout"),
    Browsing("Browsing & viewer", "Ratings shown, videos, picture quality"),
    Filters("Blocking & filters", "Blocked tags, Sankaku blacklist import"),
    Downloads("Downloads", "Save folder and file names"),
    Updates("Updates", "Check for new versions"),
    About("About", "Version and license"),
}

@Composable
fun SettingsScreen() {
    val nav = LocalNav.current
    Scaffold(topBar = { SubTopBar("Settings") }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            Section.entries.forEach { s ->
                Row(
                    Modifier.fillMaxWidth().clickable { nav.push(Route.SettingsSection(s)) }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(s.title, style = MaterialTheme.typography.titleMedium)
                        Text(s.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun SettingsSectionScreen(section: Section, onCheckUpdate: () -> Unit) {
    Scaffold(topBar = { SubTopBar(section.title) }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            when (section) {
                Section.Account -> AccountSettings()
                Section.Look -> LookSettings()
                Section.Browsing -> BrowsingSettings()
                Section.Filters -> FilterSettings()
                Section.Downloads -> DownloadSettings()
                Section.Updates -> UpdateSettings(onCheckUpdate)
                Section.About -> AboutSettings()
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, setting: Setting<Boolean>, summary: String? = null) {
    val v by setting.flow.collectAsState()
    Row(
        Modifier.fillMaxWidth().clickable { setting.value = !v }.padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            if (summary != null) Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = v, onCheckedChange = { setting.value = it })
    }
}

@Composable
private fun SliderRow(title: String, setting: Setting<Int>, range: IntRange) {
    val v by setting.flow.collectAsState()
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("$title: $v")
        Slider(
            value = v.toFloat(),
            onValueChange = { setting.value = it.toInt() },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
private fun AccountSettings() {
    val nav = LocalNav.current
    val session = EnjoyerApp.app.session
    val user by session.user.collectAsState()
    Column(Modifier.padding(16.dp)) {
        if (user == null) {
            Text("Not logged in.")
            Button(onClick = { nav.push(Route.Login) }, modifier = Modifier.padding(top = 12.dp)) { Text("Log in") }
        } else {
            Text("Logged in as $user")
            OutlinedButton(onClick = { session.clear() }, modifier = Modifier.padding(top = 12.dp)) { Text("Log out") }
        }
    }
    Hint("Your password stays on this phone, locked with Android's keystore. It is only sent to Sankaku to log in again when your session expires.")
}

@Composable
private fun LookSettings() {
    val p = EnjoyerApp.app.prefs
    SwitchRow("Left-handed layout", p.leftHanded, "Buttons move to the left side")
    SwitchRow("Rating ribbons on previews", p.ribbons, "Green safe, yellow questionable, red explicit")
    SwitchRow("Play corner on videos and GIFs", p.playCorner, "A blue ▶ triangle in the top-left corner")
    SliderRow("Ribbon size", p.ribbonSize, 8..28)
    SliderRow("Columns", p.gridColumns, 1..5)
}

@Composable
private fun BrowsingSettings() {
    val p = EnjoyerApp.app.prefs
    Label("Ratings shown", Modifier.padding(start = 16.dp))
    SwitchRow("Safe", p.showSafe)
    SwitchRow("Questionable", p.showQuestionable)
    SwitchRow("Explicit", p.showExplicit)
    Label("Viewer", Modifier.padding(start = 16.dp))
    SwitchRow("Show originals in the viewer", p.originalInViewer, "Sharper but slower; off shows Sankaku's large preview")
    Hint("Videos (MP4, WebM) only play when you tap ▶, so nothing starts with sound by surprise. GIFs and other silent animations play on their own.")
    SwitchRow("Start videos muted", p.muteVideos)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSettings() {
    val app = EnjoyerApp.app
    val p = app.prefs
    val blocked by p.blockedTags.flow.collectAsState()
    val user by app.session.user.collectAsState()
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }

    Hint("Posts with a blocked tag are hidden everywhere. An entry with several tags (\"tag1 tag2\") hides posts that have all of them.")
    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("tag to block") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                val t = text.trim().lowercase().replace(Regex("\\s+"), " ")
                if (t.isNotEmpty()) p.blockedTags.value = blocked + t
                text = ""
            }),
        )
        Button(
            onClick = {
                val t = text.trim().lowercase().replace(Regex("\\s+"), " ")
                if (t.isNotEmpty()) p.blockedTags.value = blocked + t
                text = ""
            },
            modifier = Modifier.padding(start = 8.dp),
        ) { Text("Block") }
    }
    if (user != null) {
        OutlinedButton(
            enabled = !importing,
            onClick = {
                importing = true
                scope.launch {
                    try {
                        val list = app.api.blacklist()
                        p.blockedTags.value = p.blockedTags.value + list.map { it.lowercase() }
                        toast("Imported ${list.size} entries from your Sankaku blacklist")
                    } catch (e: Exception) {
                        toast(e.message ?: "Import failed")
                    } finally {
                        importing = false
                    }
                }
            },
            modifier = Modifier.padding(16.dp),
        ) { Text(if (importing) "Importing…" else "Import my Sankaku blacklist") }
    }
    FlowRow(
        Modifier.padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        blocked.sorted().forEach { tag ->
            InputChip(
                selected = false,
                onClick = { p.blockedTags.value = blocked - tag },
                label = { Text(tag) },
                trailingIcon = { Icon(Icons.Filled.Close, "Unblock") },
            )
        }
    }
    Hint("Always on: questionable and explicit posts tagged as showing children (loli, shota and similar) are never shown or saved.")
}

@Composable
private fun DownloadSettings() {
    val app = EnjoyerApp.app
    val p = app.prefs
    val folder by p.saveFolder.flow.collectAsState()
    val pattern by p.fileNamePattern.flow.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) app.downloader.setFolder(uri)
    }
    Column(Modifier.padding(16.dp)) {
        Text("Save folder: ${if (folder == null) "not chosen yet" else app.downloader.folderName() ?: "chosen"}")
        Button(onClick = { picker.launch(folder?.let(Uri::parse)) }, modifier = Modifier.padding(top = 8.dp)) {
            Text(if (folder == null) "Choose folder" else "Change folder")
        }
    }
    Label("File names", Modifier.padding(start = 16.dp))
    listOf("Post ID (wvaem4EJmaz.png)", "Post ID + artist (wvaem4EJmaz_artist.png)", "MD5 hash (8311f5….png)").forEachIndexed { i, label ->
        Row(
            Modifier.fillMaxWidth().clickable { p.fileNamePattern.value = i }.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = pattern == i, onClick = { p.fileNamePattern.value = i })
            Text(label)
        }
    }
    Hint("Hold any preview, or tap its ↓ arrow, to save the original. Videos and GIFs are saved as their original files.")
}

@Composable
private fun UpdateSettings(onCheckUpdate: () -> Unit) {
    val app = EnjoyerApp.app
    SwitchRow("Check for updates when the app starts", app.prefs.checkUpdatesOnStart)
    Column(Modifier.padding(16.dp)) {
        Text("You have version ${app.updater.currentVersion}")
        Button(onClick = onCheckUpdate, modifier = Modifier.padding(top = 8.dp)) { Text("Check now") }
    }
}

@Composable
private fun AboutSettings() {
    val context = LocalContext.current
    Column(Modifier.padding(16.dp)) {
        Text("EnjoyerSAN ${EnjoyerApp.app.updater.currentVersion}", style = MaterialTheme.typography.titleMedium)
        Text("A Sankaku client for Android by ishadowx27.", modifier = Modifier.padding(top = 4.dp))
        Text(
            "Free software under the GNU General Public License v3.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(top = 8.dp),
        )
        OutlinedButton(
            onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${Updater.REPO}")))
            },
            modifier = Modifier.padding(top = 12.dp),
        ) { Text("Open on GitHub") }
    }
}

@Composable
fun LoginScreen() {
    val nav = LocalNav.current
    val app = EnjoyerApp.app
    val scope = rememberCoroutineScope()
    var login by remember { mutableStateOf(app.session.login ?: "") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy || login.isBlank() || password.isBlank()) return
        busy = true
        error = null
        scope.launch {
            try {
                val user = app.api.login(login.trim(), password)
                toast("Logged in as $user")
                nav.back()
            } catch (e: Exception) {
                error = e.message ?: "Login failed"
            } finally {
                busy = false
            }
        }
    }

    Scaffold(topBar = { SubTopBar("Log in to Sankaku") }) { pad ->
        Column(Modifier.padding(pad).padding(16.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = login,
                onValueChange = { login = it },
                label = { Text("Username or email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { submit() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Logging in…" else "Log in")
            }
        }
    }
}
