package dev.rustmusic.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Profil
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily
import dev.rustmusic.android.ui.theme.parseColor

/** Avatar rond d'un profil (en-têtes, réglages) : icône choisie, photo, ou initiale sur sa couleur. */
@Composable
fun ProfileAvatar(profil: Profil?, modifier: Modifier = Modifier) {
    val color = parseColor(profil?.color) ?: Rm.colors.accent
    ProfileLook(
        profil,
        photo = modifier.clip(CircleShape),
        preset = { icon ->
            Box(modifier.clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.fillMaxSize(0.5f))
            }
        },
        initial = { inPhoto -> AvatarInitial(profil, color, if (inPhoto) Modifier.fillMaxSize() else modifier) },
    )
}

@Composable
private fun AvatarInitial(profil: Profil?, color: Color, modifier: Modifier) {
    BoxWithConstraints(
        modifier.clip(CircleShape).background(Brush.linearGradient(listOf(color, color.copy(alpha = 0.55f)))),
        contentAlignment = Alignment.Center,
    ) {
        val size = with(LocalDensity.current) { (maxWidth * 0.42f).toSp() }
        Text(
            firstGrapheme(profil?.name)?.uppercase() ?: "?",
            color = Color.White, fontWeight = FontWeight.Bold, fontSize = size,
        )
    }
}

/**
 * Le profil en petit disque (réglages) : la galette du choix de profil, l'étiquette à sa couleur ;
 * l'actif cerclé d'un fin anneau d'accent, les autres atténués.
 */
@Composable
fun ProfileDisc(profil: Profil, size: Dp, active: Boolean, modifier: Modifier = Modifier) {
    // L'actif : un fin anneau d'accent autour du disque (pas de lueur colorée)
    Box(
        modifier.size(size).graphicsLayer { alpha = if (active) 1f else 0.55f }
            .then(if (active) Modifier.border(1.5.dp, Rm.colors.accent.copy(alpha = 0.8f), CircleShape).padding(4.dp) else Modifier.padding(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
        ProfileLabel(profil, size * 0.40f)
    }
}

/** L'étiquette ronde d'un disque de profil : sa couleur en dégradé, et son visage ([ProfileFace]) dessus. */
@Composable
fun ProfileLabel(profil: Profil, size: Dp, modifier: Modifier = Modifier) {
    val color = parseColor(profil.color) ?: Rm.colors.accent
    Box(
        modifier.size(size).clip(CircleShape).background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.3f)))),
        contentAlignment = Alignment.Center,
    ) { ProfileFace(profil, size) }
}

/** Contenu d'un avatar posé sur la couleur du profil : photo, icône choisie ou initiale, en blanc. */
@Composable
fun ProfileFace(profil: Profil, size: Dp) {
    ProfileLook(
        profil,
        photo = Modifier.fillMaxSize(),
        preset = { icon -> Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.42f)) },
        initial = { FaceInitial(profil, size) },
    )
}

@Composable
private fun FaceInitial(profil: Profil, size: Dp) {
    Text(
        firstGrapheme(profil.name)?.uppercase() ?: "?", color = Color.White,
        style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.46f).sp, letterSpacing = (-0.04).em),
    )
}

/**
 * Ce que montre un profil, selon son avatar : l'icône choisie ([preset]), sa photo servie par le
 * serveur (modificateur [photo]), ou son initiale ; [initial] sert aussi de repli si la photo ne
 * charge pas (`inPhoto` vrai).
 */
@Composable
private fun ProfileLook(
    profil: Profil?,
    photo: Modifier,
    preset: @Composable (ImageVector) -> Unit,
    initial: @Composable (inPhoto: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val avatar = profil?.avatar
    val icon = profilePresetIcon(avatar)
    when {
        icon != null -> preset(icon)
        profil != null && !avatar.isNullOrBlank() && avatar.startsWith("/") -> {
            val url = remember(profil.id, avatar) { context.app.store.current.serverUrl?.let { "$it/api/account/profils/${profil.id}/avatar" } }
            SubcomposeAsyncImage(
                model = url, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = photo,
                error = { initial(true) },
            )
        }
        else -> initial(false)
    }
}

/**
 * Avatars proposés par le serveur (`preset:<icône>`, comme sur le bureau) : l'icône Material
 * la plus proche. `null` pour une photo, aucun avatar ou une icône inconnue.
 */
fun profilePresetIcon(avatar: String?): ImageVector? {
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
