package dev.rustmusic.android.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.playback.SleepTimer
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.MenuRow
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmBottomSheet
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.components.progressRing
import dev.rustmusic.android.ui.theme.DisplayFamily
import dev.rustmusic.android.ui.theme.MonoFamily
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Durées proposées, en minutes. */
private val Durations = listOf(5, 15, 30, 45, 60, 90)

/** Le temps restant, recalculé chaque seconde (null : pas de minuterie à l'heure). */
@Composable
private fun remaining(timer: SleepTimer?): Long? {
    val left by produceState<Long?>(null, timer) {
        while (timer is SleepTimer.At) {
            value = (timer.endsAtMs - System.currentTimeMillis()).coerceAtLeast(0)
            delay(1000 - System.currentTimeMillis() % 1000)
        }
        value = null
    }
    return left
}

private fun clock(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/** Temps restant, court, pour l'intérieur du bouton : « 4:59 », « 45 », « 1h29 ». */
private fun short(ms: Long): String {
    val s = (ms + 999) / 1000
    return when {
        s < 600 -> "%d:%02d".format(s / 60, s % 60)
        s < 3600 -> "${(s + 59) / 60}"
        else -> "%dh%02d".format(s / 3600, (s + 59) / 60 % 60)
    }
}

/**
 * Bouton de la minuterie, dans la barre du lecteur : une lune en verre. Quand la minuterie
 * tourne, un anneau vert se vide avec le temps et le temps restant s'affiche au centre
 * (la lune verte pour « Fin du morceau »). Même taille que les autres boutons : le titre ne bouge pas.
 */
@Composable
internal fun SleepButton(onClick: () -> Unit) {
    val timer by LocalContext.current.app.player.sleep.collectAsStateWithLifecycle()
    val left = remaining(timer)
    val t = timer
    if (t == null) {
        GlassCircle(Icons.Rounded.Bedtime, stringResource(R.string.player_sleep_title), onClick, iconSize = 20.dp)
        return
    }
    val accent = Rm.colors.accent
    val fraction by animateFloatAsState(
        when (t) {
            is SleepTimer.At -> ((left ?: t.totalMs).toFloat() / t.totalMs).coerceIn(0f, 1f)
            SleepTimer.EndOfTrack -> 1f
        },
        label = "sleep",
    )
    Box(
        Modifier
            .size(42.dp)
            .liquidGlass(LocalPlayerGlass.current, CircleShape, shadow = 14.dp)
            .clickable(onClickLabel = stringResource(R.string.player_sleep_title), role = Role.Button, onClick = onClick)
            .progressRing({ fraction }, color = accent, trackColor = accent.copy(alpha = 0.18f), inset = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (t == SleepTimer.EndOfTrack) Icon(Icons.Rounded.Bedtime, stringResource(R.string.player_sleep_end_of_track_description), tint = accent, modifier = Modifier.size(18.dp))
        else Text(short(left ?: 0), color = OnPlayer, fontFamily = MonoFamily, fontSize = 11.sp, letterSpacing = (-0.3).sp, maxLines = 1)
    }
}

/** Choix de la minuterie : une durée (le son baisse doucement à la fin), ou la fin du morceau. */
@Composable
internal fun SleepTimerSheet(onDismiss: () -> Unit) {
    val app = LocalContext.current.app
    val player = app.player
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val timer by player.sleep.collectAsStateWithLifecycle()
    val left = remaining(timer)
    val time = DateFormat.getTimeInstance(DateFormat.SHORT)
    val session by app.store.state.collectAsStateWithLifecycle()
    var custom by remember { mutableStateOf(false) }

    RmBottomSheet(onDismiss) {
        Column(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            if (custom) {
                CustomDuration(session.sleepCustomMin, onBack = { custom = false }) { min ->
                    scope.launch { app.store.update { it.copy(sleepCustomMin = min) } }
                    player.sleepIn(min); close { nav.toast(str(R.string.player_sleep_stops_in, label(min))) }
                }
                return@Column
            }
            Column(Modifier.padding(20.dp)) {
                Text(stringResource(R.string.player_sleep_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    when (val t = timer) {
                        is SleepTimer.At -> stringResource(R.string.player_sleep_stops_in_at, clock(left ?: (t.endsAtMs - System.currentTimeMillis())), time.format(Date(t.endsAtMs)))
                        SleepTimer.EndOfTrack -> stringResource(R.string.player_sleep_stops_at_end)
                        null -> stringResource(R.string.player_sleep_explanation)
                    },
                    color = if (timer != null) Rm.colors.accentText else Rm.colors.secondary,
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            if (timer != null) {
                Grouped {
                    if (timer is SleepTimer.At) {
                        MenuRow(stringResource(R.string.player_sleep_add_5_minutes), Icons.Rounded.MoreTime) { player.extendSleep(5) }
                        Separator(start = 52.dp)
                    }
                    MenuRow(stringResource(R.string.player_sleep_turn_off), Icons.Rounded.Close, tint = Rm.colors.danger) {
                        player.cancelSleep(); close { nav.toast(str(R.string.player_sleep_turned_off)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Grouped {
                Durations.forEachIndexed { i, min ->
                    if (i > 0) Separator(start = 16.dp)
                    Choice(
                        if (min < 60) plural(R.plurals.player_sleep_minutes, min) else if (min == 60) stringResource(R.string.player_sleep_one_hour) else labelText(min),
                        time.format(Date(System.currentTimeMillis() + min * 60_000L)),
                    ) { player.sleepIn(min); close { nav.toast(str(R.string.player_sleep_stops_in, label(min))) } }
                }
                Separator(start = 16.dp)
                Choice(stringResource(R.string.player_sleep_end_of_track), null, selected = timer == SleepTimer.EndOfTrack) {
                    player.sleepAtEndOfTrack(); close { nav.toast(str(R.string.player_sleep_stops_at_end)) }
                }
                Separator(start = 16.dp)
                Row(
                    Modifier.fillMaxWidth().clickable { custom = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.player_sleep_custom), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(labelText(session.sleepCustomMin), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Rm.colors.secondary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun Choice(text: String, until: String?, selected: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        if (until != null) Text(stringResource(R.string.player_sleep_until, until), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        if (selected) Icon(Icons.Rounded.Check, null, tint = Rm.colors.accent, modifier = Modifier.size(20.dp))
    }
}

/** « 20 min », « 1 h », « 1 h 15 » : le texte et ses nombres. */
private fun labelRes(min: Int): Pair<Int, Array<Any>> = when {
    min < 60 -> R.string.player_sleep_duration_min to arrayOf(min)
    min % 60 == 0 -> R.string.player_sleep_duration_hours to arrayOf(min / 60)
    else -> R.string.player_sleep_duration_hours_min to arrayOf(min / 60, min % 60)
}

/** La durée, hors de Compose (les toasts). */
private fun label(min: Int): String = labelRes(min).let { (id, args) -> str(id, *args) }

/** La durée, dans un écran. */
@Composable
private fun labelText(min: Int): String = labelRes(min).let { (id, args) -> stringResource(id, *args) }

/** Pas du réglage : 5 min jusqu'à 2 h, puis 15 min (jusqu'à 12 h). */
private fun stepUp(min: Int) = (if (min < 120) min + 5 else min + 15).coerceAtMost(720)
private fun stepDown(min: Int) = (if (min <= 120) min - 5 else min - 15).coerceAtLeast(5)

/**
 * Durée personnalisée : la durée en grand entre « − » et « + » (appui long : défile vite),
 * l'heure d'arrêt dessous, et « Lancer ».
 */
@Composable
private fun CustomDuration(initial: Int, onBack: () -> Unit, onStart: (Int) -> Unit) {
    var min by rememberSaveable { mutableIntStateOf(initial) }
    val time = DateFormat.getTimeInstance(DateFormat.SHORT)
    Column {
        Row(Modifier.padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.player_back), onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.player_back), tint = Rm.colors.label, modifier = Modifier.size(26.dp)) }
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.player_sleep_custom_title), style = MaterialTheme.typography.titleMedium)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(Icons.Rounded.Remove, stringResource(R.string.player_sleep_less), enabled = min > 5) { min = stepDown(min) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(labelText(min), fontFamily = DisplayFamily, fontSize = 40.sp, color = Rm.colors.label, maxLines = 1)
                Text(
                    stringResource(R.string.player_sleep_until, time.format(Date(System.currentTimeMillis() + min * 60_000L))),
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
                )
            }
            StepButton(Icons.Rounded.Add, stringResource(R.string.player_sleep_more), enabled = min < 720) { min = stepUp(min) }
        }
        PrimaryButton(
            stringResource(R.string.player_sleep_start), Icons.Rounded.Bedtime, onClick = { onStart(min) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        )
    }
}

/** Bouton rond « − » / « + » : un appui fait un pas, un appui long défile. */
@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    val on by rememberUpdatedState(enabled)
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Rm.colors.label.copy(alpha = if (enabled) 0.08f else 0.04f))
            .semantics { contentDescription = description; role = Role.Button }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    if (!on) return@detectTapGestures
                    step()
                    val repeat = scope.launch {
                        delay(400)
                        var wait = 120L
                        while (on) { step(); delay(wait); wait = (wait - 8).coerceAtLeast(50) }
                    }
                    tryAwaitRelease()
                    repeat.cancel()
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (enabled) Rm.colors.accent else Rm.colors.secondary.copy(alpha = 0.4f), modifier = Modifier.size(26.dp))
    }
}
