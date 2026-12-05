package dev.rustmusic.android.ui.library

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.data.DirEntry
import dev.rustmusic.android.data.FolderPreview
import dev.rustmusic.android.data.FolderView
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.components.Artwork
import dev.rustmusic.android.ui.components.ChoiceMenu
import dev.rustmusic.android.ui.components.EmptyState
import dev.rustmusic.android.ui.components.FormatTag
import dev.rustmusic.android.ui.components.TrackRow
import dev.rustmusic.android.ui.components.ViewToggle
import dev.rustmusic.android.ui.components.gridColumns
import dev.rustmusic.android.ui.components.gridRows
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.components.sortedByKey
import dev.rustmusic.android.ui.theme.Rm

/** Une étape du fil d'Ariane : son libellé et le chemin qu'elle ouvre (null : la racine). */
internal data class Crumb(val label: String, val path: String?)

/**
 * Le fil d'Ariane d'un dossier : « Dossiers » s'il y a plusieurs dossiers importés, puis le
 * dossier importé qui le contient, puis chaque sous-dossier jusqu'à lui.
 */
internal fun FolderView.crumbs(): List<Crumb> {
    val many = roots.size > 1
    val out = mutableListOf<Crumb>()
    if (many) out += Crumb(str(R.string.library_section_folders), null)
    val current = path ?: return out.ifEmpty { listOf(Crumb(str(R.string.library_section_folders), null)) }
    val base = roots.filter { current.startsWith(it) }.maxByOrNull { it.length } ?: return out + Crumb(current.lastSegment(), current)
    out += Crumb(base.lastSegment(), if (many) base else null)
    var i = base.length
    while (i < current.length) {
        while (i < current.length && current[i] in "/\\") i++
        if (i >= current.length) break
        var end = i
        while (end < current.length && current[end] !in "/\\") end++
        out += Crumb(current.substring(i, end), current.substring(0, end))
        i = end
    }
    return out
}

private fun String.lastSegment() = trimEnd('/', '\\').substringAfterLast('/').substringAfterLast('\\').ifEmpty { this }

/** Trois façons de montrer les sous-dossiers. */
internal enum class FolderMode(@StringRes val labelRes: Int) {
    Covers(R.string.library_folder_mode_covers), Plain(R.string.library_folder_mode_plain), Gallery(R.string.library_folder_mode_gallery),
}

internal enum class FolderSort(@StringRes val labelRes: Int) {
    Name(R.string.library_sort_name), Tracks(R.string.library_sort_track_count), Albums(R.string.library_sort_album_count), Quality(R.string.library_sort_quality),
}

/** Rang de qualité d'un dossier : DSD, puis profondeur, puis fréquence ; le compressé (sans profondeur) en dernier. */
private fun FolderPreview?.rank(): Long {
    if (this == null) return 0
    val dsd = quality(bestFormat, bestBits, bestRate)?.label == "DSD"
    return (if (dsd) 1_000_000_000L else 0L) + (bestBits ?: 0) * 1_000_000L + (bestRate ?: 0)
}

// Le plus grand d'abord, puis par nom
private val CountThenName = compareByDescending<Pair<Long, String>> { it.first }.thenBy { it.second }

internal fun List<DirEntry>.sortedFor(sort: FolderSort): List<DirEntry> = when (sort) {
    FolderSort.Name -> sortedByKey { it.name.lowercase() }
    FolderSort.Tracks -> sortedByKey(CountThenName) { (it.preview?.trackCount ?: 0L) to it.name.lowercase() }
    FolderSort.Albums -> sortedByKey(CountThenName) { (it.preview?.albumCount ?: 0L) to it.name.lowercase() }
    FolderSort.Quality -> sortedByKey(CountThenName) { it.preview.rank() to it.name.lowercase() }
}

/**
 * Fil d'Ariane avec Lire / Aléatoire du dossier entier à droite ; dessous, le tri, le compte et
 * les trois affichages (pochettes, liste simple, galerie).
 */
@Composable
internal fun FolderBar(
    view: FolderView, mode: FolderMode, onMode: (FolderMode) -> Unit, sort: FolderSort, onSort: (FolderSort) -> Unit,
    onOpen: (String?) -> Unit, onPlay: (shuffle: Boolean) -> Unit,
) {
    val c = Rm.colors
    val crumbs = view.crumbs()
    val scroll = rememberScrollState()
    LaunchedEffect(crumbs.size) { scroll.animateScrollTo(scroll.maxValue) }
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            if (crumbs.size > 1) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.library_parent_folder), role = Role.Button) { onOpen(crumbs[crumbs.size - 2].path) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.library_parent_folder), tint = c.label, modifier = Modifier.size(19.dp)) }
                Spacer(Modifier.width(2.dp))
            }
            Row(Modifier.weight(1f).horizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
                crumbs.forEachIndexed { i, crumb ->
                    val last = i == crumbs.lastIndex
                    if (i > 0) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondary.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    Text(
                        crumb.label, maxLines = 1, fontSize = 13.5.sp,
                        color = if (last) c.label else c.secondary,
                        fontWeight = if (last) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = !last) { onOpen(crumb.path) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }
            if (view.path != null) {
                Spacer(Modifier.width(8.dp))
                CompactPlayShuffle(
                    stringResource(R.string.library_play_folder), stringResource(R.string.library_shuffle_folder),
                    onPlay = { onPlay(false) }, onShuffle = { onPlay(true) },
                )
            }
        }
        val count = listOfNotNull(
            view.folders.size.takeIf { it > 0 }?.let { plural(R.plurals.library_folders, it) },
            view.tracks.size.takeIf { it > 0 }?.let { plural(R.plurals.library_songs, it) },
        ).joinToString(" · ")
        var menu by remember { mutableStateOf(false) }
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (view.folders.size > 1) Box {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { menu = true }.padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.SwapVert, null, tint = c.accentText, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(sort.labelRes), color = c.soft, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = c.secondary, modifier = Modifier.size(18.dp))
                }
                val sorts = FolderSort.entries.map { stringResource(it.labelRes) }
                ChoiceMenu(menu, stringResource(R.string.library_sort_by), sorts, sort.ordinal, onDismiss = { menu = false }) { i -> menu = false; onSort(FolderSort.entries[i]) }
            } else Spacer(Modifier.width(6.dp))
            Spacer(Modifier.weight(1f))
            Text(count, color = c.secondary, style = MaterialTheme.typography.bodySmall)
            if (view.folders.isNotEmpty()) {
                Spacer(Modifier.width(4.dp))
                ViewToggle(Icons.AutoMirrored.Rounded.ViewList, stringResource(FolderMode.Covers.labelRes), mode == FolderMode.Covers) { onMode(FolderMode.Covers) }
                ViewToggle(Icons.Rounded.ViewHeadline, stringResource(FolderMode.Plain.labelRes), mode == FolderMode.Plain) { onMode(FolderMode.Plain) }
                ViewToggle(Icons.Rounded.GridView, stringResource(FolderMode.Gallery.labelRes), mode == FolderMode.Gallery) { onMode(FolderMode.Gallery) }
            }
        }
    }
}

/**
 * Les sous-dossiers ([folders], déjà triés), dans l'affichage choisi, puis les morceaux du dossier
 * dans leur ordre.
 */
internal fun LazyListScope.folderItems(view: FolderView, folders: List<DirEntry>, mode: FolderMode, onOpen: (String) -> Unit, onPlayTrack: (Int) -> Unit) {
    when (mode) {
        FolderMode.Gallery -> gridRows(
            folders, gridColumns(2, 170.dp), key = { row -> "fg-" + row.joinToString { e -> e.path } },
            rowModifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp), spacing = 14.dp, contentType = "folder-cells",
        ) { e, cell -> FolderCard(e, cell) { onOpen(e.path) } }
        else -> items(folders.size, key = { "fd-" + folders[it].path }, contentType = { "folder-row" }) { i ->
            FolderRow(folders[i], covers = mode == FolderMode.Covers) { onOpen(folders[i].path) }
        }
    }
    if (view.tracks.isNotEmpty() && folders.isNotEmpty()) item(key = "ft-gap") { Spacer(Modifier.size(8.dp)) }
    items(view.tracks.size, key = { "ft-" + view.tracks[it].id + "#" + it }, contentType = { "track" }) { i ->
        TrackRow(view.tracks[i], onClick = { onPlayTrack(i) }, details = true, divider = false)
    }
    if (folders.isEmpty() && view.tracks.isEmpty()) {
        item { EmptyState(stringResource(R.string.library_empty_folder_title), stringResource(R.string.library_empty_folder_text), Icons.Rounded.PlayArrow) }
    }
}

@Composable
private fun FolderPreview?.counts(): String = listOfNotNull(
    this?.trackCount?.takeIf { it > 0 }?.let { plural(R.plurals.library_tracks, it) },
    this?.albumCount?.takeIf { it > 0 }?.let { plural(R.plurals.library_albums, it) },
).joinToString(" · ")

@Composable
private fun FolderQuality(p: FolderPreview?, modifier: Modifier = Modifier) {
    val format = p?.bestFormat ?: return
    FormatTag(Track(id = "", path = "", title = "", audioFormat = format, bitsPerSample = p.bestBits, sampleRate = p.bestRate), modifier)
}

/** Ligne de dossier : mosaïque de pochettes, ou simple icône de dossier (liste sans pochette). */
@Composable
private fun FolderRow(entry: DirEntry, covers: Boolean, onClick: () -> Unit) {
    val c = Rm.colors
    val p = entry.preview
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = if (covers) 8.dp else 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (covers) FolderArt(p, entry.name, Modifier.size(56.dp), RoundedCornerShape(10.dp))
        else Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(painterResource(R.drawable.ph_folder_duotone), null, tint = c.accentText, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, color = c.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = p.counts()
            if (sub.isNotEmpty()) Text(sub, color = c.secondary, fontSize = 12.5.sp, maxLines = 1)
        }
        FolderQuality(p, Modifier.padding(start = 8.dp))
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.secondary.copy(alpha = 0.7f), modifier = Modifier.padding(start = 6.dp).size(20.dp))
    }
}

/** Vignette de galerie : grande mosaïque carrée, le nom dessous, puis compte et qualité. */
@Composable
private fun FolderCard(entry: DirEntry, modifier: Modifier, onClick: () -> Unit) {
    val c = Rm.colors
    val p = entry.preview
    Column(modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)) {
        FolderArt(p, entry.name, Modifier.fillMaxWidth().aspectRatio(1f), RoundedCornerShape(14.dp), iconSize = 54.dp)
        Spacer(Modifier.size(8.dp))
        Text(entry.name, color = c.label, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(p.counts(), color = c.secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            FolderQuality(p, Modifier.padding(start = 6.dp))
        }
    }
}

/** Quatre pochettes en mosaïque, une seule s'il y en a moins, sinon l'icône de dossier. */
@Composable
private fun FolderArt(preview: FolderPreview?, seed: String, modifier: Modifier, shape: RoundedCornerShape, iconSize: Dp = 26.dp) {
    val covers = preview?.covers.orEmpty()
    val square = RoundedCornerShape(0.dp)
    Box(modifier.clip(shape).background(Color.White.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
        when {
            covers.size >= 4 -> Column(Modifier.fillMaxSize()) {
                for (r in 0..1) Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0..1) Artwork(covers[r * 2 + col], seed, Modifier.weight(1f).fillMaxHeight(), square)
                }
            }
            covers.isNotEmpty() -> Artwork(covers.first(), seed, Modifier.fillMaxSize(), square)
            else -> Icon(painterResource(R.drawable.ph_folder_duotone), null, tint = Rm.colors.label.copy(alpha = 0.75f), modifier = Modifier.size(iconSize))
        }
    }
}
