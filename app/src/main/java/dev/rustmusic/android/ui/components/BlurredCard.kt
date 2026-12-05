package dev.rustmusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily

/** Le voile de la carte floutée : léger à gauche, presque noir à droite, sous le texte. */
val BlurredCardVeil = listOf(Color(0x330A0C0B), Color(0x7A0A0C0B), Color(0xC70A0C0B))

/**
 * La grande carte de « Reprendre l'écoute » (accueil) et du meilleur résultat (recherche), comme
 * la 0.5 : la pochette [art] floutée en fond, un voile sombre [veil] qui s'épaissit vers la
 * droite, un liseré clair.
 */
@Composable
fun BlurredCard(
    art: String?,
    seed: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    veil: List<Color> = BlurredCardVeil,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF121614))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.12f))), shape)
            .clickable(onClickLabel = onClickLabel, onClick = onClick),
    ) {
        BlurredArtwork(art, seed, 36.dp, Modifier.matchParentSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f })
        Box(Modifier.matchParentSize().background(Brush.linearGradient(veil)))
        content()
    }
}

/**
 * Le haut d'une [BlurredCard] : l'image [art] (92 dp), puis le surtitre [kicker], le titre en grand
 * et [subtitle] (rien du tout s'il est nul).
 */
@Composable
fun BlurredCardHead(art: @Composable (Modifier) -> Unit, kicker: @Composable () -> Unit, title: String, subtitle: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        art(Modifier.size(92.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            kicker()
            Spacer(Modifier.height(6.dp))
            Text(
                title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 25.sp, letterSpacing = (-0.03).em),
            )
            if (subtitle != null) {
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Le bouton d'accent d'une [BlurredCard] : « Reprendre », « Écouter ». */
@Composable
fun BlurredCardButton(text: String, onClickLabel: String, onClick: () -> Unit) {
    val c = Rm.colors
    Row(
        Modifier.height(44.dp).clip(CircleShape).background(c.accent).clickable(onClickLabel = onClickLabel, onClick = onClick).padding(start = 14.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.PlayArrow, null, tint = c.onAccent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = c.onAccent, style = MaterialTheme.typography.labelLarge)
    }
}
