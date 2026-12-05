package dev.rustmusic.android.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Reach
import dev.rustmusic.android.ui.components.GlassSegmentedBar
import dev.rustmusic.android.ui.components.glassPill
import dev.rustmusic.android.ui.components.layoutWidth
import dev.rustmusic.android.ui.components.liquidGlass
import dev.rustmusic.android.ui.components.pillSpring
import dev.rustmusic.android.ui.theme.Rm

/**
 * Pastille de verre au-dessus du mini-lecteur quand le téléphone est hors ligne ou que le
 * serveur ne répond pas ; toucher relance une vérification.
 */
@Composable
internal fun ReachPill(reach: Reach, haze: HazeState, onRetry: () -> Unit) {
    val c = Rm.colors
    val offline = reach == Reach.NoNetwork
    Row(
        Modifier
            .padding(top = 6.dp)
            .liquidGlass(haze, RoundedCornerShape(percent = 50), shadow = 10.dp)
            .clip(RoundedCornerShape(percent = 50))
            .clickable(onClickLabel = stringResource(R.string.core_retry), onClick = onRetry)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (offline) Icons.Rounded.CloudOff else Icons.Rounded.Dns, null,
            tint = c.gold, modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(if (offline) R.string.core_reach_offline else R.string.core_reach_server_down),
            color = c.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1,
        )
    }
}

/**
 * Barre d'onglets flottante en « liquid glass » (comme iOS) : capsule de verre dépoli au-dessus
 * du contenu, reflet et liseré clairs, et une pastille de verre qui glisse sous l'onglet actif.
 */
@Composable
internal fun TabBar(
    tabs: List<Tab>, selected: Tab, haze: HazeState?,
    modifier: Modifier = Modifier.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
    onSelect: (Tab) -> Unit,
) {
    val c = Rm.colors
    val shape = RoundedCornerShape(percent = 50)
    GlassSegmentedBar(
        count = tabs.size,
        selected = tabs.indexOf(selected),
        modifier = Modifier
            // La marge (et une largeur maximale) d'abord, puis toute la place qui reste
            .then(modifier)
            .fillMaxWidth()
            .height(66.dp)
            .liquidGlass(haze, shape)
            .padding(5.dp),
    ) { i ->
        val t = tabs[i]
        val active = t == selected
        val tint by animateColorAsState(if (active) c.accentText else c.label.copy(alpha = 0.72f), label = "tint")
        Column(
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(t) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(t.icon, null, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(2.dp))
            // Un libellé long (« Bibliothèque ») rapetisse un peu plutôt que d'être coupé
            Text(
                stringResource(t.labelRes), color = tint, maxLines = 1, softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 8.5.sp, maxFontSize = 11.sp, stepSize = 0.25.sp),
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                // Marge pour que le libellé reste dans les bords arrondis de la pastille active
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

/**
 * La barre d'onglets des écrans larges, une capsule qui accueille aussi le mini-lecteur ([trailing]) : chaque
 * onglet montre son icône et son nom côte à côte, et la pastille de verre glisse de l'un à l'autre
 * en prenant la largeur de chacun.
 */
@Composable
internal fun WideTabBar(
    tabs: List<Tab>, selected: Tab, haze: HazeState?,
    /**
     * 0 : les onglets seuls ; 1 : la capsule entière avec [trailing] (entre les deux pendant
     * l'animation). Lue à la mise en page et au dessin : l'animation ne recompose rien.
     */
    open: () -> Float,
    modifier: Modifier, onSelect: (Tab) -> Unit,
    trailing: @Composable RowScope.() -> Unit,
) {
    val c = Rm.colors
    val density = LocalDensity.current
    val shape = RoundedCornerShape(percent = 50)
    // Position et largeur de chaque onglet, mesurées au placement
    val bounds = remember { mutableStateMapOf<Tab, Pair<Dp, Dp>>() }
    // L'onglet ouvert a pu quitter la barre : pas de pastille, plutôt qu'à son ancienne place
    val target = bounds[selected]?.takeIf { selected in tabs }
    val x by animateDpAsState(target?.first ?: 0.dp, pillSpring(), label = "tabX")
    val w by animateDpAsState(target?.second ?: 0.dp, pillSpring(), label = "tabW")
    var tabsWidth by remember { mutableStateOf(0.dp) }
    // Le mini-lecteur n'est composé qu'une fois la capsule un peu ouverte
    val showTrailing by remember(open) { derivedStateOf { open() > 0.01f } }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Ouverte, la capsule prend toute la place jusqu'à 1120 dp ; la part du mini-lecteur
        // est ce qui reste après les onglets (5 dp de marge de chaque côté)
        val extra = (minOf(maxWidth, 1120.dp) - 10.dp - tabsWidth).coerceAtLeast(0.dp)
        Box(
            Modifier
                .then(if (tabsWidth > 0.dp) Modifier.layoutWidth { tabsWidth + 10.dp + extra * open() } else Modifier)
                .height(66.dp)
                .liquidGlass(haze, shape)
                .padding(5.dp),
        ) {
            // Glissement et largeur de la pastille lus au placement : ils ne recomposent rien
            if (target != null) Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.layoutWidth { w }.fillMaxHeight().glassPill(shape))
            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.fillMaxHeight().onSizeChanged { with(density) { tabsWidth = it.width.toDp() } },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { t ->
                        val active = t == selected
                        val tint by animateColorAsState(if (active) c.accentText else c.label.copy(alpha = 0.72f), label = "tint")
                        Row(
                            Modifier
                                .fillMaxHeight()
                                .onPlaced { co ->
                                    // Seulement quand la place change : pas de recomposition à chaque placement
                                    val b = with(density) { co.positionInParent().x.toDp() to co.size.width.toDp() }
                                    if (bounds[t] != b) bounds[t] = b
                                }
                                .clip(shape)
                                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(t) }
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(t.icon, null, tint = tint, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(9.dp))
                            Text(
                                stringResource(t.labelRes), color = tint, fontSize = 14.sp, maxLines = 1, softWrap = false,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
                // Le mini-lecteur garde sa largeur finale : la capsule qui s'élargit le dévoile, en fondu
                if (showTrailing) Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                    Row(
                        Modifier
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .requiredWidth(extra)
                            .fillMaxHeight()
                            .graphicsLayer { alpha = ((open() - 0.35f) / 0.65f).coerceIn(0f, 1f) },
                        verticalAlignment = Alignment.CenterVertically,
                        content = trailing,
                    )
                }
            }
        }
    }
}
