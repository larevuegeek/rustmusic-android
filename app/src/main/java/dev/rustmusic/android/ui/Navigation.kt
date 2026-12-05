package dev.rustmusic.android.ui

import androidx.compose.runtime.staticCompositionLocalOf
import dev.rustmusic.android.data.Track
import kotlinx.serialization.Serializable

/** Les écrans, en routes typées pour Navigation Compose. */
@Serializable data object HomeRoute
@Serializable data object LibraryRoute
@Serializable data object SearchRoute
@Serializable data object SettingsRoute
@Serializable data object MixesRoute

@Serializable data class AlbumRoute(val libraryId: Long, val albumId: String)
@Serializable data class ArtistRoute(val libraryId: Long, val artistId: String)
@Serializable data class PlaylistRoute(val id: Long)
@Serializable data object LikedRoute
/** Créer (sans [id]) ou modifier un de vos mix. */
@Serializable data class MixEditorRoute(val id: Long? = null)
@Serializable data class MixRoute(val kind: String, val title: String, val subtitle: String, val genre: String? = null, val hue: Float = 150f, val decade: Int? = null, val playlist: Long? = null)
@Serializable data class GenreRoute(val name: String)

@Serializable data object AlbumsRoute
@Serializable data object PlaylistsRoute
/** Une section de la bibliothèque prise comme onglet du bas (Albums, Artistes…). */
@Serializable data class SectionRoute(val section: String)
/** Réglages : choix et ordre des onglets du bas. */
@Serializable data object TabsRoute

/** Ce qu'un écran peut demander à la coquille de l'application. */
interface Navigator {
    fun open(route: Any)
    fun back()
    fun trackMenu(track: Track, onRemoved: (() -> Unit)? = null)
    fun toast(message: String)
}

val LocalNavigator = staticCompositionLocalOf<Navigator> { error("Navigator absent") }
