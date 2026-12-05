package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.AppJson
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.unwrap
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.CollectionMenuSheet
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.LocalWide
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.PlaylistPicker
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.formatCount
import dev.rustmusic.android.ui.components.formatKhz
import dev.rustmusic.android.ui.components.kbps
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private data class AlbumPage(
    val album: Album,
    val tracks: List<Track>,
    val artistImage: String?,
    val more: List<Album>,
    val similar: List<Album>,
)

@Composable
fun AlbumScreen(route: AlbumRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val loaded = rememberLoad("album:${route.albumId}", library = false) {
        val (album, tracks) = app.repository.album(route.libraryId, route.albumId)
        val more = album.artistId?.let { artistId ->
            catching { app.client.api.artistAlbums(route.libraryId, artistId).data.orEmpty() }.getOrDefault(emptyList())
                .filter { it.id != album.id && !it.participation }
                .sortedByDescending { it.year ?: 0 }
        }.orEmpty()
        // L'artiste seul, dans la bibliothèque de l'album (pas toute la liste de l'active)
        val artistImage = album.artistId?.let { id -> catching { app.repository.artist(route.libraryId, id).thumbnailPath }.getOrNull() }
        // Albums du même genre, d'autres artistes : un tirage stable pour cet album, dans sa
        // bibliothèque (celle de la liste en cache si c'est l'active)
        val similar = album.genre?.let { genre ->
            catching {
                if (app.repository.libraryId() == route.libraryId) app.repository.albums()
                else app.client.api.albums(route.libraryId).unwrap()
            }.getOrDefault(emptyList())
                .filter { it.genre == genre && it.id != album.id && it.artistId != album.artistId && !it.participation }
                .shuffled(kotlin.random.Random(album.id.hashCode()))
                .sortedBy { it.cover == null } // les pochettes d'abord
                .take(12)
        }.orEmpty()
        AlbumPage(album, tracks, artistImage, more, similar)
    }
    val title = (loaded.state as? Load.Ok)?.value?.album?.title ?: ""
    var menu by remember { mutableStateOf(false) }

    val ready = (loaded.state as? Load.Ok)?.value
    val wide = LocalWide.current
    DetailScaffold(title, collapseAfter = 2, actions = { if (ready != null) LikeAndMore(ready, onMore = { menu = true }) }) {
        loadItems(loaded) { page ->
            val album = page.album
            val tracks = page.tracks
            // Les étiquettes Hi-Res par titre ne servent que si les titres ne se valent pas
            val mixedQuality = tracks.map { it.quality()?.label }.distinct().size > 1
            val multiDisc = tracks.map { it.discNumber }.distinct().size > 1
            @Composable
            fun TrackAt(index: Int, modifier: Modifier = Modifier, divider: Boolean = true) {
                val track = tracks[index]
                TrackRow(
                    track, onClick = { app.player.play(tracks, index) }, modifier = modifier,
                    number = track.trackNumber ?: (index + 1),
                    showArtist = track.artist != null && track.artist != album.artist,
                    showQuality = mixedQuality, divider = divider,
                )
            }
            if (wide) item(key = "header", contentType = "poster") { AlbumPoster(page) }
            else {
                item(key = "header", contentType = "hero") { AlbumHeader(page) }
                item(key = "buttons", contentType = "buttons") {
                    PlayShuffleButtons(
                        onPlay = { app.player.play(tracks) }, onShuffle = { app.player.play(tracks, shuffle = true) },
                        modifier = Modifier.padding(bottom = 14.dp),
                    )
                }
            }
            tracks.indices.groupBy { tracks[it].discNumber }.forEach { (disc, indices) ->
                if (multiDisc) item(key = "disc-$disc", contentType = "disc") { DiscHeader(disc, indices.size) }
                // Grand écran : les titres sur deux colonnes, comme dans un livret
                if (useBooklet(indices.size)) {
                    booklet(indices.size, key = { tracks[indices[it]].id }) { i, m, last -> TrackAt(indices[i], m, divider = !last) }
                } else indices.forEach { i -> item(key = tracks[i].id, contentType = "track") { TrackAt(i) } }
            }
            item(key = "footer", contentType = "footer") { AlbumFooter(album, tracks) }
            if (page.more.isNotEmpty()) {
                item(key = "more", contentType = "carousel") {
                    SectionHeader(stringResource(R.string.browse_album_more_by, album.artist), onSeeAll = album.artistId?.let { id -> { nav.open(ArtistRoute(route.libraryId, id)) } })
                    AlbumCarousel(page.more, showArtist = false) { nav.open(AlbumRoute(it.libraryId, it.id)) }
                }
            }
            if (page.similar.isNotEmpty()) {
                item(key = "similar", contentType = "carousel") {
                    SectionHeader(stringResource(R.string.browse_album_similar))
                    AlbumCarousel(page.similar, showArtist = true) { nav.open(AlbumRoute(it.libraryId, it.id)) }
                }
            }
        }
    }

    val page = (loaded.state as? Load.Ok)?.value
    if (menu && page != null) AlbumMenuSheet(page.album, page.tracks) { menu = false }
}

// ─── En-tête ───

@Composable
private fun AlbumHeader(page: AlbumPage) {
    val album = page.album
    val tracks = page.tracks
    DetailHero(
        kicker = albumKicker(album),
        title = album.title,
        backdrop = { m -> BlurredBackdrop(album.cover, album.title, m) },
        art = { SleeveCover(album, tracks, 228.dp) },
        titleSize = 30.sp, longTitleSize = 25.sp, longAfter = 32, titleLines = 3,
    ) {
        Spacer(Modifier.height(12.dp))
        AlbumArtistLink(page)
        Spacer(Modifier.height(8.dp))
        Text(albumMeta(page), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        AlbumQualityTag(tracks)
    }
}

/**
 * L'en-tête des grands écrans, en affiche : le titre en très grand à gauche sur les couleurs de la
 * pochette, les boutons dessous, et la pochette avec son disque à droite.
 */
@Composable
private fun AlbumPoster(page: AlbumPage) {
    val album = page.album
    val tracks = page.tracks
    val app = LocalContext.current.app
    val cover = 272.dp
    PosterHeader(
        kicker = albumKicker(album),
        title = album.title,
        backdrop = { m -> BlurredBackdrop(album.cover, album.title, m) },
        art = { SleeveCover(album, tracks, cover) },
        // La place du disque, qui sort davantage pendant la lecture
        artTrail = cover * 0.34f,
    ) {
        Spacer(Modifier.height(14.dp))
        AlbumArtistLink(page, Modifier.offset(x = (-4).dp))
        Spacer(Modifier.height(6.dp))
        // L'étiquette de qualité passe à la ligne quand la place manque (tablette en portrait)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            Text(albumMeta(page), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
            AlbumQualityTag(tracks)
        }
        PosterButtons(onPlay = { app.player.play(tracks) }, onShuffle = { app.player.play(tracks, shuffle = true) })
    }
}

/** L'artiste de l'album : sa photo ronde et son nom, vers sa page. */
@Composable
private fun AlbumArtistLink(page: AlbumPage, modifier: Modifier = Modifier) {
    val album = page.album
    val nav = LocalNavigator.current
    Row(
        modifier.clip(CircleShape)
            .clickable(enabled = album.artistId != null) { album.artistId?.let { nav.open(ArtistRoute(album.libraryId, it)) } }
            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(page.artistImage, album.artist, Modifier.size(26.dp), CircleShape, icon = Icons.Rounded.Person)
        Spacer(Modifier.width(8.dp))
        Text(album.artist, color = Rm.colors.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** « Album · 1997 » */
private fun albumKicker(album: Album) = listOfNotNull(typeLabel(album.albumType), album.year?.toString()).joinToString(" · ")

/** « Genre · 12 titres · 48 min · 1,2 Go » */
private fun albumMeta(page: AlbumPage): String = listOfNotNull(page.album.genre, tracksMeta(page.tracks)).joinToString(" · ")

/**
 * La pochette posée devant son disque : le vinyle dépasse un peu à droite, sort davantage et
 * tourne quand l'album est en lecture (comme le lecteur plein écran).
 */
@Composable
private fun SleeveCover(album: Album, tracks: List<Track>, size: Dp) = VinylSleeve(
    tracks, size,
    label = { m -> Artwork(album.cover, album.title, m, CircleShape) },
    art = { m -> Artwork(album.cover, album.title, m, RoundedCornerShape(14.dp), full = true) },
)

/** La meilleure qualité de l'album, en étiquette plate sur une ligne : or Hi-Res, vert sans perte. */
@Composable
private fun AlbumQualityTag(tracks: List<Track>) {
    val best = tracks.maxByOrNull { t -> t.quality()?.let { (if (it.hiRes) 4 else 0) + (if (it.lossless) 2 else 0) } ?: -1 }
        ?.takeIf { it.audioFormat != null || it.extension != null } ?: return
    val q = best.quality()
    val c = Rm.colors
    val format = (best.audioFormat ?: best.extension)!!.removePrefix(".").uppercase()
    val text = when {
        q?.label == "DSD" -> listOfNotNull(format, best.sampleRate?.takeIf { it > 0 }?.let { "DSD${it / 44100}" }).joinToString(" · ")
        q?.lossless == true -> listOfNotNull(format, best.bitsPerSample?.takeIf { it > 1 }?.let { "$it bit" }, best.sampleRate?.let(::formatKhz)?.let { "$it kHz" }).joinToString(" · ")
        else -> listOfNotNull(format, kbps(best.bitrate)?.let { "$it kbps" }).joinToString(" · ")
    }
    val (fg, bg) = when {
        q?.hiRes == true -> c.gold to c.goldBg
        q?.lossless == true -> c.lossless to c.losslessBg
        else -> c.secondary to c.label.copy(alpha = 0.07f)
    }
    Text(
        text.uppercase(), color = fg, maxLines = 1,
        style = MonoStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.05.em),
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

// ─── Actions ───

/** En haut à droite : aimer tout l'album (cœur) et le menu de l'album. */
@Composable
private fun LikeAndMore(page: AlbumPage, onMore: () -> Unit) {
    val count = page.tracks.size
    val unlikeTitle = stringResource(R.string.browse_album_unlike_title)
    val unlikeText = pluralStringResource(R.plurals.browse_album_unlike_text, count, formatCount(count.toLong()), page.album.title)
    TopActions(onMore) {
        LikeAllButton(
            page.tracks,
            LikeAllTexts(
                likeLabel = stringResource(R.string.browse_album_like),
                dialogTitle = { unlikeTitle },
                dialogText = { unlikeText },
                done = { like -> str(if (like) R.string.browse_album_liked else R.string.browse_album_unliked) },
            ),
            askToLike = false,
        )
    }
}

// ─── Morceaux et pied de page ───

@Composable
private fun DiscHeader(disc: Int, count: Int) {
    val c = Rm.colors
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Album, null, tint = c.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Overline(stringResource(R.string.browse_album_disc, disc))
        Spacer(Modifier.width(8.dp))
        Text(plural(R.plurals.browse_tracks, count), color = c.secondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Sortie et label (lus dans les tags des fichiers), puis les notes de l'album. */
@Composable
private fun AlbumFooter(album: Album, tracks: List<Track>) {
    val c = Rm.colors
    val info = remember(tracks) { releaseInfo(tracks) }
    // La date longue dans la langue de l'app : « 5 mars 2001 », « March 5, 2001 »…
    val released = info.date?.let { stringResource(R.string.browse_album_released_on, it.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(Locale.getDefault()))) }
        ?: album.year?.let { stringResource(R.string.browse_album_released_in, it) }
    val lines = listOfNotNull(released, info.label?.let { stringResource(R.string.browse_album_label, it) }, info.copyright)
    if (lines.isEmpty() && album.notes.isNullOrBlank()) return
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
        lines.forEach { Text(it, color = c.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 1.dp)) }
        album.notes?.takeIf { it.isNotBlank() }?.let {
            Overline(stringResource(R.string.browse_album_about), Modifier.padding(top = 22.dp, bottom = 6.dp))
            Text(it, color = c.soft, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private data class ReleaseInfo(val date: LocalDate?, val label: String?, val copyright: String?)

private fun releaseInfo(tracks: List<Track>): ReleaseInfo {
    var date: LocalDate? = null
    var label: String? = null
    var copyright: String? = null
    for (t in tracks) {
        val obj = t.tags?.let { runCatching { AppJson.parseToJsonElement(it).jsonObject }.getOrNull() } ?: continue
        fun str(o: JsonObject?, vararg keys: String): String? = keys.firstNotNullOfOrNull { k ->
            o?.entries?.firstOrNull { it.key.equals(k, ignoreCase = true) }?.value
                ?.let { v -> runCatching { v.jsonPrimitive.contentOrNull }.getOrNull() }?.trim()?.takeIf { s -> s.isNotEmpty() }
        }
        val custom = obj["custom_tags"]?.let { runCatching { it.jsonObject }.getOrNull() }
        if (label == null) label = str(obj, "publisher", "label") ?: str(custom, "LABEL", "ORGANIZATION", "PUBLISHER")
        if (copyright == null) copyright = str(obj, "copyright") ?: str(custom, "COPYRIGHT")
        if (date == null) date = (str(custom, "RELEASEDATE", "DATE", "ORIGINALDATE") ?: str(obj, "date", "release_date"))
            ?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (date != null && label != null && copyright != null) break
    }
    return ReleaseInfo(date, label, copyright?.let { if (it.startsWith("©") || it.startsWith("℗")) it else "© $it" })
}

@Composable
private fun AlbumCarousel(albums: List<Album>, showArtist: Boolean, onOpen: (Album) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(albums.size, key = { albums[it].id }) { i ->
            val a = albums[i]
            AlbumCard(
                a.title, if (showArtist) a.artist else null, a.cover, width = 140.dp,
                badge = a.quality(), year = a.year,
            ) { onOpen(a) }
        }
    }
}

// ─── Menu de l'album ───

@Composable
private fun AlbumMenuSheet(album: Album, tracks: List<Track>, onDismiss: () -> Unit) {
    val nav = LocalNavigator.current
    var pickPlaylist by remember { mutableStateOf(false) }
    CollectionMenuSheet(
        album.title, listOfNotNull(album.artist, plural(R.plurals.browse_tracks, tracks.size)).joinToString(" · "), tracks,
        nextToast = stringResource(R.string.browse_album_next_toast), queueToast = stringResource(R.string.browse_album_queue_toast),
        onDismiss = onDismiss, queue = !pickPlaylist, oneLineSubtitle = true,
        art = { m -> Artwork(album.cover, album.title, m, RoundedCornerShape(8.dp)) },
    ) {
        if (!pickPlaylist) {
            Grouped {
                MenuRow(stringResource(R.string.browse_add_to_playlist), Icons.AutoMirrored.Rounded.PlaylistAdd) { pickPlaylist = true }
                if (album.artistId != null) {
                    Separator(start = 52.dp)
                    MenuRow(stringResource(R.string.browse_view_artist), Icons.Rounded.Person) { close { nav.open(ArtistRoute(album.libraryId, album.artistId)) } }
                }
            }
        } else {
            PlaylistPicker(tracks, onDone = { message -> close { message?.let(nav::toast) } })
        }
    }
}

private fun typeLabel(type: String): String = when (type.lowercase()) {
    "single" -> str(R.string.browse_type_single)
    "ep" -> "EP"
    "compilation" -> str(R.string.browse_type_compilation)
    else -> str(R.string.browse_kind_album)
}
