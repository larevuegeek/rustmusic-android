package dev.rustmusic.android.ui.components

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/** Le ressort de la pastille de verre qui glisse d'un segment à l'autre (onglets, panneaux du lecteur). */
fun <T> pillSpring(): SpringSpec<T> = spring(dampingRatio = 0.72f, stiffness = 420f)

/**
 * Capsule à segments de même largeur, comme la barre d'onglets : une pastille de verre glisse
 * sous le segment [selected] (-1 : aucun). [modifier] porte la capsule elle-même (taille, verre,
 * marge intérieure). [fadePill] : sans segment choisi, la pastille s'efface en fondu au lieu de
 * disparaître d'un coup. [segment] dessine chaque segment dans la rangée et y prend sa part.
 */
@Composable
fun GlassSegmentedBar(
    count: Int,
    selected: Int,
    modifier: Modifier,
    fadePill: Boolean = false,
    segment: @Composable RowScope.(index: Int) -> Unit,
) {
    val shape = RoundedCornerShape(percent = 50)
    BoxWithConstraints(modifier) {
        val w = maxWidth / count
        val x by animateDpAsState(w * selected.coerceAtLeast(0), pillSpring(), label = "pill")
        // Le glissement n'est lu qu'au placement : il ne recompose rien
        val pill = Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(w).fillMaxHeight()
        if (fadePill) {
            val alpha by animateFloatAsState(if (selected >= 0) 1f else 0f, label = "pillAlpha")
            Box(pill.graphicsLayer { this.alpha = alpha }.glassPill(shape))
        } else if (selected >= 0) {
            Box(pill.glassPill(shape))
        }
        Row(Modifier.fillMaxSize()) {
            repeat(count) { segment(it) }
        }
    }
}
