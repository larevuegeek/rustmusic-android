package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.components.ContentWidth
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Loaded
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.Toolbar
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.sortedByKey
import dev.rustmusic.android.ui.components.vinylLabel
import dev.rustmusic.android.ui.theme.Rm

/** Les tris d'une liste de titres ; le premier garde l'ordre de la liste. */
internal enum class TrackSort { Order, Title, Artist, Album, Duration }

internal fun sortLabel(s: TrackSort, orderLabel: String): String = when (s) {
    TrackSort.Order -> orderLabel
    TrackSort.Title -> str(R.string.browse_sort_title)
    TrackSort.Artist -> str(R.string.browse_sort_artist)
    TrackSort.Album -> str(R.string.browse_sort_album)
    TrackSort.Duration -> str(R.string.browse_sort_duration)
}

/**
 * Les éléments dans l'ordre [sort], chacun lu comme le titre [track]. [title] : la clé du tri par
 * titre (en minuscules par défaut).
 */
internal fun <T> List<T>.sortedFor(sort: TrackSort, title: (Track) -> String = { it.title.lowercase() }, track: (T) -> Track): List<T> = when (sort) {
    TrackSort.Order -> this
    // Les clés (en minuscules) sont calculées une fois par titre, pas à chaque comparaison
    TrackSort.Title -> sortedByKey { title(track(it)) }
    TrackSort.Artist -> sortedByKey(ArtistAlbumNumber) { val t = track(it); Triple(t.artist?.lowercase() ?: "", t.album?.lowercase() ?: "", t.trackNumber ?: 0) }
    TrackSort.Album -> sortedByKey(AlbumDiscNumber) { val t = track(it); Triple(t.album?.lowercase() ?: "", t.discNumber, t.trackNumber ?: 0) }
    TrackSort.Duration -> sortedByDescending { track(it).duration ?: 0.0 }
}

private val ArtistAlbumNumber = compareBy<Triple<String, String, Int>>({ it.first }, { it.second }, { it.third })
private val AlbumDiscNumber = compareBy<Triple<String, Int, Int>>({ it.first }, { it.second }, { it.third })

/**
 * Page d'une liste de titres (playlist, titres aimés, mix) : la pochette devant son disque sur le
 * fond flouté, titre, lecture, tri et titres. [onRemove] reçoit le titre et sa position d'origine.
 */
@Composable
internal fun TrackCollection(
    title: String,
    loaded: Loaded<List<Track>>,
    kind: String?,
    description: String? = null,
    color: Color = Rm.colors.accent,
    emptyTitle: String = stringResource(R.string.browse_collection_empty_title),
    emptyMessage: String = stringResource(R.string.browse_collection_empty_message),
    emptyIcon: ImageVector = Icons.Rounded.MusicOff,
    orderLabel: String = stringResource(R.string.browse_collection_order),
    actions: @Composable (() -> Unit)? = null,
    onRemove: ((Track, Int) -> Unit)? = null,
    art: @Composable (Modifier, List<Track>) -> Unit,
) {
    val app = LocalContext.current.app
    val c = Rm.colors
    var sort by rememberSaveable { mutableStateOf(TrackSort.Order) }
    val tracks = (loaded.state as? Load.Ok)?.value.orEmpty()
    // La pochette du premier titre floutée, sinon une lueur de la couleur de la liste
    val cover = tracks.firstNotNullOfOrNull { it.thumbnailPath }
    val backdrop: @Composable (Modifier) -> Unit = { m ->
        if (cover != null) BlurredBackdrop(cover, title, m)
        else Box(m.background(Brush.verticalGradient(0f to color.copy(alpha = 0.38f), 1f to c.background)))
    }
    val sleeve: @Composable (Dp) -> Unit = { size ->
        VinylSleeve(tracks, size, label = { m -> Box(m.background(vinylLabel(color))) }, art = { m -> art(m, tracks) })
    }
    // Triés une fois, pas à chaque reconstruction de la liste ; chacun garde sa position d'origine
    val shown = remember(tracks, sort) { tracks.withIndex().toList().sortedFor(sort) { it.value } }
    val queue = remember(shown) { shown.map { it.value } }

    DetailScaffold(title, collapseAfter = 2, actions = actions) {
        if (ContentWidth.wide) item(key = "header", contentType = "poster") {
            val size = 272.dp
            PosterHeader(
                kicker = kind,
                title = title,
                backdrop = backdrop,
                art = { sleeve(size) },
                artTrail = size * 0.34f,
            ) {
                if (!description.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(description, color = c.soft, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (tracks.isNotEmpty()) {
                    Spacer(Modifier.height(if (description.isNullOrBlank()) 12.dp else 6.dp))
                    Text(tracksMeta(tracks), color = c.secondary, style = MaterialTheme.typography.bodyMedium)
                    PosterButtons(onPlay = { app.player.play(tracks) }, onShuffle = { app.player.play(tracks, shuffle = true) })
                }
            }
        } else item(key = "header", contentType = "hero") {
            DetailHero(
                kicker = kind,
                title = title,
                backdrop = backdrop,
                art = { sleeve(220.dp) },
                titleSize = 32.sp, longTitleSize = 26.sp, longAfter = 26, titleLines = 3,
            ) {
                if (!description.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(description, color = c.soft, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                if (tracks.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(tracksMeta(tracks), color = c.secondary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        loadItems(loaded) { list ->
            if (list.isEmpty()) {
                item { CollectionEmpty(emptyTitle, emptyMessage, emptyIcon, color) }
                return@loadItems
            }
            if (!ContentWidth.wide) item(key = "buttons", contentType = "buttons") {
                PlayShuffleButtons(onPlay = { app.player.play(list) }, onShuffle = { app.player.play(list, shuffle = true) })
            }
            val sorts = TrackSort.entries.map { sortLabel(it, orderLabel) }
            item(key = "toolbar", contentType = "toolbar") {
                Toolbar(
                    plural(R.plurals.browse_tracks, list.size), sortLabel(sort, orderLabel), sorts,
                    onSort = { sort = TrackSort.entries[it] }, grid = null, onGrid = {},
                )
            }
            @Composable
            fun TrackAt(i: Int, modifier: Modifier, divider: Boolean) {
                val (origin, t) = shown[i]
                TrackRow(
                    t, onClick = { app.player.play(queue, i) }, modifier = modifier,
                    divider = divider,
                    onRemove = onRemove?.let { remove -> { remove(t, origin) } },
                )
            }
            val key = { i: Int -> "${shown[i].value.id}#${shown[i].index}" }
            // Grand écran : sur deux colonnes, comme dans un livret, tant que la liste reste courte
            if (useBooklet(shown.size)) {
                booklet(shown.size, key) { i, m, last -> TrackAt(i, m, !last) }
            } else items(shown.size, key = key, contentType = { "track" }) { i -> TrackAt(i, Modifier, i < shown.lastIndex) }
        }
    }
}

/**
 * Liste vide : un rond teinté de la couleur de la liste, son icône et deux lignes. Plus discret que
 * l'[dev.rustmusic.android.ui.components.EmptyState] des onglets, il se pose sous un en-tête.
 */
@Composable
internal fun CollectionEmpty(title: String, message: String, icon: ImageVector, color: Color) {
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
internal fun ListArt(modifier: Modifier, tracks: List<Track>, color: Color, icon: ImageVector, seed: String) {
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
