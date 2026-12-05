package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.ui.components.BlurredArtwork
import dev.rustmusic.android.ui.theme.Rm

/** La pochette floutée derrière l'en-tête d'un album ou d'une playlist, fondue dans le fond de page. */
@Composable
fun BlurredBackdrop(cover: String?, seed: String, modifier: Modifier = Modifier) {
    val bg = Rm.colors.background
    Box(modifier) {
        BlurredArtwork(cover, seed, 70.dp, Modifier.fillMaxSize().graphicsLayer { alpha = 0.5f })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to bg.copy(alpha = 0.35f), 0.55f to bg.copy(alpha = 0.7f), 1f to bg)))
    }
}
