package dev.rustmusic.android.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.AlbumSort
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.FilterPill
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.NewPlaylistDialog
import dev.rustmusic.android.ui.components.TopBarSpace
import dev.rustmusic.android.ui.components.albumGrid
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.components.sortedFor
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Les écrans d'une section seule, hors de l'onglet Bibliothèque (« Tout voir » de l'accueil).

@Composable
fun AlbumsScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val loaded = rememberLoad("albums") { app.repository.albums() }
    var sort by rememberSaveable { mutableStateOf(AlbumSort.Recent) }
    var hiResOnly by rememberSaveable { mutableStateOf(false) }
    // Filtrée et triée une fois, pas à chaque reconstruction de la liste
    val all = (loaded.state as? Load.Ok)?.value
    val list = remember(all, hiResOnly, sort) { all?.filter { !it.participation && (!hiResOnly || it.quality() != null) }?.sortedFor(sort) }

    DetailScaffold(stringResource(R.string.library_section_albums)) {
        item { TopBarSpace() }
        item { Text(stringResource(R.string.library_section_albums), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp)) }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AlbumSort.entries.size) { i ->
                    val s = AlbumSort.entries[i]
                    FilterPill(stringResource(s.labelRes), sort == s, { sort = s })
                }
                item { FilterPill("Hi-Res", hiResOnly, { hiResOnly = !hiResOnly }) }
            }
        }
        loadItems(loaded) {
            if (list == null) return@loadItems
            if (list.isEmpty()) item {
                EmptyState(stringResource(R.string.library_empty_albums_title), stringResource(R.string.library_empty_filtered_text), Icons.Rounded.Album)
            }
            albumGrid(list) { nav.open(AlbumRoute(it.libraryId, it.id)) }
        }
    }
}

@Composable
fun PlaylistsScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val version by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val loaded = rememberLoad("playlists", version, library = false) { app.repository.playlists() to app.repository.collectionCovers() }
    var creating by remember { mutableStateOf(false) }

    DetailScaffold(stringResource(R.string.library_section_playlists), actions = {
        IconButton(onClick = { creating = true }) { Icon(Icons.Rounded.Add, stringResource(R.string.library_new_playlist), tint = Rm.colors.label) }
    }) {
        item { TopBarSpace() }
        item { Text(stringResource(R.string.library_section_playlists), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp)) }
        item {
            PlaylistRow(stringResource(R.string.library_liked_tracks), stringResource(R.string.library_liked_subtitle)) {
                Box(Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)).background(Rm.colors.accent), contentAlignment = Alignment.Center) {
                    Icon(Glyphs.Liked, null, tint = Rm.colors.onAccent, modifier = Modifier.size(28.dp))
                }
            }
        }
        loadItems(loaded) { (playlists, covers) -> playlistItems(playlists, covers, nav) }
    }

    if (creating) CreatePlaylistDialog(scope) { creating = false }
}

/**
 * « Nouvelle playlist » : son nom, puis la playlist créée, vide. [scope] : celui de l'écran, qui
 * survit à la fermeture de la boîte.
 */
@Composable
internal fun CreatePlaylistDialog(scope: CoroutineScope, onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    NewPlaylistDialog(onDismiss = onDismiss) { name ->
        onDismiss()
        scope.launch { catching { app.repository.createPlaylist(name) }.onFailure { nav.toast(it.readable()) } }
    }
}
