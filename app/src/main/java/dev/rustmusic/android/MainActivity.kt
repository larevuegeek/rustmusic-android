package dev.rustmusic.android

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.rustmusic.android.ui.AppRoot

class MainActivity : ComponentActivity() {

    private var pairUri by mutableStateOf<Uri?>(null)
    private var openPlayer by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // Après une rotation ou depuis les applis récentes, l'intent de lancement est rejoué :
        // son lien d'appairage a déjà servi, il ne doit pas repartir
        val replayed = savedInstanceState != null || (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (!replayed) handle(intent)
        app.player.connect()

        setContent {
            AppRoot(
                pairUri = pairUri,
                onPairUriConsumed = { pairUri = null },
                openPlayerRequest = openPlayer,
                onOpenPlayerConsumed = { openPlayer = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        intent ?: return
        val data = intent.data
        if (data?.scheme == "rustmusic" && data.host == "pair") pairUri = data
        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) openPlayer = true
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "open_player"

        /** Ouvre l'application ; [openPlayer] : sur l'écran de lecture (notification, widget). */
        fun openIntent(context: Context, requestCode: Int, openPlayer: Boolean): PendingIntent = PendingIntent.getActivity(
            context, requestCode,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_OPEN_PLAYER, openPlayer),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
