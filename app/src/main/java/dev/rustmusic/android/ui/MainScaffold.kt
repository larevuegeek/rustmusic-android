package dev.rustmusic.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.LocalHazePerformanceMode
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.data.Reach
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.components.ContentWidth
import dev.rustmusic.android.ui.components.LocalBottomInset
import dev.rustmusic.android.ui.components.LocalRowPlayback
import dev.rustmusic.android.ui.components.LocalWide
import dev.rustmusic.android.ui.components.TrackMenuSheet
import dev.rustmusic.android.ui.components.WideMinWidth
import dev.rustmusic.android.ui.components.rememberRowPlayback
import dev.rustmusic.android.ui.detail.AlbumScreen
import dev.rustmusic.android.ui.detail.ArtistScreen
import dev.rustmusic.android.ui.detail.GenreScreen
import dev.rustmusic.android.ui.detail.LikedScreen
import dev.rustmusic.android.ui.detail.MixScreen
import dev.rustmusic.android.ui.detail.PlaylistScreen
import dev.rustmusic.android.ui.home.HomeScreen
import dev.rustmusic.android.ui.library.AlbumsScreen
import dev.rustmusic.android.ui.library.LibraryScreen
import dev.rustmusic.android.ui.library.LibrarySectionScreen
import dev.rustmusic.android.ui.library.PlaylistsScreen
import dev.rustmusic.android.ui.mixes.MixEditorScreen
import dev.rustmusic.android.ui.mixes.MixesScreen
import dev.rustmusic.android.ui.player.MiniPlayer
import dev.rustmusic.android.ui.player.NowPlayingScreen
import dev.rustmusic.android.ui.player.PlayerCover
import dev.rustmusic.android.ui.search.SearchScreen
import dev.rustmusic.android.ui.settings.SettingsScreen
import dev.rustmusic.android.ui.settings.TabsSettingsScreen
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Le profil actif (null tant qu'il n'est pas chargé). */
val LocalProfil = staticCompositionLocalOf<Profil?> { null }

/** Le contenu de la coquille, flouté sous les barres de verre flottantes. */
val LocalHaze = staticCompositionLocalOf { HazeState() }

@Composable
fun MainScaffold(profil: Profil?, openPlayerRequest: Boolean, onOpenPlayerConsumed: () -> Unit) {
    val app = LocalContext.current.app
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haze = rememberHazeState()
    val snackbar = remember { SnackbarHostState() }
    // Seulement « un morceau est chargé » : la coquille n'est pas recomposée à chaque événement du lecteur
    val loaded = app.player.current.collectAsStateWithLifecycle()
    val hasTrack by remember { derivedStateOf { loaded.value != null } }
    // Lecteur, favoris : collectés une fois ici pour toutes les lignes de morceau
    val rowPlayback = rememberRowPlayback()

    val session by app.store.state.collectAsStateWithLifecycle()
    val tabs = remember(session.bottomTabs) { tabsOf(session.bottomTabs) }
    // Un onglet retiré de la barre alors qu'il est ouvert (réglages ouverts depuis lui) reste
    // affiché jusqu'au prochain choix ; la barre ne montre alors aucune pastille.
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var menuRemove by remember { mutableStateOf<(() -> Unit)?>(null) }
    var bottomHeight by remember { mutableStateOf(0.dp) }

    val controllers = Tab.entries.associateWith { rememberNavController() }
    val holder = rememberSaveableStateHolder()
    val current = controllers.getValue(tab)

    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest) {
            // App lancée par le widget ou la notification : le lecteur se connecte encore, on l'attend
            val ready = withTimeoutOrNull(4_000) { app.player.state.first { it.current != null } }
            if (ready != null) playerOpen = true
            onOpenPlayerConsumed()
        }
    }
    LaunchedEffect(Unit) { app.player.errors.collect { snackbar.showSnackbar(it) } }
    // Plus rien à jouer (arrêt, changement de profil) : le lecteur plein écran se referme, sans
    // quoi il resterait « ouvert » et resurgirait seul au morceau suivant
    val nothingPlaying = !hasTrack
    LaunchedEffect(nothingPlaying) { if (nothingPlaying) playerOpen = false }
    // Au démarrage, la dernière écoute attend dans le mini-lecteur, en pause
    LaunchedEffect(Unit) {
        if (app.player.state.value.current != null) return@LaunchedEffect
        // D'abord la dernière écoute de cet appareil, à la seconde près (comme le widget) ;
        // l'historique du serveur ne garde pas toujours la position
        withContext(Dispatchers.IO) { app.repository.localResume() }?.let {
            app.player.restore(it.tracks, it.index, it.positionMs)
            return@LaunchedEffect
        }
        // Sinon l'historique du serveur (même règle que la reprise par le casque ou la voiture)
        app.repository.resumeQueue()?.let { app.player.restore(it.tracks, it.index, it.positionMs) }
    }

    // Une seule instance pour toute la coquille (changer d'onglet ne recompose pas ce qui la lit) :
    // elle agit sur la pile de l'onglet ouvert au moment de l'appel
    val controller = rememberUpdatedState(current)
    val navigator = remember {
        object : Navigator {
            override fun open(route: Any) {
                playerOpen = false
                controller.value.navigate(route)
            }
            override fun back() { controller.value.popBackStack() }
            override fun trackMenu(track: Track, onRemoved: (() -> Unit)?) { menuRemove = onRemoved; menuTrack = track }
            override fun toast(message: String) { scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(message) } }
        }
    }

    // Toucher l'onglet ouvert ramène à sa page de départ
    fun selectTab(selected: Tab) {
        if (selected == tab) controllers.getValue(selected).popBackStack(selected.root, inclusive = false)
        else tab = selected
    }

    // Retour sur la racine d'un autre onglet : revenir à l'accueil
    val entry by current.currentBackStackEntryAsState()
    BackHandler(enabled = !playerOpen && tab != Tab.Home && entry != null && current.previousBackStackEntry == null) { tab = Tab.Home }

    // Le lecteur plein écran : ouvert, fini d'arriver et immobile, il couvre tout ; ce qu'il cache
    // n'est plus dessiné (mais reste composé : listes et défilements sont gardés)
    val playerShown = updateTransition(playerOpen && hasTrack, label = "player")
    val cover = remember { PlayerCover() }
    val hidden = Modifier.graphicsLayer {
        val settled = playerShown.currentState && playerShown.targetState && !playerShown.isRunning
        alpha = if (settled && cover.opaque) 0f else 1f
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Tablette : les onglets, avec leur nom, rejoignent le mini-lecteur sur une seule ligne en bas
        val wide = maxWidth >= WideMinWidth
        // La barre unique (onglets + mini-lecteur) ne tient qu'à partir de 1000 dp (tablette à
        // l'horizontale) ; en dessous, la disposition du téléphone, resserrée au centre
        val inlineBar = maxWidth >= 1000.dp
        val contentWidth = maxWidth
        SideEffect {
            ContentWidth.value = contentWidth
            ContentWidth.wide = wide
        }
        CompositionLocalProvider(
            LocalNavigator provides navigator,
            LocalRowPlayback provides rowPlayback,
            LocalBottomInset provides bottomHeight,
            LocalProfil provides profil,
            LocalHaze provides haze,
            // Verre dépoli calculé en demi-résolution : même rendu pour un flou si large, bien moins cher
            LocalHazePerformanceMode provides HazePerformanceMode.Performance,
            LocalWide provides wide,
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().then(hidden).hazeSource(haze)) {
                    holder.SaveableStateProvider(tab.name) {
                        TabHost(tab, controllers.getValue(tab))
                    }
                }

                // Fondu discret derrière les éléments flottants du bas, pour la lisibilité
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomHeight + 24.dp).then(hidden)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Rm.colors.background.copy(alpha = 0.82f)))),
                )
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .then(if (inlineBar) Modifier.navigationBarsPadding().padding(bottom = 8.dp) else Modifier)
                        .onSizeChanged { bottomHeight = with(density) { it.height.toDp() } }
                        .then(hidden),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val reach by app.reach.state.collectAsStateWithLifecycle()
                    AnimatedVisibility(
                        visible = reach != Reach.Online,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        ReachPill(reach, haze, onRetry = { app.reach.retry() })
                    }
                    if (inlineBar) {
                        // Une seule capsule : les onglets à gauche, le mini-lecteur dans la même barre
                        // La capsule s'élargit depuis le centre quand un morceau arrive, et se resserre après ;
                        // l'animation n'est lue qu'à la mise en page et au dessin de la barre
                        val open by animateFloatAsState(
                            if (hasTrack) 1f else 0f,
                            spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                            label = "barOpen",
                        )
                        WideTabBar(
                            tabs, tab, haze, { open },
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp),
                            onSelect = ::selectTab,
                        ) {
                            Box(Modifier.padding(horizontal = 10.dp).width(1.dp).height(30.dp).background(Rm.colors.label.copy(alpha = 0.12f)))
                            MiniPlayer(onOpen = { playerOpen = true }, modifier = Modifier.weight(1f), embedded = true)
                        }
                    } else {
                        AnimatedVisibility(
                            visible = hasTrack,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut(),
                        ) {
                            MiniPlayer(
                                onOpen = { playerOpen = true },
                                modifier = Modifier
                                    .then(if (wide) Modifier.widthIn(max = 640.dp) else Modifier)
                                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp),
                            )
                        }
                        TabBar(
                            tabs, tab, haze,
                            modifier = Modifier
                                .then(if (wide) Modifier.widthIn(max = 640.dp) else Modifier)
                                .navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
                            onSelect = ::selectTab,
                        )
                    }
                }

                playerShown.AnimatedVisibility(
                    visible = { it },
                    enter = slideInVertically(tween(380)) { it },
                    exit = slideOutVertically(tween(300)) { it },
                ) {
                    NowPlayingScreen(onClose = { playerOpen = false }, cover = cover)
                }

                // Les messages passent au-dessus de tout, lecteur plein écran compris
                val overPlayer = playerOpen && hasTrack
                SnackbarHost(
                    snackbar,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .then(if (overPlayer) Modifier.navigationBarsPadding().padding(bottom = 96.dp) else Modifier.padding(bottom = bottomHeight))
                        .padding(horizontal = 12.dp),
                ) { data ->
                    Snackbar(
                        data, shape = RoundedCornerShape(14.dp),
                        containerColor = Rm.colors.surfaceHigh, contentColor = Rm.colors.label,
                        actionColor = Rm.colors.accentText,
                    )
                }
            }

            menuTrack?.let { TrackMenuSheet(it, onRemove = menuRemove, onDismiss = { menuTrack = null; menuRemove = null }) }
        }
    }
}

@Composable
private fun TabHost(tab: Tab, controller: NavHostController) {
    NavHost(
        navController = controller,
        startDestination = tab.root,
        enterTransition = { slideInHorizontally(tween(320)) { it } },
        exitTransition = { slideOutHorizontally(tween(320)) { -it / 4 } + fadeOut(tween(320), 0.6f) },
        popEnterTransition = { slideInHorizontally(tween(320)) { -it / 4 } },
        popExitTransition = { slideOutHorizontally(tween(320)) { it } },
    ) {
        composable<HomeRoute> { HomeScreen() }
        composable<MixesRoute> { MixesScreen() }
        composable<LibraryRoute> { LibraryScreen() }
        composable<SearchRoute> { SearchScreen() }
        composable<SettingsRoute> { SettingsScreen() }
        composable<AlbumRoute> { AlbumScreen(it.toRoute()) }
        composable<ArtistRoute> { ArtistScreen(it.toRoute()) }
        composable<PlaylistRoute> { PlaylistScreen(it.toRoute()) }
        composable<LikedRoute> { LikedScreen() }
        composable<MixRoute> { MixScreen(it.toRoute()) }
        composable<MixEditorRoute> { MixEditorScreen(it.toRoute()) }
        composable<GenreRoute> { GenreScreen(it.toRoute()) }
        composable<AlbumsRoute> { AlbumsScreen() }
        composable<PlaylistsRoute> { PlaylistsScreen() }
        composable<SectionRoute> { LibrarySectionScreen(it.toRoute<SectionRoute>().section) }
        composable<TabsRoute> { TabsSettingsScreen() }
    }
}
