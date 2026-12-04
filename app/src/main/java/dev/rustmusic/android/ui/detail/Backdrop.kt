package dev.rustmusic.android.ui.detail

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.theme.Rm

/** La pochette floutée derrière l'en-tête d'un album ou d'une playlist, fondue dans le fond de page. */
@Composable
fun BlurredBackdrop(cover: String?, seed: String, modifier: Modifier = Modifier) {
    val bg = Rm.colors.background
    // Sans flou (Android < 12), on atténue davantage pour ne pas voir une image nette
    val strength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.5f else 0.22f
    Box(modifier) {
        Artwork(
            cover, seed,
            Modifier.fillMaxSize().graphicsLayer { alpha = strength }.blur(70.dp),
            RectangleShape,
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to bg.copy(alpha = 0.35f), 0.55f to bg.copy(alpha = 0.7f), 1f to bg)))
    }
}
