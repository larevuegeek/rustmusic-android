package dev.rustmusic.android.ui.onboarding

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NoPhotography
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

/** Côté de la fenêtre de visée. */
private val Frame = 256.dp
private val FrameRadius = 30.dp

/**
 * Page « Scanner le QR code » : caméra plein écran assombrie, fenêtre de visée nette avec équerres
 * vertes qui respirent et ligne de balayage ; lampe torche ; à la lecture d'un QR RustMusic,
 * les équerres se resserrent, une coche apparaît et l'appairage démarre.
 */
@Composable
internal fun ScanStep(state: OnboardingState, onCode: (Uri) -> Unit, onManual: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(hasPermission()) }
    var denied by remember { mutableStateOf(false) } // refus définitif : seuls les réglages peuvent rendre la caméra
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        denied = !ok && activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
    }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }
    // Retour des réglages Android : la permission a pu changer
    LifecycleResumeEffect(Unit) {
        granted = hasPermission()
        onPauseOrDispose { }
    }

    var unavailable by remember { mutableStateOf(false) }
    var torch by remember { mutableStateOf(false) }
    var hasTorch by remember { mutableStateOf(false) }
    var detected by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var lastRaw by remember { mutableStateOf<String?>(null) }
    var lastAt by remember { mutableLongStateOf(0L) }
    var hole by remember { mutableStateOf(Rect.Zero) }

    // L'appairage a échoué : on reprend la visée
    LaunchedEffect(state.busy, state.error) { if (!state.busy && state.error != null) detected = false }

    fun onRaw(raw: String) {
        if (detected || state.busy) return
        val now = SystemClock.elapsedRealtime()
        if (raw == lastRaw && now - lastAt < 2500) return // même code juste après une erreur : on ne boucle pas
        lastRaw = raw
        lastAt = now
        if (raw.startsWith("rustmusic://")) {
            detected = true
            localError = null
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            scope.launch {
                delay(450)
                onCode(Uri.parse(raw))
            }
        } else {
            localError = "Ce QR code ne vient pas d'un serveur RustMusic"
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
        }
    }

    val onCamera = granted && !unavailable
    Box(Modifier.fillMaxSize().background(if (onCamera) Color.Black else Color.Transparent)) {
        if (onCamera) {
            CameraPreview(
                torch = torch,
                paused = detected || state.busy,
                onRaw = ::onRaw,
                onTorchAvailable = { hasTorch = it },
                onUnavailable = { unavailable = true },
            )
            // Voile sombre percé à l'endroit de la fenêtre de visée
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                drawRect(Color.Black.copy(alpha = 0.62f))
                if (hole != Rect.Zero) {
                    drawRoundRect(Color.Black, hole.topLeft, hole.size, CornerRadius(FrameRadius.toPx()), blendMode = BlendMode.Clear)
                }
            }
        }

        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GlassCircle(Icons.AutoMirrored.Rounded.ArrowBack, "Retour", onCamera, onClick = onBack)
                Spacer(Modifier.weight(1f))
                if (onCamera && hasTorch) {
                    GlassCircle(if (torch) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff, "Lampe torche", onCamera, active = torch) { torch = !torch }
                }
            }
            Spacer(Modifier.weight(1f))

            if (onCamera) {
                Viewfinder(detected, Modifier.size(Frame).onGloballyPositioned { hole = it.boundsInRoot() })
                Spacer(Modifier.height(30.dp))
                Text("Scanner le QR code", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Visez le QR code de Réglages › Applications mobiles, sur l'interface web du serveur.",
                    color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 320.dp),
                )
                Spacer(Modifier.height(18.dp))
                Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) {
                    when {
                        state.busy -> StatusPill("Appairage en cours…", busy = true)
                        state.error != null -> StatusPill(state.error)
                        localError != null -> StatusPill(localError!!)
                    }
                }
            } else {
                CameraBlocked(
                    unavailable = unavailable,
                    denied = denied,
                    onAllow = {
                        if (denied) {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } else {
                            launcher.launch(Manifest.permission.CAMERA)
                        }
                    },
                )
            }

            Spacer(Modifier.weight(1f))
            GlassPill("Saisir un code à la place", Icons.Rounded.Keyboard, onCamera, onManual)
        }
    }
}

/** Fenêtre de visée : équerres vertes qui respirent, liseré de verre, ligne de balayage ; coche à la lecture. */
@Composable
private fun Viewfinder(detected: Boolean, modifier: Modifier) {
    val accent = Rm.colors.accent
    val onAccent = Rm.colors.onAccent
    val transition = rememberInfiniteTransition(label = "viewfinder")
    val sweep by transition.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sweep",
    )
    val breathe by transition.animateFloat(
        1f, 1.03f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe",
    )
    val lock by animateFloatAsState(if (detected) 1f else 0f, spring(dampingRatio = 0.55f), label = "lock")

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                val s = breathe + (0.95f - breathe) * lock
                scaleX = s
                scaleY = s
            },
        ) {
            val stroke = 4.dp.toPx()
            val radius = FrameRadius.toPx()
            val inset = stroke / 2
            val w = size.width
            val h = size.height
            // Liseré de verre et voile vert à la lecture
            drawRoundRect(
                Color.White.copy(alpha = 0.2f * (1f - lock)), Offset(inset, inset), Size(w - stroke, h - stroke),
                CornerRadius(radius), style = Stroke(1.dp.toPx()),
            )
            drawRoundRect(accent.copy(alpha = 0.22f * lock), cornerRadius = CornerRadius(radius))
            // Équerres
            val arm = 44.dp.toPx()
            val r = radius - inset
            val brackets = Path().apply {
                corner(inset, inset, 1f, 1f, r, arm)
                corner(w - inset, inset, -1f, 1f, r, arm)
                corner(inset, h - inset, 1f, -1f, r, arm)
                corner(w - inset, h - inset, -1f, -1f, r, arm)
            }
            drawPath(brackets, accent, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Ligne de balayage, avec un halo doux
            val fade = 1f - lock
            if (fade > 0f) {
                val y = h * (0.14f + 0.72f * sweep)
                val glow = 26.dp.toPx()
                val margin = radius * 0.7f
                drawRect(
                    Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.22f * fade), Color.Transparent), y - glow, y + glow),
                    Offset(margin, y - glow), Size(w - margin * 2, glow * 2),
                )
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = fade), Color.Transparent), margin, w - margin),
                    Offset(margin, y - 1.dp.toPx()), Size(w - margin * 2, 2.dp.toPx()),
                )
            }
        }
        if (lock > 0.01f) {
            Box(
                Modifier
                    .size(68.dp)
                    .graphicsLayer {
                        alpha = lock.coerceIn(0f, 1f)
                        val s = 0.5f + 0.5f * lock
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Check, null, tint = onAccent, modifier = Modifier.size(36.dp))
            }
        }
    }
}

/** Une équerre : bras vertical, coin arrondi, bras horizontal. [sx]/[sy] : sens vers l'intérieur du cadre. */
private fun Path.corner(x: Float, y: Float, sx: Float, sy: Float, radius: Float, arm: Float) {
    moveTo(x, y + sy * arm)
    lineTo(x, y + sy * radius)
    quadraticTo(x, y, x + sx * radius, y)
    lineTo(x + sx * arm, y)
}

/** Pas de caméra : permission refusée, ou aucun appareil utilisable. */
@Composable
private fun CameraBlocked(unavailable: Boolean, denied: Boolean, onAllow: () -> Unit) {
    val c = Rm.colors
    Column(Modifier.widthIn(max = 360.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassTile(72.dp, 22.dp) {
            Icon(Icons.Rounded.NoPhotography, null, tint = c.soft, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text(
            if (unavailable) "Caméra indisponible" else "Accès à la caméra",
            style = MaterialTheme.typography.headlineSmall, color = c.label, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (unavailable) "Aucune caméra utilisable sur cet appareil. Saisissez plutôt le code d'appairage."
            else "RustMusic n'utilise la caméra que pour lire le QR code de votre serveur.",
            color = c.secondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
        )
        if (!unavailable) {
            Spacer(Modifier.height(24.dp))
            PrimaryButton(
                if (denied) "Ouvrir les réglages" else "Autoriser la caméra",
                Icons.Rounded.PhotoCamera, onAllow, Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Bouton rond en verre (retour, lampe). Sur la caméra : verre sombre et icône blanche. */
@Composable
private fun GlassCircle(icon: ImageVector, label: String, onCamera: Boolean, active: Boolean = false, onClick: () -> Unit) {
    val ink = if (onCamera) Color.White else Rm.colors.label
    Box(
        Modifier
            .size(46.dp)
            .clip(CircleShape)
            .background(
                when {
                    active -> Color.White.copy(alpha = 0.92f)
                    onCamera -> Color.Black.copy(alpha = 0.38f)
                    else -> ink.copy(alpha = 0.06f)
                },
            )
            .border(1.dp, ink.copy(alpha = 0.16f), CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, tint = if (active) Color.Black else ink, modifier = Modifier.size(22.dp))
    }
}

/** Pilule en verre pour l'action secondaire du bas. */
@Composable
private fun GlassPill(text: String, icon: ImageVector, onCamera: Boolean, onClick: () -> Unit) {
    val ink = if (onCamera) Color.White else Rm.colors.label
    Row(
        Modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(if (onCamera) Color.Black.copy(alpha = 0.38f) else ink.copy(alpha = 0.06f))
            .border(1.dp, ink.copy(alpha = 0.18f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, color = ink, style = MaterialTheme.typography.labelLarge)
    }
}

/** Message d'état sous la visée : appairage en cours, ou erreur. */
@Composable
private fun StatusPill(text: String, busy: Boolean = false) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.5f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) CircularProgressIndicator(color = Rm.colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
        else Icon(Icons.Rounded.ErrorOutline, null, tint = Rm.colors.danger, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.White.copy(alpha = 0.92f), style = MaterialTheme.typography.bodySmall, maxLines = 2)
    }
}

/** Aperçu caméra (CameraX) analysé par ML Kit ; ne lit que les QR codes. */
@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPreview(
    torch: Boolean,
    paused: Boolean,
    onRaw: (String) -> Unit,
    onTorchAvailable: (Boolean) -> Unit,
    onUnavailable: () -> Unit,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val latestRaw by rememberUpdatedState(onRaw)
    val latestPaused by rememberUpdatedState(paused)
    var camera by remember { mutableStateOf<Camera?>(null) }

    DisposableEffect(owner) {
        val executor = Executors.newSingleThreadExecutor()
        val scanner = BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
        val future = ProcessCameraProvider.getInstance(context)
        var disposed = false
        future.addListener({
            if (disposed) return@addListener
            runCatching {
                val provider = future.get()
                val selector = when {
                    provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                    provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> error("Aucune caméra")
                }
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis.setAnalyzer(executor) { proxy ->
                    val image = proxy.image
                    if (image == null || latestPaused) {
                        proxy.close()
                        return@setAnalyzer
                    }
                    scanner.process(InputImage.fromMediaImage(image, proxy.imageInfo.rotationDegrees))
                        .addOnSuccessListener { codes -> codes.firstNotNullOfOrNull { it.rawValue }?.let { latestRaw(it) } }
                        .addOnCompleteListener { proxy.close() }
                }
                provider.unbindAll()
                val bound = provider.bindToLifecycle(owner, selector, preview, analysis)
                camera = bound
                onTorchAvailable(bound.cameraInfo.hasFlashUnit())
            }.onFailure { onUnavailable() }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            runCatching { if (future.isDone) future.get().unbindAll() }
            scanner.close()
            executor.shutdown()
        }
    }
    LaunchedEffect(camera, torch) { camera?.cameraControl?.enableTorch(torch) }
    AndroidView({ previewView }, Modifier.fillMaxSize())
}
