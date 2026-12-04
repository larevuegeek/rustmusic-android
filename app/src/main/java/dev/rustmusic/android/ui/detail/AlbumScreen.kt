package dev.rustmusic.android.ui.detail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.AppJson
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.PlaylistPicker
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.drawVinylDisc
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.glassPill
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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
    val loaded = rememberLoad("album:${route.albumId}") {
        val (album, tracks) = app.repository.album(route.libraryId, route.albumId)
        val more = album.artistId?.let { artistId ->
            runCatching { app.client.api.artistAlbums(route.libraryId, artistId).data.orEmpty() }.getOrDefault(emptyList())
                .filter { it.id != album.id && !it.participation }
                .sortedByDescending { it.year ?: 0 }
        }.orEmpty()
        val artistImage = album.artistId?.let { id -> runCatching { app.repository.artists().firstOrNull { it.id == id }?.thumbnailPath }.getOrNull() }
        // Albums du même genre, d'autres artistes : un tirage stable pour cet album
        val similar = album.genre?.let { genre ->
            runCatching { app.repository.albums() }.getOrDefault(emptyList())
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
    DetailScaffold(title, collapseAfter = 2, actions = { if (ready != null) LikeAndMore(ready, onMore = { menu = true }) }) {
        loadItems(loaded) { page ->
            val album = page.album
            val tracks = page.tracks
            item { AlbumHeader(page) }
            item { AlbumActions(page) }

            // Les étiquettes Hi-Res par titre ne servent que si les titres ne se valent pas
            val mixedQuality = tracks.map { it.quality()?.label }.distinct().size > 1
            val multiDisc = tracks.map { it.discNumber }.distinct().size > 1
            var lastDisc = -1
            tracks.forEachIndexed { index, track ->
                if (multiDisc && track.discNumber != lastDisc) {
                    lastDisc = track.discNumber
                    val count = tracks.count { it.discNumber == track.discNumber }
                    item(key = "disc-${track.discNumber}") { DiscHeader(track.discNumber, count) }
                }
                item(key = track.id) {
                    TrackRow(
                        track, onClick = { app.player.play(tracks, index) },
                        number = track.trackNumber ?: (index + 1),
                        showArtist = track.artist != null && track.artist != album.artist,
                        showQuality = mixedQuality,
                    )
                }
            }
            item { AlbumFooter(album, tracks) }
            if (page.more.isNotEmpty()) {
                item {
                    SectionHeader("Autres albums de ${album.artist}", onSeeAll = album.artistId?.let { id -> { nav.open(ArtistRoute(route.libraryId, id)) } })
                    AlbumCarousel(page.more, showArtist = false) { nav.open(AlbumRoute(it.libraryId, it.id)) }
                }
            }
            if (page.similar.isNotEmpty()) {
                item {
                    SectionHeader("Albums similaires")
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
    val nav = LocalNavigator.current
    val c = Rm.colors
    Box(Modifier.fillMaxWidth()) {
        BlurredBackdrop(album.cover, album.title, Modifier.matchParentSize())
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SleeveCover(album, tracks, 228.dp)
            Spacer(Modifier.height(26.dp))
            Text(
                listOfNotNull(typeLabel(album.albumType), album.year?.toString()).joinToString(" · ").uppercase(),
                color = c.accentText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                album.title, color = c.label, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold,
                    fontSize = if (album.title.length > 32) 25.sp else 30.sp, lineHeight = if (album.title.length > 32) 29.sp else 34.sp,
                    letterSpacing = (-0.03).em,
                ),
            )
            Spacer(Modifier.height(12.dp))
            // L'artiste : sa photo ronde et son nom, vers sa page
            Row(
                Modifier.clip(CircleShape)
                    .clickable(enabled = album.artistId != null) { album.artistId?.let { nav.open(ArtistRoute(album.libraryId, it)) } }
                    .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(page.artistImage, album.artist, Modifier.size(26.dp), CircleShape, icon = Icons.Rounded.Person)
                Spacer(Modifier.width(8.dp))
                Text(album.artist, color = c.label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            val duration = tracks.sumOf { it.duration ?: 0.0 }
            val size = tracks.sumOf { it.fileSize ?: 0L }
            Text(
                listOfNotNull(
                    album.genre,
                    plural(tracks.size.toLong(), "titre", "titres"),
                    formatLongDuration(duration),
                    size.takeIf { it > 0 }?.let(::fileSize),
                ).joinToString(" · "),
                color = c.secondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(12.dp))
            AlbumQualityTag(tracks)
            Spacer(Modifier.height(24.dp))
        }
    }
}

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

/**
 * Une pochette posée devant son disque (album, playlist, mix) : le vinyle dépasse à droite, sort
 * davantage et tourne quand un titre de [tracks] est en lecture. [label] : l'étiquette du disque.
 */
@Composable
internal fun VinylSleeve(
    tracks: List<Track>, size: Dp,
    label: @Composable (Modifier) -> Unit,
    art: @Composable (Modifier) -> Unit,
) {
    val player by LocalContext.current.app.player.state.collectAsStateWithLifecycle()
    val current = player.current?.let { cur -> tracks.any { it.id == cur.id } } == true
    val spinning = current && player.isPlaying
    val out by animateFloatAsState(if (current) 0.34f else 0.16f, spring(dampingRatio = 0.8f, stiffness = 120f), label = "vinylOut")
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        while (spinning) angle.animateTo(angle.value + 360f, tween(4000, easing = LinearEasing))
    }
    val shape = RoundedCornerShape(14.dp)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size - 10.dp).graphicsLayer { translationX = size.toPx() * out; rotationZ = angle.value },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
            label(Modifier.size((size - 10.dp) * 0.34f).clip(CircleShape))
            Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF0B0C0C)))
        }
        Box(Modifier.fillMaxSize().coverShadow(shape, 28.dp).clip(shape)) { art(Modifier.fillMaxSize()) }
    }
}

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
        q?.lossless == true -> listOfNotNull(format, best.bitsPerSample?.takeIf { it > 1 }?.let { "$it bit" }, best.sampleRate?.let { "%s kHz".format(trimKhz(it)) }).joinToString(" · ")
        else -> listOfNotNull(format, best.bitrate?.takeIf { it > 0 }?.let { "${if (it > 10_000) it / 1000 else it} kbps" }).joinToString(" · ")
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

private fun trimKhz(rate: Int): String = (rate / 1000.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else "%.1f".format(Locale.FRANCE, it) }

// ─── Actions ───

@Composable
private fun AlbumActions(page: AlbumPage) {
    val app = LocalContext.current.app
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryButton("Lire", Icons.Rounded.PlayArrow, { app.player.play(page.tracks) }, Modifier.weight(1f))
        GlassButton("Aléatoire", Icons.Rounded.Shuffle, Modifier.weight(1f)) { app.player.play(page.tracks, shuffle = true) }
    }
}

/** En haut à droite : aimer tout l'album (cœur) et le menu de l'album. */
@Composable
private fun LikeAndMore(page: AlbumPage, onMore: () -> Unit) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val tracks = page.tracks
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    val allLiked = tracks.isNotEmpty() && tracks.all { it.path in liked }
    var confirmUnlike by remember { mutableStateOf(false) }

    fun setLiked(on: Boolean) = scope.launch {
        runCatching { tracks.filter { (it.path in liked) != on }.forEach { app.repository.setLiked(it, on) } }
            .onSuccess { nav.toast(if (on) "Album ajouté aux titres aimés" else "Album retiré des titres aimés") }
            .onFailure { nav.toast(it.readable()) }
    }

    Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassRound(
            if (allLiked) Glyphs.Liked else Glyphs.Like, if (allLiked) "Retirer des titres aimés" else "Aimer l'album",
            tint = if (allLiked) Rm.colors.accentText else Rm.colors.label,
        ) { if (allLiked) confirmUnlike = true else setLiked(true) }
        GlassRound(Icons.Rounded.MoreHoriz, "Plus d'options", onClick = onMore)
    }

    if (confirmUnlike) {
        RmDialog(
            "Retirer l'album des titres aimés ?", onDismiss = { confirmUnlike = false },
            confirm = "Retirer", danger = true,
            onConfirm = { confirmUnlike = false; setLiked(false) },
        ) {
            Text(
                "Les ${tracks.size} titres de « ${page.album.title} » ne seront plus dans vos titres aimés.",
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Bouton secondaire en verre (la pastille de la barre d'onglets). */
@Composable
internal fun GlassButton(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(50.dp).glassPill(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Rm.colors.label, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Rm.colors.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
internal fun GlassRound(icon: ImageVector, description: String, tint: Color = Rm.colors.label, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).glassPill(CircleShape).clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(19.dp)) }
}

// ─── Morceaux et pied de page ───

@Composable
private fun DiscHeader(disc: Int, count: Int) {
    val c = Rm.colors
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Album, null, tint = c.accentText, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            "DISQUE $disc", color = c.accentText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
        )
        Spacer(Modifier.width(8.dp))
        Text(plural(count.toLong(), "titre", "titres"), color = c.secondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Sortie et label (lus dans les tags des fichiers), puis les notes de l'album. */
@Composable
private fun AlbumFooter(album: Album, tracks: List<Track>) {
    val c = Rm.colors
    val info = remember(tracks) { releaseInfo(tracks) }
    val released = info.date?.let { "Sorti le ${it.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRANCE))}" }
        ?: album.year?.let { "Sorti en $it" }
    val lines = listOfNotNull(released, info.label?.let { "Label : $it" }, info.copyright)
    if (lines.isEmpty() && album.notes.isNullOrBlank()) return
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
        lines.forEach { Text(it, color = c.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 1.dp)) }
        album.notes?.takeIf { it.isNotBlank() }?.let {
            Text(
                "À PROPOS", color = c.accentText, modifier = Modifier.padding(top = 22.dp, bottom = 6.dp),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
            )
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
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pickPlaylist by remember { mutableStateOf(false) }

    fun close(then: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); then() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Rm.colors.bar, dragHandle = null) {
        Column(Modifier.padding(bottom = 28.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(album.cover, album.title, Modifier.size(56.dp), RoundedCornerShape(8.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(album.artist, plural(tracks.size.toLong(), "titre", "titres")).joinToString(" · "),
                        color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!pickPlaylist) {
                Grouped {
                    MenuRow("Lire ensuite", Icons.Rounded.SubdirectoryArrowRight) {
                        app.player.playNext(tracks); close { nav.toast("L'album sera lu ensuite") }
                    }
                    Separator(start = 52.dp)
                    MenuRow("Ajouter à la file d'attente", Icons.AutoMirrored.Rounded.QueueMusic) {
                        app.player.addToQueue(tracks); close { nav.toast("Album ajouté à la file d'attente") }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Grouped {
                    MenuRow("Ajouter à une playlist…", Icons.AutoMirrored.Rounded.PlaylistAdd) { pickPlaylist = true }
                    if (album.artistId != null) {
                        Separator(start = 52.dp)
                        MenuRow("Voir l'artiste", Icons.Rounded.Person) { close { nav.open(ArtistRoute(album.libraryId, album.artistId)) } }
                    }
                }
            } else {
                PlaylistPicker(tracks, onDone = { message -> close { message?.let(nav::toast) } })
            }
        }
    }
}

private fun typeLabel(type: String): String = when (type.lowercase()) {
    "single" -> "Single"
    "ep" -> "EP"
    "compilation" -> "Compilation"
    else -> "Album"
}

internal fun fileSize(bytes: Long): String {
    val units = listOf("o", "Ko", "Mo", "Go", "To")
    var v = bytes.toDouble()
    var i = 0
    while (v >= 1000 && i < units.lastIndex) { v /= 1000; i++ }
    return if (v >= 100 || i == 0) "${v.toInt()} ${units[i]}" else "%.1f %s".format(Locale.FRANCE, v, units[i])
}
