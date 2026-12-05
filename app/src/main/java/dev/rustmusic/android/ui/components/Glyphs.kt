package dev.rustmusic.android.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

object Glyphs {
    val Liked = Icons.Rounded.Favorite
    val Like = Icons.Rounded.FavoriteBorder
}

/** Durée d'une montée de chaque barre de l'égaliseur. */
private val BarDurations = intArrayOf(420, 560, 380, 500)

/** Les hauteurs figées de l'égaliseur en pause. */
private val PausedHeights = floatArrayOf(0.45f, 0.8f, 0.35f, 0.6f)

/**
 * Égaliseur animé du morceau en cours (figé en pause). Les hauteurs ne sont lues qu'au dessin :
 * l'animation ne recompose rien, et elle n'existe que pendant la lecture.
 */
@Composable
fun NowPlayingBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    if (playing) {
        val transition = rememberInfiniteTransition(label = "bars")
        val heights = BarDurations.mapIndexed { i, d ->
            transition.animateFloat(
                initialValue = 0.25f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(d, delayMillis = i * 60), RepeatMode.Reverse), label = "bar$i",
            )
        }
        Canvas(modifier) { drawBars(color) { heights[it].value } }
    } else {
        Canvas(modifier) { drawBars(color) { PausedHeights[it] } }
    }
}

private inline fun DrawScope.drawBars(color: Color, fraction: (Int) -> Float) {
    val count = 4
    val gap = size.width * 0.12f
    val barW = (size.width - gap * (count - 1)) / count
    for (i in 0 until count) {
        val h = size.height * fraction(i)
        drawRoundRect(
            color = color,
            topLeft = Offset(i * (barW + gap), size.height - h),
            size = Size(barW, h),
            cornerRadius = CornerRadius(barW / 2),
        )
    }
}
