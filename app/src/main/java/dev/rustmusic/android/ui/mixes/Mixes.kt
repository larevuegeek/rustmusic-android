package dev.rustmusic.android.ui.mixes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SubdirectoryArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.shadow
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.SettingsRoute
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.onboarding.ProfileAvatar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.GenreMix
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.MixRoute
import dev.rustmusic.android.ui.Navigator
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.random.Random

data class Mix(
    val kind: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val genre: String? = null,
    val decade: Int? = null,
    val hue: Float,
    /** Pochettes à montrer sur la carte (4 pour une mosaïque). */
    val covers: List<String> = emptyList(),
)

private fun today(): Int = (System.currentTimeMillis() / 86_400_000L).toInt()

/** Les trois mix fixes, avec les pochettes de leur tirage (gardé en cache pour la lecture). */
suspend fun Repository.featuredMixes(): List<Mix> = coroutineScope {
    listOf(
        Mix("oublies", "Redécouvrir", "Des titres que vous n'avez pas écoutés depuis longtemps", "OUBLIÉS", hue = 195f),
        Mix("hires", "Hi-Res", "Qualité studio, 24 bits et plus", "24 BIT +", hue = 40f),
        Mix("hasard", "Au hasard", "Toute votre bibliothèque, mélangée", "ALÉATOIRE", hue = 280f),
    ).map { m ->
        async {
            val tracks = runCatching { mix(m.kind) }.getOrDefault(emptyList())
            m.copy(covers = tracks.distinctBy { it.albumId ?: it.album }.mapNotNull { it.thumbnailPath }.take(4))
        }
    }.awaitAll()
}

/** Pochettes des albums d'un genre, tirées au sort chaque jour. */
fun genreCovers(albums: List<Album>, genre: String, count: Int = 4): List<String> =
    albums.filter { !it.participation && it.genre.equals(genre, ignoreCase = true) }
        .mapNotNull { it.cover }.distinct().shuffled(Random(today() + genre.hashCode())).take(count)

/** Un mix par genre assez fourni, pochettes comprises. */
fun genreMixes(genres: List<GenreMix>, albums: List<Album>): List<Mix> =
    genres.filter { it.tracks >= 10 }.map { g ->
        Mix("genre", g.name, "${g.tracks} titres · ${g.artists} artistes", "GENRE", genre = g.name, hue = hueOf(g.name), covers = genreCovers(albums, g.name))
    }

/** Les deux mix de genre du jour (ils tournent chaque jour). */
fun dailyGenreMixes(all: List<Mix>): List<Mix> {
    val usable = all.take(8)
    if (usable.isEmpty()) return emptyList()
    return (0 until minOf(2, usable.size)).map { usable[(today() + it) % usable.size].let { m -> m.copy(subtitle = "Mix du jour · ${m.subtitle.substringAfter(" · ")}") } }
}

/** Un mix par décennie qui compte au moins quelques albums. */
fun decadeMixes(albums: List<Album>): List<Mix> =
    albums.filter { !it.participation && (it.year ?: 0) in 1900..2100 }
        .groupBy { it.year!! / 10 * 10 }
        .filterValues { it.size >= 5 }
        .toSortedMap(compareByDescending { it })
        .map { (decade, list) ->
            val label = if (decade in 1900..1999) "Années ${decade % 100}" else "Années $decade"
            Mix(
                "decennie", label, "${list.size} albums de $decade à ${decade + 9}", "$decade", decade = decade,
                hue = (decade * 7 % 360).toFloat(),
                covers = list.mapNotNull { it.cover }.distinct().shuffled(Random(today() + decade)).take(4),
            )
        }

/** Lance un mix (le tirage montré sur la carte, s'il existe). */
fun CoroutineScope.playMix(app: dev.rustmusic.android.AppContainer, nav: Navigator, mix: Mix) = launch {
    runCatching { app.repository.mix(mix.kind, mix.genre, mix.decade) }
        .onSuccess { tracks -> if (tracks.isEmpty()) nav.toast("Ce mix est vide pour l'instant") else app.player.play(tracks, shuffle = false) }
        .onFailure { nav.toast(it.readable()) }
}

fun Mix.route() = MixRoute(kind, title, subtitle, genre, hue, decade)

/** Icône d'un mix sans pochette. */
private fun mixIcon(kind: String): ImageVector = when (kind) {
    "oublies" -> Icons.Rounded.History
    "hires" -> Icons.Rounded.GraphicEq
    "hasard" -> Icons.Rounded.Shuffle
    else -> Icons.Rounded.Album
}

/**
 * Carte de mix, comme sur le bureau : mosaïque des pochettes du tirage, voile sombre teinté de la
 * couleur du mix, étiquette et titre en bas, bouton de lecture vert.
 */
@Composable
fun MixCard(mix: Mix, onPlay: () -> Unit, modifier: Modifier = Modifier, width: Dp? = 164.dp, onClick: () -> Unit) {
    val ink = remember(mix.hue) { Color.hsv(mix.hue, 0.35f, 0.97f) }
    val tint = remember(mix.hue) { Color.hsv(mix.hue, 0.6f, 0.22f) }
    val shape = RoundedCornerShape(20.dp)
    val c = Rm.colors
    Column(if (width != null) modifier.width(width) else modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(shape)
                .clickable(onClick = onClick),
        ) {
            if (mix.covers.isNotEmpty()) {
                Mosaic(mix.covers, mix.title, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
            } else {
                Box(
                    Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.hsv(mix.hue, 0.45f, 0.34f), Color.hsv(mix.hue, 0.55f, 0.12f)))),
                    contentAlignment = Alignment.Center,
                ) { Icon(mixIcon(mix.kind), null, tint = ink.copy(alpha = 0.5f), modifier = Modifier.size(56.dp)) }
            }
            // Voile : la couleur du mix en haut, presque noir en bas pour le titre
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to tint.copy(alpha = 0.10f), 0.40f to tint.copy(alpha = 0.30f), 1f to Color(0xF2060807)),
                ),
            )
            Box(Modifier.fillMaxSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))), shape))
            Box(
                Modifier.align(Alignment.TopEnd).padding(10.dp).size(38.dp).clip(CircleShape).background(c.accent)
                    .clickable(onClickLabel = "Lire le mix", role = Role.Button, onClick = onPlay),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.PlayArrow, "Lire le mix", tint = c.onAccent, modifier = Modifier.size(22.dp)) }
            Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 12.dp, bottom = 13.dp)) {
                Text(mix.tag, style = MonoStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.08.em), color = ink, maxLines = 1)
                Spacer(Modifier.height(3.dp))
                BasicText(
                    mix.title,
                    style = TextStyle(color = Color.White, fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, lineHeight = 1.05.em, letterSpacing = (-0.03).em),
                    maxLines = if (' ' in mix.title.trim()) 2 else 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = 23.sp),
                )
            }
        }
        Text(
            mix.subtitle, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 2.dp),
        )
    }
}

/** Clé d'un mix : sa recette (type, genre, décennie). */
val Mix.key: String get() = "$kind:${genre.orEmpty()}:${decade ?: ""}"

/** Ce qu'on dit d'un tirage sous sa tuile : pochettes, artistes principaux, compte et durée. */
data class MixPreview(val covers: List<String>, val artists: String, val meta: String)

fun mixPreview(tracks: List<Track>): MixPreview {
    val covers = tracks.mapNotNull { it.thumbnailPath }.distinct().take(4)
    val head = tracks.mapNotNull { it.artist?.takeIf(String::isNotBlank) }.groupingBy { it }.eachCount()
        .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
    val names = head.take(3).joinToString(", ") { it.key }
    val artists = if (head.size > 3) "$names et d'autres" else names
    val meta = "${plural(tracks.size.toLong(), "titre", "titres")} · ${formatLongDuration(tracks.sumOf { it.duration ?: 0.0 })}"
    return MixPreview(covers, artists, meta)
}

private data class MixesPage(val forYou: List<Mix>, val shuffle: Mix?, val genres: List<Mix>, val decades: List<Mix>)

/** Onglet Mix, comme sur le bureau : pour vous (renouvelés chaque jour), par genre, par décennie. */
@Composable
fun MixesScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val profil = LocalProfil.current
    // Chaque « Nouveaux tirages » fait relire toutes les tuiles
    var round by rememberSaveable { mutableIntStateOf(0) }
    var menuFor by remember { mutableStateOf<Pair<Mix, List<Track>>?>(null) }
    val draws = remember { mutableStateMapOf<String, List<Track>>() }
    val loaded = rememberLoad("mixes") {
        coroutineScope {
            val genres = async { app.repository.mixGenres() }
            val albums = runCatching { app.repository.albums() }.getOrDefault(emptyList())
            val byGenre = genreMixes(genres.await(), albums)
            val daily = dailyGenreMixes(byGenre).map { it.copy(tag = "MIX DU JOUR") }
            val fixed = listOf(
                Mix("oublies", "Redécouvrir", "Des titres que vous n'avez pas écoutés depuis longtemps", "OUBLIÉS", hue = 195f),
                Mix("hires", "Hi-Res", "Qualité studio, 24 bits et plus", "QUALITÉ STUDIO", hue = 40f),
            )
            MixesPage(
                forYou = daily + fixed,
                shuffle = Mix("hasard", "Au hasard", "Toute votre bibliothèque, mélangée", "ALÉATOIRE", hue = 280f),
                genres = byGenre.filter { g -> daily.none { it.genre == g.genre } },
                decades = decadeMixes(albums),
            )
        }
    }

    fun play(mix: Mix) {
        val draw = draws[mix.key]
        if (draw.isNullOrEmpty()) scope.playMix(app, nav, mix) else app.player.play(draw)
    }

    RootScaffold(
        title = "Mix",
        refreshing = (loaded.state as? Load.Ok)?.refreshing == true,
        onRefresh = loaded.reload,
        largeTitle = {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Renouvelés chaque jour", color = Rm.colors.secondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 4.dp))
                    Text("Mix", style = MaterialTheme.typography.displaySmall)
                }
                Box(
                    Modifier.size(44.dp).liquidGlass(null, CircleShape, shadow = 8.dp)
                        .clickable(onClickLabel = "Nouveaux tirages", role = Role.Button) {
                            app.repository.forgetMixes()
                            draws.clear()
                            round++
                            nav.toast("Nouveaux tirages")
                        },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Refresh, "Nouveaux tirages", tint = Rm.colors.label) }
                Spacer(Modifier.width(8.dp))
                ProfileAvatar(profil, Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = "Profil et réglages") { nav.open(SettingsRoute) })
            }
        },
    ) {
        loadItems(loaded) { page ->
            @Composable
            fun Tile(m: Mix, modifier: Modifier, wide: Boolean = false) {
                val draw = draws[m.key]
                LaunchedEffect(m.key, round) {
                    if (draws[m.key] == null) runCatching { app.repository.mix(m.kind, m.genre, m.decade) }.onSuccess { draws[m.key] = it }
                }
                if (wide) MixBanner(m, draw, modifier, onPlay = { play(m) }, onMenu = { menuFor = m to draw.orEmpty() }) { nav.open(m.route()) }
                else MixTile(m, draw, modifier, onPlay = { play(m) }, onMenu = { menuFor = m to draw.orEmpty() }) { nav.open(m.route()) }
            }
            fun section(title: String, description: String, mixes: List<Mix>, extra: Mix? = null) {
                if (mixes.isEmpty()) return
                item(key = "h:$title") { MixSectionHeader(title, description) }
                item(key = "g:$title") { MixGrid(mixes) { m, mod -> Tile(m, mod) } }
                if (extra != null) item(key = "x:$title") { Tile(extra, Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp), wide = true) }
            }
            section("Pour vous", "Deux genres du jour, vos oubliés et le meilleur son", page.forYou, page.shuffle)
            section("Par genre", "Les genres de votre bibliothèque qui réunissent plusieurs artistes", page.genres)
            section("Au fil des décennies", "Un mix par époque, tiré de vos albums", page.decades)
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    menuFor?.let { (mix, tracks) ->
        MixMenuSheet(
            mix.title, mix.tag, tracks,
            onRedraw = {
                runCatching { app.repository.mix(mix.kind, mix.genre, mix.decade, fresh = true) }
                    .onSuccess { draws[mix.key] = it; nav.toast("Nouveau tirage pour « ${mix.title} »") }
                    .onFailure { nav.toast(it.readable()) }
            },
            onDismiss = { menuFor = null },
        )
    }
}

@Composable
private fun MixSectionHeader(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 14.dp)) {
        Text(
            title, color = Rm.colors.label,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.03).em),
        )
        Spacer(Modifier.height(2.dp))
        Text(description, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Grille de mix : deux colonnes sur un téléphone, trois ou quatre sur tablette. */
@Composable
private fun MixGrid(mixes: List<Mix>, tile: @Composable (Mix, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        val columns = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 560.dp -> 3
            else -> 2
        }
        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            mixes.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEach { m -> tile(m, Modifier.weight(1f)) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Voile du bas d'une tuile : la teinte du mix monte depuis le bas (comme le bureau). */
private fun mixVeil(hue: Float): Brush {
    val tint = Color.hsv(hue, 0.6f, 0.17f)
    return Brush.verticalGradient(0f to tint.copy(alpha = 0f), 0.30f to tint.copy(alpha = 0f), 0.66f to tint.copy(alpha = 0.72f), 1f to tint.copy(alpha = 0.96f))
}

private fun mixInk(hue: Float) = Color.hsv(hue, 0.32f, 0.98f)

/** L'image d'un mix : mosaïque du tirage, sinon des pochettes prévues, sinon sa couleur et son icône. */
@Composable
private fun MixArt(mix: Mix, covers: List<String>, modifier: Modifier) {
    if (covers.isNotEmpty()) Mosaic(covers, mix.title, modifier, RoundedCornerShape(0.dp))
    else Box(
        modifier.background(Brush.linearGradient(listOf(Color.hsv(mix.hue, 0.45f, 0.34f), Color.hsv(mix.hue, 0.55f, 0.12f)))),
        contentAlignment = Alignment.Center,
    ) { Icon(mixIcon(mix.kind), null, tint = mixInk(mix.hue).copy(alpha = 0.5f), modifier = Modifier.size(52.dp)) }
}

@Composable
private fun PlayDisc(size: Dp, onPlay: () -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    Box(
        modifier.size(size).shadow(10.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black).clip(CircleShape).background(c.accent)
            .clickable(onClickLabel = "Lire le mix", role = Role.Button, onClick = onPlay),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.PlayArrow, "Lire le mix", tint = c.onAccent, modifier = Modifier.size(size * 0.55f)) }
}

@Composable
private fun MoreDisc(onMenu: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClickLabel = "Actions du mix", role = Role.Button, onClick = onMenu),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.MoreHoriz, "Actions du mix", tint = Color.White, modifier = Modifier.size(18.dp)) }
}

/** Tuile de l'onglet Mix : mosaïque du tirage, voile teinté, étiquette et titre, lecture ; dessous, artistes et durée. */
@Composable
private fun MixTile(mix: Mix, draw: List<Track>?, modifier: Modifier, onPlay: () -> Unit, onMenu: () -> Unit, onOpen: () -> Unit) {
    val c = Rm.colors
    val preview = remember(draw) { draw?.takeIf { it.isNotEmpty() }?.let(::mixPreview) }
    val shape = RoundedCornerShape(20.dp)
    val ink = remember(mix.hue) { mixInk(mix.hue) }
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .shadow(14.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape).clickable(onClick = onOpen),
        ) {
            MixArt(mix, preview?.covers ?: mix.covers, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(mixVeil(mix.hue)))
            Box(Modifier.fillMaxSize().border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))), shape))
            MoreDisc(onMenu, Modifier.align(Alignment.TopEnd).padding(8.dp))
            val eyebrow = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.12.em)
            if (mix.decade != null) {
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 10.dp)) {
                    Text("ANNÉES", color = ink, style = eyebrow, maxLines = 1)
                    Text(
                        "%02d".format(if (mix.decade in 1900..1999) mix.decade % 100 else mix.decade),
                        color = Color.White,
                        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.Black, fontSize = if (mix.decade in 1900..1999) 44.sp else 34.sp, lineHeight = 44.sp, letterSpacing = (-0.04).em),
                    )
                }
            } else {
                val longest = remember(mix.title) { mix.title.split(' ').maxOf { it.length }.coerceAtLeast(1) }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 60.dp, bottom = 13.dp)) {
                    Text(mix.tag, color = ink, style = eyebrow, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    BasicText(
                        mix.title,
                        style = TextStyle(color = Color.White, fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, lineHeight = 1.05.em, letterSpacing = (-0.03).em),
                        maxLines = if (' ' in mix.title.trim()) 2 else 1,
                        // Le mot le plus long doit tenir sur une ligne : jamais « Alternativ / e Rock »
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = (120f / (longest * 0.66f)).coerceIn(12f, 21f).sp),
                    )
                }
            }
            PlayDisc(40.dp, onPlay, Modifier.align(Alignment.BottomEnd).padding(10.dp))
        }
        Spacer(Modifier.height(9.dp))
        if (preview != null) {
            Text(preview.artists, color = c.soft, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
            Text(preview.meta, color = c.secondary, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), maxLines = 1, modifier = Modifier.padding(top = 2.dp, start = 2.dp))
        } else {
            Text(if (draw == null) "Tirage en cours…" else "Pas assez de titres", color = c.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 2.dp))
        }
    }
}

/** Mix en bandeau (« Au hasard ») : petite mosaïque, texte, lecture. */
@Composable
private fun MixBanner(mix: Mix, draw: List<Track>?, modifier: Modifier, onPlay: () -> Unit, onMenu: () -> Unit, onOpen: () -> Unit) {
    val c = Rm.colors
    val preview = remember(draw) { draw?.takeIf { it.isNotEmpty() }?.let(::mixPreview) }
    val shape = RoundedCornerShape(20.dp)
    val ink = remember(mix.hue) { mixInk(mix.hue) }
    Box(
        modifier.fillMaxWidth().clip(shape)
            .background(Brush.horizontalGradient(listOf(Color.hsv(mix.hue, 0.55f, 0.24f).copy(alpha = 0.85f), Color.hsv(mix.hue, 0.5f, 0.12f).copy(alpha = 0.6f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.04f))), shape)
            .clickable(onClick = onOpen).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MixArt(mix, preview?.covers ?: mix.covers, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(mix.tag, color = ink, style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, letterSpacing = 0.12.em), maxLines = 1)
                Text(mix.title, color = Color.White, style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, letterSpacing = (-0.03).em), maxLines = 1)
                Text(preview?.meta?.let { "${mix.subtitle} · $it" } ?: mix.subtitle, color = c.soft, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            MoreDisc(onMenu)
            Spacer(Modifier.width(8.dp))
            PlayDisc(44.dp, onPlay)
        }
    }
}

/**
 * Menu d'un mix (onglet et page) : lire, lire ensuite, file, nouveau tirage, garder en playlist
 * (le tirage figé dans une playlist « Nom · date »).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MixMenuSheet(title: String, tag: String?, tracks: List<Track>, onRedraw: suspend () -> Unit, onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    fun close(then: () -> Unit = {}) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss(); then() }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = Rm.colors.bar, dragHandle = null) {
        Column(Modifier.padding(bottom = 28.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Mosaic(tracks.mapNotNull { it.thumbnailPath }, title, Modifier.size(56.dp), RoundedCornerShape(8.dp), icon = Icons.Rounded.Shuffle)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        listOfNotNull(tag?.lowercase()?.replaceFirstChar { it.uppercase() }, tracks.takeIf { it.isNotEmpty() }?.let { mixPreview(it).meta }).joinToString(" · "),
                        color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (tracks.isNotEmpty()) {
                Grouped {
                    MenuRow("Lire", Icons.Rounded.PlayArrow) { app.player.play(tracks); close() }
                    Separator(start = 52.dp)
                    MenuRow("Lire ensuite", Icons.Rounded.SubdirectoryArrowRight) {
                        app.player.playNext(tracks); close { nav.toast("Le mix sera lu ensuite") }
                    }
                    Separator(start = 52.dp)
                    MenuRow("Ajouter à la file d'attente", Icons.AutoMirrored.Rounded.QueueMusic) {
                        app.player.addToQueue(tracks); close { nav.toast("Ajouté à la file d'attente") }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Grouped {
                MenuRow("Nouveau tirage", Icons.Rounded.Refresh) { scope.launch { onRedraw(); close() } }
                if (tracks.isNotEmpty()) {
                    Separator(start = 52.dp)
                    MenuRow("Garder en playlist", Icons.AutoMirrored.Rounded.PlaylistAdd) {
                        val name = "$title · ${SimpleDateFormat("d MMM yyyy", Locale.FRENCH).format(Date())}"
                        scope.launch {
                            runCatching {
                                val id = app.repository.createPlaylist(name) ?: error("Playlist non créée")
                                tracks.forEach { app.repository.addToPlaylist(id, it) }
                            }.onSuccess { close { nav.toast("${plural(tracks.size.toLong(), "titre gardé", "titres gardés")} dans « $name »") } }
                                .onFailure { e -> close { nav.toast(e.readable()) } }
                        }
                    }
                }
            }
        }
    }
}
