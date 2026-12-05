package dev.rustmusic.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.graphics.vector.ImageVector
import dev.rustmusic.android.data.Playlist

/** La nature d'une playlist : « Mix », « Playlist intelligente » ou « Playlist ». */
fun Playlist.kind(): String = when {
    isMix -> "Mix"
    isSmart -> "Playlist intelligente"
    else -> "Playlist"
}

/**
 * Sous le nom d'une playlist : sa nature si elle se remplit seule, sinon son nombre de titres
 * (« Vide » sans titre, ou « 0 titre » si [sayEmpty] est faux, comme à l'accueil).
 */
fun Playlist.subtitle(sayEmpty: Boolean = true): String = when {
    isMix || isSmart -> kind()
    sayEmpty && trackCount == 0L -> "Vide"
    else -> plural(trackCount, "titre", "titres")
}

/** L'icône d'une playlist sans pochette : des étincelles pour une intelligente, une liste sinon. */
fun Playlist.fallbackIcon(): ImageVector = if (isSmart) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.QueueMusic
