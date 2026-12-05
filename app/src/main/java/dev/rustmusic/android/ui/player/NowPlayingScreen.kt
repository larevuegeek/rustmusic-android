package dev.rustmusic.android.ui.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.NetworkDevice
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.BlurredArtwork
import dev.rustmusic.android.ui.components.GlassSegmentedBar
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.SystemBarIcons
import dev.rustmusic.android.ui.components.drawVinylDisc
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.theme.DisplayFamily
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Panel { Artwork, Lyrics, Info, Queue }

/**
 * Ce que la coquille sait du lecteur plein écran ouvert : affiché et pas glissé vers le bas, il
 * cache tout ce qui est dessous. À lire au dessin seulement.
 */
@Stable
class PlayerCover {
    internal var drag by mutableStateOf<State<Float>?>(null)

    /** Le lecteur est affiché, à sa place (aucun glissement en cours). */
    val opaque: Boolean get() = drag?.value == 0f
}

/**
 * Le lecteur plein écran. Il ne lit l'état du lecteur que par petits morceaux (morceau, favori,
 * boutons, position) : un événement de lecture ne recompose que ce qui en dépend. [cover] apprend
 * à la coquille quand il couvre tout l'écran.
 */
@Composable
fun NowPlayingScreen(onClose: () -> Unit, cover: PlayerCover? = null) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val player = app.player
    val current by player.current.collectAsStateWithLifecycle()
    val likedPaths = app.repository.liked.collectAsStateWithLifecycle()
    val output by player.output.collectAsStateWithLifecycle()
    val track = current ?: return
    val liked by remember(track.path) { derivedStateOf { track.path in likedPaths.value } }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var panel by rememberSaveable { mutableStateOf(Panel.Artwork) }
    var sleepMenu by remember { mutableStateOf(false) }
    if (sleepMenu) SleepTimerSheet { sleepMenu = false }
    // Ici plutôt que dans la barre du haut : le choix ouvert survit au passage d'une à deux colonnes
    val openOutput = rememberOutputPicker()
    val colors = rememberArtColors(track.thumbnailPath, track.album ?: track.title)
    val page = Rm.colors.background
    val glass = rememberHazeState()

    // Glisser vers le bas pour fermer
    val drag = remember { Animatable(0f) }
    if (cover != null) {
        DisposableEffect(cover, drag) {
            cover.drag = drag.asState()
            onDispose { cover.drag = null }
        }
    }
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
            .testTag("now-playing")
            .fillMaxSize()
            .offset { IntOffset(0, drag.value.roundToInt()) }
            .graphicsLayer {
                val f = (drag.value / (closeThreshold * 3)).coerceIn(0f, 0.08f)
                scaleX = 1f - f; scaleY = 1f - f
                shape = RoundedCornerShape((drag.value / 8).coerceAtMost(28f).dp)
                clip = true
            }
            // Les couleurs de la pochette, en fondu, lues au dessin
            .drawBehind { drawRect(Brush.verticalGradient(listOf(lerp(colors.top, Color.Black, 0.35f), lerp(colors.bottom, Color.Black, 0.5f), page))) }
            // Bloquer les touches vers l'écran en dessous
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        // Fond : la pochette elle-même, très floutée, sous un voile qui s'assombrit vers le bas.
        // C'est aussi la source du verre liquide des boutons.
        Box(Modifier.fillMaxSize().hazeSource(glass)) {
            BlurredArtwork(
                track.thumbnailPath, track.title, 70.dp,
                Modifier.fillMaxSize().graphicsLayer { alpha = 0.9f; scaleX = 1.45f; scaleY = 1.45f },
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.32f), 0.45f to Color.Black.copy(alpha = 0.42f), 0.75f to page.copy(alpha = 0.78f), 1f to page.copy(alpha = 0.92f))))
        }

        val onArtist = { if (track.libraryId != null && track.artistId != null) openAndClose(ArtistRoute(track.libraryId, track.artistId)) }
        val onAlbum = { if (track.libraryId != null && track.albumId != null) openAndClose(AlbumRoute(track.libraryId, track.albumId)) }
        val onLike: () -> Unit = { scope.launch { runCatching { app.repository.setLiked(track, !liked) }.onFailure { nav.toast(it.readable()) } } }
        val topBar = @Composable {
            TopBar(
                track, output, Modifier.then(dismissGesture),
                onClose = onClose, onAlbum = onAlbum, onOutput = openOutput,
                onSleep = { sleepMenu = true },
                onMore = { nav.trackMenu(track) },
            )
        }

        CompositionLocalProvider(LocalPlayerGlass provides glass) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Tablette à l'horizontale : le lecteur à gauche, paroles, infos ou file d'attente à droite
                val twoColumns = maxWidth >= 840.dp && maxWidth > maxHeight
                if (twoColumns) {
                    // À droite, toujours un panneau : la file d'attente quand aucun n'est choisi
                    val side = if (panel == Panel.Artwork) Panel.Queue else panel
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 32.dp)) {
                        topBar()
                        Row(Modifier.weight(1f).fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                            Column(Modifier.weight(0.46f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                                BigArtwork(track, colors, Modifier.weight(1f).fillMaxWidth().then(dismissGesture))
                                TitleRow(track, liked = liked, onArtist = onArtist, onAlbum = onAlbum, onLike = onLike)
                                Scrubber()
                                Spacer(Modifier.height(4.dp))
                                Controls()
                                // Le lecteur couvre la barre du bas et son volume : la réglette est ici
                                VolumeControl(output != null, Modifier.padding(top = 6.dp), width = 220.dp)
                            }
                            Column(Modifier.weight(0.54f).fillMaxHeight()) {
                                PanelBar(side) { p -> panel = p }
                                AnimatedContent(
                                    targetState = side,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    label = "side",
                                ) { p ->
                                    when (p) {
                                        Panel.Lyrics -> LyricsPanel(track, Modifier.fillMaxSize())
                                        Panel.Info -> InfoPanel(track, Modifier.fillMaxSize())
                                        else -> QueuePanel(Modifier.fillMaxSize())
                                    }
                                }
                            }
                        }
                    }
                } else Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    topBar()

                    AnimatedContent(
                        targetState = panel,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        label = "panel",
                    ) { p ->
                        when (p) {
                            Panel.Artwork -> Column(Modifier.fillMaxSize()) {
                                BigArtwork(track, colors, Modifier.weight(1f).fillMaxWidth().then(dismissGesture))
                                TitleRow(track, liked = liked, onArtist = onArtist, onAlbum = onAlbum, onLike = onLike)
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
                    Controls()
                    // Sur un appareil du réseau, les touches du téléphone n'y changent rien : sa réglette ici
                    if (output != null) VolumeControl(remote = true, Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp), width = 220.dp)
                    Spacer(Modifier.height(12.dp))
                    PanelBar(panel) { p -> panel = if (panel == p) Panel.Artwork else p }
                }
            }
        }
    }
}

/** Fermer, « Écouter sur… », l'album du morceau, minuterie, menu du morceau : boutons ronds en verre. */
@Composable
private fun TopBar(
    track: Track, output: NetworkDevice?, modifier: Modifier,
    onClose: () -> Unit, onAlbum: () -> Unit, onOutput: () -> Unit, onSleep: () -> Unit, onMore: () -> Unit,
) {
    Row(modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassCircle(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.player_close), onClose, iconSize = 26.dp)
        // « Écouter sur… » à gauche, face à la lune à droite : le titre reste centré
        Spacer(Modifier.width(8.dp))
        val remote = output != null
        GlassCircle(outputIcon(remote), stringResource(R.string.player_listen_on), onOutput, iconSize = 21.dp, tint = if (remote) Rm.colors.accentText else OnPlayer)
        Column(
            Modifier.weight(1f).padding(horizontal = 10.dp).clip(RoundedCornerShape(10.dp)).clickable(enabled = track.albumId != null, onClick = onAlbum).padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Overline(
                output?.let { stringResource(R.string.player_on_device_caps, it.name.uppercase()) } ?: stringResource(R.string.player_from_album),
                fontSize = 10.sp, letterSpacing = 0.16.em, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                track.album ?: track.title, color = OnPlayer, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        SleepButton(onSleep)
        Spacer(Modifier.width(8.dp))
        GlassCircle(Icons.Rounded.MoreHoriz, stringResource(R.string.player_more_actions), onMore)
    }
}

/**
 * La pochette, avec un vinyle qui sort de derrière pendant la lecture : la pochette en étiquette,
 * le disque tourne. En pause, le disque rentre et la pochette se rétracte un peu. Les animations
 * (sortie du disque, ombre, teinte de la pochette) ne sont lues qu'au placement et au dessin.
 */
@Composable
private fun BigArtwork(track: Track, colors: ArtColors, modifier: Modifier) {
    val playing by LocalContext.current.app.player.isPlaying.collectAsStateWithLifecycle()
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
        Box(
            Modifier.size(side).offset { IntOffset((-peek / 2).roundToPx(), 0) }.graphicsLayer { scaleX = scale; scaleY = scale },
            contentAlignment = Alignment.Center,
        ) {
            // Le disque, derrière la pochette
            Box(
                Modifier.size(side * 0.94f).offset { IntOffset(peek.roundToPx(), 0) }
                    .tintedShadow(22.dp, CircleShape, colors)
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
                    Modifier.size(side).tintedShadow(shape, colors) { elevation },
                ) {
                    Artwork(path, track.album ?: track.title, Modifier.fillMaxSize(), shape, full = true)
                    Box(Modifier.fillMaxSize().border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.White.copy(alpha = 0.08f))), shape))
                }
            }
        }
    }
}

/** Comme `shadow(elevation, shape, ambientColor = haut de la pochette, spotColor = noir)`, lu au dessin. */
private fun Modifier.tintedShadow(shape: Shape, colors: ArtColors, elevation: () -> Dp): Modifier = graphicsLayer {
    shadowElevation = elevation().toPx()
    this.shape = shape
    clip = true
    ambientShadowColor = colors.top
    spotShadowColor = Color.Black
}

private fun Modifier.tintedShadow(elevation: Dp, shape: Shape, colors: ArtColors): Modifier = tintedShadow(shape, colors) { elevation }

/** Titre, artiste, album et année (qui mènent à leur page), et « J'aime ». */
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
            if (liked) Glyphs.Liked else Glyphs.Like, stringResource(if (liked) R.string.player_unlike else R.string.player_like), onLike,
            size = 46.dp, iconSize = 24.dp, tint = if (liked) Rm.colors.accentText else OnPlayer,
        )
    }
}

/** En-tête réduit au-dessus d'un panneau : petite pochette, titre et artiste. */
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

/** Les panneaux de la barre du bas, dans l'ordre. */
private val PanelTabs = listOf(
    Triple(Panel.Lyrics, Icons.Rounded.FormatQuote, R.string.player_tab_lyrics),
    Triple(Panel.Info, Icons.Rounded.Info, R.string.player_tab_info),
    Triple(Panel.Queue, Icons.AutoMirrored.Rounded.QueueMusic, R.string.player_tab_queue),
)

/**
 * Paroles, Infos, À suivre : capsule de verre comme la barre d'onglets, pastille qui glisse sous
 * le panneau ouvert (aucune quand c'est la pochette).
 */
@Composable
private fun PanelBar(panel: Panel, onToggle: (Panel) -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    GlassSegmentedBar(
        count = PanelTabs.size,
        selected = PanelTabs.indexOfFirst { it.first == panel },
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp)
            .height(52.dp)
            .liquidGlass(LocalPlayerGlass.current, shape)
            .padding(4.dp),
        fadePill = true,
    ) { i ->
        val (p, icon, label) = PanelTabs[i]
        val active = p == panel
        val tint = if (active) OnPlayer else OnPlayer.copy(alpha = 0.62f)
        Row(
            Modifier.weight(1f).fillMaxHeight().clip(shape).clickable(role = Role.Tab) { onToggle(p) },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
            Text(stringResource(label), color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
