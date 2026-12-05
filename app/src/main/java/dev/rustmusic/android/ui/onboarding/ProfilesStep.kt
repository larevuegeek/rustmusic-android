package dev.rustmusic.android.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.ui.components.ProfileLabel
import dev.rustmusic.android.ui.components.drawVinylDisc
import dev.rustmusic.android.ui.theme.Gold
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.parseColor
import kotlinx.coroutines.launch

@Composable
internal fun ProfilesStep(step: Step.Profiles, vm: OnboardingViewModel) {
    val session by LocalContext.current.app.store.state.collectAsStateWithLifecycle()
    ProfilesVinyl(step.profils, session.serverName, session.serverUrl, vm::choose, vm::changeServer)
}

// ─── Choix du profil : chaque profil est un disque vinyle, étiquette à sa couleur ───

@Composable
private fun ProfilesVinyl(profils: List<Profil>, serverName: String?, serverUrl: String?, onChoose: (Profil) -> Unit, onChange: () -> Unit) {
    val many = profils.size > 4
    if (!many) Logo()
    Title(
        stringResource(R.string.onboard_profiles_title), stringResource(R.string.onboard_profiles_subtitle),
        eyebrow = stringResource(R.string.onboard_profiles_eyebrow),
    )
    // Un seul choix à la fois : pendant qu'un disque tourne, les autres ne répondent plus
    var picked by remember { mutableStateOf<Long?>(null) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            many && maxWidth >= 420.dp -> 4
            many || maxWidth >= 420.dp -> 3
            else -> 2
        }.coerceAtMost(profils.size.coerceAtLeast(1))
        val gap = if (columns >= 3) 14.dp else 22.dp
        val disc = ((maxWidth - gap * (columns - 1)) / columns).coerceAtMost(150.dp)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            profils.chunked(columns).forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally)) {
                    row.forEachIndexed { i, p ->
                        VinylProfile(
                            p, disc, enabled = picked == null || picked == p.id,
                            onPick = { picked = p.id }, onChosen = { onChoose(p) },
                            modifier = Modifier.rise(3 + (r * columns + i).coerceAtMost(5)),
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(28.dp))
    serverUrl?.let { Box(Modifier.rise(6)) { ServerChip(serverName, it, onChange) } }
}

/**
 * Un profil en disque vinyle : sillons fins, reflets fixes, étiquette à la couleur du profil
 * portant son icône ou son initiale. Touché, le disque s'enfonce à peine puis tourne
 * (l'étiquette avec lui, les reflets restent) avant d'ouvrir le profil.
 */
@Composable
private fun VinylProfile(profil: Profil, size: Dp, enabled: Boolean, onPick: () -> Unit, onChosen: () -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    val color = parseColor(profil.color) ?: c.accent
    val spin = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.95f else 1f, label = "press")
    val dim by animateFloatAsState(if (enabled) 1f else 0.35f, label = "dim")
    Column(
        modifier
            .width(size)
            .graphicsLayer { alpha = dim }
            .clickable(interaction, indication = null, enabled = enabled && !spin.isRunning, onClickLabel = stringResource(R.string.onboard_choose_profile)) {
                onPick()
                scope.launch {
                    spin.animateTo(540f, tween(900, easing = FastOutSlowInEasing))
                    onChosen()
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(size).graphicsLayer { scaleX = press; scaleY = press }
                .shadow(18.dp, CircleShape, ambientColor = color, spotColor = color),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
            // Étiquette : tourne avec le disque
            ProfileLabel(profil, size * 0.40f, Modifier.graphicsLayer { rotationZ = spin.value })
        }
        Spacer(Modifier.height(12.dp))
        Text(profil.name, color = c.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (isAdmin(profil.role)) {
            Spacer(Modifier.height(5.dp))
            AdminBadge()
        }
    }
}

/** Badge « Admin » : couronne et texte dorés sur un fond doré très atténué, en aplat. */
@Composable
private fun AdminBadge() {
    Row(
        Modifier.goldPill().padding(start = 8.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.WorkspacePremium, null, tint = Gold, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text(stringResource(R.string.onboard_admin), color = Gold, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
    }
}

private fun isAdmin(role: String) = role.lowercase() in setOf("admin", "owner", "administrateur")
