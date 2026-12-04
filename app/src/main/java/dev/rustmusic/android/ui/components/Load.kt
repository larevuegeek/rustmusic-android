package dev.rustmusic.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.rustmusic.android.data.readable
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ok<T>(val value: T, val refreshing: Boolean = false) : Load<T>
    data class Failed(val message: String) : Load<Nothing>
}

val <T> Load<T>.valueOrNull: T? get() = (this as? Load.Ok<T>)?.value

/** Un chargement qui survit aux rotations et au retour arrière (ViewModel de l'entrée de navigation). */
class LoaderViewModel<T>(private val block: suspend () -> T) : ViewModel() {
    private val _state = MutableStateFlow<Load<T>>(Load.Loading)
    val state: StateFlow<Load<T>> = _state.asStateFlow()
    private var job: Job? = null

    init { reload() }

    fun reload(silent: Boolean = false) {
        job?.cancel()
        val previous = _state.value
        _state.value = if (previous is Load.Ok && silent) previous.copy(refreshing = true) else if (previous is Load.Ok) previous.copy(refreshing = true) else Load.Loading
        job = viewModelScope.launch {
            _state.value = try {
                Load.Ok(block())
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                if (previous is Load.Ok) previous.copy(refreshing = false) else Load.Failed(e.readable())
            }
        }
    }
}

class Loaded<T>(val state: Load<T>, val reload: () -> Unit)

@Composable
fun <T> rememberLoad(key: String, block: suspend () -> T): Loaded<T> {
    val vm: LoaderViewModel<T> = viewModel(key = key) { LoaderViewModel(block) }
    val state by vm.state.collectAsStateWithLifecycle()
    return Loaded(state) { vm.reload() }
}
