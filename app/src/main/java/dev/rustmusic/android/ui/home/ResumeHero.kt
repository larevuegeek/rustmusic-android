package dev.rustmusic.android.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.RecentFile
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.BlurredCard
import dev.rustmusic.android.ui.components.BlurredCardButton
import dev.rustmusic.android.ui.components.BlurredCardHead
import dev.rustmusic.android.ui.components.BlurredCardVeil
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlin.math.roundToInt

/**
 * « Reprendre l'écoute » : grande carte en verre sur la pochette floutée (comme la 0.5),
 * titre en grand, progression, bouton vert.
 */
@Composable
internal fun ResumeHero(last: RecentFile, modifier: Modifier, wide: Boolean, onResume: () -> Unit) {
    val player = LocalContext.current.app.player
    val currentPath by player.currentPath.collectAsStateWithLifecycle()
    // Lues seulement par le temps (chaque seconde) et par la barre (au placement) : la carte
    // elle-même ne se recompose pas à chaque tic de la position
    val live = player.position.collectAsStateWithLifecycle()
    val seconds = player.seconds.collectAsStateWithLifecycle()
    val duration = last.duration ?: 0.0
    // Si cette écoute est celle du lecteur, sa position réelle (à la seconde) plutôt que celle du serveur
    val loaded = currentPath == last.path
    val bound = duration.coerceAtLeast(0.0)
    val position: () -> Double = { (if (loaded) seconds.value.toDouble() else last.lastPosition).coerceIn(0.0, bound) }
    val fraction: () -> Float = {
        val exact = (if (loaded) live.value / 1000.0 else last.lastPosition).coerceIn(0.0, bound)
        if (duration > 0) (exact / duration).toFloat().coerceIn(0f, 1f) else 0f
    }
    val title = last.title ?: last.path.substringAfterLast('/')
    val seed = last.album ?: title
    BlurredCard(
        last.thumbnailPath, seed, onResume,
        modifier.then(if (wide) Modifier.height(212.dp) else Modifier),
        onClickLabel = stringResource(R.string.browse_home_resume_label),
        // En grand, le voile est plus dense : le texte y passe sur les parties claires de la pochette
        veil = if (wide) listOf(Color(0x8C0A0C0B), Color(0xB30A0C0B), Color(0xD90A0C0B)) else BlurredCardVeil,
    ) {
        if (wide) WideResume(last, title, position, duration, fraction, onResume)
        else Column(Modifier.padding(16.dp)) {
            BlurredCardHead(
                art = { m -> Artwork(last.thumbnailPath, seed, m.coverShadow(RoundedCornerShape(14.dp), 16.dp), RoundedCornerShape(14.dp)) },
                kicker = { Overline(stringResource(R.string.browse_home_resume_kicker), letterSpacing = 0.16.em) },
                title = title,
                subtitle = listOfNotNull(last.artist, last.album).joinToString(" · "),
            )
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TimeText(position, Color.White.copy(alpha = 0.7f), MonoStyle.copy(fontSize = 11.sp))
                Box(Modifier.padding(horizontal = 10.dp).weight(1f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                    Box(Modifier.fillWidthOf(fraction).clip(CircleShape).background(Color.White))
                }
                Text(formatTime(duration), color = Color.White.copy(alpha = 0.7f), style = MonoStyle.copy(fontSize = 11.sp))
            }
            Spacer(Modifier.height(14.dp))
            BlurredCardButton(stringResource(R.string.browse_home_resume), stringResource(R.string.browse_home_resume_label), onResume)
        }
    }
}

/**
 * La reprise des grands écrans, à côté des raccourcis : la pochette sur toute la hauteur, le titre
 * en grand, et en bas le bouton avec la progression et le temps.
 */
@Composable
private fun WideResume(last: RecentFile, title: String, position: () -> Double, duration: Double, fraction: () -> Float, onResume: () -> Unit) {
    val c = Rm.colors
    Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Artwork(
            last.thumbnailPath, last.album ?: title,
            Modifier.fillMaxHeight().aspectRatio(1f).coverShadow(RoundedCornerShape(16.dp), 18.dp), RoundedCornerShape(16.dp),
        )
        Spacer(Modifier.width(22.dp))
        Column(Modifier.weight(1f).fillMaxHeight().padding(vertical = 4.dp)) {
            Overline(stringResource(R.string.browse_home_resume_kicker), color = Color.White.copy(alpha = 0.62f), letterSpacing = 0.16.em)
            Spacer(Modifier.height(8.dp))
            Text(
                title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 31.sp, letterSpacing = (-0.03).em),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                listOfNotNull(last.artist, last.album).joinToString(" · "),
                color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlurredCardButton(stringResource(R.string.browse_home_resume), stringResource(R.string.browse_home_resume_label), onResume)
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    WideTime(position, duration)
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))) {
                        Box(Modifier.fillWidthOf(fraction).clip(CircleShape).background(c.accent))
                    }
                }
            }
        }
    }
}

/** Le temps écoulé, seul recomposé à chaque seconde. */
@Composable
private fun TimeText(position: () -> Double, color: Color, style: TextStyle) =
    Text(formatTime(position()), color = color, style = style)

/** « 1:23 / 4:56 » des grands écrans, seul recomposé à chaque seconde. */
@Composable
private fun WideTime(position: () -> Double, duration: Double) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.92f))) { append(formatTime(position())) }
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.45f))) { append(" / " + formatTime(duration)) }
        },
        style = MonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    )
}

/**
 * La part [fraction] de la largeur et toute la hauteur, comme `fillMaxWidth(fraction).fillMaxHeight()`,
 * mais la part n'est lue qu'au placement : la progression avance sans recomposer.
 */
private fun Modifier.fillWidthOf(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val width = if (constraints.hasBoundedWidth) (constraints.maxWidth * fraction()).roundToInt().coerceIn(constraints.minWidth, constraints.maxWidth) else constraints.minWidth
    val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
    val placeable = measurable.measure(Constraints.fixed(width, height))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
