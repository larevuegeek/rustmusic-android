package dev.rustmusic.android.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.theme.Rm

/**
 * Fond des onglets : noir profond, avec une lueur très discrète en haut. Sans lecture elle est
 * verte ; pendant l'écoute elle prend, en fondu, la couleur de la pochette du morceau.
 * Limitée à la taille d'un téléphone pour que la tablette reste sombre.
 */
@Composable
fun AmbientGlow() {
    if (!Rm.colors.isDark) return
    val player = LocalContext.current.app.player
    val state by player.state.collectAsStateWithLifecycle()
    val track = state.current
    val art = rememberArtColors(track?.thumbnailPath, track?.album ?: track?.title ?: "")
    // La couleur de la pochette, ravivée (rememberArtColors l'assombrit pour le lecteur)
    val target = if (track != null) lerp(art.top, Color.White, 0.08f) else Rm.colors.accent
    val color by animateColorAsState(target, tween(900), label = "ambient")
    val strength by animateFloatAsState(if (track != null) 0.22f else 0.09f, tween(900), label = "strength")
    Box(
        Modifier.fillMaxSize().drawBehind {
            val unit = minOf(size.width, 420.dp.toPx())
            fun glow(alpha: Float, center: Offset, radius: Float) =
                drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center, radius), radius, center)
            glow(strength, Offset(unit * 0.15f, 0f), unit * 1.05f)
            glow(strength * 0.55f, Offset(size.width, unit * 0.35f), unit * 0.8f)
        },
    )
}
