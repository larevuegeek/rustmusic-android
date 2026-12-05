package dev.rustmusic.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.theme.Rm

// ─── Albums ───

/** Pochette d'album avec son titre, son sous-titre (et l'année, toujours visible) et l'étiquette Hi-Res. */
@Composable
fun AlbumCard(
    title: String,
    subtitle: String?,
    cover: String?,
    modifier: Modifier = Modifier,
    width: Dp? = 150.dp,
    badge: Quality? = null,
    covers: List<String>? = null,
    onLongClick: (() -> Unit)? = null,
    /** Toujours visible après le sous-titre, qui se raccourcit à sa place. */
    year: Int? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .testTag("album-card")
            .then(if (width != null) Modifier.width(width) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        val art = Modifier.fillMaxWidth().aspectRatio(1f).coverShadow()
        if (covers != null) Mosaic(covers, title, art)
        else Artwork(cover, title, art)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
            if (subtitle != null) {
                Text(
                    subtitle, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (year != null) {
                Text(
                    (if (subtitle != null) " · " else "") + year, color = Rm.colors.secondary,
                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                )
            }
            if (badge?.hiRes == true) {
                Spacer(Modifier.width(6.dp))
                QualityTag(badge)
            }
        }
    }
}

/** Grille de pochettes (deux colonnes sur un téléphone), dans une LazyColumn. */
fun LazyListScope.albumGrid(albums: List<Album>, onOpen: (Album) -> Unit) {
    gridRows(
        albums, gridColumns(2, 170.dp), key = { row -> "row-" + row.joinToString { a -> a.id } },
        rowModifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp), spacing = 14.dp, contentType = "album-cells",
    ) { a, cell ->
        AlbumCard(a.title, a.artist, a.cover, width = null, badge = a.quality(), modifier = cell) { onOpen(a) }
    }
}

/** Album en liste : titre, « artiste · année » et Hi-Res ; nombre de titres et durée à droite. */
@Composable
fun AlbumListRow(a: Album, endPadding: Dp = 20.dp, onClick: () -> Unit) {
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
                Text(plural(R.plurals.comp_tracks, a.totalTracks), color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                if (a.totalDuration > 0) Text(formatLongDuration(a.totalDuration, compact = true), color = c.secondary.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), maxLines = 1)
            }
        }
    }
}

// ─── Artistes ───

/** Portrait rond d'un artiste, avec son liseré clair. */
@Composable
fun ArtistAvatar(a: Artist, modifier: Modifier) = ArtistPortrait(a.thumbnailPath, a.name, modifier)

/** Un artiste en galerie : grand avatar rond, nom et nombre de titres centrés. */
@Composable
fun ArtistCell(a: Artist, modifier: Modifier, onClick: () -> Unit) {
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
        Text(plural(R.plurals.comp_tracks, a.totalTracks), color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), maxLines = 1)
    }
}
