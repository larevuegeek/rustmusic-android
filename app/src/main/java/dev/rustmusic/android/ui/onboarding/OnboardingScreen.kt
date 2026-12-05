package dev.rustmusic.android.ui.onboarding

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.components.GhostButton
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RustMusicIcon
import dev.rustmusic.android.ui.components.glassLayers
import dev.rustmusic.android.ui.components.verticalGlass
import dev.rustmusic.android.ui.theme.Gold
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.min

@Composable
fun OnboardingScreen(pairUri: Uri?, onPairUriConsumed: () -> Unit) {
    val vm: OnboardingViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()

    // Lien d'appairage : pris dès que rien d'autre n'est en cours, et marqué lu seulement alors
    LaunchedEffect(pairUri, state.busy) {
        if (pairUri != null && !state.busy && vm.handleUri(pairUri)) onPairUriConsumed()
    }
    BackHandler(enabled = state.step != Step.Server && state.step !is Step.Profiles) { vm.back() }

    val glass = rememberHazeState()
    Box(Modifier.fillMaxSize().background(Rm.colors.background)) {
        GlowBackdrop(Modifier.hazeSource(glass))
        CompositionLocalProvider(LocalGlass provides glass) {
            AnimatedContent(
                targetState = state.step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "onboarding",
            ) { step ->
                if (step is Step.Scan) {
                    ScanStep(state, onCode = vm::handleUri, onManual = { vm.go(step.back as? Step.Pair ?: Step.Pair(null, null)) }, onBack = vm::back)
                    return@AnimatedContent
                }
                BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                    val minHeight = maxHeight
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = minHeight)
                            .padding(horizontal = 24.dp, vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Column(Modifier.widthIn(max = 460.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            when (step) {
                                Step.Server -> ServerStep(state, vm)
                                is Step.Login -> LoginStep(step, state, vm)
                                is Step.TwoFactor -> TwoFactorStep(step, state, vm)
                                is Step.Pair -> PairStep(step, state, vm)
                                is Step.Profiles -> ProfilesStep(step, vm)
                                is Step.Scan -> Unit
                            }
                        }
                    }
                    if (step != Step.Server && step !is Step.Profiles) {
                        IconButton(onClick = vm::back, modifier = Modifier.padding(4.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.onboard_back), tint = Rm.colors.label)
                        }
                    }
                }
            }
        }
    }
}

// ─── Pièces communes des étapes ───

/** Apparition échelonnée : fondu et léger glissement vers le haut. */
@Composable
internal fun Modifier.rise(order: Int): Modifier {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(order * 90L)
        progress.animateTo(1f, tween(560, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 22.dp.toPx()
    }
}

@Composable
internal fun Logo() {
    RustMusicIcon(72.dp, Modifier.rise(0))
}

/** Titre de page : surtitre vert espacé, titre extra-gras serré (comme le logotype), sous-titre adouci. */
@Composable
internal fun Title(title: String, subtitle: String, eyebrow: String? = null) {
    val c = Rm.colors
    Spacer(Modifier.height(24.dp))
    if (eyebrow != null) {
        Overline(eyebrow, Modifier.rise(1), letterSpacing = 0.18.em)
        Spacer(Modifier.height(10.dp))
    }
    Text(
        title,
        color = c.label,
        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.04).em),
        textAlign = TextAlign.Center,
        modifier = Modifier.rise(1),
    )
    Spacer(Modifier.height(10.dp))
    Text(
        subtitle, color = c.secondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 340.dp).rise(2),
    )
    Spacer(Modifier.height(28.dp))
}

@Composable
internal fun ErrorText(error: String?) {
    if (error != null) {
        Text(error, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
    }
}

/** Le bouton principal d'une étape : pleine largeur, sous les champs. */
@Composable
internal fun StepButton(text: String, busy: Boolean, enabled: Boolean = true, trailing: ImageVector? = null, onClick: () -> Unit) {
    PrimaryButton(text, null, onClick, Modifier.fillMaxWidth().padding(top = 6.dp), enabled, busy, trailing)
}

/** Les deux autres façons de se connecter : côte à côte s'il y a la place (tablette), l'une sous l'autre sur un téléphone. */
@Composable
internal fun AltButtons(onScan: () -> Unit, onPair: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= 420.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(stringResource(R.string.onboard_scan_qr), Icons.Rounded.QrCodeScanner, onScan, Modifier.weight(1f))
                GhostButton(stringResource(R.string.onboard_pair_code), Icons.Rounded.Key, onPair, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(stringResource(R.string.onboard_scan_qr), Icons.Rounded.QrCodeScanner, onScan, Modifier.fillMaxWidth())
                GhostButton(stringResource(R.string.onboard_pair_code), Icons.Rounded.Key, onPair, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Remarque discrète sous les boutons, précédée d'une icône d'information. */
@Composable
internal fun InfoNote(text: String, modifier: Modifier = Modifier) {
    val c = Rm.colors
    Row(modifier, verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Info, null, tint = c.tertiary, modifier = Modifier.padding(top = 1.dp).size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = c.tertiary, style = MaterialTheme.typography.bodySmall)
    }
}

// ─── Verre ───

/** Le flou des lueurs du fond, partagé avec la carte en verre. */
internal val LocalGlass = staticCompositionLocalOf<HazeState?> { null }

/**
 * Carte « verre liquide » : les lueurs du fond floutées au travers, voile sombre, reflet diagonal
 * et liseré spéculaire (vif en haut à gauche, éteint au milieu, rappel en bas à droite).
 */
@Composable
internal fun PremiumCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = Rm.colors
    val sheen = if (c.isDark) listOf(Color.White.copy(alpha = 0.13f), Color.Transparent, Color.White.copy(alpha = 0.06f))
    else listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.6f))
    val rim = if (c.isDark) listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f))
    else listOf(Color.White, c.border, Color.White)
    Column(
        modifier
            .fillMaxWidth()
            .glassLayers(
                LocalGlass.current, RoundedCornerShape(28.dp), 18.dp,
                tint = c.background, tintAlpha = if (c.isDark) 0.16f else 0.25f, fallback = c.surface,
                sheen = sheen, rim = rim,
            )
            .padding(20.dp),
        content = content,
    )
}

/** Pastille en verre : voile clair dégradé et liseré lumineux en haut, comme la carte. */
@Composable
internal fun GlassTile(size: Dp, radius: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = Rm.colors.isDark
    Box(
        modifier
            .size(size)
            .verticalGlass(
                RoundedCornerShape(radius),
                fillTop = if (dark) 0.10f else 0.6f, fillBottom = if (dark) 0.03f else 0.3f,
                edgeTop = if (dark) 0.22f else 0.8f, edgeBottom = if (dark) 0.04f else 0.4f,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** Encart posé dans la carte en verre (serveurs trouvés, serveur choisi) : voile blanc uni, liseré clair. */
@Composable
internal fun Modifier.glassInset(shape: Shape): Modifier {
    val dark = Rm.colors.isDark
    return this.clip(shape)
        .background(Color.White.copy(alpha = if (dark) 0.05f else 0.35f))
        .border(1.dp, Color.White.copy(alpha = if (dark) 0.08f else 0.5f), shape)
}

/** Fond des pilules dorées (formats audio, badge « Admin ») : or très atténué, en aplat, sans bordure. */
internal fun Modifier.goldPill(): Modifier = this.clip(CircleShape).background(Gold.copy(alpha = 0.12f))

/** Fond : quelques lueurs colorées très douces qui dérivent lentement, sur un noir profond. */
@Composable
private fun GlowBackdrop(modifier: Modifier = Modifier) {
    val c = Rm.colors
    val t by rememberInfiniteTransition(label = "glow").animateFloat(
        0f, 1f, infiniteRepeatable(tween(16_000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "drift",
    )
    val strength = if (c.isDark) 1f else 0.6f
    // « Noir profond » : lueurs discrètes, vignette sur les bords, fondu au noir dans la moitié basse
    val intensity = 0.7f
    val vignette = 0.35f
    val floor = 0.45f
    Canvas(modifier.fillMaxSize().background(c.background)) {
        val w = size.width
        val h = size.height
        // Taille des lueurs plafonnée à celle d'un téléphone : sur tablette, elles ne noient plus tout l'écran
        val unit = min(w, 420.dp.toPx())
        val cx = w / 2
        fun glow(color: Color, alpha: Float, center: Offset, r: Float) {
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha * strength * intensity), Color.Transparent), center, r * unit), r * unit, center)
        }
        glow(c.accent, 0.30f, Offset(w * (0.12f + 0.06f * t), h * 0.14f), 0.75f)
        // Deux lueurs derrière la carte (placées depuis le centre), pour que le verre ait de la couleur à réfracter.
        glow(c.accent, 0.32f, Offset(cx - unit * (0.30f - 0.10f * t), h * 0.50f), 0.45f)
        glow(Color(0xFF14B8A6), 0.30f, Offset(cx + unit * (0.32f - 0.08f * t), h * (0.62f + 0.04f * t)), 0.48f)
        glow(Color(0xFF6366F1), 0.5f, Offset(w * 0.8f, h * (0.82f - 0.05f * t)), 0.7f)
        glow(Gold, 0.10f, Offset(w * (0.08f + 0.05f * t), h * 0.86f), 0.5f)
        if (c.isDark) {
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = vignette)), Offset(cx, h * 0.45f), max(w, h) * 0.7f))
            drawRect(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = floor)))
        }
    }
}
