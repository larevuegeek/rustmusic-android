package dev.rustmusic.android.ui.detail

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Genre
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.AlbumSort
import dev.rustmusic.android.ui.components.ArtistCell
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.components.Toolbar
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.albumItems
import dev.rustmusic.android.ui.components.albumLayout
import dev.rustmusic.android.ui.components.genreIconRes
import dev.rustmusic.android.ui.components.gridColumns
import dev.rustmusic.android.ui.components.gridRows
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.components.sortedFor
import dev.rustmusic.android.ui.components.vinylLabel
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private data class GenrePage(
    val libraryId: Long,
    val genre: Genre?,
    val albums: List<Album>,
    /** Les artistes du genre, du plus présent (albums du genre) au moins présent. */
    val artists: List<Artist>,
    val tracks: List<Track>,
)

private enum class GenreTab(@StringRes val labelRes: Int) { Albums(R.string.browse_tab_albums), Artists(R.string.browse_tab_artists), Tracks(R.string.browse_tab_tracks) }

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
            val genres = async { catching { app.repository.genres() }.getOrDefault(emptyList()) }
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
    // Les listes de l'onglet ouvert, triées une fois (pas à chaque reconstruction de la liste)
    val albumGroups = if (tab == GenreTab.Albums) {
        val columns = if (grid) gridColumns(2, 170.dp) else null
        remember(page, albumSort, columns) { page?.let { albumLayout(it.albums.sortedFor(albumSort), letter = null, columns) } }
    } else null
    // Pas d'ordre propre ici : le titre sert de premier tri. « "Heroes" » et
    // « ...Baby One More Time » se rangent à leur première lettre
    val shownTracks = if (tab == GenreTab.Tracks) {
        remember(page, trackSort) {
            page?.tracks?.sortedFor(
                if (trackSort == TrackSort.Order) TrackSort.Title else trackSort,
                title = { t -> t.title.trimStart { !it.isLetterOrDigit() }.lowercase() },
            ) { it }
        }
    } else null

    fun playMix() = scope.launch {
        catching { app.repository.mix("genre", route.name) }
            .onSuccess { if (it.isNotEmpty()) app.player.play(it) else page?.let { p -> app.player.play(p.tracks, shuffle = true) } }
            .onFailure { nav.toast(it.readable()) }
    }

    DetailScaffold(route.name, collapseAfter = 2) {
        item {
            DetailHero(
                kicker = stringResource(R.string.browse_kind_genre),
                title = route.name,
                // Lueur de la couleur du genre, comme sa tuile
                backdrop = { m ->
                    Box(
                        m.background(
                            Brush.verticalGradient(0f to Color.hsv(hue, 0.5f, 0.34f), 0.55f to Color.hsv(hue, 0.45f, 0.16f).copy(alpha = 0.55f), 1f to c.background),
                        ),
                    )
                },
                art = {
                    val covers = remember(page) {
                        page?.genre?.covers?.takeIf { it.size >= 4 } ?: page?.albums.orEmpty().mapNotNull { it.cover }.distinct().take(4)
                    }
                    VinylSleeve(
                        page?.tracks.orEmpty(), 220.dp,
                        label = { m ->
                            Box(m.background(vinylLabel(color, darken = 0.45f)), contentAlignment = Alignment.Center) {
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
                },
                titleSize = 34.sp, longTitleSize = 28.sp, longAfter = 22, titleLines = 2,
                // L'icône du genre (celle de sa tuile) devant l'étiquette
                kickerIcon = {
                    Icon(icon, null, tint = Color.hsv(hue, 0.3f, 0.96f), modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = -12f })
                    Spacer(Modifier.width(7.dp))
                },
            ) {
                if (page != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        listOfNotNull(
                            plural(R.plurals.browse_albums, page.albums.size.toLong().takeIf { it > 0 } ?: (page.genre?.totalAlbums ?: 0L)),
                            plural(R.plurals.browse_tracks, page.tracks.size),
                            plural(R.plurals.browse_artists, page.artists.size).takeIf { page.artists.isNotEmpty() },
                            yearRange(page.albums.mapNotNull { it.year }.filter { it in 1900..2100 }),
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
            }
        }
        loadItems(loaded) { p ->
            item {
                PlayShuffleButtons(onPlay = { playMix() }, onShuffle = { app.player.play(p.tracks, shuffle = true) }, playLabel = stringResource(R.string.browse_genre_play_mix))
            }
            item {
                TextTabs(GenreTab.entries.map { stringResource(it.labelRes) }, tab.ordinal, Modifier.padding(top = 18.dp)) { tab = GenreTab.entries[it] }
            }
            when (tab) {
                GenreTab.Albums -> {
                    if (p.albums.isEmpty()) {
                        item { CollectionEmpty(stringResource(R.string.browse_genre_no_albums_title), stringResource(R.string.browse_genre_no_albums_message), Icons.Rounded.Album, color) }
                        return@loadItems
                    }
                    item {
                        Toolbar(
                            plural(R.plurals.browse_albums, p.albums.size), albumSort.label, GenreAlbumSorts.map { it.label },
                            onSort = { albumSort = GenreAlbumSorts[it] }, grid = grid, onGrid = { grid = it },
                        )
                    }
                    albumGroups?.let { layout -> albumItems(layout, index = null) { a -> nav.open(AlbumRoute(a.libraryId, a.id)) } }
                }
                GenreTab.Artists -> {
                    item {
                        Text(
                            stringResource(R.string.browse_genre_artists_order, plural(R.plurals.browse_artists, p.artists.size)),
                            color = c.secondary, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
                        )
                    }
                    gridRows(
                        p.artists, gridColumns(3, 130.dp), key = { row -> "gr-" + row.joinToString { a -> a.id } },
                        rowModifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp), contentType = "artist-cells",
                    ) { a, cell -> ArtistCell(a, cell) { nav.open(ArtistRoute(p.libraryId, a.id)) } }
                }
                GenreTab.Tracks -> {
                    if (p.tracks.isEmpty()) {
                        item { CollectionEmpty(stringResource(R.string.browse_genre_no_tracks_title), stringResource(R.string.browse_genre_no_tracks_message), Icons.Rounded.MusicOff, color) }
                        return@loadItems
                    }
                    val sorts = TrackSort.entries.drop(1)
                    item {
                        Toolbar(
                            plural(R.plurals.browse_tracks, p.tracks.size), sortLabel(trackSort, ""), sorts.map { sortLabel(it, "") },
                            onSort = { trackSort = sorts[it] }, grid = null, onGrid = {},
                        )
                    }
                    val shown = shownTracks ?: return@loadItems
                    items(shown.size, key = { "gt-${shown[it].id}#$it" }, contentType = { "track" }) { i ->
                        TrackRow(shown[i], onClick = { app.player.play(shown, i) }, divider = i < shown.lastIndex)
                    }
                }
            }
        }
    }
}
