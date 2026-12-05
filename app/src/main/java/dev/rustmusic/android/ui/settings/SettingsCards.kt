package dev.rustmusic.android.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.MeResponse
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.data.Reach
import dev.rustmusic.android.data.Session
import dev.rustmusic.android.data.StreamQuality
import dev.rustmusic.android.playback.Normalization
import dev.rustmusic.android.plural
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
                Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled = !active, onClickLabel = stringResource(R.string.settings_switch_profile)) {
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
                Text(stringResource(R.string.settings_accent), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(
                    AccentPresets.firstOrNull { it.second.toHex() == accent.toHex() }?.first ?: stringResource(R.string.settings_accent_custom),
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
            SettingRow(stringResource(R.string.settings_theme), null, onClick = { themeMenu = true }, verticalPadding = 16.dp) {
                Text(stringResource(themeMode.labelRes), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.size(18.dp))
            }
            ChoiceMenu(
                themeMenu, stringResource(R.string.settings_theme), ThemeMode.entries.map { stringResource(it.labelRes) }, themeMode.ordinal,
                onDismiss = { themeMenu = false }, offsetY = 52.dp,
            ) { i ->
                themeMenu = false
                scope.launch { app.store.update { it.copy(themeMode = i) } }
            }
        }
        // Langue de l'app : choisie dans les réglages Android (langue par app, Android 13+),
        // sinon celle du téléphone
        Separator(start = 16.dp)
        val context = LocalContext.current
        val language = remember(Locale.getDefault()) {
            Locale.getDefault().let { it.getDisplayLanguage(it).replaceFirstChar { c -> c.titlecase(it) } }
        }
        SettingRow(
            stringResource(R.string.settings_language),
            stringResource(if (Build.VERSION.SDK_INT >= 33) R.string.settings_language_app else R.string.settings_language_phone),
            onClick = { openLanguageSettings(context) }, verticalPadding = 16.dp,
        ) {
            Text(language, color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
        }
        // Onglets du bas : leur choix et leur ordre, sur un écran à part
        Separator(start = 16.dp)
        SettingRow(
            stringResource(R.string.settings_bottom_tabs), tabsOf(session.bottomTabs).map { stringResource(it.labelRes) }.joinToString(" · "),
            onClick = { nav.open(TabsRoute) }, verticalPadding = 16.dp, subtitleLines = 1,
        ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
        }
        // Raccourcis masqués de l'accueil (par appui long), pour ce profil
        val prefix = "${session.profilId ?: 0L}|"
        val hidden = session.hiddenShortcuts.count { it.startsWith(prefix) }
        Separator(start = 16.dp)
        SettingRow(
            stringResource(R.string.settings_home_shortcuts),
            if (hidden == 0) stringResource(R.string.settings_home_shortcuts_hint) else plural(R.plurals.settings_hidden_shortcuts, hidden),
            verticalPadding = 16.dp, subtitleLines = Int.MAX_VALUE,
        ) {
            if (hidden > 0) {
                TextAction(stringResource(R.string.settings_show_all)) {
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
        QualityRow(stringResource(R.string.settings_quality_wifi), Icons.Rounded.Wifi, session.wifiQuality, picker == true, { picker = true }, { picker = null }) { q ->
            scope.launch { app.store.update { it.copy(wifiQuality = q) } }
        }
        Separator(start = 52.dp)
        QualityRow(stringResource(R.string.settings_quality_cellular), Icons.Rounded.SignalCellularAlt, session.cellularQuality, picker == false, { picker = false }, { picker = null }) { q ->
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
        SettingRow(title, stringResource(quality.labelRes), icon = icon, onClick = onOpen, subtitleLines = Int.MAX_VALUE) {
            FlatTag(
                if (lossless) stringResource(R.string.settings_tag_lossless) else "AAC ${quality.bitrate}",
                if (lossless) c.lossless else c.secondary,
                if (lossless) c.losslessBg else c.label.copy(alpha = 0.07f),
            )
        }
        ChoiceMenu(
            open, stringResource(R.string.settings_quality_menu_title, title), StreamQuality.entries.map { stringResource(it.labelRes) }, quality.ordinal,
            onDismiss = onDismiss, subtitles = StreamQuality.entries.map { stringResource(it.detailRes) }, width = 300.dp, offsetY = 60.dp,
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
                stringResource(R.string.settings_normalize_volume), stringResource(session.normalization.labelRes), icon = Icons.AutoMirrored.Rounded.VolumeUp,
                onClick = { picker = true }, subtitleLines = Int.MAX_VALUE,
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
            }
            ChoiceMenu(
                picker, stringResource(R.string.settings_normalize_volume), Normalization.entries.map { stringResource(it.labelRes) }, session.normalization.ordinal,
                onDismiss = { picker = false }, subtitles = Normalization.entries.map { stringResource(it.detailRes) }, width = 300.dp, offsetY = 60.dp,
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
                    if (online) stringResource(R.string.settings_server_online) else if (reach != Reach.Online || me is Load.Failed) stringResource(R.string.settings_server_offline) else "…",
                    color = if (online) Rm.colors.accentText else Rm.colors.secondary, style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

/**
 * La langue de l'app se choisit dans les réglages Android : la page de l'app (Android 13+), qui
 * propose les langues de res/xml/locales_config.xml ; avant, la langue du téléphone.
 */
private fun openLanguageSettings(context: Context) {
    val app = Intent(Settings.ACTION_APP_LOCALE_SETTINGS, Uri.fromParts("package", context.packageName, null))
    try {
        context.startActivity(if (Build.VERSION.SDK_INT >= 33) app else Intent(Settings.ACTION_LOCALE_SETTINGS))
    } catch (_: ActivityNotFoundException) {
        runCatching { context.startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS)) }
    }
}
