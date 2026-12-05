package dev.rustmusic.android.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.BuildConfig
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.RefreshRequest
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.LocalProfil
import dev.rustmusic.android.ui.components.DetailScaffold
import dev.rustmusic.android.ui.components.GroupHeader
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.IconRow
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.LocalBottomInset
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.ProfileDisc
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.TopBarSpace
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

/** Les rubriques des réglages : une seule page sur téléphone, une barre latérale sur grand écran. */
private enum class SettingsPane(@StringRes val labelRes: Int, val icon: ImageVector) {
    Profile(R.string.settings_pane_profile, Icons.Rounded.Person),
    Appearance(R.string.settings_pane_appearance, Icons.Rounded.Palette),
    Quality(R.string.settings_pane_quality, Icons.Rounded.GraphicEq),
    Volume(R.string.settings_pane_volume, Icons.AutoMirrored.Rounded.VolumeUp),
    Storage(R.string.settings_pane_storage, Icons.Rounded.SdStorage),
    Scrobble(R.string.settings_pane_scrobble, Icons.Rounded.History),
    Library(R.string.settings_pane_library, Icons.Rounded.LibraryMusic),
    Security(R.string.settings_pane_security, Icons.Rounded.Lock),
    Server(R.string.settings_pane_server, Icons.Rounded.Dns),
}

@Composable
fun SettingsScreen() {
    val app = LocalContext.current.app
    val session by app.store.state.collectAsStateWithLifecycle()
    val profil = LocalProfil.current
    val me = rememberLoad("me") { app.repository.me() }
    var confirmLogout by remember { mutableStateOf(false) }

    // Le contenu de chaque rubrique, sans son titre
    val paneItems: LazyListScope.(SettingsPane) -> Unit = { pane ->
        when (pane) {
            SettingsPane.Profile -> {
                // Profil d'écoute : tous les profils en rangée, l'actif cerclé d'accent
                val profils = (me.state as? Load.Ok)?.value?.profils.orEmpty().ifEmpty { listOfNotNull(profil) }
                item { ProfilesRow(profils, session.profilId) }
                (me.state as? Load.Ok)?.value?.user?.let { user ->
                    item {
                        Text(
                            stringResource(R.string.settings_account, user.displayName ?: user.username), color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 20.dp, top = 8.dp),
                        )
                    }
                }
            }
            SettingsPane.Appearance -> item { AppearanceCard(session) }
            SettingsPane.Quality -> {
                item { QualityCard(session) }
                item {
                    SettingsNote(stringResource(R.string.settings_quality_note))
                }
            }
            SettingsPane.Volume -> {
                item { VolumeCard(session) }
                item {
                    SettingsNote(stringResource(R.string.settings_volume_note))
                }
            }
            SettingsPane.Storage -> item { StorageCard() }
            SettingsPane.Scrobble -> item { ScrobbleCard() }
            SettingsPane.Library -> item { LibraryStatsCard() }
            SettingsPane.Security -> item { SecurityCard() }
            SettingsPane.Server -> item { ServerCard(session, me.state) }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 760.dp) {
            SettingsSidebarLayout(
                profilName = profil?.name, account = (me.state as? Load.Ok)?.value?.user?.let { it.displayName ?: it.username },
                profilDisc = { size -> profil?.let { ProfileDisc(it, size, true) } },
                onLogout = { confirmLogout = true },
                paneItems = paneItems,
            )
        } else {
            DetailScaffold(stringResource(R.string.settings_title)) {
                item { TopBarSpace() }
                item { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 20.dp, bottom = 4.dp)) }
                SettingsPane.entries.forEach { pane ->
                    item { GroupHeader(stringResource(pane.labelRes)) }
                    paneItems(pane)
                }
                item { Spacer(Modifier.height(20.dp)) }
                item {
                    Grouped {
                        MenuRow(stringResource(R.string.settings_logout), Icons.AutoMirrored.Rounded.Logout, tint = Rm.colors.danger) { confirmLogout = true }
                    }
                }
                item {
                    Text(
                        stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        color = Rm.colors.tertiary, style = MonoStyle.copy(fontSize = 11.sp),
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp), textAlign = TextAlign.Center,
                    )
                    PrivacyLink(Modifier.fillMaxWidth().padding(top = 4.dp), TextAlign.Center)
                }
            }
        }
    }

    if (confirmLogout) {
        RmDialog(
            stringResource(R.string.settings_logout_title), onDismiss = { confirmLogout = false }, confirm = stringResource(R.string.settings_logout), danger = true,
            onConfirm = {
                confirmLogout = false
                val refresh = app.store.current.refreshToken
                // D'abord sur l'appareil, tout de suite ; puis le serveur, au mieux et hors de
                // l'écran : un serveur lent ou injoignable ne doit pas empêcher de se déconnecter
                app.scope.launch {
                    app.player.stop()
                    app.repository.clearCaches()
                    app.store.signOut()
                    if (refresh != null) catching { app.client.api.logout(RefreshRequest(refresh)) }
                }
            },
        ) {
            Text(stringResource(R.string.settings_logout_text), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Les réglages des grands écrans, comme sur une tablette : à gauche le profil et la liste des
 * rubriques, à droite la rubrique choisie dans une colonne lisible.
 */
@Composable
private fun SettingsSidebarLayout(
    profilName: String?,
    account: String?,
    profilDisc: @Composable (Dp) -> Unit,
    onLogout: () -> Unit,
    paneItems: LazyListScope.(SettingsPane) -> Unit,
) {
    val c = Rm.colors
    val nav = LocalNavigator.current
    val bottom = LocalBottomInset.current
    var pane by rememberSaveable { mutableStateOf(SettingsPane.Appearance) }
    Row(Modifier.fillMaxSize().background(c.background)) {
        Column(
            Modifier.width(300.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                .statusBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = bottom + 16.dp),
        ) {
            Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = nav::back) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, stringResource(R.string.settings_back), tint = c.label, modifier = Modifier.size(20.dp).padding(start = 5.dp))
                }
            }
            Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displaySmall, modifier = Modifier.padding(start = 12.dp, bottom = 18.dp))
            // Le profil actif en tête, comme le compte en haut des réglages d'une tablette
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(if (pane == SettingsPane.Profile) c.label.copy(alpha = 0.08f) else Color.Transparent)
                    .clickable(onClickLabel = stringResource(R.string.settings_profiles_label)) { pane = SettingsPane.Profile }
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { profilDisc(52.dp) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(profilName ?: stringResource(R.string.settings_profile_fallback), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (account != null) Text(stringResource(R.string.settings_account, account), color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.tertiary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(14.dp))
            SettingsPane.entries.drop(1).forEach { p ->
                SidebarRow(stringResource(p.labelRes), p.icon, selected = p == pane) { pane = p }
            }
            Spacer(Modifier.height(14.dp))
            // Les règles de confidentialité (exigées par les stores) : une rubrique comme les autres, qui
            // ouvre la page du site dans la langue de l'app
            val uri = LocalUriHandler.current
            val privacyUrl = stringResource(R.string.settings_privacy_url)
            SidebarRow(stringResource(R.string.settings_privacy_policy), Icons.Rounded.PrivacyTip, selected = false) {
                runCatching { uri.openUri(privacyUrl) }
            }
            SidebarRow(stringResource(R.string.settings_logout), Icons.AutoMirrored.Rounded.Logout, selected = false, tint = c.danger, onClick = onLogout)
            Text(
                stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                color = c.tertiary, style = MonoStyle.copy(fontSize = 11.sp),
                modifier = Modifier.padding(start = 14.dp, top = 18.dp),
            )
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(c.separator))
        // La rubrique, centrée dans une colonne de 680 dp au plus ; chacune garde sa position de défilement
        AnimatedContent(
            pane, label = "pane", modifier = Modifier.weight(1f).fillMaxHeight(),
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
        ) { shown ->
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val side = ((maxWidth - 680.dp) / 2).coerceAtLeast(0.dp)
                LazyColumn(
                    contentPadding = PaddingValues(start = side, end = side, bottom = bottom + 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item { TopBarSpace() }
                    item {
                        Text(
                            stringResource(shown.labelRes), style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            modifier = Modifier.padding(start = 24.dp, top = 6.dp, bottom = 18.dp),
                        )
                    }
                    paneItems(shown)
                }
            }
        }
    }
}

/** Une rubrique de la barre latérale : icône et nom, la choisie sur un fond de verre. */
@Composable
private fun SidebarRow(label: String, icon: ImageVector, selected: Boolean, tint: Color? = null, onClick: () -> Unit) {
    val c = Rm.colors
    IconRow(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(12.dp))
            .background(if (selected) c.label.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        leading = { Icon(icon, null, tint = tint ?: if (selected) c.accentText else c.secondary, modifier = Modifier.size(21.dp)) },
    ) {
        Text(
            label, color = tint ?: if (selected) c.label else c.label.copy(alpha = 0.82f),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PrivacyLink(modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    val uri = LocalUriHandler.current
    // Les règles de confidentialité des apps (exigées par les stores), dans la langue de l'app
    val url = stringResource(R.string.settings_privacy_url)
    Text(
        stringResource(R.string.settings_privacy_policy),
        color = Rm.colors.secondary, textAlign = textAlign,
        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
        modifier = modifier.clickable(role = Role.Button) { runCatching { uri.openUri(url) } }.padding(vertical = 6.dp),
    )
}
