package dev.rustmusic.android.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.ui.components.Segmented
import dev.rustmusic.android.ui.components.TopBarSpace
import dev.rustmusic.android.ui.theme.AccentPresets
import dev.rustmusic.android.ui.theme.Emerald
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.ThemeMode
import dev.rustmusic.android.ui.theme.parseColor
import dev.rustmusic.android.ui.theme.toHex
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import dev.rustmusic.android.BuildConfig
import dev.rustmusic.android.app
import dev.rustmusic.android.data.RefreshRequest
import dev.rustmusic.android.data.StreamQuality
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.TabsRoute
import dev.rustmusic.android.ui.tabsOf
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.onboarding.ProfileAvatar
import dev.rustmusic.android.ui.theme.Rm
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.ui.unit.em
import dev.rustmusic.android.ui.components.ChoiceMenu
import dev.rustmusic.android.ui.onboarding.ProfileDisc
import dev.rustmusic.android.ui.components.RmDialog
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = context.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val session by app.store.state.collectAsStateWithLifecycle()
    val profil = LocalProfil.current
    val me = rememberLoad("me") { app.repository.me() }
    var confirmLogout by remember { mutableStateOf(false) }
    var qualityPicker by remember { mutableStateOf<Boolean?>(null) } // true : Wi-Fi, false : réseau mobile

    val accent = parseColor(session.accent) ?: Emerald
    val themeMode = ThemeMode.entries.getOrElse(session.themeMode) { ThemeMode.Dark }

    DetailScaffold("Réglages") {
        item { TopBarSpace() }
        item { Text("Réglages", style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, bottom = 4.dp)) }

        // Profil d'écoute : tous les profils en rangée, l'actif cerclé d'accent
        val profils = (me.state as? Load.Ok)?.value?.profils.orEmpty().ifEmpty { listOfNotNull(profil) }
        item { Header("Profil d'écoute") }
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                items(profils.size, key = { profils[it].id }) { i ->
                    val p = profils[i]
                    val active = p.id == session.profilId
                    Column(
                        Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = !active, onClickLabel = "Changer de profil") {
                            scope.launch {
                                app.player.stop()
                                app.repository.clearCaches()
                                app.store.update { it.copy(profilId = p.id, libraryId = null) }
                                nav.back()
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
        (me.state as? Load.Ok)?.value?.user?.let { user ->
            item {
                Text(
                    "Compte ${user.displayName ?: user.username}", color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 20.dp, top = 8.dp),
                )
            }
        }

        item { Header("Apparence") }
        item {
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
                    Row(
                        Modifier.fillMaxWidth().clickable { themeMenu = true }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Thème", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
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
                Row(
                    Modifier.fillMaxWidth().clickable { nav.open(TabsRoute) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Onglets du bas", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            tabsOf(session.bottomTabs).joinToString(" · ") { it.label },
                            color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
                }
                // Raccourcis masqués de l'accueil (par appui long), pour ce profil
                val prefix = "${session.profilId ?: 0L}|"
                val hidden = session.hiddenShortcuts.count { it.startsWith(prefix) }
                Separator(start = 16.dp)
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Raccourcis de l'accueil", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (hidden == 0) "Appui long sur un raccourci pour le masquer" else if (hidden == 1) "1 raccourci masqué" else "$hidden raccourcis masqués",
                            color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (hidden > 0) {
                        Text(
                            "Tout réafficher", color = Rm.colors.accentText, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                scope.launch { app.store.update { s -> s.copy(hiddenShortcuts = s.hiddenShortcuts.filterNot { it.startsWith(prefix) }.toSet()) } }
                            }.padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        item { Header("Qualité d'écoute") }
        item {
            Grouped {
                QualityRow("Wi-Fi", Icons.Rounded.Wifi, session.wifiQuality, qualityPicker == true, { qualityPicker = true }, { qualityPicker = null }) { q ->
                    scope.launch { app.store.update { it.copy(wifiQuality = q) } }
                }
                Separator(start = 52.dp)
                QualityRow("Réseau mobile", Icons.Rounded.SignalCellularAlt, session.cellularQuality, qualityPicker == false, { qualityPicker = false }, { qualityPicker = null }) { q ->
                    scope.launch { app.store.update { it.copy(cellularQuality = q) } }
                }
            }
        }
        item {
            Text(
                "« Sans perte » envoie le fichier d'origine quand le téléphone sait le lire (FLAC, MP3, AAC, Opus, Vorbis, WAV). " +
                    "Les autres formats (DSD, SACD, APE, ALAC…) sont convertis en FLAC par le serveur.",
                color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
            )
        }

        item { Header("Suivi d'écoute") }
        item { ScrobbleCard() }

        item { Header("Ma bibliothèque") }
        item { LibraryStatsCard() }

        item { Header("Sécurité") }
        item { SecurityCard() }

        item { Header("Serveur") }
        item {
            Grouped {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Dns, null, tint = Rm.colors.accentText, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(session.serverName ?: "RustMusic Server", style = MaterialTheme.typography.bodyLarge)
                        Text(session.serverUrl?.substringAfter("://") ?: "", color = Rm.colors.secondary, style = MonoStyle.copy(fontSize = 12.sp))
                    }
                    val online = me.state is Load.Ok
                    Row(
                        Modifier.clip(CircleShape).background(if (online) Rm.colors.accentSoft else Rm.colors.surfaceHigh).padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (online) Rm.colors.accent else Rm.colors.tertiary))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (online) "Connecté" else if (me.state is Load.Failed) "Hors ligne" else "…",
                            color = if (online) Rm.colors.accentText else Rm.colors.secondary, style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                Separator(start = 52.dp)
                MenuRow("Vider le cache des pochettes", Icons.Rounded.CleaningServices) {
                    SingletonImageLoader.get(context).let { loader ->
                        loader.memoryCache?.clear()
                        loader.diskCache?.clear()
                    }
                    nav.toast("Cache vidé")
                }
            }
        }
        item { Spacer(Modifier.height(20.dp)) }
        item {
            Grouped {
                MenuRow("Se déconnecter", Icons.AutoMirrored.Rounded.Logout, tint = Rm.colors.danger) { confirmLogout = true }
            }
        }
        item {
            Text(
                "RustMusic pour Android ${BuildConfig.VERSION_NAME}",
                color = Rm.colors.tertiary, style = MonoStyle.copy(fontSize = 11.sp),
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp), textAlign = TextAlign.Center,
            )
        }
    }

    if (confirmLogout) {
        RmDialog(
            "Se déconnecter ?", onDismiss = { confirmLogout = false }, confirm = "Se déconnecter", danger = true,
            onConfirm = {
                confirmLogout = false
                scope.launch {
                    val refresh = app.store.current.refreshToken
                    app.player.stop()
                    if (refresh != null) runCatching { app.client.api.logout(RefreshRequest(refresh)) }
                    app.repository.clearCaches()
                    app.store.signOut()
                }
            },
        ) {
            Text("Cet appareil sera retiré des appareils connectés de votre compte.", color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Header(text: String) {
    Text(
        text.uppercase(), color = Rm.colors.heading, style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(start = 24.dp, top = 28.dp, bottom = 8.dp),
    )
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
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = c.accentText, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(quality.label, color = c.secondary, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                if (lossless) "SANS PERTE" else "AAC ${quality.bitrate}", maxLines = 1,
                style = MonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em),
                color = if (lossless) c.lossless else c.secondary,
                modifier = Modifier.clip(RoundedCornerShape(5.dp))
                    .background(if (lossless) c.losslessBg else c.label.copy(alpha = 0.07f))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
        ChoiceMenu(
            open, "Qualité · $title", StreamQuality.entries.map { it.label }, quality.ordinal,
            onDismiss = onDismiss, subtitles = StreamQuality.entries.map { it.detail }, width = 300.dp, offsetY = 60.dp,
        ) { i -> onDismiss(); onPick(StreamQuality.entries[i]) }
    }
}
