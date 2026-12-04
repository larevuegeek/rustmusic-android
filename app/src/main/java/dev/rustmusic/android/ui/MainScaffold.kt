package dev.rustmusic.android.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.components.glassPill
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.components.LocalBottomInset
import dev.rustmusic.android.ui.components.frosted
import dev.rustmusic.android.ui.components.TrackMenuSheet
import dev.rustmusic.android.ui.detail.AlbumScreen
import dev.rustmusic.android.ui.detail.ArtistScreen
import dev.rustmusic.android.ui.detail.GenreScreen
import dev.rustmusic.android.ui.detail.LikedScreen
import dev.rustmusic.android.ui.detail.MixScreen
import dev.rustmusic.android.ui.detail.PlaylistScreen
import dev.rustmusic.android.ui.home.HomeScreen
import dev.rustmusic.android.ui.library.AlbumsScreen
import dev.rustmusic.android.ui.library.ArtistsScreen
import dev.rustmusic.android.ui.library.GenresScreen
import dev.rustmusic.android.ui.library.LibraryScreen
import dev.rustmusic.android.ui.library.PlaylistsScreen
import dev.rustmusic.android.ui.library.SongsScreen
import dev.rustmusic.android.ui.library.LibrarySectionScreen
import dev.rustmusic.android.ui.settings.TabsSettingsScreen
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import dev.rustmusic.android.ui.player.MiniPlayer
import dev.rustmusic.android.ui.mixes.MixesScreen
import dev.rustmusic.android.ui.player.NowPlayingScreen
import dev.rustmusic.android.ui.search.SearchScreen
import dev.rustmusic.android.ui.settings.SettingsScreen
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

enum class Tab(val label: String, val icon: ImageVector, val root: Any, val detail: String) {
    Home("Écouter", Icons.Rounded.Home, HomeRoute, "Reprise, raccourcis, nouveautés"),
    Mixes("Mix", Icons.Rounded.Album, MixesRoute, "Mix du jour, genres, décennies"),
    Library("Bibliothèque", Icons.Rounded.LibraryMusic, LibraryRoute, "Toutes les sections"),
    Search("Rechercher", Icons.Rounded.Search, SearchRoute, "Titres, albums, artistes"),
    Albums("Albums", Icons.Rounded.GridView, SectionRoute("Albums"), "Section de la bibliothèque"),
    Artists("Artistes", Icons.Rounded.Person, SectionRoute("Artists"), "Section de la bibliothèque"),
    Songs("Morceaux", Icons.Rounded.MusicNote, SectionRoute("Songs"), "Section de la bibliothèque"),
    Playlists("Playlists", Icons.AutoMirrored.Rounded.QueueMusic, SectionRoute("Playlists"), "Avec les titres aimés"),
    Genres("Genres", Icons.Rounded.Category, SectionRoute("Genres"), "Section de la bibliothèque"),
    Folders("Dossiers", Icons.Rounded.Folder, SectionRoute("Folders"), "Navigation dans les dossiers"),
    ;

    companion object {
        val Default = listOf(Home, Mixes, Library, Search)
        const val Max = 5
    }
}

/** Les onglets choisis, Écouter toujours en premier ; sinon ceux par défaut. */
fun tabsOf(names: List<String>): List<Tab> {
    val picked = names.mapNotNull { n -> Tab.entries.firstOrNull { it.name == n } }.distinct().filter { it != Tab.Home }.take(Tab.Max - 1)
    return if (picked.isEmpty()) Tab.Default else listOf(Tab.Home) + picked
}

val LocalProfil = staticCompositionLocalOf<Profil?> { null }
val LocalHaze = staticCompositionLocalOf { HazeState() }

@Composable
fun MainScaffold(profil: Profil?, openPlayerRequest: Boolean, onOpenPlayerConsumed: () -> Unit) {
    val app = LocalContext.current.app
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haze = rememberHazeState()
    val snackbar = remember { SnackbarHostState() }
    val playerState by app.player.state.collectAsStateWithLifecycle()

    val session by app.store.state.collectAsStateWithLifecycle()
    val tabs = remember(session.bottomTabs) { tabsOf(session.bottomTabs) }
    var tab by rememberSaveable { mutableStateOf(Tab.Home) }
    // Un onglet retiré de la barre alors qu'il est ouvert (réglages ouverts depuis lui) reste
    // affiché jusqu'au prochain choix ; la barre ne montre alors aucune pastille.
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    var menuRemove by remember { mutableStateOf<(() -> Unit)?>(null) }
    var bottomHeight by remember { mutableStateOf(0.dp) }

    val controllers = Tab.entries.associateWith { rememberNavController() }
    val holder = rememberSaveableStateHolder()
    val current = controllers.getValue(tab)

    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest) { if (playerState.current != null) playerOpen = true; onOpenPlayerConsumed() }
    }
    LaunchedEffect(Unit) { app.player.errors.collect { snackbar.showSnackbar(it) } }
    // Au démarrage, la dernière écoute attend dans le mini-lecteur, en pause
    LaunchedEffect(Unit) {
        if (app.player.state.value.current != null) return@LaunchedEffect
        runCatching {
            val recent = app.repository.recent().distinctBy { it.path }.take(20)
            if (recent.isNotEmpty()) {
                val tracks = app.repository.tracksByPaths(recent.map { it.path })
                val start = tracks.indexOfFirst { it.path == recent[0].path }.coerceAtLeast(0)
                app.player.restore(tracks, start, (recent[0].lastPosition * 1000).toLong())
            }
        }
    }

    val navigator = remember(current) {
        object : Navigator {
            override fun open(route: Any) {
                playerOpen = false
                current.navigate(route)
            }
            override fun back() { current.popBackStack() }
            override fun openPlayer() { playerOpen = true }
            override fun trackMenu(track: Track, onRemoved: (() -> Unit)?) { menuRemove = onRemoved; menuTrack = track }
            override fun toast(message: String) { scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(message) } }
        }
    }

    // Retour sur la racine d'un autre onglet : revenir à l'accueil
    val entry by current.currentBackStackEntryAsState()
    BackHandler(enabled = !playerOpen && tab != Tab.Home && entry != null && current.previousBackStackEntry == null) { tab = Tab.Home }

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        LocalBottomInset provides bottomHeight,
        LocalProfil provides profil,
        LocalHaze provides haze,
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().hazeSource(haze)) {
                holder.SaveableStateProvider(tab.name) {
                    TabHost(tab, controllers.getValue(tab))
                }
            }

            // Fondu discret derrière les éléments flottants du bas, pour la lisibilité
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomHeight + 24.dp)
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, Rm.colors.background.copy(alpha = 0.82f)))),
            )
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .onSizeChanged { bottomHeight = with(density) { it.height.toDp() } },
            ) {
                SnackbarHost(snackbar, Modifier.padding(horizontal = 12.dp)) { data ->
                    Snackbar(
                        data, shape = RoundedCornerShape(14.dp),
                        containerColor = Rm.colors.surfaceHigh, contentColor = Rm.colors.label,
                        actionColor = Rm.colors.accentText,
                    )
                }
                AnimatedVisibility(
                    visible = playerState.current != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                ) {
                    MiniPlayer(onOpen = { playerOpen = true }, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 10.dp))
                }
                TabBar(tabs, tab, haze) { selected ->
                    if (selected == tab) {
                        controllers.getValue(selected).popBackStack(selected.root, inclusive = false)
                    } else tab = selected
                }
            }

            AnimatedVisibility(
                visible = playerOpen && playerState.current != null,
                enter = slideInVertically(tween(380)) { it },
                exit = slideOutVertically(tween(300)) { it },
            ) {
                NowPlayingScreen(onClose = { playerOpen = false })
            }
        }

        menuTrack?.let { TrackMenuSheet(it, onRemove = menuRemove, onDismiss = { menuTrack = null; menuRemove = null }) }
    }
}

/**
 * Barre d'onglets flottante en « liquid glass » (comme iOS) : capsule de verre dépoli au-dessus
 * du contenu, reflet et liseré clairs, et une pastille de verre qui glisse sous l'onglet actif.
 */
@Composable
internal fun TabBar(
    tabs: List<Tab>, selected: Tab, haze: HazeState?,
    modifier: Modifier = Modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
    onSelect: (Tab) -> Unit,
) {
    val c = Rm.colors
    val shape = RoundedCornerShape(percent = 50)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .then(modifier)
            .height(66.dp)
            .liquidGlass(haze, shape)
            .padding(5.dp),
    ) {
        val count = tabs.size
        val tabWidth = maxWidth / count
        val index = tabs.indexOf(selected)
        val x by animateDpAsState(tabWidth * index.coerceAtLeast(0), spring(dampingRatio = 0.72f, stiffness = 420f), label = "tab")
        // Pastille de verre sous l'onglet actif
        if (index >= 0) Box(
            Modifier
                .offset(x = x)
                .width(tabWidth)
                .fillMaxHeight()
                .glassPill(shape),
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEach { t ->
                val active = t == selected
                val tint by animateColorAsState(if (active) c.accentText else c.label.copy(alpha = 0.72f), label = "tint")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(shape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() }, indication = null,
                            role = androidx.compose.ui.semantics.Role.Tab,
                        ) { onSelect(t) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Icon(t.icon, null, tint = tint, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        t.label, color = tint, fontSize = 11.sp, maxLines = 1,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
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
        composable<GenreRoute> { GenreScreen(it.toRoute()) }
        composable<AlbumsRoute> { AlbumsScreen() }
        composable<ArtistsRoute> { ArtistsScreen() }
        composable<SongsRoute> { SongsScreen() }
        composable<PlaylistsRoute> { PlaylistsScreen() }
        composable<GenresRoute> { GenresScreen() }
        composable<SectionRoute> { LibrarySectionScreen(it.toRoute<SectionRoute>().section) }
        composable<TabsRoute> { TabsSettingsScreen() }
    }
}
