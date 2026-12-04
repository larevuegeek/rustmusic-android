package dev.rustmusic.android.data

import android.os.Build
import dev.rustmusic.android.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

val AppJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
    isLenient = true
}

/** Formats que Media3 décode sur tous les téléphones : le reste est converti en FLAC par le serveur. */
const val SUPPORTED_CODECS = "flac,mp3,aac,vorbis,opus,wav"

/**
 * Client HTTP partagé (API, pochettes, flux audio).
 *
 * Les requêtes de l'API partent vers un hôte factice, réécrit vers le serveur courant : le
 * même Retrofit sert même quand on change de serveur. Le jeton d'accès (15 min) est renouvelé
 * sur un 401 avec le refresh token, qui tourne à chaque renouvellement.
 */
class ApiClient(private val store: SessionStore) {

    private val _signedOut = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Émis quand la session est révoquée côté serveur : retour à l'écran de connexion. */
    val signedOut: SharedFlow<Unit> = _signedOut

    private val deviceName = listOfNotNull(Build.MANUFACTURER.replaceFirstChar { it.uppercase() }, Build.MODEL)
        .distinct().joinToString(" ")

    private fun server(): HttpUrl? = store.current.serverUrl?.toHttpUrlOrNull()

    private val rewriteHost = Interceptor { chain ->
        val request = chain.request()
        if (request.url.host != PLACEHOLDER_HOST) return@Interceptor chain.proceed(request)
        val base = server() ?: throw java.io.IOException("Aucun serveur configuré")
        val url = base.newBuilder()
            .addPathSegments(request.url.encodedPath.trimStart('/'))
            .encodedQuery(request.url.encodedQuery)
            .build()
        chain.proceed(request.newBuilder().url(url).build())
    }

    private val headers = Interceptor { chain ->
        val request = chain.request()
        val builder = request.newBuilder()
            .header("X-RustMusic-Client", "mobile")
            .header("X-RustMusic-Device", deviceName)
            .header("User-Agent", "RustMusic-Android/${BuildConfig.VERSION_NAME}")
        val session = store.current
        if (isOurServer(request.url)) {
            session.accessToken?.let { if (request.header("Authorization") == null) builder.header("Authorization", "Bearer $it") }
            session.profilId?.let { builder.header("X-Profil-Id", it.toString()) }
            session.sessionId?.let { builder.header("X-RustMusic-Session", it) }
            builder.header("X-RustMusic-Codecs", SUPPORTED_CODECS)
        }
        chain.proceed(builder.build())
    }

    private fun isOurServer(url: HttpUrl): Boolean {
        val base = server() ?: return false
        return url.host == base.host && url.port == base.port
    }

    private val refreshLock = Any()

    private val authenticator = object : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            val request = response.request
            if (!isOurServer(request.url) || request.url.encodedPath.contains("/api/auth/")) return null
            if (responseCount(response) >= 2) return null
            val sentToken = request.header("Authorization")?.removePrefix("Bearer ")

            synchronized(refreshLock) {
                val session = store.current
                // Un autre appel a déjà renouvelé la session : rejouer avec le nouveau jeton
                if (session.accessToken != null && session.accessToken != sentToken) {
                    return request.newBuilder().header("Authorization", "Bearer ${session.accessToken}").build()
                }
                val refresh = session.refreshToken ?: return null
                val fresh = refreshSession(refresh)
                if (fresh == null) {
                    store.updateBlocking { it.copy(accessToken = null, refreshToken = null) }
                    _signedOut.tryEmit(Unit)
                    return null
                }
                store.updateBlocking {
                    it.copy(accessToken = fresh.accessToken, refreshToken = fresh.refreshToken, sessionId = fresh.sessionId ?: it.sessionId)
                }
                return request.newBuilder().header("Authorization", "Bearer ${fresh.accessToken}").build()
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) { count++; prior = prior.priorResponse }
        return count
    }

    private fun refreshSession(refreshToken: String): AppSession? {
        val base = server() ?: return null
        val body = AppJson.encodeToString(RefreshRequest.serializer(), RefreshRequest(refreshToken))
            .toRequestBody(JSON)
        val request = Request.Builder()
            .url(base.newBuilder().addPathSegments("api/auth/refresh").build())
            .post(body)
            .header("X-RustMusic-Client", "mobile")
            .header("X-RustMusic-Device", deviceName)
            .build()
        return runCatching {
            bare.newCall(request).execute().use { res ->
                if (!res.isSuccessful) return null
                val text = res.body.string()
                val envelope = AppJson.decodeFromString(Envelope.serializer(AppSession.serializer()), text)
                envelope.data
            }
        }.getOrNull()
    }

    /** Client sans session, pour sonder un serveur et renouveler les jetons. */
    private val bare: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** Client complet : API, pochettes (Coil) et flux audio (Media3). */
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(rewriteHost)
        .addInterceptor(headers)
        .authenticator(authenticator)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
            }
        }
        .build()

    val api: RustMusicApi = Retrofit.Builder()
        .baseUrl("http://$PLACEHOLDER_HOST/")
        .client(http)
        .addConverterFactory(AppJson.asConverterFactory(JSON))
        .build()
        .create(RustMusicApi::class.java)

    /** Vérifie qu'une adresse répond comme un serveur RustMusic ; renvoie l'adresse normalisée. */
    suspend fun probe(rawUrl: String): Pair<String, ServerInfo> = withContext(Dispatchers.IO) {
        val candidates = normalizeCandidates(rawUrl)
        var lastError: Exception? = null
        for (candidate in candidates) {
            try {
                val url = candidate.toHttpUrlOrNull() ?: continue
                val request = Request.Builder().url(url.newBuilder().addPathSegments("api/server").build()).build()
                bare.newCall(request).execute().use { res ->
                    if (!res.isSuccessful) throw java.io.IOException("Réponse HTTP ${res.code}")
                    val info = AppJson.decodeFromString(Envelope.serializer(ServerInfo.serializer()), res.body.string()).data
                        ?: throw java.io.IOException("Réponse inattendue")
                    if (info.product != null && info.product != "rustmusic-server") {
                        throw java.io.IOException("Ce n'est pas un serveur RustMusic")
                    }
                    return@withContext candidate.trimEnd('/') to info
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalArgumentException("Adresse invalide")
    }

    private fun normalizeCandidates(raw: String): List<String> {
        val input = raw.trim().trimEnd('/')
        if (input.startsWith("http://") || input.startsWith("https://")) return listOf(input)
        val hasPort = Regex(":\\d+$").containsMatchIn(input.substringBefore('/'))
        return buildList {
            if (hasPort) {
                add("http://$input"); add("https://$input")
            } else {
                add("https://$input"); add("http://$input:3000"); add("http://$input")
            }
        }
    }

    // ─── Adresses de flux et d'images ───

    fun coverUrl(path: String?, full: Boolean = false): String? {
        if (path.isNullOrBlank()) return null
        val base = server() ?: return null
        return base.newBuilder()
            .addPathSegments("api/covers")
            .addQueryParameter("path", path)
            .apply { if (!full) addQueryParameter("size", "thumb") }
            .build().toString()
    }

    fun streamUrl(trackId: String, quality: StreamQuality): String {
        val base = server() ?: return ""
        return base.newBuilder()
            .addPathSegments("api/stream/$trackId")
            .apply {
                store.current.profilId?.let { addQueryParameter("profil", it.toString()) }
                addQueryParameter("codecs", SUPPORTED_CODECS)
                if (quality.bitrate != null) {
                    addQueryParameter("format", "aac")
                    addQueryParameter("bitrate", quality.bitrate.toString())
                } else {
                    addQueryParameter("format", "auto")
                }
            }
            .build().toString()
    }

    fun notifySignedOut() { _signedOut.tryEmit(Unit) }

    companion object {
        const val PLACEHOLDER_HOST = "rustmusic.invalid"
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}
