package dev.rustmusic.android.ui.detail

import dev.rustmusic.android.R
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.pluralStr
import dev.rustmusic.android.ui.components.SizeStyle
import dev.rustmusic.android.ui.components.formatBytes
import dev.rustmusic.android.ui.components.formatLongDuration

// Les lignes de chiffres sous le titre des pages.

/** « 24 titres · 1 h 32 min · 680 Mo » */
internal fun tracksMeta(tracks: List<Track>): String = listOfNotNull(
    pluralStr(R.plurals.browse_tracks, tracks.size.toLong()),
    formatLongDuration(tracks.sumOf { it.duration ?: 0.0 }),
    tracks.sumOf { it.fileSize ?: 0L }.takeIf { it > 0 }?.let { formatBytes(it, SizeStyle.File) },
).joinToString(" · ")

/** « 1991 – 2016 », ou l'année seule ; null sans année. */
internal fun yearRange(years: List<Int>): String? =
    years.takeIf { it.isNotEmpty() }?.let { y -> if (y.min() == y.max()) "${y.min()}" else "${y.min()} – ${y.max()}" }
