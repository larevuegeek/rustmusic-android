package dev.rustmusic.android.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** Enveloppe de toutes les réponses JSON : `{ valid, data, errors }`. */
@Serializable
data class Envelope<T>(
    val valid: Boolean = false,
    val data: T? = null,
    val errors: Map<String, String> = emptyMap(),
)

// ─── Serveur et session ───

@Serializable
data class ServerInfo(
    val product: String? = null,
    val name: String? = null,
    val id: String? = null,
    val api: Int? = null,
    val installed: Boolean = true,
    val version: String? = null,
)

@Serializable
data class LoginRequest(val login: String, val password: String)

@Serializable
data class TwoFactorRequest(val challenge: String, val code: String)

@Serializable
data class RefreshRequest(@SerialName("refresh_token") val refreshToken: String)

@Serializable
data class PairingClaimRequest(val code: String)

@Serializable
data class AppSession(
    @SerialName("session_id") val sessionId: String? = null,
    @SerialName("access_token") val accessToken: String,
    @SerialName("expires_in") val expiresIn: Long = 900,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("refresh_expires_in") val refreshExpiresIn: Long? = null,
)

@Serializable
data class LoginData(
    @SerialName("two_factor") val twoFactor: Boolean = false,
    val challenge: String? = null,
    val session: AppSession? = null,
)

@Serializable
data class UserData(
    val id: String,
    val username: String,
    val email: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val role: String? = null,
)

@Serializable
data class Profil(
    val id: Long,
    val name: String,
    val avatar: String? = null,
    val icon: String? = null,
    val color: String = "#10b981",
    val role: String = "",
    @SerialName("is_active") val isActive: Boolean = false,
)

@Serializable
data class MeResponse(val user: UserData, val profils: List<Profil> = emptyList())

// ─── Bibliothèque ───

@Serializable
data class Library(
    val id: Long,
    val name: String,
    val description: String? = null,
    @SerialName("total_tracks") val totalTracks: Long = 0,
    @SerialName("total_albums") val totalAlbums: Long = 0,
    @SerialName("total_artists") val totalArtists: Long = 0,
    @SerialName("is_default") val isDefault: Boolean = false,
)

@Serializable
data class Track(
    val id: String,
    val path: String,
    val title: String,
    val extension: String? = null,
    @SerialName("is_available") val isAvailable: Boolean = true,
    @SerialName("artist_id") val artistId: String? = null,
    @SerialName("album_id") val albumId: String? = null,
    val artist: String? = null,
    val album: String? = null,
    @SerialName("album_artist") val albumArtist: String? = null,
    val year: String? = null,
    val genre: String? = null,
    @SerialName("track_number") val trackNumber: Int? = null,
    @SerialName("disc_number") val discNumber: Int = 1,
    val duration: Double? = null,
    val bitrate: Int? = null,
    @SerialName("bits_per_sample") val bitsPerSample: Int? = null,
    @SerialName("sample_rate") val sampleRate: Int? = null,
    val channels: Int? = null,
    @SerialName("audio_format") val audioFormat: String? = null,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    @SerialName("play_count") val playCount: Long = 0,
    val rating: Double? = null,
    val favorite: Boolean = false,
    @SerialName("file_size") val fileSize: Long? = null,
    /** Les tags bruts du fichier (JSON en texte) : label, date de sortie… Jamais gardés dans la file. */
    val tags: String? = null,
    /** Bibliothèque du morceau : absente des listes du serveur, renseignée par l'application. */
    @SerialName("library_id") val libraryId: Long? = null,
)

@Serializable
data class PaginatedTracks(val tracks: List<Track> = emptyList(), val total: Long = 0)

@Serializable
data class Album(
    val id: String,
    @SerialName("library_id") val libraryId: Long,
    val title: String,
    @SerialName("album_type") val albumType: String = "album",
    @SerialName("artist_id") val artistId: String? = null,
    val artist: String = "",
    val year: Int? = null,
    val genre: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    @SerialName("total_tracks") val totalTracks: Long = 0,
    @SerialName("total_duration") val totalDuration: Double = 0.0,
    val participation: Boolean = false,
    @SerialName("max_bits") val maxBits: Long? = null,
    @SerialName("max_sample_rate") val maxSampleRate: Long? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
) {
    val cover: String? get() = coverUrl ?: thumbnailPath
}

@Serializable
data class Artist(
    val id: String,
    val name: String,
    @SerialName("total_albums") val totalAlbums: Long = 0,
    @SerialName("total_tracks") val totalTracks: Long = 0,
    @SerialName("total_duration") val totalDuration: Double = 0.0,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
)

@Serializable
data class Genre(
    val name: String,
    @SerialName("total_albums") val totalAlbums: Long = 0,
    @SerialName("total_tracks") val totalTracks: Long = 0,
    val covers: List<String> = emptyList(),
    @SerialName("top_artists") val topArtists: List<String> = emptyList(),
)

@Serializable
data class GenreMix(
    @SerialName("nom") val name: String,
    @SerialName("titres") val tracks: Long = 0,
    @SerialName("artistes") val artists: Long = 0,
)

@Serializable
data class LibraryPin(
    val kind: String,
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val cover: String? = null,
)

@Serializable
data class SearchResult(
    val id: String,
    @SerialName("result_type") val type: String,
    val title: String,
    val subtitle: String? = null,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    val path: String? = null,
    @SerialName("library_id") val libraryId: Long? = null,
)

// ─── Playlists, écoute ───

@Serializable
data class Playlist(
    val id: Long,
    val name: String,
    val description: String? = null,
    val color: String = "#10b981",
    val icon: String = "",
    val cover: String? = null,
    @SerialName("track_count") val trackCount: Long = 0,
    val duration: Long = 0,
    @SerialName("is_smart") val isSmart: Boolean = false,
    @SerialName("is_mix") val isMix: Boolean = false,
    val pinned: Boolean = true,
)

/** Une entrée de playlist : son identifiant sert à la retirer. */
@Serializable
data class PlaylistItem(
    @SerialName("playlist_item_id") val itemId: Long,
    @SerialName("sort_index") val sortIndex: Long = 0,
    @SerialName("library_track_id") val trackId: String? = null,
    val path: String? = null,
)

@Serializable
data class PlaylistUpdate(val name: String, val description: String?, val color: String, val icon: String)

@Serializable
data class PinnedRequest(val pinned: Boolean)

@Serializable
data class CollectionCovers(val key: String, val covers: List<String> = emptyList())

@Serializable
data class RecentFile(
    val id: Long,
    val path: String,
    @SerialName("last_played_at") val lastPlayedAt: String? = null,
    @SerialName("last_position") val lastPosition: Double = 0.0,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val duration: Double? = null,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
)

@Serializable
data class PathRequest(val path: String)

@Serializable
data class PathsRequest(val paths: List<String>)

@Serializable
data class PlaylistTrackRequest(@SerialName("track_id") val trackId: String? = null, val path: String? = null)

@Serializable
data class PlaylistRequest(val name: String, val description: String? = null, val color: String, val icon: String)

/** Les tags éditables d'un fichier (`api/tags`). */
@Serializable
data class FileTagFields(
    @SerialName("album_artist") val albumArtist: String? = null,
    val composer: String? = null,
    val comment: String? = null,
    val year: String? = null,
    @SerialName("total_tracks") val totalTracks: Int? = null,
    @SerialName("total_discs") val totalDiscs: Int? = null,
)

/** Le fichier lui-même (`api/libraries/file-tags`). */
@Serializable
data class FileInfo(
    val filename: String? = null,
    val size: Long? = null,
)

/** Tout ce que le panneau Infos sait d'un morceau en plus de la fiche du catalogue. */
data class TrackDetails(val tags: FileTagFields?, val file: FileInfo?)

@Serializable
data class Lyrics(
    @SerialName("track_id") val trackId: String? = null,
    val plain: String? = null,
    val synced: String? = null,
    val source: JsonElement? = null,
)

// ─── Dossiers (vue Dossiers de la bibliothèque) ───

/** Un dossier importé dans la bibliothèque (`api/libraries/{id}/dirs`). */
@Serializable
data class LibraryDir(
    val id: String,
    val path: String,
    val name: String,
    @SerialName("total_files") val totalFiles: Long = 0,
)

/** Pochettes et qualité de ce que contient un sous-dossier. */
@Serializable
data class FolderPreview(
    val covers: List<String> = emptyList(),
    @SerialName("track_count") val trackCount: Long = 0,
    @SerialName("album_count") val albumCount: Long = 0,
    @SerialName("best_format") val bestFormat: String? = null,
    @SerialName("best_bits") val bestBits: Int? = null,
    @SerialName("best_rate") val bestRate: Int? = null,
)

/** Une entrée d'un dossier : sous-dossier ou fichier audio (`api/libraries/{id}/folders`). */
@Serializable
data class DirEntry(
    val name: String,
    val path: String,
    @SerialName("is_dir") val isDir: Boolean = false,
    val title: String? = null,
    val artist: String? = null,
    val duration: Double? = null,
    @SerialName("thumbnail_path") val thumbnailPath: String? = null,
    @SerialName("track_id") val trackId: String? = null,
    val preview: FolderPreview? = null,
)

/** Le contenu d'un dossier tel que l'écran le montre : sous-dossiers, puis morceaux de la bibliothèque. */
data class FolderView(
    val libraryId: Long,
    /** Les dossiers importés : le point de départ du fil d'Ariane. */
    val roots: List<String>,
    val path: String?,
    val folders: List<DirEntry>,
    val tracks: List<Track>,
)

// ─── Réglages : sécurité, suivi d'écoute, statistiques ───

/** Un appareil connecté au compte (`api/auth/sessions`). */
@Serializable
data class DeviceSession(
    val id: String,
    @SerialName("client_type") val clientType: String? = null,
    @SerialName("client_name") val clientName: String? = null,
    val browser: String? = null,
    val os: String? = null,
    @SerialName("device_type") val deviceType: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
    val current: Boolean = false,
)

@Serializable
data class TwoFactorStatus(val enabled: Boolean = false, @SerialName("recovery_codes_left") val recoveryCodesLeft: Int = 0)

/** Un service de suivi d'écoute relié. */
@Serializable
data class ScrobbleAccount(
    @SerialName("user_name") val userName: String = "",
    @SerialName("now_playing") val nowPlaying: Boolean = false,
    val pending: Long = 0,
    @SerialName("own_key") val ownKey: Boolean = false,
)

@Serializable
data class ScrobbleState(
    val listenbrainz: ScrobbleAccount? = null,
    val lastfm: ScrobbleAccount? = null,
    @SerialName("lastfm_builtin_key") val lastfmBuiltinKey: Boolean = false,
)

@Serializable
data class NameCount(val name: String, val count: Long = 0)

@Serializable
data class LibraryStats(
    @SerialName("total_tracks") val totalTracks: Long = 0,
    @SerialName("total_albums") val totalAlbums: Long = 0,
    @SerialName("total_artists") val totalArtists: Long = 0,
    @SerialName("total_genres") val totalGenres: Long = 0,
    @SerialName("total_duration_sec") val totalDurationSec: Double = 0.0,
    @SerialName("total_size_bytes") val totalSizeBytes: Long = 0,
    @SerialName("total_play_count") val totalPlayCount: Long = 0,
    val formats: List<NameCount> = emptyList(),
)

@Serializable
data class TokenRequest(val token: String)

@Serializable
data class ArtistFetchRequest(val name: String, @SerialName("library_id") val libraryId: Long? = null)

@Serializable
data class ToggleRequest(val on: Boolean)

@Serializable
data class ListenRequest(val path: String, @SerialName("listened_at") val listenedAt: Long)

@Serializable
data class ChangePasswordRequest(@SerialName("current_password") val currentPassword: String, val password: String)

@Serializable
data class LastfmBeginRequest(@SerialName("api_key") val apiKey: String? = null, @SerialName("api_secret") val apiSecret: String? = null)
