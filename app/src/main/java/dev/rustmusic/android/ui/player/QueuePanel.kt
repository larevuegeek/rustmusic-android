package dev.rustmusic.android.ui.player

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.components.layoutWidth
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

/** Un morceau de la file tel qu'affiché : l'élément du lecteur (avec son index) et sa clé stable. */
private typealias QueueEntry = Pair<IndexedValue<Track>, String>

/** Clé stable par morceau (un même titre peut revenir : on compte ses occurrences). */
private fun queueEntries(list: List<IndexedValue<Track>>): List<QueueEntry> {
    val seen = HashMap<String, Int>()
    return list.map { val n = seen.merge(it.value.id, 1, Int::plus)!!; it to "${it.value.id}#$n" }
}

/**
 * Le déplacement d'un morceau de la file au doigt. Ordre affiché : celui du lecteur ; pendant un
 * glissement, l'ordre réarrangé en direct. Les gestes lisent ces valeurs au moment où ils agissent,
 * jamais celles de leur départ ([playerOrder] suit toujours la dernière file du lecteur).
 */
@Stable
private class QueueDrag(private val playerOrder: State<List<QueueEntry>>) {
    /** L'ordre réarrangé pendant (et juste après) un glissement ; null : celui du lecteur. */
    private var dragOrder by mutableStateOf<List<QueueEntry>?>(null)

    /** La clé du morceau qu'on déplace. */
    var dragging by mutableStateOf<String?>(null)
        private set

    /** Le décalage vertical du morceau déplacé, depuis sa place dans [order]. */
    var offset by mutableFloatStateOf(0f)
        private set

    val order: List<QueueEntry> get() = dragOrder ?: playerOrder.value

    /** La file du lecteur a changé (déplacement appliqué, morceau fini) : on la suit à nouveau. */
    fun follow() {
        if (dragging == null) dragOrder = null
    }

    fun start(key: String) {
        dragging = key; offset = 0f
        dragOrder = playerOrder.value
    }

    /**
     * Le doigt a bougé de [dy] : le morceau prend la place de celui qu'il survole parmi les
     * [visible]. Vrai s'il a changé de place.
     */
    fun drag(key: String, dy: Float, visible: List<LazyListItemInfo>): Boolean {
        offset += dy
        val me = visible.firstOrNull { it.key == key } ?: return false
        val center = me.offset + offset + me.size / 2f
        val shown = order
        // Seuls les morceaux à suivre sont des places possibles
        val places = shown.mapTo(HashSet()) { it.second }
        val target = visible.firstOrNull { it.key != key && it.key in places && center >= it.offset && center <= it.offset + it.size } ?: return false
        val from = shown.indexOfFirst { it.second == key }
        val to = shown.indexOfFirst { it.second == target.key }
        if (from < 0 || to < 0) return false
        dragOrder = shown.toMutableList().apply { add(to, removeAt(from)) }
        offset += (me.offset - target.offset).toFloat()
        return true
    }

    /**
     * Fin du glissement : le déplacement à demander au lecteur (indices dans sa file), ou null.
     * Le lecteur déplace l'élément à la place de celui qu'il remplace ; sans déplacement
     * possible ([canMove] faux : sur un appareil du réseau, la file ne bouge pas), l'ordre
     * affiché revient.
     */
    fun end(key: String, canMove: Boolean): Pair<Int, Int>? {
        val queue = playerOrder.value
        val from = queue.indexOfFirst { it.second == key }
        val to = (dragOrder ?: queue).indexOfFirst { it.second == key }
        dragging = null; offset = 0f
        if (from >= 0 && to in queue.indices && from != to && canMove) return queue[from].first.index to queue[to].first.index
        dragOrder = null
        return null
    }

    fun cancel() {
        dragging = null; offset = 0f
        dragOrder = null
    }
}

/** Le [QueueDrag] du panneau, qui suit toujours la dernière file [playerOrder] du lecteur. */
@Composable
private fun rememberQueueDrag(playerOrder: List<QueueEntry>): QueueDrag {
    val latest = rememberUpdatedState(playerOrder)
    val drag = remember { QueueDrag(latest) }
    LaunchedEffect(playerOrder) { drag.follow() }
    return drag
}

/** La file : déjà écoutés, le morceau en cours, à suivre (à déplacer, à retirer), puis l'historique. */
@Composable
fun QueuePanel(modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    val player = app.player
    // Seulement ce que montre la file : lecture, pause et chargement ne recomposent pas le panneau
    val state by player.select { QueueView(it.current, it.upNext, it.played) }
    val current = state.current
    val remaining = state.upNext.sumOf { it.value.duration ?: 0.0 }

    val drag = rememberQueueDrag(remember(state.upNext) { queueEntries(state.upNext) })
    val order = drag.order
    // Le panneau s'ouvre sur le morceau en cours, le dernier morceau passé juste au-dessus
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.played.size)
    val haptics = LocalHapticFeedback.current

    // Historique du serveur (tous appareils), chargé quand on le déplie
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    val history by produceState<List<Track>?>(null, historyOpen) {
        if (historyOpen) value = runCatching {
            val recent = app.repository.recent().distinctBy { it.path }
            val byPath = app.repository.tracksByPaths(recent.map { it.path }).associateBy { it.path }
            recent.mapNotNull { byPath[it.path] }
        }.getOrDefault(emptyList())
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth().padding(top = 6.dp).fadeEdges(top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
    ) {
        // ─ Déjà écoutés : le début de cette file, estompé ; un tap y revient
        if (state.played.isNotEmpty()) {
            item(key = "played-head") { SectionHead(stringResource(R.string.player_queue_played), plural(R.plurals.player_queue_tracks, state.played.size)) }
            items(state.played.size, key = { "p:" + state.played[it].index + ":" + state.played[it].value.id }) { i ->
                val (index, track) = state.played[i]
                TrackLine(track, Modifier.animateItem().graphicsLayer { alpha = 0.55f }, onClick = { player.skipTo(index) })
            }
        }
        // ─ Le morceau en cours
        if (current != null) {
            item(key = "now") { NowLine(current, Modifier.animateItem().padding(vertical = 4.dp)) }
        }
        // ─ À suivre
        item(key = "next-head") {
            Column(Modifier.animateItem()) {
                SectionHead(stringResource(R.string.player_queue_up_next), if (state.upNext.isEmpty()) null else "${plural(R.plurals.player_queue_tracks, state.upNext.size)} · ${formatLongDuration(remaining)}")
                Text(
                    stringResource(if (state.upNext.isEmpty()) R.string.player_queue_nothing_next else R.string.player_queue_hint),
                    color = OnPlayer.copy(alpha = 0.4f), fontSize = 11.5.sp, modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        items(order.size, key = { order[it].second }) { i ->
            val (entry, key) = order[i]
            val isDragged = key == drag.dragging
            val lift by animateFloatAsState(if (isDragged) 1f else 0f, label = "lift")
            QueueCard(
                entry.value,
                modifier = Modifier
                    .then(if (isDragged) Modifier else Modifier.animateItem())
                    .zIndex(if (isDragged) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragged) drag.offset else 0f
                        scaleX = 1f + 0.03f * lift; scaleY = 1f + 0.03f * lift
                    },
                lifted = { lift },
                onClick = { player.skipTo(entry.index) },
                onRemove = { player.remove(entry.index) },
                reorder = Modifier.pointerInput(key) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            drag.start(key)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            if (drag.drag(key, amount.y, listState.layoutInfo.visibleItemsInfo)) {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            }
                        },
                        onDragEnd = {
                            drag.end(key, canMove = player.output.value == null)?.let { (from, to) -> player.move(from, to) }
                        },
                        onDragCancel = { drag.cancel() },
                    )
                },
            )
        }
        // ─ Historique d'écoute du serveur, replié par défaut
        item(key = "history-toggle") {
            Row(
                Modifier.animateItem().padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .clickable { historyOpen = !historyOpen }.padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.History, null, tint = OnPlayer.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.player_queue_history), color = OnPlayer, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.player_queue_history_detail), color = OnPlayer.copy(alpha = 0.45f), fontSize = 12.sp)
                }
                val turn by animateFloatAsState(if (historyOpen) 180f else 0f, label = "chevron")
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = OnPlayer.copy(alpha = 0.6f), modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn })
            }
        }
        if (historyOpen) {
            val list = history
            when {
                list == null -> item(key = "history-loading") {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = OnPlayer, strokeWidth = 2.dp)
                    }
                }
                list.isEmpty() -> item(key = "history-empty") {
                    Text(stringResource(R.string.player_queue_history_empty), color = OnPlayer.copy(alpha = 0.5f), fontSize = 13.sp, modifier = Modifier.padding(4.dp))
                }
                else -> items(list.size, key = { "r:" + list[it].path }) { i ->
                    // Un tap le joue tout de suite, inséré juste après le morceau en cours
                    TrackLine(list[i], Modifier.animateItem(), onClick = { player.playNow(list[i]) })
                }
            }
        }
    }
}

/** Ce que montre le panneau de la file. */
private data class QueueView(val current: Track?, val upNext: List<IndexedValue<Track>>, val played: List<IndexedValue<Track>>)

/** Titre de section du panneau : libellé d'accent espacé, détail discret à droite. */
@Composable
private fun SectionHead(title: String, detail: String?) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Overline(title, Modifier.weight(1f))
        if (detail != null) Text(detail, color = OnPlayer.copy(alpha = 0.55f), fontSize = 12.sp)
    }
}

/** Pochette, titre, « artiste · durée » : le contenu commun à toutes les lignes du panneau. */
@Composable
private fun RowScope.TrackLineContent(track: Track, trailing: @Composable () -> Unit = {}) {
    Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.size(46.dp), RoundedCornerShape(9.dp))
    Spacer(Modifier.width(12.dp))
    Column(Modifier.weight(1f)) {
        Text(track.title, color = OnPlayer, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(track.artist, track.duration?.let { formatTime(it) }).joinToString("  ·  "),
            color = OnPlayer.copy(alpha = 0.55f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
    trailing()
}

/** Une ligne simple (déjà écoutés, historique) : le même voile léger que la file. */
@Composable
private fun TrackLine(track: Track, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.055f))
            .clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { TrackLineContent(track) }
}

/** Le morceau en cours, repère du panneau : voile teinté d'accent et égaliseur. */
@Composable
private fun NowLine(track: Track, modifier: Modifier) {
    val accent = Rm.colors.accent
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.20f), accent.copy(alpha = 0.06f))))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackLineContent(track) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(start = 8.dp, end = 6.dp)) {
                Icon(painterResource(R.drawable.ph_equalizer_duotone), null, tint = Rm.colors.accentText, modifier = Modifier.size(22.dp))
                Overline(stringResource(R.string.player_queue_now_playing), fontSize = 8.5.sp, letterSpacing = 0.1.em)
            }
        }
    }
}

/**
 * Un morceau de la file, sans cadre : un voile très léger. Appui long puis glisser pour le
 * déplacer ([reorder]) ; balayer vers la gauche pour le retirer, le rouge n'apparaissant que
 * dans l'espace découvert pour garder la transparence.
 */
@Composable
private fun QueueCard(
    track: Track, modifier: Modifier, lifted: () -> Float,
    onClick: () -> Unit, onRemove: () -> Unit, reorder: Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val scope = rememberCoroutineScope()
    // La position de ce morceau change quand la file bouge : le geste retire celui qu'il désigne maintenant
    val remove by rememberUpdatedState(onRemove)
    val swipe = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    // Le balayage n'est lu qu'au placement et au dessin ; la composition ne suit que ses seuils
    val revealing by remember { derivedStateOf { swipe.value < 0f } }
    val armed by remember { derivedStateOf { -swipe.value > width * 0.35f } }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }

    Box(modifier.fillMaxWidth().onSizeChanged { width = it.width.coerceAtLeast(1) }) {
        // Ce que découvre le balayage : une pastille rouge qui grandit avec le geste
        if (revealing) {
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        .layoutWidth { (-swipe.value - 6.dp.toPx()).coerceAtLeast(0f).toDp() }
                        .clip(shape).background(Rm.colors.danger.copy(alpha = if (armed) 0.95f else 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DeleteOutline, stringResource(R.string.player_queue_remove), tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipe.value }
                .clip(shape)
                .drawBehind { drawRect(Color.White.copy(alpha = 0.055f + 0.10f * lifted())) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { swipe.snapTo((swipe.value + amount).coerceIn(-size.width.toFloat(), 0f)) }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (-swipe.value > size.width * 0.35f) {
                                    swipe.animateTo(-size.width.toFloat(), tween(180)); remove(); swipe.snapTo(0f)
                                } else swipe.animateTo(0f, spring(dampingRatio = 0.8f))
                            }
                        },
                        onDragCancel = { scope.launch { swipe.animateTo(0f) } },
                    )
                }
                .then(reorder)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackLineContent(track) { Spacer(Modifier.width(8.dp)) }
        }
    }
}
