package dev.rustmusic.android.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.GridRows
import dev.rustmusic.android.ui.components.Mosaic
import dev.rustmusic.android.ui.components.NowPlayingBars
import dev.rustmusic.android.ui.components.VinylDisc
import dev.rustmusic.android.ui.components.coverShadow
import dev.rustmusic.android.ui.components.gridColumns
import dev.rustmusic.android.ui.components.hueOf
import dev.rustmusic.android.ui.theme.Rm

/** Un raccourci de la grille du haut. */
internal data class Shortcut(
    /** Identifiant stable, pour pouvoir le masquer. */
    val key: String,
    val title: String,
    val subtitle: String,
    val cover: String?,
    val covers: List<String>? = null,
    val liked: Boolean = false,
    /** Couleur de l'étiquette du vinyle quand il n'y a pas de pochette. */
    val color: Color? = null,
    /** Un titre écouté récemment : son chemin, pour l'égaliseur quand il joue. */
    val path: String? = null,
    val open: () -> Unit,
)

/**
 * Grille de 6 raccourcis sur deux colonnes : tuiles de verre, pochette arrondie posée dedans,
 * titre et sous-titre. Sans pochette, un petit vinyle à l'étiquette colorée.
 * Appui long : mode édition comme sur iPhone, les tuiles tremblent et une pastille « − » au coin
 * supérieur droit masque la tuile.
 */
@Composable
internal fun ShortcutGrid(
    items: List<Shortcut>,
    editing: Boolean,
    hiddenCount: Int,
    modifier: Modifier,
    /** Nombre de colonnes imposé ; sinon selon la largeur. */
    columns: Int?,
    onEdit: (Boolean) -> Unit,
    onHide: (Shortcut) -> Unit,
    onRestore: () -> Unit,
) {
    val c = Rm.colors
    val shape = RoundedCornerShape(16.dp)
    val art = RoundedCornerShape(6.dp)
    val haptics = LocalHapticFeedback.current
    val player = LocalContext.current.app.player
    // Le chemin en cours seulement : la grille ne suit pas chaque événement du lecteur
    val currentPath by player.currentPath.collectAsStateWithLifecycle()
    val indexed = remember(items) { items.withIndex().toList() }
    // Chaque case garde 7 dp en haut et à droite pour la pastille « − » : elle reste dans la zone
    // tactile de la case (un toucher hors du cadre de son parent n'arrive jamais).
    Column(modifier.padding(end = 13.dp, bottom = 4.dp)) {
        AnimatedVisibility(editing, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Row(Modifier.fillMaxWidth().padding(end = 7.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.browse_home_shortcuts_hint), color = c.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                if (hiddenCount > 0) {
                    Text(
                        stringResource(R.string.browse_home_shortcuts_restore, hiddenCount), color = c.accentText, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.clip(CircleShape).clickable(onClick = onRestore).padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    "OK", color = c.onAccent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(CircleShape).background(c.accent).clickable(onClickLabel = stringResource(R.string.browse_home_shortcuts_done)) { onEdit(false) }
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }
        // Le tremblement n'existe qu'en mode édition : au repos, aucune animation ne tourne
        val wobble = if (editing) rememberInfiniteTransition(label = "wobble") else null
        GridRows(indexed, columns ?: gridColumns(2, 320.dp), spacing = 3.dp, rowSpacing = 3.dp) { (index, s), cell ->
            // Chaque tuile a son propre rythme, pour que le tremblement paraisse naturel
            val angle = wobble?.animateFloat(
                -1.1f, 1.1f,
                infiniteRepeatable(tween(125 + (index % 3) * 12, easing = LinearEasing), RepeatMode.Reverse, StartOffset(index * 47)),
                label = "angle",
            )
            val badge by animateFloatAsState(if (editing) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "badge")
            Box(cell.graphicsLayer { rotationZ = if (editing) angle?.value ?: 0f else 0f }) {
                Row(
                    Modifier
                        .padding(top = 7.dp, end = 7.dp)
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(shape)
                        // La carte « En cours » du bureau : fond uni à peine éclairci, liseré fin
                        .background(if (c.isDark) Color.White.copy(alpha = 0.045f) else Color.White)
                        .border(1.dp, if (c.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f), shape)
                        .combinedClickable(
                            onClick = { if (editing) onEdit(false) else s.open() },
                            onLongClickLabel = stringResource(R.string.browse_home_shortcuts_edit),
                            onLongClick = { if (!editing) { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onEdit(true) } },
                        )
                        .padding(start = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Pochette aux coins discrets, cerclée d'un filet clair
                    val box = Modifier.size(48.dp).border(1.dp, Color.White.copy(alpha = 0.06f), art)
                    when {
                        s.liked -> Box(
                            box.coverShadow(art, 6.dp).clip(art).background(Brush.linearGradient(listOf(lerp(c.accent, Color.White, 0.15f), lerp(c.accent, Color.Black, 0.45f)))),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Glyphs.Liked, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
                        s.covers != null -> Mosaic(s.covers, s.title, box.coverShadow(art, 6.dp), art)
                        s.cover != null -> Artwork(s.cover, s.title, box.coverShadow(art, 6.dp), art)
                        // Petit vinyle, pour ce qui n'a pas de pochette
                        else -> VinylDisc(48.dp, s.color ?: Color.hsv(hueOf(s.title), 0.55f, 0.62f), labelFraction = 0.40f, hole = 3.dp)
                    }
                    Column(Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            s.title, color = c.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        )
                        Text(
                            s.subtitle, color = c.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp),
                        )
                    }
                    // Le titre en cours : l'égaliseur vert, comme sur le bureau
                    if (s.path != null && currentPath == s.path) {
                        val playing by player.isPlaying.collectAsStateWithLifecycle()
                        NowPlayingBars(playing, c.accent, Modifier.padding(start = 8.dp).size(width = 16.dp, height = 18.dp))
                    }
                }
                // Pastille « − », à cheval sur le coin supérieur droit ; la zone de toucher
                // (34 dp) déborde vers la tuile, jamais hors de la case
                if (badge > 0.01f) HideBadge(badge, Modifier.align(Alignment.TopEnd), stringResource(R.string.browse_home_shortcut_hide, s.title)) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onHide(s)
                }
            }
        }
    }
}

/** La pastille « − » du mode édition, à l'échelle [scale] (elle rebondit en apparaissant). */
@Composable
private fun HideBadge(scale: Float, modifier: Modifier, label: String, onClick: () -> Unit) {
    Box(
        modifier
            .size(34.dp)
            .clickable(interactionSource = null, indication = null, onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.TopEnd,
    ) {
        Box(
            Modifier
                .graphicsLayer { scaleX = scale; scaleY = scale; alpha = scale.coerceIn(0f, 1f) }
                .size(24.dp)
                .shadow(6.dp, CircleShape)
                .clip(CircleShape)
                .background(Color(0xFF3A3F3C))
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Box(Modifier.size(width = 10.dp, height = 2.dp).clip(CircleShape).background(Color.White)) }
    }
}
