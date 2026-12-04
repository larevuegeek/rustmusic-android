package dev.rustmusic.android.ui.player

import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.BlurredEdgeTreatment
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.rustmusic.android.ui.components.glassPill
import dev.rustmusic.android.ui.components.liquidGlass
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import dev.rustmusic.android.ui.components.drawVinylDisc
import dev.rustmusic.android.ui.theme.TextFamily
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.TrackDetails
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.playback.RepeatMode
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.QualityBadge
import dev.rustmusic.android.ui.components.SystemBarIcons
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.qualityLine
import dev.rustmusic.android.ui.theme.DisplayFamily
import dev.rustmusic.android.ui.theme.MonoFamily
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Panel { Artwork, Lyrics, Info, Queue }

/** Texte clair sur le fond sombre du lecteur. */
internal val OnPlayer = Color(0xFFF2F5F3)

@Composable
fun NowPlayingScreen(onClose: () -> Unit) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val player = app.player
    val state by player.state.collectAsStateWithLifecycle()
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    val track = state.current ?: return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var panel by rememberSaveable { mutableStateOf(Panel.Artwork) }
    val colors = rememberArtColors(track.thumbnailPath, track.album ?: track.title)
    val page = Rm.colors.background
    val glass = rememberHazeState()

    // Glisser vers le bas pour fermer
    val drag = remember { Animatable(0f) }
    val closeThreshold = with(density) { 160.dp.toPx() }
    val dismissGesture = Modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragEnd = {
                scope.launch {
                    if (drag.value > closeThreshold) onClose()
                    drag.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                }
            },
            onDragCancel = { scope.launch { drag.animateTo(0f) } },
        ) { _, delta -> scope.launch { drag.snapTo((drag.value + delta).coerceAtLeast(0f)) } }
    }

    fun openAndClose(route: Any) { onClose(); nav.open(route) }

    BackHandler { if (panel != Panel.Artwork) panel = Panel.Artwork else onClose() }

    // Fond sombre : icônes claires dans les barres système tant que le lecteur est ouvert
    SystemBarIcons(lightIcons = true)

    Box(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, drag.value.roundToInt()) }
            .graphicsLayer {
                val f = (drag.value / (closeThreshold * 3)).coerceIn(0f, 0.08f)
                scaleX = 1f - f; scaleY = 1f - f
                shape = RoundedCornerShape((drag.value / 8).coerceAtMost(28f).dp)
                clip = true
            }
            .background(Brush.verticalGradient(listOf(lerp(colors.top, Color.Black, 0.35f), lerp(colors.bottom, Color.Black, 0.5f), page)))
            // Bloquer les touches vers l'écran en dessous
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        // Fond : la pochette elle-même, très floutée, sous un voile qui s'assombrit vers le bas.
        // C'est aussi la source du verre liquide des boutons.
        Box(Modifier.fillMaxSize().hazeSource(glass)) {
            if (Build.VERSION.SDK_INT >= 31) {
                Artwork(
                    track.thumbnailPath, track.title,
                    Modifier.fillMaxSize().graphicsLayer { alpha = 0.9f; scaleX = 1.45f; scaleY = 1.45f }.blur(70.dp, BlurredEdgeTreatment.Rectangle),
                    RectangleShape, full = true,
                )
            }
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.32f), 0.45f to Color.Black.copy(alpha = 0.42f), 0.75f to page.copy(alpha = 0.78f), 1f to page.copy(alpha = 0.92f))))
        }

        CompositionLocalProvider(LocalPlayerGlass provides glass) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopBar(
                track, Modifier.then(dismissGesture),
                onClose = onClose,
                onAlbum = { if (track.libraryId != null && track.albumId != null) openAndClose(AlbumRoute(track.libraryId, track.albumId)) },
                onMore = { nav.trackMenu(track) },
            )

            AnimatedContent(
                targetState = panel,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "panel",
            ) { p ->
                when (p) {
                    Panel.Artwork -> Column(Modifier.fillMaxSize()) {
                        BigArtwork(track, state.isPlaying, colors.top, Modifier.weight(1f).fillMaxWidth().then(dismissGesture))
                        TitleRow(
                            track, liked = track.path in liked,
                            onArtist = { if (track.libraryId != null && track.artistId != null) openAndClose(ArtistRoute(track.libraryId, track.artistId)) },
                            onAlbum = { if (track.libraryId != null && track.albumId != null) openAndClose(AlbumRoute(track.libraryId, track.albumId)) },
                            onLike = { scope.launch { runCatching { app.repository.setLiked(track, track.path !in liked) }.onFailure { nav.toast(it.readable()) } } },
                        )
                    }
                    Panel.Lyrics -> Column(Modifier.fillMaxSize()) {
                        CompactHeader(track, Modifier.then(dismissGesture))
                        LyricsPanel(track, Modifier.weight(1f))
                    }
                    Panel.Info -> Column(Modifier.fillMaxSize()) {
                        CompactHeader(track, Modifier.then(dismissGesture))
                        InfoPanel(track, Modifier.weight(1f))
                    }
                    Panel.Queue -> Column(Modifier.fillMaxSize()) {
                        CompactHeader(track, Modifier.then(dismissGesture))
                        QueuePanel(Modifier.weight(1f))
                    }
                }
            }

            Scrubber()
            Spacer(Modifier.height(4.dp))
            Controls(state.isPlaying, state.isBuffering, state.hasNext, state.shuffle, state.repeat)
            Spacer(Modifier.height(12.dp))
            PanelBar(panel) { p -> panel = if (panel == p) Panel.Artwork else p }
        }
        }
    }
}

/** Fermer, « Lecture depuis l'album », menu du morceau : boutons ronds en verre. */
@Composable
private fun TopBar(track: Track, modifier: Modifier, onClose: () -> Unit, onAlbum: () -> Unit, onMore: () -> Unit) {
    Row(modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassCircle(Icons.Rounded.KeyboardArrowDown, "Fermer le lecteur", onClose, iconSize = 26.dp)
        Column(
            Modifier.weight(1f).padding(horizontal = 10.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = track.albumId != null, onClick = onAlbum).padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "LECTURE DEPUIS L'ALBUM", color = Rm.colors.accentText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                track.album ?: track.title, color = OnPlayer, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        GlassCircle(Icons.Rounded.MoreHoriz, "Plus d'actions", onMore)
    }
}

/** Le verre liquide du lecteur floute son fond (la pochette). */
internal val LocalPlayerGlass = staticCompositionLocalOf<HazeState?> { null }

/** Bouton rond en verre liquide (fermer, menu, j'aime). */
@Composable
private fun GlassCircle(icon: ImageVector, description: String, onClick: () -> Unit, size: Dp = 42.dp, iconSize: Dp = 22.dp, tint: Color = OnPlayer) {
    Box(
        Modifier
            .size(size)
            .liquidGlass(LocalPlayerGlass.current, CircleShape, shadow = 14.dp)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(iconSize)) }
}

/**
 * La pochette, avec un vinyle qui sort de derrière pendant la lecture : la pochette en étiquette,
 * le disque tourne. En pause, le disque rentre et la pochette se rétracte un peu.
 */
@Composable
private fun BigArtwork(track: Track, playing: Boolean, tint: Color, modifier: Modifier) {
    val scale by animateFloatAsState(if (playing) 1f else 0.9f, spring(dampingRatio = 0.62f, stiffness = 300f), label = "art")
    val elevation by animateDpAsState(if (playing) 30.dp else 12.dp, label = "shadow")
    val angle = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        if (playing) while (true) {
            angle.snapTo(angle.value % 360f)
            angle.animateTo(angle.value + 360f, tween(7000, easing = LinearEasing))
        }
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // La pochette et le disque qui dépasse (22 %) tiennent dans la largeur
        val side = minOf(maxWidth / 1.24f, maxHeight - 20.dp)
        val peek by animateDpAsState(if (playing) side * 0.22f else 0.dp, spring(dampingRatio = 0.7f, stiffness = 140f), label = "peek")
        val shape = RoundedCornerShape(18.dp)
        Box(Modifier.size(side).offset(x = -peek / 2).graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
            // Le disque, derrière la pochette
            Box(
                Modifier.size(side * 0.94f).offset(x = peek)
                    .shadow(22.dp, CircleShape, ambientColor = tint, spotColor = Color.Black)
                    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.14f))), CircleShape)
                    .graphicsLayer { rotationZ = angle.value },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
                Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.size(side * 0.34f), CircleShape)
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF0A0B0B)))
            }
            AnimatedContent(track.thumbnailPath to track.id, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "cover") { (path, _) ->
                Box(
                    Modifier.size(side).shadow(elevation, shape, ambientColor = tint, spotColor = Color.Black),
                ) {
                    Artwork(path, track.album ?: track.title, Modifier.fillMaxSize(), shape, full = true)
                    Box(Modifier.fillMaxSize().border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.White.copy(alpha = 0.08f))), shape))
                }
            }
        }
    }
}

@Composable
private fun TitleRow(track: Track, liked: Boolean, onArtist: () -> Unit, onAlbum: () -> Unit, onLike: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                track.title, color = OnPlayer, maxLines = 1,
                style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, letterSpacing = (-0.03).em),
                modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2500),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                track.artist ?: "", color = OnPlayer.copy(alpha = 0.68f), fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(enabled = track.artistId != null, onClick = onArtist)
                    .basicMarquee(iterations = Int.MAX_VALUE, initialDelayMillis = 2500),
            )
            // L'album et l'année, qui mènent à la page de l'album
            val year = track.year?.take(4)?.takeIf { it.isNotBlank() }
            if (track.album != null || year != null) {
                Row(
                    Modifier.padding(top = 2.dp).clip(RoundedCornerShape(6.dp)).clickable(enabled = track.albumId != null, onClick = onAlbum),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (track.album != null) {
                        Text(track.album, color = OnPlayer.copy(alpha = 0.5f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    }
                    if (year != null) {
                        Text((if (track.album != null) "  ·  " else "") + year, color = OnPlayer.copy(alpha = 0.5f), fontSize = 14.sp, maxLines = 1)
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        GlassCircle(
            if (liked) Glyphs.Liked else Glyphs.Like, if (liked) "Retirer des favoris" else "J'aime", onLike,
            size = 46.dp, iconSize = 24.dp, tint = if (liked) Rm.colors.accentText else OnPlayer,
        )
    }
}

@Composable
private fun CompactHeader(track: Track, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.size(56.dp), RoundedCornerShape(10.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = OnPlayer, fontFamily = DisplayFamily, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist ?: "", color = OnPlayer.copy(alpha = 0.65f), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Barre de progression d'accent, avec un curseur qui grossit pendant le glissement. */
@Composable
private fun Scrubber() {
    val player = LocalContext.current.app.player
    val state by player.state.collectAsStateWithLifecycle()
    val position by player.position.collectAsStateWithLifecycle()
    val duration = state.durationMs.coerceAtLeast(1)
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val fraction = if (dragging) dragFraction else (position.toFloat() / duration).coerceIn(0f, 1f)
    val thumb by animateDpAsState(if (dragging) 18.dp else 12.dp, label = "thumb")
    val accent = Rm.colors.accent

    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(30.dp)
                .pointerInput(duration) {
                    detectTapGestures { offset -> player.seekTo((offset.x / size.width * duration).toLong()) }
                }
                .pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> dragging = true; dragFraction = (offset.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = { player.seekTo((dragFraction * duration).toLong()); dragging = false },
                        onDragCancel = { dragging = false },
                    ) { change, _ -> dragFraction = (change.position.x / size.width).coerceIn(0f, 1f) }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val width = maxWidth
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(OnPlayer.copy(alpha = 0.18f))) {
                Box(Modifier.fillMaxWidth(fraction).height(4.dp).background(accent))
            }
            Box(
                Modifier.offset(x = (width * fraction - thumb / 2).coerceIn(0.dp, width - thumb))
                    .size(thumb).shadow(4.dp, CircleShape).clip(CircleShape).background(OnPlayer),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val shown = (fraction * duration).toLong()
            Text(formatTime(shown / 1000.0), color = OnPlayer.copy(alpha = 0.6f), fontFamily = MonoFamily, fontSize = 12.sp, modifier = Modifier.widthIn(min = 52.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                state.current?.let { t -> QualityBadge(t.quality(), onDark = true, text = t.qualityLine()) }
            }
            Text(
                "-" + formatTime((duration - shown) / 1000.0), color = OnPlayer.copy(alpha = 0.6f), fontFamily = MonoFamily, fontSize = 12.sp,
                modifier = Modifier.widthIn(min = 52.dp), textAlign = TextAlign.End,
            )
        }
    }
}

@Composable
private fun Controls(playing: Boolean, buffering: Boolean, hasNext: Boolean, shuffle: Boolean, repeat: RepeatMode) {
    val player = LocalContext.current.app.player
    val accent = Rm.colors.accentText
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeButton(Icons.Rounded.Shuffle, if (shuffle) "Désactiver la lecture aléatoire" else "Lecture aléatoire", shuffle, accent) { player.toggleShuffle() }
        ControlButton(Icons.Rounded.SkipPrevious, "Précédent", 40.dp) { player.previous() }
        // Lecture : disque clair, icône sombre
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f), label = "play")
        Box(
            Modifier
                .size(76.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .background(OnPlayer)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                        onTap = { player.togglePlay() },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            if (buffering && !playing) CircularProgressIndicator(Modifier.size(30.dp), color = Color(0xFF0B0D0C), strokeWidth = 2.5.dp)
            else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playing) "Pause" else "Lecture", tint = Color(0xFF0B0D0C), modifier = Modifier.size(40.dp))
        }
        ControlButton(Icons.Rounded.SkipNext, "Suivant", 40.dp, enabled = hasNext) { player.next() }
        ModeButton(
            if (repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            when (repeat) { RepeatMode.OFF -> "Répéter"; RepeatMode.ALL -> "Répéter le titre"; RepeatMode.ONE -> "Ne plus répéter" },
            repeat != RepeatMode.OFF, accent,
        ) { player.cycleRepeat() }
    }
}

/** Aléatoire / répéter : teinte d'accent et point quand actif. */
@Composable
private fun ModeButton(icon: ImageVector, description: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Column(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Switch, onClickLabel = description, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, description, tint = if (active) accent else OnPlayer.copy(alpha = 0.65f), modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(3.dp))
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (active) accent else Color.Transparent))
    }
}

@Composable
private fun ControlButton(icon: ImageVector, description: String, size: Dp, enabled: Boolean = true, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.82f else 1f, spring(dampingRatio = 0.5f), label = "press")
    Box(
        Modifier
            .size(size + 20.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .pointerInput(enabled) {
                detectTapGestures(
                    onPress = {
                        if (!enabled) return@detectTapGestures
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { if (enabled) onClick() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = OnPlayer.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(size))
    }
}

/**
 * Paroles, Infos, À suivre : capsule de verre comme la barre d'onglets, pastille qui glisse sous
 * le panneau ouvert (aucune quand c'est la pochette).
 */
@Composable
private fun PanelBar(panel: Panel, onToggle: (Panel) -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    val items = listOf(
        Triple(Panel.Lyrics, Icons.Rounded.FormatQuote, "Paroles"),
        Triple(Panel.Info, Icons.Rounded.Info, "Infos"),
        Triple(Panel.Queue, Icons.AutoMirrored.Rounded.QueueMusic, "À suivre"),
    )
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp)
            .height(52.dp)
            .liquidGlass(LocalPlayerGlass.current, shape)
            .padding(4.dp),
    ) {
        val w = maxWidth / items.size
        val index = items.indexOfFirst { it.first == panel }
        val x by animateDpAsState(w * index.coerceAtLeast(0), spring(dampingRatio = 0.72f, stiffness = 420f), label = "panel")
        val pill by animateFloatAsState(if (index >= 0) 1f else 0f, label = "pill")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().graphicsLayer { alpha = pill }
                .glassPill(shape),
        )
        Row(Modifier.fillMaxSize()) {
            items.forEach { (p, icon, label) ->
                val active = p == panel
                val tint = if (active) OnPlayer else OnPlayer.copy(alpha = 0.62f)
                Row(
                    Modifier.weight(1f).fillMaxHeight().clip(shape).clickable(role = Role.Tab) { onToggle(p) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ─── Infos ───

@Composable
private fun InfoPanel(track: Track, modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    // Tags du fichier (compositeur, commentaire, totaux…) et nom/taille, lus à part du catalogue
    val details by produceState<TrackDetails?>(null, track.path) { value = app.repository.trackDetails(track.path) }
    val tags = details?.tags
    val file = details?.file
    val format = (track.audioFormat ?: track.extension)?.removePrefix(".")?.uppercase()
    val resolution = listOfNotNull(
        track.bitsPerSample?.takeIf { it > 1 }?.let { "$it bit" },
        track.sampleRate?.takeIf { it > 0 }?.let { "%.1f kHz".format(it / 1000.0).replace(".0 ", " ") },
    ).joinToString(" · ").ifEmpty { null }
    fun ofTotal(n: Int?, total: Int?) = n?.let { if (total != null && total >= it) "$it / $total" else "$it" }
    val technical = listOf(
        "Format" to format,
        "Résolution" to resolution,
        "Débit" to track.bitrate?.takeIf { it > 0 }?.let { "${if (it > 10_000) it / 1000 else it} kb/s" },
        "Canaux" to track.channels?.let { when (it) { 1 -> "Mono"; 2 -> "Stéréo"; else -> "$it canaux" } },
        "Durée" to track.duration?.let { formatTime(it) },
        "Taille" to file?.size?.takeIf { it > 0 }?.let { "%.1f Mo".format(it / 1_048_576.0) },
    )
    val about = listOf(
        "Titre" to track.title,
        "Artiste" to track.artist,
        "Artiste de l'album" to (tags?.albumArtist ?: track.albumArtist),
        "Album" to track.album,
        "Année" to (track.year ?: tags?.year)?.take(4),
        "Genre" to track.genre,
        "Piste" to ofTotal(track.trackNumber, tags?.totalTracks),
        "Disque" to ofTotal(track.discNumber, tags?.totalDiscs).takeIf { track.discNumber > 1 || (tags?.totalDiscs ?: 1) > 1 },
        "Compositeur" to tags?.composer?.takeIf { it.isNotBlank() },
        "Commentaire" to tags?.comment?.takeIf { it.isNotBlank() },
    )
    val listening = listOf(
        "Écoutes" to track.playCount.toString(),
        "Note" to track.rating?.takeIf { it > 0 }?.let { "★ " + "%.1f".format(it).replace(".0", "") + " / 5" },
        "Favori" to if (track.favorite) "Oui" else null,
    )
    val folder = track.path.substringBeforeLast('/', "").ifBlank { null }
    val location = listOf(
        "Fichier" to (file?.filename ?: track.path.substringAfterLast('/')),
        "Dossier" to folder,
    )
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        track.quality()?.let { q ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
                QualityBadge(q, onDark = true)
                Spacer(Modifier.width(10.dp))
                Text(
                    when { q.hiRes -> "Haute résolution, au-delà de la qualité CD"; q.lossless -> "Sans perte, qualité CD"; else -> "Compressé" },
                    color = OnPlayer.copy(alpha = 0.7f), fontSize = 13.sp,
                )
            }
        }
        InfoGroup("Fichier audio", technical, mono = true)
        Spacer(Modifier.height(14.dp))
        InfoGroup("Morceau", about, mono = false)
        Spacer(Modifier.height(14.dp))
        InfoGroup("Écoute", listening, mono = false)
        Spacer(Modifier.height(14.dp))
        InfoGroup("Emplacement", location, mono = true, lines = 4)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun InfoGroup(title: String, rows: List<Pair<String, String?>>, mono: Boolean, lines: Int = 2) {
    val shown = rows.filter { it.second != null }
    if (shown.isEmpty()) return
    Text(title.uppercase(), color = Rm.colors.accentText, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em))
    Spacer(Modifier.height(8.dp))
    // Tuile de verre, comme les cartes de l'app
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.04f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.03f))), shape),
    ) {
        shown.forEachIndexed { i, (label, value) ->
            if (i > 0) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(1.dp).background(OnPlayer.copy(alpha = 0.07f)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                // Le libellé garde sa largeur ; la valeur prend le reste et passe à la ligne si besoin
                Text(label, color = OnPlayer.copy(alpha = 0.6f), fontSize = 14.sp, maxLines = 1, softWrap = false)
                Text(
                    value!!, color = OnPlayer, fontSize = if (mono) 13.sp else 14.sp, fontFamily = if (mono) MonoFamily else null,
                    textAlign = TextAlign.End, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp),
                )
            }
        }
    }
}
