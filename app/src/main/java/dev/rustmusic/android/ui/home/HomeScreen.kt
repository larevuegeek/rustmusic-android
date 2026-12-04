package dev.rustmusic.android.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import dev.rustmusic.android.ui.components.drawVinylDisc
import dev.rustmusic.android.ui.mixes.MixCard
import dev.rustmusic.android.ui.mixes.dailyGenreMixes
import dev.rustmusic.android.ui.mixes.featuredMixes
import dev.rustmusic.android.ui.mixes.genreCovers
import dev.rustmusic.android.ui.mixes.genreMixes
import dev.rustmusic.android.ui.mixes.playMix
import dev.rustmusic.android.ui.mixes.route
import dev.rustmusic.android.ui.theme.parseColor
import dev.rustmusic.android.ui.mixes.Mix
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.res.painterResource
import dev.rustmusic.android.ui.components.genreIconRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.rustmusic.android.ui.components.RustMusicIcon
import dev.rustmusic.android.ui.components.RustMusicWordmark
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.theme.TextFamily
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.GenreMix
import dev.rustmusic.android.data.LibraryPin
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.RecentFile
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.AlbumsRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LikedRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.MixRoute
import dev.rustmusic.android.ui.PlaylistRoute
import dev.rustmusic.android.ui.PlaylistsRoute
import dev.rustmusic.android.ui.SettingsRoute
import dev.rustmusic.android.ui.components.AlbumCard
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.library.LibrarySwitcher
import dev.rustmusic.android.ui.onboarding.ProfileAvatar
import dev.rustmusic.android.ui.theme.DisplayFamily
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Calendar

data class HomeData(
    val recent: List<RecentFile>,
    val mixes: List<Mix>,
    val genres: List<GenreMix>,
    val genreCovers: Map<String, List<String>>,
    /** Pochette de chaque écoute récente (celle de son album si le fichier n'en a pas). */
    val recentCovers: Map<String, String?>,
    val pins: List<LibraryPin>,
    val recentlyAdded: List<Album>,
    val playlists: List<Playlist>,
    val covers: Map<String, List<String>>,
    val libraryId: Long,
)

private suspend fun loadHome(repo: Repository): HomeData = coroutineScope {
    val libraryId = repo.libraryId()
    val recent = async { repo.recent().distinctBy { it.path }.take(20) }
    val genres = async { repo.mixGenres() }
    val pins = async { repo.pins() }
    val albums = async { runCatching { repo.albums() }.getOrDefault(emptyList()) }
    val playlists = async { runCatching { repo.playlists() }.getOrDefault(emptyList()) }
    val covers = async { repo.collectionCovers() }
    val featured = async { repo.featuredMixes() }
    val g = genres.await()
    val all = albums.await()
    val topGenres = g.filter { it.tracks > 0 }.sortedByDescending { it.tracks }.take(10)
    HomeData(
        recent = recent.await(),
        mixes = featured.await() + dailyGenreMixes(genreMixes(g, all)),
        genres = topGenres,
        genreCovers = topGenres.associate { it.name to genreCovers(all, it.name, 3) },
        recentCovers = recent.await().associate { r ->
            r.path to (r.thumbnailPath ?: all.firstOrNull { a ->
                a.cover != null && a.title.equals(r.album, ignoreCase = true) && (r.artist == null || a.artist.equals(r.artist, ignoreCase = true))
            }?.cover ?: all.firstOrNull { a -> a.cover != null && a.title.equals(r.album, ignoreCase = true) }?.cover)
        },
        pins = pins.await(),
        recentlyAdded = all.filter { !it.participation }.sortedByDescending { it.createdAt ?: "" }.take(24),
        playlists = playlists.await(),
        covers = covers.await(),
        libraryId = libraryId,
    )
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Bonjour"
    in 12..17 -> "Bon après-midi"
    else -> "Bonsoir"
}

/** Un raccourci de la grille du haut. */
private data class Shortcut(
    /** Identifiant stable, pour pouvoir le masquer. */
    val key: String,
    val title: String,
    val subtitle: String,
    val cover: String?,
    val covers: List<String>? = null,
    val liked: Boolean = false,
    /** Couleur de l'étiquette du vinyle quand il n'y a pas de pochette. */
    val color: Color? = null,
    val open: () -> Unit,
)

@Composable
fun HomeScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val profil = LocalProfil.current
    val scope = rememberCoroutineScope()
    val loaded = rememberLoad("home") { loadHome(app.repository) }
    val playlistsVersion by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val session by app.store.state.collectAsStateWithLifecycle()
    val profilKey = session.profilId ?: 0L
    // Mode édition des raccourcis (appui long) : les tuiles tremblent, « − » pour masquer
    var editing by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = editing) { editing = false }
    LaunchedEffect(playlistsVersion) { if (playlistsVersion > 0) loaded.reload() }

    fun playRecent(list: List<RecentFile>, index: Int, resume: Boolean = false) = scope.launch {
        runCatching { app.repository.tracksByPaths(list.map { it.path }) }
            .onSuccess { tracks ->
                val start = tracks.indexOfFirst { it.path == list[index].path }.coerceAtLeast(0)
                val position = if (resume) (list[index].lastPosition * 1000).toLong() else 0L
                app.player.play(tracks, start, startPositionMs = position)
            }
            .onFailure { nav.toast(it.readable()) }
    }

    RootScaffold(
        title = "Écouter",
        refreshing = (loaded.state as? Load.Ok)?.refreshing == true,
        onRefresh = loaded.reload,
        largeTitle = {
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 6.dp)) {
                // Barre de marque : logo et nom à gauche, profil à droite
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RustMusicIcon(30.dp)
                    Spacer(Modifier.width(9.dp))
                    RustMusicWordmark(fontSize = 18.sp)
                    Spacer(Modifier.weight(1f))
                    ProfileAvatar(
                        profil,
                        Modifier.size(38.dp).clip(CircleShape).clickable(onClickLabel = "Profil et réglages", role = Role.Button) { nav.open(SettingsRoute) },
                    )
                }
                Spacer(Modifier.height(18.dp))
                LibrarySwitcher()
                Text(
                    "${greeting()}${profil?.name?.let { ", $it" } ?: ""}",
                    color = Rm.colors.label,
                    style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.04).em),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        },
    ) {
        loadItems(loaded) { data ->
            if (data.recent.isEmpty() && data.recentlyAdded.isEmpty()) {
                item { EmptyState("Bibliothèque vide", "Ajoutez des dossiers de musique depuis l'interface web du serveur, puis lancez un scan.", Icons.Rounded.Headphones) }
                return@loadItems
            }

            data.recent.firstOrNull()?.let { last ->
                item(key = "resume") { ResumeHero(last) { playRecent(data.recent, 0, resume = true) } }
            }

            val shortcuts = buildList {
                add(Shortcut("liked", "Titres aimés", "Vos favoris", null, liked = true) { nav.open(LikedRoute) })
                data.pins.forEach { p ->
                    add(Shortcut("pin:${p.kind}:${p.id}", p.title, p.subtitle ?: if (p.kind == "album") "Album" else "Artiste", p.cover) {
                        if (p.kind == "album") nav.open(AlbumRoute(data.libraryId, p.id)) else nav.open(ArtistRoute(data.libraryId, p.id))
                    })
                }
                data.playlists.forEach { p ->
                    add(Shortcut(
                        "playlist:${p.id}", p.name, "Playlist · ${plural(p.trackCount, "titre", "titres")}", p.cover,
                        (data.covers["playlist:${p.id}"] ?: listOfNotNull(p.cover)).ifEmpty { null },
                        color = parseColor(p.color),
                    ) { nav.open(PlaylistRoute(p.id)) })
                }
                data.recent.drop(1).forEachIndexed { i, r ->
                    add(Shortcut("recent:${r.path}", r.title ?: r.path.substringAfterLast('/'), r.artist ?: r.album ?: "Écouté récemment", data.recentCovers[r.path]) { playRecent(data.recent, i + 1) })
                }
            }.distinctBy { it.title }.filter { "$profilKey|${it.key}" !in session.hiddenShortcuts }.take(6)
            val hiddenCount = session.hiddenShortcuts.count { it.startsWith("$profilKey|") }
            if (shortcuts.isNotEmpty()) item(key = "shortcuts") {
                ShortcutGrid(
                    shortcuts, editing, hiddenCount,
                    onEdit = { editing = it },
                    onHide = { s -> scope.launch { app.store.update { it.copy(hiddenShortcuts = it.hiddenShortcuts + "$profilKey|${s.key}") } } },
                    onRestore = { scope.launch { app.store.update { st -> st.copy(hiddenShortcuts = st.hiddenShortcuts.filterNot { it.startsWith("$profilKey|") }.toSet()) } } },
                )
            }

            if (data.mixes.isNotEmpty()) {
                item { SectionHeader("Mix pour vous") }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(data.mixes.size) { i ->
                            val mix = data.mixes[i]
                            MixCard(mix, onPlay = { scope.playMix(app, nav, mix) }) { nav.open(mix.route()) }
                        }
                    }
                }
            }

            if (data.recentlyAdded.isNotEmpty()) {
                item { SectionHeader("Ajoutés récemment", onSeeAll = { nav.open(AlbumsRoute) }) }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(data.recentlyAdded.size, key = { data.recentlyAdded[it].id }) { i ->
                            val a = data.recentlyAdded[i]
                            AlbumCard(
                                a.title, listOfNotNull(a.artist.ifBlank { null }, a.year?.toString()).joinToString(" · "), a.cover,
                                width = 148.dp, badge = a.quality(),
                            ) { nav.open(AlbumRoute(a.libraryId, a.id)) }
                        }
                    }
                }
            }

            if (data.playlists.isNotEmpty()) {
                item { SectionHeader("Vos playlists", onSeeAll = { nav.open(PlaylistsRoute) }) }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(data.playlists.size, key = { data.playlists[it].id }) { i ->
                            val p = data.playlists[i]
                            PlaylistSleeve(p, data.covers["playlist:${p.id}"] ?: listOfNotNull(p.cover)) { nav.open(PlaylistRoute(p.id)) }
                        }
                    }
                }
            }

            if (data.genres.isNotEmpty()) {
                item { SectionHeader("Explorer par genre") }
                item { GenreGrid(data.genres, data.genreCovers) { nav.open(GenreRoute(it)) } }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

/**
 * « Reprendre l'écoute » : grande carte en verre sur la pochette floutée (comme la 0.5),
 * titre en grand, progression, bouton vert.
 */
@Composable
private fun ResumeHero(last: RecentFile, onResume: () -> Unit) {
    val c = Rm.colors
    val duration = last.duration ?: 0.0
    val position = last.lastPosition.coerceIn(0.0, duration.coerceAtLeast(0.0))
    val fraction = if (duration > 0) (position / duration).toFloat().coerceIn(0f, 1f) else 0f
    val shape = RoundedCornerShape(28.dp)
    val title = last.title ?: last.path.substringAfterLast('/')
    Box(
        Modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF121614))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.12f))), shape)
            .clickable(onClickLabel = "Reprendre la lecture", onClick = onResume),
    ) {
        // Pochette floutée en fond, puis voile sombre qui s'épaissit vers la droite
        Artwork(
            last.thumbnailPath, last.album ?: title,
            Modifier.matchParentSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f; alpha = 1f }.blur(36.dp),
            RoundedCornerShape(0.dp),
        )
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color(0x330A0C0B), Color(0x7A0A0C0B), Color(0xC70A0C0B)))))
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Artwork(last.thumbnailPath, last.album ?: title, Modifier.size(92.dp).coverShadow(RoundedCornerShape(14.dp), 16.dp), RoundedCornerShape(14.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "REPRENDRE L'ÉCOUTE", color = c.accentText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 25.sp, letterSpacing = (-0.03).em),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        listOfNotNull(last.artist, last.album).joinToString(" · "),
                        color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(position), color = Color.White.copy(alpha = 0.7f), style = MonoStyle.copy(fontSize = 11.sp))
                Box(Modifier.padding(horizontal = 10.dp).weight(1f).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))) {
                    Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(Color.White))
                }
                Text(formatTime(duration), color = Color.White.copy(alpha = 0.7f), style = MonoStyle.copy(fontSize = 11.sp))
            }
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.height(44.dp).clip(CircleShape).background(c.accent).clickable(onClickLabel = "Reprendre la lecture", onClick = onResume).padding(start = 14.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reprendre", color = c.onAccent, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/**
 * Grille de 6 raccourcis sur deux colonnes : tuiles de verre, pochette arrondie posée dedans,
 * titre et sous-titre. Sans pochette, un petit vinyle à l'étiquette colorée.
 * Appui long : mode édition comme sur iPhone, les tuiles tremblent et une pastille « − » au coin
 * supérieur droit masque la tuile.
 */
@Composable
private fun ShortcutGrid(
    items: List<Shortcut>,
    editing: Boolean,
    hiddenCount: Int,
    onEdit: (Boolean) -> Unit,
    onHide: (Shortcut) -> Unit,
    onRestore: () -> Unit,
) {
    val c = Rm.colors
    val shape = RoundedCornerShape(16.dp)
    val art = RoundedCornerShape(10.dp)
    val haptics = LocalHapticFeedback.current
    // Chaque case garde 7 dp en haut et à droite pour la pastille « − » : elle reste dans la zone
    // tactile de la case (un toucher hors du cadre de son parent n'arrive jamais).
    Column(Modifier.padding(start = 20.dp, end = 13.dp, bottom = 4.dp)) {
        AnimatedVisibility(editing, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(Modifier.fillMaxWidth().padding(end = 7.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Touchez − pour masquer", color = c.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (hiddenCount > 0) {
                    Text(
                        "Réafficher ($hiddenCount)", color = c.accentText, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(CircleShape).clickable(onClick = onRestore).padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    "OK", color = c.onAccent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(CircleShape).background(c.accent).clickable(onClickLabel = "Terminer") { onEdit(false) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }
        val wobble = rememberInfiniteTransition(label = "wobble")
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            items.chunked(2).forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEachIndexed { col, s ->
                        val index = r * 2 + col
                        // Chaque tuile a son propre rythme, pour que le tremblement paraisse naturel
                        val angle by wobble.animateFloat(
                            -1.1f, 1.1f,
                            infiniteRepeatable(tween(125 + (index % 3) * 12, easing = LinearEasing), RepeatMode.Reverse, StartOffset(index * 47)),
                            label = "angle",
                        )
                        val badge by animateFloatAsState(if (editing) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "badge")
                        Box(Modifier.weight(1f).graphicsLayer { rotationZ = if (editing) angle else 0f }) {
                            Row(
                                Modifier
                                    .padding(top = 7.dp, end = 7.dp)
                                    .fillMaxWidth()
                                    .height(64.dp)
                                    .clip(shape)
                                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.075f else 0.6f), Color.White.copy(alpha = if (c.isDark) 0.035f else 0.3f))))
                                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.13f else 0.8f), Color.White.copy(alpha = if (c.isDark) 0.03f else 0.4f))), shape)
                                    .combinedClickable(
                                        onClick = { if (editing) onEdit(false) else s.open() },
                                        onLongClickLabel = "Modifier les raccourcis",
                                        onLongClick = { if (!editing) { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(true) } },
                                    )
                                    .padding(start = 8.dp, end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val box = Modifier.size(48.dp)
                                when {
                                    s.liked -> Box(
                                        box.coverShadow(art, 6.dp).clip(art).background(Brush.linearGradient(listOf(lerp(c.accent, Color.White, 0.15f), lerp(c.accent, Color.Black, 0.45f)))),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(Glyphs.Liked, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                                    s.covers != null -> Mosaic(s.covers, s.title, box.coverShadow(art, 6.dp), art)
                                    s.cover != null -> Artwork(s.cover, s.title, box.coverShadow(art, 6.dp), art)
                                    else -> MiniVinyl(s.color ?: Color.hsv(hueOf(s.title), 0.55f, 0.62f), box)
                                }
                                Column(Modifier.padding(start = 11.dp).weight(1f)) {
                                    Text(
                                        s.title, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
                                    )
                                    Text(s.subtitle, color = c.secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            // Pastille « − », à cheval sur le coin supérieur droit ; la zone de toucher
                            // (34 dp) déborde vers la tuile, jamais hors de la case
                            if (badge > 0.01f) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(34.dp)
                                        .clickable(
                                            interactionSource = null, indication = null,
                                            onClickLabel = "Masquer ${s.title}", role = Role.Button,
                                        ) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onHide(s)
                                        },
                                    contentAlignment = Alignment.TopEnd,
                                ) {
                                Box(
                                    Modifier
                                        .graphicsLayer { scaleX = badge; scaleY = badge; alpha = badge.coerceIn(0f, 1f) }
                                        .size(24.dp)
                                        .shadow(6.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(Color(0xFF3A3F3C))
                                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) { Box(Modifier.size(width = 10.dp, height = 2.dp).clip(CircleShape).background(Color.White)) }
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** Petit vinyle, pour ce qui n'a pas de pochette. */
@Composable
private fun MiniVinyl(color: Color, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
        Box(Modifier.fillMaxSize(0.40f).clip(CircleShape).background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.35f)))))
        Box(Modifier.size(3.dp).clip(CircleShape).background(Color(0xFF0A0B0B)))
    }
}

/** Icône d'un genre, d'après son nom. */
private fun genreIcon(name: String): ImageVector {
    val n = name.lowercase()
    return when {
        listOf("rap", "hip", "r&b", "rnb", "soul", "chanson", "vocal").any { it in n } -> Icons.Rounded.Mic
        listOf("classi", "jazz", "piano", "blues").any { it in n } -> Icons.Rounded.Piano
        listOf("electr", "techno", "house", "dance", "ambient", "synth", "trance").any { it in n } -> Icons.Rounded.GraphicEq
        listOf("rock", "metal", "punk", "indie", "grunge").any { it in n } -> Icons.Rounded.Speaker
        listOf("radio", "podcast").any { it in n } -> Icons.Rounded.Radio
        else -> Icons.Rounded.Album
    }
}

/** Genres en tuiles teintées, comme sur le bureau : deux colonnes sur un téléphone, trois sur tablette. */
@Composable
private fun GenreGrid(genres: List<GenreMix>, covers: Map<String, List<String>>, onOpen: (String) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        val columns = if (maxWidth >= 560.dp) 3 else 2
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            genres.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { g -> GenreTile(g, covers[g.name].orEmpty(), Modifier.weight(1f)) { onOpen(g.name) } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * Tuile de genre : fond sombre teinté, et trois vraies pochettes du genre en éventail dans le
 * coin, comme des disques posés sur une table.
 */
@Composable
private fun GenreTile(genre: GenreMix, covers: List<String>, modifier: Modifier, onClick: () -> Unit) =
    GenreTile(genre.name, plural(genre.tracks, "titre", "titres"), covers, modifier, onClick)

/** La tuile de genre validée, partagée par l'accueil, la bibliothèque et la recherche. */
@Composable
fun GenreTile(name: String, subtitle: String, covers: List<String>, modifier: Modifier, onClick: () -> Unit) {
    val genre = remember(name) { GenreMix(name) }
    val hue = remember(genre.name) { hueOf(genre.name) }
    val shape = RoundedCornerShape(20.dp)
    val glow = Color.hsv(hue, 0.7f, 0.62f)
    val ink = Color.hsv(hue, 0.30f, 0.95f)
    Box(
        modifier
            .height(124.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color.hsv(hue, 0.42f, 0.24f), Color.hsv(hue, 0.35f, 0.09f)), start = Offset.Zero, end = Offset(0f, Float.POSITIVE_INFINITY)))
            .drawBehind {
                val r = size.width * 0.9f
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.38f), Color.Transparent), Offset(size.width, size.height), r), r, Offset(size.width, size.height))
            }
            .clickable(onClick = onClick),
    ) {
        // L'icône du genre comme sur le bureau : Phosphor duotone, pleine, couleur pastel du genre,
        // inclinée, dans le coin supérieur droit, avec une lueur teintée derrière
        val icon = painterResource(remember(genre.name) { genreIconRes(genre.name) })
        val iconModifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-10).dp).size(74.dp).graphicsLayer { rotationZ = -12f }
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            Icon(icon, null, tint = glow.copy(alpha = 0.55f), modifier = iconModifier.blur(14.dp, BlurredEdgeTreatment.Unbounded))
        }
        Icon(icon, null, tint = Color.hsv(hue, 0.30f, 0.96f), modifier = iconModifier)
        if (covers.isNotEmpty()) {
            // Éventail : de gauche à droite, la dernière posée par-dessus ; ombre portée sous chacune
            val fan = listOf(Triple((-58).dp, 36.dp, -14f), Triple(6.dp, 42.dp, 16f), Triple((-24).dp, 24.dp, 2f))
            val cover = RoundedCornerShape(9.dp)
            covers.take(3).forEachIndexed { i, path ->
                val (x, y, angle) = fan[i]
                Artwork(
                    path, genre.name,
                    Modifier.align(Alignment.BottomEnd).offset(x = x, y = y).size(80.dp)
                        .graphicsLayer { rotationZ = angle }
                        .shadow(12.dp, cover, ambientColor = Color.Black, spotColor = Color.Black)
                        .border(0.5.dp, Color.White.copy(alpha = 0.10f), cover),
                    cover,
                )
            }
        }
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(ink.copy(alpha = 0.20f), ink.copy(alpha = 0.04f))), shape))
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, top = 13.dp, end = 58.dp)) {
            // Un mot seul reste sur une ligne et rétrécit au besoin, sans se couper
            BasicText(
                genre.name,
                style = TextStyle(color = Color.White, fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, lineHeight = 1.15.em, letterSpacing = (-0.02).em),
                maxLines = if (' ' in genre.name.trim()) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 17.sp),
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = ink.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

/**
 * Playlist en pochette de disque : la pochette (mosaïque ou couleur de la playlist) et le vinyle
 * qui dépasse sur la droite, étiquette à la couleur de la playlist. Le disque sort un peu plus
 * quand on appuie.
 */
@Composable
private fun PlaylistSleeve(p: Playlist, covers: List<String>, onClick: () -> Unit) = PlaylistSleeve(
    p.name, if (p.isSmart) "Playlist intelligente" else plural(p.trackCount, "titre", "titres"),
    parseColor(p.color) ?: Rm.colors.accent, covers, onClick = onClick,
)

/**
 * La pochette de playlist validée (vinyle qui sort à droite), partagée avec la bibliothèque.
 * [sleeve] : côté de la pochette ; la carte fait ~1,45 fois cette largeur avec le disque.
 */
@Composable
fun PlaylistSleeve(
    name: String, subtitle: String, color: Color, covers: List<String>,
    modifier: Modifier = Modifier, sleeve: Dp = 132.dp, icon: ImageVector = Icons.AutoMirrored.Rounded.QueueMusic, onClick: () -> Unit,
) {
    val c = Rm.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val slide by animateDpAsState(if (pressed) sleeve * 0.53f else sleeve * 0.41f, label = "slide")
    val sleeveShape = RoundedCornerShape(6.dp)
    Column(modifier.width(sleeve * 1.45f).clickable(interaction, indication = null, onClick = onClick)) {
        Box(Modifier.height(sleeve).fillMaxWidth()) {
            Box(Modifier.offset(x = slide).size(sleeve - 6.dp).align(Alignment.CenterStart), contentAlignment = Alignment.Center) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
                Box(Modifier.size((sleeve - 6.dp) * 0.36f).clip(CircleShape).background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.35f)))))
                Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF0A0B0B)))
            }
            Box(Modifier.size(sleeve).coverShadow(sleeveShape, 14.dp).clip(sleeveShape)) {
                if (covers.isNotEmpty()) {
                    Mosaic(covers, name, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                } else {
                    Box(
                        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(lerp(color, Color.Black, 0.15f), lerp(color, Color.Black, 0.65f)))),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(sleeve / 3)) }
                }
                // Reflet de carton glacé
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
                Box(Modifier.fillMaxSize().border(1.dp, Color.White.copy(alpha = 0.08f), sleeveShape))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(name, color = c.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(sleeve))
        Text(subtitle, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}
