package dev.rustmusic.android.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private val Context.dataStore by preferencesDataStore(name = "rustmusic")

/** Qualité d'écoute : l'original (bit-perfect quand le téléphone le lit) ou de l'AAC pour économiser les données. */
enum class StreamQuality(val label: String, val detail: String, val bitrate: Int?) {
    LOSSLESS("Sans perte", "Fichier d'origine, ou FLAC si le format n'est pas lu", null),
    HIGH("Haute qualité", "AAC 320 kbit/s", 320),
    EFFICIENT("Économie de données", "AAC 160 kbit/s", 160),
}

data class Session(
    val serverUrl: String? = null,
    val serverName: String? = null,
    val accessToken: String? = null,
    val refreshToken: String? = null,
    val sessionId: String? = null,
    val profilId: Long? = null,
    val libraryId: Long? = null,
    val wifiQuality: StreamQuality = StreamQuality.LOSSLESS,
    val cellularQuality: StreamQuality = StreamQuality.HIGH,
    /** Couleur d'accent choisie (#RRGGBB), sinon le vert RustMusic. */
    val accent: String? = null,
    /** 0 : sombre, 1 : clair, 2 : comme le système. */
    val themeMode: Int = 0,
    /** Raccourcis masqués de l'accueil, sous la forme « profil|clé ». */
    val hiddenShortcuts: Set<String> = emptySet(),
    /** Onglets du bas, dans l'ordre (noms de `Tab`) ; vide : ceux par défaut. */
    val bottomTabs: List<String> = emptyList(),
) {
    val isSignedIn: Boolean get() = serverUrl != null && refreshToken != null
}

/**
 * La session de l'appareil : serveur, jetons, profil et réglages d'écoute.
 * Gardée en mémoire (lecture synchrone par les intercepteurs HTTP) et sur disque (DataStore).
 */
class SessionStore(private val context: Context) {

    private object Keys {
        val server = stringPreferencesKey("server_url")
        val serverName = stringPreferencesKey("server_name")
        val access = stringPreferencesKey("access_token")
        val refresh = stringPreferencesKey("refresh_token")
        val sessionId = stringPreferencesKey("session_id")
        val profil = longPreferencesKey("profil_id")
        val library = longPreferencesKey("library_id")
        val wifi = intPreferencesKey("quality_wifi")
        val cellular = intPreferencesKey("quality_cellular")
        val accent = stringPreferencesKey("accent")
        val theme = intPreferencesKey("theme_mode")
        val hidden = stringSetPreferencesKey("hidden_shortcuts")
        val tabs = stringPreferencesKey("bottom_tabs")
    }

    private val _state = MutableStateFlow(runBlocking { read(context.dataStore.data.first()) })
    val state: StateFlow<Session> = _state.asStateFlow()
    val current: Session get() = _state.value

    private fun read(p: Preferences) = Session(
        serverUrl = p[Keys.server],
        serverName = p[Keys.serverName],
        accessToken = p[Keys.access],
        refreshToken = p[Keys.refresh],
        sessionId = p[Keys.sessionId],
        profilId = p[Keys.profil],
        libraryId = p[Keys.library],
        wifiQuality = StreamQuality.entries.getOrElse(p[Keys.wifi] ?: 0) { StreamQuality.LOSSLESS },
        cellularQuality = StreamQuality.entries.getOrElse(p[Keys.cellular] ?: 1) { StreamQuality.HIGH },
        accent = p[Keys.accent],
        themeMode = p[Keys.theme] ?: 0,
        hiddenShortcuts = p[Keys.hidden].orEmpty(),
        bottomTabs = p[Keys.tabs]?.split(',')?.filter { it.isNotBlank() }.orEmpty(),
    )

    suspend fun update(transform: (Session) -> Session) {
        val next = transform(_state.value)
        _state.value = next
        context.dataStore.edit { p ->
            fun <T> put(key: Preferences.Key<T>, value: T?) {
                if (value == null) p.remove(key) else p[key] = value
            }
            put(Keys.server, next.serverUrl)
            put(Keys.serverName, next.serverName)
            put(Keys.access, next.accessToken)
            put(Keys.refresh, next.refreshToken)
            put(Keys.sessionId, next.sessionId)
            put(Keys.profil, next.profilId)
            put(Keys.library, next.libraryId)
            p[Keys.wifi] = next.wifiQuality.ordinal
            p[Keys.cellular] = next.cellularQuality.ordinal
            put(Keys.accent, next.accent)
            p[Keys.theme] = next.themeMode
            p[Keys.hidden] = next.hiddenShortcuts
            put(Keys.tabs, next.bottomTabs.takeIf { it.isNotEmpty() }?.joinToString(","))
        }
    }

    /** Variante bloquante, pour l'authenticator d'OkHttp (déjà hors du thread principal). */
    fun updateBlocking(transform: (Session) -> Session) = runBlocking { update(transform) }

    suspend fun signOut() = update {
        it.copy(accessToken = null, refreshToken = null, sessionId = null, profilId = null, libraryId = null)
    }
}
