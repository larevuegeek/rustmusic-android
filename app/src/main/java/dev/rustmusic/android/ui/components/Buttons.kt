package dev.rustmusic.android.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.ui.theme.Rm

/** Bouton principal : pilule pleine couleur d'accent. */
@Composable
fun PrimaryButton(
    text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, busy: Boolean = false, trailingIcon: ImageVector? = null,
) {
    val c = Rm.colors
    // Désactivé : bouton en verre (voile translucide, liseré fin, texte atténué) ; fondu vers l'accent quand il s'active
    val glass = if (c.isDark) Color.White else Color.Black
    val bg by animateColorAsState(if (enabled) c.accent else glass.copy(alpha = if (c.isDark) 0.06f else 0.04f), tween(220), label = "primaryBg")
    val fg by animateColorAsState(if (enabled) c.onAccent else glass.copy(alpha = if (c.isDark) 0.38f else 0.32f), tween(220), label = "primaryFg")
    val edge by animateColorAsState(if (enabled) Color.Transparent else glass.copy(alpha = if (c.isDark) 0.12f else 0.08f), tween(220), label = "primaryEdge")
    Row(
        modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, edge, CircleShape)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            if (icon != null) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(trailingIcon, null, tint = fg, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Bouton secondaire : contour fin, sans fond. */
@Composable
fun GhostButton(text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Rm.colors.label) {
    Row(
        modifier
            .height(50.dp)
            .clip(CircleShape)
            .border(1.dp, Rm.colors.borderStrong, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = tint, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Puce de filtre : active en accent doux, comme la 0.5. */
@Composable
fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    Box(
        modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) c.accentSoft else c.surface)
            .border(1.dp, if (selected) c.accentBorder else c.border, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) c.accentText else c.soft, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/**
 * Contrôle segmenté en verre liquide, comme la barre d'onglets : capsule de verre et pastille
 * qui glisse sous le segment actif (texte d'accent).
 */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    val shape = RoundedCornerShape(percent = 50)
    BoxWithConstraints(
        modifier.fillMaxWidth().height(46.dp).liquidGlass(null, shape, shadow = 10.dp).padding(4.dp),
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val index = options.indexOf(selected)
        val x by animateDpAsState(w * index.coerceAtLeast(0), spring(dampingRatio = 0.72f, stiffness = 420f), label = "segment")
        // Le glissement n'est lu qu'au placement : il ne recompose rien
        if (index >= 0) Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(w).fillMaxHeight().glassPill(shape))
        Row(Modifier.fillMaxSize()) {
            options.forEach { o ->
                val active = o == selected
                val tint by animateColorAsState(if (active) c.accentText else c.label.copy(alpha = 0.72f), label = "segTint")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(shape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(o) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(o), color = tint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/** Bascule d'affichage (grille, liste…) : icône d'accent quand elle est active. */
@Composable
fun ViewToggle(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) Rm.colors.accentText else Rm.colors.secondary, label = "viewTint")
    Box(
        Modifier.size(38.dp).clip(CircleShape).clickable(onClickLabel = label, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = tint, modifier = Modifier.size(20.dp)) }
}
