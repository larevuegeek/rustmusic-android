package dev.rustmusic.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Colonnes d'une grille : [phone] sur un téléphone ; sur grand écran, autant que la largeur en
 * laisse avec des cases d'au moins [minCell] (marges de 20 dp de chaque côté comprises).
 */
fun gridColumns(phone: Int, minCell: Dp): Int =
    if (!ContentWidth.wide) phone
    else ((ContentWidth.value - 40.dp) / minCell).toInt().coerceAtLeast(phone)

/**
 * Une rangée de grille : [columns] cases de même largeur ; une rangée incomplète garde des cases
 * vides pour que ses éléments ne s'étirent pas. [cell] reçoit le modificateur de sa case.
 */
@Composable
internal fun <T> GridRow(row: List<T>, columns: Int, modifier: Modifier, spacing: Dp, cell: @Composable (T, Modifier) -> Unit) {
    Row(modifier, horizontalArrangement = if (spacing > 0.dp) Arrangement.spacedBy(spacing) else Arrangement.Start) {
        row.forEach { item -> cell(item, Modifier.weight(1f)) }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/**
 * Une grille dans une LazyColumn : un élément par rangée, clé [key] tirée de ses éléments.
 * [rowModifier] porte les marges de chaque rangée, [spacing] l'écart entre les cases.
 * [contentType] : le genre de rangée, pour que la liste recycle les rangées entre elles.
 */
fun <T> LazyListScope.gridRows(
    items: List<T>,
    columns: Int,
    key: (List<T>) -> Any,
    rowModifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    contentType: Any = "grid-row",
    cell: @Composable (T, Modifier) -> Unit,
) {
    val rows = items.chunked(columns)
    // Clés calculées une fois par rangée : la liste les redemande à chaque défilement
    val keys = arrayOfNulls<Any>(rows.size)
    items(rows.size, key = { i -> keys[i] ?: key(rows[i]).also { keys[i] = it } }, contentType = { contentType }) { i ->
        GridRow(rows[i], columns, rowModifier, spacing, cell)
    }
}

/** La même grille hors d'une liste paresseuse : des rangées espacées de [rowSpacing]. */
@Composable
fun <T> GridRows(
    items: List<T>,
    columns: Int,
    modifier: Modifier = Modifier,
    rowModifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    rowSpacing: Dp = 0.dp,
    cell: @Composable (T, Modifier) -> Unit,
) {
    Column(modifier, verticalArrangement = if (rowSpacing > 0.dp) Arrangement.spacedBy(rowSpacing) else Arrangement.Top) {
        items.chunked(columns).forEach { row -> GridRow(row, columns, rowModifier, spacing, cell) }
    }
}
