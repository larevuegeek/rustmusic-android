package dev.rustmusic.android.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.theme.SoftWhite

// Ce que partagent les écrans du lecteur plein écran : le texte clair, le verre, le fondu des panneaux.

/** Texte clair sur le fond sombre du lecteur. */
internal val OnPlayer = SoftWhite

/** Le verre liquide du lecteur floute son fond (la pochette). */
internal val LocalPlayerGlass = staticCompositionLocalOf<HazeState?> { null }

/** Bouton rond en verre liquide (fermer, menu, j'aime). */
@Composable
internal fun GlassCircle(icon: ImageVector, description: String, onClick: () -> Unit, size: Dp = 42.dp, iconSize: Dp = 22.dp, tint: Color = OnPlayer) {
    Box(
        Modifier
            .size(size)
            .liquidGlass(LocalPlayerGlass.current, CircleShape, shadow = 14.dp)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(iconSize)) }
}

/** Fond progressif en haut et en bas : le texte s'efface au lieu d'être coupé net. */
internal fun Modifier.fadeEdges(top: Dp = 28.dp, bottom: Dp = 56.dp) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val t = (top.toPx() / size.height).coerceIn(0f, 0.5f)
            val b = 1f - (bottom.toPx() / size.height).coerceIn(0f, 0.5f)
            drawRect(Brush.verticalGradient(0f to Color.Transparent, t to Color.Black, b to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }
