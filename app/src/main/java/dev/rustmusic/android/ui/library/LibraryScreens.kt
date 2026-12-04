package dev.rustmusic.android.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Genre
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LikedRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.Navigator
import dev.rustmusic.android.ui.PlaylistRoute
import dev.rustmusic.android.ui.SettingsRoute
import dev.rustmusic.android.ui.components.*
import dev.rustmusic.android.ui.onboarding.ProfileAvatar
import dev.rustmusic.android.ui.theme.Rm
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import dev.rustmusic.android.ui.theme.TextFamily
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.ui.unit.em
import dev.rustmusic.android.ui.home.GenreTile
import dev.rustmusic.android.ui.theme.parseColor
import dev.rustmusic.android.ui.home.PlaylistSleeve
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// ─── Racine de l'onglet ───

private enum class Section(val label: String) { Albums("Albums"), Artists("Artistes"), Songs("Morceaux"), Playlists("Playlists"), Genres("Genres"), Folders("Dossiers") }

private enum class GenreSort(val label: String) { Tracks("Nombre de titres"), Albums("Nombre d'albums"), Name("Nom") }

private enum class PlaylistSort(val label: String) { Order("Ordre"), Name("Nom"), Tracks("Nombre de titres"), Duration("Durée") }

private fun List<Playlist>.sortedFor(sort: PlaylistSort): List<Playlist> = when (sort) {
    PlaylistSort.Order -> this
    PlaylistSort.Name -> sortedBy { it.name.lowercase() }
    PlaylistSort.Tracks -> sortedWith(compareByDescending<Playlist> { it.trackCount }.thenBy { it.name.lowercase() })
    PlaylistSort.Duration -> sortedWith(compareByDescending<Playlist> { it.duration }.thenBy { it.name.lowercase() })
}

internal enum class AlbumSort(val label: String) { Recent("Ajout récent"), Title("Titre"), Artist("Artiste"), Year("Année"), Quality("Qualité") }

internal fun List<Album>.sortedFor(sort: AlbumSort): List<Album> = when (sort) {
    AlbumSort.Recent -> sortedByDescending { it.createdAt ?: "" }
    AlbumSort.Title -> sortedWith(compareBy({ it.title.initial().let { c -> if (c == '#') ' ' else c } }, { it.title.lowercase() }))
    AlbumSort.Artist -> sortedWith(compareBy({ it.artist.initial().let { c -> if (c == '#') ' ' else c } }, { it.artist.lowercase() }, { it.year ?: 0 }))
    AlbumSort.Year -> sortedByDescending { it.year ?: 0 }
    // DSD d'abord, puis profondeur et fréquence ; à égalité, les plus récents
    AlbumSort.Quality -> sortedWith(
        compareByDescending<Album> { if (it.maxBits == 1L) 1 else 0 }
            .thenByDescending { it.maxBits ?: 0L }.thenByDescending { it.maxSampleRate ?: 0L }
            .thenByDescending { it.createdAt ?: "" },
    )
}

private enum class SongSort(val label: String, val key: String, val dir: String) {
    Title("Titre", "title", "asc"), Artist("Artiste", "artist", "asc"), Album("Album", "album", "asc"),
    Recent("Ajout récent", "created_at", "desc"), Year("Année", "year", "desc"),
    Played("Plus écoutés", "play_count", "desc"), Quality("Qualité", "quality", "desc"),
}

private enum class ArtistSort(val label: String) { Name("Nom"), Tracks("Nombre de titres"), Albums("Nombre d'albums") }

@Composable
fun LibraryScreen() = LibraryContent(null)

/** Une section de la bibliothèque seule, quand elle est choisie comme onglet du bas. */
@Composable
fun LibrarySectionScreen(name: String) = LibraryContent(Section.entries.firstOrNull { it.name == name } ?: Section.Albums)

@Composable
private fun LibraryContent(fixed: Section?) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val profil = LocalProfil.current
    val scope = rememberCoroutineScope()
    val session by app.store.state.collectAsStateWithLifecycle()
    val lib = session.libraryId
    var section by rememberSaveable { mutableStateOf(fixed ?: Section.Albums) }
    var sort by rememberSaveable { mutableStateOf(AlbumSort.Recent) }
    var grid by rememberSaveable { mutableStateOf(true) }
    var artistSort by rememberSaveable { mutableStateOf(ArtistSort.Name) }
    var artistGrid by rememberSaveable { mutableStateOf(false) }
    var playlistSort by rememberSaveable { mutableStateOf(PlaylistSort.Order) }
    var playlistGrid by rememberSaveable { mutableStateOf(true) }
    var genreSort by rememberSaveable { mutableStateOf(GenreSort.Tracks) }
    var genreGrid by rememberSaveable { mutableStateOf(true) }
    val likedPaths by app.repository.liked.collectAsStateWithLifecycle()
    LaunchedEffect(section) { if (section == Section.Playlists) app.repository.refreshLikes() }
    // Position de chaque lettre dans la liste des artistes, pour l'alphabet du bord
    val letterIndex = remember { ArtistIndex() }
    var creating by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    // Dossiers : le chemin ouvert (null : la racine), chargé seulement dans cette section
    var folderPath by rememberSaveable(lib) { mutableStateOf<String?>(null) }
    var folderMode by rememberSaveable { mutableStateOf(FolderMode.Covers) }
    var folderSort by rememberSaveable { mutableStateOf(FolderSort.Name) }
    val folder = if (section == Section.Folders) rememberLoad("lib-folder:$lib:$folderPath") { app.repository.folder(folderPath) } else null
    val folderView = (folder?.state as? Load.Ok)?.value
    val openFolder: (String?) -> Unit = { p ->
        folderPath = p
        scope.launch { if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0) }
    }
    BackHandler(enabled = section == Section.Folders && folderView != null && folderView.crumbs().size > 1) {
        folderView?.crumbs()?.let { openFolder(it[it.size - 2].path) }
    }

    val albums = rememberLoad("lib-albums:$lib") { app.repository.albums() }
    val artists = rememberLoad("lib-artists:$lib") { app.repository.artists() }
    val pins = rememberLoad("lib-pins:$lib") { app.repository.libraryId() to app.repository.pins() }
    val playlistsVersion by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val playlists = rememberLoad("lib-playlists") { app.repository.playlists() to app.repository.collectionCovers() }
    LaunchedEffect(playlistsVersion) { if (playlistsVersion > 0) playlists.reload() }
    val genres = rememberLoad("lib-genres:$lib") { app.repository.genres().sortedByDescending { it.totalTracks } }
    var songSort by rememberSaveable { mutableStateOf(SongSort.Title) }
    val songs = remember(lib, songSort) { SongsPager(app.repository, scope, songSort.key, songSort.dir) }

    val title = fixed?.label ?: "Bibliothèque"
    RootScaffold(
        title = title,
        state = listState,
        refreshing = (albums.state as? Load.Ok)?.refreshing == true,
        onRefresh = {
            scope.launch {
                app.repository.albums(force = true); app.repository.artists(force = true)
                albums.reload(); artists.reload(); pins.reload(); playlists.reload(); genres.reload()
            }
        },
        overlay = {
            val alphabet = (section == Section.Artists && artistSort == ArtistSort.Name) ||
                (section == Section.Albums && (sort == AlbumSort.Title || sort == AlbumSort.Artist))
            if (alphabet && letterIndex.letters.isNotEmpty()) {
                AlphabetBar(letterIndex, listState, Modifier.align(Alignment.CenterEnd))
            }
        },
        largeTitle = {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    LibrarySwitcher()
                    Text(title, style = MaterialTheme.typography.displaySmall)
                }
                if (fixed == null || fixed == Section.Playlists) Box(
                    Modifier.size(44.dp).liquidGlass(null, CircleShape, shadow = 8.dp)
                        .clickable(onClickLabel = "Nouvelle playlist", role = Role.Button) { creating = true },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Add, "Nouvelle playlist", tint = Rm.colors.label) }
                Spacer(Modifier.width(8.dp))
                ProfileAvatar(profil, Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = "Profil et réglages") { nav.open(SettingsRoute) })
            }
        },
    ) {
        if (fixed == null) {
            item(key = "sections") {
                SectionTabs(section) { section = it }
            }
            // Épinglés (albums, artistes) : seulement s'il y en a ; les titres aimés sont dans Playlists
            (pins.state as? Load.Ok)?.value?.let { (libraryId, list) ->
                if (list.isNotEmpty()) item(key = "pins") { PinsRow(list, libraryId, nav) }
            }
        }
        item(key = "sections-gap") { Spacer(Modifier.height(10.dp)) }

        when (section) {
            Section.Albums -> loadItems(albums) { all ->
                val list = all.filter { !it.participation }.let { l ->
                    l.sortedFor(sort)
                }
                item(key = "toolbar") {
                    Toolbar(plural(list.size.toLong(), "album", "albums"), sort.label, AlbumSort.entries.map { it.label }, { sort = AlbumSort.entries[it] }, grid, onGrid = { grid = it })
                }
                if (list.isEmpty()) item { EmptyState("Aucun album", "Lancez un scan depuis l'interface web du serveur.", Icons.Rounded.Album) }
                val letter: ((Album) -> Char)? = when (sort) {
                    AlbumSort.Title -> { a -> a.title.initial() }
                    AlbumSort.Artist -> { a -> a.artist.initial() }
                    else -> null
                }
                albumItems(list, letter, grid, letterIndex, endPadding = if (letter != null) 30.dp else 20.dp) { nav.open(AlbumRoute(it.libraryId, it.id)) }
            }
            Section.Artists -> loadItems(artists) { all ->
                val libraryId = (pins.state as? Load.Ok)?.value?.first ?: return@loadItems
                val sorted = all.filter { it.totalTracks > 0 }.let { l ->
                    when (artistSort) {
                        ArtistSort.Name -> l.sortedBy { it.name.lowercase() }
                        ArtistSort.Tracks -> l.sortedByDescending { it.totalTracks }
                        ArtistSort.Albums -> l.sortedWith(compareByDescending<Artist> { it.totalAlbums }.thenByDescending { it.totalTracks })
                    }
                }
                item(key = "toolbar") {
                    Toolbar(
                        plural(sorted.size.toLong(), "artiste", "artistes"), artistSort.label, ArtistSort.entries.map { it.label },
                        { artistSort = ArtistSort.entries[it] }, artistGrid,
                        onGrid = { artistGrid = it },
                    )
                }
                artistItems(
                    sorted, grouped = artistSort == ArtistSort.Name, grid = artistGrid,
                    index = letterIndex, endPadding = if (artistSort == ArtistSort.Name) 30.dp else 20.dp,
                ) { nav.open(ArtistRoute(libraryId, it.id)) }
            }
            Section.Songs -> {
                item(key = "songs-start") {
                    LaunchedEffect(songs) { songs.loadMore() }
                    Toolbar(
                        if (songs.total > 0) plural(songs.total.toLong(), "morceau", "morceaux") else "",
                        songSort.label, SongSort.entries.map { it.label }, { songSort = SongSort.entries[it] }, null, {},
                    ) {
                        // Lire et Aléatoire, compacts : une pastille d'accent et une icône
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Rm.colors.accent)
                                .clickable(onClickLabel = "Lire", role = Role.Button) { app.player.play(songs.tracks.toList()) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.PlayArrow, "Lire", tint = Rm.colors.onAccent, modifier = Modifier.size(22.dp)) }
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).clickable(onClickLabel = "Lecture aléatoire", role = Role.Button) {
                                scope.launch {
                                    runCatching { app.repository.mix("hasard") }.onSuccess { app.player.play(it, shuffle = true) }.onFailure { nav.toast(it.readable()) }
                                }
                            },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.Shuffle, "Lecture aléatoire", tint = Rm.colors.label, modifier = Modifier.size(21.dp)) }
                    }
                }
                songItems(songs, listState, details = true) { i -> app.player.play(songs.tracks.toList(), i) }
            }
            Section.Playlists -> loadItems(playlists) { (all, covers) ->
                val list = all.sortedFor(playlistSort)
                item(key = "toolbar") {
                    Toolbar(
                        plural(list.size + 1L, "playlist", "playlists"), playlistSort.label, PlaylistSort.entries.map { it.label },
                        { playlistSort = PlaylistSort.entries[it] }, playlistGrid, onGrid = { playlistGrid = it },
                    )
                }
                val likedSub = if (likedPaths.isEmpty()) "Vos favoris" else plural(likedPaths.size.toLong(), "titre", "titres")
                if (playlistGrid) playlistSleeves(list, covers, likedSub, nav) else playlistRows(list, covers, likedSub, nav)
            }
            Section.Genres -> loadItems(genres) { all ->
                val list = when (genreSort) {
                    GenreSort.Tracks -> all.sortedByDescending { it.totalTracks }
                    GenreSort.Albums -> all.sortedWith(compareByDescending<Genre> { it.totalAlbums }.thenByDescending { it.totalTracks })
                    GenreSort.Name -> all.sortedBy { it.name.lowercase() }
                }
                item(key = "toolbar") {
                    Toolbar(
                        plural(list.size.toLong(), "genre", "genres"), genreSort.label, GenreSort.entries.map { it.label },
                        { genreSort = GenreSort.entries[it] }, genreGrid, onGrid = { genreGrid = it },
                    )
                }
                if (list.isEmpty()) item { EmptyState("Aucun genre", "Les genres viennent des tags de vos fichiers.", Icons.Rounded.MusicNote) }
                if (genreGrid) genreGrid(list) { nav.open(GenreRoute(it.name)) }
                else items(list.size, key = { "gl-" + list[it].name }) { i -> GenreRow(list[i]) { nav.open(GenreRoute(list[i].name)) } }
            }
            Section.Folders -> if (folder != null) loadItems(folder) { view ->
                item(key = "folder-bar") {
                    FolderBar(view, folderMode, { folderMode = it }, folderSort, { folderSort = it }, onOpen = openFolder) { shuffle ->
                        val path = view.path ?: return@FolderBar
                        scope.launch {
                            runCatching { app.repository.folderTracks(path) }
                                .onSuccess { if (it.isNotEmpty()) app.player.play(it, shuffle = shuffle) else nav.toast("Aucun morceau dans ce dossier") }
                                .onFailure { nav.toast(it.readable()) }
                        }
                    }
                }
                folderItems(view, folderMode, folderSort, onOpen = openFolder) { i -> app.player.play(view.tracks, i) }
            }
        }
    }

    if (creating) {
        NewPlaylistDialog(onDismiss = { creating = false }) { name ->
            creating = false
            scope.launch { runCatching { app.repository.createPlaylist(name) }.onFailure { nav.toast(it.readable()) } }
        }
    }
}

/** Épinglés : titres aimés, puis albums (carrés) et artistes (ronds). */
@Composable
private fun PinsRow(pins: List<dev.rustmusic.android.data.LibraryPin>, libraryId: Long?, nav: Navigator) {
    LazyRow(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (libraryId != null) items(pins.size) { i ->
            val p = pins[i]
            val artist = p.kind != "album"
            PinItem(p.title, onClick = { if (artist) nav.open(ArtistRoute(libraryId, p.id)) else nav.open(AlbumRoute(libraryId, p.id)) }) {
                Artwork(
                    p.cover, p.title, Modifier.size(64.dp),
                    if (artist) CircleShape else RoundedCornerShape(14.dp),
                    icon = if (artist) Icons.Rounded.Person else Icons.Rounded.MusicNote,
                )
            }
        }
    }
}

@Composable
private fun PinItem(title: String, onClick: () -> Unit, art: @Composable () -> Unit) {
    Column(
        Modifier.width(72.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        art()
        Spacer(Modifier.height(6.dp))
        Text(title, color = Rm.colors.soft, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Onglets de section en texte, sans cadre : l'actif en blanc, un petit trait d'accent dessous
 * qui glisse d'une section à l'autre.
 */
@Composable
private fun SectionTabs(selected: Section, onSelect: (Section) -> Unit) =
    TextTabs(Section.entries.map { it.label }, selected.ordinal) { onSelect(Section.entries[it]) }

/** Tri à gauche, nombre et bascule grille/liste à droite : du texte et des icônes, sans cadre. */
@Composable
internal fun Toolbar(
    count: String, sortLabel: String?, sorts: List<String>, onSort: (Int) -> Unit, grid: Boolean?, onGrid: (Boolean) -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = Rm.colors
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (sortLabel != null) {
            Box {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { menu = true }.padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.SwapVert, null, tint = c.accentText, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(sortLabel, color = c.soft, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = c.secondary, modifier = Modifier.size(18.dp))
                }
                ChoiceMenu(menu, "Trier par", sorts, sorts.indexOf(sortLabel), onDismiss = { menu = false }) { i -> menu = false; onSort(i) }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(count, color = c.secondary, style = MaterialTheme.typography.bodySmall)
        if (grid != null) {
            Spacer(Modifier.width(6.dp))
            ViewToggle(Icons.Rounded.GridView, "Affichage en grille", grid) { onGrid(true) }
            ViewToggle(Icons.AutoMirrored.Rounded.ViewList, "Affichage en liste", !grid) { onGrid(false) }
        }
        actions()
    }
}

@Composable
internal fun ViewToggle(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) Rm.colors.accentText else Rm.colors.secondary, label = "viewTint")
    Box(
        Modifier.size(38.dp).clip(CircleShape).clickable(onClickLabel = label, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tint, modifier = Modifier.size(20.dp)) }
}

/** Album en liste : titre, « artiste · année » et Hi-Res ; nombre de titres et durée à droite. */
@Composable
internal fun AlbumListRow(a: Album, endPadding: Dp = 20.dp, onClick: () -> Unit) {
    val c = Rm.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, end = endPadding, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(a.cover, a.title, Modifier.size(56.dp), RoundedCornerShape(8.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(a.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                Text(
                    a.artist, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                a.year?.let { Text((if (a.artist.isNotBlank()) " · " else "") + it, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1) }
                if (a.quality()?.hiRes == true) { Spacer(Modifier.width(6.dp)); QualityTag(a.quality()) }
            }
        }
        if (a.totalTracks > 0) {
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(plural(a.totalTracks, "titre", "titres"), color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                if (a.totalDuration > 0) Text(albumDuration(a.totalDuration), color = c.secondary.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), maxLines = 1)
            }
        }
    }
}

private fun albumDuration(seconds: Double): String {
    val m = (seconds / 60).toInt()
    return if (m >= 60) "${m / 60} h ${"%02d".format(m % 60)}" else "$m min"
}

private fun String.initial(): Char = trim().firstOrNull()?.let {
    java.text.Normalizer.normalize(it.toString(), java.text.Normalizer.Form.NFD).first().uppercaseChar()
}?.takeIf { it in 'A'..'Z' } ?: '#'

/**
 * Les albums en grille (deux colonnes) ou en liste ; avec [letter], groupés sous des lettres
 * d'accent et indexés pour l'alphabet du bord, comme les artistes.
 */
private fun LazyListScope.albumItems(
    list: List<Album>, letter: ((Album) -> Char)?, grid: Boolean, index: ArtistIndex,
    endPadding: Dp, onOpen: (Album) -> Unit,
) {
    val groups: List<Pair<Char?, List<Album>>> =
        if (letter != null) list.groupBy(letter).toList().sortedBy { (l, _) -> if (l == '#') ' ' else l }
        else listOf(null to list)
    var local = 0
    val start = HashMap<Char, Int>()
    val localOf = HashMap<Any, Int>()
    groups.forEach { (l, albums) ->
        if (l != null) {
            val key = "alh-$l"
            start[l] = local; localOf[key] = local++
            item(key = key) {
                Text(
                    "$l", color = Rm.colors.accentText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 18.dp, bottom = 4.dp),
                )
            }
        }
        if (grid) albums.chunked(2).forEach { row ->
            val key = "alr-" + row.joinToString { it.id }
            localOf[key] = local++
            item(key = key) {
                Row(Modifier.padding(start = 20.dp, end = endPadding, top = 9.dp, bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { a ->
                        AlbumCard(a.title, a.artist.ifBlank { null }, a.cover, width = null, badge = a.quality(), year = a.year, modifier = Modifier.weight(1f)) { onOpen(a) }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else albums.forEach { a ->
            val key = "al-" + a.id
            localOf[key] = local++
            item(key = key) { AlbumListRow(a, endPadding) { onOpen(a) } }
        }
    }
    index.start.clear(); index.start.putAll(start)
    index.localOf.clear(); index.localOf.putAll(localOf)
    index.letters = if (letter != null) groups.mapNotNull { it.first } else emptyList()
}

/** Grille de pochettes sur deux colonnes, dans une LazyColumn. */
fun LazyListScope.albumGrid(albums: List<Album>, onOpen: (Album) -> Unit) {
    val rows = albums.chunked(2)
    items(rows.size, key = { "row-" + rows[it].joinToString { a -> a.id } }) { i ->
        Row(Modifier.padding(horizontal = 20.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            rows[i].forEach { a ->
                AlbumCard(a.title, a.artist, a.cover, width = null, badge = a.quality(), modifier = Modifier.weight(1f)) { onOpen(a) }
            }
            if (rows[i].size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

// ─── Morceaux paginés (partagés par l'onglet et l'écran Morceaux) ───

class SongsPager(private val repo: Repository, private val scope: CoroutineScope, private val sortBy: String = "title", private val sortDir: String = "asc") {
    val tracks = mutableStateListOf<Track>()
    var total by mutableIntStateOf(-1)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun loadMore() {
        if (loading || (total >= 0 && tracks.size >= total)) return
        loading = true
        scope.launch {
            runCatching { repo.tracksPage(tracks.size, sortBy = sortBy, sortDir = sortDir) }
                .onSuccess { page -> tracks.addAll(page.tracks); total = page.total.toInt(); error = null }
                .onFailure { error = it.readable() }
            loading = false
        }
    }
}

private fun LazyListScope.songItems(pager: SongsPager, listState: androidx.compose.foundation.lazy.LazyListState, details: Boolean = false, onPlay: (Int) -> Unit) {
    items(pager.tracks.size, key = { "s-" + pager.tracks[it].id + "#" + it }) { i ->
        if (i >= pager.tracks.size - 20) LaunchedEffect(i) { pager.loadMore() }
        TrackRow(pager.tracks[i], onClick = { onPlay(i) }, details = details, divider = !details)
    }
    when {
        pager.error != null -> item { ErrorState(pager.error!!, pager::loadMore) }
        pager.loading -> item { CenteredProgress() }
        pager.total == 0 -> item { EmptyState("Aucun morceau", "Cette bibliothèque est vide.", Icons.Rounded.MusicNote) }
    }
}

// ─── Albums ───

@Composable
fun AlbumsScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val loaded = rememberLoad("albums") { app.repository.albums() }
    var sort by rememberSaveable { mutableStateOf(AlbumSort.Recent) }
    var hiResOnly by rememberSaveable { mutableStateOf(false) }

    DetailScaffold("Albums") {
        item { TopBarSpace() }
        item { Text("Albums", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(horizontal = 20.dp)) }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AlbumSort.entries.size) { i ->
                    val s = AlbumSort.entries[i]
                    Chip(s.label, sort == s) { sort = s }
                }
                item { Chip("Hi-Res", hiResOnly) { hiResOnly = !hiResOnly } }
            }
        }
        loadItems(loaded) { all ->
            val list = all.filter { !it.participation && (!hiResOnly || it.quality() != null) }.let { l ->
                l.sortedFor(sort)
            }
            if (list.isEmpty()) item { EmptyState("Aucun album", "Rien à afficher avec ces filtres.", Icons.Rounded.Album) }
            albumGrid(list) { nav.open(AlbumRoute(it.libraryId, it.id)) }
        }
    }
}

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit) = FilterPill(label, selected, onClick)

// ─── Artistes ───

/** Où commence chaque lettre parmi les éléments des artistes (indices locaux, clés visibles). */
class ArtistIndex {
    var letters by mutableStateOf<List<Char>>(emptyList())
    /** Lettre → indice local de son titre de section. */
    val start = HashMap<Char, Int>()
    /** Clé d'un élément → son indice local : retrouve où la liste des artistes commence. */
    val localOf = HashMap<Any, Int>()
}

private fun Artist.letter(): Char = name.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/**
 * Les artistes en liste ou en galerie (avatars ronds), groupés par lettre quand ils sont triés
 * par nom. [index] apprend où commence chaque lettre, pour l'alphabet du bord.
 */
private fun LazyListScope.artistItems(
    sorted: List<Artist>, grouped: Boolean = true, grid: Boolean = false,
    index: ArtistIndex? = null, endPadding: Dp = 20.dp, onOpen: (Artist) -> Unit,
) {
    val groups: List<Pair<Char?, List<Artist>>> =
        if (grouped) sorted.groupBy { it.letter() }.toList().sortedBy { (l, _) -> if (l == '#') ' ' else l }
        else listOf(null to sorted)
    var local = 0
    val start = HashMap<Char, Int>()
    val localOf = HashMap<Any, Int>()
    groups.forEach { (letter, list) ->
        if (letter != null) {
            val key = "h-$letter"
            start[letter] = local; localOf[key] = local++
            item(key = key) {
                Text(
                    "$letter", color = Rm.colors.accentText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 18.dp, bottom = 4.dp),
                )
            }
        }
        if (grid) {
            val rows = list.chunked(ARTIST_COLUMNS)
            rows.forEach { row ->
                val key = "ar-" + row.first().id
                localOf[key] = local++
                item(key = key) {
                    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = endPadding - 6.dp, top = 6.dp, bottom = 6.dp)) {
                        row.forEach { a -> ArtistCell(a, Modifier.weight(1f)) { onOpen(a) } }
                        repeat(ARTIST_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        } else list.forEach { a ->
            localOf[a.id] = local++
            item(key = a.id) {
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(a) }.padding(start = 20.dp, end = endPadding, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtistAvatar(a, Modifier.size(52.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOf(plural(a.totalAlbums, "album", "albums"), plural(a.totalTracks, "titre", "titres")).joinToString(" · "),
                            color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
    if (index != null) {
        index.start.clear(); index.start.putAll(start)
        index.localOf.clear(); index.localOf.putAll(localOf)
        index.letters = if (grouped) groups.mapNotNull { it.first } else emptyList()
    }
}

private const val ARTIST_COLUMNS = 3

@Composable
private fun ArtistAvatar(a: Artist, modifier: Modifier) {
    Artwork(
        a.thumbnailPath, a.name,
        modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f))), CircleShape),
        CircleShape, icon = Icons.Rounded.Person,
    )
}

/** Un artiste en galerie : grand avatar rond, nom et nombre de titres centrés. */
@Composable
internal fun ArtistCell(a: Artist, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ArtistAvatar(a, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(8.dp))
        Text(
            a.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
        Text(plural(a.totalTracks, "titre", "titres"), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), maxLines = 1)
    }
}

/**
 * Alphabet discret sur le bord droit : toucher ou glisser saute à la lettre, avec une bulle
 * qui l'affiche et un petit retour haptique à chaque changement.
 */
@Composable
private fun AlphabetBar(index: ArtistIndex, listState: LazyListState, modifier: Modifier) {
    val c = Rm.colors
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val letters = remember { listOf('#') + ('A'..'Z').toList() }
    var active by remember { mutableStateOf<Char?>(null) }
    var height by remember { mutableIntStateOf(1) }
    val bottom = LocalBottomInset.current
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    val topBar = statusBar + with(density) { 48.dp.roundToPx() }

    fun jump(y: Float) {
        val i = ((y / height) * letters.size).toInt().coerceIn(0, letters.size - 1)
        // La lettre touchée, ou la plus proche qui existe en dessous (puis au-dessus)
        val wanted = letters[i]
        val target = letters.drop(i).firstOrNull { it in index.start } ?: letters.take(i).lastOrNull { it in index.start } ?: return
        if (wanted != active) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        active = wanted
        // Où commence la liste des artistes : un élément visible dont on connaît l'indice local
        val anchor = listState.layoutInfo.visibleItemsInfo.firstNotNullOfOrNull { info -> index.localOf[info.key]?.let { info.index - it } } ?: return
        // La lettre se pose juste sous la barre compacte du haut, pas dessous
        scope.launch { listState.scrollToItem(anchor + index.start.getValue(target), -topBar) }
    }

    Box(modifier.padding(top = 150.dp, bottom = bottom + 16.dp)) {
        Column(
            Modifier
                .width(26.dp)
                .onSizeChanged { height = it.height.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { jump(it.y) },
                        onDragEnd = { active = null },
                        onDragCancel = { active = null },
                    ) { change, _ -> change.consume(); jump(change.position.y) }
                }
                .pointerInput(Unit) { detectTapGestures(onPress = { jump(it.y); tryAwaitRelease(); active = null }) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { l ->
                val present = l in index.start
                Text(
                    "$l", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp,
                    color = when { l == active -> c.accentText; present -> c.secondary; else -> c.secondary.copy(alpha = 0.3f) },
                )
            }
        }
        // La bulle de la lettre, à gauche de l'alphabet pendant le geste
        active?.let { l ->
            Box(
                Modifier.align(Alignment.Center).offset(x = (-64).dp).size(58.dp).liquidGlass(null, CircleShape, shadow = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("$l", color = c.accentText, fontFamily = TextFamily, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
}

@Composable
fun ArtistsScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val loaded = rememberLoad("artists") { app.repository.artists() }
    val libraryId = rememberLoad("library-id") { app.repository.libraryId() }

    DetailScaffold("Artistes") {
        item { TopBarSpace() }
        item { Text("Artistes", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, bottom = 8.dp)) }
        loadItems(loaded) { artists ->
            val lib = (libraryId.state as? Load.Ok)?.value ?: return@loadItems
            artistItems(artists.filter { it.totalTracks > 0 }.sortedBy { it.name.lowercase() }) { nav.open(ArtistRoute(lib, it.id)) }
        }
    }
}

// ─── Morceaux ───

@Composable
fun SongsScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val pager = remember { SongsPager(app.repository, scope) }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) { if (pager.tracks.isEmpty()) pager.loadMore() }

    DetailScaffold("Morceaux", state = listState) {
        item { TopBarSpace() }
        item {
            Text("Morceaux", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp))
            if (pager.total > 0) Text(plural(pager.total.toLong(), "morceau", "morceaux"), color = Rm.colors.secondary, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp))
        }
        item {
            PlayShuffleRow(
                onPlay = { app.player.play(pager.tracks.toList()) },
                onShuffle = {
                    scope.launch {
                        runCatching { app.repository.mix("hasard") }.onSuccess { app.player.play(it, shuffle = true) }.onFailure { nav.toast(it.readable()) }
                    }
                },
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        songItems(pager, listState) { i -> app.player.play(pager.tracks.toList(), i) }
    }
}

// ─── Playlists ───

private fun LazyListScope.playlistItems(playlists: List<Playlist>, covers: Map<String, List<String>>, nav: Navigator) {
    if (playlists.isEmpty()) item { EmptyState("Aucune playlist", "Créez-en une avec le bouton +, ou depuis le menu « … » d'un morceau.", Icons.AutoMirrored.Rounded.QueueMusic) }
    items(playlists.size, key = { "pl-" + playlists[it].id }) { i ->
        val p = playlists[i]
        val subtitle = when {
            p.isMix -> "Mix"
            p.isSmart -> "Playlist intelligente"
            else -> if (p.trackCount == 0L) "Vide" else plural(p.trackCount, "titre", "titres")
        }
        PlaylistRow(p.name, subtitle, onClick = { nav.open(PlaylistRoute(p.id)) }) {
            Mosaic(
                covers["playlist:${p.id}"] ?: listOfNotNull(p.cover), p.name, Modifier.size(60.dp), RoundedCornerShape(10.dp),
                icon = if (p.isSmart) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.QueueMusic,
            )
        }
    }
}

@Composable
fun PlaylistsScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val version by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val loaded = rememberLoad("playlists") { app.repository.playlists() to app.repository.collectionCovers() }
    LaunchedEffect(version) { if (version > 0) loaded.reload() }
    var creating by remember { mutableStateOf(false) }

    DetailScaffold("Playlists", actions = {
        IconButton(onClick = { creating = true }) { Icon(Icons.Rounded.Add, "Nouvelle playlist", tint = Rm.colors.label) }
    }) {
        item { TopBarSpace() }
        item { Text("Playlists", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp)) }
        item {
            PlaylistRow("Titres aimés", "Vos favoris") {
                Box(Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)).background(Rm.colors.accent), contentAlignment = Alignment.Center) {
                    Icon(Glyphs.Liked, null, tint = Rm.colors.onAccent, modifier = Modifier.size(28.dp))
                }
            }
        }
        loadItems(loaded) { (playlists, covers) -> playlistItems(playlists, covers, nav) }
    }

    if (creating) {
        NewPlaylistDialog(onDismiss = { creating = false }) { name ->
            creating = false
            scope.launch { runCatching { app.repository.createPlaylist(name) }.onFailure { nav.toast(it.readable()) } }
        }
    }
}

@Composable
private fun PlaylistRow(title: String, subtitle: String, onClick: (() -> Unit)? = null, art: @Composable () -> Unit) {
    val nav = LocalNavigator.current
    Row(
        Modifier.fillMaxWidth().clickable { onClick?.invoke() ?: nav.open(LikedRoute) }.padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        art()
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Rm.colors.tertiary)
    }
}

/**
 * Les playlists en pochettes de disque (celles de l'accueil), « Titres aimés » en premier :
 * deux par ligne sur un téléphone, plus sur tablette.
 */
private fun LazyListScope.playlistSleeves(playlists: List<Playlist>, covers: Map<String, List<String>>, likedSub: String, nav: Navigator) {
    item(key = "sleeves") {
        val accent = Rm.colors.accent
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp)) {
            val columns = (maxWidth / 190.dp).toInt().coerceAtLeast(2)
            val cell = maxWidth / columns
            val sleeve = (cell - 12.dp) / 1.45f
            val entries: List<@Composable () -> Unit> = listOf<@Composable () -> Unit>({
                PlaylistSleeve(
                    "Titres aimés", likedSub, accent, emptyList(), Modifier.width(cell), sleeve = sleeve, icon = Glyphs.Liked,
                ) { nav.open(LikedRoute) }
            }) + playlists.map { p ->
                @Composable {
                    PlaylistSleeve(
                        p.name,
                        p.subtitle(),
                        parseColor(p.color) ?: accent,
                        covers["playlist:${p.id}"] ?: listOfNotNull(p.cover),
                        Modifier.width(cell), sleeve = sleeve,
                        icon = p.icon(),
                    ) { nav.open(PlaylistRoute(p.id)) }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                entries.chunked(columns).forEach { row -> Row { row.forEach { it() } } }
            }
        }
    }
    if (playlists.isEmpty()) item { EmptyState("Aucune autre playlist", "Créez-en une avec le bouton +, ou depuis le menu « … » d'un morceau.", Icons.AutoMirrored.Rounded.QueueMusic) }
}

private fun Playlist.subtitle(): String = when {
    isMix -> "Mix"; isSmart -> "Playlist intelligente"; trackCount == 0L -> "Vide"; else -> plural(trackCount, "titre", "titres")
}

private fun Playlist.icon(): ImageVector = if (isSmart) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.QueueMusic

/** Les playlists en liste : petite pochette d'où dépasse le disque, nom, titres et durée. */
private fun LazyListScope.playlistRows(playlists: List<Playlist>, covers: Map<String, List<String>>, likedSub: String, nav: Navigator) {
    item(key = "pl-liked") {
        PlaylistRow("Titres aimés", likedSub, null, Rm.colors.accent, emptyList(), Glyphs.Liked) { nav.open(LikedRoute) }
    }
    items(playlists.size, key = { "pl-" + playlists[it].id }) { i ->
        val p = playlists[i]
        PlaylistRow(
            p.name, p.subtitle(), p.duration.takeIf { it > 0 && !p.isSmart }?.let { albumDuration(it.toDouble()) },
            parseColor(p.color) ?: Rm.colors.accent, covers["playlist:${p.id}"] ?: listOfNotNull(p.cover), p.icon(),
        ) { nav.open(PlaylistRoute(p.id)) }
    }
    if (playlists.isEmpty()) item { EmptyState("Aucune autre playlist", "Créez-en une avec le bouton +, ou depuis le menu « … » d'un morceau.", Icons.AutoMirrored.Rounded.QueueMusic) }
}

@Composable
private fun PlaylistRow(name: String, subtitle: String, duration: String?, color: Color, covers: List<String>, icon: ImageVector, onClick: () -> Unit) {
    val c = Rm.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlaylistThumb(color, covers, name, icon, 56.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        if (duration != null) Text(duration, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
    }
}

/** La pochette de playlist en petit : mosaïque ou couleur, le disque qui dépasse à droite. */
@Composable
private fun PlaylistThumb(color: Color, covers: List<String>, seed: String, icon: ImageVector, size: Dp) {
    val shape = RoundedCornerShape(5.dp)
    Box(Modifier.width(size * 1.32f).height(size)) {
        Box(Modifier.offset(x = size * 0.32f).size(size - 4.dp).align(Alignment.CenterStart), contentAlignment = Alignment.Center) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
            Box(Modifier.size((size - 4.dp) * 0.36f).clip(CircleShape).background(Brush.linearGradient(listOf(color, androidx.compose.ui.graphics.lerp(color, Color.Black, 0.35f)))))
        }
        Box(Modifier.size(size).coverShadow(shape, 8.dp).clip(shape)) {
            if (covers.isNotEmpty()) Mosaic(covers, seed, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
            else Box(
                Modifier.fillMaxSize().background(Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(color, Color.Black, 0.15f), androidx.compose.ui.graphics.lerp(color, Color.Black, 0.65f)))),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(size / 2.6f)) }
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
        }
    }
}

// ─── Genres ───

@Composable
fun GenresScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val loaded = rememberLoad("genres") { app.repository.genres().sortedByDescending { it.totalTracks } }

    DetailScaffold("Genres") {
        item { TopBarSpace() }
        item { Text("Genres", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, bottom = 12.dp)) }
        loadItems(loaded) { genres -> genreGrid(genres) { nav.open(GenreRoute(it.name)) } }
    }
}

/** Un genre en liste : vignette à sa couleur avec son icône duotone, comptes, pochettes en pile. */
@Composable
private fun GenreRow(g: Genre, onClick: () -> Unit) {
    val c = Rm.colors
    val hue = remember(g.name) { hueOf(g.name) }
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(56.dp).clip(shape)
                .background(Brush.linearGradient(listOf(Color.hsv(hue, 0.42f, 0.26f), Color.hsv(hue, 0.35f, 0.10f))))
                .border(1.dp, Brush.verticalGradient(listOf(Color.hsv(hue, 0.30f, 0.95f).copy(alpha = 0.22f), Color.Transparent)), shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(remember(g.name) { genreIconRes(g.name) }), null, tint = Color.hsv(hue, 0.30f, 0.96f),
                modifier = Modifier.size(30.dp).graphicsLayer { rotationZ = -10f },
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(g.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(plural(g.totalAlbums, "album", "albums"), plural(g.totalTracks, "titre", "titres")).joinToString(" · "),
                color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1,
            )
        }
        // Les pochettes du genre en pile, la première devant
        val covers = g.covers.take(3)
        if (covers.isNotEmpty()) {
            Box(Modifier.padding(start = 10.dp).width(34.dp + 14.dp * (covers.size - 1)).height(34.dp)) {
                covers.asReversed().forEachIndexed { i, path ->
                    val cover = RoundedCornerShape(6.dp)
                    Artwork(
                        path, g.name,
                        Modifier.offset(x = 14.dp * (covers.size - 1 - i)).size(34.dp)
                            .shadow(6.dp, cover, ambientColor = Color.Black, spotColor = Color.Black)
                            .border(0.5.dp, Color.White.copy(alpha = 0.12f), cover),
                        cover,
                    )
                }
            }
        }
    }
}


fun LazyListScope.genreGrid(genres: List<Genre>, onOpen: (Genre) -> Unit) {
    // La tuile validée de l'accueil (icône duotone du bureau, éventail de pochettes)
    val rows = genres.chunked(2)
    items(rows.size, key = { "g-" + rows[it].joinToString { g -> g.name } }) { i ->
        Row(Modifier.padding(horizontal = 20.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            rows[i].forEach { g ->
                GenreTile(g.name, plural(g.totalAlbums, "album", "albums"), g.covers, Modifier.weight(1f)) { onOpen(g) }
            }
            if (rows[i].size == 1) Spacer(Modifier.weight(1f))
        }
    }
}
