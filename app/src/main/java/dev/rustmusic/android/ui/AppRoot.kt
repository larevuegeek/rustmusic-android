package dev.rustmusic.android.ui

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.ui.components.BrandSpot
import dev.rustmusic.android.ui.components.LocalBrandSpot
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
    // La barre de marque de l'accueil, où le splash vient poser son logo
    val brandSpot = remember { BrandSpot(covered = !splashDone) }
    // Sous le fond opaque du splash, l'application se compose et se met en page (le logo de
    // l'accueil donne sa place) mais ne se dessine pas : flous et verre ne coûtent rien d'ici là
    var underSplash by remember { mutableStateOf(!splashDone) }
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
            catching { app.repository.me() }.onSuccess { me -> profil = me.profils.firstOrNull { it.id == session.profilId } }
            catching { app.repository.refreshLikes() }
        }
    }
    // Profil manqué au démarrage (serveur injoignable, rien en cache) : le reprendre au retour
    LaunchedEffect(ready) {
        if (ready) app.reach.reconnected.collect {
            if (profil == null) catching { app.repository.me() }.onSuccess { me -> profil = me.profils.firstOrNull { it.id == app.store.current.profilId } }
            catching { app.repository.refreshLikes() }
        }
    }

    // Lien d'appairage reçu alors qu'un compte est déjà ouvert : on l'écarte (il resurgirait
    // sinon à la prochaine déconnexion)
    val context = LocalContext.current
    LaunchedEffect(pairUri, session.isSignedIn) {
        if (pairUri != null && session.isSignedIn) {
            Toast.makeText(context, context.getString(R.string.core_already_signed_in), Toast.LENGTH_LONG).show()
            onPairUriConsumed()
        }
    }

    val mode = ThemeMode.entries.getOrElse(session.themeMode) { ThemeMode.Dark }
    RustMusicTheme(accent = parseColor(session.accent) ?: Emerald, mode = mode) {
        CompositionLocalProvider(LocalBrandSpot provides brandSpot) {
            // Les repères de test (testTag) visibles d'UiAutomator comme identifiants de ressource
            Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (underSplash) 0f else 1f }) {
                    if (ready) {
                        // Un autre profil : coquille neuve (onglet Écouter, piles de navigation et chargements
                        // repartent de zéro, la dernière écoute du nouveau profil est reprise)
                        key(session.profilId) {
                            MainScaffold(
                                profil = profil,
                                openPlayerRequest = openPlayerRequest,
                                onOpenPlayerConsumed = onOpenPlayerConsumed,
                            )
                        }
                    } else {
                        OnboardingScreen(pairUri.takeUnless { session.isSignedIn }, onPairUriConsumed)
                    }
                }
                // Splash animé, une seule fois par lancement (pas à chaque rotation)
                if (!splashDone) {
                    SplashOverlay(
                        onUncover = { underSplash = false },
                        onFinished = { splashDone = true; brandSpot.covered = false },
                    )
                }
            }
        }
    }
}
