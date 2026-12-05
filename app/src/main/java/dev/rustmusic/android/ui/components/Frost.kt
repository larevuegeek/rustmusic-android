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
    return glassLayers(state, shape, shadow, c.bar, if (c.isDark) 0.45f else 0.5f, c.bar.copy(alpha = 0.6f), sheen, rim)
}

/**
 * Les couches d'un verre liquide : ombre portée, flou de [state] teinté de [tint] ([fallback]
 * sans flou), reflet en diagonale ([sheen]) et liseré ([rim]). Chaque verre y met ses dosages.
 */
@Composable
fun Modifier.glassLayers(
    state: HazeState?, shape: Shape, shadow: Dp,
    tint: Color, tintAlpha: Float, fallback: Color,
    sheen: List<Color>, rim: List<Color>,
): Modifier {
    val clipped = this.shadow(shadow, shape, ambientColor = Color.Black, spotColor = Color.Black).clip(shape)
    val blurred = if (state != null) clipped.frosted(state, tint, tintAlpha) else clipped.background(fallback)
    return blurred
        .background(Brush.linearGradient(sheen))
        .border(1.dp, Brush.linearGradient(rim), shape)
}

/**
 * Panneau sombre des menus de choix et des boîtes de dialogue : ombre portée, fond surélevé
 * presque opaque ([opacity]), reflet léger en diagonale et liseré clair.
 */
@Composable
fun Modifier.menuPanel(shape: Shape, elevation: Dp = 24.dp, opacity: Float = 0.97f): Modifier =
    this.shadow(elevation, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .clip(shape)
        .background(Rm.colors.surfaceHigh.copy(alpha = opacity))
        .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.01f), Color.White.copy(alpha = 0.03f))))
        .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.10f))), shape)

/** Pastille de verre posée sur un [liquidGlass] : l'élément actif d'une barre. */
@Composable
fun Modifier.glassPill(shape: Shape): Modifier {
    val dark = Rm.colors.isDark
    return verticalGlass(shape, if (dark) 0.16f else 0.9f, if (dark) 0.07f else 0.6f, if (dark) 0.30f else 1f, 0.04f)
}

/**
 * Verre en dégradé vertical : voile blanc (opacités [fillTop] → [fillBottom]) et liseré plus vif
 * en haut ([edgeTop] → [edgeBottom]).
 */
fun Modifier.verticalGlass(shape: Shape, fillTop: Float, fillBottom: Float, edgeTop: Float, edgeBottom: Float): Modifier =
    this.clip(shape)
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = fillTop), Color.White.copy(alpha = fillBottom))))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = edgeTop), Color.White.copy(alpha = edgeBottom))), shape)
