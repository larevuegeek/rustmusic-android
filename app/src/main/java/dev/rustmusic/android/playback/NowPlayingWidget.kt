package dev.rustmusic.android.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.KeyEvent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.session.MediaButtonReceiver
import dev.rustmusic.android.MainActivity
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.catching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Le widget « En lecture » : pochette, titre, artiste, précédent · lecture · suivant.
 * Barre sur une rangée, grand format ou carré, selon la taille que lui donne l'utilisateur ;
 * [SquareNowPlayingWidget] est le même widget, proposé en 2 × 2 dans le sélecteur.
 *
 * Le lecteur pousse son état ([WidgetUpdater]) ; le dernier est gardé sur disque pour que le
 * widget reste juste quand l'app est fermée. Lecture, app fermée : reprise de la dernière écoute.
 */
open class NowPlayingWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        // Le lecteur tourne : il connaît l'état exact (et la pochette)
        refresh?.invoke() ?: render(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) =
        render(context)

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_PLAY_PAUSE, ACTION_PREV, ACTION_NEXT -> control(context, intent.action!!)
            else -> super.onReceive(context, intent)
        }
    }

    private fun control(context: Context, action: String) {
        val player = player
        if (player == null || player.mediaItemCount == 0) {
            // Rien de chargé : « lecture » reprend la dernière écoute (service démarré par Media3)
            if (action == ACTION_PLAY_PAUSE) {
                MediaButtonReceiver().onReceive(
                    context,
                    Intent(Intent.ACTION_MEDIA_BUTTON).putExtra(
                        Intent.EXTRA_KEY_EVENT, KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY),
                    ),
                )
            }
            return
        }
        when (action) {
            ACTION_PLAY_PAUSE -> if (player.playWhenReady) player.pause() else {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
                player.play()
            }
            ACTION_PREV -> player.seekToPrevious()
            ACTION_NEXT -> player.seekToNext()
        }
    }

    companion object {
        private const val ACTION_PLAY_PAUSE = "dev.rustmusic.widget.PLAY_PAUSE"
        private const val ACTION_PREV = "dev.rustmusic.widget.PREV"
        private const val ACTION_NEXT = "dev.rustmusic.widget.NEXT"
        private const val PREFS = "now_playing_widget"
        private const val ART_FILE = "widget_cover.png"

        /** Hauteur (dp) à partir de laquelle on quitte la barre : plus d'une rangée. */
        private const val TALL_MIN_HEIGHT = 128f

        /** Largeur (dp) à partir de laquelle on passe du carré au grand format (et de la barre étroite à la barre). */
        private const val WIDE_MIN_WIDTH = 250f

        /** Le lecteur du service, tant qu'il tourne (les boutons le pilotent directement). */
        @Volatile internal var player: Player? = null

        /** Demande au service de republier son état (widget ajouté pendant l'écoute). */
        @Volatile internal var refresh: (() -> Unit)? = null

        private fun ids(context: Context): IntArray {
            val manager = AppWidgetManager.getInstance(context)
            return listOf(NowPlayingWidget::class.java, SquareNowPlayingWidget::class.java)
                .flatMap { manager.getAppWidgetIds(ComponentName(context, it)).asList() }
                .toIntArray()
        }

        fun hasWidgets(context: Context) = ids(context).isNotEmpty()

        /** Garde l'état puis redessine tous les widgets. */
        internal fun save(context: Context, state: WidgetState, art: Bitmap?, artKey: String?, tint: Int = DEFAULT_TINT) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
                putString("title", state.title)
                putString("artist", state.artist)
                putBoolean("playing", state.playing)
                putBoolean("loaded", state.loaded)
                putString("cover_key", artKey)
                putInt("tint", tint)
            }
            File(context.filesDir, "widget_art.png").delete() // pochette arrondie des premières versions
            // La pochette elle-même est écrite avant, hors du thread principal ([saveArt])
            if (art == null && artKey == null) File(context.filesDir, ART_FILE).delete()
            render(context, state, art, tint)
        }

        /** Garde la pochette sur disque (compression PNG : hors du thread principal). */
        internal suspend fun saveArt(context: Context, art: Bitmap) = withContext(Dispatchers.IO) {
            runCatching { File(context.filesDir, ART_FILE).outputStream().use { art.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        }

        internal fun savedArtKey(context: Context): String? =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("cover_key", null)

        /** L'état gardé ; [playing] forcé à faux quand le lecteur n'existe plus. */
        private fun saved(context: Context): WidgetState {
            val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return WidgetState(
                title = p.getString("title", null),
                artist = p.getString("artist", null),
                playing = p.getBoolean("playing", false) && player != null,
                loaded = p.getBoolean("loaded", false),
            )
        }

        private fun savedTint(context: Context): Int =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("tint", DEFAULT_TINT)

        /** La dernière pochette décodée, avec la date et la taille de son fichier. */
        @Volatile private var decoded: Triple<Long, Long, Bitmap?>? = null

        /** La pochette gardée ; décodée une seule fois tant que son fichier ne change pas (pas à chaque pause). */
        private fun savedArt(context: Context): Bitmap? {
            val file = File(context.filesDir, ART_FILE).takeIf { it.exists() } ?: return null
            val modified = file.lastModified()
            val length = file.length()
            decoded?.let { (m, l, art) -> if (m == modified && l == length) return art }
            val art = runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull()
            decoded = Triple(modified, length, art)
            return art
        }

        /** Fond sans pochette : le vert sombre de RustMusic. */
        internal const val DEFAULT_TINT = 0xFF16211C.toInt()

        internal fun render(
            context: Context,
            state: WidgetState = saved(context),
            art: Bitmap? = savedArt(context),
            tint: Int = savedTint(context),
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val accent = accentColor(context)
            val shown = art?.takeIf { state.loaded }
            val color = if (shown != null) tint else DEFAULT_TINT
            for (id in ids(context)) {
                val narrow = views(context, R.layout.widget_small, state, shown, accent, color, compact = true)
                val slim = views(context, R.layout.widget_small, state, shown, accent, color)
                val square = views(context, R.layout.widget_square, state, shown, accent, color)
                val large = views(context, R.layout.widget_large, state, shown, accent, color)
                val remote = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Le lanceur prend la plus grande mise en page qui tient dans la place donnée
                    RemoteViews(
                        mapOf(
                            SizeF(100f, 40f) to narrow,
                            SizeF(WIDE_MIN_WIDTH, 40f) to slim,
                            SizeF(100f, TALL_MIN_HEIGHT) to square,
                            SizeF(WIDE_MIN_WIDTH, TALL_MIN_HEIGHT) to large,
                        ),
                    )
                } else {
                    val options = manager.getAppWidgetOptions(id)
                    val tall = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) >= TALL_MIN_HEIGHT
                    val wide = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) >= WIDE_MIN_WIDTH
                    when {
                        tall && wide -> large
                        tall -> square
                        wide -> slim
                        else -> narrow
                    }
                }
                manager.updateAppWidget(id, remote)
            }
        }

        private fun views(
            context: Context, layout: Int, s: WidgetState, art: Bitmap?, accent: Int, tint: Int, compact: Boolean = false,
        ) =
            RemoteViews(context.packageName, layout).apply {
                setTextViewText(R.id.widget_title, s.title?.takeIf { s.loaded } ?: context.getString(R.string.app_name))
                setTextViewText(
                    R.id.widget_artist,
                    if (s.loaded) s.artist.orEmpty() else context.getString(R.string.widget_idle),
                )
                // Grand format et carré : casque quand rien ne joue, couleur de la pochette qui monte du bas
                val large = layout != R.layout.widget_small
                // Barre étroite : sans « précédent », pour laisser de la place au titre
                if (compact) setViewVisibility(R.id.widget_prev, View.GONE)
                // La pochette en fond ; sans pochette, le fond teinté seul (et le casque en grand format)
                if (art != null) setImageViewBitmap(R.id.widget_art, art)
                else setImageViewResource(R.id.widget_art, R.drawable.widget_none)
                setInt(R.id.widget_tint, "setColorFilter", tint)
                if (large) {
                    setViewVisibility(R.id.widget_art_icon, if (art == null) View.VISIBLE else View.GONE)
                    setInt(R.id.widget_fade, "setColorFilter", tint)
                }
                setImageViewResource(R.id.widget_play_icon, if (s.playing) R.drawable.ic_w_pause else R.drawable.ic_w_play)
                setContentDescription(R.id.widget_play, context.getString(if (s.playing) R.string.core_widget_pause else R.string.core_widget_play))
                setInt(R.id.widget_play_bg, "setColorFilter", accent)
                setOnClickPendingIntent(R.id.widget_open, openApp(context, s.loaded))
                setOnClickPendingIntent(R.id.widget_art, openApp(context, s.loaded))
                setOnClickPendingIntent(R.id.widget_play, action(context, ACTION_PLAY_PAUSE, 1))
                setOnClickPendingIntent(R.id.widget_prev, action(context, ACTION_PREV, 2))
                setOnClickPendingIntent(R.id.widget_next, action(context, ACTION_NEXT, 3))
            }

        private fun action(context: Context, action: String, code: Int) = PendingIntent.getBroadcast(
            context, code,
            Intent(context, NowPlayingWidget::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun openApp(context: Context, player: Boolean) =
            MainActivity.openIntent(context, requestCode = if (player) 11 else 10, openPlayer = player)

        /** L'accent choisi dans les réglages, sinon le vert RustMusic. */
        private fun accentColor(context: Context): Int = runCatching {
            val hex = context.app.store.current.accent?.trim()?.removePrefix("#")
            if (hex != null && hex.length == 6) (0xFF000000 or hex.toLong(16)).toInt() else null
        }.getOrNull() ?: 0xFF22C55E.toInt()
    }
}

/** Le même widget, proposé en carré (2 × 2) dans le sélecteur. */
class SquareNowPlayingWidget : NowPlayingWidget()

internal data class WidgetState(val title: String?, val artist: String?, val playing: Boolean, val loaded: Boolean)

/**
 * Publie l'état du lecteur vers le widget : à chaque changement de morceau, de métadonnées ou
 * de lecture/pause. La pochette n'est rechargée que quand elle change.
 */
internal class WidgetUpdater(
    private val context: Context,
    private val player: Player,
    private val bitmaps: BitmapLoader,
    private val scope: CoroutineScope,
) : Player.Listener {

    private var artKey: String? = NowPlayingWidget.savedArtKey(context)
    private var artJob: Job? = null

    init {
        player.addListener(this)
        NowPlayingWidget.player = player
        NowPlayingWidget.refresh = { publish(forceArt = true) }
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_MEDIA_METADATA_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_TIMELINE_CHANGED,
            )
        ) publish()
    }

    private fun publish(forceArt: Boolean = false) {
        if (!NowPlayingWidget.hasWidgets(context)) return
        val item = player.currentMediaItem
        val meta = item?.mediaMetadata ?: MediaMetadata.EMPTY
        val state = WidgetState(
            title = meta.title?.toString(),
            artist = meta.artist?.toString(),
            playing = player.playWhenReady && player.playbackState != Player.STATE_ENDED && player.playbackState != Player.STATE_IDLE,
            loaded = item != null,
        )
        val key = meta.artworkUri?.toString()
        if (key == artKey && !forceArt) {
            NowPlayingWidget.render(context, state)
            return
        }
        // Nouvelle pochette : le texte tout de suite, l'image quand elle arrive
        artKey = key
        artJob?.cancel()
        if (key == null) {
            NowPlayingWidget.save(context, state, null, null)
            return
        }
        NowPlayingWidget.render(context, state, art = null)
        artJob = scope.launch {
            // `catching` : un morceau suivant annule ce chargement, qui ne doit plus rien écrire
            val art = catching { bitmaps.loadBitmapFromMetadata(meta)?.await() }.getOrNull()
            val square = art?.let { withContext(Dispatchers.Default) { it.square(720) } }
            val tint = square?.let { withContext(Dispatchers.Default) { it.tint() } }
            if (square != null) NowPlayingWidget.saveArt(context, square)
            // Pochette en échec : retentée au prochain changement d'état, au lieu de rester absente
            else if (artKey == key) artKey = null
            NowPlayingWidget.save(context, state, square, key.takeIf { square != null }, tint ?: NowPlayingWidget.DEFAULT_TINT)
        }
    }

    /** Le service s'arrête : le widget montre la pause (et garde le dernier morceau). */
    fun release() {
        player.removeListener(this)
        artJob?.cancel()
        NowPlayingWidget.player = null
        NowPlayingWidget.refresh = null
        NowPlayingWidget.render(context)
    }
}

/**
 * Recadre au carré et réduit : la pochette est collée au bord, le widget arrondit lui-même les coins.
 * On rogne 3 % sur chaque bord : beaucoup de scans gardent un liseré sombre qui ferait une marge.
 */
private fun Bitmap.square(size: Int): Bitmap {
    val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val side = minOf(width, height) * 0.94f
    val scale = size / side
    val matrix = Matrix().apply {
        setScale(scale, scale)
        postTranslate(-(width - side) / 2f * scale, -(height - side) / 2f * scale)
    }
    Canvas(out).drawBitmap(this, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    return out
}

/**
 * La couleur de fond tirée de la pochette : moyenne pondérée par la saturation (les couleurs vives
 * comptent plus que les gris), puis ramenée à une teinte sombre et posée pour que le texte blanc reste lisible.
 */
private fun Bitmap.tint(): Int {
    val small = Bitmap.createScaledBitmap(this, 24, 24, true)
    var r = 0.0; var g = 0.0; var b = 0.0; var total = 0.0
    val hsv = FloatArray(3)
    for (y in 0 until small.height) for (x in 0 until small.width) {
        val c = small.getPixel(x, y)
        if (Color.alpha(c) < 255) continue
        Color.colorToHSV(c, hsv)
        val w = 0.08 + hsv[1] * hsv[2]
        r += Color.red(c) * w; g += Color.green(c) * w; b += Color.blue(c) * w; total += w
    }
    if (small !== this) small.recycle()
    if (total == 0.0) return NowPlayingWidget.DEFAULT_TINT
    Color.colorToHSV(Color.rgb((r / total).toInt(), (g / total).toInt(), (b / total).toInt()), hsv)
    // Une pochette noir et blanc garde un fond gris ; sinon une couleur franche mais pas criarde
    if (hsv[1] >= 0.08f) hsv[1] = hsv[1].coerceIn(0.35f, 0.65f)
    hsv[2] = 0.38f
    return Color.HSVToColor(hsv)
}
