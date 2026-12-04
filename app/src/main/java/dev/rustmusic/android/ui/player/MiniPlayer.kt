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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import dev.rustmusic.android.ui.LocalHaze
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.frosted
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.theme.MonoFamily
import dev.rustmusic.android.ui.theme.Rm

/**
 * Le mini-lecteur flottant au-dessus des onglets, en verre dépoli teinté par la pochette :
 * toucher ou glisser vers le haut ouvre le lecteur.
 */
@Composable
fun MiniPlayer(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val player = LocalContext.current.app.player
    val state by player.state.collectAsStateWithLifecycle()
    val position by player.position.collectAsStateWithLifecycle()
    val track = state.current ?: return
    val c = Rm.colors
    val shape = RoundedCornerShape(18.dp)
    val art = rememberArtColors(track.thumbnailPath, track.album ?: track.title)

    Box(
        modifier
            .fillMaxWidth()
            .height(74.dp)
            .shadow(22.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .frosted(LocalHaze.current, c.bar, 0.55f)
            .background(Brush.horizontalGradient(listOf(art.top.copy(alpha = 0.62f), art.bottom.copy(alpha = 0.50f))))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.10f))), shape)
            .clickable(onClickLabel = "Ouvrir le lecteur", onClick = onOpen)
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, drag -> if (drag < -12) onOpen() }
            },
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp).align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
            Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.size(54.dp).coverShadow(RoundedCornerShape(11.dp), 8.dp), RoundedCornerShape(11.dp))
            Spacer(Modifier.width(12.dp))
            AnimatedContent(track, transitionSpec = { fadeIn() togetherWith fadeOut() }, modifier = Modifier.weight(1f), label = "mini") { t ->
                Column {
                    Text(
                        t.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    )
                    val q = t.quality()
                    val gold = c.gold
                    Text(
                        buildAnnotatedString {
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
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White)
                    .clickable(onClickLabel = if (state.isPlaying) "Pause" else "Lecture", role = Role.Button) { player.togglePlay() },
                contentAlignment = Alignment.Center,
            ) {
                if (state.isBuffering && !state.isPlaying) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Color(0xFF0B0D0C), strokeWidth = 2.dp)
                } else {
                    Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (state.isPlaying) "Pause" else "Lecture", tint = Color(0xFF0B0D0C), modifier = Modifier.size(26.dp))
                }
            }
            IconButton(onClick = { player.next() }, enabled = state.hasNext) {
                Icon(Icons.Rounded.SkipNext, "Suivant", tint = if (state.hasNext) Color.White else Color.White.copy(alpha = 0.35f), modifier = Modifier.size(28.dp))
            }
        }
        // Fine barre de progression en bas, dans le verre
        val fraction = if (state.durationMs > 0) (position.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f
        Box(
            Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp).padding(bottom = 2.dp).fillMaxWidth().height(2.dp)
                .clip(RoundedCornerShape(1.dp)).background(Color.White.copy(alpha = 0.14f)),
        ) {
            Box(Modifier.fillMaxWidth(fraction).height(2.dp).background(Color.White.copy(alpha = 0.9f)))
        }
    }
}
