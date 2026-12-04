package dev.rustmusic.android.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Artist
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm
import kotlin.math.abs

// ─── Images ───

/** Teinte stable tirée d'un texte (pochettes absentes, mix). */
fun hueOf(text: String): Float = (abs(text.lowercase().hashCode()) % 360).toFloat()

@Composable
fun PlaceholderArt(seed: String, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.MusicNote) {
    val hue = remember(seed) { hueOf(seed) }
    Box(
        modifier.background(
            Brush.linearGradient(listOf(Color.hsv(hue, 0.35f, 0.42f), Color.hsv((hue + 40) % 360, 0.45f, 0.22f)))
        ),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val letters = remember(seed, icon) { if (icon == Icons.Rounded.Person) initialsOf(seed) else "" }
            if (letters.isNotEmpty()) {
                // Artiste sans portrait : monogramme
                val size = with(androidx.compose.ui.platform.LocalDensity.current) { (maxWidth * 0.38f).toSp() }
                Text(letters, color = Color.White.copy(alpha = 0.92f), fontSize = size, fontWeight = FontWeight.SemiBold, maxLines = 1)
            } else {
                Icon(icon, null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(maxWidth * 0.36f))
            }
        }
    }
}

/** Initiales d'un nom d'artiste : « Neon Tides » → « NT », « Björk » → « B ». */
fun initialsOf(name: String): String = name
    .split(' ', '-', '_', '&', '/')
    .filter { w -> w.firstOrNull()?.isLetterOrDigit() == true && w.lowercase() !in setOf("the", "les", "le", "la") }
    .take(2)
    .joinToString("") { it.first().uppercase() }
    .ifEmpty { name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "" }

/** Pochette (ou portrait) servie par le serveur, avec un repli coloré. */
@Composable
fun Artwork(
    path: String?,
    seed: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    full: Boolean = false,
    icon: ImageVector = Icons.Rounded.MusicNote,
) {
    val context = LocalContext.current
    val url = remember(path, full) { context.app.client.coverUrl(path, full) }
    val clipped = modifier.clip(shape)
    if (url == null) {
        PlaceholderArt(seed, clipped, icon)
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = clipped.background(Rm.colors.surface),
            error = { PlaceholderArt(seed, Modifier.fillMaxSize(), icon) },
            loading = { Box(Modifier.fillMaxSize().background(Rm.colors.surface)) },
        )
    }
}

/** Ombre portée des pochettes (comme la 0.5). */
fun Modifier.coverShadow(shape: Shape = RoundedCornerShape(10.dp), elevation: Dp = 10.dp): Modifier =
    this.shadow(elevation, shape, ambientColor = Color.Black, spotColor = Color.Black)

/** Mosaïque de 4 pochettes (playlists, genres). */
@Composable
fun Mosaic(covers: List<String>, seed: String, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(10.dp), icon: ImageVector = Icons.Rounded.MusicNote) {
    val distinct = covers.distinct()
    if (distinct.size < 4) {
        Artwork(distinct.firstOrNull(), seed, modifier, shape, full = true, icon = icon)
        return
    }
    Column(modifier.clip(shape)) {
        for (row in 0 until 2) {
            Row(Modifier.weight(1f)) {
                for (col in 0 until 2) {
                    Artwork(distinct[row * 2 + col], seed, Modifier.weight(1f).fillMaxSize(), RoundedCornerShape(0.dp))
                }
            }
        }
    }
}

// ─── Qualité ───

data class Quality(val label: String, val hiRes: Boolean, val lossless: Boolean)

private val LOSSLESS = setOf("flac", "alac", "wav", "aiff", "aif", "ape", "wv", "wavpack", "tta", "dsf", "dff", "dsd", "iso")

private fun khz(rate: Int): String? =
    if (rate > 0) (rate / 1000.0).let { if (it % 1.0 == 0.0) it.toInt().toString() else "%.1f".format(it) } else null

fun quality(format: String?, bits: Number?, rate: Number?): Quality? {
    val f = format?.lowercase()?.removePrefix(".")
    val b = bits?.toInt() ?: 0
    val r = rate?.toInt() ?: 0
    val dsd = f in setOf("dsf", "dff", "dsd", "iso") || b == 1
    if (dsd) return Quality("DSD", hiRes = true, lossless = true)
    val hiRes = b > 16 || r > 48000
    val lossless = f in LOSSLESS || hiRes
    val k = khz(r)
    return when {
        hiRes -> Quality("Hi-Res${if (b > 0 && k != null) " $b/$k" else ""}", true, true)
        lossless -> Quality("Lossless", false, true)
        f != null -> Quality(f.uppercase(), false, false)
        else -> null
    }
}

fun Track.quality(): Quality? = quality(audioFormat ?: extension, bitsPerSample, sampleRate)
fun Album.quality(): Quality? = if ((maxBits ?: 0) > 16 || (maxSampleRate ?: 0) > 48000) quality("flac", maxBits, maxSampleRate) else null

/** « FLAC · 24 bit · 96 kHz » : la ligne technique du lecteur et des albums. */
fun Track.qualityLine(): String? {
    val f = (audioFormat ?: extension)?.removePrefix(".")?.uppercase()
    val parts = listOfNotNull(
        f,
        bitsPerSample?.takeIf { it > 1 }?.let { "$it bit" },
        sampleRate?.let { khz(it) }?.let { "$it kHz" },
    )
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

fun Album.qualityLine(): String? {
    if ((maxBits ?: 0L) == 0L && (maxSampleRate ?: 0L) == 0L) return null
    return listOfNotNull(
        maxBits?.takeIf { it > 0 }?.let { "$it bit" },
        maxSampleRate?.toInt()?.let { khz(it) }?.let { "$it kHz" },
    ).joinToString(" · ").ifEmpty { null }
}

/** Badge de qualité : or pour le Hi-Res, vert pour le sans perte, neutre sinon. */
@Composable
fun QualityBadge(q: Quality?, modifier: Modifier = Modifier, onDark: Boolean = false, text: String? = null) {
    if (q == null) return
    val c = Rm.colors
    val (fg, bg, bd) = when {
        onDark -> if (q.hiRes) Triple(Color(0xFFE8C46A), Color(0xFFE8C46A).copy(alpha = 0.12f), Color.Transparent) else Triple(Color.White.copy(alpha = 0.8f), Color.White.copy(alpha = 0.08f), Color.Transparent)
        q.hiRes -> Triple(c.gold, c.goldBg, c.goldBorder)
        q.lossless -> Triple(c.lossless, c.losslessBg, c.accentBorder)
        else -> Triple(c.secondary, c.surface, c.borderStrong)
    }
    Text(
        (text ?: q.label).uppercase(),
        style = MonoStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.06.em),
        color = fg, maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, bd, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/** Petit badge « HI-RES » des cartes. */
/**
 * Étiquette de format plate (sans bordure) : or « 24/96 » pour le Hi-Res, vert « FLAC » pour le
 * sans perte, neutre « MP3 320 » (format et débit) pour le compressé.
 */
@Composable
fun FormatTag(track: Track, modifier: Modifier = Modifier) {
    val c = Rm.colors
    val q = track.quality()
    val format = (track.audioFormat ?: track.extension)?.removePrefix(".")?.uppercase() ?: return
    val kbps = track.bitrate?.takeIf { it > 0 }?.let { if (it > 10_000) it / 1000 else it }
    val (text, fg, bg) = when {
        q?.hiRes == true && q.label == "DSD" -> Triple("DSD", c.gold, c.goldBg)
        q?.hiRes == true -> Triple(
            listOfNotNull(track.bitsPerSample?.takeIf { it > 1 }?.toString(), track.sampleRate?.let { khz(it) }).joinToString("/").ifEmpty { "HI-RES" },
            c.gold, c.goldBg,
        )
        q?.lossless == true -> Triple(format, c.lossless, c.losslessBg)
        else -> Triple(listOfNotNull(format, kbps?.toString()).joinToString(" "), c.secondary, c.label.copy(alpha = 0.07f))
    }
    Text(
        text, maxLines = 1, color = fg,
        style = MonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em),
        modifier = modifier.clip(RoundedCornerShape(5.dp)).background(bg).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

/** Étiquette plate d'un album ou d'un morceau Hi-Res : or « 24/96 » (ou « DSD »), rien sinon. */
@Composable
fun QualityTag(q: Quality?, modifier: Modifier = Modifier) {
    if (q?.hiRes != true) return
    val c = Rm.colors
    val text = if (q.label == "DSD") "DSD" else q.label.removePrefix("Hi-Res").trim().ifEmpty { "HI-RES" }
    Text(
        text, maxLines = 1, color = c.gold,
        style = MonoStyle.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.04.em),
        modifier = modifier.clip(RoundedCornerShape(5.dp)).background(c.goldBg).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

@Composable
fun HiResTag(modifier: Modifier = Modifier) {
    Text(
        "HI-RES",
        style = MonoStyle.copy(fontSize = 9.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.06.em),
        color = Rm.colors.gold, maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Rm.colors.goldBg)
            .border(1.dp, Rm.colors.goldBorder, RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

// ─── Textes et mise en page ───

fun formatTime(seconds: Double?): String {
    val total = (seconds ?: 0.0).toLong().coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatLongDuration(seconds: Double): String {
    val minutes = (seconds / 60).toInt()
    return if (minutes >= 60) "${minutes / 60} h ${minutes % 60} min" else "$minutes min"
}

/** « 10 638 titres » : le nombre groupé par milliers (espace insécable fine), puis le mot accordé. */
fun plural(n: Long, one: String, many: String) =
    "${String.format(java.util.Locale.ROOT, "%,d", n).replace(',', ' ')} ${if (n > 1) many else one}"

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
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String = "Tout voir", onSeeAll: (() -> Unit)? = null) {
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

/** Libellé de groupe en petites capitales (« SUR CE RÉSEAU », « QUALITÉ D'ÉCOUTE »). */
@Composable
fun Overline(text: String, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Rm.colors.heading, modifier = modifier)
}

@Composable
fun CenteredProgress(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 80.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = Rm.colors.accent, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 72.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Oups", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(message, color = Rm.colors.secondary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(16.dp))
        GhostButton("Réessayer", Icons.Rounded.Refresh, onRetry)
    }
}

@Composable
fun EmptyState(title: String, message: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = Rm.colors.tertiary, modifier = Modifier.size(52.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(message, color = Rm.colors.secondary, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Le contenu d'un chargement : progression, erreur ou résultat. */
@Composable
fun <T> LoadContent(loaded: Loaded<T>, content: @Composable (T) -> Unit) {
    when (val s = loaded.state) {
        is Load.Loading -> CenteredProgress()
        is Load.Failed -> ErrorState(s.message, loaded.reload)
        is Load.Ok -> content(s.value)
    }
}

fun <T> LazyListScope.loadItems(loaded: Loaded<T>, content: LazyListScope.(T) -> Unit) {
    when (val s = loaded.state) {
        is Load.Loading -> item { CenteredProgress() }
        is Load.Failed -> item { ErrorState(s.message, loaded.reload) }
        is Load.Ok -> content(s.value)
    }
}

// ─── Boutons ───

/** Bouton principal : pilule pleine couleur d'accent. */
@Composable
fun PrimaryButton(
    text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier,
    enabled: Boolean = true, busy: Boolean = false, trailingIcon: ImageVector? = null,
) {
    val c = Rm.colors
    // Désactivé : bouton en verre (voile translucide, liseré fin, texte atténué) ; fondu vers l'accent quand il s'active
    val glass = if (c.isDark) Color.White else Color.Black
    val bg by animateColorAsState(if (enabled) c.accent else glass.copy(alpha = if (c.isDark) 0.06f else 0.04f), tween(220), label = "primaryBg")
    val fg by animateColorAsState(if (enabled) c.onAccent else glass.copy(alpha = if (c.isDark) 0.38f else 0.32f), tween(220), label = "primaryFg")
    val edge by animateColorAsState(if (enabled) Color.Transparent else glass.copy(alpha = if (c.isDark) 0.12f else 0.08f), tween(220), label = "primaryEdge")
    Row(
        modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, edge, CircleShape)
            .clickable(enabled = enabled && !busy, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
        } else {
            if (icon != null) {
                Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (trailingIcon != null) {
                Spacer(Modifier.width(8.dp))
                Icon(trailingIcon, null, tint = fg, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Bouton secondaire : contour fin, sans fond. */
@Composable
fun GhostButton(text: String, icon: ImageVector?, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Rm.colors.label) {
    Row(
        modifier
            .height(50.dp)
            .clip(CircleShape)
            .border(1.dp, Rm.colors.borderStrong, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = tint, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Bouton rond à contour (favori, épingler, modifier). */
@Composable
fun RoundGhostButton(icon: ImageVector, description: String, onClick: () -> Unit, tint: Color = Rm.colors.label, size: Dp = 50.dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.dp, Rm.colors.borderStrong, CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(22.dp)) }
}

/** « Lire » + « Aléatoire » (+ un bouton rond en option). */
@Composable
fun PlayShuffleRow(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    playLabel: String = "Lire",
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryButton(playLabel, Icons.Rounded.PlayArrow, onPlay, Modifier.weight(1f))
        GhostButton("Aléatoire", Icons.Rounded.Shuffle, onShuffle, Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

@Deprecated("Utiliser PrimaryButton ou GhostButton")
@Composable
fun PillButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) =
    GhostButton(text, icon, onClick, modifier)

/** Puce de filtre : active en accent doux, comme la 0.5. */
@Composable
fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    Box(
        modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) c.accentSoft else c.surface)
            .border(1.dp, if (selected) c.accentBorder else c.border, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) c.accentText else c.soft, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/**
 * Contrôle segmenté en verre liquide, comme la barre d'onglets : capsule de verre et pastille
 * qui glisse sous le segment actif (texte d'accent).
 */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Rm.colors
    val shape = RoundedCornerShape(percent = 50)
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().height(46.dp).liquidGlass(null, shape, shadow = 10.dp).padding(4.dp),
    ) {
        val w = maxWidth / options.size.coerceAtLeast(1)
        val index = options.indexOf(selected)
        val x by androidx.compose.animation.core.animateDpAsState(
            w * index.coerceAtLeast(0), androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 420f), label = "segment",
        )
        if (index >= 0) Box(Modifier.offset(x = x).width(w).fillMaxHeight().glassPill(shape))
        Row(Modifier.fillMaxSize()) {
            options.forEach { o ->
                val active = o == selected
                val tint by androidx.compose.animation.animateColorAsState(if (active) c.accentText else c.label.copy(alpha = 0.72f), label = "segTint")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(shape)
                        .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null, role = Role.Tab) { onSelect(o) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label(o), color = tint, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

// ─── Cartes ───

@Composable
fun AlbumCard(
    title: String,
    subtitle: String?,
    cover: String?,
    modifier: Modifier = Modifier,
    width: Dp? = 150.dp,
    badge: Quality? = null,
    covers: List<String>? = null,
    onLongClick: (() -> Unit)? = null,
    /** Toujours visible après le sous-titre, qui se raccourcit à sa place. */
    year: Int? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .then(if (width != null) Modifier.width(width) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        val art = Modifier.fillMaxWidth().aspectRatio(1f).coverShadow()
        if (covers != null) Mosaic(covers, title, art)
        else Artwork(cover, title, art)
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
            if (subtitle != null) {
                Text(
                    subtitle, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
            }
            if (year != null) {
                Text(
                    (if (subtitle != null) " · " else "") + year, color = Rm.colors.secondary,
                    style = MaterialTheme.typography.bodySmall, maxLines = 1,
                )
            }
            if (badge?.hiRes == true) {
                Spacer(Modifier.width(6.dp))
                QualityTag(badge)
            }
        }
    }
}

@Composable
fun AlbumsRow(albums: List<Album>, onOpen: (Album) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(albums.size, key = { albums[it].id }) { i ->
            val a = albums[i]
            AlbumCard(a.title, a.year?.toString() ?: a.artist, a.cover, width = 140.dp, badge = a.quality()) { onOpen(a) }
        }
    }
}

@Composable
fun ArtistCircle(artist: Artist, modifier: Modifier = Modifier, size: Dp = 96.dp, onClick: () -> Unit) {
    Column(
        modifier.width(size).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Artwork(artist.thumbnailPath, artist.name, Modifier.size(size), CircleShape, icon = Icons.Rounded.Person)
        Spacer(Modifier.height(8.dp))
        Text(artist.name, style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

// ─── Morceaux ───

/**
 * Une ligne de morceau. [number] remplace la pochette (pages d'album) ; le morceau en cours
 * est signalé par un égaliseur animé et un fond d'accent doux.
 */
@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    number: Int? = null,
    showArtist: Boolean = true,
    showArtwork: Boolean = true,
    subtitle: String? = null,
    divider: Boolean = true,
    /** Ligne complète : « artiste · album · année », durée et format à droite. */
    details: Boolean = false,
    /** Étiquette Hi-Res sous le titre (inutile sur un album où tous les titres se valent). */
    showQuality: Boolean = true,
    /** Ajoute « Retirer de la playlist » au menu du titre. */
    onRemove: (() -> Unit)? = null,
) {
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val c = Rm.colors
    val playerState by context.app.player.state.collectAsStateWithLifecycle()
    val isCurrent = playerState.current?.id == track.id
    val liked by context.app.repository.liked.collectAsStateWithLifecycle()
    val alpha = if (track.isAvailable) 1f else 0.45f

    Column(modifier.fillMaxWidth().background(if (isCurrent && number != null) c.accentSoft else Color.Transparent)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .combinedClickable(onClick = onClick, onLongClick = { nav.trackMenu(track, onRemove) })
                .padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                number != null -> Box(Modifier.widthIn(min = 28.dp), contentAlignment = Alignment.CenterStart) {
                    if (isCurrent) NowPlayingBars(playerState.isPlaying, c.accent, Modifier.size(15.dp))
                    else Text("$number", color = c.secondary, style = MonoStyle.copy(fontSize = 13.sp))
                }
                showArtwork -> Box(Modifier.size(46.dp)) {
                    Artwork(track.thumbnailPath, track.album ?: track.title, Modifier.fillMaxSize(), RoundedCornerShape(6.dp))
                    if (isCurrent) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) {
                            NowPlayingBars(playerState.isPlaying, Color.White, Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = (if (isCurrent) c.accentText else c.label).copy(alpha = alpha),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val sub = subtitle ?: when {
                    details -> listOfNotNull(track.artist, track.album).joinToString(" · ").ifEmpty { null }
                    showArtist -> track.artist
                    else -> null
                }
                val q = track.quality()?.takeUnless { details || !showQuality }
                if (sub != null || q?.hiRes == true || (details && track.year != null)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                        if (sub != null) {
                            Text(
                                sub, color = c.secondary.copy(alpha = alpha),
                                style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        // L'année reste visible : c'est l'album qui se raccourcit
                        val year = track.year?.take(4)?.takeIf { details && it.isNotBlank() }
                        if (year != null) {
                            Text(
                                (if (sub != null) " · " else "") + year, color = c.secondary.copy(alpha = alpha),
                                style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            )
                        }
                        if (q?.hiRes == true) {
                            if (sub != null) Spacer(Modifier.width(6.dp))
                            QualityTag(q)
                        }
                    }
                }
            }
            if (track.path in liked) {
                Icon(Glyphs.Liked, "Aimé", tint = c.accentText, modifier = Modifier.padding(start = 6.dp).size(15.dp))
            }
            if (details) {
                Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.End) {
                    track.duration?.let { Text(formatTime(it), color = c.secondary, style = MonoStyle.copy(fontSize = 12.sp)) }
                    FormatTag(track, Modifier.padding(top = 4.dp))
                }
            } else track.duration?.let {
                Text(formatTime(it), color = c.secondary, style = MonoStyle, modifier = Modifier.padding(start = 8.dp))
            }
            IconButton(onClick = { nav.trackMenu(track, onRemove) }) {
                Icon(Icons.Rounded.MoreHoriz, "Plus d'options", tint = c.secondary)
            }
        }
        if (divider) HorizontalDivider(Modifier.padding(start = 20.dp), thickness = 1.dp, color = c.separator)
    }
}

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
