package dev.rustmusic.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

/** Les actions d'un morceau (appui long, bouton « … »), en feuille du bas. */
@Composable
fun TrackMenuSheet(track: Track, onRemove: (() -> Unit)? = null, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val app = context.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    val isLiked = track.path in liked
    var pickPlaylist by remember { mutableStateOf(false) }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); then() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = Rm.colors.bar,
        dragHandle = null,
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.size(56.dp), RoundedCornerShape(6.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(track.artist, track.album).joinToString(" — "),
                        color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    QualityBadge(track.quality())
                }
            }

            if (!pickPlaylist) {
                Grouped {
                    MenuRow("Lire ensuite", Icons.Rounded.SubdirectoryArrowRight) {
                        app.player.playNext(track); close { nav.toast("Lu ensuite") }
                    }
                    Separator(start = 52.dp)
                    MenuRow("Ajouter à la file d'attente", Icons.AutoMirrored.Rounded.QueueMusic) {
                        app.player.addToQueue(listOf(track)); close { nav.toast("Ajouté à la file d'attente") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Grouped {
                    MenuRow(if (isLiked) "Retirer des favoris" else "J'aime", if (isLiked) Glyphs.Liked else Glyphs.Like) {
                        scope.launch {
                            runCatching { app.repository.setLiked(track, !isLiked) }
                                .onFailure { nav.toast(it.readable()) }
                        }
                        close()
                    }
                    Separator(start = 52.dp)
                    MenuRow("Ajouter à une playlist…", Icons.AutoMirrored.Rounded.PlaylistAdd) { pickPlaylist = true }
                }
                Spacer(Modifier.height(12.dp))
                Grouped {
                    if (track.albumId != null && track.libraryId != null) {
                        MenuRow("Voir l'album", Icons.Rounded.Album) {
                            close { nav.open(AlbumRoute(track.libraryId, track.albumId)) }
                        }
                        Separator(start = 52.dp)
                    }
                    if (track.artistId != null && track.libraryId != null) {
                        MenuRow("Voir l'artiste", Icons.Rounded.Person) {
                            close { nav.open(ArtistRoute(track.libraryId, track.artistId)) }
                        }
                    }
                }
                if (onRemove != null) {
                    Spacer(Modifier.height(12.dp))
                    Grouped {
                        MenuRow("Retirer de la playlist", Icons.Rounded.RemoveCircleOutline, tint = Rm.colors.danger) { close { onRemove() } }
                    }
                }
            } else {
                PlaylistPicker(listOf(track), onDone = { message -> close { message?.let(nav::toast) } })
            }
        }
    }
}

@Composable
fun PlaylistPicker(tracks: List<Track>, onDone: (String?) -> Unit) {
    val app = LocalContext.current.app
    val scope = rememberCoroutineScope()
    var playlists by remember { mutableStateOf<List<Playlist>?>(null) }
    var creating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        runCatching { app.repository.playlists() }
            .onSuccess { list -> playlists = list.filter { !it.isSmart } }
            .onFailure { error = it.readable() }
    }

    fun add(p: Playlist) = scope.launch {
        runCatching { tracks.forEach { app.repository.addToPlaylist(p.id, it) } }
            .onSuccess { onDone("Ajouté à « ${p.name} »") }
            .onFailure { onDone(it.readable()) }
    }

    Text("Ajouter à une playlist", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp))
    Grouped {
        MenuRow("Nouvelle playlist…", Icons.Rounded.Add) { creating = true }
    }
    Spacer(Modifier.height(12.dp))
    when {
        error != null -> Text(error!!, color = Rm.colors.secondary, modifier = Modifier.padding(20.dp))
        playlists == null -> CenteredProgress(Modifier.heightIn(max = 160.dp))
        else -> LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(playlists!!.size) { i ->
                val p = playlists!![i]
                Row(
                    Modifier.fillMaxWidth().clickable { add(p) }.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(p.cover, p.name, Modifier.size(44.dp), RoundedCornerShape(5.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(p.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                        Text(if (p.trackCount == 0L) "Vide" else plural(p.trackCount, "morceau", "morceaux"), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (creating) {
        NewPlaylistDialog(onDismiss = { creating = false }) { name ->
            creating = false
            scope.launch {
                runCatching {
                    val id = app.repository.createPlaylist(name)
                        ?: app.repository.playlists().lastOrNull { it.name == name }?.id
                        ?: error("Playlist introuvable")
                    tracks.forEach { app.repository.addToPlaylist(id, it) }
                }.onSuccess { onDone("Ajouté à « $name »") }.onFailure { onDone(it.readable()) }
            }
        }
    }
}

@Composable
fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Rm.colors.surface,
        title = { Text("Nouvelle playlist") },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                placeholder = { Text("Titre") }, shape = RoundedCornerShape(10.dp),
            )
        },
        confirmButton = {
            TextButton(enabled = name.trim().length >= 2, onClick = { onCreate(name.trim()) }) {
                Text("Créer", color = Rm.colors.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler", color = Rm.colors.secondary) } },
    )
}

@Composable
fun MenuRow(text: String, icon: ImageVector, tint: androidx.compose.ui.graphics.Color? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint ?: Rm.colors.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = tint ?: Rm.colors.label)
    }
}
