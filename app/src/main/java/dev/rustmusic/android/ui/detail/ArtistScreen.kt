package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.ArtistAvatar
import dev.rustmusic.android.ui.components.ArtistPortrait
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.CollectionMenuSheet
import dev.rustmusic.android.ui.components.ContentWidth
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.gridColumns
import dev.rustmusic.android.ui.components.gridRows
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

private data class ArtistView(val page: Repository.ArtistPage, val pinned: Boolean)

/** Les rayons de la discographie, dans l'ordre ; seuls ceux qui ont des albums s'affichent. */
private enum class Shelf(val label: String) { Albums("Albums"), Singles("Singles & EP"), Compilations("Compilations"), Appears("Participations") }

private fun ArtistView.shelf(s: Shelf): List<Album> = when (s) {
    Shelf.Albums -> page.albums.filter { it.albumType.lowercase() !in setOf("single", "ep", "compilation") }
    Shelf.Singles -> page.albums.filter { it.albumType.lowercase() in setOf("single", "ep") }
    Shelf.Compilations -> page.albums.filter { it.albumType.lowercase() == "compilation" }
    Shelf.Appears -> page.appearsOn
}.sortedByDescending { it.year ?: 0 }

@Composable
fun ArtistScreen(route: ArtistRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val loaded = rememberLoad("artist:${route.artistId}", library = false) {
        val page = app.repository.artistPage(route.libraryId, route.artistId)
        // Les épinglés de la bibliothèque de l'artiste, pas forcément l'active
        val pins = app.repository.pins(route.libraryId)
        val pinned = pins.any { it.kind.startsWith("artist") && it.id == page.artist.id }
        ArtistView(page, pinned)
    }
    val view = (loaded.state as? Load.Ok)?.value
    var portrait by remember { mutableStateOf<String?>(null) }
    var pinned by remember(view) { mutableStateOf(view?.pinned == true) }
    var menu by remember { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var shelf by rememberSaveable { mutableIntStateOf(0) }
    var allAlbums by rememberSaveable { mutableStateOf(false) }

    // Le portrait manquant est cherché en ligne à la visite (le serveur ne remplace jamais un portrait posé)
    LaunchedEffect(view?.page?.artist?.id) {
        val artist = view?.page?.artist ?: return@LaunchedEffect
        if (!artist.thumbnailPath.isNullOrBlank()) return@LaunchedEffect
        portrait = app.repository.fetchArtistPortrait(route.libraryId, artist)
    }

    DetailScaffold(
        view?.page?.artist?.name ?: "", collapseAfter = 2,
        actions = { if (view != null) LikeAllAndMore(view.page.allTracks, view.page.artist.name, onMore = { menu = true }) },
    ) {
        loadItems(loaded) { v ->
            val page = v.page
            if (ContentWidth.wide) item(contentType = "poster") { ArtistPoster(v, portrait) }
            else item(contentType = "hero") { ArtistHero(v, portrait) }
            if (!ContentWidth.wide) item(contentType = "buttons") {
                PlayShuffleButtons(
                    onPlay = { app.player.play(page.allTracks) }, onShuffle = { app.player.play(page.allTracks, shuffle = true) },
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }

            trackSection(page, showAll, onToggle = { showAll = !showAll })

            val shelves = Shelf.entries.filter { v.shelf(it).isNotEmpty() }
            if (shelves.isNotEmpty()) {
                val current = shelves[shelf.coerceIn(shelves.indices)]
                item(contentType = "section") { SectionHeader("Discographie") }
                if (shelves.size > 1) item(contentType = "tabs") {
                    TextTabs(shelves.map { "${it.label} ${v.shelf(it).size}" }, shelves.indexOf(current), Modifier.padding(bottom = 10.dp)) { shelf = it }
                }
                val list = v.shelf(current)
                discography(if (allAlbums) list else list.take(6), showArtist = current == Shelf.Appears) { nav.open(AlbumRoute(it.libraryId, it.id)) }
                if (list.size > 6) item(contentType = "toggle") { ExpandToggle(if (allAlbums) "Réduire" else "Toute la discographie · ${list.size}", allAlbums) { allAlbums = !allAlbums } }
            }

            val similar = page.similar.filterNot { it.name.contains("various", true) || it.name.contains("divers", true) }.take(10)
            if (similar.isNotEmpty()) {
                item(contentType = "section") { SectionHeader("Artistes similaires") }
                item(contentType = "carousel") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(similar.size, key = { similar[it].id }) { i ->
                            SimilarArtist(similar[i]) { nav.open(ArtistRoute(route.libraryId, similar[i].id)) }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (menu && view != null) {
        ArtistMenuSheet(
            view.page.artist, view.page.allTracks, pinned,
            onPin = { on ->
                app.repository.setArtistPinned(route.libraryId, view.page.artist.id, on)
                // Le dépôt fait relire leurs épinglés à l'accueil et à la bibliothèque
                pinned = on
            },
        ) { menu = false }
    }
}

// ─── En-tête ───

@Composable
private fun ArtistHero(view: ArtistView, fetched: String?) {
    val page = view.page
    val artist = page.artist
    val image = fetched ?: artist.thumbnailPath
    val genres = remember(page) { topGenres(page) }
    DetailHero(
        kicker = "ARTISTE",
        title = artist.name,
        backdrop = { m -> BlurredBackdrop(image ?: page.albums.firstOrNull()?.cover, artist.name, m) },
        art = { HeroPortrait(image, artist.name, 196.dp) },
        titleSize = 36.sp, longTitleSize = 28.sp, longAfter = 22, titleLines = 2,
        artGap = 24.dp,
    ) {
        Spacer(Modifier.height(10.dp))
        Text(artistMeta(page), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        if (genres.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            ArtistGenres(genres, MaterialTheme.typography.bodySmall)
        }
    }
}

/** Le portrait des en-têtes : grand, ombré, au liseré plus lumineux. */
@Composable
private fun HeroPortrait(image: String?, name: String, size: Dp) =
    ArtistPortrait(image, name, Modifier.size(size), rimTop = 0.30f, rimBottom = 0.04f, shadow = 28.dp, full = true)

/** Grand écran : l'en-tête en affiche, le nom en très grand et le portrait rond à droite. */
@Composable
private fun ArtistPoster(view: ArtistView, fetched: String?) {
    val page = view.page
    val artist = page.artist
    val app = LocalContext.current.app
    val image = fetched ?: artist.thumbnailPath
    val genres = remember(page) { topGenres(page) }
    PosterHeader(
        kicker = "Artiste",
        title = artist.name,
        backdrop = { m -> BlurredBackdrop(image ?: page.albums.firstOrNull()?.cover, artist.name, m) },
        art = { HeroPortrait(image, artist.name, 248.dp) },
        artTrail = 24.dp,
    ) {
        Spacer(Modifier.height(12.dp))
        Text(artistMeta(page), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        if (genres.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            ArtistGenres(genres, MaterialTheme.typography.bodyMedium, Modifier.offset(x = (-2).dp))
        }
        PosterButtons(onPlay = { app.player.play(page.allTracks) }, onShuffle = { app.player.play(page.allTracks, shuffle = true) })
    }
}

/** « 12 albums · 140 titres · 9 h 30 min · 1991 – 2016 » */
private fun artistMeta(page: Repository.ArtistPage): String {
    val own = page.albums
    val years = own.mapNotNull { it.year }.filter { it > 0 }
    return listOfNotNull(
        plural(own.size.toLong(), "album", "albums").takeIf { own.isNotEmpty() },
        plural(page.allTracks.size.toLong(), "titre", "titres"),
        formatLongDuration(page.allTracks.sumOf { it.duration ?: 0.0 }),
        yearRange(years),
    ).joinToString(" · ")
}

/** Les trois genres les plus présents dans les titres de l'artiste. */
private fun topGenres(page: Repository.ArtistPage): List<String> =
    page.allTracks.mapNotNull { it.genre?.takeIf { g -> g.isNotBlank() } }.groupingBy { it }.eachCount()
        .entries.sortedByDescending { it.value }.take(3).map { it.key }

/** Les genres principaux, chacun vers sa page. */
@Composable
private fun ArtistGenres(genres: List<String>, style: TextStyle, modifier: Modifier = Modifier) {
    val c = Rm.colors
    val nav = LocalNavigator.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        genres.forEachIndexed { i, g ->
            if (i > 0) Text(" · ", color = c.tertiary, style = style)
            Text(
                g, color = c.soft, style = style.copy(fontWeight = FontWeight.Medium), maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { nav.open(GenreRoute(g)) }.padding(horizontal = 2.dp, vertical = 2.dp),
            )
        }
    }
}

// ─── Titres ───

/** Les plus écoutés s'il y a des écoutes, sinon les premiers titres ; « tous les titres » déplie la liste. */
private fun LazyListScope.trackSection(page: Repository.ArtistPage, showAll: Boolean, onToggle: () -> Unit) {
    val all = page.allTracks
    if (all.isEmpty()) return
    val played = page.topTracks.filter { it.playCount > 0 }
    // Six sur grand écran (deux colonnes de trois) ; les plus écoutés d'abord, complétés par les
    // autres titres quand peu ont été écoutés
    val count = if (ContentWidth.wide) 6 else 5
    val playedIds = played.map { it.id }.toSet()
    val top = (played + all.filter { it.id !in playedIds }).take(count)
    val shown = if (showAll) all else top
    item(contentType = "section") { SectionHeader(if (played.isNotEmpty() && !showAll) "Les plus écoutés" else "Titres") }
    @Composable
    fun TrackAt(i: Int, modifier: Modifier, divider: Boolean) {
        val t = shown[i]
        val app = LocalContext.current.app
        TrackRow(
            t, onClick = { app.player.play(shown, i) }, modifier = modifier, showArtist = false,
            subtitle = listOfNotNull(t.album, t.year?.take(4)).joinToString(" · ").ifEmpty { null },
            divider = divider,
        )
    }
    // Grand écran : sur deux colonnes, comme dans un livret
    if (useBooklet(shown.size)) {
        booklet(shown.size, key = { "t-" + shown[it].id }) { i, m, last -> TrackAt(i, m, !last) }
    } else shown.forEachIndexed { i, t ->
        item(key = "t-${t.id}", contentType = "track") { TrackAt(i, Modifier, i < shown.lastIndex) }
    }
    if (all.size > top.size) item(contentType = "toggle") { ExpandToggle(if (showAll) "Réduire" else "Tous les titres · ${all.size}", showAll, onToggle) }
}

/** « Tout afficher » en texte d'accent avec son chevron. */
@Composable
private fun ExpandToggle(text: String, expanded: Boolean, onToggle: () -> Unit) {
    val c = Rm.colors
    Row(
        Modifier.padding(start = 12.dp, top = 4.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = c.accentText, style = MaterialTheme.typography.labelLarge)
        Icon(if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = c.accentText, modifier = Modifier.size(20.dp))
    }
}

// ─── Discographie ───

private fun LazyListScope.discography(albums: List<Album>, showArtist: Boolean, onOpen: (Album) -> Unit) {
    gridRows(
        albums, gridColumns(2, 170.dp), key = { row -> "disco-" + row.first().id },
        rowModifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 18.dp), spacing = 14.dp, contentType = "album-cells",
    ) { a, cell ->
        AlbumCard(a.title, if (showArtist) a.artist else null, a.cover, cell, width = null, badge = a.quality(), year = a.year) { onOpen(a) }
    }
}

@Composable
private fun SimilarArtist(artist: Artist, onClick: () -> Unit) {
    Column(
        Modifier.width(104.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ArtistAvatar(artist, Modifier.size(96.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            artist.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
        )
        Text(plural(artist.totalTracks, "titre", "titres"), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp))
    }
}

// ─── Barre du haut et menu ───

/** Cœur (aimer ou retirer tous les titres, après confirmation) et « … ». */
@Composable
private fun LikeAllAndMore(tracks: List<Track>, name: String, onMore: () -> Unit) {
    TopActions(onMore) {
        LikeAllButton(
            tracks,
            LikeAllTexts(
                likeLabel = "Aimer tous les titres",
                dialogTitle = { like -> if (like) "Aimer tous les titres ?" else "Retirer des titres aimés ?" },
                dialogText = { like ->
                    if (like) "Les ${tracks.size} titres de $name rejoindront vos titres aimés."
                    else "Les ${tracks.size} titres de $name ne seront plus dans vos titres aimés."
                },
                done = { like -> if (like) "Titres de $name aimés" else "Titres de $name retirés des titres aimés" },
            ),
            askToLike = true,
        )
    }
}

@Composable
private fun ArtistMenuSheet(artist: Artist, tracks: List<Track>, pinned: Boolean, onPin: suspend (Boolean) -> Unit, onDismiss: () -> Unit) {
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    CollectionMenuSheet(
        artist.name, plural(tracks.size.toLong(), "titre", "titres"), tracks,
        nextToast = "Les titres de ${artist.name} seront lus ensuite", onDismiss = onDismiss,
        art = { m -> Artwork(artist.thumbnailPath, artist.name, m, CircleShape, icon = Icons.Rounded.Person) },
    ) {
        Grouped {
            MenuRow(if (pinned) "Retirer de l'accueil" else "Épingler à l'accueil", if (pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin) {
                scope.launch {
                    catching { onPin(!pinned) }
                        .onSuccess { close { nav.toast(if (pinned) "Retiré de l'accueil" else "Épinglé à l'accueil") } }
                        .onFailure { e -> close { nav.toast(e.readable()) } }
                }
            }
        }
    }
}
