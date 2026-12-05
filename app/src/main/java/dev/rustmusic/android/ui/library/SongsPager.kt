package dev.rustmusic.android.ui.library

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import dev.rustmusic.android.AppContainer
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.Navigator
import dev.rustmusic.android.ui.components.CenteredProgress
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.ErrorState
import dev.rustmusic.android.ui.components.TrackRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// ─── Morceaux paginés (partagés par l'onglet et l'écran Morceaux) ───

class SongsPager(private val repo: Repository, private val scope: CoroutineScope, private val sortBy: String = "title", private val sortDir: String = "asc") {
    val tracks = mutableStateListOf<Track>()
    var total by mutableIntStateOf(-1)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    fun loadMore() {
        if (loading || (total >= 0 && tracks.size >= total)) return
        loading = true
        scope.launch {
            try {
                catching { repo.tracksPage(tracks.size, sortBy = sortBy, sortDir = sortDir) }
                    .onSuccess { page -> tracks.addAll(page.tracks); total = page.total.toInt(); error = null }
                    .onFailure { error = it.readable() }
            } finally {
                loading = false
            }
        }
    }

    /**
     * Tous les morceaux, dans l'ordre de la liste : les pages déjà là, puis le reste par grandes
     * pages (le serveur en donne 1000 au plus), jusqu'à [cap] pour garder une file raisonnable.
     */
    suspend fun all(cap: Int = 5000): List<Track> {
        val all = tracks.toMutableList()
        var known = total
        while (all.size < cap && (known < 0 || all.size < known)) {
            val page = repo.tracksPage(all.size, limit = minOf(1000, cap - all.size), sortBy = sortBy, sortDir = sortDir)
            if (page.tracks.isEmpty()) break
            all += page.tracks
            known = page.total.toInt()
        }
        return all
    }
}

/** Lire tous les morceaux (pas seulement les pages chargées), à partir de [start]. */
internal fun CoroutineScope.playAllSongs(app: AppContainer, nav: Navigator, pager: SongsPager, start: Int = 0) = launch {
    catching { pager.all() }
        .onSuccess { if (it.isNotEmpty()) app.player.play(it, start.coerceIn(it.indices)) }
        .onFailure { nav.toast(it.readable()) }
}

/** Tout au hasard : le mix « hasard » (toute la bibliothèque), mélangé. */
internal fun CoroutineScope.shuffleAll(app: AppContainer, nav: Navigator) = launch {
    catching { app.repository.mix("hasard") }.onSuccess { app.player.play(it, shuffle = true) }.onFailure { nav.toast(it.readable()) }
}

/** Les morceaux chargés ; les suivants arrivent à l'approche de la fin de la liste. */
internal fun LazyListScope.songItems(pager: SongsPager, listState: LazyListState, details: Boolean = false, onPlay: (Int) -> Unit) {
    items(pager.tracks.size, key = { "s-" + pager.tracks[it].id + "#" + it }, contentType = { "track" }) { i ->
        if (i >= pager.tracks.size - 20) LaunchedEffect(i) { pager.loadMore() }
        TrackRow(pager.tracks[i], onClick = { onPlay(i) }, details = details, divider = !details)
    }
    // Lue une fois : l'élément peut se recomposer après que l'erreur est repartie
    val error = pager.error
    when {
        error != null -> item { ErrorState(error, pager::loadMore) }
        pager.loading -> item { CenteredProgress() }
        pager.total == 0 -> item {
            EmptyState(stringResource(R.string.library_empty_songs_title), stringResource(R.string.library_empty_songs_text), Icons.Rounded.MusicNote)
        }
    }
}
