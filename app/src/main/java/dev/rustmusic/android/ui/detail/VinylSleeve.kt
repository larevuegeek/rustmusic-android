package dev.rustmusic.android.ui.detail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.components.VinylDisc
import dev.rustmusic.android.ui.components.coverShadow

/**
 * Une pochette posée devant son disque (album, playlist, mix, genre) : le vinyle dépasse à droite,
 * sort davantage et tourne quand un titre de [tracks] est en lecture (comme le lecteur plein
 * écran). [label] : l'étiquette du disque.
 */
@Composable
internal fun VinylSleeve(
    tracks: List<Track>, size: Dp,
    label: @Composable (Modifier) -> Unit,
    art: @Composable (Modifier) -> Unit,
) {
    // Seuls le morceau en cours et la lecture comptent : pas de recomposition à chaque événement du
    // lecteur, et la liste n'est parcourue que quand le morceau change
    val player = LocalContext.current.app.player
    val playing by player.current.collectAsStateWithLifecycle()
    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()
    val playingId = playing?.id
    val current = remember(tracks, playingId) { playingId != null && tracks.any { it.id == playingId } }
    val spinning = current && isPlaying
    val out by animateFloatAsState(if (current) 0.34f else 0.16f, spring(dampingRatio = 0.8f, stiffness = 120f), label = "vinylOut")
    val angle = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        while (spinning) angle.animateTo(angle.value + 360f, tween(4000, easing = LinearEasing))
    }
    val shape = RoundedCornerShape(14.dp)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        VinylDisc(
            size - 10.dp,
            Modifier.graphicsLayer { translationX = size.toPx() * out; rotationZ = angle.value },
            labelFraction = 0.34f, hole = 6.dp, holeColor = Color(0xFF0B0C0C), label = label,
        )
        Box(Modifier.fillMaxSize().coverShadow(shape, 28.dp).clip(shape)) { art(Modifier.fillMaxSize()) }
    }
}
