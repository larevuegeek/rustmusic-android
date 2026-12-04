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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

object Glyphs {
    val Liked = Icons.Rounded.Favorite
    val Like = Icons.Rounded.FavoriteBorder
}

/** Égaliseur animé du morceau en cours (figé en pause). */
@Composable
fun NowPlayingBars(playing: Boolean, color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "bars")
    val durations = intArrayOf(420, 560, 380, 500)
    val heights = durations.mapIndexed { i, d ->
        val v by transition.animateFloat(
            initialValue = 0.25f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(d, delayMillis = i * 60), RepeatMode.Reverse), label = "bar$i",
        )
        v
    }
    Canvas(modifier) {
        val count = 4
        val gap = size.width * 0.12f
        val barW = (size.width - gap * (count - 1)) / count
        for (i in 0 until count) {
            val fraction = if (playing) heights[i] else floatArrayOf(0.45f, 0.8f, 0.35f, 0.6f)[i]
            val h = size.height * fraction
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2),
            )
        }
    }
}
