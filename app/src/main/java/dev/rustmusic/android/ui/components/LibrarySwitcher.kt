package dev.rustmusic.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** « Musique · 4 812 titres ▾ » : la bibliothèque active, et le choix d'une autre s'il y en a plusieurs. */
@Composable
fun LibrarySwitcher(modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    val scope = rememberCoroutineScope()
    // La bibliothèque active seulement : pas de recomposition quand les jetons se renouvellent
    val libraryId by remember(app) { app.store.state.map { it.libraryId }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(app.store.current.libraryId)
    val libraries = rememberLoad("libraries", library = false) { app.repository.libraries(force = true) }
    val libs = (libraries.state as? Load.Ok)?.value.orEmpty()
    if (libs.isEmpty()) return
    val active = libs.firstOrNull { it.id == libraryId } ?: libs.firstOrNull { it.isDefault } ?: libs.first()
    var menu by remember { mutableStateOf(false) }

    Box(modifier) {
        Row(
            Modifier
                .heightIn(min = 32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = libs.size > 1) { menu = true }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${active.name} · ${plural(R.plurals.comp_tracks, active.totalTracks)}", color = Rm.colors.secondary, style = MaterialTheme.typography.labelMedium)
            if (libs.size > 1) Icon(Icons.Rounded.ExpandMore, stringResource(R.string.comp_change_library), tint = Rm.colors.secondary, modifier = Modifier.size(18.dp))
        }
        ChoiceMenu(
            menu, stringResource(R.string.comp_library), libs.map { it.name }, libs.indexOf(active),
            onDismiss = { menu = false },
            subtitles = libs.map { "${plural(R.plurals.comp_tracks, it.totalTracks)} · ${plural(R.plurals.comp_albums, it.totalAlbums)}" },
            width = 260.dp, offsetY = 34.dp,
        ) { i ->
            menu = false
            scope.launch { app.store.update { it.copy(libraryId = libs[i].id) } }
        }
    }
}
