package dev.rustmusic.android.ui.components

import androidx.annotation.StringRes
import dev.rustmusic.android.R
import dev.rustmusic.android.data.Album
import dev.rustmusic.android.str
import java.text.Normalizer

/** Les tris d'une liste d'albums (bibliothèque, page d'un genre). */
enum class AlbumSort(@StringRes val labelRes: Int) {
    Recent(R.string.comp_sort_recent), Title(R.string.comp_sort_title), Artist(R.string.comp_sort_artist),
    Year(R.string.comp_sort_year), Quality(R.string.comp_sort_quality);

    /** Le nom du tri, dans la langue de l'app. */
    val label: String get() = str(labelRes)
}

// Lettre d'index puis nom (puis année) : « # » (chiffres, signes) avant « A »
private val LetterThenName = compareBy<Pair<Char, String>>({ it.first }, { it.second })
private val LetterNameYear = compareBy<Triple<Char, String, Int>>({ it.first }, { it.second }, { it.third })

/** La lettre d'un nom pour le tri : « # » passe avant « A ». */
private fun String.sortInitial(): Char = initial().let { if (it == '#') ' ' else it }

fun List<Album>.sortedFor(sort: AlbumSort): List<Album> = when (sort) {
    AlbumSort.Recent -> sortedByDescending { it.createdAt ?: "" }
    AlbumSort.Title -> sortedByKey(LetterThenName) { it.title.sortInitial() to it.title.lowercase() }
    AlbumSort.Artist -> sortedByKey(LetterNameYear) { Triple(it.artist.sortInitial(), it.artist.lowercase(), it.year ?: 0) }
    AlbumSort.Year -> sortedByDescending { it.year ?: 0 }
    // DSD d'abord, puis profondeur et fréquence ; à égalité, les plus récents
    AlbumSort.Quality -> sortedWith(
        compareByDescending<Album> { if (it.maxBits == 1L) 1 else 0 }
            .thenByDescending { it.maxBits ?: 0L }.thenByDescending { it.maxSampleRate ?: 0L }
            .thenByDescending { it.createdAt ?: "" },
    )
}

/** La lettre d'index d'un nom, sans accent (« É » → « E ») ; « # » pour un chiffre ou un signe. */
fun String.initial(): Char = trim().firstOrNull()?.let {
    Normalizer.normalize(it.toString(), Normalizer.Form.NFD).first().uppercaseChar()
}?.takeIf { it in 'A'..'Z' } ?: '#'

/**
 * Trié selon [comparator] appliqué à une clé calculée une seule fois par élément (minuscules,
 * lettre sans accent…), pas à chaque comparaison. Tri stable : même ordre qu'un `sortedWith` sur
 * la clé.
 */
fun <T, K> List<T>.sortedByKey(comparator: Comparator<in K>, key: (T) -> K): List<T> {
    if (size < 2) return toList()
    return map { it to key(it) }.sortedWith { a, b -> comparator.compare(a.second, b.second) }.map { it.first }
}

/** [sortedByKey] dans l'ordre naturel de la clé, comme `sortedBy`. */
fun <T, K : Comparable<K>> List<T>.sortedByKey(key: (T) -> K): List<T> = sortedByKey(naturalOrder(), key)
