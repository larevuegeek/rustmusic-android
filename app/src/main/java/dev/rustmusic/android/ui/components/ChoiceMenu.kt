package dev.rustmusic.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import dev.rustmusic.android.ui.theme.Rm

/**
 * Menu de choix de l'app (tri, bibliothèque…) : panneau sombre à reflet léger, petit titre vert
 * espacé, lignes compactes, choix actif en vert avec une coche. S'ouvre sous son déclencheur.
 */
@Composable
fun ChoiceMenu(
    expanded: Boolean,
    title: String,
    options: List<String>,
    selected: Int,
    onDismiss: () -> Unit,
    subtitles: List<String>? = null,
    width: Dp = 220.dp,
    offsetY: Dp = 44.dp,
    onSelect: (Int) -> Unit,
) {
    val c = Rm.colors
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    if (!visible.currentState && !visible.targetState) return
    val shape = RoundedCornerShape(18.dp)
    Popup(
        offset = with(LocalDensity.current) { IntOffset(0, offsetY.roundToPx()) },
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        AnimatedVisibility(
            visible,
            enter = fadeIn(tween(140)) + scaleIn(tween(180), initialScale = 0.9f, transformOrigin = TransformOrigin(0f, 0f)),
            exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.95f, transformOrigin = TransformOrigin(0f, 0f)),
        ) {
            Column(
                Modifier
                    .width(width)
                    .shadow(24.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(c.surfaceHigh.copy(alpha = 0.97f))
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.01f), Color.White.copy(alpha = 0.03f))))
                    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.10f))), shape)
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    title.uppercase(), color = c.accentText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 6.dp),
                )
                options.forEachIndexed { i, label ->
                    val active = i == selected
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 6.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (active) c.accent.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable { onSelect(i) }.padding(horizontal = 10.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                label, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = if (active) c.accentText else c.label.copy(alpha = 0.85f),
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            )
                            subtitles?.getOrNull(i)?.let {
                                Text(it, fontSize = 12.sp, lineHeight = 15.sp, color = c.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        if (active) Icon(Icons.Rounded.Check, null, tint = c.accentText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
