package dev.rustmusic.android.ui.mixes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Mix
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily

/** Icône d'un mix sans pochette. */
private fun mixIcon(kind: String): ImageVector = when (kind) {
    "oublies" -> Icons.Rounded.History
    "hires" -> Icons.Rounded.GraphicEq
    "hasard" -> Icons.Rounded.Shuffle
    "perso" -> Icons.Rounded.AutoAwesome
    else -> Icons.Rounded.Album
}

/**
 * Carte de mix, comme sur le bureau : mosaïque des pochettes du tirage, voile sombre teinté de la
 * couleur du mix, étiquette et titre en bas, bouton de lecture vert.
 */
@Composable
fun MixCard(mix: Mix, onPlay: () -> Unit, modifier: Modifier = Modifier, width: Dp? = 164.dp, onClick: () -> Unit) {
    val ink = remember(mix.hue) { Color.hsv(mix.hue, 0.35f, 0.97f) }
    val tint = remember(mix.hue) { Color.hsv(mix.hue, 0.6f, 0.22f) }
    val shape = RoundedCornerShape(20.dp)
    val c = Rm.colors
    Column(if (width != null) modifier.width(width) else modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .clickable(onClick = onClick),
        ) {
            if (mix.covers.isNotEmpty()) {
                Mosaic(mix.covers, mix.title, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
            } else {
                Box(
                    Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.hsv(mix.hue, 0.45f, 0.34f), Color.hsv(mix.hue, 0.55f, 0.12f)))),
                    contentAlignment = Alignment.Center,
                ) { Icon(mixIcon(mix.kind), null, tint = ink.copy(alpha = 0.5f), modifier = Modifier.size(56.dp)) }
            }
            // Voile : la couleur du mix en haut, presque noir en bas pour le titre
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to tint.copy(alpha = 0.10f), 0.40f to tint.copy(alpha = 0.30f), 1f to Color(0xF2060807)),
                ),
            )
            Box(Modifier.fillMaxSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))), shape))
            Box(
                Modifier.align(Alignment.TopEnd).padding(10.dp).size(38.dp).clip(CircleShape).background(c.accent)
                    .clickable(onClickLabel = stringResource(R.string.mix_play), role = Role.Button, onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.mix_play), tint = c.onAccent, modifier = Modifier.size(22.dp)) }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 12.dp, bottom = 13.dp)) {
                Text(mix.tag, style = MonoStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.08.em), color = ink, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                BasicText(
                    mix.title,
                    style = TextStyle(color = Color.White, fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, lineHeight = 1.05.em, letterSpacing = (-0.03).em),
                    maxLines = if (' ' in mix.title.trim()) 2 else 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 23.sp),
                )
            }
        }
        Text(
            mix.subtitle, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
    }
}

/**
 * Ce qu'on dit d'un tirage sous sa tuile : pochettes, artistes principaux (et s'il y en a
 * d'autres), nombre de titres et durée totale. Les textes se font à l'affichage, dans la langue
 * de l'app : [artistsText], [metaText].
 */
data class MixPreview(val covers: List<String>, val artists: List<String>, val moreArtists: Boolean, val count: Int, val duration: Double)

fun mixPreview(tracks: List<Track>): MixPreview {
    val covers = tracks.mapNotNull { it.thumbnailPath }.distinct().take(4)
    val head = tracks.mapNotNull { it.artist?.takeIf(String::isNotBlank) }.groupingBy { it }.eachCount()
        .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
    return MixPreview(covers, head.take(3).map { it.key }, head.size > 3, tracks.size, tracks.sumOf { it.duration ?: 0.0 })
}

/** « Miles Davis, Bill Evans et d'autres ». */
@Composable
internal fun MixPreview.artistsText(): String {
    val names = artists.joinToString(", ")
    return if (moreArtists) stringResource(R.string.mix_artists_more, names) else names
}

/** « 25 titres · 1 h 42 min ». */
@Composable
internal fun MixPreview.metaText(): String = "${plural(R.plurals.mix_tracks, count)} · ${formatLongDuration(duration)}"

/** Voile du bas d'une tuile : la teinte du mix monte depuis le bas (comme le bureau). */
private fun mixVeil(hue: Float): Brush {
    val tint = Color.hsv(hue, 0.6f, 0.17f)
    return Brush.verticalGradient(0f to tint.copy(alpha = 0f), 0.30f to tint.copy(alpha = 0f), 0.66f to tint.copy(alpha = 0.72f), 1f to tint.copy(alpha = 0.96f))
}

private fun mixInk(hue: Float) = Color.hsv(hue, 0.32f, 0.98f)

/** L'image d'un mix : mosaïque du tirage, sinon des pochettes prévues, sinon sa couleur et son icône. */
@Composable
private fun MixArt(mix: Mix, covers: List<String>, modifier: Modifier) {
    if (covers.isNotEmpty()) Mosaic(covers, mix.title, modifier, RoundedCornerShape(0.dp))
    else Box(
        modifier.background(Brush.linearGradient(listOf(Color.hsv(mix.hue, 0.45f, 0.34f), Color.hsv(mix.hue, 0.55f, 0.12f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(mixIcon(mix.kind), null, tint = mixInk(mix.hue).copy(alpha = 0.5f), modifier = Modifier.size(52.dp)) }
}

@Composable
private fun PlayDisc(size: Dp, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    Box(
        modifier.size(size).shadow(10.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black).clip(CircleShape).background(c.accent)
            .clickable(onClickLabel = stringResource(R.string.mix_play), role = Role.Button, onClick = onPlay),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.PlayArrow, stringResource(R.string.mix_play), tint = c.onAccent, modifier = Modifier.size(size * 0.55f)) }
}

@Composable
private fun MoreDisc(onMenu: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClickLabel = stringResource(R.string.mix_actions), role = Role.Button, onClick = onMenu),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.MoreHoriz, stringResource(R.string.mix_actions), tint = Color.White, modifier = Modifier.size(18.dp)) }
}

/** Tuile de l'onglet Mix : mosaïque du tirage, voile teinté, étiquette et titre, lecture ; dessous, artistes et durée. */
@Composable
internal fun MixTile(mix: Mix, draw: List<Track>?, modifier: Modifier, onPlay: () -> Unit, onMenu: () -> Unit, onOpen: () -> Unit) {
    val c = Rm.colors
    val preview = remember(draw) { draw?.takeIf { it.isNotEmpty() }?.let(::mixPreview) }
    val shape = RoundedCornerShape(20.dp)
    val ink = remember(mix.hue) { mixInk(mix.hue) }
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape).clickable(onClick = onOpen),
        ) {
            MixArt(mix, preview?.covers ?: mix.covers, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(mixVeil(mix.hue)))
            Box(Modifier.fillMaxSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))), shape))
            MoreDisc(onMenu, Modifier.align(Alignment.TopEnd).padding(8.dp))
            val eyebrow = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.12.em)
            if (mix.decade != null) {
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 10.dp)) {
                    Text(stringResource(R.string.mix_decade_eyebrow), color = ink, style = eyebrow, maxLines = 1)
                    Text(
                        "%02d".format(if (mix.decade in 1910..1999) mix.decade % 100 else mix.decade),
                        color = Color.White,
                        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.Black, fontSize = if (mix.decade in 1910..1999) 44.sp else 34.sp, lineHeight = 44.sp, letterSpacing = (-0.04).em),
                    )
                }
            } else {
                val longest = remember(mix.title) { mix.title.split(' ').maxOf { it.length }.coerceAtLeast(1) }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 60.dp, bottom = 13.dp)) {
                    Text(mix.tag, color = ink, style = eyebrow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    BasicText(
                        mix.title,
                        style = TextStyle(color = Color.White, fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, lineHeight = 1.05.em, letterSpacing = (-0.03).em),
                        maxLines = if (' ' in mix.title.trim()) 2 else 1,
                        // Le mot le plus long doit tenir sur une ligne : jamais « Alternativ / e Rock »
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = (120f / (longest * 0.66f)).coerceIn(12f, 21f).sp),
                    )
                }
            }
            PlayDisc(40.dp, onPlay, Modifier.align(Alignment.BottomEnd).padding(10.dp))
        }
        Spacer(Modifier.height(9.dp))
        if (preview != null) {
            Text(preview.artistsText(), color = c.soft, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
            Text(preview.metaText(), color = c.secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), maxLines = 1, modifier = Modifier.padding(top = 2.dp, start = 2.dp))
        } else {
            Text(stringResource(if (draw == null) R.string.mix_drawing else R.string.mix_not_enough_tracks), color = c.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 2.dp))
        }
    }
}

/** Mix en bandeau (« Au hasard ») : petite mosaïque, texte, lecture. */
@Composable
internal fun MixBanner(mix: Mix, draw: List<Track>?, modifier: Modifier, onPlay: () -> Unit, onMenu: () -> Unit, onOpen: () -> Unit) {
    val c = Rm.colors
    val preview = remember(draw) { draw?.takeIf { it.isNotEmpty() }?.let(::mixPreview) }
    val shape = RoundedCornerShape(20.dp)
    val ink = remember(mix.hue) { mixInk(mix.hue) }
    Box(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.horizontalGradient(listOf(Color.hsv(mix.hue, 0.55f, 0.24f).copy(alpha = 0.85f), Color.hsv(mix.hue, 0.5f, 0.12f).copy(alpha = 0.6f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))), shape)
            .clickable(onClick = onOpen).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MixArt(mix, preview?.covers ?: mix.covers, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(mix.tag, color = ink, style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.12.em), maxLines = 1)
                Text(mix.title, color = Color.White, style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, letterSpacing = (-0.03).em), maxLines = 1)
                Text(preview?.let { "${mix.subtitle} · ${it.metaText()}" } ?: mix.subtitle, color = c.soft, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            MoreDisc(onMenu)
            Spacer(Modifier.width(8.dp))
            PlayDisc(44.dp, onPlay)
        }
    }
}
