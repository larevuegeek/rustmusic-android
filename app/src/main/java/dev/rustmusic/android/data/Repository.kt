package dev.rustmusic.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class ApiException(message: String) : Exception(message)

/** Message lisible pour une erreur réseau ou de l'API. */
fun Throwable.readable(): String = when (this) {
    is ApiException -> message ?: "Erreur du serveur"
    is HttpException -> when (code()) {
        401 -> "Session expirée, reconnectez-vous"
        403 -> "Accès refusé"
        404 -> "Introuvable"
        503 -> "Serveur occupé, réessayez dans un instant"
        else -> "Erreur du serveur (${code()})"
    }
    is IOException -> "Serveur injoignable. Vérifiez votre connexion."
    else -> message ?: "Erreur inattendue"
}

fun <T> Envelope<T>.unwrap(): T {
    if (!valid) throw ApiException(errors.values.firstOrNull() ?: "Requête refusée")
    return data ?: throw ApiException("Réponse vide")
}

/**
 * Accès à la bibliothèque du profil actif, avec un petit cache mémoire pour les listes
 * lourdes (albums, artistes) et l'état « aimé » des morceaux.
 */
class Repository(private val client: ApiClient, private val store: SessionStore) {

    private val api get() = client.api

    private var albumsCache: Pair<Long, List<Album>>? = null
    private var artistsCache: Pair<Long, List<Artist>>? = null
    private var librariesCache: List<Library>? = null

    private val _liked = MutableStateFlow<Set<String>>(emptySet())
    /** Chemins des morceaux aimés. */
    val liked: StateFlow<Set<String>> = _liked.asStateFlow()

    private val _playlistsVersion = MutableStateFlow(0)
    val playlistsVersion: StateFlow<Int> = _playlistsVersion.asStateFlow()

    fun clearCaches() {
        albumsCache = null; artistsCache = null; librariesCache = null
        synchronized(mixCache) { mixCache.clear() }
        _liked.value = emptySet()
    }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    // ─── Compte, bibliothèques ───

    suspend fun me(): MeResponse = io { api.me().unwrap() }

    suspend fun libraries(force: Boolean = false): List<Library> = io {
        if (!force) librariesCache?.let { return@io it }
        api.libraries().unwrap().also { librariesCache = it }
    }

    /** La bibliothèque active (choisie, sinon celle par défaut, sinon la première). */
    suspend fun activeLibrary(): Library? {
        val all = libraries()
        val chosen = store.current.libraryId
        return all.firstOrNull { it.id == chosen } ?: all.firstOrNull { it.isDefault } ?: all.firstOrNull()
    }

    suspend fun libraryId(): Long = activeLibrary()?.id ?: throw ApiException("Aucune bibliothèque sur ce profil")

    // ─── Albums, artistes, morceaux ───

    suspend fun albums(force: Boolean = false): List<Album> = io {
        val lib = libraryId()
        albumsCache?.takeIf { !force && it.first == lib }?.let { return@io it.second }
        api.albums(lib).unwrap().also { albumsCache = lib to it }
    }

    suspend fun recentlyAdded(limit: Int = 24): List<Album> =
        albums().filter { !it.participation }.sortedByDescending { it.createdAt ?: "" }.take(limit)

    suspend fun album(libraryId: Long, albumId: String): Pair<Album, List<Track>> = io {
        coroutineScope {
            val album = async { api.album(libraryId, albumId).unwrap() }
            val tracks = async { api.albumTracks(libraryId, albumId).unwrap() }
            album.await() to tracks.await().map { it.copy(libraryId = libraryId) }.also(::rememberLikes)
        }
    }

    suspend fun artists(force: Boolean = false): List<Artist> = io {
        val lib = libraryId()
        artistsCache?.takeIf { !force && it.first == lib }?.let { return@io it.second }
        api.artists(lib).unwrap().also { artistsCache = lib to it }
    }

    data class ArtistPage(
        val artist: Artist,
        val topTracks: List<Track>,
        val albums: List<Album>,
        val appearsOn: List<Album>,
        val similar: List<Artist>,
        val allTracks: List<Track>,
    )

    suspend fun artist(libraryId: Long, artistId: String): ArtistPage = io {
        coroutineScope {
            val artist = async { api.artist(libraryId, artistId).unwrap() }
            val tracks = async { api.artistTracks(libraryId, artistId).unwrap().tracks }
            val albums = async { api.artistAlbums(libraryId, artistId).unwrap() }
            val similar = async { runCatching { api.similarArtists(libraryId, artistId).unwrap() }.getOrDefault(emptyList()) }
            val all = tracks.await().map { it.copy(libraryId = libraryId) }.also(::rememberLikes)
            val allAlbums = albums.await().sortedByDescending { it.year ?: 0 }
            ArtistPage(
                artist = artist.await(),
                topTracks = all.sortedWith(compareByDescending<Track> { it.playCount }.thenByDescending { it.rating ?: 0.0 }).take(10),
                albums = allAlbums.filter { !it.participation },
                appearsOn = allAlbums.filter { it.participation },
                similar = similar.await(),
                allTracks = all,
            )
        }
    }

    /** Cherche en ligne le portrait d'un artiste qui n'en a pas ; rend le nouveau chemin s'il a changé. */
    suspend fun fetchArtistPortrait(libraryId: Long, artist: Artist): String? = io {
        runCatching { api.fetchArtistPortrait(artist.id, ArtistFetchRequest(artist.name, libraryId)) }
        runCatching { api.artist(libraryId, artist.id).unwrap().thumbnailPath }.getOrNull()?.takeIf { it != artist.thumbnailPath }
    }

    suspend fun setArtistPinned(libraryId: Long, artistId: String, pinned: Boolean) = io {
        if (pinned) api.pinArtist(libraryId, artistId).unwrap() else api.unpinArtist(libraryId, artistId).unwrap()
    }

    suspend fun tracksPage(offset: Int, limit: Int = 100, sortBy: String = "title", sortDir: String = "asc"): PaginatedTracks = io {
        val lib = libraryId()
        api.tracks(lib, offset, limit, sortBy = sortBy, sortDir = sortDir).unwrap().let { page ->
            page.copy(tracks = page.tracks.map { it.copy(libraryId = lib) }.also(::rememberLikes))
        }
    }

    suspend fun track(libraryId: Long, trackId: String): Track = io {
        api.track(libraryId, trackId).unwrap().copy(libraryId = libraryId)
    }

    suspend fun genres(): List<Genre> = io { api.genres(libraryId()).unwrap() }

    suspend fun genreTracks(genre: String): List<Track> = io {
        val lib = libraryId()
        api.genreTracks(lib, genre).unwrap().map { it.copy(libraryId = lib) }.also(::rememberLikes)
    }

    suspend fun mixGenres(): List<GenreMix> = io { runCatching { api.mixGenres(libraryId()).unwrap() }.getOrDefault(emptyList()) }

    /** Les tirages déjà faits : la carte d'un mix montre les pochettes de ce qu'on lira. */
    private val mixCache = HashMap<String, List<Track>>()

    /** Oublie les tirages : les prochains seront refaits (« Nouveaux tirages »). */
    fun forgetMixes() = synchronized(mixCache) { mixCache.clear() }

    suspend fun mix(kind: String, genre: String? = null, decade: Int? = null, fresh: Boolean = false): List<Track> = io {
        val lib = libraryId()
        val key = "$lib:$kind:$genre:$decade"
        if (!fresh) synchronized(mixCache) { mixCache[key] }?.let { return@io it }
        api.mix(lib, kind, genre, decade).unwrap().map { it.copy(libraryId = lib) }.also(::rememberLikes)
            .also { synchronized(mixCache) { mixCache[key] = it } }
    }

    suspend fun pins(): List<LibraryPin> = io { runCatching { api.pins(libraryId()).unwrap() }.getOrDefault(emptyList()) }

    suspend fun search(q: String): List<SearchResult> = io { api.search(q).unwrap() }

    // ─── Playlists et favoris ───

    suspend fun playlists(): List<Playlist> = io { api.playlists().unwrap() }

    suspend fun collectionCovers(): Map<String, List<String>> = io {
        runCatching { api.collectionCovers().unwrap().associate { it.key to it.covers } }.getOrDefault(emptyMap())
    }

    suspend fun playlist(id: Long): Pair<Playlist, List<Track>> = io {
        coroutineScope {
            val p = async { api.playlist(id).unwrap() }
            val t = async { api.playlistTracks(id).unwrap() }
            p.await() to t.await().also(::rememberLikes)
        }
    }

    suspend fun likedTracks(): List<Track> = io {
        api.likedTracks().unwrap().also { tracks -> _liked.value = tracks.map { it.path }.toSet() }
    }

    suspend fun refreshLikes() { runCatching { likedTracks() } }

    suspend fun setLiked(track: Track, liked: Boolean) = io {
        _liked.update { if (liked) it + track.path else it - track.path }
        try {
            if (liked) api.like(PathRequest(track.path)).unwrap() else api.unlike(PathRequest(track.path)).unwrap()
        } catch (e: Exception) {
            _liked.update { if (liked) it - track.path else it + track.path }
            throw e
        }
    }

    fun isLiked(track: Track): Boolean = track.path in _liked.value

    private fun rememberLikes(tracks: List<Track>) {
        val fav = tracks.filter { it.favorite }.map { it.path }
        if (fav.isNotEmpty()) _liked.update { it + fav }
    }

    suspend fun createPlaylist(name: String): Long? = io {
        val res = api.createPlaylist(PlaylistRequest(name = name, color = "#10b981", icon = "music")).unwrap()
        _playlistsVersion.update { it + 1 }
        when (res) {
            is kotlinx.serialization.json.JsonObject -> (res["id"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toLongOrNull()
            is kotlinx.serialization.json.JsonPrimitive -> res.content.toLongOrNull()
            else -> null
        }
    }

    suspend fun addToPlaylist(playlistId: Long, track: Track) = io {
        api.addToPlaylist(playlistId, PlaylistTrackRequest(trackId = track.id)).unwrap()
        _playlistsVersion.update { it + 1 }
    }

    /** Retire de la playlist le titre à la position [index] (ou, à défaut, sa première occurrence). */
    suspend fun removeFromPlaylist(playlistId: Long, track: Track, index: Int) = io {
        val items = api.playlistItems(playlistId).unwrap().sortedBy { it.sortIndex }
        fun same(i: PlaylistItem) = i.path == track.path || i.trackId == track.id
        val item = items.getOrNull(index)?.takeIf(::same) ?: items.firstOrNull(::same) ?: throw ApiException("Titre introuvable dans la playlist")
        api.deletePlaylistItem(item.itemId).unwrap()
        _playlistsVersion.update { it + 1 }
    }

    suspend fun updatePlaylist(id: Long, name: String, description: String?, color: String, icon: String) = io {
        api.updatePlaylist(id, PlaylistUpdate(name, description?.takeIf { it.isNotBlank() }, color, icon.ifBlank { "lucide:list-music" })).unwrap()
        _playlistsVersion.update { it + 1 }
    }

    suspend fun setPlaylistPinned(id: Long, pinned: Boolean) = io {
        api.setPlaylistPinned(id, PinnedRequest(pinned)).unwrap()
        _playlistsVersion.update { it + 1 }
    }

    suspend fun deletePlaylist(id: Long) = io {
        api.deletePlaylist(id).unwrap()
        _playlistsVersion.update { it + 1 }
    }

    // ─── Écoute ───

    suspend fun recent(): List<RecentFile> = io { runCatching { api.recent().unwrap() }.getOrDefault(emptyList()) }

    suspend fun tracksByPaths(paths: List<String>): List<Track> = io {
        if (paths.isEmpty()) emptyList()
        else libraryId().let { lib -> api.tracksByPaths(PathsRequest(paths)).unwrap().map { it.copy(libraryId = it.libraryId ?: lib) } }
    }

    // ─── Dossiers ───

    /**
     * Le contenu d'un dossier ; sans chemin, la racine : le dossier importé s'il n'y en a qu'un,
     * sinon la liste des dossiers importés. Les fichiers deviennent des morceaux de la bibliothèque.
     */
    suspend fun folder(path: String?): FolderView = io {
        val lib = libraryId()
        val dirs = api.libraryDirs(lib).unwrap()
        val root = dirs.singleOrNull()?.path
        val target = path ?: root
        if (target == null) {
            return@io FolderView(lib, dirs.map { it.path }, null, dirs.map { DirEntry(it.name, it.path, isDir = true, preview = FolderPreview(trackCount = it.totalFiles)) }, emptyList())
        }
        val entries = api.folder(lib, target).unwrap()
        val files = entries.filter { !it.isDir }.map { it.path }
        val byPath = if (files.isEmpty()) emptyMap() else tracksByPaths(files).associateBy { it.path }
        FolderView(lib, dirs.map { it.path }, target, entries.filter { it.isDir }, files.mapNotNull { byPath[it] })
    }

    /** Tous les morceaux sous un dossier, sous-dossiers compris. */
    suspend fun folderTracks(path: String): List<Track> = io {
        val lib = libraryId()
        api.folderTracks(lib, path).unwrap().map { it.copy(libraryId = lib) }
    }

    // ─── Réglages ───

    suspend fun sessions(): List<DeviceSession> = io { api.sessions().unwrap() }
    suspend fun revokeSession(id: String) = io { api.revokeSession(id).unwrap() }
    suspend fun twoFactor(): TwoFactorStatus = io { api.twoFactor().unwrap() }
    suspend fun changePassword(current: String, password: String) = io { api.changePassword(ChangePasswordRequest(current, password)).unwrap() }

    suspend fun scrobbleState(): ScrobbleState = io { api.scrobbleState().unwrap() }
    suspend fun listenbrainzConnect(token: String) = io { api.listenbrainzConnect(TokenRequest(token.trim())).unwrap() }
    suspend fun listenbrainzDisconnect() = io { api.listenbrainzDisconnect().unwrap() }
    suspend fun listenbrainzNowPlaying(on: Boolean) = io { api.listenbrainzNowPlaying(ToggleRequest(on)).unwrap() }
    suspend fun lastfmBegin(): String = io { api.lastfmBegin(LastfmBeginRequest()).unwrap() }
    /** Le nom du compte Last.fm une fois l'autorisation donnée, null tant qu'elle ne l'est pas. */
    suspend fun lastfmFinish(): String? = io { api.lastfmFinish().data }
    suspend fun lastfmCancel() = io { runCatching { api.lastfmCancel() } }
    suspend fun lastfmDisconnect() = io { api.lastfmDisconnect().unwrap() }
    suspend fun lastfmNowPlaying(on: Boolean) = io { api.lastfmNowPlaying(ToggleRequest(on)).unwrap() }

    /** Suivi d'écoute (ListenBrainz, Last.fm) : le serveur ne fait rien si aucun service n'est relié. */
    suspend fun scrobbleNowPlaying(track: Track) = io { runCatching { api.scrobbleNowPlaying(PathRequest(track.path)) } }
    suspend fun scrobbleListen(track: Track, startedAtSec: Long) = io { runCatching { api.scrobbleListen(ListenRequest(track.path, startedAtSec)) } }

    suspend fun libraryStats(): Pair<LibraryStats, String?> = io {
        val lib = libraryId()
        coroutineScope {
            val stats = async { api.libraryStats(lib).unwrap() }
            val scan = async { runCatching { api.lastScan(lib).data }.getOrNull() }
            stats.await() to scan.await()
        }
    }

    suspend fun reportStarted(track: Track) = io { runCatching { api.addRecent(PathRequest(track.path)) } }

    suspend fun reportPlayed(track: Track) = io { runCatching { api.markPlayed(PathRequest(track.path)) } }

    suspend fun lyrics(path: String): Lyrics? = io { runCatching { api.lyrics(path).data }.getOrNull() }

    /** Tags du fichier et infos disque, lus en parallèle ; chacun peut manquer sans gêner l'autre. */
    suspend fun trackDetails(path: String): TrackDetails = io {
        coroutineScope {
            val tags = async { runCatching { api.fileTags(path).data }.getOrNull() }
            val file = async { runCatching { api.fileInfo(path).data }.getOrNull() }
            TrackDetails(tags.await(), file.await())
        }
    }
}
