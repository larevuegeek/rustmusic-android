package dev.rustmusic.android.ui.search

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Cancel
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.SearchResult
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.AlbumRoute
import dev.rustmusic.android.ui.ArtistRoute
import dev.rustmusic.android.ui.GenreRoute
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.ArtistPortrait
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.BlurredCard
import dev.rustmusic.android.ui.components.BlurredCardButton
import dev.rustmusic.android.ui.components.BlurredCardHead
import dev.rustmusic.android.ui.components.CenteredProgress
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.SectionHeader
import dev.rustmusic.android.ui.components.TextTabs
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.genreGrid
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Filter(@StringRes val labelRes: Int, val type: String?) {
    All(R.string.browse_tab_all, null), Tracks(R.string.browse_tab_tracks, "track"),
    Albums(R.string.browse_tab_albums, "album"), Artists(R.string.browse_tab_artists, "artist"),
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
        if (q.length < 2) { results = null; error = null; searching = false; return@LaunchedEffect }
        delay(280)
        searching = true; error = null
        // Une frappe annule la recherche en cours (LaunchedEffect relancé) : `catching` laisse passer
        // l'annulation, qui n'est donc jamais montrée comme une erreur ni suivie d'une écriture
        try {
            catching { app.repository.search(q) }
                .onSuccess { r ->
                    // Un même élément peut revenir deux fois (plusieurs bibliothèques) : une clé en double ferait planter la liste
                    val kept = withArtistArt(r.filter { it.type in setOf("track", "album", "artist") }.distinctBy { it.rowKey })
                    val paths = kept.filter { it.type == "track" }.mapNotNull { it.path }.distinct()
                    val tracks = catching { app.repository.tracksByPaths(paths).associateBy { it.path } }.getOrDefault(emptyMap())
                    // Par sûreté : une réponse d'une ancienne saisie n'écrase jamais la nouvelle
                    if (query.trim() != q) return@LaunchedEffect
                    trackOf = tracks; results = kept; error = null
                }
                .onFailure { if (query.trim() == q) error = it.readable() }
        } finally {
            if (query.trim() == q) searching = false
        }
    }

    fun openResult(r: SearchResult) {
        focus.clearFocus()
        val lib = r.libraryId
        when (r.type) {
            "album" -> if (lib != null) nav.open(AlbumRoute(lib, r.id))
            "artist" -> if (lib != null) nav.open(ArtistRoute(lib, r.id))
            "track" -> trackOf[r.path]?.let { app.player.play(listOf(it)) } ?: scope.launch {
                catching {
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
            catching {
                if (r.type == "album") app.repository.album(lib, r.id).second else app.repository.artistPage(lib, r.id).topTracks
            }.onSuccess { if (it.isNotEmpty()) app.player.play(it) }.onFailure { nav.toast(it.readable()) }
        }
    }

    RootScaffold(
        title = stringResource(R.string.browse_search_title),
        header = {
            SearchField(query, onChange = { query = it }, onSubmit = { focus.clearFocus() })
            if (results != null) {
                TextTabs(Filter.entries.map { stringResource(it.labelRes) }, filter.ordinal, Modifier.padding(top = 4.dp, bottom = 2.dp)) { filter = Filter.entries[it] }
            }
        },
    ) {
        val current = results
        // Lue une fois : l'élément peut se recomposer après que l'erreur est repartie
        val failed = error
        when {
            query.trim().length < 2 -> {
                item(key = "genres-h", contentType = "section") { SectionHeader(stringResource(R.string.browse_search_browse_genres)) }
                loadItems(genres) { list -> genreGrid(list) { nav.open(GenreRoute(it.name)) } }
            }
            failed != null -> item(key = "failed") { EmptyState(stringResource(R.string.browse_search_failed), failed, Icons.Rounded.SearchOff) }
            current == null || (searching && current.isEmpty()) -> item(key = "searching") { CenteredProgress() }
            else -> {
                val shown = current.filter { filter.type == null || it.type == filter.type }
                if (shown.isEmpty()) {
                    item(key = "none") { EmptyState(stringResource(R.string.browse_search_no_result), stringResource(R.string.browse_search_no_match, query.trim()), Icons.Rounded.SearchOff) }
                } else if (filter == Filter.All) {
                    val q = query.trim()
                    val rank = mapOf("artist" to 0, "album" to 1, "track" to 2)
                    // Correspondance exacte, puis début de nom (artiste > album > morceau), sinon l'ordre du serveur
                    val top = shown.firstOrNull { it.title.equals(q, ignoreCase = true) }
                        ?: shown.filter { r -> r.title.split(' ').any { it.startsWith(q, ignoreCase = true) } }
                            .minByOrNull { rank[it.type] ?: 3 }
                        ?: shown.first()
                    item(key = "top", contentType = "top") { TopResult(top, onOpen = { openResult(top) }, onPlay = { playResult(top) }) }
                    listOf("artist" to R.string.browse_tab_artists, "album" to R.string.browse_tab_albums, "track" to R.string.browse_tab_tracks).forEach { (type, label) ->
                        val group = shown.filter { it.type == type && it != top }
                        if (group.isNotEmpty()) {
                            item(key = "h-$type", contentType = "section") { SectionHeader(stringResource(label)) }
                            resultItems(group, trackOf, ::openResult)
                        }
                    }
                } else {
                    item(key = "gap") { Spacer(Modifier.height(6.dp)) }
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
            if (query.isEmpty()) Text(stringResource(R.string.browse_search_placeholder), color = c.tertiary, style = MaterialTheme.typography.bodyLarge)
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
            Icon(Icons.Rounded.Cancel, stringResource(R.string.browse_search_clear), tint = c.secondary, modifier = Modifier.size(20.dp).clip(CircleShape).clickable { onChange("") })
        }
    }
}

/** L'identité d'un résultat dans la liste : un morceau par son chemin, le reste par son type et son id. */
private val SearchResult.rowKey: String get() = if (type == "track" && path != null) "t:$path" else "$type-$id"

@StringRes
private fun kindOf(r: SearchResult): Int = when (r.type) {
    "artist" -> R.string.browse_kind_artist
    "album" -> R.string.browse_kind_album
    else -> R.string.browse_kind_track
}

/**
 * Les résultats d'un groupe : les morceaux avec les lignes de la Bibliothèque (toucher en lance
 * la lecture à partir de lui), albums et artistes en lignes simples.
 */
private fun LazyListScope.resultItems(list: List<SearchResult>, trackOf: Map<String, Track>, onOpen: (SearchResult) -> Unit) {
    val playable = list.mapNotNull { r -> trackOf[r.path] }
    items(
        list.size,
        key = { list[it].rowKey },
        // Lignes de morceau et lignes simples ne se recyclent pas les unes dans les autres
        contentType = { if (list[it].type == "track" && trackOf[list[it].path] != null) "track" else "result" },
    ) { i ->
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
    BlurredCard(r.thumbnailPath, r.title, onOpen, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp)) {
        Column(Modifier.padding(16.dp)) {
            BlurredCardHead(
                art = { m ->
                    if (r.type == "artist") ArtistPortrait(r.thumbnailPath, r.title, m, rimTop = 0.26f, shadow = 16.dp)
                    else Artwork(r.thumbnailPath, r.title, m.coverShadow(RoundedCornerShape(14.dp), 16.dp), RoundedCornerShape(14.dp), icon = Icons.Rounded.Album)
                },
                kicker = { Overline(stringResource(R.string.browse_search_top_result, stringResource(kindOf(r))), maxLines = 1) },
                title = r.title,
                subtitle = r.subtitle?.takeIf { it.isNotBlank() },
            )
            Spacer(Modifier.height(16.dp))
            BlurredCardButton(stringResource(R.string.browse_listen), stringResource(R.string.browse_listen), onPlay)
        }
    }
}

/** Album ou artiste trouvé : pochette (ou portrait rond à liseré), nom, sous-titre. */
@Composable
private fun ResultRow(r: SearchResult, onClick: () -> Unit) {
    val artist = r.type == "artist"
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (artist) ArtistPortrait(r.thumbnailPath, r.title, Modifier.size(52.dp))
        else Artwork(r.thumbnailPath, r.title, Modifier.size(52.dp), RoundedCornerShape(8.dp), icon = Icons.Rounded.Album)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = if (artist) stringResource(R.string.browse_kind_artist) else r.subtitle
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
