package dev.rustmusic.android.ui.home

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.GenreMix
import dev.rustmusic.android.data.LibraryPin
import dev.rustmusic.android.data.Mix
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.RecentFile
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.dailyGenreMixes
import dev.rustmusic.android.data.featuredMixes
import dev.rustmusic.android.data.genreCovers
import dev.rustmusic.android.data.genreMixes
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.plural
import dev.rustmusic.android.pluralStr
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.AlbumsRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LikedRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.PlaylistRoute
import dev.rustmusic.android.ui.PlaylistsRoute
import dev.rustmusic.android.ui.SettingsRoute
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.ContentWidth
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.GenreTile
import dev.rustmusic.android.ui.components.GridRows
import dev.rustmusic.android.ui.components.LibrarySwitcher
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.LocalBrandSpot
import dev.rustmusic.android.ui.components.PlaylistSleeve
import dev.rustmusic.android.ui.components.ProfileAvatar
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.RustMusicIcon
import dev.rustmusic.android.ui.components.RustMusicWordmark
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.mixes.MixCard
import dev.rustmusic.android.ui.mixes.playMix
import dev.rustmusic.android.ui.mixes.route
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import dev.rustmusic.android.ui.theme.parseColor
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar

data class HomeData(
    val recent: List<RecentFile>,
    val mixes: List<Mix>,
    val genres: List<GenreMix>,
    val genreCovers: Map<String, List<String>>,
    /** Pochette de chaque écoute récente (celle de son album si le fichier n'en a pas). */
    val recentCovers: Map<String, String?>,
    val pins: List<LibraryPin>,
    val recentlyAdded: List<Album>,
    val playlists: List<Playlist>,
    val covers: Map<String, List<String>>,
    val libraryId: Long,
)

private suspend fun loadHome(repo: Repository): HomeData = coroutineScope {
    val libraryId = repo.libraryId()
    val recent = async { repo.recent().distinctBy { it.path }.take(20) }
    val genres = async { repo.mixGenres() }
    val pins = async { repo.pins() }
    val albums = async { catching { repo.albums() }.getOrDefault(emptyList()) }
    // Les épinglées d'abord (« Épingler à l'accueil »), puis les autres, comme sur le bureau
    val playlists = async { catching { repo.playlists() }.getOrDefault(emptyList()).sortedByDescending { it.pinned } }
    val covers = async { repo.collectionCovers() }
    val featured = async { repo.featuredMixes() }
    val g = genres.await()
    val all = albums.await()
    val topGenres = g.filter { it.tracks > 0 }.sortedByDescending { it.tracks }.take(10)
    HomeData(
        recent = recent.await(),
        mixes = featured.await() + dailyGenreMixes(genreMixes(g, all)),
        genres = topGenres,
        genreCovers = topGenres.associate { it.name to genreCovers(all, it.name, 3) },
        recentCovers = recent.await().associate { r ->
            r.path to (r.thumbnailPath ?: all.firstOrNull { a ->
                a.cover != null && a.title.equals(r.album, ignoreCase = true) && (r.artist == null || a.artist.equals(r.artist, ignoreCase = true))
            }?.cover ?: all.firstOrNull { a -> a.cover != null && a.title.equals(r.album, ignoreCase = true) }?.cover)
        },
        pins = pins.await(),
        recentlyAdded = all.filter { !it.participation }.sortedByDescending { it.createdAt ?: "" }.take(24),
        playlists = playlists.await(),
        covers = covers.await(),
        libraryId = libraryId,
    )
}

@StringRes
private fun greeting(): Int = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> R.string.browse_home_greeting_morning
    in 12..17 -> R.string.browse_home_greeting_afternoon
    else -> R.string.browse_home_greeting_evening
}

@Composable
fun HomeScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val profil = LocalProfil.current
    val scope = rememberCoroutineScope()
    val playlistsVersion by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val pinsVersion by app.repository.pinsVersion.collectAsStateWithLifecycle()
    val loaded = rememberLoad("home", playlistsVersion to pinsVersion) { loadHome(app.repository) }
    // Le profil et ses raccourcis masqués seulement : pas de recomposition quand les jetons se renouvellent
    val hiding by remember(app) { app.store.state.map { it.profilId to it.hiddenShortcuts }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(app.store.current.let { it.profilId to it.hiddenShortcuts })
    val profilKey = hiding.first ?: 0L
    val hiddenShortcuts = hiding.second
    // Mode édition des raccourcis (appui long) : les tuiles tremblent, « − » pour masquer
    var editing by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = editing) { editing = false }

    fun playRecent(list: List<RecentFile>, index: Int, resume: Boolean = false) = scope.launch {
        // Dans l'ordre des écoutes : la suite de la file suit « Écoutés récemment »
        catching { app.repository.tracksInOrder(list.map { it.path }) }
            .onSuccess { tracks ->
                val found = tracks.indexOfFirst { it.path == list[index].path }
                // Le fichier a disparu (supprimé, renommé, hors ligne) : on le dit, plutôt que lire un autre titre
                if (found < 0) { nav.toast(str(R.string.browse_home_unavailable)); return@onSuccess }
                val position = if (resume) (list[index].lastPosition * 1000).toLong() else 0L
                app.player.play(tracks, found, startPositionMs = position)
            }
            .onFailure { nav.toast(it.readable()) }
    }

    // Les raccourcis, calculés quand les données ou les masqués changent, pas à chaque reconstruction
    val home = (loaded.state as? Load.Ok)?.value
    val shortcuts = remember(home, profilKey, hiddenShortcuts) {
        val data = home ?: return@remember emptyList()
        buildList {
            add(Shortcut("liked", str(R.string.browse_liked_title), str(R.string.browse_home_liked_subtitle), null, liked = true) { nav.open(LikedRoute) })
            data.pins.forEach { p ->
                add(Shortcut("pin:${p.kind}:${p.id}", p.title, p.subtitle ?: str(if (p.kind == "album") R.string.browse_kind_album else R.string.browse_kind_artist), p.cover) {
                    if (p.kind == "album") nav.open(AlbumRoute(data.libraryId, p.id)) else nav.open(ArtistRoute(data.libraryId, p.id))
                })
            }
            // Seules les playlists épinglées à l'accueil y ont un raccourci
            data.playlists.filter { it.pinned }.forEach { p ->
                add(Shortcut(
                    "playlist:${p.id}", p.name, str(R.string.browse_home_playlist_subtitle, pluralStr(R.plurals.browse_tracks, p.trackCount)), p.cover,
                    (data.covers["playlist:${p.id}"] ?: listOfNotNull(p.cover)).ifEmpty { null },
                    color = parseColor(p.color),
                ) { nav.open(PlaylistRoute(p.id)) })
            }
            data.recent.drop(1).forEachIndexed { i, r ->
                add(Shortcut("recent:${r.path}", r.title ?: r.path.substringAfterLast('/'), r.artist ?: r.album ?: str(R.string.browse_home_recent_subtitle), data.recentCovers[r.path], path = r.path) { playRecent(data.recent, i + 1) })
            }
        }.distinctBy { it.key }.filter { "$profilKey|${it.key}" !in hiddenShortcuts }.take(6)
    }
    val hiddenCount = remember(profilKey, hiddenShortcuts) { hiddenShortcuts.count { it.startsWith("$profilKey|") } }

    RootScaffold(
        title = stringResource(R.string.browse_home_title),
        refreshing = (loaded.state as? Load.Ok)?.refreshing == true,
        onRefresh = loaded.reload,
        largeTitle = {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp)) {
                // Barre de marque : logo et nom à gauche, profil à droite
                // (le splash y pose son logo : la barre se signale et attend qu'il arrive)
                val spot = LocalBrandSpot.current
                DisposableEffect(spot) { onDispose { spot.icon = null; spot.word = null } }
                Row(Modifier.graphicsLayer { alpha = if (spot.covered) 0f else 1f }, verticalAlignment = Alignment.CenterVertically) {
                    RustMusicIcon(30.dp, Modifier.onGloballyPositioned { spot.icon = it.boundsInRoot() })
                    Spacer(Modifier.width(9.dp))
                    RustMusicWordmark(Modifier.onGloballyPositioned { spot.word = it.boundsInRoot() }, fontSize = 18.sp)
                    Spacer(Modifier.weight(1f))
                    ProfileAvatar(
                        profil,
                        Modifier.size(38.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.browse_home_profile), role = Role.Button) { nav.open(SettingsRoute) },
                    )
                }
                Spacer(Modifier.height(18.dp))
                LibrarySwitcher()
                Text(
                    stringResource(greeting()).let { hello -> profil?.name?.let { stringResource(R.string.browse_home_greeting_named, hello, it) } ?: hello },
                    color = Rm.colors.label,
                    style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.04).em),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) {
        loadItems(loaded) { data ->
            if (data.recent.isEmpty() && data.recentlyAdded.isEmpty()) {
                item(key = "empty") { EmptyState(stringResource(R.string.browse_home_empty_title), stringResource(R.string.browse_home_empty_message), Icons.Rounded.Headphones) }
                return@loadItems
            }

            val last = data.recent.firstOrNull()
            val resume: @Composable (Modifier, Boolean) -> Unit = { m, wide ->
                if (last != null) ResumeHero(last, m, wide) {
                    // Déjà chargée dans le lecteur (en pause) : reprendre là où elle en est
                    val s = app.player.state.value
                    if (s.current?.path == last.path) { if (!s.isPlaying) app.player.togglePlay() }
                    else playRecent(data.recent, 0, resume = true)
                }
            }

            val grid: @Composable (Modifier, Int?) -> Unit = { m, columns ->
                ShortcutGrid(
                    shortcuts, editing, hiddenCount, m, columns,
                    onEdit = { editing = it },
                    onHide = { s -> scope.launch { app.store.update { it.copy(hiddenShortcuts = it.hiddenShortcuts + "$profilKey|${s.key}") } } },
                    onRestore = { scope.launch { app.store.update { st -> st.copy(hiddenShortcuts = st.hiddenShortcuts.filterNot { it.startsWith("$profilKey|") }.toSet()) } } },
                )
            }
            if (last != null && shortcuts.isNotEmpty() && ContentWidth.value >= 1000.dp) {
                // Tablette à l'horizontale : la reprise à gauche, les raccourcis sur deux colonnes à
                // droite, à la même hauteur (trois rangées)
                item(key = "top", contentType = "top") {
                    Row(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.Top) {
                        resume(Modifier.weight(1f).padding(start = 20.dp, top = 7.dp), true)
                        grid(Modifier.weight(1f).padding(start = 12.dp), 2)
                    }
                }
            } else {
                if (last != null) item(key = "resume", contentType = "resume") { resume(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), false) }
                if (shortcuts.isNotEmpty()) item(key = "shortcuts", contentType = "shortcuts") { grid(Modifier.padding(start = 20.dp), null) }
            }

            if (data.mixes.isNotEmpty()) {
                item(key = "mixes-h", contentType = "section") { SectionHeader(stringResource(R.string.browse_home_mixes)) }
                item(key = "mixes", contentType = "row") {
                    if (ContentWidth.value >= 1000.dp) {
                        // Tablette à l'horizontale : les mix se partagent toute la largeur (cinq places,
                        // laissées vides s'il en manque, pour ne pas étirer les cartes)
                        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            val shown = data.mixes.take(5)
                            shown.forEach { mix ->
                                MixCard(mix, onPlay = { scope.playMix(app, nav, mix) }, Modifier.weight(1f), width = null) { nav.open(mix.route()) }
                            }
                            repeat(5 - shown.size) { Spacer(Modifier.weight(1f)) }
                        }
                    } else {
                        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(data.mixes.size) { i ->
                                val mix = data.mixes[i]
                                MixCard(mix, onPlay = { scope.playMix(app, nav, mix) }) { nav.open(mix.route()) }
                            }
                        }
                    }
                }
            }

            if (data.recentlyAdded.isNotEmpty()) {
                item(key = "added-h", contentType = "section") { SectionHeader(stringResource(R.string.browse_home_recently_added), onSeeAll = { nav.open(AlbumsRoute) }) }
                item(key = "added", contentType = "row") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(data.recentlyAdded.size, key = { data.recentlyAdded[it].id }) { i ->
                            val a = data.recentlyAdded[i]
                            AlbumCard(
                                a.title, listOfNotNull(a.artist.ifBlank { null }, a.year?.toString()).joinToString(" · "), a.cover,
                                width = 148.dp, badge = a.quality(),
                            ) { nav.open(AlbumRoute(a.libraryId, a.id)) }
                        }
                    }
                }
            }

            if (data.playlists.isNotEmpty()) {
                item(key = "playlists-h", contentType = "section") { SectionHeader(stringResource(R.string.browse_home_playlists), onSeeAll = { nav.open(PlaylistsRoute) }) }
                item(key = "playlists", contentType = "row") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(data.playlists.size, key = { data.playlists[it].id }) { i ->
                            val p = data.playlists[i]
                            PlaylistSleeve(
                                p.name, if (p.isSmart) stringResource(R.string.browse_home_smart_playlist) else plural(R.plurals.browse_tracks, p.trackCount),
                                parseColor(p.color) ?: Rm.colors.accent, data.covers["playlist:${p.id}"] ?: listOfNotNull(p.cover),
                            ) { nav.open(PlaylistRoute(p.id)) }
                        }
                    }
                }
            }

            if (data.genres.isNotEmpty()) {
                item(key = "genres-h", contentType = "section") { SectionHeader(stringResource(R.string.browse_home_explore_genres)) }
                item(key = "genres", contentType = "genres") { GenreGrid(data.genres, data.genreCovers) { nav.open(GenreRoute(it)) } }
            }
            item(key = "end") { Spacer(Modifier.height(12.dp)) }
        }
    }
}

/** Genres en tuiles teintées, comme sur le bureau : deux colonnes sur un téléphone, trois sur tablette. */
@Composable
private fun GenreGrid(genres: List<GenreMix>, covers: Map<String, List<String>>, onOpen: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        val columns = if (maxWidth >= 560.dp) (maxWidth / 200.dp).toInt().coerceAtLeast(3) else 2
        GridRows(genres, columns, spacing = 12.dp, rowSpacing = 12.dp) { g, cell ->
            GenreTile(g.name, plural(R.plurals.browse_tracks, g.tracks), covers[g.name].orEmpty(), cell) { onOpen(g.name) }
        }
    }
}
