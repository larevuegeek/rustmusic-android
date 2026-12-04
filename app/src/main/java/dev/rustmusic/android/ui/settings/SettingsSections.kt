package dev.rustmusic.android.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.app
import dev.rustmusic.android.data.DeviceSession
import dev.rustmusic.android.data.LibraryStats
import dev.rustmusic.android.data.ScrobbleAccount
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.RmSwitch
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.plural
import dev.rustmusic.android.ui.components.rememberLoad
import dev.rustmusic.android.ui.onboarding.Field
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

// ─── Outils ───

/** « 2026-12-03T15:02:24Z » ou « 2026-12-03 19:19:25 » (UTC) → instant. */
private fun parseServerTime(s: String?): Instant? = s?.let {
    runCatching { Instant.parse(it) }.getOrNull()
        ?: runCatching { LocalDateTime.parse(it.replace(' ', 'T')).toInstant(ZoneOffset.UTC) }.getOrNull()
}

/** « à l'instant », « il y a 12 min », « il y a 3 h », « il y a 4 j ». */
internal fun relativeTime(s: String?): String? {
    val t = parseServerTime(s) ?: return null
    val d = Duration.between(t, Instant.now())
    return when {
        d.toMinutes() < 1 -> "à l'instant"
        d.toMinutes() < 60 -> "il y a ${d.toMinutes()} min"
        d.toHours() < 24 -> "il y a ${d.toHours()} h"
        d.toDays() < 30 -> "il y a ${d.toDays()} j"
        else -> "il y a ${d.toDays() / 30} mois"
    }
}

private fun bytes(n: Long): String = when {
    n >= 1L shl 40 -> "%.1f To".format(n / (1L shl 40).toDouble())
    n >= 1L shl 30 -> "%.0f Go".format(n / (1L shl 30).toDouble())
    else -> "%.0f Mo".format(n / (1L shl 20).toDouble())
}

private fun longDuration(seconds: Double): String {
    val h = (seconds / 3600).toLong()
    return if (h >= 48) "${h / 24} j ${h % 24} h" else "$h h ${((seconds / 60).toLong() % 60)} min"
}

/** Une ligne de réglage : icône d'accent, titre, sous-titre, et ce qu'on met à droite. */
@Composable
private fun SettingRow(
    title: String, subtitle: String?, icon: ImageVector? = null, leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null, trailing: @Composable () -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> leading()
            icon != null -> Icon(icon, null, tint = Rm.colors.accentText, modifier = Modifier.size(22.dp))
        }
        if (leading != null || icon != null) Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) Text(subtitle, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** Action en texte à droite d'une ligne : accent, ou neutre pour défaire. */
@Composable
private fun RowAction(text: String, color: Color = Rm.colors.accentText, onClick: () -> Unit) {
    Text(
        text, color = color, style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

// ─── Ma bibliothèque ───

/** Les chiffres de la bibliothèque active, la place des formats et le dernier scan. */
@Composable
internal fun LibraryStatsCard() {
    val app = app()
    val loaded = rememberLoad("settings-stats") { app.repository.libraryStats() }
    val (stats, scan) = (loaded.state as? Load.Ok)?.value ?: return
    Grouped {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth()) {
                StatCell(stats.totalTracks, "titres", Modifier.weight(1f))
                StatCell(stats.totalAlbums, "albums", Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                StatCell(stats.totalArtists, "artistes", Modifier.weight(1f))
                StatCell(stats.totalGenres, "genres", Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            FormatsBar(stats)
            Spacer(Modifier.height(14.dp))
            Text(
                listOfNotNull(
                    longDuration(stats.totalDurationSec) + " d'écoute",
                    bytes(stats.totalSizeBytes),
                    relativeTime(scan)?.let { "scan $it" },
                ).joinToString(" · "),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun app() = LocalContext.current.app

@Composable
private fun StatCell(value: Long, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(
            plural(value, "", "").trim(), color = Rm.colors.label,
            style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-0.03).em),
        )
        Text(label, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Couleur d'un format : or pour le DSD, vert pour le sans perte, gris pour le compressé. */
private fun formatColor(name: String, gold: Color, lossless: Color): Color = when (name.uppercase()) {
    "DSF", "DFF", "DSD", "ISO" -> gold
    "FLAC", "ALAC", "WAV", "AIFF", "APE", "WV" -> lossless
    else -> Color.White.copy(alpha = 0.35f)
}

/** La part de chaque format, en une barre, et les principaux en légende. */
@Composable
private fun FormatsBar(stats: LibraryStats) {
    val c = Rm.colors
    val total = stats.formats.sumOf { it.count }.takeIf { it > 0 } ?: return
    // Les formats proches gardent leur famille de couleur, mais restent distincts par l'opacité
    val shown = stats.formats.sortedByDescending { it.count }
    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        shown.forEachIndexed { i, f ->
            val share = f.count.toFloat() / total
            if (share >= 0.004f) {
                val base = formatColor(f.name, c.gold, c.lossless)
                Box(Modifier.weight(share).fillMaxHeight().background(base.copy(alpha = base.alpha * (1f - 0.12f * (i % 3)))))
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        shown.take(4).forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(formatColor(f.name, c.gold, c.lossless)))
                Spacer(Modifier.width(5.dp))
                Text(
                    "${f.name} ${(f.count * 100 / total).coerceAtLeast(1)} %", color = c.soft,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.sp), maxLines = 1,
                )
            }
        }
    }
}

// ─── Suivi d'écoute ───

/**
 * ListenBrainz (jeton) et Last.fm (autorisation sur le site) pour le profil actif ; une fois
 * relié, on peut aussi annoncer le morceau en cours. Le serveur envoie les écoutes.
 */
@Composable
internal fun ScrobbleCard() {
    val context = LocalContext.current
    val app = context.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val loaded = rememberLoad("settings-scrobble") { app.repository.scrobbleState() }
    val state = (loaded.state as? Load.Ok)?.value
    var tokenDialog by remember { mutableStateOf(false) }
    var lastfmWaiting by remember { mutableStateOf(false) }
    var unlink by remember { mutableStateOf<String?>(null) }

    Grouped {
        val lb = state?.listenbrainz
        ServiceRow(
            "ListenBrainz", "LB", Color(0xFFEB743B), lb,
            notLinked = "Non relié · jeton de votre compte ListenBrainz",
            onLink = { tokenDialog = true }, onUnlink = { unlink = "ListenBrainz" },
        ) { on -> scope.launch { runCatching { app.repository.listenbrainzNowPlaying(on) }.onFailure { nav.toast(it.readable()) }; loaded.reload() } }
        Separator(start = 64.dp)
        val fm = state?.lastfm
        ServiceRow(
            "Last.fm", "fm", Color(0xFFD51007), fm,
            notLinked = if (state?.lastfmBuiltinKey == true) "Non relié · autorisation sur le site de Last.fm" else "Clé d'API Last.fm à poser depuis l'interface web",
            onLink = if (state?.lastfmBuiltinKey == true) ({
                scope.launch {
                    runCatching { app.repository.lastfmBegin() }
                        .onSuccess { url ->
                            lastfmWaiting = true
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        }
                        .onFailure { nav.toast(it.readable()) }
                }
            }) else null,
            onUnlink = { unlink = "Last.fm" },
        ) { on -> scope.launch { runCatching { app.repository.lastfmNowPlaying(on) }.onFailure { nav.toast(it.readable()) }; loaded.reload() } }
    }
    Text(
        "Une écoute compte à la moitié du morceau ou après 4 minutes ; le serveur l'envoie aux services reliés.",
        color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
    )

    if (tokenDialog) {
        var token by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        RmDialog(
            "Relier ListenBrainz", onDismiss = { tokenDialog = false }, confirm = "Relier", busy = busy, confirmEnabled = token.isNotBlank(),
            onConfirm = {
                busy = true
                scope.launch {
                    runCatching { app.repository.listenbrainzConnect(token) }
                        .onSuccess { tokenDialog = false; loaded.reload(); nav.toast("ListenBrainz relié") }
                        .onFailure { error = it.readable() }
                    busy = false
                }
            },
        ) {
            Text(
                "Collez le jeton de votre compte : listenbrainz.org, menu de votre profil, « Settings ».",
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            Field(token, { token = it; error = null }, "Jeton utilisateur", keyboard = KeyboardOptions(keyboardType = KeyboardType.Ascii))
            error?.let { Text(it, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall) }
        }
    }

    if (lastfmWaiting) {
        // On redemande au serveur tant que l'autorisation n'est pas donnée sur le site
        LaunchedEffect(Unit) {
            repeat(90) {
                delay(2000)
                val name = runCatching { app.repository.lastfmFinish() }.getOrNull()
                if (name != null) { lastfmWaiting = false; loaded.reload(); nav.toast("Last.fm relié : $name"); return@LaunchedEffect }
            }
            lastfmWaiting = false
        }
        RmDialog(
            "Autoriser sur Last.fm",
            onDismiss = { lastfmWaiting = false; scope.launch { app.repository.lastfmCancel() } },
        ) {
            Text(
                "Autorisez RustMusic sur la page Last.fm qui vient de s'ouvrir, puis revenez ici : la liaison se fait toute seule.",
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    unlink?.let { service ->
        RmDialog(
            "Délier $service ?", onDismiss = { unlink = null }, confirm = "Délier", danger = true,
            onConfirm = {
                unlink = null
                scope.launch {
                    runCatching { if (service == "Last.fm") app.repository.lastfmDisconnect() else app.repository.listenbrainzDisconnect() }
                        .onFailure { nav.toast(it.readable()) }
                    loaded.reload()
                }
            },
        ) {
            Text("Vos prochaines écoutes ne lui seront plus envoyées.", color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ServiceRow(
    name: String, badge: String, color: Color, account: ScrobbleAccount?, notLinked: String,
    onLink: (() -> Unit)?, onUnlink: () -> Unit, onNowPlaying: (Boolean) -> Unit,
) {
    val leading: @Composable () -> Unit = {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(color), contentAlignment = Alignment.Center) {
            Text(badge, color = Color.White, style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp))
        }
    }
    if (account == null) {
        SettingRow(name, notLinked, leading = leading, onClick = onLink) { if (onLink != null) RowAction("Relier", onClick = onLink) }
    } else {
        SettingRow(
            name,
            listOfNotNull("Relié · ${account.userName}", account.pending.takeIf { it > 0 }?.let { "$it en attente" }).joinToString(" · "),
            leading = leading,
        ) { RowAction("Délier", Rm.colors.secondary, onUnlink) }
        Row(Modifier.fillMaxWidth().padding(start = 64.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Annoncer le morceau en cours", color = Rm.colors.soft, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            RmSwitch(account.nowPlaying, onNowPlaying)
        }
    }
}

// ─── Sécurité ───

/** Appareils connectés (révocables), mot de passe, double authentification. */
@Composable
internal fun SecurityCard() {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val sessions = rememberLoad("settings-sessions") { app.repository.sessions().sortedWith(compareByDescending<DeviceSession> { it.current }.thenByDescending { it.lastUsedAt ?: "" }) }
    val twoFactor = rememberLoad("settings-2fa") { app.repository.twoFactor() }
    var open by remember { mutableStateOf(false) }
    var revoke by remember { mutableStateOf<DeviceSession?>(null) }
    var password by remember { mutableStateOf(false) }
    val list = (sessions.state as? Load.Ok)?.value.orEmpty()
    val turn by animateFloatAsState(if (open) 180f else 0f, label = "devicesChevron")

    Grouped {
        SettingRow(
            "Appareils connectés",
            if (list.isEmpty()) null else plural(list.size.toLong(), "appareil", "appareils"),
            icon = Icons.Rounded.Devices, onClick = { open = !open },
        ) { Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.rotate(turn)) }
        AnimatedVisibility(open) {
            Column {
                list.forEach { s -> DeviceRow(s) { revoke = s } }
            }
        }
        Separator(start = 52.dp)
        SettingRow("Mot de passe", "Celui de votre compte RustMusic", icon = Icons.Rounded.Lock, onClick = { password = true }) {
            RowAction("Modifier") { password = true }
        }
        Separator(start = 52.dp)
        val tf = (twoFactor.state as? Load.Ok)?.value
        SettingRow(
            "Double authentification",
            when {
                tf == null -> null
                tf.enabled -> "Activée · " + plural(tf.recoveryCodesLeft.toLong(), "code de secours", "codes de secours")
                else -> "Désactivée · à activer depuis l'interface web"
            },
            icon = Icons.Rounded.Shield,
        ) {
            if (tf != null) Text(
                if (tf.enabled) "ACTIVÉE" else "DÉSACTIVÉE", maxLines = 1,
                style = MonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em),
                color = if (tf.enabled) Rm.colors.lossless else Rm.colors.secondary,
                modifier = Modifier.clip(RoundedCornerShape(5.dp))
                    .background(if (tf.enabled) Rm.colors.losslessBg else Rm.colors.label.copy(alpha = 0.07f))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }

    revoke?.let { s ->
        RmDialog(
            "Retirer cet appareil ?", onDismiss = { revoke = null }, confirm = "Retirer", danger = true,
            onConfirm = {
                revoke = null
                scope.launch {
                    runCatching { app.repository.revokeSession(s.id) }.onSuccess { nav.toast("Appareil retiré") }.onFailure { nav.toast(it.readable()) }
                    sessions.reload()
                }
            },
        ) {
            Text("« ${s.label()} » devra se reconnecter pour accéder à votre musique.", color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (password) PasswordDialog(onDismiss = { password = false }) { current, next ->
        app.repository.changePassword(current, next)
        password = false
        nav.toast("Mot de passe modifié")
    }
}

private fun DeviceSession.label(): String =
    clientName?.takeIf { it.isNotBlank() } ?: listOfNotNull(browser, os).joinToString(" · ").ifEmpty { "Appareil" }

@Composable
private fun DeviceRow(s: DeviceSession, onRevoke: () -> Unit) {
    val c = Rm.colors
    val icon = when {
        s.deviceType == "mobile" || s.clientType == "mobile" -> Icons.Rounded.PhoneAndroid
        s.clientType == "desktop" -> Icons.Rounded.Computer
        else -> Icons.Rounded.Language
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 52.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (s.current) c.accentText else c.secondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(s.label(), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (s.current) "Cet appareil" else relativeTime(s.lastUsedAt)?.let { "Actif $it" } ?: "",
                color = if (s.current) c.accentText else c.secondary, style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!s.current) RowAction("Retirer", c.danger, onRevoke)
    }
}

/** Changer le mot de passe : l'actuel, le nouveau deux fois ; l'erreur du serveur s'affiche dessous. */
@Composable
private fun PasswordDialog(onDismiss: () -> Unit, onSave: suspend (String, String) -> Unit) {
    val scope = rememberCoroutineScope()
    var current by remember { mutableStateOf("") }
    var next by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val mismatch = again.isNotEmpty() && again != next
    RmDialog(
        "Changer le mot de passe", onDismiss = onDismiss, confirm = "Enregistrer", busy = busy,
        confirmEnabled = current.isNotEmpty() && next.isNotEmpty() && next == again,
        onConfirm = {
            busy = true
            scope.launch {
                runCatching { onSave(current, next) }.onFailure { error = it.readable() }
                busy = false
            }
        },
    ) {
        Field(current, { current = it; error = null }, "Mot de passe actuel", password = true)
        Field(next, { next = it; error = null }, "Nouveau mot de passe", password = true)
        Field(again, { again = it; error = null }, "Confirmation", password = true)
        val message = error ?: if (mismatch) "Les deux mots de passe ne sont pas identiques." else null
        message?.let { Text(it, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall) }
    }
}
