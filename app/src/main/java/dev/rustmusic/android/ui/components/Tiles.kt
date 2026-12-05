package dev.rustmusic.android.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Genre
import dev.rustmusic.android.data.GenreMix
import dev.rustmusic.android.plural
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily

// ─── Genres ───

/**
 * La tuile de genre validée (accueil, bibliothèque, recherche) : fond sombre teinté, icône duotone
 * du bureau, et trois vraies pochettes du genre en éventail dans le coin, comme des disques posés
 * sur une table.
 */
@Composable
fun GenreTile(name: String, subtitle: String, covers: List<String>, modifier: Modifier, onClick: () -> Unit) {
    val genre = remember(name) { GenreMix(name) }
    val hue = remember(genre.name) { hueOf(genre.name) }
    val shape = RoundedCornerShape(20.dp)
    val glow = Color.hsv(hue, 0.7f, 0.62f)
    val ink = Color.hsv(hue, 0.30f, 0.95f)
    Box(
        modifier
            .height(124.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color.hsv(hue, 0.42f, 0.24f), Color.hsv(hue, 0.35f, 0.09f)), start = Offset.Zero, end = Offset(0f, Float.POSITIVE_INFINITY)))
            .drawBehind {
                val r = size.width * 0.9f
                drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.38f), Color.Transparent), Offset(size.width, size.height), r), r, Offset(size.width, size.height))
            }
            .clickable(onClick = onClick),
    ) {
        // L'icône du genre comme sur le bureau : Phosphor duotone, pleine, couleur pastel du genre,
        // inclinée, dans le coin supérieur droit, avec une lueur teintée derrière
        val iconRes = remember(genre.name) { genreIconRes(genre.name) }
        val iconModifier = Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-10).dp).size(74.dp).graphicsLayer { rotationZ = -12f }
        GlowIcon(iconRes, glow.copy(alpha = 0.55f), radius = 14.dp, side = 74.dp, modifier = iconModifier)
        Icon(painterResource(iconRes), null, tint = Color.hsv(hue, 0.30f, 0.96f), modifier = iconModifier)
        if (covers.isNotEmpty()) {
            // Éventail : de gauche à droite, la dernière posée par-dessus ; ombre portée sous chacune
            val fan = listOf(Triple((-58).dp, 36.dp, -14f), Triple(6.dp, 42.dp, 16f), Triple((-24).dp, 24.dp, 2f))
            val cover = RoundedCornerShape(9.dp)
            covers.take(3).forEachIndexed { i, path ->
                val (x, y, angle) = fan[i]
                Artwork(
                    path, genre.name,
                    Modifier.align(Alignment.BottomEnd).offset(x = x, y = y).size(80.dp)
                        .graphicsLayer { rotationZ = angle }
                        .shadow(12.dp, cover, ambientColor = Color.Black, spotColor = Color.Black)
                        .border(0.5.dp, Color.White.copy(alpha = 0.10f), cover),
                    cover,
                )
            }
        }
        Box(Modifier.matchParentSize().border(1.dp, Brush.verticalGradient(listOf(ink.copy(alpha = 0.20f), ink.copy(alpha = 0.04f))), shape))
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, top = 13.dp, end = 58.dp)) {
            // Un mot seul reste sur une ligne et rétrécit au besoin, sans se couper
            BasicText(
                genre.name,
                style = TextStyle(color = Color.White, fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, lineHeight = 1.15.em, letterSpacing = (-0.02).em),
                maxLines = if (' ' in genre.name.trim()) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = 17.sp),
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = ink.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

/** Les genres en tuiles, deux colonnes sur un téléphone, dans une LazyColumn (bibliothèque, recherche). */
fun LazyListScope.genreGrid(genres: List<Genre>, onOpen: (Genre) -> Unit) {
    gridRows(
        genres, gridColumns(2, 260.dp), key = { row -> "g-" + row.joinToString { g -> g.name } },
        rowModifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp), spacing = 12.dp, contentType = "genre-cells",
    ) { g, cell ->
        GenreTile(g.name, plural(R.plurals.comp_albums, g.totalAlbums), g.covers, cell) { onOpen(g) }
    }
}

// ─── Playlists ───

/**
 * La pochette de playlist validée (accueil, bibliothèque) : la pochette (mosaïque ou couleur de la
 * playlist) et le vinyle qui dépasse sur la droite, étiquette à la couleur de la playlist ; le
 * disque sort un peu plus quand on appuie. [sleeve] : côté de la pochette ; la carte fait ~1,45
 * fois cette largeur avec le disque.
 */
@Composable
fun PlaylistSleeve(
    name: String, subtitle: String, color: Color, covers: List<String>,
    modifier: Modifier = Modifier, sleeve: Dp = 132.dp, icon: ImageVector = Icons.AutoMirrored.Rounded.QueueMusic, onClick: () -> Unit,
) {
    val c = Rm.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val slide by animateDpAsState(if (pressed) sleeve * 0.53f else sleeve * 0.41f, label = "slide")
    val sleeveShape = RoundedCornerShape(6.dp)
    Column(modifier.width(sleeve * 1.45f).clickable(interaction, indication = null, onClick = onClick)) {
        Box(Modifier.height(sleeve).fillMaxWidth()) {
            Box(Modifier.offset(x = slide).size(sleeve - 6.dp).align(Alignment.CenterStart), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) { drawVinylDisc() }
                Box(Modifier.size((sleeve - 6.dp) * 0.36f).clip(CircleShape).background(Brush.linearGradient(listOf(color, lerp(color, Color.Black, 0.35f)))))
                Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF0A0B0B)))
            }
            Box(Modifier.size(sleeve).coverShadow(sleeveShape, 14.dp).clip(sleeveShape)) {
                if (covers.isNotEmpty()) {
                    Mosaic(covers, name, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                } else {
                    Box(
                        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(lerp(color, Color.Black, 0.15f), lerp(color, Color.Black, 0.65f)))),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(sleeve / 3)) }
                }
                // Reflet de carton glacé
                Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent))))
                Box(Modifier.fillMaxSize().border(1.dp, Color.White.copy(alpha = 0.08f), sleeveShape))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(name, color = c.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(sleeve))
        Text(subtitle, color = c.secondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}
