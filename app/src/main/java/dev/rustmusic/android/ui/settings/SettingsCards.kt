package dev.rustmusic.android.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.MeResponse
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.data.Reach
import dev.rustmusic.android.data.Session
import dev.rustmusic.android.data.StreamQuality
import dev.rustmusic.android.playback.Normalization
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.TabsRoute
import dev.rustmusic.android.ui.components.ChoiceMenu
import dev.rustmusic.android.ui.components.FlatTag
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.IconRow
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.ProfileDisc
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.TextAction
import dev.rustmusic.android.ui.tabsOf
import dev.rustmusic.android.ui.theme.AccentPresets
import dev.rustmusic.android.ui.theme.Emerald
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.ThemeMode
import dev.rustmusic.android.ui.theme.parseColor
import dev.rustmusic.android.ui.theme.toHex
import kotlinx.coroutines.launch

// Les rubriques simples des réglages : profils, apparence, qualité, volume, serveur.

/** Tous les profils du compte en rangée de disques, l'actif cerclé d'accent ; toucher un autre y passe. */
@Composable
internal fun ProfilesRow(profils: List<Profil>, activeId: Long?) {
    val app = LocalContext.current.app
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(profils.size, key = { profils[it].id }) { i ->
            val p = profils[i]
            val active = p.id == activeId
            Column(
                Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = !active, onClickLabel = "Changer de profil") {
                    // Comme sur le bureau : la lecture du profil quitté s'arrête, puis la coquille
                    // repart sur l'accueil du nouveau (AppRoot la recrée à chaque profil).
                    // Hors de l'écran : le quitter ne doit pas couper le changement en deux.
                    app.scope.launch {
                        app.player.stop().join()
                        app.repository.clearCaches()
                        app.store.update { it.copy(profilId = p.id, libraryId = null) }
                    }
                }.padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ProfileDisc(p, 64.dp, active)
                Spacer(Modifier.height(6.dp))
                Text(
                    p.name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (active) Rm.colors.label else Rm.colors.secondary,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

/** Couleur d'accent, thème, onglets du bas et raccourcis masqués de l'accueil. */
@Composable
internal fun AppearanceCard(session: Session) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val accent = parseColor(session.accent) ?: Emerald
    val themeMode = ThemeMode.entries.getOrElse(session.themeMode) { ThemeMode.Dark }
    Grouped {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Couleur d'accent", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    AccentPresets.firstOrNull { it.second.toHex() == accent.toHex() }?.first ?: "Personnalisée",
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                AccentPresets.forEach { (name, color) ->
                    val selected = color.toHex() == accent.toHex()
                    Box(
                        Modifier.size(26.dp).clip(CircleShape)
                            .border(2.dp, if (selected) Rm.colors.label else Color.Transparent, CircleShape)
                            .padding(if (selected) 4.dp else 0.dp).clip(CircleShape).background(color)
                            .clickable(onClickLabel = name, role = Role.RadioButton) {
                                scope.launch { app.store.update { it.copy(accent = color.toHex()) } }
                            },
                    )
                }
            }
        }
        Separator(start = 16.dp)
        var themeMenu by remember { mutableStateOf(false) }
        Box {
            SettingRow("Thème", null, onClick = { themeMenu = true }, verticalPadding = 16.dp) {
                Text(themeMode.label, color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.size(18.dp))
            }
            ChoiceMenu(
                themeMenu, "Thème", ThemeMode.entries.map { it.label }, themeMode.ordinal,
                onDismiss = { themeMenu = false }, offsetY = 52.dp,
            ) { i ->
                themeMenu = false
                scope.launch { app.store.update { it.copy(themeMode = i) } }
            }
        }
        // Onglets du bas : leur choix et leur ordre, sur un écran à part
        Separator(start = 16.dp)
        SettingRow(
            "Onglets du bas", tabsOf(session.bottomTabs).joinToString(" · ") { it.label },
            onClick = { nav.open(TabsRoute) }, verticalPadding = 16.dp, subtitleLines = 1,
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
        }
        // Raccourcis masqués de l'accueil (par appui long), pour ce profil
        val prefix = "${session.profilId ?: 0L}|"
        val hidden = session.hiddenShortcuts.count { it.startsWith(prefix) }
        Separator(start = 16.dp)
        SettingRow(
            "Raccourcis de l'accueil",
            if (hidden == 0) "Appui long sur un raccourci pour le masquer" else if (hidden == 1) "1 raccourci masqué" else "$hidden raccourcis masqués",
            verticalPadding = 16.dp, subtitleLines = Int.MAX_VALUE,
        ) {
            if (hidden > 0) {
                TextAction("Tout réafficher") {
                    scope.launch { app.store.update { s -> s.copy(hiddenShortcuts = s.hiddenShortcuts.filterNot { it.startsWith(prefix) }.toSet()) } }
                }
            }
        }
    }
}

/** Qualité d'écoute en Wi-Fi et en réseau mobile, chacune avec son menu de choix. */
@Composable
internal fun QualityCard(session: Session) {
    val app = LocalContext.current.app
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf<Boolean?>(null) } // true : Wi-Fi, false : réseau mobile
    Grouped {
        QualityRow("Wi-Fi", Icons.Rounded.Wifi, session.wifiQuality, picker == true, { picker = true }, { picker = null }) { q ->
            scope.launch { app.store.update { it.copy(wifiQuality = q) } }
        }
        Separator(start = 52.dp)
        QualityRow("Réseau mobile", Icons.Rounded.SignalCellularAlt, session.cellularQuality, picker == false, { picker = false }, { picker = null }) { q ->
            scope.launch { app.store.update { it.copy(cellularQuality = q) } }
        }
    }
}

/** Qualité d'un réseau : la valeur et son étiquette plate ; toucher ouvre le menu de choix. */
@Composable
private fun QualityRow(
    title: String, icon: ImageVector, quality: StreamQuality, open: Boolean,
    onOpen: () -> Unit, onDismiss: () -> Unit, onPick: (StreamQuality) -> Unit,
) {
    val c = Rm.colors
    val lossless = quality == StreamQuality.LOSSLESS
    Box {
        SettingRow(title, quality.label, icon = icon, onClick = onOpen, subtitleLines = Int.MAX_VALUE) {
            FlatTag(
                if (lossless) "SANS PERTE" else "AAC ${quality.bitrate}",
                if (lossless) c.lossless else c.secondary,
                if (lossless) c.losslessBg else c.label.copy(alpha = 0.07f),
            )
        }
        ChoiceMenu(
            open, "Qualité · $title", StreamQuality.entries.map { it.label }, quality.ordinal,
            onDismiss = onDismiss, subtitles = StreamQuality.entries.map { it.detail }, width = 300.dp, offsetY = 60.dp,
        ) { i -> onDismiss(); onPick(StreamQuality.entries[i]) }
    }
}

/** Normalisation du volume (ReplayGain), au menu de choix. */
@Composable
internal fun VolumeCard(session: Session) {
    val app = LocalContext.current.app
    val scope = rememberCoroutineScope()
    var picker by remember { mutableStateOf(false) }
    Grouped {
        Box {
            SettingRow(
                "Normaliser le volume", session.normalization.label, icon = Icons.AutoMirrored.Rounded.VolumeUp,
                onClick = { picker = true }, subtitleLines = Int.MAX_VALUE,
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
            }
            ChoiceMenu(
                picker, "Normaliser le volume", Normalization.entries.map { it.label }, session.normalization.ordinal,
                onDismiss = { picker = false }, subtitles = Normalization.entries.map { it.detail }, width = 300.dp, offsetY = 60.dp,
            ) { i ->
                picker = false
                scope.launch { app.store.update { it.copy(normalization = Normalization.entries[i]) } }
            }
        }
    }
}

/** Le serveur : son nom, son adresse et l'état du réseau. */
@Composable
internal fun ServerCard(session: Session, me: Load<MeResponse>) {
    val app = LocalContext.current.app
    Grouped {
        IconRow(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            leading = { Icon(Icons.Rounded.Dns, null, tint = Rm.colors.accentText, modifier = Modifier.size(22.dp)) },
        ) {
            Column(Modifier.weight(1f)) {
                Text(session.serverName ?: "RustMusic Server", style = MaterialTheme.typography.bodyLarge)
                Text(session.serverUrl?.substringAfter("://") ?: "", color = Rm.colors.secondary, style = MonoStyle.copy(fontSize = 12.sp))
            }
            // L'état du réseau, pas celui du compte : /me peut venir du cache hors ligne
            val reach by app.reach.state.collectAsStateWithLifecycle()
            val online = reach == Reach.Online && me is Load.Ok
            Row(
                Modifier.clip(CircleShape).background(if (online) Rm.colors.accentSoft else Rm.colors.surfaceHigh).padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(if (online) Rm.colors.accent else Rm.colors.tertiary))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (online) "Connecté" else if (reach != Reach.Online || me is Load.Failed) "Hors ligne" else "…",
                    color = if (online) Rm.colors.accentText else Rm.colors.secondary, style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}
