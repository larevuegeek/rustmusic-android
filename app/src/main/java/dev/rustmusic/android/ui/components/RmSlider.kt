package dev.rustmusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Réglette fine (position du morceau, volume) : une piste de 4 dp, sa part remplie ([fraction],
 * de 0 à 1) et un bouton rond. Un toucher appelle [onTap], un glissement [onDragStart], puis
 * [onDrag] à chaque mouvement, et [onDragEnd] ou [onDragCancel] ; tous reçoivent une fraction de
 * la largeur. Les gestes durent plus longtemps qu'une composition : ils appellent toujours les
 * derniers rappels reçus. [interactive] faux : aucun geste. [semantics] dit la valeur à TalkBack.
 * [fraction] n'est lue qu'au dessin et au placement : une valeur qui change souvent (la position)
 * ne recompose rien.
 *
 * [centeredThumb] : le bouton est centré sur la valeur (retenu aux bouts) et la part remplie, prise
 * dans la piste, finit sous lui ; sinon il va d'un bout à l'autre de la piste et la part remplie
 * est une pilule à part.
 */
@Composable
fun RmSlider(
    fraction: () -> Float,
    semantics: SemanticsPropertyReceiver.() -> Unit,
    onTap: (Float) -> Unit,
    onDrag: (Float) -> Unit,
    height: Dp,
    trackColor: Color,
    fillColor: Color,
    thumbColor: Color,
    thumbShadow: Dp,
    modifier: Modifier = Modifier,
    onDragStart: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    interactive: Boolean = true,
    thumbSize: Dp = 12.dp,
    centeredThumb: Boolean = false,
) {
    val tap by rememberUpdatedState(onTap)
    val start by rememberUpdatedState(onDragStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val cancel by rememberUpdatedState(onDragCancel)

    Box(
        modifier
            .height(height)
            .semantics(properties = semantics)
            .then(
                if (!interactive) Modifier
                else Modifier
                    .pointerInput(Unit) {
                        detectTapGestures { offset -> tap(offset.x / size.width) }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset -> start((offset.x / size.width).coerceIn(0f, 1f)) },
                            onDragEnd = { end() },
                            onDragCancel = { cancel() },
                        ) { change, _ ->
                            change.consume()
                            drag((change.position.x / size.width).coerceIn(0f, 1f))
                        }
                    },
            ),
        contentAlignment = Alignment.CenterStart,
    ) {
        // La piste, la part remplie (largeur arrondie au pixel, comme fillMaxWidth), et le bouton rond qui glisse dessus
        if (centeredThumb) {
            Box(
                Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(trackColor)
                    .drawBehind { drawRect(fillColor, size = Size((size.width * fraction()).roundToInt().toFloat(), size.height)) },
            )
        } else {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(trackColor))
            Box(
                Modifier.fillMaxWidth().height(4.dp).drawBehind {
                    val w = (size.width * fraction()).roundToInt().toFloat()
                    if (w > 0f) drawRoundRect(fillColor, size = Size(w, size.height), cornerRadius = CornerRadius(minOf(w, size.height) / 2))
                },
            )
        }
        Box(
            Modifier
                .layout { measurable, constraints ->
                    // Placé d'après la largeur de la réglette, lue au placement
                    val placeable = measurable.measure(constraints)
                    val width = constraints.maxWidth.toFloat()
                    val thumb = thumbSize.toPx()
                    val f = fraction()
                    val x = if (centeredThumb) (width * f - thumb / 2).coerceIn(0f, (width - thumb).coerceAtLeast(0f)) else (width - thumb) * f
                    layout(placeable.width, placeable.height) { placeable.placeRelative(x.roundToInt(), 0) }
                }
                .size(thumbSize).shadow(thumbShadow, CircleShape).clip(CircleShape).background(thumbColor),
        )
    }
}
