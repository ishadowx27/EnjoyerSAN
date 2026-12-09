package io.github.ishadowx27.enjoyersan.data

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A setting that is saved on the phone and that screens can watch. */
class Setting<T>(
    private val prefs: SharedPreferences,
    private val key: String,
    private val default: T,
    private val read: SharedPreferences.(String, T) -> T,
    private val write: SharedPreferences.Editor.(String, T) -> Unit,
) {
    private val state = MutableStateFlow(prefs.read(key, default))
    val flow: StateFlow<T> = state.asStateFlow()
    var value: T
        get() = state.value
        set(v) {
            state.value = v
            prefs.edit().apply { write(key, v) }.apply()
        }
}

class Prefs(context: Context) {
    private val p = context.getSharedPreferences("enjoyersan", Context.MODE_PRIVATE)

    private fun bool(key: String, default: Boolean) =
        Setting(p, key, default, { k, d -> getBoolean(k, d) }, { k, v -> putBoolean(k, v) })

    private fun int(key: String, default: Int) =
        Setting(p, key, default, { k, d -> getInt(k, d) }, { k, v -> putInt(k, v) })

    private fun str(key: String) =
        Setting<String?>(p, key, null, { k, d -> getString(k, d) }, { k, v -> putString(k, v) })

    private fun set(key: String, default: Set<String> = emptySet()) =
        Setting(p, key, default, { k, d -> getStringSet(k, d)?.toSet() ?: d }, { k, v -> putStringSet(k, v) })

    // Look & layout
    val leftHanded = bool("left_handed", false)
    val ribbons = bool("ribbons", true)
    val playCorner = bool("play_corner", true)
    val ribbonSize = int("ribbon_size", 14)
    val gridColumns = int("grid_columns", 2)

    // Browsing
    val showSafe = bool("show_s", true)
    val showQuestionable = bool("show_q", true)
    val showExplicit = bool("show_e", true)
    val autoplayVideos = bool("autoplay_videos", true)
    val muteVideos = bool("mute_videos", false)
    val originalInViewer = bool("original_in_viewer", false)

    // Filters
    val blockedTags = set("blocked_tags")
    /** Tags (or whole searches) you follow; they make up Space and lead Home. */
    val followedTags = set("favorite_tags")
    val recentSearches = str("recent_searches")

    // Downloads
    val saveFolder = str("save_folder")
    val fileNamePattern = int("file_name_pattern", 0) // 0: id, 1: id_artist, 2: md5

    // Updates
    val checkUpdatesOnStart = bool("check_updates", true)
    val skipVersion = str("skip_version")

    fun recentList(): List<String> = recentSearches.value?.split('\n')?.filter { it.isNotBlank() } ?: emptyList()

    fun addRecent(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        recentSearches.value = (listOf(q) + recentList().filter { it != q }).take(20).joinToString("\n")
    }
}

/** The Sankaku login: username, a password kept encrypted with the phone's keystore, and the current token. */
class Session(context: Context) {
    private val p = context.getSharedPreferences("enjoyersan_session", Context.MODE_PRIVATE)

    private val _user = MutableStateFlow(p.getString("user", null))
    val user: StateFlow<String?> = _user.asStateFlow()

    val login: String? get() = p.getString("login", null)
    var token: String?
        get() = p.getString("token", null)
        set(v) = p.edit().putString("token", v).apply()

    val password: String?
        get() = p.getString("password", null)?.let { runCatching { decrypt(it) }.getOrNull() }

    fun save(login: String, password: String, user: String, token: String) {
        p.edit()
            .putString("login", login)
            .putString("password", encrypt(password))
            .putString("user", user)
            .putString("token", token)
            .apply()
        _user.value = user
    }

    fun clear() {
        p.edit().clear().apply()
        _user.value = null
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return gen.generateKey()
    }

    private fun encrypt(text: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val data = c.iv + c.doFinal(text.toByteArray())
        return Base64.encodeToString(data, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        val data = Base64.decode(stored, Base64.NO_WRAP)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, data, 0, 12))
        return String(c.doFinal(data, 12, data.size - 12))
    }

    private companion object {
        const val ALIAS = "enjoyersan_login"
    }
}
