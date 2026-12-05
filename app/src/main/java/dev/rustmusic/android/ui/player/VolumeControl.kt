package dev.rustmusic.android.ui.player

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.components.RmSlider
import kotlin.math.roundToInt

/**
 * Le volume de l'appareil (celui des touches de volume et du Bluetooth), pour la barre des grands
 * écrans : le haut-parleur coupe et rend le son, la réglette se touche ou se glisse. Suit aussi les
 * changements faits ailleurs (touches, autre appli). [remote] : celui de l'appareil du réseau qui joue.
 */
@Composable
fun VolumeControl(remote: Boolean, modifier: Modifier = Modifier, width: Dp = 112.dp) {
    if (remote) {
        val player = LocalContext.current.app.player
        // Un appareil du réseau joue : c'est son volume qu'on règle (0 à 100)
        val volume by player.remoteVolume.collectAsStateWithLifecycle()
        VolumeRow(volume ?: 0, 100, player::setRemoteVolume, modifier, width, enabled = volume != null)
    } else {
        DeviceVolume(modifier, width)
    }
}

/** Le volume du téléphone (touches de volume, Bluetooth), suivi en direct. */
@Composable
private fun DeviceVolume(modifier: Modifier, width: Dp) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var level by remember { mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC)) }
    DisposableEffect(audio) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                level = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            }
        }
        context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }

    VolumeRow(level, max, { v ->
        if (v != level) {
            level = v
            audio.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
        }
    }, modifier, width)
}

/** Le haut-parleur (couper, rendre le son) et la réglette, pour un niveau de 0 à [max]. */
@Composable
private fun VolumeRow(level: Int, max: Int, onSet: (Int) -> Unit, modifier: Modifier, width: Dp, enabled: Boolean = true) {
    // Le niveau d'avant la coupure, pour le rendre d'un geste
    var beforeMute by remember { mutableIntStateOf(0) }
    // Les gestes durent plus longtemps qu'une composition : ils lisent le niveau et l'état actuels
    val currentLevel by rememberUpdatedState(level)
    val isEnabled by rememberUpdatedState(enabled)
    val set by rememberUpdatedState { value: Int ->
        val v = value.coerceIn(0, max)
        if (isEnabled && v != currentLevel) onSet(v)
    }

    val fraction = level.toFloat() / max
    val volumeLabel = stringResource(R.string.player_volume)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .clickable(onClickLabel = stringResource(if (level == 0) R.string.player_unmute else R.string.player_mute), role = Role.Button) {
                    if (level == 0) set(beforeMute.takeIf { it > 0 } ?: (max / 3).coerceAtLeast(1))
                    else { beforeMute = level; set(0) }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when {
                    level == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                    fraction < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                },
                null, tint = Color.White.copy(alpha = if (level == 0) 0.5f else 0.85f), modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        RmSlider(
            { fraction },
            semantics = {
                contentDescription = volumeLabel
                progressBarRangeInfo = ProgressBarRangeInfo(level.toFloat(), 0f..max.toFloat(), steps = (max - 1).coerceAtLeast(0))
                setProgress { v -> set(v.roundToInt()); true }
            },
            onTap = { f -> set((f * max).roundToInt()) },
            onDrag = { f -> set((f * max).roundToInt()) },
            height = 32.dp,
            trackColor = Color.White.copy(alpha = 0.18f),
            fillColor = Color.White.copy(alpha = 0.9f),
            thumbColor = Color.White,
            thumbShadow = 3.dp,
            modifier = Modifier.width(width),
        )
    }
}
