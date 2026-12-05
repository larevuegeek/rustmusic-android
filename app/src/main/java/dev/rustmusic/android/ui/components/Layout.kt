package dev.rustmusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.theme.Rm

// ─── Titres ───

/** Grand titre d'un écran racine, avec un élément éventuel à droite. */
@Composable
fun LargeTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

/** Titre de section, extra-gras et serré comme les titres de page, avec un lien « Tout voir » éventuel. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String = stringResource(R.string.comp_see_all), onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 28.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title, color = Rm.colors.label, modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, letterSpacing = (-0.03).em),
        )
        if (onSeeAll != null) {
            Text(
                action, color = Rm.colors.accentText, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onSeeAll).padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
    }
}

/**
 * Surtitre d'accent en petites capitales espacées (« À SUIVRE », « DISQUE 2 », « ARTISTE ») :
 * le labelSmall du thème en demi-gras. Les en-têtes d'affiche l'espacent davantage (0,16 em).
 */
@Composable
fun Overline(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Rm.colors.accentText,
    letterSpacing: TextUnit = 0.14.em,
    fontSize: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Text(
        text.uppercase(), color = color, modifier = modifier, maxLines = maxLines, overflow = overflow,
        style = MaterialTheme.typography.labelSmall.merge(TextStyle(fontSize = fontSize, fontWeight = FontWeight.SemiBold, letterSpacing = letterSpacing)),
    )
}

/** Libellé gris d'un groupe (« SUR CE RÉSEAU », « QUALITÉ D'ÉCOUTE ») : le labelSmall du thème tel quel. */
@Composable
fun GroupLabel(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Rm.colors.heading, modifier = modifier)
}

/** Le [GroupLabel] posé au-dessus d'une carte [Grouped] (réglages, éditeur de mix). */
@Composable
fun GroupHeader(text: String) {
    GroupLabel(text, Modifier.padding(start = 24.dp, top = 28.dp, bottom = 8.dp))
}

// ─── Listes groupées ───

@Composable
fun Separator(modifier: Modifier = Modifier, start: Dp = 20.dp) {
    HorizontalDivider(modifier.padding(start = start), thickness = 1.dp, color = Rm.colors.separator)
}

/** Carte arrondie pour les listes groupées (réglages, menus). */
@Composable
fun Grouped(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            // Tuile de verre validée : voile blanc translucide, liseré clair en haut
            .background(
                if (Rm.colors.isDark) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.065f), Color.White.copy(alpha = 0.035f)))
                else Brush.verticalGradient(listOf(Rm.colors.surface, Rm.colors.surface)),
            )
            .border(
                1.dp,
                if (Rm.colors.isDark) Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f)))
                else Brush.verticalGradient(listOf(Rm.colors.border, Rm.colors.border)),
                RoundedCornerShape(18.dp),
            ),
    ) { content() }
}
