package dev.rustmusic.android.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.playback.PlayerConnection
import dev.rustmusic.android.playback.PlayerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Une partie de l'état du lecteur ([pick], sans effet de bord) : ceux qui la lisent ne sont
 * recomposés que quand elle change, pas à chaque événement du lecteur.
 */
@Composable
internal fun <T> PlayerConnection.select(pick: (PlayerState) -> T): State<T> {
    val flow = remember(this) { state.map(pick).distinctUntilChanged() }
    return flow.collectAsStateWithLifecycle(pick(state.value))
}
