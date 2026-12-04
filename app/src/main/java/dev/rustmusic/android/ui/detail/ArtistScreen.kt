package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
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
    val loaded = rememberLoad("artist:${route.artistId}") {
        val page = app.repository.artist(route.libraryId, route.artistId)
        val pinned = app.repository.pins().any { it.kind.startsWith("artist") && it.id == page.artist.id }
        ArtistView(page, pinned)
    }
    val view = (loaded.state as? Load.Ok)?.value
    var portrait by remember { mutableStateOf<String?>(null) }
    var pinned by remember(view) { mutableStateOf(view?.pinned == true) }
    var menu by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    var shelf by remember { mutableIntStateOf(0) }
    var allAlbums by remember { mutableStateOf(false) }

    // Le portrait manquant est cherché en ligne à la visite (le serveur ne remplace jamais un portrait posé)
    LaunchedEffect(view?.page?.artist?.id) {
        val artist = view?.page?.artist ?: return@LaunchedEffect
        portrait = app.repository.fetchArtistPortrait(route.libraryId, artist)
    }

    DetailScaffold(
        view?.page?.artist?.name ?: "", collapseAfter = 2,
        actions = { if (view != null) LikeAllAndMore(view.page.allTracks, view.page.artist.name, onMore = { menu = true }) },
    ) {
        loadItems(loaded) { v ->
            val page = v.page
            item { ArtistHero(v, portrait) }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PrimaryButton("Lire", Icons.Rounded.PlayArrow, { app.player.play(page.allTracks) }, Modifier.weight(1f))
                    GlassButton("Aléatoire", Icons.Rounded.Shuffle, Modifier.weight(1f)) { app.player.play(page.allTracks, shuffle = true) }
                }
            }

            trackSection(page, showAll, onToggle = { showAll = !showAll })

            val shelves = Shelf.entries.filter { v.shelf(it).isNotEmpty() }
            if (shelves.isNotEmpty()) {
                val current = shelves[shelf.coerceIn(shelves.indices)]
                item { SectionHeader("Discographie") }
                if (shelves.size > 1) item {
                    TextTabs(shelves.map { "${it.label} ${v.shelf(it).size}" }, shelves.indexOf(current), Modifier.padding(bottom = 10.dp)) { shelf = it }
                }
                val list = v.shelf(current)
                discography(if (allAlbums) list else list.take(6), showArtist = current == Shelf.Appears) { nav.open(AlbumRoute(it.libraryId, it.id)) }
                if (list.size > 6) item { ExpandToggle(if (allAlbums) "Réduire" else "Toute la discographie · ${list.size}", allAlbums) { allAlbums = !allAlbums } }
            }

            val similar = page.similar.filterNot { it.name.contains("various", true) || it.name.contains("divers", true) }.take(10)
            if (similar.isNotEmpty()) {
                item { SectionHeader("Artistes similaires") }
                item {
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
    val nav = LocalNavigator.current
    val c = Rm.colors
    val image = fetched ?: artist.thumbnailPath
    val own = page.albums
    val years = own.mapNotNull { it.year }.filter { it > 0 }
    val genres = remember(page) {
        page.allTracks.mapNotNull { it.genre?.takeIf { g -> g.isNotBlank() } }.groupingBy { it }.eachCount()
            .entries.sortedByDescending { it.value }.take(3).map { it.key }
    }
    Box(Modifier.fillMaxWidth()) {
        BlurredBackdrop(image ?: own.firstOrNull()?.cover, artist.name, Modifier.matchParentSize())
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Artwork(
                image, artist.name,
                Modifier.size(196.dp).coverShadow(CircleShape, 28.dp)
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.04f))), CircleShape),
                CircleShape, full = true, icon = Icons.Rounded.Person,
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "ARTISTE", color = c.accentText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em),
            )
            Spacer(Modifier.height(6.dp))
            val long = artist.name.length > 22
            Text(
                artist.name, color = c.label, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold,
                    fontSize = if (long) 28.sp else 36.sp, lineHeight = if (long) 32.sp else 40.sp, letterSpacing = (-0.03).em,
                ),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                listOfNotNull(
                    plural(own.size.toLong(), "album", "albums").takeIf { own.isNotEmpty() },
                    plural(page.allTracks.size.toLong(), "titre", "titres"),
                    formatLongDuration(page.allTracks.sumOf { it.duration ?: 0.0 }),
                    years.takeIf { it.isNotEmpty() }?.let { y -> if (y.min() == y.max()) "${y.min()}" else "${y.min()} – ${y.max()}" },
                ).joinToString(" · "),
                color = c.secondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            )
            if (genres.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                // Les genres principaux, chacun vers sa page
                Row(verticalAlignment = Alignment.CenterVertically) {
                    genres.forEachIndexed { i, g ->
                        if (i > 0) Text(" · ", color = c.tertiary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            g, color = c.soft, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium), maxLines = 1,
                            modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { nav.open(GenreRoute(g)) }.padding(horizontal = 2.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

// ─── Titres ───

/** Les plus écoutés s'il y a des écoutes, sinon les premiers titres ; « tous les titres » déplie la liste. */
private fun LazyListScope.trackSection(page: Repository.ArtistPage, showAll: Boolean, onToggle: () -> Unit) {
    val all = page.allTracks
    if (all.isEmpty()) return
    val played = page.topTracks.filter { it.playCount > 0 }
    val top = played.ifEmpty { all }.take(5)
    val shown = if (showAll) all else top
    item { SectionHeader(if (played.isNotEmpty() && !showAll) "Les plus écoutés" else "Titres") }
    shown.forEachIndexed { i, t ->
        item(key = "t-${t.id}") {
            val app = LocalContext.current.app
            TrackRow(
                t, onClick = { app.player.play(shown, i) }, showArtist = false,
                subtitle = listOfNotNull(t.album, t.year?.take(4)).joinToString(" · ").ifEmpty { null },
                divider = i < shown.lastIndex,
            )
        }
    }
    if (all.size > top.size) item { ExpandToggle(if (showAll) "Réduire" else "Tous les titres · ${all.size}", showAll, onToggle) }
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
    albums.chunked(2).forEachIndexed { row, pair ->
        item(key = "disco-$row-${pair.first().id}") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                pair.forEach { a ->
                    AlbumCard(
                        a.title, if (showArtist) a.artist else null, a.cover, Modifier.weight(1f), width = null,
                        badge = a.quality(), year = a.year,
                    ) { onOpen(a) }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SimilarArtist(artist: Artist, onClick: () -> Unit) {
    Column(
        Modifier.width(104.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(
            artist.thumbnailPath, artist.name,
            Modifier.size(96.dp).border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f))), CircleShape),
            CircleShape, icon = Icons.Rounded.Person,
        )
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
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    val allLiked = tracks.isNotEmpty() && tracks.all { it.path in liked }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassRound(
            if (allLiked) Glyphs.Liked else Glyphs.Like, if (allLiked) "Retirer des titres aimés" else "Aimer tous les titres",
            tint = if (allLiked) Rm.colors.accentText else Rm.colors.label,
        ) { confirm = true }
        GlassRound(Icons.Rounded.MoreHoriz, "Plus d'options", onClick = onMore)
    }

    if (confirm) {
        val on = !allLiked
        RmDialog(
            if (on) "Aimer tous les titres ?" else "Retirer des titres aimés ?",
            onDismiss = { confirm = false }, confirm = if (on) "Aimer" else "Retirer", danger = !on, busy = busy,
            onConfirm = {
                busy = true
                scope.launch {
                    runCatching { tracks.filter { (it.path in liked) != on }.forEach { app.repository.setLiked(it, on) } }
                        .onSuccess { nav.toast(if (on) "Titres de $name aimés" else "Titres de $name retirés des titres aimés") }
                        .onFailure { nav.toast(it.readable()) }
                    busy = false; confirm = false
                }
            },
        ) {
            Text(
                if (on) "Les ${tracks.size} titres de $name rejoindront vos titres aimés."
                else "Les ${tracks.size} titres de $name ne seront plus dans vos titres aimés.",
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun ArtistMenuSheet(artist: Artist, tracks: List<Track>, pinned: Boolean, onPin: suspend (Boolean) -> Unit, onDismiss: () -> Unit) {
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
                Artwork(artist.thumbnailPath, artist.name, Modifier.size(56.dp), CircleShape, icon = Icons.Rounded.Person)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(plural(tracks.size.toLong(), "titre", "titres"), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
                }
            }
            Grouped {
                MenuRow("Lire ensuite", Icons.Rounded.SubdirectoryArrowRight) {
                    app.player.playNext(tracks); close { nav.toast("Les titres de ${artist.name} seront lus ensuite") }
                }
                Separator(start = 52.dp)
                MenuRow("Ajouter à la file d'attente", Icons.AutoMirrored.Rounded.QueueMusic) {
                    app.player.addToQueue(tracks); close { nav.toast("Ajouté à la file d'attente") }
                }
            }
            Spacer(Modifier.height(12.dp))
            Grouped {
                MenuRow(if (pinned) "Retirer de l'accueil" else "Épingler à l'accueil", if (pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin) {
                    scope.launch {
                        runCatching { onPin(!pinned) }
                            .onSuccess { close { nav.toast(if (pinned) "Retiré de l'accueil" else "Épinglé à l'accueil") } }
                            .onFailure { e -> close { nav.toast(e.readable()) } }
                    }
                }
            }
        }
    }
}
