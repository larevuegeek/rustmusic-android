package dev.rustmusic.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track

/**
 * Ce que les lignes de morceau lisent du lecteur et des favoris, collecté une seule fois pour
 * tout l'écran : chaque ligne en tire son propre drapeau et n'est recomposée que s'il change.
 */
@Stable
class RowPlayback(val current: State<Track?>, val isPlaying: State<Boolean>, val liked: State<Set<String>>)

/** Fourni par l'écran principal ; absent (aperçus), chaque ligne collecte elle-même. */
val LocalRowPlayback = staticCompositionLocalOf<RowPlayback?> { null }

@Composable
fun rememberRowPlayback(): RowPlayback {
    val app = LocalContext.current.app
    val current = app.player.current.collectAsStateWithLifecycle()
    val playing = app.player.isPlaying.collectAsStateWithLifecycle()
    val liked = app.repository.liked.collectAsStateWithLifecycle()
    return remember(current, playing, liked) { RowPlayback(current, playing, liked) }
}
