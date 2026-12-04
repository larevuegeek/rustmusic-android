package dev.rustmusic.android.playback

import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import dev.rustmusic.android.data.ApiClient
import dev.rustmusic.android.data.Repository
import dev.rustmusic.android.data.SessionStore
import dev.rustmusic.android.data.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class RepeatMode { OFF, ALL, ONE }

data class PlayerState(
    val current: Track? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val durationMs: Long = 0,
    val queue: List<Track> = emptyList(),
    val index: Int = 0,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.OFF,
    val hasNext: Boolean = false,
    /** La suite, dans l'ordre réel de lecture (aléatoire compris), avec l'index de chaque élément. */
    val upNext: List<IndexedValue<Track>> = emptyList(),
    /** Ce qui est déjà passé dans cette file, du plus ancien au plus récent, avec l'index de chaque élément. */
    val played: List<IndexedValue<Track>> = emptyList(),
)

/**
 * Le pont entre l'interface et le service de lecture : un MediaController, et l'état du
 * lecteur exposé en flux pour Compose.
 */
class PlayerConnection(
    private val context: Context,
    private val repository: Repository,
    private val client: ApiClient,
    private val store: SessionStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()
    private var controller: MediaController? = null

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _position = MutableStateFlow(0L)
    val position: StateFlow<Long> = _position.asStateFlow()

    private val _errors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errors: SharedFlow<String> = _errors

    private var ticker: Job? = null
    private var reportedFor: String? = null
    private var startedFor: String? = null
    /** Début de l'écoute en cours (secondes Unix), pour le suivi d'écoute. */
    private var startedAtSec: Long = System.currentTimeMillis() / 1000
    private var nowPlayingPending = false

    private suspend fun controller(): MediaController = mutex.withLock {
        controller?.takeIf { it.isConnected }?.let { return it }
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val built = MediaController.Builder(context, token).buildAsync().await()
        built.addListener(listener)
        controller = built
        sync(built)
        built
    }

    /** Se reconnecter au service au lancement (lecture en cours, notification). */
    fun connect() { scope.launch { runCatching { controller() } } }

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = sync(player)

        override fun onPlayerError(error: PlaybackException) {
            val message = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> "Le serveur a refusé ce morceau"
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> "Serveur injoignable"
                PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED -> "Format non pris en charge par ce téléphone"
                else -> "Lecture impossible"
            }
            _errors.tryEmit(message)
            // Passer au suivant plutôt que rester bloqué
            controller?.let { c -> if (c.hasNextMediaItem()) { c.seekToNextMediaItem(); c.prepare(); c.play() } }
        }
    }

    private fun sync(player: Player) {
        val items = (0 until player.mediaItemCount).map { player.getMediaItemAt(it) }
        val queue = items.mapNotNull { it.track() }
        val current = player.currentMediaItem?.track()
        _state.value = PlayerState(
            current = current,
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            durationMs = player.duration.takeIf { it > 0 } ?: current?.duration?.let { (it * 1000).toLong() } ?: 0,
            queue = queue,
            index = player.currentMediaItemIndex,
            shuffle = player.shuffleModeEnabled,
            repeat = when (player.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                else -> RepeatMode.OFF
            },
            hasNext = player.hasNextMediaItem(),
            upNext = upNext(player, queue),
            played = played(player, queue),
        )
        _position.value = player.currentPosition
        if (current != null && current.id != startedFor) {
            startedFor = current.id
            reportedFor = null
            startedAtSec = System.currentTimeMillis() / 1000
            scope.launch { repository.reportStarted(current) }
            // Suivi d'écoute : « en cours » seulement si le morceau joue vraiment (pas la reprise en pause au lancement)
            nowPlayingPending = !player.isPlaying
            if (player.isPlaying) scope.launch { repository.scrobbleNowPlaying(current) }
        }
        if (player.isPlaying && nowPlayingPending && current != null) {
            nowPlayingPending = false
            startedAtSec = System.currentTimeMillis() / 1000
            scope.launch { repository.scrobbleNowPlaying(current) }
        }
        if (player.isPlaying) startTicker() else ticker?.cancel()
    }

    private fun upNext(player: Player, queue: List<Track>): List<IndexedValue<Track>> {
        val timeline = player.currentTimeline
        if (timeline.isEmpty || queue.size != timeline.windowCount) return emptyList()
        val result = mutableListOf<IndexedValue<Track>>()
        var i = timeline.getNextWindowIndex(player.currentMediaItemIndex, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
        while (i != androidx.media3.common.C.INDEX_UNSET && result.size < 200) {
            result += IndexedValue(i, queue[i])
            i = timeline.getNextWindowIndex(i, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
        }
        return result
    }

    private fun played(player: Player, queue: List<Track>): List<IndexedValue<Track>> {
        val timeline = player.currentTimeline
        if (timeline.isEmpty || queue.size != timeline.windowCount) return emptyList()
        val result = mutableListOf<IndexedValue<Track>>()
        var i = timeline.getPreviousWindowIndex(player.currentMediaItemIndex, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
        while (i != androidx.media3.common.C.INDEX_UNSET && result.size < 200) {
            result += IndexedValue(i, queue[i])
            i = timeline.getPreviousWindowIndex(i, Player.REPEAT_MODE_OFF, player.shuffleModeEnabled)
        }
        return result.asReversed()
    }

    private fun startTicker() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                val c = controller ?: break
                val pos = c.currentPosition
                _position.value = pos
                maybeReportPlayed(pos, c.duration)
                delay(250)
            }
        }
    }

    /** Une écoute compte à la moitié du morceau ou après 4 minutes (comme un scrobble). */
    private fun maybeReportPlayed(positionMs: Long, durationMs: Long) {
        val track = _state.value.current ?: return
        if (reportedFor == track.id || durationMs <= 0) return
        if (positionMs >= durationMs / 2 || positionMs >= 240_000) {
            reportedFor = track.id
            val started = startedAtSec
            scope.launch { repository.reportPlayed(track) }
            scope.launch { repository.scrobbleListen(track, started) }
        }
    }

    private fun quality() = run {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val metered = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true ||
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false
        if (metered) store.current.cellularQuality else store.current.wifiQuality
    }

    private fun Track.item(): MediaItem = toMediaItem(client.streamUrl(id, quality()), client.coverUrl(thumbnailPath, full = true))

    // ─── Commandes ───

    fun play(tracks: List<Track>, startIndex: Int = 0, shuffle: Boolean = false, startPositionMs: Long = 0) {
        if (tracks.isEmpty()) return
        scope.launch {
            val c = controller()
            val start = if (shuffle) tracks.indices.random() else startIndex.coerceIn(tracks.indices)
            c.shuffleModeEnabled = shuffle
            c.setMediaItems(tracks.map { it.item() }, start, if (shuffle) 0 else startPositionMs)
            c.prepare()
            c.play()
        }
    }

    /**
     * Remet la dernière écoute dans le lecteur, en pause, pour que le mini-lecteur la propose au
     * démarrage. Sans effet si quelque chose est déjà chargé (lecture en arrière-plan).
     */
    fun restore(tracks: List<Track>, startIndex: Int, startPositionMs: Long) {
        if (tracks.isEmpty()) return
        scope.launch {
            val c = controller()
            if (c.mediaItemCount > 0) return@launch
            c.setMediaItems(tracks.map { it.item() }, startIndex.coerceIn(tracks.indices), startPositionMs)
        }
    }

    fun playNext(track: Track) = scope.launch {
        val c = controller()
        if (c.mediaItemCount == 0) return@launch play(listOf(track)).let { }
        c.addMediaItem(c.currentMediaItemIndex + 1, track.item())
    }

    /** Insère [tracks] juste après le morceau en cours (un album « lu ensuite »). */
    fun playNext(tracks: List<Track>) = scope.launch {
        if (tracks.isEmpty()) return@launch
        val c = controller()
        if (c.mediaItemCount == 0) return@launch play(tracks).let { }
        c.addMediaItems(c.currentMediaItemIndex + 1, tracks.map { it.item() })
    }

    /** Lit [track] tout de suite en l'insérant juste après le morceau en cours : la file est gardée. */
    fun playNow(track: Track) = scope.launch {
        val c = controller()
        if (c.mediaItemCount == 0) return@launch play(listOf(track)).let { }
        val at = c.currentMediaItemIndex + 1
        c.addMediaItem(at, track.item())
        c.seekTo(at, 0)
        c.play()
    }

    fun addToQueue(tracks: List<Track>) = scope.launch {
        val c = controller()
        if (c.mediaItemCount == 0) return@launch play(tracks).let { }
        c.addMediaItems(tracks.map { it.item() })
    }

    fun togglePlay() = scope.launch {
        val c = controller()
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(c.currentMediaItemIndex, 0)
            c.play()
        }
    }

    fun next() = scope.launch { controller().seekToNext() }

    /** Comme partout : au-delà de 3 s, revenir au début du morceau. */
    fun previous() = scope.launch {
        val c = controller()
        if (c.currentPosition > 3000 || !c.hasPreviousMediaItem()) c.seekTo(0) else c.seekToPreviousMediaItem()
    }

    fun seekTo(ms: Long) = scope.launch {
        _position.value = ms
        controller().seekTo(ms)
    }

    fun skipTo(index: Int) = scope.launch {
        val c = controller()
        c.seekTo(index, 0)
        c.play()
    }

    fun remove(index: Int) = scope.launch { controller().removeMediaItem(index) }

    fun move(from: Int, to: Int) = scope.launch { controller().moveMediaItem(from, to) }

    fun toggleShuffle() = scope.launch {
        val c = controller()
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() = scope.launch {
        val c = controller()
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun stop() = scope.launch {
        controller?.run { stop(); clearMediaItems() }
    }
}
