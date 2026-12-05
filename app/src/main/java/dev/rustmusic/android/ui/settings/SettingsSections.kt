package dev.rustmusic.android.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.History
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.DeviceSession
import dev.rustmusic.android.data.LibraryStats
import dev.rustmusic.android.data.ScrobbleAccount
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Field
import dev.rustmusic.android.ui.components.FlatTag
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.Load
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.RmSwitch
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.SizeStyle
import dev.rustmusic.android.ui.components.TextAction
import dev.rustmusic.android.ui.components.formatBytes
import dev.rustmusic.android.ui.components.formatCount
import dev.rustmusic.android.ui.components.formatLongDuration
import dev.rustmusic.android.ui.components.rememberLoad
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
@Composable
private fun relativeTime(s: String?): String? {
    val t = parseServerTime(s) ?: return null
    val d = Duration.between(t, Instant.now())
    return when {
        d.toMinutes() < 1 -> stringResource(R.string.settings_relative_now)
        d.toMinutes() < 60 -> stringResource(R.string.settings_relative_minutes, d.toMinutes())
        d.toHours() < 24 -> stringResource(R.string.settings_relative_hours, d.toHours())
        d.toDays() < 30 -> stringResource(R.string.settings_relative_days, d.toDays())
        else -> plural(R.plurals.settings_relative_months, d.toDays() / 30)
    }
}

// ─── Ma bibliothèque ───

/** Les chiffres de la bibliothèque active, la place des formats et le dernier scan. */
@Composable
internal fun LibraryStatsCard() {
    val app = LocalContext.current.app
    val loaded = rememberLoad("settings-stats") { app.repository.libraryStats() }
    (loaded.state as? Load.Failed)?.let { failed ->
        // Sans quoi la rubrique resterait vide, sans moyen de relancer
        Grouped {
            SettingRow(stringResource(R.string.settings_stats_unavailable), failed.message) { TextAction(stringResource(R.string.settings_retry)) { loaded.reload() } }
        }
        return
    }
    val (stats, scan) = (loaded.state as? Load.Ok)?.value ?: return
    Grouped {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth()) {
                StatCell(stats.totalTracks, stringResource(R.string.settings_stat_tracks), Modifier.weight(1f))
                StatCell(stats.totalAlbums, stringResource(R.string.settings_stat_albums), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth()) {
                StatCell(stats.totalArtists, stringResource(R.string.settings_stat_artists), Modifier.weight(1f))
                StatCell(stats.totalGenres, stringResource(R.string.settings_stat_genres), Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            FormatsBar(stats)
            Spacer(Modifier.height(14.dp))
            val scanned = relativeTime(scan)?.let { stringResource(R.string.settings_stats_scanned, it) }
            Text(
                listOfNotNull(
                    stringResource(R.string.settings_stats_listening_time, formatLongDuration(stats.totalDurationSec, days = true)),
                    formatBytes(stats.totalSizeBytes, SizeStyle.Library),
                    scanned,
                ).joinToString(" · "),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun StatCell(value: Long, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(
            formatCount(value), color = Rm.colors.label,
            style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, letterSpacing = (-0.03).em),
        )
        Text(label, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall)
    }
}

/** Couleur d'un format : or pour le DSD, vert pour le sans perte, gris pour le compressé. */
private fun formatColor(name: String, gold: Color, lossless: Color, lossy: Color): Color = when (name.uppercase()) {
    "DSF", "DFF", "DSD", "ISO" -> gold
    "FLAC", "ALAC", "WAV", "AIFF", "APE", "WV" -> lossless
    else -> lossy
}

/** La part de chaque format, en une barre, et les principaux en légende. */
@Composable
private fun FormatsBar(stats: LibraryStats) {
    val c = Rm.colors
    val total = stats.formats.sumOf { it.count }.takeIf { it > 0 } ?: return
    // Les formats proches gardent leur famille de couleur, mais restent distincts par l'opacité
    val shown = stats.formats.sortedByDescending { it.count }
    // Le compressé : voile de l'encre du thème (un voile blanc disparaîtrait en clair)
    val lossy = (if (c.isDark) Color.White else c.label).copy(alpha = 0.35f)
    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        shown.forEachIndexed { i, f ->
            val share = f.count.toFloat() / total
            if (share >= 0.004f) {
                val base = formatColor(f.name, c.gold, c.lossless, lossy)
                Box(Modifier.weight(share).fillMaxHeight().background(base.copy(alpha = base.alpha * (1f - 0.12f * (i % 3)))))
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        shown.take(4).forEach { f ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(formatColor(f.name, c.gold, c.lossless, lossy)))
                Spacer(Modifier.width(5.dp))
                Text(
                    stringResource(R.string.settings_format_share, f.name, (f.count * 100 / total).coerceAtLeast(1)), color = c.soft,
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

    // Échec du chargement : le dire et proposer de relancer, plutôt que « Non relié » et « Relier »
    val failed = loaded.state as? Load.Failed
    if (failed != null) Grouped {
        SettingRow(stringResource(R.string.settings_scrobble_unavailable), failed.message, icon = Icons.Rounded.History) {
            TextAction(stringResource(R.string.settings_retry)) { loaded.reload() }
        }
    } else Grouped {
        // Pendant le chargement, rien n'est encore dit de la liaison ni proposé
        val known = state != null
        val lb = state?.listenbrainz
        ServiceRow(
            "ListenBrainz", "LB", Color(0xFFEB743B), lb,
            notLinked = if (known) stringResource(R.string.settings_scrobble_lb_not_linked) else "…",
            onLink = if (known) ({ tokenDialog = true }) else null, onUnlink = { unlink = "ListenBrainz" },
        ) { on -> scope.launch { runCatching { app.repository.listenbrainzNowPlaying(on) }.onFailure { nav.toast(it.readable()) }; loaded.reload() } }
        Separator(start = 64.dp)
        val fm = state?.lastfm
        ServiceRow(
            "Last.fm", "fm", Color(0xFFD51007), fm,
            notLinked = when {
                !known -> "…"
                state?.lastfmBuiltinKey == true -> stringResource(R.string.settings_scrobble_lastfm_not_linked)
                else -> stringResource(R.string.settings_scrobble_lastfm_no_key)
            },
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
    SettingsNote(stringResource(R.string.settings_scrobble_note))

    if (tokenDialog) {
        var token by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }
        RmDialog(
            stringResource(R.string.settings_scrobble_lb_link_title), onDismiss = { tokenDialog = false }, confirm = stringResource(R.string.settings_link), busy = busy, confirmEnabled = token.isNotBlank(),
            onConfirm = {
                busy = true
                scope.launch {
                    runCatching { app.repository.listenbrainzConnect(token) }
                        .onSuccess { tokenDialog = false; loaded.reload(); nav.toast(str(R.string.settings_scrobble_lb_linked)) }
                        .onFailure { error = it.readable() }
                    busy = false
                }
            },
        ) {
            Text(
                stringResource(R.string.settings_scrobble_lb_token_help),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            Field(token, { token = it; error = null }, stringResource(R.string.settings_scrobble_lb_token), keyboard = KeyboardOptions(keyboardType = KeyboardType.Ascii))
            error?.let { Text(it, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall) }
        }
    }

    if (lastfmWaiting) {
        // On redemande au serveur tant que l'autorisation n'est pas donnée sur le site
        LaunchedEffect(Unit) {
            repeat(90) {
                delay(2000)
                val name = catching { app.repository.lastfmFinish() }.getOrNull()
                if (name != null) { lastfmWaiting = false; loaded.reload(); nav.toast(str(R.string.settings_scrobble_lastfm_linked, name)); return@LaunchedEffect }
            }
            // Délai dépassé : abandonner aussi la demande côté serveur (avant de fermer, qui annule cet effet)
            catching { app.repository.lastfmCancel() }
            lastfmWaiting = false
        }
        RmDialog(
            stringResource(R.string.settings_scrobble_lastfm_auth_title),
            onDismiss = { lastfmWaiting = false; scope.launch { catching { app.repository.lastfmCancel() } } },
        ) {
            Text(
                stringResource(R.string.settings_scrobble_lastfm_auth_text),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }

    unlink?.let { service ->
        RmDialog(
            stringResource(R.string.settings_scrobble_unlink_title, service), onDismiss = { unlink = null }, confirm = stringResource(R.string.settings_unlink), danger = true,
            onConfirm = {
                unlink = null
                scope.launch {
                    runCatching { if (service == "Last.fm") app.repository.lastfmDisconnect() else app.repository.listenbrainzDisconnect() }
                        .onFailure { nav.toast(it.readable()) }
                    loaded.reload()
                }
            },
        ) {
            Text(stringResource(R.string.settings_scrobble_unlink_text), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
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
        SettingRow(name, notLinked, leading = leading, onClick = onLink) { if (onLink != null) TextAction(stringResource(R.string.settings_link), onClick = onLink) }
    } else {
        SettingRow(
            name,
            listOfNotNull(
                stringResource(R.string.settings_scrobble_linked_as, account.userName),
                account.pending.takeIf { it > 0 }?.let { plural(R.plurals.settings_scrobble_pending, it) },
            ).joinToString(" · "),
            leading = leading,
        ) { TextAction(stringResource(R.string.settings_unlink), color = Rm.colors.secondary, onClick = onUnlink) }
        Row(Modifier.fillMaxWidth().padding(start = 64.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_scrobble_now_playing), color = Rm.colors.soft, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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
            stringResource(R.string.settings_security_devices),
            if (list.isEmpty()) null else plural(R.plurals.settings_devices_count, list.size),
            icon = Icons.Rounded.Devices, onClick = { open = !open },
        ) { Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.rotate(turn)) }
        AnimatedVisibility(open) {
            Column {
                list.forEach { s -> DeviceRow(s) { revoke = s } }
            }
        }
        Separator(start = 52.dp)
        SettingRow(stringResource(R.string.settings_security_password), stringResource(R.string.settings_security_password_subtitle), icon = Icons.Rounded.Lock, onClick = { password = true }) {
            TextAction(stringResource(R.string.settings_edit)) { password = true }
        }
        Separator(start = 52.dp)
        val tf = (twoFactor.state as? Load.Ok)?.value
        SettingRow(
            stringResource(R.string.settings_security_2fa),
            when {
                tf == null -> null
                tf.enabled -> stringResource(R.string.settings_security_2fa_on, plural(R.plurals.settings_recovery_codes, tf.recoveryCodesLeft))
                else -> stringResource(R.string.settings_security_2fa_off)
            },
            icon = Icons.Rounded.Shield,
        ) {
            if (tf != null) FlatTag(
                stringResource(if (tf.enabled) R.string.settings_tag_on else R.string.settings_tag_off),
                if (tf.enabled) Rm.colors.lossless else Rm.colors.secondary,
                if (tf.enabled) Rm.colors.losslessBg else Rm.colors.label.copy(alpha = 0.07f),
            )
        }
    }

    revoke?.let { s ->
        RmDialog(
            stringResource(R.string.settings_device_remove_title), onDismiss = { revoke = null }, confirm = stringResource(R.string.settings_remove), danger = true,
            onConfirm = {
                revoke = null
                scope.launch {
                    runCatching { app.repository.revokeSession(s.id) }.onSuccess { nav.toast(str(R.string.settings_device_removed)) }.onFailure { nav.toast(it.readable()) }
                    sessions.reload()
                }
            },
        ) {
            Text(stringResource(R.string.settings_device_remove_text, s.label()), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (password) PasswordDialog(onDismiss = { password = false }) { current, next ->
        app.repository.changePassword(current, next)
        password = false
        nav.toast(str(R.string.settings_password_changed))
    }
}

@Composable
private fun DeviceSession.label(): String =
    clientName?.takeIf { it.isNotBlank() } ?: listOfNotNull(browser, os).joinToString(" · ").ifEmpty { stringResource(R.string.settings_device_fallback) }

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
                if (s.current) stringResource(R.string.settings_device_this) else relativeTime(s.lastUsedAt)?.let { stringResource(R.string.settings_device_active, it) } ?: "",
                color = if (s.current) c.accentText else c.secondary, style = MaterialTheme.typography.bodySmall,
            )
        }
        if (!s.current) TextAction(stringResource(R.string.settings_remove), color = c.danger, onClick = onRevoke)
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
        stringResource(R.string.settings_password_title), onDismiss = onDismiss, confirm = stringResource(R.string.settings_save), busy = busy,
        confirmEnabled = current.isNotEmpty() && next.isNotEmpty() && next == again,
        onConfirm = {
            busy = true
            scope.launch {
                runCatching { onSave(current, next) }.onFailure { error = it.readable() }
                busy = false
            }
        },
    ) {
        Field(current, { current = it; error = null }, stringResource(R.string.settings_password_current), password = true)
        Field(next, { next = it; error = null }, stringResource(R.string.settings_password_new), password = true)
        Field(again, { again = it; error = null }, stringResource(R.string.settings_password_confirm), password = true)
        val message = error ?: if (mismatch) stringResource(R.string.settings_password_mismatch) else null
        message?.let { Text(it, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall) }
    }
}
