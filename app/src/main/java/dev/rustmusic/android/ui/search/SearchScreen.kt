package dev.rustmusic.android.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.material.icons.rounded.PlayArrow
import dev.rustmusic.android.ui.components.FilterPill
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.app
import dev.rustmusic.android.data.SearchResult
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.CenteredProgress
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.library.genreGrid
import dev.rustmusic.android.ui.theme.Rm
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Filter(val label: String, val type: String?) {
    All("Tout", null), Tracks("Morceaux", "track"), Albums("Albums", "album"), Artists("Artistes", "artist")
}

@Composable
fun SearchScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var results by remember { mutableStateOf<List<SearchResult>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // Les morceaux trouvés, en fiches complètes : mêmes lignes que la Bibliothèque (qualité, année)
    var trackOf by remember { mutableStateOf<Map<String, Track>>(emptyMap()) }
    val genres = rememberLoad("search-genres") { app.repository.genres().sortedByDescending { it.totalTracks }.take(24) }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) { results = null; error = null; return@LaunchedEffect }
        delay(280)
        searching = true
        runCatching { app.repository.search(q) }
            .onSuccess { r ->
                val kept = withArtistArt(r.filter { it.type in setOf("track", "album", "artist") })
                val paths = kept.filter { it.type == "track" }.mapNotNull { it.path }
                trackOf = runCatching { app.repository.tracksByPaths(paths).associateBy { it.path } }.getOrDefault(emptyMap())
                results = kept; error = null
            }
            .onFailure { error = it.readable() }
        searching = false
    }

    fun openResult(r: SearchResult) {
        focus.clearFocus()
        val lib = r.libraryId
        when (r.type) {
            "album" -> if (lib != null) nav.open(AlbumRoute(lib, r.id))
            "artist" -> if (lib != null) nav.open(ArtistRoute(lib, r.id))
            "track" -> trackOf[r.path]?.let { app.player.play(listOf(it)) } ?: scope.launch {
                runCatching {
                    if (lib != null) app.repository.track(lib, r.id)
                    else app.repository.tracksByPaths(listOfNotNull(r.path)).first()
                }.onSuccess { app.player.play(listOf(it)) }.onFailure { nav.toast(it.readable()) }
            }
        }
    }

    fun playResult(r: SearchResult) {
        val lib = r.libraryId
        if (r.type == "track" || lib == null) { openResult(r); return }
        scope.launch {
            runCatching {
                if (r.type == "album") app.repository.album(lib, r.id).second else app.repository.artist(lib, r.id).topTracks
            }.onSuccess { if (it.isNotEmpty()) app.player.play(it) }.onFailure { nav.toast(it.readable()) }
        }
    }

    RootScaffold(
        title = "Rechercher",
        header = {
            SearchField(query, onChange = { query = it }, onSubmit = { focus.clearFocus() })
            if (results != null) {
                TextTabs(Filter.entries.map { it.label }, filter.ordinal, Modifier.padding(top = 4.dp, bottom = 2.dp)) { filter = Filter.entries[it] }
            }
        },
    ) {
        val current = results
        when {
            query.trim().length < 2 -> {
                item { SectionHeader("Parcourir par genre") }
                loadItems(genres) { list -> genreGrid(list) { nav.open(GenreRoute(it.name)) } }
            }
            error != null -> item { EmptyState("Recherche impossible", error!!, Icons.Rounded.SearchOff) }
            current == null || (searching && current.isEmpty()) -> item { CenteredProgress() }
            else -> {
                val shown = current.filter { filter.type == null || it.type == filter.type }
                if (shown.isEmpty()) {
                    item { EmptyState("Aucun résultat", "Rien ne correspond à « ${query.trim()} ».", Icons.Rounded.SearchOff) }
                } else if (filter == Filter.All) {
                    val q = query.trim()
                    val rank = mapOf("artist" to 0, "album" to 1, "track" to 2)
                    // Correspondance exacte, puis début de nom (artiste > album > morceau), sinon l'ordre du serveur
                    val top = shown.firstOrNull { it.title.equals(q, ignoreCase = true) }
                        ?: shown.filter { r -> r.title.split(' ').any { it.startsWith(q, ignoreCase = true) } }
                            .minByOrNull { rank[it.type] ?: 3 }
                        ?: shown.first()
                    item { TopResult(top, onOpen = { openResult(top) }, onPlay = { playResult(top) }) }
                    listOf("artist" to "Artistes", "album" to "Albums", "track" to "Morceaux").forEach { (type, label) ->
                        val group = shown.filter { it.type == type && it != top }
                        if (group.isNotEmpty()) {
                            item { SectionHeader(label) }
                            resultItems(group, trackOf, ::openResult)
                        }
                    }
                } else {
                    item { Spacer(Modifier.height(6.dp)) }
                    resultItems(shown, trackOf, ::openResult)
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onChange: (String) -> Unit, onSubmit: () -> Unit) {
    val c = Rm.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp)
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, if (focused) c.accentBorder else c.border, shape)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = if (focused) c.accentText else c.secondary, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Artistes, albums, morceaux…", color = c.tertiary, style = MaterialTheme.typography.bodyLarge)
            BasicTextField(
                value = query, onValueChange = onChange, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.label),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                interactionSource = interaction,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(Icons.Rounded.Cancel, "Effacer", tint = c.secondary, modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onChange("") })
        }
    }
}

private fun kindOf(r: SearchResult) = when (r.type) { "artist" -> "Artiste"; "album" -> "Album"; else -> "Morceau" }

/**
 * Les résultats d'un groupe : les morceaux avec les lignes de la Bibliothèque (toucher en lance
 * la lecture à partir de lui), albums et artistes en lignes simples.
 */
private fun LazyListScope.resultItems(list: List<SearchResult>, trackOf: Map<String, Track>, onOpen: (SearchResult) -> Unit) {
    val playable = list.mapNotNull { r -> trackOf[r.path] }
    items(list.size, key = { "${list[it].type}-${list[it].id}" }) { i ->
        val r = list[i]
        val track = trackOf[r.path]
        if (r.type == "track" && track != null) {
            val app = LocalContext.current.app
            TrackRow(track, onClick = { app.player.play(playable, playable.indexOf(track).coerceAtLeast(0)) }, details = true, divider = false)
        } else ResultRow(r) { onOpen(r) }
    }
}

/**
 * « Meilleur résultat » : la carte de « Reprendre l'écoute » (pochette floutée en fond, voile
 * sombre, liseré clair), le type en petit titre vert, et Écouter.
 */
@Composable
private fun TopResult(r: SearchResult, onOpen: () -> Unit, onPlay: () -> Unit) {
    val c = Rm.colors
    val shape = RoundedCornerShape(28.dp)
    val artist = r.type == "artist"
    Box(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF121614))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.12f))), shape)
            .clickable(onClick = onOpen),
    ) {
        Artwork(
            r.thumbnailPath, r.title,
            Modifier.matchParentSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }.blur(36.dp),
            RoundedCornerShape(0.dp),
        )
        Box(Modifier.matchParentSize().background(Brush.linearGradient(listOf(Color(0x330A0C0B), Color(0x7A0A0C0B), Color(0xC70A0C0B)))))
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val artShape = if (artist) CircleShape else RoundedCornerShape(14.dp)
                Artwork(
                    r.thumbnailPath, r.title,
                    Modifier.size(92.dp).coverShadow(artShape, 16.dp)
                        .then(if (artist) Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.03f))), CircleShape) else Modifier),
                    artShape, icon = if (artist) Icons.Rounded.Person else Icons.Rounded.Album,
                )
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "MEILLEUR RÉSULTAT · ${kindOf(r).uppercase()}", color = c.accentText, maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        r.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 25.sp, letterSpacing = (-0.03).em),
                    )
                    r.subtitle?.takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.height(44.dp).clip(CircleShape).background(c.accent).clickable(onClickLabel = "Écouter", onClick = onPlay).padding(start = 14.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
                Text("Écouter", color = c.onAccent, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Album ou artiste trouvé : pochette (ou portrait rond à liseré), nom, sous-titre. */
@Composable
private fun ResultRow(r: SearchResult, onClick: () -> Unit) {
    val artist = r.type == "artist"
    val shape = if (artist) CircleShape else RoundedCornerShape(8.dp)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(
            r.thumbnailPath, r.title,
            Modifier.size(52.dp).then(if (artist) Modifier.border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.03f))), CircleShape) else Modifier),
            shape, icon = if (artist) Icons.Rounded.Person else Icons.Rounded.Album,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = if (artist) "Artiste" else r.subtitle
            if (!sub.isNullOrBlank()) Text(sub, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Le serveur ne renvoie pas d'image pour un artiste sans portrait : on lui prête la pochette
 * d'un de ses albums ou morceaux présents dans les résultats.
 */
private fun withArtistArt(results: List<SearchResult>): List<SearchResult> = results.map { r ->
    if (r.type != "artist" || r.thumbnailPath != null) r
    else r.copy(
        thumbnailPath = results.firstOrNull { o ->
            o.type != "artist" && o.thumbnailPath != null && o.subtitle?.contains(r.title, ignoreCase = true) == true
        }?.thumbnailPath
    )
}
