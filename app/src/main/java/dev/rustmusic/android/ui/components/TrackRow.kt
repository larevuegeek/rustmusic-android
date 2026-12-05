package dev.rustmusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm

/**
 * Une ligne de morceau. [number] remplace la pochette (pages d'album) ; le morceau en cours
 * est signalé par un égaliseur animé et un fond d'accent doux.
 */
@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    number: Int? = null,
    showArtist: Boolean = true,
    showArtwork: Boolean = true,
    subtitle: String? = null,
    divider: Boolean = true,
    /** Ligne complète : « artiste · album · année », durée et format à droite. */
    details: Boolean = false,
    /** Étiquette Hi-Res sous le titre (inutile sur un album où tous les titres se valent). */
    showQuality: Boolean = true,
    /** Ajoute « Retirer de la playlist » au menu du titre. */
    onRemove: (() -> Unit)? = null,
) {
    val nav = LocalNavigator.current
    val c = Rm.colors
    // Lecteur et favoris lus une fois pour l'écran : la ligne n'est recomposée que si son drapeau change
    val playback = LocalRowPlayback.current ?: rememberRowPlayback()
    val isCurrent by remember(playback, track.id) { derivedStateOf { playback.current.value?.id == track.id } }
    val liked by remember(playback, track.path) { derivedStateOf { track.path in playback.liked.value } }
    val alpha = if (track.isAvailable) 1f else 0.45f

    Column(modifier.fillMaxWidth().background(if (isCurrent && number != null) c.accentSoft else Color.Transparent)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .combinedClickable(onClick = onClick, onLongClick = { nav.trackMenu(track, onRemove) })
                .padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                number != null -> Box(Modifier.widthIn(min = 28.dp), contentAlignment = Alignment.CenterStart) {
                    if (isCurrent) RowBars(playback, c.accent, Modifier.size(15.dp))
                    else Text("$number", color = c.secondary, style = MonoStyle.copy(fontSize = 13.sp))
                }
                showArtwork -> Box(Modifier.size(46.dp)) {
                    Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.fillMaxSize(), RoundedCornerShape(6.dp))
                    if (isCurrent) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                            RowBars(playback, Color.White, Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = (if (isCurrent) c.accentText else c.label).copy(alpha = alpha),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val sub = subtitle ?: when {
                    details -> listOfNotNull(track.artist, track.album).joinToString(" · ").ifEmpty { null }
                    showArtist -> track.artist
                    else -> null
                }
                val q = track.quality()?.takeUnless { details || !showQuality }
                if (sub != null || q?.hiRes == true || (details && track.year != null)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        if (sub != null) {
                            Text(
                                sub, color = c.secondary.copy(alpha = alpha),
                                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        // L'année reste visible : c'est l'album qui se raccourcit
                        val year = track.year?.take(4)?.takeIf { details && it.isNotBlank() }
                        if (year != null) {
                            Text(
                                (if (sub != null) " · " else "") + year, color = c.secondary.copy(alpha = alpha),
                                style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            )
                        }
                        if (q?.hiRes == true) {
                            if (sub != null) Spacer(Modifier.width(6.dp))
                            QualityTag(q)
                        }
                    }
                }
            }
            if (liked) {
                Icon(Glyphs.Liked, stringResource(R.string.comp_liked), tint = c.accentText, modifier = Modifier.padding(start = 6.dp).size(15.dp))
            }
            if (details) {
                Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.End) {
                    track.duration?.let { Text(formatTime(it), color = c.secondary, style = MonoStyle.copy(fontSize = 12.sp)) }
                    FormatTag(track, Modifier.padding(top = 4.dp))
                }
            } else track.duration?.let {
                Text(formatTime(it), color = c.secondary, style = MonoStyle, modifier = Modifier.padding(start = 8.dp))
            }
            IconButton(onClick = { nav.trackMenu(track, onRemove) }) {
                Icon(Icons.Rounded.MoreHoriz, stringResource(R.string.comp_more_options), tint = c.secondary)
            }
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 20.dp), thickness = 1.dp, color = c.separator)
    }
}

/** L'égaliseur de la ligne en cours : lui seul suit lecture et pause. */
@Composable
private fun RowBars(playback: RowPlayback, color: Color, modifier: Modifier) {
    NowPlayingBars(playback.isPlaying.value, color, modifier)
}
