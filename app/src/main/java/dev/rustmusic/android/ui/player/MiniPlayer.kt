package dev.rustmusic.android.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.LocalHaze
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.components.frosted
import dev.rustmusic.android.ui.components.progressRing
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.theme.MonoFamily
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm

/**
 * Le mini-lecteur flottant au-dessus des onglets, en verre dépoli teinté par la pochette :
 * toucher ou glisser vers le haut ouvre le lecteur. [embedded] : la version des grands écrans,
 * posée dans la barre d'onglets (sans verre à elle), pochette ronde.
 */
@Composable
fun MiniPlayer(onOpen: () -> Unit, modifier: Modifier = Modifier, embedded: Boolean = false) {
    val player = LocalContext.current.app.player
    // Le morceau et sa durée seulement : lecture, pause et file ne recomposent que les boutons
    val current by player.current.collectAsStateWithLifecycle()
    val durationMs by player.select { it.durationMs }
    // La position change quatre fois par seconde : lue seulement là où elle sert (temps, anneau),
    // pour ne pas recomposer tout le mini-lecteur à chaque fois
    val position = player.position.collectAsStateWithLifecycle()
    val track = current ?: return
    val c = Rm.colors
    // Dans la barre, un arrondi doux pour l'effet du toucher : une découpe en capsule rognerait les coins de la pochette
    val shape = RoundedCornerShape(if (embedded) 14.dp else 18.dp)
    val artShape = RoundedCornerShape(if (embedded) 10.dp else 11.dp)
    val art = rememberArtColors(track.thumbnailPath, track.album ?: track.title)
    val output by player.output.collectAsStateWithLifecycle()

    Box(
        modifier
            .testTag("mini-player")
            .fillMaxWidth()
            .then(
                if (embedded) Modifier.fillMaxHeight().clip(shape)
                else Modifier
                    .height(74.dp)
                    .shadow(22.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .frosted(LocalHaze.current, c.bar, 0.55f)
                    // Les couleurs de la pochette, en fondu, lues au dessin
                    .drawBehind { drawRect(Brush.horizontalGradient(listOf(art.top.copy(alpha = 0.62f), art.bottom.copy(alpha = 0.50f)))) }
                    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.10f))), shape),
            )
            .clickable(onClickLabel = stringResource(R.string.player_open), onClick = onOpen)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, drag -> if (drag < -12) onOpen() }
            },
    ) {
        Row(Modifier.fillMaxWidth().padding(start = if (embedded) 4.dp else 10.dp, end = if (embedded) 4.dp else 6.dp).align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Artwork(
                track.thumbnailPath, track.album ?: track.title,
                Modifier.size(if (embedded) 44.dp else 54.dp).coverShadow(artShape, 8.dp), artShape,
            )
            Spacer(Modifier.width(12.dp))
            AnimatedContent(track, transitionSpec = { fadeIn() togetherWith fadeOut() }, modifier = Modifier.weight(1f), label = "mini") { t ->
                Column {
                    Text(
                        t.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    )
                    val q = t.quality()
                    val gold = c.gold
                    val accentText = c.accentText
                    val onDevice = output?.let { stringResource(R.string.player_on_device, it.name) }
                    Text(
                        buildAnnotatedString {
                            onDevice?.let { withStyle(SpanStyle(color = accentText)) { append(it) }; append(" · ") }
                            append(t.artist ?: "")
                            if (q?.hiRes == true) {
                                if (t.artist != null) append(" · ")
                                withStyle(SpanStyle(color = gold, fontFamily = MonoFamily)) { append(q.label.uppercase()) }
                            }
                        },
                        color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (durationMs > 0) MiniTime(durationMs, Modifier.testTag("mini-time").padding(start = 10.dp, end = if (embedded) 14.dp else 8.dp))
            MiniButtons(position, durationMs)
            // Grand écran : le choix de sortie et le volume de l'appareil, au bout de la barre
            if (embedded) {
                Spacer(Modifier.width(4.dp))
                val openOutput = rememberOutputPicker()
                val remote = output != null
                IconButton(onClick = openOutput) {
                    Icon(outputIcon(remote), stringResource(R.string.player_listen_on), tint = if (remote) c.accentText else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(21.dp))
                }
                VolumeControl(remote, Modifier.padding(end = 12.dp))
            }
        }
    }
}

/**
 * Lecture et suivant : l'anneau de l'avancée autour du disque de lecture (lu au dessin), puis le
 * bouton suivant. Eux seuls suivent lecture, chargement et file.
 */
@Composable
private fun MiniButtons(position: State<Long>, durationMs: Long) {
    val player = LocalContext.current.app.player
    val state by player.select { Triple(it.isPlaying, it.isBuffering, it.hasNext) }
    val (playing, buffering, hasNext) = state
    // L'avancée du morceau, en anneau d'accent autour du bouton
    Box(
        Modifier.size(54.dp).progressRing(
            fraction = { if (durationMs > 0) (position.value.toFloat() / durationMs).coerceIn(0f, 1f) else 0f },
            color = Rm.colors.accent, trackColor = Color.White.copy(alpha = 0.14f),
        ),
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseDisc(
            playing, buffering, iconSize = 26.dp, spinnerSize = 20.dp, spinnerStroke = 2.dp,
            modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White)
                .clickable(onClickLabel = playLabel(playing), role = Role.Button) { player.togglePlay() },
        )
    }
    IconButton(onClick = { player.next() }, enabled = hasNext) {
        Icon(Icons.Rounded.SkipNext, stringResource(R.string.player_next), tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.35f), modifier = Modifier.size(28.dp))
    }
}

/** Le temps écoulé (à la seconde : une recomposition par seconde) et la durée, en chiffres de la police à chasse fixe. */
@Composable
private fun MiniTime(durationMs: Long, modifier: Modifier) {
    val seconds by LocalContext.current.app.player.seconds.collectAsStateWithLifecycle()
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.92f))) { append(formatTime(seconds.toDouble())) }
            withStyle(SpanStyle(color = Color.White.copy(alpha = 0.45f))) { append(" / " + formatTime(durationMs / 1000.0)) }
        },
        style = MonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium), maxLines = 1, modifier = modifier,
    )
}
