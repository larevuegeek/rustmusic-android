package dev.rustmusic.android.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.Tab
import dev.rustmusic.android.ui.TabBar
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.GroupHeader
import dev.rustmusic.android.ui.components.GroupLabel
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.IconRow
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.TextAction
import dev.rustmusic.android.ui.components.TopBarSpace
import dev.rustmusic.android.ui.tabsOf
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val RowHeight = 60.dp

/**
 * Choix des onglets du bas : un aperçu de la barre, les onglets présents (appui long pour
 * les réordonner, « − » pour les retirer ; Écouter reste toujours en premier) puis ceux qu'on
 * peut ajouter, jusqu'à cinq.
 */
@Composable
fun TabsSettingsScreen() {
    val app = LocalContext.current.app
    val scope = rememberCoroutineScope()
    val session by app.store.state.collectAsStateWithLifecycle()
    val order = remember { mutableStateListOf<Tab>().apply { addAll(tabsOf(session.bottomTabs)) } }
    var preview by remember { mutableStateOf(order.getOrNull(1) ?: Tab.Home) }
    val save = { scope.launch { app.store.update { it.copy(bottomTabs = order.map(Tab::name)) } } }
    val full = order.size >= Tab.Max

    DetailScaffold(stringResource(R.string.settings_tabs_title)) {
        item { TopBarSpace() }
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                GroupLabel(stringResource(R.string.settings_tabs_overline))
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.settings_tabs_title), style = MaterialTheme.typography.displaySmall)
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.settings_tabs_intro, Tab.Max),
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        // Aperçu : la vraie barre, avec la pastille qu'on peut promener
        item {
            TabBar(
                order.toList(), preview, null,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 22.dp, bottom = 6.dp),
            ) { preview = it }
        }

        item { GroupHeader(stringResource(R.string.settings_tabs_in_bar)) }
        item {
            Grouped {
                ReorderableTabs(order, onMoved = { save() }) { t ->
                    order.remove(t)
                    if (preview == t) preview = order.getOrNull(1) ?: Tab.Home
                    save()
                }
            }
        }

        val others = Tab.entries.filter { it !in order }
        if (others.isNotEmpty()) {
            item { GroupHeader(stringResource(if (full) R.string.settings_tabs_others_full else R.string.settings_tabs_others)) }
            item {
                Grouped {
                    others.forEachIndexed { i, t ->
                        TabRow(t, divider = i > 0, dimmed = full) {
                            Box(
                                Modifier.size(28.dp).clip(CircleShape)
                                    .background(if (full) Rm.colors.label.copy(alpha = 0.08f) else Rm.colors.accent)
                                    .clickable(enabled = !full, onClickLabel = stringResource(R.string.settings_tabs_add, stringResource(t.labelRes)), role = Role.Button) {
                                        order.add(t); preview = t; save()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Add, null, modifier = Modifier.size(18.dp),
                                    tint = if (full) Rm.colors.tertiary else Rm.colors.onAccent,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (order.toList() != Tab.Default) item {
            TextAction(
                stringResource(R.string.settings_tabs_reset), Modifier.padding(start = 20.dp, top = 18.dp),
                padding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
            ) {
                order.clear(); order.addAll(Tab.Default); preview = Tab.Mixes
                scope.launch { app.store.update { it.copy(bottomTabs = emptyList()) } }
            }
        }
    }
}

/** Les onglets présents : Écouter verrouillé en tête, les autres déplaçables par appui long. */
@Composable
private fun ReorderableTabs(order: MutableList<Tab>, onMoved: () -> Unit, onRemove: (Tab) -> Unit) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val rowPx = with(density) { RowHeight.toPx() }
    var dragging by remember { mutableStateOf<Tab?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val moved by rememberUpdatedState(onMoved)

    Column {
        order.toList().forEachIndexed { i, t ->
            // Une ligne par onglet (et non par position) : après un échange, la ligne tirée garde
            // son geste en cours au lieu d'être recréée à sa nouvelle place
            key(t) {
                val locked = t == Tab.Home
                val isDragged = t == dragging
                val lift by animateFloatAsState(if (isDragged) 1f else 0f, label = "lift")
                Box(
                    Modifier
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragged) dragY else 0f
                            scaleX = 1f + 0.02f * lift; scaleY = 1f + 0.02f * lift
                        }
                        .background(Rm.colors.label.copy(alpha = 0.08f * lift))
                        .then(
                            if (locked) Modifier else Modifier.pointerInput(t) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragging = t; dragY = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragY += amount.y
                                        val from = order.indexOf(t)
                                        val to = (from + (dragY / rowPx).roundToInt()).coerceIn(1, order.lastIndex)
                                        if (to != from) {
                                            order.add(to, order.removeAt(from))
                                            dragY -= (to - from) * rowPx
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    onDragEnd = { dragging = null; dragY = 0f; moved() },
                                    onDragCancel = { dragging = null; dragY = 0f; moved() },
                                )
                            },
                        ),
                ) {
                    TabRow(t, divider = i > 0 && !isDragged, subtitle = if (locked) stringResource(R.string.settings_tabs_always) else null) {
                        if (locked) {
                            Icon(Icons.Rounded.Lock, stringResource(R.string.settings_tabs_always), tint = Rm.colors.tertiary, modifier = Modifier.size(18.dp))
                        } else {
                            val canRemove = order.size > 2
                            Box(
                                Modifier.size(28.dp).clip(CircleShape)
                                    .background(if (canRemove) Rm.colors.danger.copy(alpha = 0.16f) else Rm.colors.label.copy(alpha = 0.06f))
                                    .clickable(enabled = canRemove, onClickLabel = stringResource(R.string.settings_tabs_remove, stringResource(t.labelRes)), role = Role.Button) { onRemove(t) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Remove, null, modifier = Modifier.size(18.dp),
                                    tint = if (canRemove) Rm.colors.danger else Rm.colors.tertiary,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Icon(Icons.Rounded.DragHandle, stringResource(R.string.settings_tabs_move), tint = Rm.colors.tertiary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Une ligne d'onglet : icône d'accent, nom et description, action à droite ; hauteur fixe. */
@Composable
private fun TabRow(t: Tab, divider: Boolean, dimmed: Boolean = false, subtitle: String? = null, trailing: @Composable () -> Unit) {
    val alpha = if (dimmed) 0.45f else 1f
    Box(Modifier.fillMaxWidth().height(RowHeight)) {
        if (divider) Separator(start = 52.dp)
        IconRow(
            Modifier.fillMaxWidth().height(RowHeight).padding(horizontal = 16.dp),
            leading = { Icon(t.icon, null, tint = Rm.colors.accentText.copy(alpha = alpha), modifier = Modifier.size(22.dp)) },
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(t.labelRes), style = MaterialTheme.typography.bodyLarge, color = Rm.colors.label.copy(alpha = alpha))
                Text(subtitle ?: stringResource(t.detailRes), style = MaterialTheme.typography.bodySmall, color = Rm.colors.secondary.copy(alpha = alpha))
            }
            trailing()
        }
    }
}
