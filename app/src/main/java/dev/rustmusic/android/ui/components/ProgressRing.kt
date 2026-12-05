package dev.rustmusic.android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Anneau de progression dessiné derrière le contenu : le cercle entier en [trackColor], puis l'arc
 * en [color] depuis midi, bouts arrondis. [fraction] n'est lue qu'au dessin : une valeur qui change
 * souvent (la position) ne recompose rien. [inset] : retrait de l'anneau depuis le bord.
 */
fun Modifier.progressRing(
    fraction: () -> Float,
    color: Color,
    trackColor: Color,
    stroke: Dp = 2.5.dp,
    inset: Dp = 0.dp,
): Modifier = drawBehind {
    val w = stroke.toPx()
    val edge = w / 2 + inset.toPx()
    val arc = Size(size.width - edge * 2, size.height - edge * 2)
    drawArc(trackColor, 0f, 360f, false, Offset(edge, edge), arc, style = Stroke(w))
    drawArc(color, -90f, 360f * fraction(), false, Offset(edge, edge), arc, style = Stroke(w, cap = StrokeCap.Round))
}
