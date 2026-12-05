package dev.rustmusic.android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp

/**
 * Largeur fixe, comme `width(Dp)`, mais lue à la mise en page : une valeur animée ne fait que
 * remesurer, sans recomposer.
 */
fun Modifier.layoutWidth(width: Density.() -> Dp): Modifier = layout { measurable, constraints ->
    val px = width().roundToPx().coerceIn(constraints.minWidth, constraints.maxWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = px, maxWidth = px))
    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
}
