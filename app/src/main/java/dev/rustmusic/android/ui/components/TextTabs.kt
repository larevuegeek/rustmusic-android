package dev.rustmusic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily

/**
 * Onglets en texte, sans cadre (la navigation interne validée) : l'actif en blanc gras, un petit
 * trait d'accent dessous qui glisse ; la rangée défile jusqu'à l'onglet actif et s'estompe
 * aux bords quand elle déborde.
 */
@Composable
fun TextTabs(labels: List<String>, selected: Int, modifier: Modifier = Modifier.padding(top = 14.dp), onSelect: (Int) -> Unit) {
    val c = Rm.colors
    val density = LocalDensity.current
    val bounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val target = bounds[selected]
    val x by animateFloatAsState(target?.first ?: 0f, spring(dampingRatio = 0.75f, stiffness = 420f), label = "tabX")
    val w by animateFloatAsState(target?.second ?: 0f, spring(dampingRatio = 0.75f, stiffness = 420f), label = "tabW")
    val scroll = rememberScrollState()
    var viewport by remember { mutableStateOf(0) }
    // L'onglet actif reste entier à l'écran : la rangée défile jusqu'à lui
    LaunchedEffect(selected, target, viewport) {
        val (tx, tw) = target ?: return@LaunchedEffect
        if (viewport == 0) return@LaunchedEffect
        val pad = with(density) { 16.dp.toPx() }
        val end = (pad + tx + tw + pad - viewport).toInt()
        when {
            end > scroll.value -> scroll.animateScrollTo(end)
            tx < scroll.value -> scroll.animateScrollTo(tx.toInt())
        }
    }
    Box(modifier.fillMaxWidth().onSizeChanged { viewport = it.width }) {
        Row(
            Modifier.fillMaxWidth()
                // Fondu aux bords quand la rangée déborde : on devine qu'elle défile
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    val edge = 28.dp.toPx()
                    val left = if (scroll.canScrollBackward) 0f else 1f
                    val right = if (scroll.canScrollForward) 0f else 1f
                    drawRect(
                        Brush.horizontalGradient(
                            0f to Color.Black.copy(alpha = left), edge / size.width to Color.Black,
                            1f - edge / size.width to Color.Black, 1f to Color.Black.copy(alpha = right),
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .horizontalScroll(scroll).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { i, label ->
                val active = i == selected
                val tint by animateColorAsState(if (active) c.label else c.label.copy(alpha = 0.45f), label = "tabTint")
                Text(
                    label, color = tint, fontFamily = TextFamily, fontSize = 15.sp, maxLines = 1,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    modifier = Modifier
                        // Au placement (pas à chaque défilement), et seulement quand la place change
                        .onPlaced {
                            val b = it.positionInParent().x to it.size.width.toFloat()
                            if (bounds[i] != b) bounds[i] = b
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(i) }
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
        }
        // Le trait : centré sous le libellé actif, un peu plus court que lui
        if (target != null) {
            val bar = 18.dp
            Box(
                Modifier.align(Alignment.BottomStart)
                    .offset { IntOffset((16.dp.toPx() + x + w / 2 - bar.toPx() / 2 - scroll.value).toInt(), 0) }
                    .width(bar).height(3.dp).clip(RoundedCornerShape(2.dp)).background(c.accent),
            )
        }
    }
}
