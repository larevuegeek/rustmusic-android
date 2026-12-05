package dev.rustmusic.android.ui.mixes

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.AppContainer
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.FixedMixes
import dev.rustmusic.android.data.Mix
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.dailyGenreMixes
import dev.rustmusic.android.data.decadeMixes
import dev.rustmusic.android.data.genreMixes
import dev.rustmusic.android.data.key
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.pluralStr
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.MixEditorRoute
import dev.rustmusic.android.ui.MixRoute
import dev.rustmusic.android.ui.Navigator
import dev.rustmusic.android.ui.SettingsRoute
import dev.rustmusic.android.ui.components.GridRows
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.ProfileAvatar
import dev.rustmusic.android.ui.components.RootScaffold
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.components.loadItems
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Lance un mix (le tirage montré sur la carte, s'il existe). */
fun CoroutineScope.playMix(app: AppContainer, nav: Navigator, mix: Mix) = launch {
    catching { app.repository.mix(mix.kind, mix.genre, mix.decade, playlist = mix.playlist) }
        .onSuccess { tracks -> if (tracks.isEmpty()) nav.toast(str(R.string.mix_empty_now)) else app.player.play(tracks, shuffle = false) }
        .onFailure { nav.toast(it.readable()) }
}

fun Mix.route() = MixRoute(kind, title, subtitle, genre, hue, decade, playlist)

/** Un de vos mix, en tuile. */
fun Playlist.toMix() = Mix(
    "perso", name, str(R.string.mix_custom_subtitle, pluralStr(R.plurals.mix_tracks, trackCount)), str(R.string.mix_tag_yours),
    hue = hueOf(name), playlist = id,
)

private data class MixesPage(val forYou: List<Mix>, val shuffle: Mix?, val yours: List<Mix>, val genres: List<Mix>, val decades: List<Mix>)

/** Onglet Mix, comme sur le bureau : pour vous (renouvelés chaque jour), par genre, par décennie. */
@Composable
fun MixesScreen() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val profil = LocalProfil.current
    // Chaque « Nouveaux tirages » fait relire toutes les tuiles
    var round by rememberSaveable { mutableIntStateOf(0) }
    var menuFor by remember { mutableStateOf<Pair<Mix, List<Track>>?>(null) }
    val draws = remember { mutableStateMapOf<String, List<Track>>() }
    // Un mix créé, modifié ou supprimé relit la page
    val version by app.repository.playlistsVersion.collectAsStateWithLifecycle()
    val loaded = rememberLoad("mixes", version) {
        coroutineScope {
            val customs = async { catching { app.repository.customMixes() }.getOrDefault(emptyList()) }
            val genres = async { app.repository.mixGenres() }
            val albums = catching { app.repository.albums() }.getOrDefault(emptyList())
            val byGenre = genreMixes(genres.await(), albums)
            val daily = dailyGenreMixes(byGenre).map { it.copy(tag = str(R.string.mix_tag_daily)) }
            // L'onglet dit « QUALITÉ STUDIO » là où l'accueil dit « 24 BIT + »
            val (forgotten, hiRes, shuffle) = FixedMixes
            MixesPage(
                forYou = daily + listOf(forgotten, hiRes.copy(tag = str(R.string.mix_tag_studio))),
                shuffle = shuffle,
                yours = customs.await().map { it.toMix() },
                genres = byGenre.filter { g -> daily.none { it.genre == g.genre } },
                decades = decadeMixes(albums),
            )
        }
    }

    fun play(mix: Mix) {
        val draw = draws[mix.key]
        if (draw.isNullOrEmpty()) scope.playMix(app, nav, mix) else app.player.play(draw)
    }

    RootScaffold(
        title = stringResource(R.string.mix_screen_title),
        refreshing = (loaded.state as? Load.Ok)?.refreshing == true,
        onRefresh = loaded.reload,
        largeTitle = {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.mix_renewed_daily), color = Rm.colors.secondary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(vertical = 4.dp))
                    Text(stringResource(R.string.mix_screen_title), style = MaterialTheme.typography.displaySmall)
                }
                val redrawAll = stringResource(R.string.mix_redraw_all)
                Box(
                    Modifier.size(44.dp).liquidGlass(null, CircleShape, shadow = 8.dp)
                        .clickable(onClickLabel = redrawAll, role = Role.Button) {
                            app.repository.forgetMixes()
                            draws.clear()
                            round++
                            nav.toast(redrawAll)
                        },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Refresh, redrawAll, tint = Rm.colors.label) }
                Spacer(Modifier.width(8.dp))
                ProfileAvatar(profil, Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.mix_profile_settings)) { nav.open(SettingsRoute) })
            }
        },
    ) {
        loadItems(loaded) { page ->
            @Composable
            fun Tile(m: Mix, modifier: Modifier, wide: Boolean = false) {
                val draw = draws[m.key]
                LaunchedEffect(m.key, round) {
                    if (draws[m.key] == null) catching { app.repository.mix(m.kind, m.genre, m.decade, playlist = m.playlist) }.onSuccess { draws[m.key] = it }
                }
                if (wide) MixBanner(m, draw, modifier, onPlay = { play(m) }, onMenu = { menuFor = m to draw.orEmpty() }) { nav.open(m.route()) }
                else MixTile(m, draw, modifier, onPlay = { play(m) }, onMenu = { menuFor = m to draw.orEmpty() }) { nav.open(m.route()) }
            }
            fun section(@StringRes title: Int, @StringRes description: Int, mixes: List<Mix>, extra: Mix? = null) {
                if (mixes.isEmpty()) return
                item(key = "h:$title") { MixSectionHeader(stringResource(title), stringResource(description)) }
                item(key = "g:$title") { MixGrid(mixes) { m, mod -> Tile(m, mod) } }
                if (extra != null) item(key = "x:$title") { Tile(extra, Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp), wide = true) }
            }
            section(R.string.mix_section_for_you, R.string.mix_section_for_you_desc, page.forYou, page.shuffle)
            item(key = "h:yours") { MixSectionHeader(stringResource(R.string.mix_section_yours), stringResource(R.string.mix_section_yours_desc)) }
            if (page.yours.isNotEmpty()) item(key = "g:yours") { MixGrid(page.yours) { m, mod -> Tile(m, mod) } }
            item(key = "new:yours") {
                CreateMixBanner(Modifier.padding(start = 20.dp, end = 20.dp, top = if (page.yours.isEmpty()) 0.dp else 18.dp)) { nav.open(MixEditorRoute()) }
            }
            section(R.string.mix_section_genres, R.string.mix_section_genres_desc, page.genres)
            section(R.string.mix_section_decades, R.string.mix_section_decades_desc, page.decades)
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    menuFor?.let { (mix, tracks) ->
        MixMenuSheet(
            mix.title, mix.tag, tracks,
            onRedraw = {
                catching { app.repository.mix(mix.kind, mix.genre, mix.decade, fresh = true, playlist = mix.playlist) }
                    .onSuccess { draws[mix.key] = it; nav.toast(str(R.string.mix_redrawn, mix.title)) }
                    .onFailure { nav.toast(it.readable()) }
            },
            onEdit = mix.playlist?.let { id -> { nav.open(MixEditorRoute(id)) } },
            onDelete = mix.playlist?.let { id -> { app.repository.deletePlaylist(id); draws.remove(mix.key); nav.toast(str(R.string.mix_deleted)) } },
            onDismiss = { menuFor = null },
        )
    }
}

@Composable
private fun MixSectionHeader(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 14.dp)) {
        Text(
            title, color = Rm.colors.label,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.03).em),
        )
        Spacer(Modifier.height(2.dp))
        Text(description, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Grille de mix : deux colonnes sur un téléphone, trois ou quatre sur tablette. */
@Composable
private fun MixGrid(mixes: List<Mix>, tile: @Composable (Mix, Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        val columns = when {
            maxWidth >= 840.dp -> 4
            maxWidth >= 560.dp -> 3
            else -> 2
        }
        GridRows(mixes, columns, spacing = 14.dp, rowSpacing = 22.dp) { m, cell -> tile(m, cell) }
    }
}

/** « Créer un mix » : un bandeau discret sous vos mix. */
@Composable
private fun CreateMixBanner(modifier: Modifier, onClick: () -> Unit) {
    val c = Rm.colors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier.fillMaxWidth().clip(shape)
            .background(c.accent.copy(alpha = 0.07f))
            .border(1.dp, c.accent.copy(alpha = 0.28f), shape)
            .clickable(onClickLabel = stringResource(R.string.mix_create), role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, null, tint = c.onAccent, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.mix_create), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.mix_create_desc),
                color = c.secondary, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
