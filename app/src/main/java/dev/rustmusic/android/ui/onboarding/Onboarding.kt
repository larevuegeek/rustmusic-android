package dev.rustmusic.android.ui.onboarding

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.rounded.Shield
import android.app.Application
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import kotlin.math.max
import kotlin.math.min
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import dev.rustmusic.android.ui.theme.TextFamily
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.material3.LocalTextStyle
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.alpha
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Timer
import dev.rustmusic.android.ui.components.drawVinylDisc
import dev.rustmusic.android.ui.components.frosted
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.HazeState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.em
import dev.rustmusic.android.ui.components.RustMusicIcon
import dev.rustmusic.android.ui.components.RustMusicWordmark
import kotlinx.coroutines.delay
import androidx.compose.foundation.border
import androidx.compose.ui.text.style.TextOverflow
import dev.rustmusic.android.ui.components.GhostButton
import dev.rustmusic.android.ui.theme.MonoStyle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.DiscoveredServer
import dev.rustmusic.android.data.LoginData
import dev.rustmusic.android.data.LoginRequest
import dev.rustmusic.android.data.PairingClaimRequest
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.data.TwoFactorRequest
import dev.rustmusic.android.data.discoverServers
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.data.unwrap
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.parseColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Step {
    data object Server : Step
    data class Login(val url: String, val name: String?) : Step
    data class TwoFactor(val url: String, val challenge: String) : Step
    data class Pair(val url: String?, val name: String?) : Step
    /** Scan du QR code ; [back] : l'étape d'où l'on vient. */
    data class Scan(val back: Step) : Step
    data class Profiles(val profils: List<Profil>) : Step
}

data class OnboardingState(val step: Step = Step.Server, val busy: Boolean = false, val error: String? = null)

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application.app
    private val _state = MutableStateFlow(OnboardingState())
    val state = _state.asStateFlow()

    init {
        // Jetons présents mais aucun profil choisi : reprendre au choix du profil
        if (app.store.current.isSignedIn && app.store.current.profilId == null) loadProfiles()
    }

    private fun run(block: suspend () -> Unit) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try { block() } catch (e: Exception) { _state.update { it.copy(error = e.readable()) } }
            finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun go(step: Step) = _state.update { it.copy(step = step, error = null) }

    fun back() = go(
        when (val s = _state.value.step) {
            is Step.TwoFactor -> Step.Login(s.url, null)
            is Step.Scan -> s.back
            else -> Step.Server
        }
    )

    /** Choisir un serveur : on vérifie qu'il répond avant de demander les identifiants. */
    fun connect(raw: String) = run {
        val (url, info) = app.client.probe(raw)
        if (!info.installed) error("Ce serveur n'est pas encore installé : terminez l'installation depuis son interface web.")
        app.store.update { it.copy(serverUrl = url, serverName = info.name) }
        go(Step.Login(url, info.name))
    }

    fun login(login: String, password: String) = run {
        val data = app.client.api.login(LoginRequest(login.trim(), password)).unwrap()
        handle(data)
    }

    fun verify(challenge: String, code: String) = run {
        handle(app.client.api.verifyTwoFactor(TwoFactorRequest(challenge, code.trim())).unwrap())
    }

    /** Code saisi, ou QR code : `rustmusic://pair?url=…&id=…&code=…`. */
    fun pair(url: String?, code: String) = run {
        val server = url ?: app.store.current.serverUrl ?: error("Choisissez d'abord un serveur")
        val (normalized, info) = app.client.probe(server)
        app.store.update { it.copy(serverUrl = normalized, serverName = info.name) }
        handle(app.client.api.claimPairing(PairingClaimRequest(code.trim())).unwrap())
    }

    fun handleUri(uri: Uri) {
        val url = uri.getQueryParameter("url")
        val code = uri.getQueryParameter("code")
        if (url != null && code != null) pair(url, code)
        else _state.update { it.copy(error = "QR code non reconnu") }
    }

    private suspend fun handle(data: LoginData) {
        if (data.twoFactor && data.challenge != null) {
            go(Step.TwoFactor(app.store.current.serverUrl ?: "", data.challenge))
            return
        }
        val session = data.session ?: error("Le serveur n'a pas ouvert de session pour l'application")
        app.store.update {
            it.copy(accessToken = session.accessToken, refreshToken = session.refreshToken, sessionId = session.sessionId, profilId = null)
        }
        app.repository.clearCaches()
        pickProfiles()
    }

    private fun loadProfiles() = run { pickProfiles() }

    private suspend fun pickProfiles() {
        val me = app.repository.me()
        when {
            me.profils.isEmpty() -> error("Aucun profil d'écoute sur ce compte")
            me.profils.size == 1 -> choose(me.profils.first())
            else -> go(Step.Profiles(me.profils))
        }
    }

    /** Depuis le choix du profil : oublier la session et revenir au choix du serveur. */
    fun changeServer() {
        viewModelScope.launch {
            app.store.signOut()
            go(Step.Server)
        }
    }

    fun choose(profil: Profil) {
        viewModelScope.launch {
            app.repository.clearCaches()
            app.store.update { it.copy(profilId = profil.id, libraryId = null) }
        }
    }
}

@Composable
fun OnboardingScreen(pairUri: Uri?, onPairUriConsumed: () -> Unit) {
    val vm: OnboardingViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(pairUri) {
        if (pairUri != null) { vm.handleUri(pairUri); onPairUriConsumed() }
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
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Retour", tint = Rm.colors.label)
                    }
                }
            }
        }
        }
    }
}

/** Apparition échelonnée : fondu et léger glissement vers le haut. */
@Composable
private fun Modifier.rise(order: Int): Modifier {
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
private fun Logo() {
    RustMusicIcon(72.dp, Modifier.rise(0))
}

/** Titre de page : surtitre vert espacé, titre extra-gras serré (comme le logotype), sous-titre adouci. */
@Composable
private fun Title(title: String, subtitle: String, eyebrow: String? = null) {
    val c = Rm.colors
    Spacer(Modifier.height(24.dp))
    if (eyebrow != null) {
        Text(
            eyebrow.uppercase(), color = c.accentText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.18.em),
            modifier = Modifier.rise(1),
        )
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
private fun ErrorText(error: String?) {
    if (error != null) {
        Text(error, color = Rm.colors.danger, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
    }
}

@Composable
internal fun Field(
    value: String, onChange: (String) -> Unit, label: String,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
    password: Boolean = false,
    leading: ImageVector? = null,
    onGlass: Boolean = false,
    transformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Indique au gestionnaire de mots de passe ce que contient le champ. */
    autofill: ContentType? = null,
) {
    val c = Rm.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var visible by remember { mutableStateOf(false) }
    val fill = when {
        !onGlass -> c.background
        focused -> Color.Black.copy(alpha = if (c.isDark) 0.36f else 0.06f)
        else -> Color.Black.copy(alpha = if (c.isDark) 0.28f else 0.04f)
    }
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        interactionSource = interaction,
        leadingIcon = leading?.let { icon -> { Icon(icon, null, tint = if (focused) c.accentText else c.secondary, modifier = Modifier.size(20.dp)) } },
        keyboardOptions = keyboard, keyboardActions = actions,
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else transformation,
        textStyle = textStyle ?: LocalTextStyle.current,
        trailingIcon = trailing ?: if (password) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (visible) "Masquer" else "Afficher", tint = c.secondary)
                }
            }
        } else null,
        shape = RoundedCornerShape(14.dp),
        // Fond transparent : Material peindrait aussi le fond derrière le libellé, au-dessus de la bordure.
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedBorderColor = c.accent.copy(alpha = 0.55f),
            unfocusedBorderColor = if (onGlass && c.isDark) Color.White.copy(alpha = 0.08f) else c.border,
            focusedLabelColor = c.accentText, unfocusedLabelColor = c.secondary, cursorColor = c.accent,
            focusedTextColor = c.label, unfocusedTextColor = c.label,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .then(if (autofill != null) Modifier.semantics { contentType = autofill } else Modifier)
            // Le fond, dessiné seulement à l'intérieur du cadre (la bordure commence 8 dp plus bas, sous le libellé)
            .drawBehind {
                val top = 8.dp.toPx()
                drawRoundRect(fill, Offset(0f, top), Size(size.width, size.height - top), CornerRadius(14.dp.toPx()))
            },
    )
}

@Composable
private fun PrimaryButton(text: String, busy: Boolean, enabled: Boolean = true, trailing: ImageVector? = null, onClick: () -> Unit) {
    dev.rustmusic.android.ui.components.PrimaryButton(text, null, onClick, Modifier.fillMaxWidth().padding(top = 6.dp), enabled, busy, trailing)
}

/** Pilule d'un format audio, en aplat : or sur fond or très atténué, sans bordure ni dégradé. */
@Composable
private fun GoldPill(label: String) {
    val gold = Color(0xFFE8C46A)
    Text(
        label,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.12.em),
        color = gold,
        maxLines = 1,
        modifier = Modifier.clip(CircleShape).background(gold.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** Le flou des lueurs du fond, partagé avec la carte en verre. */
private val LocalGlass = staticCompositionLocalOf<HazeState?> { null }

/**
 * Carte « verre liquide » : les lueurs du fond floutées au travers, voile sombre, reflet diagonal
 * et liseré spéculaire (vif en haut à gauche, éteint au milieu, rappel en bas à droite).
 */
@Composable
private fun PremiumCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val c = Rm.colors
    val shape = RoundedCornerShape(28.dp)
    val glass = LocalGlass.current
    val sheen = if (c.isDark) listOf(Color.White.copy(alpha = 0.13f), Color.Transparent, Color.White.copy(alpha = 0.06f))
    else listOf(Color.White.copy(alpha = 0.7f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.6f))
    val rim = if (c.isDark) listOf(Color.White.copy(alpha = 0.6f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f))
    else listOf(Color.White, c.border, Color.White)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(shape)
            .then(if (glass != null) Modifier.frosted(glass, c.background, if (c.isDark) 0.16f else 0.25f) else Modifier.background(c.surface))
            .background(Brush.linearGradient(sheen))
            .border(1.dp, Brush.linearGradient(rim), shape)
            .padding(20.dp),
        content = content,
    )
}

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
        glow(Color(0xFFE8C46A), 0.10f, Offset(w * (0.08f + 0.05f * t), h * 0.86f), 0.5f)
        if (c.isDark) {
            drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = vignette)), Offset(cx, h * 0.45f), max(w, h) * 0.7f))
        }
        if (c.isDark) {
            drawRect(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = floor)))
        }
    }
}


@Composable
private fun OrDivider() {
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(Rm.colors.separator))
        Text("ou", color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 12.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Rm.colors.separator))
    }
}

@Composable
private fun ServerStep(state: OnboardingState, vm: OnboardingViewModel) {
    val context = LocalContext.current
    var address by remember { mutableStateOf(context.app.store.current.serverUrl ?: "") }
    val servers by remember { discoverServers(context) }.collectAsStateWithLifecycle(initialValue = emptyList<DiscoveredServer>())
    val c = Rm.colors

    // Marque : icône officielle, logotype, promesse
    RustMusicIcon(96.dp, Modifier.rise(0).shadow(28.dp, RoundedCornerShape(21.dp), ambientColor = Color.Black, spotColor = Color.Black))
    Spacer(Modifier.height(24.dp))
    RustMusicWordmark(Modifier.rise(1), fontSize = 38.sp)
    Spacer(Modifier.height(8.dp))
    Text(
        "Votre musique en qualité studio, partout.",
        color = c.soft, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
        modifier = Modifier.rise(2),
    )
    Spacer(Modifier.height(10.dp))
    // Ce que RustMusic est, en une ligne discrète
    Row(Modifier.rise(2), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Code, null, tint = c.accent, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(5.dp))
        Text("Open source", color = c.secondary, style = MaterialTheme.typography.bodySmall)
        Box(Modifier.padding(horizontal = 10.dp).size(3.dp).clip(CircleShape).background(c.tertiary))
        Icon(Icons.Rounded.FavoriteBorder, null, tint = c.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text("Gratuit", color = c.secondary, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(18.dp))
    // Les qualités audio que l'application sait lire (le reste est converti en FLAC par le serveur)
    Row(Modifier.rise(2), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("HI-RES", "DSD", "SACD", "FLAC", "ALAC", "WAV").forEach { GoldPill(it) }
    }
    Spacer(Modifier.height(32.dp))

    PremiumCard(Modifier.rise(3)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Wifi, null, tint = c.heading, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(7.dp))
            Text("SUR CE RÉSEAU", style = MaterialTheme.typography.labelSmall, color = c.heading, modifier = Modifier.weight(1f))
            if (servers.isEmpty()) {
                CircularProgressIndicator(Modifier.size(12.dp), color = c.secondary, strokeWidth = 1.5.dp)
                Spacer(Modifier.width(6.dp))
                Text("Recherche…", color = c.secondary, style = MaterialTheme.typography.bodySmall)
            }
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = if (c.isDark) 0.05f else 0.35f))
                .border(1.dp, Color.White.copy(alpha = if (c.isDark) 0.08f else 0.5f), RoundedCornerShape(16.dp)),
        ) {
            if (servers.isEmpty()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassTile(38.dp, 11.dp) {
                        Icon(Icons.Rounded.WifiFind, null, tint = c.soft, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Aucun serveur détecté", style = MaterialTheme.typography.bodyMedium, color = c.soft)
                        Text("Le serveur doit être sur le même Wi-Fi", style = MaterialTheme.typography.bodySmall, color = c.tertiary)
                    }
                }
            }
            servers.forEachIndexed { i, s ->
                if (i > 0) Box(Modifier.padding(start = 64.dp).fillMaxWidth().height(1.dp).background(c.separator))
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !state.busy) { vm.connect(s.url) }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Dns, null, tint = c.accentText, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium)
                        Text(s.url.removePrefix("http://"), color = c.secondary, style = MonoStyle.copy(fontSize = 12.sp))
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.tertiary)
                }
            }
        }

        OrDivider()

        Field(
            address, { address = it }, "Adresse du serveur",
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false),
            actions = KeyboardActions(onGo = { if (address.isNotBlank()) vm.connect(address) }),
            leading = Icons.Rounded.Link,
            onGlass = true,
        )
        Text("Ex. 192.168.1.20:3000 ou musique.exemple.fr", color = c.tertiary,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 10.dp))
        ErrorText(state.error)
        PrimaryButton("Continuer", state.busy, enabled = address.isNotBlank(), trailing = Icons.AutoMirrored.Rounded.ArrowForward) { vm.connect(address) }
    }

    Spacer(Modifier.height(18.dp))
    AltButtons(
        onScan = { vm.go(Step.Scan(Step.Server)) },
        onPair = { vm.go(Step.Pair(null, null)) },
        Modifier.rise(4),
    )
    Spacer(Modifier.height(14.dp))
    InfoNote("QR code et code d'appairage se créent dans Réglages › Applications mobiles, sur l'interface web.", Modifier.rise(4))
}

@Composable
private fun LoginStep(step: Step.Login, state: OnboardingState, vm: OnboardingViewModel) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val canSubmit = login.isNotBlank() && password.isNotEmpty()

    val submit = { if (canSubmit) vm.login(login, password) }

    Logo()
    Title("Connexion", "Identifiez-vous avec votre compte pour retrouver votre bibliothèque.", eyebrow = "Votre compte")

    PremiumCard(Modifier.rise(3)) {
        ServerChip(step.name, step.url, onChange = { vm.go(Step.Server) })
        Spacer(Modifier.height(14.dp))
        Field(
            login, { login = it }, "Nom d'utilisateur ou e-mail",
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            leading = Icons.Rounded.Person, onGlass = true, autofill = ContentType.Username + ContentType.EmailAddress,
        )
        Field(
            password, { password = it }, "Mot de passe", password = true,
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            actions = KeyboardActions(onDone = { submit() }),
            leading = Icons.Rounded.Lock, onGlass = true, autofill = ContentType.Password,
        )
        ErrorText(state.error)
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Se connecter", state.busy, canSubmit, trailing = Icons.AutoMirrored.Rounded.ArrowForward) { submit() }
    }

    Spacer(Modifier.height(18.dp))
    AltButtons(
        onScan = { vm.go(Step.Scan(step)) },
        onPair = { vm.go(Step.Pair(step.url, step.name)) },
        Modifier.rise(4),
    )
    Spacer(Modifier.height(14.dp))
    InfoNote("Sans mot de passe : appairez cet appareil avec un QR code ou un code créé dans Réglages › Applications mobiles.", Modifier.rise(4))
}

/** Les deux autres façons de se connecter : côte à côte s'il y a la place (tablette), l'une sous l'autre sur un téléphone. */
@Composable
private fun AltButtons(onScan: () -> Unit, onPair: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= 420.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Scanner un QR code", Icons.Rounded.QrCodeScanner, onScan, Modifier.weight(1f))
                GhostButton("Code d'appairage", Icons.Rounded.Key, onPair, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton("Scanner un QR code", Icons.Rounded.QrCodeScanner, onScan, Modifier.fillMaxWidth())
                GhostButton("Code d'appairage", Icons.Rounded.Key, onPair, Modifier.fillMaxWidth())
            }
        }
    }
}

/** Remarque discrète sous les boutons, précédée d'une icône d'information. */
@Composable
private fun InfoNote(text: String, modifier: Modifier = Modifier) {
    val c = Rm.colors
    Row(modifier, verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.Info, null, tint = c.tertiary, modifier = Modifier.padding(top = 1.dp).size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = c.tertiary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TwoFactorStep(step: Step.TwoFactor, state: OnboardingState, vm: OnboardingViewModel) {
    val c = Rm.colors
    var code by remember { mutableStateOf("") }
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val digits = { raw: String -> raw.filter(Char::isDigit).take(TotpLength) }
    val submit = { if (code.length == TotpLength) vm.verify(step.challenge, code) }

    GlassTile(72.dp, 22.dp, Modifier.rise(0)) {
        Icon(Icons.Rounded.Shield, null, tint = c.accent, modifier = Modifier.size(32.dp))
    }
    Title("Double authentification", "Saisissez le code à 6 chiffres affiché par votre application d'authentification.", eyebrow = "Sécurité")

    PremiumCard(Modifier.rise(3)) {
        CodeHeader(onPaste = {
            code = digits(clipboard.getText()?.text.orEmpty())
            if (code.length == TotpLength && !state.busy) vm.verify(step.challenge, code)
        })
        CodeInput(
            code, TotpLength, digits,
            onChange = { new ->
                code = new
                // Le dernier chiffre saisi valide directement, comme sur les sites
                if (new.length == TotpLength && !state.busy) vm.verify(step.challenge, new)
            },
            onDone = submit, numeric = true, autofill = ContentType.SmsOtpCode, cellWidth = 40.dp,
        )
        Spacer(Modifier.height(10.dp))
        CodeHint(Icons.Rounded.Timer, "Le code change toutes les 30 secondes")
        ErrorText(state.error)
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Valider", state.busy, code.length == TotpLength, trailing = Icons.AutoMirrored.Rounded.ArrowForward) { submit() }
    }

    Spacer(Modifier.height(18.dp))
    InfoNote("Le code se trouve dans l'application où vous avez ajouté RustMusic : Google Authenticator, Aegis, 2FAS…", Modifier.rise(4))
}

private const val TotpLength = 6

/** En-tête d'une saisie de code : « CODE » à gauche, « Coller » à droite. */
@Composable
private fun CodeHeader(onPaste: () -> Unit) {
    val c = Rm.colors
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "CODE", color = c.heading,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
            modifier = Modifier.padding(start = 4.dp),
        )
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(CircleShape).clickable(onClick = onPaste).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.ContentPaste, null, tint = c.accentText, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text("Coller", color = c.accentText, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Petite indication sous une saisie de code. */
@Composable
private fun CodeHint(icon: ImageVector, text: String) {
    val c = Rm.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.tertiary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = c.tertiary, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PairStep(step: Step.Pair, state: OnboardingState, vm: OnboardingViewModel) {
    val c = Rm.colors
    var url by remember { mutableStateOf(step.url ?: "") }
    var code by remember { mutableStateOf("") }
    val ready = code.length == PairCodeLength && url.isNotBlank()
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val submit = { if (ready) vm.pair(url, code) }

    GlassTile(72.dp, 22.dp, Modifier.rise(0)) {
        Icon(Icons.Rounded.Key, null, tint = c.accent, modifier = Modifier.size(32.dp))
    }
    Title("Code d'appairage", "Saisissez le code à 10 caractères créé sur l'interface web de votre serveur.", eyebrow = "Sans mot de passe")

    PremiumCard(Modifier.rise(3)) {
        if (step.url == null) {
            Field(
                url, { url = it }, "Adresse du serveur",
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next, autoCorrectEnabled = false),
                leading = Icons.Rounded.Link, onGlass = true,
            )
        } else {
            ServerChip(step.name, step.url)
            Spacer(Modifier.height(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        CodeHeader(onPaste = {
            val pasted = clipboard.getText()?.text?.trim().orEmpty()
            if (pasted.startsWith("rustmusic://")) vm.handleUri(Uri.parse(pasted)) else code = normalizePairCode(pasted)
        })
        CodeInput(code, PairCodeLength, ::normalizePairCode, onChange = { code = it }, onLink = vm::handleUri, onDone = submit)
        Spacer(Modifier.height(10.dp))
        CodeHint(Icons.Rounded.Timer, "Valable 5 minutes · lettres et chiffres")
        ErrorText(state.error)
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Appairer", state.busy, ready, trailing = Icons.AutoMirrored.Rounded.ArrowForward) { submit() }
    }

    Spacer(Modifier.height(18.dp))
    GhostButton("Scanner le QR code", Icons.Rounded.QrCodeScanner, { vm.go(Step.Scan(step)) }, Modifier.fillMaxWidth().rise(4))
    Spacer(Modifier.height(28.dp))
    PairHowTo(Modifier.rise(5))
}

private const val PairCodeLength = 10

/** Le code tel que le serveur l'attend : 10 lettres ou chiffres, sans tiret ni espace (« abcde-fghjk » → « ABCDEFGHJK »). */
private fun normalizePairCode(raw: String) = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(PairCodeLength)

/** Le serveur visé, rappelé en haut de la carte. */
@Composable
private fun ServerChip(name: String?, url: String, onChange: (() -> Unit)? = null) {
    val c = Rm.colors
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(Color.White.copy(alpha = if (c.isDark) 0.05f else 0.35f))
            .border(1.dp, Color.White.copy(alpha = if (c.isDark) 0.08f else 0.5f), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Dns, null, tint = c.accentText, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name ?: "Votre serveur", style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(url.substringAfter("://"), color = c.secondary, style = MonoStyle.copy(fontSize = 12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onChange != null) {
            Text(
                "Changer", color = c.accentText, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onChange).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

/**
 * Saisie du code : une case par caractère, en deux blocs de 5 au style des autres champs
 * (même fond, mêmes coins, bordure verte sur le bloc en cours). Un vrai champ invisible reçoit
 * le clavier et le collage ; un lien `rustmusic://` collé lance directement l'appairage.
 */
@Composable
private fun CodeInput(
    code: String,
    length: Int,
    normalize: (String) -> String,
    onChange: (String) -> Unit,
    onLink: ((Uri) -> Unit)? = null,
    onDone: () -> Unit,
    numeric: Boolean = false,
    autofill: ContentType? = null,
    /** Largeur fixe des cases (centrées) ; sinon elles se partagent toute la largeur. */
    cellWidth: Dp? = null,
) {
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val caret by rememberInfiniteTransition(label = "caret").animateFloat(
        1f, 0.15f, infiniteRepeatable(tween(560), RepeatMode.Reverse), label = "blink",
    )
    // Pas de poignée ni de surlignage de sélection : le champ réel est invisible
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(Color.Transparent, Color.Transparent)) {
    BasicTextField(
        value = TextFieldValue(code, TextRange(code.length)),
        onValueChange = { v ->
            val raw = v.text.trim()
            if (onLink != null && raw.startsWith("rustmusic://")) onLink(Uri.parse(raw)) else onChange(normalize(v.text))
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            keyboardType = if (numeric) KeyboardType.NumberPassword else KeyboardType.Ascii,
            imeAction = ImeAction.Done, autoCorrectEnabled = false,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        cursorBrush = SolidColor(Color.Transparent),
        textStyle = TextStyle(color = Color.Transparent),
        modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }
            .then(if (autofill != null) Modifier.semantics { contentType = autofill } else Modifier),
        decorationBox = { inner ->
            Box {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    for (i in 0 until length) {
                        // 3 dp entre les cases, un espace plus large entre les deux moitiés
                        if (i > 0) Spacer(Modifier.width(if (i == length / 2) (if (cellWidth != null) 16.dp else 10.dp) else (if (cellWidth != null) 6.dp else 3.dp)))
                        CodeCell(code.getOrNull(i), active = focused && i == code.length, caret = caret, modifier = if (cellWidth != null) Modifier.width(cellWidth) else Modifier.weight(1f))
                    }
                }
                Box(Modifier.matchParentSize().alpha(0f)) { inner() }
            }
        },
    )
    }
}

/** Une case du code, au style des champs : fond sombre, liseré discret, bordure verte sur la case en cours. */
@Composable
private fun CodeCell(char: Char?, active: Boolean, caret: Float, modifier: Modifier) {
    val c = Rm.colors
    val shape = RoundedCornerShape(10.dp)
    val container = Color.Black.copy(alpha = if (c.isDark) (if (active) 0.36f else 0.28f) else (if (active) 0.06f else 0.04f))
    val edge = when {
        active -> c.accent.copy(alpha = 0.7f)
        char != null -> if (c.isDark) Color.White.copy(alpha = 0.16f) else c.borderStrong
        else -> if (c.isDark) Color.White.copy(alpha = 0.08f) else c.border
    }
    Box(
        modifier.height(42.dp).clip(shape).background(container).border(1.dp, edge, shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            char != null -> Text(char.toString(), color = c.label, style = MonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
            active -> Box(Modifier.width(2.dp).height(18.dp).graphicsLayer { alpha = caret }.background(c.accent))
            else -> Box(Modifier.size(4.dp).clip(CircleShape).background(c.tertiary.copy(alpha = 0.6f)))
        }
    }
}

/** Où trouver le code : trois étapes numérotées. */
@Composable
private fun PairHowTo(modifier: Modifier = Modifier) {
    val c = Rm.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "OÙ TROUVER LE CODE ?", color = c.heading,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.14.em),
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
        )
        listOf(
            "Ouvrez l'interface web de votre serveur",
            "Allez dans Réglages › Applications mobiles",
            "Créez un code, ou affichez le QR code",
        ).forEachIndexed { i, text ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTile(28.dp, 14.dp) {
                    Text("${i + 1}", color = c.accentText, style = MonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                }
                Spacer(Modifier.width(12.dp))
                Text(text, color = c.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Pastille en verre : voile clair dégradé et liseré lumineux en haut, comme la carte. */
@Composable
internal fun GlassTile(size: Dp, radius: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val c = Rm.colors
    val shape = RoundedCornerShape(radius)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.10f else 0.6f), Color.White.copy(alpha = if (c.isDark) 0.03f else 0.3f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = if (c.isDark) 0.22f else 0.8f), Color.White.copy(alpha = if (c.isDark) 0.04f else 0.4f))), shape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun ProfilesStep(step: Step.Profiles, vm: OnboardingViewModel) {
    val session by LocalContext.current.app.store.state.collectAsStateWithLifecycle()
    ProfilesVinyl(step.profils, session.serverName, session.serverUrl, vm::choose, vm::changeServer)
}

// ─── Choix du profil : chaque profil est un disque vinyle, étiquette à sa couleur ───

@Composable
private fun ProfilesVinyl(profils: List<Profil>, serverName: String?, serverUrl: String?, onChoose: (Profil) -> Unit, onChange: () -> Unit) {
    val many = profils.size > 4
    if (!many) Logo()
    Title("Qui écoute ?", "Choisissez votre disque : chaque profil garde ses favoris, ses playlists et son historique.", eyebrow = "Bienvenue")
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
    val label = size * 0.40f
    Column(
        modifier
            .width(size)
            .graphicsLayer { alpha = dim }
            .clickable(interaction, indication = null, enabled = enabled && !spin.isRunning, onClickLabel = "Choisir ce profil") {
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
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
            // Étiquette : tourne avec le disque
            Box(
                Modifier.size(label).graphicsLayer { rotationZ = spin.value }.clip(CircleShape)
                    .background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.3f)))),
                contentAlignment = Alignment.Center,
            ) {
                ProfileFace(profil, label)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(profil.name, color = c.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (isAdmin(profil.role)) {
            Spacer(Modifier.height(5.dp))
            AdminBadge()
        }
    }
}

/**
 * Le profil en petit disque (réglages) : la galette du choix de profil, l'étiquette à sa couleur ;
 * l'actif cerclé d'un fin anneau d'accent, les autres atténués.
 */
@Composable
fun ProfileDisc(profil: Profil, size: Dp, active: Boolean, modifier: Modifier = Modifier) {
    val color = parseColor(profil.color) ?: Rm.colors.accent
    val label = size * 0.40f
    // L'actif : un fin anneau d'accent autour du disque (pas de lueur colorée)
    Box(
        modifier.size(size).graphicsLayer { alpha = if (active) 1f else 0.55f }
            .then(if (active) Modifier.border(1.5.dp, Rm.colors.accent.copy(alpha = 0.8f), CircleShape).padding(4.dp) else Modifier.padding(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
        Box(
            Modifier.size(label).clip(CircleShape).background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.3f)))),
            contentAlignment = Alignment.Center,
        ) { ProfileFace(profil, label) }
    }
}

/** Contenu d'un avatar posé sur la couleur du profil : photo, icône choisie ou initiale, en blanc. */
@Composable
private fun ProfileFace(profil: Profil, size: Dp) {
    val context = LocalContext.current
    val avatar = profil.avatar
    val preset = profilePresetIcon(avatar)
    when {
        preset != null -> Icon(preset, null, tint = Color.White, modifier = Modifier.size(size * 0.42f))
        !avatar.isNullOrBlank() && avatar.startsWith("/") -> {
            val url = remember(profil.id, avatar) { context.app.store.current.serverUrl?.let { "$it/api/account/profils/${profil.id}/avatar" } }
            coil3.compose.SubcomposeAsyncImage(
                model = url, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { ProfileInitial(profil, size) },
            )
        }
        else -> ProfileInitial(profil, size)
    }
}

@Composable
private fun ProfileInitial(profil: Profil, size: Dp) {
    Text(
        profil.name.trim().firstOrNull()?.uppercase() ?: "?", color = Color.White,
        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.46f).sp, letterSpacing = (-0.04).em),
    )
}

/** Badge « Admin » : couronne et texte dorés sur un fond doré très atténué, en aplat. */
@Composable
private fun AdminBadge() {
    val gold = Color(0xFFE8C46A)
    Row(
        Modifier.clip(CircleShape).background(gold.copy(alpha = 0.12f)).padding(start = 8.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.WorkspacePremium, null, tint = gold, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(5.dp))
        Text("Admin", color = gold, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold))
    }
}

private fun isAdmin(role: String) = role.lowercase() in setOf("admin", "owner", "administrateur")

/**
 * Avatars proposés par le serveur (`preset:<icône>`, comme sur le bureau) : l'icône Material
 * la plus proche. `null` pour une photo, aucun avatar ou une icône inconnue.
 */
internal fun profilePresetIcon(avatar: String?): ImageVector? {
    if (avatar == null || !avatar.startsWith("preset:")) return null
    return when (avatar.removePrefix("preset:").substringAfter(':').removeSuffix("-duotone")) {
        "headphones" -> Icons.Rounded.Headphones
        "disc-3", "vinyl-record", "cassette-tape" -> Icons.Rounded.Album
        "music", "music-notes", "guitar" -> Icons.Rounded.MusicNote
        "mic", "microphone-stage" -> Icons.Rounded.Mic
        "piano", "piano-keys" -> Icons.Rounded.Piano
        "speaker", "speaker-hifi" -> Icons.Rounded.Speaker
        "audio-waveform", "waveform", "equalizer" -> Icons.Rounded.GraphicEq
        "radio" -> Icons.Rounded.Radio
        "star" -> Icons.Rounded.Star
        "moon" -> Icons.Rounded.DarkMode
        "metronome" -> Icons.Rounded.Timer
        else -> null
    }
}

@Composable
fun ProfileAvatar(profil: Profil?, modifier: Modifier = Modifier) {
    val color = parseColor(profil?.color) ?: Rm.colors.accent
    val context = LocalContext.current
    val avatarPath = profil?.avatar
    val preset = profilePresetIcon(avatarPath)
    if (preset != null) {
        Box(modifier.clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
            Icon(preset, null, tint = Color.White, modifier = Modifier.fillMaxSize(0.5f))
        }
    } else if (profil != null && !avatarPath.isNullOrBlank() && avatarPath.startsWith("/")) {
        val url = remember(profil.id, avatarPath) {
            context.app.store.current.serverUrl?.let { "$it/api/account/profils/${profil.id}/avatar" }
        }
        coil3.compose.SubcomposeAsyncImage(
            model = url, contentDescription = null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = modifier.clip(CircleShape),
            error = { Initial(profil, color, Modifier.fillMaxSize()) },
        )
    } else {
        Initial(profil, color, modifier)
    }
}

@Composable
private fun Initial(profil: Profil?, color: Color, modifier: Modifier) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.clip(CircleShape).background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) {
        val size = with(androidx.compose.ui.platform.LocalDensity.current) { (maxWidth * 0.42f).toSp() }
        Text(
            (profil?.name?.firstOrNull() ?: '?').uppercase(),
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = size,
        )
    }
}
