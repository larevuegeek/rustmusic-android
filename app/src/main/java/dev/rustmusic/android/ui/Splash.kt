package dev.rustmusic.android.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.ui.components.RustMusicIcon
import dev.rustmusic.android.ui.theme.BrandFamily
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Fond du splash : le même que celui du splash système (@color/background), pour un passage sans saut. */
private val SplashBackground = Color(0xFF0B0D0C)
private const val WORD = "RustMusic"

/**
 * Splash animé au démarrage, posé par-dessus l'application. Il reprend l'icône du splash système
 * à la même place (centre de l'écran) : petite pulsation, l'icône remonte pendant que « RustMusic »
 * s'écrit lettre par lettre dessous, un égaliseur s'anime, puis le tout s'efface en s'agrandissant à peine.
 */
@Composable
fun SplashOverlay(onFinished: () -> Unit) {
    val finished by rememberUpdatedState(onFinished)
    val accent = Rm.colors.accent
    val pulse = remember { Animatable(1f) }
    val lift = remember { Animatable(0f) }
    var iconDrop by remember { mutableFloatStateOf(0f) }
    val letters = remember { List(WORD.length) { Animatable(0f) } }
    val bars = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            pulse.animateTo(1.08f, tween(180, easing = FastOutSlowInEasing))
            pulse.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        }
        delay(220)
        launch { lift.animateTo(1f, tween(620, easing = FastOutSlowInEasing)) }
        delay(240)
        letters.forEachIndexed { i, letter ->
            launch {
                delay(i * 55L)
                letter.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
        }
        delay(WORD.length * 55L + 200)
        launch { bars.animateTo(1f, tween(360)) }
        delay(900)
        exit.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        finished()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exit.value
                val grow = 1f + 0.06f * exit.value
                scaleX = grow
                scaleY = grow
            }
            .background(SplashBackground)
            // Absorbe les touches tant que le splash est visible
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RustMusicIcon(
                92.dp,
                rim = false,
                modifier = Modifier
                    // Écart entre l'icône et le centre de l'écran, mesuré hors animation
                    .onGloballyPositioned { c ->
                        val root = c.findRootCoordinates().size.height / 2f
                        iconDrop = root - (c.positionInRoot().y + c.size.height / 2f)
                    }
                    .graphicsLayer {
                        translationY = (1f - lift.value) * iconDrop
                        scaleX = pulse.value
                        scaleY = pulse.value
                    },
            )
            Spacer(Modifier.height(22.dp))
            Row {
                WORD.forEachIndexed { i, ch ->
                    val v = letters[i].value
                    Text(
                        ch.toString(),
                        color = if (i < 4) Color(0xFFF2F5F3) else accent,
                        fontFamily = BrandFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 36.sp,
                        letterSpacing = (-0.055).em,
                        modifier = Modifier.graphicsLayer {
                            alpha = v
                            translationY = (1f - v) * 14.dp.toPx()
                        },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Equalizer(accent, Modifier.graphicsLayer { alpha = bars.value })
        }
    }
}

/** Quatre barres qui dansent, décalées les unes des autres. */
@Composable
private fun Equalizer(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "eq")
    val periods = listOf(520, 380, 610, 450)
    Row(modifier.height(18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        periods.forEachIndexed { i, period ->
            val h by transition.animateFloat(
                0.25f, 1f,
                infiniteRepeatable(tween(period, delayMillis = 0, easing = LinearEasing), RepeatMode.Reverse, initialStartOffset = androidx.compose.animation.core.StartOffset(i * 120)),
                label = "bar$i",
            )
            Box(Modifier.width(4.dp).height(18.dp * h).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.55f + 0.45f * h)))
        }
    }
}
