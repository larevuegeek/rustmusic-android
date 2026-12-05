package dev.rustmusic.android.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Portrait rond d'un artiste, cerclé d'un liseré clair qui s'efface vers le bas (opacité [rimTop]
 * en haut, [rimBottom] en bas) ; avec [shadow], posé sur une ombre portée (en-têtes, meilleur
 * résultat). Sans portrait, ses initiales.
 */
@Composable
fun ArtistPortrait(
    image: String?,
    name: String,
    modifier: Modifier,
    rimTop: Float = 0.22f,
    rimBottom: Float = 0.03f,
    shadow: Dp? = null,
    full: Boolean = false,
) {
    // Le liseré, gardé d'une recomposition à l'autre (des centaines de portraits dans la liste)
    val rim = remember(rimTop, rimBottom) { Brush.verticalGradient(listOf(Color.White.copy(alpha = rimTop), Color.White.copy(alpha = rimBottom))) }
    Artwork(
        image, name,
        modifier
            .then(if (shadow != null) Modifier.coverShadow(CircleShape, shadow) else Modifier)
            .border(1.dp, rim, CircleShape),
        CircleShape, full = full, icon = Icons.Rounded.Person,
    )
}
