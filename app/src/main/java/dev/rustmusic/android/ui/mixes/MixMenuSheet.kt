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
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.CollectionMenuSheet
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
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
        listOfNotNull(tag?.lowercase()?.replaceFirstChar { it.uppercase() }, tracks.takeIf { it.isNotEmpty() }?.let { mixPreview(it).meta }).joinToString(" · "),
        tracks, nextToast = "Le mix sera lu ensuite", onDismiss = onDismiss, queue = tracks.isNotEmpty(), playRow = true,
        art = { m -> Mosaic(tracks.mapNotNull { it.thumbnailPath }, title, m, RoundedCornerShape(8.dp), icon = Icons.Rounded.Shuffle) },
    ) {
        Grouped {
            MenuRow("Nouveau tirage", Icons.Rounded.Refresh) { scope.launch { onRedraw(); close() } }
            if (tracks.isNotEmpty()) {
                Separator(start = 52.dp)
                MenuRow("Garder en playlist", Icons.AutoMirrored.Rounded.PlaylistAdd) {
                    val name = "$title · ${SimpleDateFormat("d MMM yyyy", Locale.FRENCH).format(Date())}"
                    scope.launch {
                        catching {
                            // Sans identifiant dans la réponse, la playlist existe quand même : on la retrouve par son nom
                            val id = app.repository.createPlaylist(name)
                                ?: app.repository.playlists().lastOrNull { it.name == name }?.id
                                ?: error("Playlist non créée")
                            app.repository.addToPlaylist(id, tracks)
                        }.onSuccess { close { nav.toast("${plural(tracks.size.toLong(), "titre gardé", "titres gardés")} dans « $name »") } }
                            .onFailure { e -> close { nav.toast(e.readable()) } }
                    }
                }
            }
        }
        // Vos mix : modifier les ingrédients, supprimer
        if (onEdit != null || onDelete != null) {
            Spacer(Modifier.height(12.dp))
            Grouped {
                if (onEdit != null) MenuRow("Modifier le mix", Icons.Rounded.Tune) { close(onEdit) }
                if (onEdit != null && onDelete != null) Separator(start = 52.dp)
                if (onDelete != null) MenuRow("Supprimer le mix", Icons.Rounded.DeleteOutline, tint = Rm.colors.danger) { confirmDelete = true }
            }
        }
        if (confirmDelete && onDelete != null) {
            RmDialog(
                "Supprimer « $title » ?", onDismiss = { confirmDelete = false }, confirm = "Supprimer", danger = true,
                onConfirm = {
                    confirmDelete = false
                    scope.launch { catching { onDelete() }.onFailure { nav.toast(it.readable()) }; close() }
                },
            ) {
                Text(
                    "Le mix et ses ingrédients seront supprimés. Les playlists gardées depuis ce mix restent.",
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
