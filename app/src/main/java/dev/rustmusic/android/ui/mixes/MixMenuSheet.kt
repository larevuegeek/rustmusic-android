package dev.rustmusic.android.ui.mixes

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.pluralStr
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.CollectionMenuSheet
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Menu d'un mix (onglet et page) : lire, lire ensuite, file, nouveau tirage, garder en playlist
 * (le tirage figé dans une playlist « Nom · date »).
 */
@Composable
fun MixMenuSheet(
    title: String, tag: String?, tracks: List<Track>, onRedraw: suspend () -> Unit,
    onEdit: (() -> Unit)? = null, onDelete: (suspend () -> Unit)? = null, onDismiss: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    CollectionMenuSheet(
        title,
        listOfNotNull(tag?.lowercase()?.replaceFirstChar { it.uppercase() }, tracks.takeIf { it.isNotEmpty() }?.let { mixPreview(it).metaText() }).joinToString(" · "),
        tracks, nextToast = stringResource(R.string.mix_play_next_toast), onDismiss = onDismiss, queue = tracks.isNotEmpty(), playRow = true,
        art = { m -> Mosaic(tracks.mapNotNull { it.thumbnailPath }, title, m, RoundedCornerShape(8.dp), icon = Icons.Rounded.Shuffle) },
    ) {
        Grouped {
            MenuRow(stringResource(R.string.mix_redraw), Icons.Rounded.Refresh) { scope.launch { onRedraw(); close() } }
            if (tracks.isNotEmpty()) {
                Separator(start = 52.dp)
                MenuRow(stringResource(R.string.mix_keep_as_playlist), Icons.AutoMirrored.Rounded.PlaylistAdd) {
                    val name = "$title · ${DateFormat.getDateInstance(DateFormat.MEDIUM, Locale.getDefault()).format(Date())}"
                    scope.launch {
                        catching {
                            // Sans identifiant dans la réponse, la playlist existe quand même : on la retrouve par son nom
                            val id = app.repository.createPlaylist(name)
                                ?: app.repository.playlists().lastOrNull { it.name == name }?.id
                                ?: error(str(R.string.mix_playlist_not_created))
                            app.repository.addToPlaylist(id, tracks)
                        }.onSuccess { close { nav.toast(str(R.string.mix_kept_in_playlist, pluralStr(R.plurals.mix_tracks_kept, tracks.size.toLong()), name)) } }
                            .onFailure { e -> close { nav.toast(e.readable()) } }
                    }
                }
            }
        }
        // Vos mix : modifier les ingrédients, supprimer
        if (onEdit != null || onDelete != null) {
            Spacer(Modifier.height(12.dp))
            Grouped {
                if (onEdit != null) MenuRow(stringResource(R.string.mix_edit), Icons.Rounded.Tune) { close(onEdit) }
                if (onEdit != null && onDelete != null) Separator(start = 52.dp)
                if (onDelete != null) MenuRow(stringResource(R.string.mix_delete), Icons.Rounded.DeleteOutline, tint = Rm.colors.danger) { confirmDelete = true }
            }
        }
        if (confirmDelete && onDelete != null) {
            RmDialog(
                stringResource(R.string.mix_delete_confirm_title, title), onDismiss = { confirmDelete = false }, confirm = stringResource(R.string.mix_delete_confirm), danger = true,
                onConfirm = {
                    confirmDelete = false
                    scope.launch { catching { onDelete() }.onFailure { nav.toast(it.readable()) }; close() }
                },
            ) {
                Text(
                    stringResource(R.string.mix_delete_explanation),
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
