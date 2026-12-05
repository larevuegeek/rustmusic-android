package dev.rustmusic.android.ui.components

import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Ce que voit le contenu d'une [RmBottomSheet] : de quoi la refermer en douceur. Volontairement
 * pas une ColumnScope, pour que [close] reste appelable dans les colonnes du contenu.
 */
class RmSheetScope internal constructor(
    private val scope: CoroutineScope,
    private val state: SheetState,
    private val onDismiss: () -> Unit,
) {
    /** Replie la feuille, puis la retire et enchaîne sur [then] (un toast, une navigation…). */
    fun close(then: () -> Unit = {}) {
        scope.launch { state.hide() }.invokeOnCompletion { onDismiss(); then() }
    }
}

/** Feuille du bas de l'app : fond des barres, sans poignée, ouverte d'emblée en entier. */
@Composable
fun RmBottomSheet(onDismiss: () -> Unit, content: @Composable RmSheetScope.() -> Unit) {
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Rm.colors.bar, dragHandle = null) {
        RmSheetScope(scope, sheet, onDismiss).content()
    }
}
