package dev.rustmusic.android.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.TrackDetails
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.components.QualityBadge
import dev.rustmusic.android.ui.components.SizeStyle
import dev.rustmusic.android.ui.components.decimal
import dev.rustmusic.android.ui.components.formatBytes
import dev.rustmusic.android.ui.components.formatKhz
import dev.rustmusic.android.ui.components.formatTime
import dev.rustmusic.android.ui.components.kbps
import dev.rustmusic.android.ui.components.quality
import dev.rustmusic.android.ui.theme.MonoFamily

/** La fiche du morceau : qualité, fichier audio, tags, écoutes et emplacement, en tuiles de verre. */
@Composable
internal fun InfoPanel(track: Track, modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    // Tags du fichier (compositeur, commentaire, totaux…) et nom/taille, lus à part du catalogue
    // La réponse garde le chemin demandé : au changement de morceau, rien de l'ancien ne reste affiché
    val loaded by produceState<Pair<String, TrackDetails?>?>(null, track.path) { value = track.path to app.repository.trackDetails(track.path) }
    val details = loaded?.takeIf { it.first == track.path }?.second
    val tags = details?.tags
    val file = details?.file
    val format = (track.audioFormat ?: track.extension)?.removePrefix(".")?.uppercase()
    val resolution = listOfNotNull(
        track.bitsPerSample?.takeIf { it > 1 }?.let { "$it bit" },
        track.sampleRate?.let(::formatKhz)?.let { "$it kHz" },
    ).joinToString(" · ").ifEmpty { null }
    fun ofTotal(n: Int?, total: Int?) = n?.let { if (total != null && total >= it) "$it / $total" else "$it" }
    val technical = listOf(
        "Format" to format,
        "Résolution" to resolution,
        "Débit" to kbps(track.bitrate)?.let { "$it kb/s" },
        "Canaux" to track.channels?.let { when (it) { 1 -> "Mono"; 2 -> "Stéréo"; else -> "$it canaux" } },
        "Durée" to track.duration?.let { formatTime(it) },
        "Taille" to file?.size?.takeIf { it > 0 }?.let { formatBytes(it, SizeStyle.Megabytes) },
    )
    val about = listOf(
        "Titre" to track.title,
        "Artiste" to track.artist,
        "Artiste de l'album" to (tags?.albumArtist ?: track.albumArtist),
        "Album" to track.album,
        "Année" to (track.year ?: tags?.year)?.take(4),
        "Genre" to track.genre,
        "Piste" to ofTotal(track.trackNumber, tags?.totalTracks),
        "Disque" to ofTotal(track.discNumber, tags?.totalDiscs).takeIf { track.discNumber > 1 || (tags?.totalDiscs ?: 1) > 1 },
        "Compositeur" to tags?.composer?.takeIf { it.isNotBlank() },
        "Commentaire" to tags?.comment?.takeIf { it.isNotBlank() },
    )
    val listening = listOf(
        "Écoutes" to track.playCount.toString(),
        "Note" to track.rating?.takeIf { it > 0 }?.let { "★ ${decimal(it)} / 5" },
        "Favori" to if (track.favorite) "Oui" else null,
    )
    val folder = track.path.substringBeforeLast('/', "").ifBlank { null }
    val location = listOf(
        "Fichier" to (file?.filename ?: track.path.substringAfterLast('/')),
        "Dossier" to folder,
    )
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        track.quality()?.let { q ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp)) {
                QualityBadge(q, onDark = true)
                Spacer(Modifier.width(10.dp))
                Text(
                    when { q.hiRes -> "Haute résolution, au-delà de la qualité CD"; q.lossless -> "Sans perte, qualité CD"; else -> "Compressé" },
                    color = OnPlayer.copy(alpha = 0.7f), fontSize = 13.sp,
                )
            }
        }
        InfoGroup("Fichier audio", technical, mono = true)
        Spacer(Modifier.height(14.dp))
        InfoGroup("Morceau", about, mono = false)
        Spacer(Modifier.height(14.dp))
        InfoGroup("Écoute", listening, mono = false)
        Spacer(Modifier.height(14.dp))
        InfoGroup("Emplacement", location, mono = true, lines = 4)
        Spacer(Modifier.height(10.dp))
    }
}

/** Un groupe de la fiche : surtitre, puis libellé et valeur par ligne (les valeurs absentes sont omises). */
@Composable
private fun InfoGroup(title: String, rows: List<Pair<String, String?>>, mono: Boolean, lines: Int = 2) {
    val shown = rows.filter { it.second != null }
    if (shown.isEmpty()) return
    Overline(title)
    Spacer(Modifier.height(8.dp))
    // Tuile de verre, comme les cartes de l'app
    val shape = RoundedCornerShape(18.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.04f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.03f))), shape),
    ) {
        shown.forEachIndexed { i, (label, value) ->
            if (i > 0) Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(1.dp).background(OnPlayer.copy(alpha = 0.07f)))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                // Le libellé garde sa largeur ; la valeur prend le reste et passe à la ligne si besoin
                Text(label, color = OnPlayer.copy(alpha = 0.6f), fontSize = 14.sp, maxLines = 1, softWrap = false)
                Text(
                    value!!, color = OnPlayer, fontSize = if (mono) 13.sp else 14.sp, fontFamily = if (mono) MonoFamily else null,
                    textAlign = TextAlign.End, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 16.dp),
                )
            }
        }
    }
}
