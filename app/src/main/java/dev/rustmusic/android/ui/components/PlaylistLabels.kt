package dev.rustmusic.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.vector.ImageVector
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Playlist
import dev.rustmusic.android.pluralStr
import dev.rustmusic.android.str

/** La nature d'une playlist : « Mix », « Playlist intelligente » ou « Playlist ». */
fun Playlist.kind(): String = when {
    isMix -> str(R.string.comp_playlist_kind_mix)
    isSmart -> str(R.string.comp_playlist_kind_smart)
    else -> str(R.string.comp_playlist_kind_playlist)
}

/**
 * Sous le nom d'une playlist : sa nature si elle se remplit seule, sinon son nombre de titres
 * (« Vide » sans titre, ou « 0 titre » si [sayEmpty] est faux, comme à l'accueil).
 */
fun Playlist.subtitle(sayEmpty: Boolean = true): String = when {
    isMix || isSmart -> kind()
    sayEmpty && trackCount == 0L -> str(R.string.comp_playlist_empty)
    else -> pluralStr(R.plurals.comp_tracks, trackCount)
}

/** L'icône d'une playlist sans pochette : des étincelles pour une intelligente, une liste sinon. */
fun Playlist.fallbackIcon(): ImageVector = if (isSmart) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.QueueMusic
