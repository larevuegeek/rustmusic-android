package dev.rustmusic.android.ui

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.ui.onboarding.OnboardingScreen
import dev.rustmusic.android.ui.theme.Emerald
import dev.rustmusic.android.ui.theme.RustMusicTheme
import dev.rustmusic.android.ui.theme.ThemeMode
import dev.rustmusic.android.ui.theme.parseColor

@Composable
fun AppRoot(
    pairUri: Uri?,
    onPairUriConsumed: () -> Unit,
    openPlayerRequest: Boolean,
    onOpenPlayerConsumed: () -> Unit,
) {
    val app = LocalContext.current.app
    val session by app.store.state.collectAsStateWithLifecycle()
    var profil by remember { mutableStateOf<Profil?>(null) }
    var splashDone by rememberSaveable { mutableStateOf(false) }
    val ready = session.isSignedIn && session.profilId != null

    // Session révoquée côté serveur : arrêter la lecture, revenir à la connexion
    LaunchedEffect(Unit) {
        app.client.signedOut.collect {
            app.player.stop()
            app.repository.clearCaches()
            app.store.signOut()
        }
    }

    // Le profil actif donne sa couleur à l'application
    LaunchedEffect(ready, session.profilId) {
        profil = null
        if (ready) {
            runCatching { app.repository.me() }.onSuccess { me -> profil = me.profils.firstOrNull { it.id == session.profilId } }
            app.repository.refreshLikes()
        }
    }

    val mode = ThemeMode.entries.getOrElse(session.themeMode) { ThemeMode.Dark }
    RustMusicTheme(accent = parseColor(session.accent) ?: Emerald, mode = mode) {
        Box(Modifier.fillMaxSize()) {
            if (ready) {
                MainScaffold(
                    profil = profil,
                    openPlayerRequest = openPlayerRequest,
                    onOpenPlayerConsumed = onOpenPlayerConsumed,
                )
            } else {
                OnboardingScreen(pairUri, onPairUriConsumed)
            }
            // Splash animé, une seule fois par lancement (pas à chaque rotation)
            if (!splashDone) SplashOverlay(onFinished = { splashDone = true })
        }
    }
}
