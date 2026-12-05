package dev.rustmusic.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.theme.Rm

/**
 * Barre au-dessus d'une liste : tri à gauche, nombre et bascule grille/liste à droite (sans
 * bascule si [grid] est nul) ; du texte et des icônes, sans cadre.
 */
@Composable
fun Toolbar(
    count: String, sortLabel: String?, sorts: List<String>, onSort: (Int) -> Unit, grid: Boolean?, onGrid: (Boolean) -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = Rm.colors
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        if (sortLabel != null) {
            Box {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { menu = true }.padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.SwapVert, null, tint = c.accentText, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(sortLabel, color = c.soft, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = c.secondary, modifier = Modifier.size(18.dp))
                }
                ChoiceMenu(menu, stringResource(R.string.comp_sort_by), sorts, sorts.indexOf(sortLabel), onDismiss = { menu = false }) { i -> menu = false; onSort(i) }
            }
        }
        Spacer(Modifier.weight(1f))
        Text(count, color = c.secondary, style = MaterialTheme.typography.bodySmall)
        if (grid != null) {
            Spacer(Modifier.width(6.dp))
            ViewToggle(Icons.Rounded.GridView, stringResource(R.string.comp_view_grid), grid) { onGrid(true) }
            ViewToggle(Icons.AutoMirrored.Rounded.ViewList, stringResource(R.string.comp_view_list), !grid) { onGrid(false) }
        }
        actions()
    }
}
