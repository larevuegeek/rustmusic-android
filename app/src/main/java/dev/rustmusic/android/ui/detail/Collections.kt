package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.saveable.rememberSaveable
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Genre
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.components.ArtistCircle
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.Segmented
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.library.albumGrid
import dev.rustmusic.android.ui.theme.MonoStyle
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.MixRoute
import dev.rustmusic.android.ui.mixes.MixMenuSheet
import dev.rustmusic.android.ui.PlaylistRoute
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Loaded
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.PlayShuffleRow
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.Rm
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.em
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.library.Toolbar
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.rounded.Album
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.genreIconRes
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.library.AlbumListRow
import dev.rustmusic.android.ui.library.ArtistCell
import dev.rustmusic.android.ui.library.AlbumSort
import dev.rustmusic.android.ui.library.sortedFor
import dev.rustmusic.android.ui.onboarding.Field
import dev.rustmusic.android.ui.theme.AccentPresets
import dev.rustmusic.android.ui.theme.TextFamily
import dev.rustmusic.android.ui.theme.parseColor
import dev.rustmusic.android.ui.theme.toHex
import kotlinx.coroutines.launch

/** Les tris d'une liste de titres ; le premier garde l'ordre de la liste. */
private enum class TrackSort { Order, Title, Artist, Album, Duration }

private fun sortLabel(s: TrackSort, orderLabel: String) = when (s) {
    TrackSort.Order -> orderLabel
    TrackSort.Title -> "Titre"
    TrackSort.Artist -> "Artiste"
    TrackSort.Album -> "Album"
    TrackSort.Duration -> "Durée"
}

/**
 * Page d'une liste de titres (playlist, titres aimés, mix) : la pochette devant son disque sur le
 * fond flouté, titre, lecture, tri et titres. [onRemove] reçoit le titre et sa position d'origine.
 */
@Composable
private fun TrackCollection(
    title: String,
    loaded: Loaded<List<Track>>,
    kind: String?,
    description: String? = null,
    color: Color = Rm.colors.accent,
    emptyTitle: String = "Aucun titre",
    emptyMessage: String = "Cette liste est vide pour l'instant.",
    emptyIcon: ImageVector = Icons.Rounded.MusicOff,
    orderLabel: String = "Ordre de la playlist",
    actions: @Composable (() -> Unit)? = null,
    onRemove: ((Track, Int) -> Unit)? = null,
    art: @Composable (Modifier, List<Track>) -> Unit,
) {
    val app = LocalContext.current.app
    val c = Rm.colors
    var sort by rememberSaveable { mutableStateOf(TrackSort.Order) }
    val tracks = (loaded.state as? Load.Ok)?.value.orEmpty()

    DetailScaffold(title, collapseAfter = 2, actions = actions) {
        item {
            Box(Modifier.fillMaxWidth()) {
                val cover = tracks.firstNotNullOfOrNull { it.thumbnailPath }
                if (cover != null) BlurredBackdrop(cover, title, Modifier.matchParentSize())
                else Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to color.copy(alpha = 0.38f), 1f to c.background)))
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    VinylSleeve(
                        tracks, 220.dp,
                        label = { m -> Box(m.background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.35f))))) },
                        art = { m -> art(m, tracks) },
                    )
                    Spacer(Modifier.height(26.dp))
                    if (kind != null) {
                        Text(
                            kind.uppercase(), color = c.accentText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em),
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    val long = title.length > 26
                    Text(
                        title, color = c.label, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold,
                            fontSize = if (long) 26.sp else 32.sp, lineHeight = if (long) 30.sp else 36.sp, letterSpacing = (-0.03).em,
                        ),
                    )
                    if (!description.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(description, color = c.soft, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    }
                    if (tracks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        val size = tracks.sumOf { it.fileSize ?: 0L }
                        Text(
                            listOfNotNull(
                                plural(tracks.size.toLong(), "titre", "titres"),
                                formatLongDuration(tracks.sumOf { it.duration ?: 0.0 }),
                                size.takeIf { it > 0 }?.let(::fileSize),
                            ).joinToString(" · "),
                            color = c.secondary, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        loadItems(loaded) { list ->
            if (list.isEmpty()) {
                item { CollectionEmpty(emptyTitle, emptyMessage, emptyIcon, color) }
                return@loadItems
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Lire", Icons.Rounded.PlayArrow, { app.player.play(list) }, Modifier.weight(1f))
                    GlassButton("Aléatoire", Icons.Rounded.Shuffle, Modifier.weight(1f)) { app.player.play(list, shuffle = true) }
                }
            }
            val sorts = TrackSort.entries.map { sortLabel(it, orderLabel) }
            item {
                Toolbar(
                    plural(list.size.toLong(), "titre", "titres"), sortLabel(sort, orderLabel), sorts,
                    onSort = { sort = TrackSort.entries[it] }, grid = null, onGrid = {},
                )
            }
            val indexed = list.withIndex().toList()
            val shown = when (sort) {
                TrackSort.Order -> indexed
                TrackSort.Title -> indexed.sortedBy { it.value.title.lowercase() }
                TrackSort.Artist -> indexed.sortedWith(compareBy({ it.value.artist?.lowercase() ?: "" }, { it.value.album?.lowercase() ?: "" }, { it.value.trackNumber ?: 0 }))
                TrackSort.Album -> indexed.sortedWith(compareBy({ it.value.album?.lowercase() ?: "" }, { it.value.discNumber }, { it.value.trackNumber ?: 0 }))
                TrackSort.Duration -> indexed.sortedByDescending { it.value.duration ?: 0.0 }
            }
            val queue = shown.map { it.value }
            items(shown.size, key = { "${shown[it].value.id}#${shown[it].index}" }) { i ->
                val (origin, t) = shown[i]
                TrackRow(
                    t, onClick = { app.player.play(queue, i) },
                    divider = i < shown.lastIndex,
                    onRemove = onRemove?.let { remove -> { remove(t, origin) } },
                )
            }
        }
    }
}

/** Liste vide : un rond teinté de la couleur de la liste, son icône et deux lignes. */
@Composable
private fun CollectionEmpty(title: String, message: String, icon: ImageVector, color: Color) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = lerp(color, Color.White, 0.3f), modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(message, color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

/** La pochette d'une liste : mosaïque des pochettes de ses titres, ou la couleur et l'icône. */
@Composable
private fun ListArt(modifier: Modifier, tracks: List<Track>, color: Color, icon: ImageVector, seed: String) {
    val covers = remember(tracks) { tracks.mapNotNull { it.thumbnailPath }.distinct().take(4) }
    Box(modifier) {
        if (covers.isNotEmpty()) Mosaic(covers, seed, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
        else Box(
            Modifier.fillMaxSize().background(Brush.linearGradient(listOf(lerp(color, Color.Black, 0.1f), lerp(color, Color.Black, 0.6f)))),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(84.dp)) }
        // Reflet de carton glacé, comme les pochettes de l'accueil
        Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
    }
}

@Composable
private fun GradientArt(hue: Float, label: String?, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.linearGradient(listOf(Color.hsv(hue, 0.55f, 0.66f), Color.hsv((hue + 35) % 360, 0.72f, 0.28f)))
        ),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Icon(icon, null, tint = Color.White, modifier = Modifier.size(96.dp))
        if (label != null) {
            Text(
                label, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center,
                lineHeight = 32.sp, modifier = Modifier.padding(20.dp).align(Alignment.BottomStart),
            )
        }
    }
}

@Composable
fun PlaylistScreen(route: PlaylistRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val loaded = rememberLoad("playlist:${route.id}") { app.repository.playlist(route.id) }
    val version by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    LaunchedEffect(version) { if (version > 0) loaded.reload() }

    val playlist = (loaded.state as? Load.Ok)?.value?.first
    val tracks = Loaded(
        when (val s = loaded.state) {
            is Load.Ok -> Load.Ok(s.value.second, s.refreshing)
            is Load.Failed -> s
            Load.Loading -> Load.Loading
        },
        loaded.reload,
    )
    val color = parseColor(playlist?.color) ?: Rm.colors.accent
    val icon = if (playlist?.isSmart == true) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.QueueMusic
    var menu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    TrackCollection(
        title = playlist?.name ?: "",
        loaded = tracks,
        kind = when {
            playlist == null -> null
            playlist.isMix -> "Mix"
            playlist.isSmart -> "Playlist intelligente"
            else -> "Playlist"
        },
        description = playlist?.description,
        color = color,
        emptyTitle = "Playlist vide",
        emptyMessage = "Ajoutez des titres depuis leur menu « … » : « Ajouter à une playlist ».",
        emptyIcon = icon,
        actions = { if (playlist != null) Box(Modifier.padding(end = 8.dp)) { GlassRound(Icons.Rounded.MoreHoriz, "Plus d'options") { menu = true } } },
        // Une playlist intelligente se remplit par ses règles : on n'en retire rien à la main
        onRemove = if (playlist?.isSmart == false) { t, index ->
            scope.launch {
                runCatching { app.repository.removeFromPlaylist(route.id, t, index) }
                    .onSuccess { nav.toast("Retiré de « ${playlist.name} »") }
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
            "Supprimer « ${playlist.name} » ?", onDismiss = { confirmDelete = false },
            confirm = "Supprimer", danger = true,
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    runCatching { app.repository.deletePlaylist(playlist.id) }
                        .onSuccess { nav.back(); nav.toast("Playlist supprimée") }
                        .onFailure { nav.toast(it.readable()) }
                }
            },
        ) {
            Text(
                "La playlist et ses ${plural(playlist.trackCount, "titre", "titres")} seront supprimés du serveur. Les fichiers restent dans la bibliothèque.",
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
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun close(then: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); then() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Rm.colors.bar, dragHandle = null) {
        Column(Modifier.padding(bottom = 28.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                ListArt(Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)), tracks, color, icon, playlist.name)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(plural(tracks.size.toLong(), "titre", "titres"), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (tracks.isNotEmpty()) {
                Grouped {
                    MenuRow("Lire ensuite", Icons.Rounded.SubdirectoryArrowRight) {
                        app.player.playNext(tracks); close { nav.toast("La playlist sera lue ensuite") }
                    }
                    Separator(start = 52.dp)
                    MenuRow("Ajouter à la file d'attente", Icons.AutoMirrored.Rounded.QueueMusic) {
                        app.player.addToQueue(tracks); close { nav.toast("Ajouté à la file d'attente") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Grouped {
                if (!playlist.isSmart) {
                    MenuRow("Modifier…", Icons.Rounded.Edit) { close(onEdit) }
                    Separator(start = 52.dp)
                }
                MenuRow(if (playlist.pinned) "Retirer de l'accueil" else "Épingler à l'accueil", if (playlist.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin) {
                    scope.launch {
                        runCatching { app.repository.setPlaylistPinned(playlist.id, !playlist.pinned) }
                            .onSuccess { close { nav.toast(if (playlist.pinned) "Retirée de l'accueil" else "Épinglée à l'accueil") } }
                            .onFailure { e -> close { nav.toast(e.readable()) } }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Grouped {
                MenuRow("Supprimer la playlist", Icons.Rounded.DeleteOutline, tint = Rm.colors.danger) { close(onDelete) }
            }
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
        "Modifier la playlist", onDismiss = onDismiss, confirm = "Enregistrer", busy = busy,
        confirmEnabled = name.trim().isNotEmpty(),
        onConfirm = {
            busy = true
            scope.launch {
                runCatching { app.repository.updatePlaylist(playlist.id, name.trim(), description.trim(), color.toHex(), playlist.icon) }
                    .onSuccess { onDismiss(); nav.toast("Playlist enregistrée") }
                    .onFailure { busy = false; nav.toast(it.readable()) }
            }
        },
    ) {
        Field(name, { name = it.take(128) }, "Nom")
        Spacer(Modifier.height(10.dp))
        Field(description, { description = it.take(500) }, "Description")
        Spacer(Modifier.height(16.dp))
        Text(
            "COULEUR", color = Rm.colors.accentText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
        )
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

@Composable
fun LikedScreen() {
    val app = LocalContext.current.app
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    val loaded = rememberLoad("liked") { app.repository.likedTracks() }
    // Un morceau retiré des favoris disparaît de la liste
    val filtered = when (val s = loaded.state) {
        is Load.Ok -> Loaded(s.copy(value = s.value.filter { it.path in liked }), loaded.reload)
        else -> loaded
    }
    val accent = Rm.colors.accent
    TrackCollection(
        title = "Titres aimés",
        loaded = filtered,
        kind = "Collection",
        color = accent,
        emptyTitle = "Aucun titre aimé",
        emptyMessage = "Touchez le cœur d'un titre pour le retrouver ici.",
        emptyIcon = Glyphs.Liked,
        orderLabel = "Date d'ajout",
    ) { m, _ ->
        Box(m.background(Brush.linearGradient(listOf(lerp(accent, Color.White, 0.08f), lerp(accent, Color.Black, 0.45f)))), contentAlignment = Alignment.Center) {
            Icon(Glyphs.Liked, null, tint = Color.White, modifier = Modifier.size(88.dp))
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
        }
    }
}

@Composable
fun MixScreen(route: MixRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    // Chaque nouveau tirage relit le mix sans passer par le cache
    var round by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val loaded = rememberLoad("mix:${route.kind}:${route.genre}:${route.decade}:$round") {
        app.repository.mix(route.kind, route.genre, route.decade, fresh = round > 0)
    }
    val color = Color.hsv(route.hue, 0.55f, 0.6f)
    val tracks = (loaded.state as? Load.Ok)?.value.orEmpty()
    TrackCollection(
        title = route.title,
        loaded = loaded,
        kind = when (route.kind) {
            "genre" -> "Mix · genre"
            "decennie" -> "Mix · décennie"
            else -> "Mix"
        },
        description = when {
            // « 160 titres · 7 artistes » ferait doublon avec le compte du tirage
            route.kind == "genre" -> Regex("""(\d+) artistes?""").find(route.subtitle)?.groupValues?.get(1)?.let { "Tiré parmi $it artistes, renouvelé chaque jour" }
            else -> route.subtitle
        }?.ifBlank { null } ?: "Renouvelé chaque jour",
        color = color,
        emptyTitle = "Mix vide",
        emptyMessage = "Pas assez de titres pour ce mix.",
        emptyIcon = Icons.Rounded.Shuffle,
        orderLabel = "Ordre du mix",
        actions = { Box(Modifier.padding(end = 8.dp)) { GlassRound(Icons.Rounded.MoreHoriz, "Actions du mix") { menu = true } } },
    ) { m, list -> ListArt(m, list, color, Icons.Rounded.Shuffle, route.title) }

    if (menu) {
        MixMenuSheet(
            route.title, null, tracks,
            onRedraw = { round++; nav.toast("Nouveau tirage") },
            onDismiss = { menu = false },
        )
    }
}

private data class GenrePage(
    val libraryId: Long,
    val genre: Genre?,
    val albums: List<Album>,
    /** Les artistes du genre, du plus présent (albums du genre) au moins présent. */
    val artists: List<Artist>,
    val tracks: List<Track>,
)

private enum class GenreTab(val label: String) { Albums("Albums"), Artists("Artistes"), Tracks("Morceaux") }

private val GenreAlbumSorts = listOf(AlbumSort.Year, AlbumSort.Recent, AlbumSort.Title, AlbumSort.Artist, AlbumSort.Quality)

/**
 * Page d'un genre, comme l'album et la playlist : la mosaïque de ses pochettes devant un disque à
 * l'étiquette du genre (son icône du bureau), titre, chiffres, artistes phares en liens ; le mix
 * du genre et l'aléatoire ; albums, artistes et morceaux en onglets de texte.
 */
@Composable
fun GenreScreen(route: GenreRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val c = Rm.colors
    val loaded = rememberLoad("genre:${route.name}") {
        coroutineScope {
            val genres = async { runCatching { app.repository.genres() }.getOrDefault(emptyList()) }
            val albums = async { app.repository.albums() }
            val artists = async { app.repository.artists() }
            val tracks = async { app.repository.genreTracks(route.name) }
            val genre = genres.await().firstOrNull { it.name.equals(route.name, ignoreCase = true) }
            val own = albums.await().filter { !it.participation && it.genre.equals(route.name, ignoreCase = true) }
            val byId = artists.await().associateBy { it.id }
            val byName = artists.await().associateBy { it.name.lowercase() }
            val ranked = own.groupBy { it.artistId ?: it.artist.lowercase() }.entries
                .sortedByDescending { it.value.size }
                .mapNotNull { (key, list) -> byId[key] ?: byName[list.first().artist.lowercase()] }
                .distinctBy { it.id }
            GenrePage(
                libraryId = app.repository.libraryId(),
                genre = genre,
                albums = own,
                artists = ranked,
                tracks = tracks.await(),
            )
        }
    }
    var tab by rememberSaveable { mutableStateOf(GenreTab.Albums) }
    var albumSort by rememberSaveable { mutableStateOf(AlbumSort.Year) }
    var grid by rememberSaveable { mutableStateOf(true) }
    var trackSort by rememberSaveable { mutableStateOf(TrackSort.Title) }
    val hue = remember(route.name) { hueOf(route.name) }
    val color = Color.hsv(hue, 0.55f, 0.62f)
    val icon = painterResource(remember(route.name) { genreIconRes(route.name) })
    val page = (loaded.state as? Load.Ok)?.value

    fun playMix() = scope.launch {
        runCatching { app.repository.mix("genre", route.name) }
            .onSuccess { if (it.isNotEmpty()) app.player.play(it) else page?.let { p -> app.player.play(p.tracks, shuffle = true) } }
            .onFailure { nav.toast(it.readable()) }
    }

    DetailScaffold(route.name, collapseAfter = 2) {
        item {
            Box(Modifier.fillMaxWidth()) {
                // Lueur de la couleur du genre, comme sa tuile
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(0f to Color.hsv(hue, 0.5f, 0.34f), 0.55f to Color.hsv(hue, 0.45f, 0.16f).copy(alpha = 0.55f), 1f to c.background),
                    ),
                )
                Column(
                    Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val covers = remember(page) {
                        page?.genre?.covers?.takeIf { it.size >= 4 } ?: page?.albums.orEmpty().mapNotNull { it.cover }.distinct().take(4)
                    }
                    VinylSleeve(
                        page?.tracks.orEmpty(), 220.dp,
                        label = { m ->
                            Box(m.background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.45f)))), contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = Color.hsv(hue, 0.25f, 0.98f), modifier = Modifier.fillMaxSize(0.5f).graphicsLayer { rotationZ = -12f })
                            }
                        },
                        art = { m ->
                            if (covers.isNotEmpty()) Mosaic(covers, route.name, m, RoundedCornerShape(0.dp))
                            else Box(
                                m.background(Brush.linearGradient(listOf(Color.hsv(hue, 0.45f, 0.4f), Color.hsv(hue, 0.55f, 0.14f)))),
                                contentAlignment = Alignment.Center,
                            ) { Icon(icon, null, tint = Color.hsv(hue, 0.3f, 0.96f), modifier = Modifier.size(84.dp).graphicsLayer { rotationZ = -12f }) }
                        },
                    )
                    Spacer(Modifier.height(26.dp))
                    // L'icône du genre (celle de sa tuile) devant l'étiquette
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, null, tint = Color.hsv(hue, 0.3f, 0.96f), modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = -12f })
                        Spacer(Modifier.width(7.dp))
                        Text("GENRE", color = c.accentText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em))
                    }
                    Spacer(Modifier.height(6.dp))
                    val long = route.name.length > 22
                    Text(
                        route.name, color = c.label, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold,
                            fontSize = if (long) 28.sp else 34.sp, lineHeight = if (long) 32.sp else 38.sp, letterSpacing = (-0.03).em,
                        ),
                    )
                    if (page != null) {
                        Spacer(Modifier.height(10.dp))
                        val years = page.albums.mapNotNull { it.year }.filter { it in 1900..2100 }
                        Text(
                            listOfNotNull(
                                plural(page.albums.size.toLong().takeIf { it > 0 } ?: (page.genre?.totalAlbums ?: 0), "album", "albums"),
                                plural(page.tracks.size.toLong(), "titre", "titres"),
                                plural(page.artists.size.toLong(), "artiste", "artistes").takeIf { page.artists.isNotEmpty() },
                                years.takeIf { it.isNotEmpty() }?.let { y -> if (y.min() == y.max()) "${y.min()}" else "${y.min()} – ${y.max()}" },
                            ).joinToString(" · "),
                            color = c.secondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                        )
                        // Les artistes phares, chacun vers sa page
                        val top = page.artists.take(3)
                        if (top.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                top.forEachIndexed { i, a ->
                                    if (i > 0) Text(" · ", color = c.tertiary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        a.name, color = c.soft, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(6.dp))
                                            .clickable { nav.open(ArtistRoute(page.libraryId, a.id)) }.padding(horizontal = 2.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
        loadItems(loaded) { p ->
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryButton("Lancer le mix", Icons.Rounded.PlayArrow, { playMix() }, Modifier.weight(1f))
                    GlassButton("Aléatoire", Icons.Rounded.Shuffle, Modifier.weight(1f)) { app.player.play(p.tracks, shuffle = true) }
                }
            }
            item {
                TextTabs(GenreTab.entries.map { it.label }, tab.ordinal, Modifier.padding(top = 18.dp)) { tab = GenreTab.entries[it] }
            }
            when (tab) {
                GenreTab.Albums -> {
                    if (p.albums.isEmpty()) {
                        item { CollectionEmpty("Aucun album", "Aucun album n'est classé dans ce genre.", Icons.Rounded.Album, color) }
                        return@loadItems
                    }
                    item {
                        Toolbar(
                            plural(p.albums.size.toLong(), "album", "albums"), albumSort.label, GenreAlbumSorts.map { it.label },
                            onSort = { albumSort = GenreAlbumSorts[it] }, grid = grid, onGrid = { grid = it },
                        )
                    }
                    val sorted = p.albums.sortedFor(albumSort)
                    if (grid) {
                        val rows = sorted.chunked(2)
                        items(rows.size, key = { "ga-" + rows[it].joinToString { a -> a.id } }) { i ->
                            Row(Modifier.padding(horizontal = 20.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                rows[i].forEach { a ->
                                    AlbumCard(a.title, a.artist.ifBlank { null }, a.cover, width = null, badge = a.quality(), year = a.year, modifier = Modifier.weight(1f)) {
                                        nav.open(AlbumRoute(a.libraryId, a.id))
                                    }
                                }
                                if (rows[i].size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    } else {
                        items(sorted.size, key = { "gl-" + sorted[it].id }) { i ->
                            val a = sorted[i]
                            AlbumListRow(a) { nav.open(AlbumRoute(a.libraryId, a.id)) }
                        }
                    }
                }
                GenreTab.Artists -> {
                    item {
                        Text(
                            plural(p.artists.size.toLong(), "artiste", "artistes") + " · du plus présent au moins présent",
                            color = c.secondary, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
                        )
                    }
                    val rows = p.artists.chunked(3)
                    items(rows.size, key = { "gr-" + rows[it].joinToString { a -> a.id } }) { i ->
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                            rows[i].forEach { a -> ArtistCell(a, Modifier.weight(1f)) { nav.open(ArtistRoute(p.libraryId, a.id)) } }
                            repeat(3 - rows[i].size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                GenreTab.Tracks -> {
                    if (p.tracks.isEmpty()) {
                        item { CollectionEmpty("Aucun morceau", "Ce genre est vide.", Icons.Rounded.MusicOff, color) }
                        return@loadItems
                    }
                    val sorts = TrackSort.entries.drop(1)
                    item {
                        Toolbar(
                            plural(p.tracks.size.toLong(), "titre", "titres"), sortLabel(trackSort, ""), sorts.map { sortLabel(it, "") },
                            onSort = { trackSort = sorts[it] }, grid = null, onGrid = {},
                        )
                    }
                    val shown = when (trackSort) {
                        // « "Heroes" » et « ...Baby One More Time » se rangent à leur première lettre
                        TrackSort.Order, TrackSort.Title -> p.tracks.sortedBy { t -> t.title.trimStart { !it.isLetterOrDigit() }.lowercase() }
                        TrackSort.Artist -> p.tracks.sortedWith(compareBy({ it.artist?.lowercase() ?: "" }, { it.album?.lowercase() ?: "" }, { it.trackNumber ?: 0 }))
                        TrackSort.Album -> p.tracks.sortedWith(compareBy({ it.album?.lowercase() ?: "" }, { it.discNumber }, { it.trackNumber ?: 0 }))
                        TrackSort.Duration -> p.tracks.sortedByDescending { it.duration ?: 0.0 }
                    }
                    items(shown.size, key = { "gt-${shown[it].id}#$it" }) { i ->
                        TrackRow(shown[i], onClick = { app.player.play(shown, i) }, divider = i < shown.lastIndex)
                    }
                }
            }
        }
    }
}
