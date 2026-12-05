package dev.rustmusic.android.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.components.ContentWidth
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily

/**
 * L'en-tête des grands écrans, en affiche : sur le fond [backdrop], le titre en très grand à gauche
 * avec [details] dessous, et l'image [art] à droite. [artTrail] : la place laissée à droite de
 * l'image (le disque qui sort de la pochette).
 */
@Composable
internal fun PosterHeader(
    kicker: String?,
    title: String,
    backdrop: @Composable (Modifier) -> Unit,
    art: @Composable () -> Unit,
    artTrail: Dp = 0.dp,
    details: @Composable ColumnScope.() -> Unit,
) {
    val c = Rm.colors
    Box(Modifier.fillMaxWidth()) {
        backdrop(Modifier.matchParentSize())
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 64.dp, start = 36.dp, end = 36.dp, bottom = 30.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f).padding(end = 36.dp)) {
                if (kicker != null) {
                    Text(
                        kicker.uppercase(), color = c.accentText,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.16.em),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                val long = title.length > 36
                Text(
                    title, color = c.label, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold,
                        fontSize = if (long) 38.sp else 52.sp, lineHeight = if (long) 42.sp else 56.sp,
                        letterSpacing = (-0.035).em,
                    ),
                )
                details()
            }
            art()
            if (artTrail > 0.dp) Spacer(Modifier.width(artTrail))
        }
    }
}

/**
 * L'en-tête des téléphones, contrepartie étroite de [PosterHeader] : sur le fond [backdrop], l'image
 * [art] centrée, le surtitre [kicker] (précédé de [kickerIcon]), le titre en grand et [details].
 * Le titre passe de [titleSize] à [longTitleSize] au-delà de [longAfter] caractères.
 */
@Composable
internal fun DetailHero(
    kicker: String?,
    title: String,
    backdrop: @Composable (Modifier) -> Unit,
    art: @Composable () -> Unit,
    titleSize: TextUnit,
    longTitleSize: TextUnit,
    longAfter: Int,
    titleLines: Int,
    artGap: Dp = 26.dp,
    kickerIcon: (@Composable () -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit,
) {
    val c = Rm.colors
    Box(Modifier.fillMaxWidth()) {
        backdrop(Modifier.matchParentSize())
        Column(
            Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            art()
            Spacer(Modifier.height(artGap))
            if (kicker != null) {
                if (kickerIcon != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        kickerIcon()
                        Overline(kicker, letterSpacing = 0.16.em)
                    }
                } else Overline(kicker, letterSpacing = 0.16.em)
                Spacer(Modifier.height(6.dp))
            }
            val size = if (title.length > longAfter) longTitleSize else titleSize
            Text(
                title, color = c.label, textAlign = TextAlign.Center, maxLines = titleLines, overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold,
                    fontSize = size, lineHeight = (size.value + 4).sp, letterSpacing = (-0.03).em,
                ),
            )
            details()
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Lire et Aléatoire, à leur taille plutôt que sur toute la largeur. */
@Composable
internal fun PosterButtons(onPlay: () -> Unit, onShuffle: () -> Unit) {
    Spacer(Modifier.height(24.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PrimaryButton(stringResource(R.string.browse_play), Icons.Rounded.PlayArrow, onPlay, Modifier.width(172.dp))
        GlassButton(stringResource(R.string.browse_shuffle), Icons.Rounded.Shuffle, Modifier.width(172.dp), onShuffle)
    }
}

/** Au-delà, une liste sur deux colonnes obligerait à remonter tout en haut pour lire la seconde. */
internal const val BookletMax = 30

/**
 * Deux colonnes de titres seulement quand chacune garde la place d'un titre entier (tablette à
 * l'horizontale) et que la liste reste courte.
 */
internal fun useBooklet(count: Int): Boolean = ContentWidth.value >= 1000.dp && count <= BookletMax

/**
 * [count] titres sur deux colonnes qui se lisent de haut en bas, comme dans un livret de CD :
 * la première moitié à gauche, la seconde à droite. [row] reçoit la position du titre et son
 * Modifier, et [last] dit si c'est le dernier titre de sa colonne (sans filet dessous).
 */
internal fun LazyListScope.booklet(
    count: Int,
    key: (Int) -> Any,
    row: @Composable (index: Int, modifier: Modifier, last: Boolean) -> Unit,
) {
    val half = (count + 1) / 2
    items(half, key = { "pair-" + key(it) }) { r ->
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            row(r, Modifier.weight(1f), r == half - 1)
            if (r + half < count) row(r + half, Modifier.weight(1f), r + half == count - 1)
            else Spacer(Modifier.weight(1f))
        }
    }
}
