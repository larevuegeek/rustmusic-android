package dev.rustmusic.android.ui.player

import android.os.Build
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.zIndex
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import dev.rustmusic.android.R
import kotlin.math.abs
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.semantics.Role
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.theme.DisplayFamily
import dev.rustmusic.android.ui.theme.MonoFamily
import dev.rustmusic.android.ui.theme.Rm
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Lyrics
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.playback.RepeatMode
import dev.rustmusic.android.ui.components.Artwork

// ─── Paroles ───

data class LyricLine(val timeMs: Long, val text: String)

private val TIME_TAG = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
private val WORD_TAG = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")

/** Paroles LRC : `[mm:ss.xx]texte`, plusieurs horodatages possibles par ligne. */
fun parseLrc(lrc: String): List<LyricLine> {
    val lines = mutableListOf<LyricLine>()
    lrc.lineSequence().forEach { raw ->
        val tags = TIME_TAG.findAll(raw).toList()
        if (tags.isEmpty()) return@forEach
        val text = raw.substring(tags.last().range.last + 1).replace(WORD_TAG, "").trim()
        tags.forEach { m ->
            val min = m.groupValues[1].toLong()
            val sec = m.groupValues[2].toLong()
            val frac = m.groupValues[3].let { if (it.isEmpty()) 0L else it.padEnd(3, '0').take(3).toLong() }
            lines += LyricLine(min * 60_000 + sec * 1000 + frac, text)
        }
    }
    return lines.sortedBy { it.timeMs }
}

@Composable
fun LyricsPanel(track: Track, modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    val lyrics by produceState<Pair<String, Lyrics?>?>(null, track.path) { value = track.path to app.repository.lyrics(track.path) }
    val loaded = lyrics?.takeIf { it.first == track.path }

    Box(modifier.fillMaxWidth().padding(top = 6.dp).fadeEdges()) {
        when {
            loaded == null -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = OnPlayer, strokeWidth = 2.dp)
            !loaded.second?.synced.isNullOrBlank() -> SyncedLyrics(parseLrc(loaded.second!!.synced!!))
            !loaded.second?.plain.isNullOrBlank() -> Text(
                loaded.second!!.plain!!,
                color = OnPlayer.copy(alpha = 0.88f), style = LyricStyle.copy(fontSize = 21.sp, lineHeight = 30.sp),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 24.dp, bottom = 64.dp),
            )
            else -> EmptyPanel(R.drawable.ph_microphone_stage_duotone, "Pas de paroles", "Ce morceau n'a pas de paroles enregistrées.", Modifier.align(Alignment.Center))
        }
    }
}

/** Le texte des paroles : Sora extra-grasse, serrée, comme les titres de l'app. */
private val LyricStyle = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.ExtraBold, fontSize = 27.sp, lineHeight = 34.sp, letterSpacing = (-0.02).em)

/** Fond progressif en haut et en bas : le texte s'efface au lieu d'être coupé net. */
private fun Modifier.fadeEdges(top: Dp = 28.dp, bottom: Dp = 56.dp) =
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val t = (top.toPx() / size.height).coerceIn(0f, 0.5f)
            val b = 1f - (bottom.toPx() / size.height).coerceIn(0f, 0.5f)
            drawRect(Brush.verticalGradient(0f to Color.Transparent, t to Color.Black, b to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
        }

/** Panneau vide : l'icône duotone du bureau, un titre et une phrase. */
@Composable
private fun EmptyPanel(@DrawableRes icon: Int, title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(icon), null, tint = OnPlayer.copy(alpha = 0.55f), modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, color = OnPlayer, fontFamily = DisplayFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(text, color = OnPlayer.copy(alpha = 0.55f), fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SyncedLyrics(lines: List<LyricLine>) {
    val player = LocalContext.current.app.player
    val position by player.position.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val current by remember(lines) {
        derivedStateOf { lines.indexOfLast { it.timeMs <= position + 250 }.coerceAtLeast(0) }
    }
    var userScrolling by remember { mutableStateOf(false) }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) userScrolling = true
        else { kotlinx.coroutines.delay(2500); userScrolling = false }
    }
    LaunchedEffect(current) {
        if (!userScrolling && lines.isNotEmpty()) {
            listState.animateScrollToItem(current, scrollOffset = -listState.layoutInfo.viewportSize.height / 4)
        }
    }

    LazyColumn(state = listState, contentPadding = PaddingValues(top = 40.dp, bottom = 200.dp), modifier = Modifier.fillMaxSize()) {
        items(lines.size) { i ->
            val line = lines[i]
            val active = i == current
            val distance = abs(i - current)
            // La ligne chantée est nette ; les autres s'estompent et se floutent avec la distance
            val alpha by animateFloatAsState(
                when { active -> 1f; userScrolling -> 0.6f; distance == 1 -> 0.42f; else -> 0.26f }, label = "lyric",
            )
            val blur by animateDpAsState(if (active || userScrolling) 0.dp else (minOf(distance, 3) * 1.1f).dp, label = "lyricBlur")
            val scale by animateFloatAsState(if (active) 1f else 0.97f, label = "lyricScale")
            Text(
                line.text.ifBlank { "♪" },
                color = OnPlayer, style = LyricStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { player.seekTo(line.timeMs) }
                    .graphicsLayer {
                        this.alpha = alpha; scaleX = scale; scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .then(if (Build.VERSION.SDK_INT >= 31 && blur > 0.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier)
                    .padding(vertical = 10.dp, horizontal = 4.dp),
            )
        }
    }
}

// ─── File d'attente ───

@Composable
fun QueuePanel(modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    val player = app.player
    val state by player.state.collectAsStateWithLifecycle()
    val current = state.current
    val remaining = state.upNext.sumOf { it.value.duration ?: 0.0 }

    // Clé stable par morceau (un même titre peut revenir : on compte ses occurrences)
    fun keysOf(list: List<IndexedValue<Track>>): List<String> {
        val seen = HashMap<String, Int>()
        return list.map { val n = seen.merge(it.value.id, 1, Int::plus)!!; "${it.value.id}#$n" }
    }

    // Ordre affiché : celui du lecteur, réordonné en direct pendant un glissement
    var order by remember(state.upNext) { mutableStateOf(state.upNext.zip(keysOf(state.upNext))) }
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragFrom by remember { mutableIntStateOf(-1) }
    // Le panneau s'ouvre sur le morceau en cours, le dernier morceau passé juste au-dessus
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = state.played.size)
    val haptics = LocalHapticFeedback.current

    // Historique du serveur (tous appareils), chargé quand on le déplie
    var historyOpen by rememberSaveable { mutableStateOf(false) }
    val history by produceState<List<Track>?>(null, historyOpen) {
        if (historyOpen) value = runCatching {
            val recent = app.repository.recent()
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
            item(key = "played-head") { SectionHead("Déjà écoutés", "${state.played.size} titres") }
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
                SectionHead("À suivre", if (state.upNext.isEmpty()) null else "${state.upNext.size} titres · ${formatLongDuration(remaining)}")
                Text(
                    if (state.upNext.isEmpty()) "Rien après ce morceau." else "Maintenez pour déplacer · glissez à gauche pour retirer",
                    color = OnPlayer.copy(alpha = 0.4f), fontSize = 11.5.sp, modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
        val queueKeys = order.map { it.second }.toSet()
        items(order.size, key = { order[it].second }) { i ->
            val (entry, key) = order[i]
            val isDragged = key == dragging
            val lift by animateFloatAsState(if (isDragged) 1f else 0f, label = "lift")
            QueueCard(
                entry.value,
                modifier = Modifier
                    .then(if (isDragged) Modifier else Modifier.animateItem())
                    .zIndex(if (isDragged) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragged) dragOffset else 0f
                        scaleX = 1f + 0.03f * lift; scaleY = 1f + 0.03f * lift
                    },
                lifted = lift,
                onClick = { player.skipTo(entry.index) },
                onRemove = { player.remove(entry.index) },
                reorder = Modifier.pointerInput(key) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            dragging = key; dragOffset = 0f
                            dragFrom = order.indexOfFirst { it.second == key }
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount.y
                            val items = listState.layoutInfo.visibleItemsInfo
                            val me = items.firstOrNull { it.key == key } ?: return@detectDragGesturesAfterLongPress
                            val center = me.offset + dragOffset + me.size / 2f
                            // Seuls les morceaux à suivre sont des places possibles
                            val target = items.firstOrNull { it.key != key && it.key in queueKeys && center >= it.offset && center <= it.offset + it.size }
                            if (target != null) {
                                val from = order.indexOfFirst { it.second == key }
                                val to = order.indexOfFirst { it.second == target.key }
                                if (from >= 0 && to >= 0) {
                                    order = order.toMutableList().apply { add(to, removeAt(from)) }
                                    dragOffset += (me.offset - target.offset).toFloat()
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                }
                            }
                        },
                        onDragEnd = {
                            val to = order.indexOfFirst { it.second == key }
                            val from = dragFrom
                            dragging = null; dragOffset = 0f
                            // Le lecteur déplace l'élément à la place de celui qu'il remplace
                            if (from >= 0 && to >= 0 && from != to) player.move(state.upNext[from].index, state.upNext[to].index)
                        },
                        onDragCancel = {
                            dragging = null; dragOffset = 0f
                            order = state.upNext.zip(keysOf(state.upNext))
                        },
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
                    Text("Historique d'écoute", color = OnPlayer, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("Les 50 derniers morceaux, sur tous vos appareils", color = OnPlayer.copy(alpha = 0.45f), fontSize = 12.sp)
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
                    Text("Aucun morceau écouté pour l'instant.", color = OnPlayer.copy(alpha = 0.5f), fontSize = 13.sp, modifier = Modifier.padding(4.dp))
                }
                else -> items(list.size, key = { "r:" + list[it].path }) { i ->
                    // Un tap le joue tout de suite, inséré juste après le morceau en cours
                    TrackLine(list[i], Modifier.animateItem(), onClick = { player.playNow(list[i]) })
                }
            }
        }
    }
}

/** Titre de section du panneau : libellé d'accent espacé, détail discret à droite. */
@Composable
private fun SectionHead(title: String, detail: String?) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title.uppercase(), color = Rm.colors.accentText, modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
        )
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
                Text("EN COURS", color = Rm.colors.accentText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.em))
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
    track: Track, modifier: Modifier, lifted: Float,
    onClick: () -> Unit, onRemove: () -> Unit, reorder: Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    val scope = rememberCoroutineScope()
    val swipe = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    val revealed = (-swipe.value).coerceAtLeast(0f)
    val armed = revealed > width * 0.35f
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(armed) { if (armed) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) }

    Box(modifier.fillMaxWidth().onSizeChanged { width = it.width.coerceAtLeast(1) }) {
        // Ce que découvre le balayage : une pastille rouge qui grandit avec le geste
        if (revealed > 0f) {
            val density = LocalDensity.current
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        .width(with(density) { (revealed - 6.dp.toPx()).coerceAtLeast(0f).toDp() })
                        .clip(shape).background(Rm.colors.danger.copy(alpha = if (armed) 0.95f else 0.6f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.DeleteOutline, "Retirer", tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { translationX = swipe.value }
                .clip(shape)
                .background(Color.White.copy(alpha = 0.055f + 0.10f * lifted))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { swipe.snapTo((swipe.value + amount).coerceIn(-size.width.toFloat(), 0f)) }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (-swipe.value > size.width * 0.35f) {
                                    swipe.animateTo(-size.width.toFloat(), tween(180)); onRemove(); swipe.snapTo(0f)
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
            Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.size(46.dp), RoundedCornerShape(9.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(track.title, color = OnPlayer, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOfNotNull(track.artist, track.duration?.let { formatTime(it) }).joinToString("  ·  "),
                    color = OnPlayer.copy(alpha = 0.55f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
        }
    }
}
