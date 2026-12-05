package dev.rustmusic.android.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Airplay
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.app
import dev.rustmusic.android.data.NetworkDevice
import dev.rustmusic.android.data.NetworkSettings
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.GroupLabel
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.LocalWide
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmBottomSheet
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch
import retrofit2.HttpException

/** Ce que montre la partie « Sur le réseau » du choix de sortie. */
private sealed interface Devices {
    data object Searching : Devices
    /** Le compte n'est pas administrateur : les appareils de la maison lui sont fermés. */
    data object NotAdmin : Devices
    /** AirPlay et UPnP sont coupés sur le serveur. */
    data class Disabled(val settings: NetworkSettings) : Devices
    data class Found(val list: List<NetworkDevice>) : Devices
    data class Failed(val message: String) : Devices
}

/** L'icône d'un appareil : AirPlay, ou une enceinte (UPnP, Sonos). */
private fun NetworkDevice.icon(): ImageVector = if (isAirplay) Icons.Rounded.Airplay else Icons.Rounded.Speaker

/** « AirPlay · Apple TV », « UPnP · Denon AVR-X2700H ». */
private fun NetworkDevice.detail(): String =
    listOf(if (isAirplay) "AirPlay" else "UPnP", listOf(manufacturer, model).filter { it.isNotBlank() }.joinToString(" "))
        .filter { it.isNotBlank() }.joinToString(" · ")

/**
 * « Écouter sur… » : ce téléphone, ou un appareil du réseau (AirPlay, UPnP/DLNA, Sonos) que le
 * serveur fait jouer. Choisir un appareil y envoie la file et la position en cours.
 */
@Composable
internal fun OutputSheet(onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val player = app.player
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val output by player.output.collectAsStateWithLifecycle()
    val wide = LocalWide.current
    var devices by remember { mutableStateOf<Devices>(Devices.Searching) }
    var search by remember { mutableIntStateOf(0) }
    // L'appareil en cours de connexion (« » : ce téléphone)
    var connecting by remember { mutableStateOf<String?>(null) }
    var problem by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(search) {
        devices = Devices.Searching
        devices = runCatching {
            val settings = player.networkSettings()
            if (!settings.upnp && !settings.airplay) Devices.Disabled(settings)
            else Devices.Found(player.discoverDevices())
        }.getOrElse { e ->
            if (e is HttpException && (e.code() == 403 || e.code() == 401)) Devices.NotAdmin else Devices.Failed(e.readable())
        }
    }

    RmBottomSheet(onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 16.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("Écouter sur", style = MaterialTheme.typography.titleMedium)
                Text(
                    problem ?: "La musique part du serveur vers l'appareil choisi ; ${if (wide) "cette tablette" else "ce téléphone"} devient la télécommande.",
                    color = if (problem != null) Rm.colors.danger else Rm.colors.secondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Grouped {
                OutputRow(
                    icon = if (wide) Icons.Rounded.TabletAndroid else Icons.Rounded.Smartphone,
                    title = if (wide) "Cette tablette" else "Ce téléphone",
                    detail = "Haut-parleur, casque ou Bluetooth",
                    selected = output == null,
                    busy = connecting == "",
                ) {
                    if (output == null) return@OutputRow close()
                    if (connecting != null) return@OutputRow
                    connecting = ""
                    scope.launch {
                        player.switchOutput(null).await()
                        connecting = null
                        close { nav.toast(if (wide) "Lecture sur cette tablette" else "Lecture sur ce téléphone") }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 22.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GroupLabel("SUR LE RÉSEAU", Modifier.weight(1f))
                if (devices is Devices.Found || devices is Devices.Failed) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).clickable(onClickLabel = "Chercher à nouveau", role = Role.Button) { search++ },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.Refresh, "Chercher à nouveau", tint = Rm.colors.secondary, modifier = Modifier.size(20.dp)) }
                }
            }

            when (val d = devices) {
                Devices.Searching -> Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = Rm.colors.accent, strokeWidth = 2.dp)
                    Spacer(Modifier.width(14.dp))
                    Text("Recherche des appareils…", color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
                }
                Devices.NotAdmin -> Note(
                    "Les appareils de la maison sont réservés aux administrateurs du serveur.",
                )
                is Devices.Disabled -> Column {
                    Note("AirPlay et UPnP sont désactivés sur le serveur : il ne cherche pas les appareils du réseau.")
                    var enabling by remember { mutableStateOf(false) }
                    PrimaryButton(
                        "Activer AirPlay et UPnP", Icons.Rounded.SpeakerGroup,
                        {
                            if (!enabling) {
                                enabling = true
                                scope.launch {
                                    runCatching { player.enableNetworkPlayers(d.settings) }
                                        .onSuccess { search++ }
                                        .onFailure { problem = it.readable() }
                                    enabling = false
                                }
                            }
                        },
                        Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
                        busy = enabling,
                    )
                }
                is Devices.Failed -> Note(d.message, danger = true)
                is Devices.Found -> if (d.list.isEmpty()) {
                    Note("Aucun appareil trouvé. Vérifiez qu'il est allumé et sur le même réseau que le serveur.")
                } else Grouped {
                    d.list.forEachIndexed { i, device ->
                        if (i > 0) Separator(start = 56.dp)
                        OutputRow(
                            icon = device.icon(), title = device.name, detail = device.detail(),
                            selected = output?.id == device.id, busy = connecting == device.id,
                        ) {
                            if (output?.id == device.id) return@OutputRow close()
                            // Une seule connexion à la fois
                            if (connecting != null) return@OutputRow
                            connecting = device.id
                            problem = null
                            scope.launch {
                                val error = player.switchOutput(device).await()
                                connecting = null
                                if (error == null) close { nav.toast("Lecture sur ${device.name}") } else problem = error
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Note(text: String, danger: Boolean = false) {
    Text(
        text, color = if (danger) Rm.colors.danger else Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
    )
}

/** Une sortie : icône, nom et détail ; la choisie cochée, celle qui se connecte avec un indicateur. */
@Composable
private fun OutputRow(icon: ImageVector, title: String, detail: String, selected: Boolean, busy: Boolean, onClick: () -> Unit) {
    val c = Rm.colors
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
    ) {
        Icon(icon, null, tint = if (selected) c.accentText else c.secondary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (selected) c.accentText else c.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail.isNotBlank()) Text(detail, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        when {
            busy -> CircularProgressIndicator(Modifier.size(18.dp), color = c.accent, strokeWidth = 2.dp)
            selected -> Icon(Icons.Rounded.Check, "Choisi", tint = c.accentText, modifier = Modifier.size(20.dp))
            else -> Spacer(Modifier.size(20.dp))
        }
    }
}

/**
 * Le choix de sortie, affiché tant qu'il est ouvert : renvoie l'action qui l'ouvre. L'appeler là où
 * l'état doit survivre (le panneau ouvert reste ouvert tant que l'appelant reste composé).
 */
@Composable
internal fun rememberOutputPicker(): () -> Unit {
    var open by remember { mutableStateOf(false) }
    if (open) OutputSheet { open = false }
    return { open = true }
}

/** L'icône du bouton selon la sortie. */
internal fun outputIcon(active: Boolean): ImageVector = if (active) Icons.Rounded.SpeakerGroup else Icons.Rounded.Speaker
