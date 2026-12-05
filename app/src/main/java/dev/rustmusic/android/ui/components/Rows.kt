package dev.rustmusic.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.ui.theme.Rm

/**
 * Gabarit des lignes à icône (menus, réglages, barre latérale) : [leading] (une icône le plus
 * souvent), 14 dp d'écart, puis le contenu. [modifier] porte le fond, le clic et les marges.
 */
@Composable
fun IconRow(modifier: Modifier, leading: (@Composable () -> Unit)?, content: @Composable RowScope.() -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        content()
    }
}

/** Une ligne de menu (feuilles du bas) : icône d'accent et libellé, ou tout en [tint] (rouge pour retirer). */
@Composable
fun MenuRow(text: String, icon: ImageVector, tint: Color? = null, onClick: () -> Unit) {
    IconRow(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        leading = { Icon(icon, null, tint = tint ?: Rm.colors.accent, modifier = Modifier.size(22.dp)) },
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = tint ?: Rm.colors.label)
    }
}

/**
 * Action en texte (« Réessayer », « Vider », « Changer ») : accent, ou neutre pour défaire.
 * [modifier] se place avant la zone touchable (marges extérieures).
 */
@Composable
fun TextAction(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Rm.colors.accentText,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    shape: Shape = RoundedCornerShape(8.dp),
    padding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    onClick: () -> Unit,
) {
    Text(
        text, color = color, style = style,
        modifier = modifier.clip(shape).clickable(onClick = onClick).padding(padding),
    )
}
