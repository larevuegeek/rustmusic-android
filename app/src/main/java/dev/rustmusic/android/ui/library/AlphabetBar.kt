package dev.rustmusic.android.ui.library

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.ui.components.LetterIndex
import dev.rustmusic.android.ui.components.LocalBottomInset
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.launch

/**
 * Alphabet discret sur le bord droit : toucher ou glisser saute à la lettre, avec une bulle
 * qui l'affiche et un petit retour haptique à chaque changement.
 */
@Composable
internal fun AlphabetBar(index: LetterIndex, listState: LazyListState, modifier: Modifier) {
    val c = Rm.colors
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val letters = remember { listOf('#') + ('A'..'Z').toList() }
    var active by remember { mutableStateOf<Char?>(null) }
    var height by remember { mutableIntStateOf(1) }
    val bottom = LocalBottomInset.current
    val density = LocalDensity.current
    val statusBar = WindowInsets.statusBars.getTop(density)
    val topBar = statusBar + with(density) { 48.dp.roundToPx() }

    fun jump(y: Float) {
        val i = ((y / height) * letters.size).toInt().coerceIn(0, letters.size - 1)
        // La lettre touchée, ou la plus proche qui existe en dessous (puis au-dessus)
        val wanted = letters[i]
        val target = letters.drop(i).firstOrNull { it in index.start } ?: letters.take(i).lastOrNull { it in index.start } ?: return
        if (wanted != active) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        active = wanted
        // Où commence la liste groupée : un élément visible dont on connaît l'indice local
        val anchor = listState.layoutInfo.visibleItemsInfo.firstNotNullOfOrNull { info -> index.localOf[info.key]?.let { info.index - it } } ?: return
        // La lettre se pose juste sous la barre compacte du haut, pas dessous
        scope.launch { listState.scrollToItem(anchor + index.start.getValue(target), -topBar) }
    }

    Box(modifier.padding(top = 150.dp, bottom = bottom + 16.dp)) {
        Column(
            Modifier
                .width(26.dp)
                .onSizeChanged { height = it.height.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { jump(it.y) },
                        onDragEnd = { active = null },
                        onDragCancel = { active = null },
                    ) { change, _ -> change.consume(); jump(change.position.y) }
                }
                .pointerInput(Unit) { detectTapGestures(onPress = { jump(it.y); tryAwaitRelease(); active = null }) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { l ->
                val present = l in index.start
                Text(
                    "$l", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, lineHeight = 14.sp,
                    color = when { l == active -> c.accentText; present -> c.secondary; else -> c.secondary.copy(alpha = 0.3f) },
                )
            }
        }
        // La bulle de la lettre, à gauche de l'alphabet pendant le geste
        active?.let { l ->
            Box(
                Modifier.align(Alignment.Center).offset(x = (-64).dp).size(58.dp).liquidGlass(null, CircleShape, shadow = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text("$l", color = c.accentText, fontFamily = TextFamily, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold) }
        }
    }
}
