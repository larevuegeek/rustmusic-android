package dev.rustmusic.android.ui.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.playback.RepeatMode
import dev.rustmusic.android.ui.components.QualityBadge
import dev.rustmusic.android.ui.components.RmSlider
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.qualityLine
import dev.rustmusic.android.ui.theme.MonoFamily
import dev.rustmusic.android.ui.theme.NightInk
import dev.rustmusic.android.ui.theme.Rm

/** Barre de progression d'accent, avec un curseur qui grossit pendant le glissement. */
@Composable
internal fun Scrubber() {
    val player = LocalContext.current.app.player
    val current by player.current.collectAsStateWithLifecycle()
    val durationMs by player.select { it.durationMs }
    // La position change quatre fois par seconde : lue seulement au dessin de la barre, dans la
    // description pour TalkBack et dans les deux temps (recomposés seulement quand leur texte change)
    val position = player.position.collectAsStateWithLifecycle()
    // Durée inconnue (flux, début de chargement) : pas de barre à remplir ni de saut possible
    val known = durationMs > 0
    val duration = durationMs.coerceAtLeast(1)
    val dragging = remember { mutableStateOf(false) }
    val dragFraction = remember { mutableFloatStateOf(0f) }
    val fraction = remember(known, duration) {
        { if (!known) 0f else if (dragging.value) dragFraction.floatValue else (position.value.toFloat() / duration).coerceIn(0f, 1f) }
    }
    val thumb by animateDpAsState(if (dragging.value) 18.dp else 12.dp, label = "thumb")
    val elapsed = remember(known, duration) {
        derivedStateOf {
            val shown = if (known) (fraction() * duration).toLong() else position.value
            formatTime(shown / 1000.0)
        }
    }
    val left = remember(known, duration) {
        derivedStateOf {
            if (known) "-" + formatTime((duration - (fraction() * duration).toLong()) / 1000.0) else "--:--"
        }
    }

    val positionLabel = stringResource(R.string.player_position)
    Column(Modifier.fillMaxWidth()) {
        RmSlider(
            fraction,
            semantics = {
                contentDescription = positionLabel
                if (known) {
                    progressBarRangeInfo = ProgressBarRangeInfo(position.value / 1000f, 0f..duration / 1000f)
                    setProgress { seconds -> player.seekTo((seconds * 1000).toLong()); true }
                }
            },
            onTap = { f -> player.seekTo((f * duration).toLong()) },
            onDragStart = { f -> dragging.value = true; dragFraction.floatValue = f },
            onDrag = { f -> dragFraction.floatValue = f },
            onDragEnd = { player.seekTo((dragFraction.floatValue * duration).toLong()); dragging.value = false },
            onDragCancel = { dragging.value = false },
            interactive = known,
            height = 30.dp,
            trackColor = OnPlayer.copy(alpha = 0.18f),
            fillColor = Rm.colors.accent,
            thumbColor = OnPlayer,
            thumbSize = thumb,
            thumbShadow = 4.dp,
            centeredThumb = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TimeText(elapsed, TextAlign.Unspecified)
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                current?.let { t -> QualityBadge(t.quality(), onDark = true, text = t.qualityLine()) }
            }
            TimeText(left, TextAlign.End)
        }
    }
}

/** Un temps de la barre de progression : seul ce texte est recomposé quand il change. */
@Composable
private fun TimeText(text: State<String>, align: TextAlign) {
    Text(
        text.value, color = OnPlayer.copy(alpha = 0.6f), fontFamily = MonoFamily, fontSize = 12.sp,
        modifier = Modifier.widthIn(min = 52.dp), textAlign = align,
    )
}

/** Aléatoire, précédent, lecture, suivant, répéter : lus ici, pour ne recomposer que ces boutons. */
@Composable
internal fun Controls() {
    val player = LocalContext.current.app.player
    val state by player.select { ControlsState(it.isPlaying, it.isBuffering, it.hasNext, it.shuffle, it.repeat) }
    Controls(state.playing, state.buffering, state.hasNext, state.shuffle, state.repeat)
}

/** Ce que montrent les boutons du lecteur. */
private data class ControlsState(val playing: Boolean, val buffering: Boolean, val hasNext: Boolean, val shuffle: Boolean, val repeat: RepeatMode)

/** Aléatoire, précédent, lecture, suivant, répéter. */
@Composable
private fun Controls(playing: Boolean, buffering: Boolean, hasNext: Boolean, shuffle: Boolean, repeat: RepeatMode) {
    val player = LocalContext.current.app.player
    val accent = Rm.colors.accentText
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeButton(Icons.Rounded.Shuffle, stringResource(if (shuffle) R.string.player_shuffle_off else R.string.player_shuffle), shuffle, accent) { player.toggleShuffle() }
        ControlButton(Icons.Rounded.SkipPrevious, stringResource(R.string.player_previous), 40.dp) { player.previous() }
        // Lecture : disque clair, icône sombre
        PlayPauseDisc(
            playing, buffering, iconSize = 40.dp, spinnerSize = 30.dp, spinnerStroke = 2.5.dp,
            modifier = Modifier
                .size(76.dp)
                .pressClick(playLabel(playing), pressedScale = 0.9f) { player.togglePlay() }
                .shadow(16.dp, CircleShape)
                .clip(CircleShape)
                .background(OnPlayer),
        )
        ControlButton(Icons.Rounded.SkipNext, stringResource(R.string.player_next), 40.dp, enabled = hasNext) { player.next() }
        ModeButton(
            if (repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            stringResource(when (repeat) { RepeatMode.OFF -> R.string.player_repeat; RepeatMode.ALL -> R.string.player_repeat_one; RepeatMode.ONE -> R.string.player_repeat_off }),
            repeat != RepeatMode.OFF, accent,
        ) { player.cycleRepeat() }
    }
}

/** Ce que fait le bouton de lecture : « Pause » pendant la lecture, « Lecture » sinon. */
@Composable
internal fun playLabel(playing: Boolean) = stringResource(if (playing) R.string.player_pause else R.string.player_play)

/**
 * Le contenu du disque de lecture : l'icône lecture/pause en [NightInk], ou un indicateur pendant le
 * chargement. [modifier] porte le disque lui-même (taille, forme, fond) et son clic.
 */
@Composable
internal fun PlayPauseDisc(playing: Boolean, buffering: Boolean, iconSize: Dp, spinnerSize: Dp, spinnerStroke: Dp, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        if (buffering && !playing) CircularProgressIndicator(Modifier.size(spinnerSize), color = NightInk, strokeWidth = spinnerStroke)
        else Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, playLabel(playing), tint = NightInk, modifier = Modifier.size(iconSize))
    }
}

/**
 * Un vrai bouton (lu par TalkBack), sans ondulation : il se tasse sous le doigt puis rebondit.
 */
@Composable
private fun Modifier.pressClick(label: String, enabled: Boolean = true, pressedScale: Float, onClick: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) pressedScale else 1f, spring(dampingRatio = 0.5f), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, indication = null, enabled = enabled, onClickLabel = label, role = Role.Button, onClick = onClick)
}

/** Aléatoire / répéter : teinte d'accent et point quand actif. */
@Composable
private fun ModeButton(icon: ImageVector, description: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Column(
        Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Switch, onClickLabel = description, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, description, tint = if (active) accent else OnPlayer.copy(alpha = 0.65f), modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(3.dp))
        Box(Modifier.size(4.dp).clip(CircleShape).background(if (active) accent else Color.Transparent))
    }
}

/** Précédent / suivant : grande icône qui se tasse sous le doigt, estompée quand inactive. */
@Composable
private fun ControlButton(icon: ImageVector, description: String, size: Dp, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size + 20.dp)
            .pressClick(description, enabled = enabled, pressedScale = 0.82f, onClick = onClick)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = OnPlayer.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(size))
    }
}
