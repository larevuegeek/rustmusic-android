package dev.rustmusic.android.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.theme.Rm

/**
 * Le menu d'une liste de titres (album, artiste, playlist, mix) : en tête son image [art] (56 dp),
 * son nom et [subtitle] ; puis, si [queue], « Lire ensuite » et « Ajouter à la file d'attente »
 * (précédés de « Lire » avec [playRow]), et enfin les groupes propres à la liste ([content]).
 * [nextToast] et [queueToast] : ce qu'on annonce après ces deux actions.
 */
@Composable
fun CollectionMenuSheet(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    nextToast: String,
    onDismiss: () -> Unit,
    art: @Composable (Modifier) -> Unit,
    queueToast: String = stringResource(R.string.comp_added_to_queue),
    queue: Boolean = true,
    playRow: Boolean = false,
    oneLineSubtitle: Boolean = false,
    content: @Composable RmSheetScope.() -> Unit,
) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    RmBottomSheet(onDismiss) {
        Column(Modifier.padding(bottom = 28.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                art(Modifier.size(56.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        subtitle, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                        maxLines = if (oneLineSubtitle) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (queue) {
                Grouped {
                    if (playRow) {
                        MenuRow(stringResource(R.string.comp_play), Icons.Rounded.PlayArrow) { app.player.play(tracks); close() }
                        Separator(start = 52.dp)
                    }
                    MenuRow(stringResource(R.string.comp_play_next), Icons.Rounded.SubdirectoryArrowRight) {
                        app.player.playNext(tracks); close { nav.toast(nextToast) }
                    }
                    Separator(start = 52.dp)
                    MenuRow(stringResource(R.string.comp_add_to_queue), Icons.AutoMirrored.Rounded.QueueMusic) {
                        app.player.addToQueue(tracks); close { nav.toast(queueToast) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            content()
        }
    }
}
