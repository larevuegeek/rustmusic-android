package dev.rustmusic.android.ui.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.DiscoveredServer
import dev.rustmusic.android.data.discoverServers
import dev.rustmusic.android.ui.components.Field
import dev.rustmusic.android.ui.components.GroupLabel
import dev.rustmusic.android.ui.components.RustMusicIcon
import dev.rustmusic.android.ui.components.RustMusicWordmark
import dev.rustmusic.android.ui.components.TextAction
import dev.rustmusic.android.ui.theme.Gold
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm

/** Premier écran : la marque, les serveurs trouvés sur le réseau, ou une adresse à saisir. */
@Composable
internal fun ServerStep(state: OnboardingState, vm: OnboardingViewModel) {
    val context = LocalContext.current
    var address by remember { mutableStateOf(context.app.store.current.serverUrl ?: "") }
    val servers by remember { discoverServers(context) }.collectAsStateWithLifecycle(initialValue = emptyList<DiscoveredServer>())
    val c = Rm.colors

    // Marque : icône officielle, logotype, promesse
    RustMusicIcon(96.dp, Modifier.rise(0).shadow(28.dp, RoundedCornerShape(21.dp), ambientColor = Color.Black, spotColor = Color.Black))
    Spacer(Modifier.height(24.dp))
    RustMusicWordmark(Modifier.rise(1), fontSize = 38.sp)
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.onboard_tagline),
        color = c.soft, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
        modifier = Modifier.rise(2),
    )
    Spacer(Modifier.height(10.dp))
    // Ce que RustMusic est, en une ligne discrète
    Row(Modifier.rise(2), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Code, null, tint = c.accent, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text(stringResource(R.string.onboard_open_source), color = c.secondary, style = MaterialTheme.typography.bodySmall)
        Box(Modifier.padding(horizontal = 10.dp).size(3.dp).clip(CircleShape).background(c.tertiary))
        Icon(Icons.Rounded.FavoriteBorder, null, tint = c.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(stringResource(R.string.onboard_free), color = c.secondary, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(18.dp))
    // Les qualités audio que l'application sait lire (le reste est converti en FLAC par le serveur)
    Row(Modifier.rise(2), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("HI-RES", "DSD", "SACD", "FLAC", "ALAC", "WAV").forEach { GoldPill(it) }
    }
    Spacer(Modifier.height(32.dp))

    PremiumCard(Modifier.rise(3)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Wifi, null, tint = c.heading, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
            GroupLabel(stringResource(R.string.onboard_on_this_network), Modifier.weight(1f))
            if (servers.isEmpty()) {
                CircularProgressIndicator(Modifier.size(12.dp), color = c.secondary, strokeWidth = 1.5.dp)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.onboard_searching), color = c.secondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Column(Modifier.fillMaxWidth().glassInset(RoundedCornerShape(16.dp))) {
            if (servers.isEmpty()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassTile(38.dp, 11.dp) {
                        Icon(Icons.Rounded.WifiFind, null, tint = c.soft, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.onboard_no_server_found), style = MaterialTheme.typography.bodyMedium, color = c.soft)
                        Text(stringResource(R.string.onboard_no_server_hint), style = MaterialTheme.typography.bodySmall, color = c.tertiary)
                    }
                }
            }
            servers.forEachIndexed { i, s ->
                if (i > 0) Box(Modifier.padding(start = 64.dp).fillMaxWidth().height(1.dp).background(c.separator))
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !state.busy) { vm.connect(s.url) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ServerTile(38.dp, 11.dp, 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                        Text(s.url.removePrefix("http://"), color = c.secondary, style = MonoStyle.copy(fontSize = 12.sp))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.tertiary)
                }
            }
        }

        OrDivider()

        Field(
            address, { address = it }, stringResource(R.string.onboard_server_address),
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false),
            actions = KeyboardActions(onGo = { if (address.isNotBlank()) vm.connect(address) }),
            leading = Icons.Rounded.Link,
            onGlass = true,
        )
        Text(stringResource(R.string.onboard_server_address_example), color = c.tertiary,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp))
        ErrorText(state.error)
        StepButton(stringResource(R.string.onboard_continue), state.busy, enabled = address.isNotBlank(), trailing = Icons.AutoMirrored.Rounded.ArrowForward) { vm.connect(address) }
    }

    Spacer(Modifier.height(18.dp))
    AltButtons(
        onScan = { vm.go(Step.Scan(Step.Server)) },
        onPair = { vm.go(Step.Pair(null, null)) },
        Modifier.rise(4),
    )
    Spacer(Modifier.height(14.dp))
    InfoNote(stringResource(R.string.onboard_server_note), Modifier.rise(4))

    // Pas encore de serveur : une bibliothèque de démonstration, sans compte ni réseau
    Spacer(Modifier.height(22.dp))
    Column(Modifier.fillMaxWidth().rise(5), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(stringResource(R.string.onboard_demo_hint), color = c.secondary, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        dev.rustmusic.android.ui.components.GhostButton(
            stringResource(R.string.onboard_demo), Icons.Rounded.PlayCircle, { vm.startDemo() }, Modifier.fillMaxWidth(),
        )
    }
}

/** Le serveur visé, rappelé en haut de la carte ; [onChange] ajoute « Changer ». */
@Composable
internal fun ServerChip(name: String?, url: String, onChange: (() -> Unit)? = null) {
    val c = Rm.colors
    Row(
        Modifier.fillMaxWidth().glassInset(RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ServerTile(34.dp, 10.dp, 18.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name ?: stringResource(R.string.onboard_your_server), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(url.substringAfter("://"), color = c.secondary, style = MonoStyle.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onChange != null) {
            TextAction(
                stringResource(R.string.onboard_change), style = MaterialTheme.typography.labelMedium, shape = CircleShape,
                padding = PaddingValues(horizontal = 10.dp, vertical = 6.dp), onClick = onChange,
            )
        }
    }
}

/** Pastille d'un serveur : icône de serveur d'accent sur fond d'accent doux. */
@Composable
private fun ServerTile(size: Dp, radius: Dp, icon: Dp) {
    val c = Rm.colors
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(c.accentSoft), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Dns, null, tint = c.accentText, modifier = Modifier.size(icon))
    }
}

@Composable
private fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(Rm.colors.separator))
        Text(stringResource(R.string.onboard_or), color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 12.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Rm.colors.separator))
    }
}

/** Pilule d'un format audio, en aplat : or sur fond or très atténué, sans bordure ni dégradé. */
@Composable
private fun GoldPill(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.12.em),
        color = Gold,
        maxLines = 1,
        modifier = Modifier.goldPill().padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
