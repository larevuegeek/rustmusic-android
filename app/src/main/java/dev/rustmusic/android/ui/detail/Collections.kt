package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.MixEditorRoute
import dev.rustmusic.android.ui.MixRoute
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.Loaded
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.mixes.MixMenuSheet
import dev.rustmusic.android.ui.theme.Rm

// Les listes de titres qui ne sont pas des playlists : les titres aimés et les mix.

@Composable
fun LikedScreen() {
    val app = LocalContext.current.app
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    // Un titre aimé ailleurs (menu, lecteur, autre appareil) : la liste est relue et l'ajoute
    val loaded = rememberLoad("liked", liked, library = false) { app.repository.likedTracks() }
    // Un morceau retiré des favoris disparaît aussitôt de la liste, sans attendre la relecture
    // (filtrée seulement quand l'un ou l'autre change)
    val filtered = remember(loaded, liked) {
        when (val s = loaded.state) {
            is Load.Ok -> Loaded(s.copy(value = s.value.filter { it.path in liked }), loaded.reload)
            else -> loaded
        }
    }
    val accent = Rm.colors.accent
    TrackCollection(
        title = "Titres aimés",
        loaded = filtered,
        kind = "Collection",
        color = accent,
        emptyTitle = "Aucun titre aimé",
        emptyMessage = "Touchez le cœur d'un titre pour le retrouver ici.",
        emptyIcon = Glyphs.Liked,
        orderLabel = "Date d'ajout",
    ) { m, _ ->
        Box(m.background(Brush.linearGradient(listOf(lerp(accent, Color.White, 0.08f), lerp(accent, Color.Black, 0.45f)))), contentAlignment = Alignment.Center) {
            Icon(Glyphs.Liked, null, tint = Color.White, modifier = Modifier.size(88.dp))
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
        }
    }
}

@Composable
fun MixScreen(route: MixRoute) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    // Chaque nouveau tirage relit le mix sans passer par le cache
    var round by rememberSaveable { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    // Vos mix : relus après une modification de leurs ingrédients
    val version by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val loaded = rememberLoad("mix:${route.kind}:${route.genre}:${route.decade}:${route.playlist}:$round", if (route.playlist != null) version else 0) {
        app.repository.mix(route.kind, route.genre, route.decade, fresh = round > 0, playlist = route.playlist)
    }
    val color = Color.hsv(route.hue, 0.55f, 0.6f)
    val tracks = (loaded.state as? Load.Ok)?.value.orEmpty()
    TrackCollection(
        title = route.title,
        loaded = loaded,
        kind = when (route.kind) {
            "genre" -> "Mix · genre"
            "decennie" -> "Mix · décennie"
            "perso" -> "Votre mix"
            else -> "Mix"
        },
        description = when {
            // « 160 titres · 7 artistes » ferait doublon avec le compte du tirage
            route.kind == "genre" -> Regex("""(\d+) artistes?""").find(route.subtitle)?.groupValues?.get(1)?.let { "Tiré parmi $it artistes, renouvelé chaque jour" }
            else -> route.subtitle
        }?.ifBlank { null } ?: "Renouvelé chaque jour",
        color = color,
        emptyTitle = "Mix vide",
        emptyMessage = "Pas assez de titres pour ce mix.",
        emptyIcon = Icons.Rounded.Shuffle,
        orderLabel = "Ordre du mix",
        actions = { TopActions(onMore = { menu = true }, moreLabel = "Actions du mix") },
    ) { m, list -> ListArt(m, list, color, Icons.Rounded.Shuffle, route.title) }

    if (menu) {
        MixMenuSheet(
            route.title, null, tracks,
            onRedraw = { round++; nav.toast("Nouveau tirage") },
            onEdit = route.playlist?.let { id -> { nav.open(MixEditorRoute(id)) } },
            onDelete = route.playlist?.let { id -> { app.repository.deletePlaylist(id); nav.toast("Mix supprimé"); nav.back() } },
            onDismiss = { menu = false },
        )
    }
}
