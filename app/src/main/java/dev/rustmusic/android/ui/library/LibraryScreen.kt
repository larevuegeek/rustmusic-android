package dev.rustmusic.android.ui.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Genre
import dev.rustmusic.android.data.LibraryPin
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.Navigator
import dev.rustmusic.android.ui.SettingsRoute
import dev.rustmusic.android.ui.components.AlbumSort
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.LetterIndex
import dev.rustmusic.android.ui.components.LibrarySwitcher
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.ProfileAvatar
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.components.Toolbar
import dev.rustmusic.android.ui.components.albumItems
import dev.rustmusic.android.ui.components.albumLayout
import dev.rustmusic.android.ui.components.genreGrid
import dev.rustmusic.android.ui.components.gridColumns
import dev.rustmusic.android.ui.components.initial
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.components.rememberSessionKey
import dev.rustmusic.android.ui.components.sortedByKey
import dev.rustmusic.android.ui.components.sortedFor
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

// ─── Racine de l'onglet ───

private enum class Section(val label: String) { Albums("Albums"), Artists("Artistes"), Songs("Morceaux"), Playlists("Playlists"), Genres("Genres"), Folders("Dossiers") }

private enum class GenreSort(val label: String) { Tracks("Nombre de titres"), Albums("Nombre d'albums"), Name("Nom") }

private enum class PlaylistSort(val label: String) { Order("Ordre"), Name("Nom"), Tracks("Nombre de titres"), Duration("Durée") }

// Le plus grand d'abord, puis par nom
private val CountThenName = compareByDescending<Pair<Long, String>> { it.first }.thenBy { it.second }

private fun List<Playlist>.sortedFor(sort: PlaylistSort): List<Playlist> = when (sort) {
    PlaylistSort.Order -> this
    PlaylistSort.Name -> sortedByKey { it.name.lowercase() }
    PlaylistSort.Tracks -> sortedByKey(CountThenName) { it.trackCount to it.name.lowercase() }
    PlaylistSort.Duration -> sortedByKey(CountThenName) { it.duration to it.name.lowercase() }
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
    // Profil et bibliothèque : en changer repart de la racine des dossiers et de la première page
    val lib = rememberSessionKey()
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
    val letterIndex = remember { LetterIndex() }
    var creating by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    // Dossiers : le chemin ouvert (null : la racine), chargé seulement dans cette section
    var folderPath by rememberSaveable(lib) { mutableStateOf<String?>(null) }
    var folderMode by rememberSaveable { mutableStateOf(FolderMode.Covers) }
    var folderSort by rememberSaveable { mutableStateOf(FolderSort.Name) }
    val folder = if (section == Section.Folders) rememberLoad("lib-folder:$folderPath") { app.repository.folder(folderPath) } else null
    val folderView = (folder?.state as? Load.Ok)?.value
    val openFolder: (String?) -> Unit = { p ->
        folderPath = p
        scope.launch { if (listState.firstVisibleItemIndex > 0) listState.scrollToItem(0) }
    }
    BackHandler(enabled = section == Section.Folders && folderView != null && folderView.crumbs().size > 1) {
        folderView?.crumbs()?.let { openFolder(it[it.size - 2].path) }
    }

    val albums = rememberLoad("lib-albums") { app.repository.albums() }
    // La bibliothèque des artistes vient avec eux : leurs pages s'ouvrent même sans les épinglés
    val artists = rememberLoad("lib-artists") { app.repository.libraryId() to app.repository.artists() }
    val pinsVersion by app.repository.pinsVersion.collectAsStateWithLifecycle()
    val pins = rememberLoad("lib-pins", pinsVersion) { app.repository.libraryId() to app.repository.pins() }
    val playlistsVersion by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val playlists = rememberLoad("lib-playlists", playlistsVersion, library = false) { app.repository.playlists() to app.repository.collectionCovers() }
    val genres = rememberLoad("lib-genres") { app.repository.genres().sortedByDescending { it.totalTracks } }
    var songSort by rememberSaveable { mutableStateOf(SongSort.Title) }
    // Tiré vers le bas : les morceaux repartent de la première page
    var songsRound by remember { mutableIntStateOf(0) }
    val songs = remember(lib, songSort, songsRound) { SongsPager(app.repository, scope, songSort.key, songSort.dir) }

    // Les listes triées et groupées, calculées une fois (pas à chaque reconstruction de la liste),
    // et seulement pour la section affichée
    val albumGroups = if (section == Section.Albums) {
        val all = (albums.state as? Load.Ok)?.value
        val columns = if (grid) gridColumns(2, 170.dp) else null
        remember(all, sort, columns) {
            all?.let { albumLayout(it.filter { a -> !a.participation }.sortedFor(sort), albumLetter(sort), columns) }
        }
    } else null
    val artistGroups = if (section == Section.Artists) {
        val all = (artists.state as? Load.Ok)?.value?.second
        val columns = if (artistGrid) artistColumns() else null
        remember(all, artistSort, columns) {
            all?.let { list ->
                val l = list.filter { it.totalTracks > 0 }
                val sorted = when (artistSort) {
                    ArtistSort.Name -> l.sortedByKey { it.name.lowercase() }
                    ArtistSort.Tracks -> l.sortedByDescending { it.totalTracks }
                    ArtistSort.Albums -> l.sortedWith(compareByDescending<Artist> { it.totalAlbums }.thenByDescending { it.totalTracks })
                }
                artistLayout(sorted, grouped = artistSort == ArtistSort.Name, columns)
            }
        }
    } else null
    val playlistList = if (section == Section.Playlists) {
        val all = (playlists.state as? Load.Ok)?.value?.first
        remember(all, playlistSort) { all?.sortedFor(playlistSort) }
    } else null
    val sleevesWidth = if (section == Section.Playlists && playlistGrid) rememberSleevesWidth(listState) else null
    val genreList = if (section == Section.Genres) {
        val all = (genres.state as? Load.Ok)?.value
        remember(all, genreSort) {
            all?.let {
                when (genreSort) {
                    GenreSort.Tracks -> it.sortedByDescending { g -> g.totalTracks }
                    GenreSort.Albums -> it.sortedWith(compareByDescending<Genre> { g -> g.totalAlbums }.thenByDescending { g -> g.totalTracks })
                    GenreSort.Name -> it.sortedByKey { g -> g.name.lowercase() }
                }
            }
        }
    } else null
    val folders = folderView?.let { view -> remember(view, folderSort) { view.folders.sortedFor(folderSort) } }

    val title = fixed?.label ?: "Bibliothèque"
    RootScaffold(
        title = title,
        state = listState,
        refreshing = (albums.state as? Load.Ok)?.refreshing == true,
        onRefresh = {
            scope.launch {
                // Serveur en erreur : les listes gardent ce qu'elles montrent, l'appli ne tombe pas
                catching { app.repository.albums(force = true); app.repository.artists(force = true) }
                albums.reload(); artists.reload(); pins.reload(); playlists.reload(); genres.reload()
                folder?.reload()
                songsRound++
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
            Section.Albums -> loadItems(albums) {
                val layout = albumGroups ?: return@loadItems
                val count = layout.size
                item(key = "toolbar", contentType = "toolbar") {
                    Toolbar(plural(count.toLong(), "album", "albums"), sort.label, AlbumSort.entries.map { it.label }, { sort = AlbumSort.entries[it] }, grid, onGrid = { grid = it })
                }
                if (count == 0) item { EmptyState("Aucun album", "Lancez un scan depuis l'interface web du serveur.", Icons.Rounded.Album) }
                albumItems(layout, letterIndex, endPadding = if (albumLetter(sort) != null) 30.dp else 20.dp) { nav.open(AlbumRoute(it.libraryId, it.id)) }
            }
            Section.Artists -> loadItems(artists) { (libraryId, _) ->
                val layout = artistGroups ?: return@loadItems
                val count = layout.size
                item(key = "toolbar", contentType = "toolbar") {
                    Toolbar(
                        plural(count.toLong(), "artiste", "artistes"), artistSort.label, ArtistSort.entries.map { it.label },
                        { artistSort = ArtistSort.entries[it] }, artistGrid,
                        onGrid = { artistGrid = it },
                    )
                }
                artistItems(
                    layout, index = letterIndex, endPadding = if (artistSort == ArtistSort.Name) 30.dp else 20.dp,
                ) { nav.open(ArtistRoute(libraryId, it.id)) }
            }
            Section.Songs -> {
                item(key = "songs-start") {
                    LaunchedEffect(songs) { songs.loadMore() }
                    Toolbar(
                        if (songs.total > 0) plural(songs.total.toLong(), "morceau", "morceaux") else "",
                        songSort.label, SongSort.entries.map { it.label }, { songSort = SongSort.entries[it] }, null, {},
                    ) {
                        Spacer(Modifier.width(8.dp))
                        CompactPlayShuffle(
                            "Lire", "Lecture aléatoire",
                            onPlay = { scope.playAllSongs(app, nav, songs) }, onShuffle = { scope.shuffleAll(app, nav) },
                        )
                    }
                }
                songItems(songs, listState, details = true) { i -> scope.playAllSongs(app, nav, songs, i) }
            }
            Section.Playlists -> loadItems(playlists) { (_, covers) ->
                val list = playlistList ?: return@loadItems
                item(key = "toolbar", contentType = "toolbar") {
                    Toolbar(
                        plural(list.size + 1L, "playlist", "playlists"), playlistSort.label, PlaylistSort.entries.map { it.label },
                        { playlistSort = PlaylistSort.entries[it] }, playlistGrid, onGrid = { playlistGrid = it },
                    )
                }
                val likedSub = if (likedPaths.isEmpty()) "Vos favoris" else plural(likedPaths.size.toLong(), "titre", "titres")
                if (playlistGrid) playlistSleeves(list, covers, likedSub, nav, sleevesWidth) else playlistRows(list, covers, likedSub, nav)
            }
            Section.Genres -> loadItems(genres) {
                val list = genreList ?: return@loadItems
                item(key = "toolbar", contentType = "toolbar") {
                    Toolbar(
                        plural(list.size.toLong(), "genre", "genres"), genreSort.label, GenreSort.entries.map { it.label },
                        { genreSort = GenreSort.entries[it] }, genreGrid, onGrid = { genreGrid = it },
                    )
                }
                if (list.isEmpty()) item { EmptyState("Aucun genre", "Les genres viennent des tags de vos fichiers.", Icons.Rounded.MusicNote) }
                if (genreGrid) genreGrid(list) { nav.open(GenreRoute(it.name)) }
                else items(list.size, key = { "gl-" + list[it].name }, contentType = { "genre-row" }) { i -> GenreRow(list[i]) { nav.open(GenreRoute(list[i].name)) } }
            }
            Section.Folders -> if (folder != null) loadItems(folder) { view ->
                item(key = "folder-bar") {
                    FolderBar(view, folderMode, { folderMode = it }, folderSort, { folderSort = it }, onOpen = openFolder) { shuffle ->
                        val path = view.path ?: return@FolderBar
                        scope.launch {
                            catching { app.repository.folderTracks(path) }
                                .onSuccess { if (it.isNotEmpty()) app.player.play(it, shuffle = shuffle) else nav.toast("Aucun morceau dans ce dossier") }
                                .onFailure { nav.toast(it.readable()) }
                        }
                    }
                }
                folderItems(view, folders ?: view.folders.sortedFor(folderSort), folderMode, onOpen = openFolder) { i -> app.player.play(view.tracks, i) }
            }
        }
    }

    if (creating) CreatePlaylistDialog(scope) { creating = false }
}

/** La lettre qui groupe les albums dans le tri [sort] ; null : pas de groupes. */
private fun albumLetter(sort: AlbumSort): ((Album) -> Char)? = when (sort) {
    AlbumSort.Title -> AlbumTitleLetter
    AlbumSort.Artist -> AlbumArtistLetter
    else -> null
}

private val AlbumTitleLetter: (Album) -> Char = { a -> a.title.initial() }
private val AlbumArtistLetter: (Album) -> Char = { a -> a.artist.initial() }

/** Épinglés : titres aimés, puis albums (carrés) et artistes (ronds). */
@Composable
private fun PinsRow(pins: List<LibraryPin>, libraryId: Long?, nav: Navigator) {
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
