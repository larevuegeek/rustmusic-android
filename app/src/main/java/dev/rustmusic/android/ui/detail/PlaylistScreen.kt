package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.PlaylistRoute
import dev.rustmusic.android.ui.components.CollectionMenuSheet
import dev.rustmusic.android.ui.components.Field
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Loaded
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.fallbackIcon
import dev.rustmusic.android.ui.components.kind
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.AccentPresets
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.parseColor
import dev.rustmusic.android.ui.theme.toHex
import kotlinx.coroutines.launch

@Composable
fun PlaylistScreen(route: PlaylistRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val version by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val loaded = rememberLoad("playlist:${route.id}", version, library = false) { app.repository.playlist(route.id) }

    val playlist = (loaded.state as? Load.Ok)?.value?.first
    // Le même objet tant que le chargement ne change pas : la liste ne se reconstruit pas pour rien
    val tracks = remember(loaded) {
        Loaded(
            when (val s = loaded.state) {
                is Load.Ok -> Load.Ok(s.value.second, s.refreshing)
                is Load.Failed -> s
                Load.Loading -> Load.Loading
            },
            loaded.reload,
        )
    }
    val color = parseColor(playlist?.color) ?: Rm.colors.accent
    val icon = playlist?.fallbackIcon() ?: Icons.AutoMirrored.Rounded.QueueMusic
    var menu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    TrackCollection(
        title = playlist?.name ?: "",
        loaded = tracks,
        kind = playlist?.kind(),
        description = playlist?.description,
        color = color,
        emptyTitle = stringResource(R.string.browse_playlist_empty_title),
        emptyMessage = stringResource(R.string.browse_playlist_empty_message),
        emptyIcon = icon,
        actions = { if (playlist != null) TopActions(onMore = { menu = true }) },
        // Une playlist intelligente se remplit par ses règles : on n'en retire rien à la main
        onRemove = if (playlist?.isSmart == false) { t, index ->
            scope.launch {
                catching { app.repository.removeFromPlaylist(route.id, t, index) }
                    .onSuccess { nav.toast(str(R.string.browse_playlist_removed_from, playlist.name)) }
                    .onFailure { nav.toast(it.readable()) }
            }
        } else null,
    ) { m, list -> ListArt(m, list, color, icon, playlist?.name ?: "playlist") }

    if (menu && playlist != null) {
        PlaylistMenuSheet(
            playlist, (tracks.state as? Load.Ok)?.value.orEmpty(), color, icon,
            onEdit = { editing = true }, onDelete = { confirmDelete = true },
        ) { menu = false }
    }
    if (editing && playlist != null) PlaylistEditDialog(playlist) { editing = false }
    if (confirmDelete && playlist != null) {
        RmDialog(
            stringResource(R.string.browse_playlist_delete_title, playlist.name), onDismiss = { confirmDelete = false },
            confirm = stringResource(R.string.browse_delete), danger = true,
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    catching { app.repository.deletePlaylist(playlist.id) }
                        .onSuccess { nav.back(); nav.toast(str(R.string.browse_playlist_deleted)) }
                        .onFailure { nav.toast(it.readable()) }
                }
            },
        ) {
            Text(
                stringResource(R.string.browse_playlist_delete_text, plural(R.plurals.browse_tracks, playlist.trackCount)),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PlaylistMenuSheet(
    playlist: Playlist, tracks: List<Track>, color: Color, icon: ImageVector,
    onEdit: () -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit,
) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    CollectionMenuSheet(
        playlist.name, plural(R.plurals.browse_tracks, tracks.size), tracks,
        nextToast = stringResource(R.string.browse_playlist_next_toast), onDismiss = onDismiss, queue = tracks.isNotEmpty(),
        art = { m -> ListArt(m.clip(RoundedCornerShape(8.dp)), tracks, color, icon, playlist.name) },
    ) {
        Grouped {
            if (!playlist.isSmart) {
                MenuRow(stringResource(R.string.browse_playlist_edit_menu), Icons.Rounded.Edit) { close(onEdit) }
                Separator(start = 52.dp)
            }
            MenuRow(stringResource(if (playlist.pinned) R.string.browse_unpin_home else R.string.browse_pin_home), if (playlist.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin) {
                scope.launch {
                    catching { app.repository.setPlaylistPinned(playlist.id, !playlist.pinned) }
                        .onSuccess { close { nav.toast(str(if (playlist.pinned) R.string.browse_playlist_unpinned else R.string.browse_playlist_pinned)) } }
                        .onFailure { e -> close { nav.toast(e.readable()) } }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Grouped {
            MenuRow(stringResource(R.string.browse_playlist_delete), Icons.Rounded.DeleteOutline, tint = Rm.colors.danger) { close(onDelete) }
        }
    }
}

/** Nom, description et couleur de la playlist. */
@Composable
private fun PlaylistEditDialog(playlist: Playlist, onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(playlist.name) }
    var description by remember { mutableStateOf(playlist.description.orEmpty()) }
    var color by remember { mutableStateOf(parseColor(playlist.color) ?: AccentPresets.first().second) }
    var busy by remember { mutableStateOf(false) }
    RmDialog(
        stringResource(R.string.browse_playlist_edit_title), onDismiss = onDismiss, confirm = stringResource(R.string.browse_save), busy = busy,
        confirmEnabled = name.trim().isNotEmpty(),
        onConfirm = {
            busy = true
            scope.launch {
                catching { app.repository.updatePlaylist(playlist.id, name.trim(), description.trim(), color.toHex(), playlist.icon) }
                    .onSuccess { onDismiss(); nav.toast(str(R.string.browse_playlist_saved)) }
                    .onFailure { busy = false; nav.toast(it.readable()) }
            }
        },
    ) {
        Field(name, { name = it.take(128) }, stringResource(R.string.browse_playlist_field_name))
        Spacer(Modifier.height(10.dp))
        Field(description, { description = it.take(500) }, stringResource(R.string.browse_playlist_field_description))
        Spacer(Modifier.height(16.dp))
        Overline(stringResource(R.string.browse_playlist_color))
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AccentPresets.forEach { (label, swatch) ->
                val active = swatch.toHex() == color.toHex()
                Box(
                    Modifier.size(26.dp).clip(CircleShape)
                        .then(if (active) Modifier.border(2.dp, Color.White, CircleShape).padding(3.dp) else Modifier)
                        .clip(CircleShape).background(swatch).clickable(onClickLabel = label) { color = swatch },
                )
            }
        }
    }
}
