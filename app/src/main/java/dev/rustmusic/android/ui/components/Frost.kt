package dev.rustmusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.rustmusic.android.ui.theme.Rm

/** Verre dépoli : flou du contenu qui défile dessous, teinté de [color]. */
@Composable
fun Modifier.frosted(state: HazeState, color: Color, tintAlpha: Float): Modifier {
    val style = remember(color, tintAlpha) {
        HazeBlurStyle {
            blurRadius(28.dp)
            noiseFactor(0f)
            backgroundColor(color)
            colorEffects(listOf(HazeColorEffect.tint(color.copy(alpha = tintAlpha))))
        }
    }
    val input = remember(state) { HazeInput.Sources(state) }
    return this.hazeBlur(input, style)
}

/**
 * Verre liquide, celui de la barre d'onglets : ombre portée, flou de ce qui est derrière
 * ([state]) teinté de la couleur des barres, reflet en diagonale et liseré clair.
 */
@Composable
fun Modifier.liquidGlass(state: HazeState?, shape: Shape, shadow: Dp = 24.dp): Modifier {
    val c = Rm.colors
    val sheen = if (c.isDark) listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.06f))
    else listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.6f))
    val rim = if (c.isDark) listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.22f))
    else listOf(Color.White, c.border, Color.White)
    val clipped = this.shadow(shadow, shape, ambientColor = Color.Black, spotColor = Color.Black).clip(shape)
    val blurred = if (state != null) clipped.frosted(state, c.bar, if (c.isDark) 0.45f else 0.5f) else clipped.background(c.bar.copy(alpha = 0.6f))
    return blurred
        .background(Brush.linearGradient(sheen))
        .border(1.dp, Brush.linearGradient(rim), shape)
}

/** Pastille de verre posée sur un [liquidGlass] : l'élément actif d'une barre. */
@Composable
fun Modifier.glassPill(shape: Shape): Modifier {
    val dark = Rm.colors.isDark
    return this.clip(shape)
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.16f else 0.9f), Color.White.copy(alpha = if (dark) 0.07f else 0.6f))))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) 0.30f else 1f), Color.White.copy(alpha = 0.04f))), shape)
}
