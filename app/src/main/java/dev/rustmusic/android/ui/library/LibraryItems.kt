package dev.rustmusic.android.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Genre
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.LikedRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.Navigator
import dev.rustmusic.android.ui.PlaylistRoute
import dev.rustmusic.android.ui.components.ArtistAvatar
import dev.rustmusic.android.ui.components.ArtistCell
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.GroupGrid
import dev.rustmusic.android.ui.components.LetterIndex
import dev.rustmusic.android.ui.components.LetterLayout
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.PlaylistSleeve
import dev.rustmusic.android.ui.components.VinylDisc
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.fallbackIcon
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.genreIconRes
import dev.rustmusic.android.ui.components.gridColumns
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.components.initial
import dev.rustmusic.android.ui.components.letterGroupedItems
import dev.rustmusic.android.ui.components.letterLayout
import dev.rustmusic.android.ui.components.subtitle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.parseColor

// Les lignes et vignettes de la bibliothèque : artistes, playlists, genres, boutons de barre.

// ─── Artistes ───

private const val ARTIST_COLUMNS = 3

/** Les colonnes de la galerie d'artistes : trois sur un téléphone, plus sur grand écran. */
internal fun artistColumns(): Int = gridColumns(ARTIST_COLUMNS, 130.dp)

/**
 * Les artistes (déjà triés) prêts à afficher, groupés par lettre si [grouped] : à calculer une
 * fois, dans un `remember`. [columns] : en galerie (avatars ronds), sinon null.
 */
internal fun artistLayout(sorted: List<Artist>, grouped: Boolean, columns: Int?): LetterLayout<Artist> = letterLayout(
    sorted, if (grouped) { a -> a.name.initial() } else null, columns,
    headerKey = { "h-$it" },
    rowKey = { row -> "ar-" + row.first().id },
    itemKey = { it.id },
)

/**
 * Les artistes en liste ou en galerie, selon [layout]. [index] apprend où commence chaque lettre,
 * pour l'alphabet du bord.
 */
internal fun LazyListScope.artistItems(
    layout: LetterLayout<Artist>, index: LetterIndex? = null, endPadding: Dp = 20.dp, onOpen: (Artist) -> Unit,
) = letterGroupedItems(
    layout, index, "artist",
    grid = GroupGrid(Modifier.fillMaxWidth().padding(start = 14.dp, end = endPadding - 6.dp, top = 6.dp, bottom = 6.dp)) { a, cell ->
        ArtistCell(a, cell) { onOpen(a) }
    },
) { a -> ArtistRow(a, endPadding) { onOpen(a) } }

/** Un artiste en liste : portrait rond, nom, albums et titres. */
@Composable
private fun ArtistRow(a: Artist, endPadding: Dp, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 20.dp, end = endPadding, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtistAvatar(a, Modifier.size(52.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(a.name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOf(plural(R.plurals.library_albums, a.totalAlbums), plural(R.plurals.library_tracks, a.totalTracks)).joinToString(" · "),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

// ─── Playlists ───

/** Les playlists en lignes simples, mosaïque à gauche (écran Playlists). */
internal fun LazyListScope.playlistItems(playlists: List<Playlist>, covers: Map<String, List<String>>, nav: Navigator) {
    if (playlists.isEmpty()) item {
        EmptyState(stringResource(R.string.library_empty_playlists_title), stringResource(R.string.library_empty_playlists_text), Icons.AutoMirrored.Rounded.QueueMusic)
    }
    items(playlists.size, key = { "pl-" + playlists[it].id }) { i ->
        val p = playlists[i]
        PlaylistRow(p.name, p.subtitle(), onClick = { nav.open(PlaylistRoute(p.id)) }) {
            Mosaic(
                covers["playlist:${p.id}"] ?: listOfNotNull(p.cover), p.name, Modifier.size(60.dp), RoundedCornerShape(10.dp),
                icon = p.fallbackIcon(),
            )
        }
    }
}

/** Ligne simple de l'écran Playlists ; sans [onClick], elle ouvre les titres aimés. */
@Composable
internal fun PlaylistRow(title: String, subtitle: String, onClick: (() -> Unit)? = null, art: @Composable () -> Unit) {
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
 * deux par ligne sur un téléphone, plus sur tablette. [width] : la largeur des rangées
 * ([rememberSleevesWidth]) ; connue, une rangée par élément (seules les rangées visibles sont
 * composées), sinon (tout premier affichage) toutes les pochettes d'un bloc, à la largeur mesurée.
 */
internal fun LazyListScope.playlistSleeves(playlists: List<Playlist>, covers: Map<String, List<String>>, likedSub: String, nav: Navigator, width: Dp?) {
    // « Titres aimés » (null), puis les playlists
    val entries: List<Playlist?> = listOf(null) + playlists
    if (width == null) item(key = "sleeves") {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp)) {
            val grid = SleeveGrid(maxWidth)
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                entries.chunked(grid.columns).forEach { row -> SleeveRow(row, grid, covers, likedSub, nav) }
            }
        }
    } else {
        val grid = SleeveGrid(width)
        val rows = entries.chunked(grid.columns)
        items(rows.size, key = { "sleeves-" + (rows[it].first()?.id ?: "liked") }, contentType = { "sleeves" }) { i ->
            Box(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = if (i == 0) 6.dp else 18.dp)) {
                SleeveRow(rows[i], grid, covers, likedSub, nav)
            }
        }
    }
    if (playlists.isEmpty()) item {
        EmptyState(stringResource(R.string.library_empty_other_playlists_title), stringResource(R.string.library_empty_playlists_text), Icons.AutoMirrored.Rounded.QueueMusic)
    }
}

/**
 * La largeur des rangées de pochettes dans la liste de [state] : celle qu'y mesurerait la boîte à
 * marges (20 dp à gauche, 8 à droite) ; null tant que la liste n'a pas été mesurée.
 */
@Composable
internal fun rememberSleevesWidth(state: LazyListState): Dp? {
    val listWidth by remember(state) { derivedStateOf { state.layoutInfo.viewportSize.width } }
    if (listWidth <= 0) return null
    return with(LocalDensity.current) { (listWidth - 20.dp.roundToPx() - 8.dp.roundToPx()).coerceAtLeast(0).toDp() }
}

/** Les mesures de la grille de pochettes pour une largeur [width] (marges déduites). */
private class SleeveGrid(width: Dp) {
    val columns = (width / 190.dp).toInt().coerceAtLeast(2)
    val cell = width / columns
    val sleeve = (cell - 12.dp) / 1.45f
}

/** Une rangée de pochettes ; null : « Titres aimés ». */
@Composable
private fun SleeveRow(row: List<Playlist?>, grid: SleeveGrid, covers: Map<String, List<String>>, likedSub: String, nav: Navigator) {
    val accent = Rm.colors.accent
    Row {
        row.forEach { p ->
            if (p == null) PlaylistSleeve(
                stringResource(R.string.library_liked_tracks), likedSub, accent, emptyList(), Modifier.width(grid.cell), sleeve = grid.sleeve, icon = Glyphs.Liked,
            ) { nav.open(LikedRoute) }
            else PlaylistSleeve(
                p.name,
                p.subtitle(),
                parseColor(p.color) ?: accent,
                covers["playlist:${p.id}"] ?: listOfNotNull(p.cover),
                Modifier.width(grid.cell), sleeve = grid.sleeve,
                icon = p.fallbackIcon(),
            ) { nav.open(PlaylistRoute(p.id)) }
        }
    }
}

/** Les playlists en liste : petite pochette d'où dépasse le disque, nom, titres et durée. */
internal fun LazyListScope.playlistRows(playlists: List<Playlist>, covers: Map<String, List<String>>, likedSub: String, nav: Navigator) {
    item(key = "pl-liked") {
        PlaylistRow(stringResource(R.string.library_liked_tracks), likedSub, null, Rm.colors.accent, emptyList(), Glyphs.Liked) { nav.open(LikedRoute) }
    }
    items(playlists.size, key = { "pl-" + playlists[it].id }) { i ->
        val p = playlists[i]
        PlaylistRow(
            p.name, p.subtitle(), p.duration.takeIf { it > 0 && !p.isSmart }?.let { formatLongDuration(it.toDouble(), compact = true) },
            parseColor(p.color) ?: Rm.colors.accent, covers["playlist:${p.id}"] ?: listOfNotNull(p.cover), p.fallbackIcon(),
        ) { nav.open(PlaylistRoute(p.id)) }
    }
    if (playlists.isEmpty()) item {
        EmptyState(stringResource(R.string.library_empty_other_playlists_title), stringResource(R.string.library_empty_playlists_text), Icons.AutoMirrored.Rounded.QueueMusic)
    }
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
        VinylDisc(size - 4.dp, color, Modifier.offset(x = size * 0.32f).align(Alignment.CenterStart))
        Box(Modifier.size(size).coverShadow(shape, 8.dp).clip(shape)) {
            if (covers.isNotEmpty()) Mosaic(covers, seed, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
            else Box(
                Modifier.fillMaxSize().background(Brush.linearGradient(listOf(lerp(color, Color.Black, 0.15f), lerp(color, Color.Black, 0.65f)))),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(size / 2.6f)) }
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
        }
    }
}

// ─── Genres ───

/** Un genre en liste : vignette à sa couleur avec son icône duotone, comptes, pochettes en pile. */
@Composable
internal fun GenreRow(g: Genre, onClick: () -> Unit) {
    val c = Rm.colors
    val hue = remember(g.name) { hueOf(g.name) }
    val shape = RoundedCornerShape(14.dp)
    // Fond et liseré à la teinte du genre, gardés d'une recomposition à l'autre
    val fill = remember(hue) { Brush.linearGradient(listOf(Color.hsv(hue, 0.42f, 0.26f), Color.hsv(hue, 0.35f, 0.10f))) }
    val rim = remember(hue) { Brush.verticalGradient(listOf(Color.hsv(hue, 0.30f, 0.95f).copy(alpha = 0.22f), Color.Transparent)) }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(56.dp).clip(shape)
                .background(fill)
                .border(1.dp, rim, shape),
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
                listOf(plural(R.plurals.library_albums, g.totalAlbums), plural(R.plurals.library_tracks, g.totalTracks)).joinToString(" · "),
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

// ─── Boutons de barre ───

/**
 * Lire et Aléatoire, compacts, au bout d'une barre : une pastille d'accent et une icône. À poser
 * dans la rangée de la barre (sans rangée à eux, pour rester centrés sur elle).
 */
@Composable
internal fun CompactPlayShuffle(playLabel: String, shuffleLabel: String, onPlay: () -> Unit, onShuffle: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(Rm.colors.accent).clickable(onClickLabel = playLabel, role = Role.Button, onClick = onPlay),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.PlayArrow, playLabel, tint = Rm.colors.onAccent, modifier = Modifier.size(22.dp)) }
    Box(
        Modifier.size(38.dp).clip(CircleShape).clickable(onClickLabel = shuffleLabel, role = Role.Button, onClick = onShuffle),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Shuffle, shuffleLabel, tint = Rm.colors.label, modifier = Modifier.size(21.dp)) }
}
