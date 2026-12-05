package dev.rustmusic.android.data

import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import dev.rustmusic.android.R
import dev.rustmusic.android.RustMusicApp
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.components.formatCount
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlin.random.Random

// Le catalogue des mix, partagé par l'app (accueil, onglet Mix) et Android Auto.

data class Mix(
    val kind: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val genre: String? = null,
    val decade: Int? = null,
    val hue: Float,
    /** Pochettes à montrer sur la carte (4 pour une mosaïque). */
    val covers: List<String> = emptyList(),
    /** Un de vos mix (« perso ») : sa playlist auto. */
    val playlist: Long? = null,
)

/** Clé d'un mix : sa recette (type, genre, décennie). */
val Mix.key: String get() = "$kind:${genre.orEmpty()}:${decade ?: ""}:${playlist ?: ""}"

private fun today(): Int = (System.currentTimeMillis() / 86_400_000L).toInt()

/**
 * Les textes des mix : ceux de l'app ([App], dans sa langue). Les tests JVM, sans ressources
 * Android, en passent d'autres aux fonctions du catalogue.
 */
interface MixTexts {
    fun text(@StringRes id: Int, vararg args: Any): String
    /** « 40 titres » : le nombre groupé par milliers (`%1$s`), puis les éventuels [args] (`%2$`…). */
    fun count(@PluralsRes id: Int, n: Long, vararg args: Any): String

    object App : MixTexts {
        override fun text(id: Int, vararg args: Any) = str(id, *args)
        override fun count(id: Int, n: Long, vararg args: Any): String =
            RustMusicApp.instance.resources.getQuantityString(id, n.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(), formatCount(n), *args)
    }
}

/**
 * Les trois mix fixes : redécouvrir, Hi-Res, au hasard. L'onglet Mix étiquette le Hi-Res
 * « QUALITÉ STUDIO » ; l'accueil et Android Auto, « 24 BIT + ».
 */
val FixedMixes: List<Mix> get() = listOf(
    Mix("oublies", str(R.string.core_mix_forgotten_title), str(R.string.core_mix_forgotten_subtitle), str(R.string.core_mix_forgotten_tag), hue = 195f),
    Mix("hires", "Hi-Res", str(R.string.core_mix_hires_subtitle), str(R.string.core_mix_hires_tag), hue = 40f),
    Mix("hasard", str(R.string.core_mix_shuffle_title), str(R.string.core_mix_shuffle_subtitle), str(R.string.core_mix_shuffle_tag), hue = 280f),
)

/** Les trois mix fixes, avec les pochettes de leur tirage (gardé en cache pour la lecture). */
suspend fun Repository.featuredMixes(): List<Mix> = coroutineScope {
    FixedMixes.map { m ->
        async {
            val tracks = catching { mix(m.kind) }.getOrDefault(emptyList())
            m.copy(covers = tracks.distinctBy { it.albumId ?: it.album }.mapNotNull { it.thumbnailPath }.take(4))
        }
    }.awaitAll()
}

/** Pochettes des albums d'un genre, tirées au sort chaque jour. */
fun genreCovers(albums: List<Album>, genre: String, count: Int = 4): List<String> =
    albums.filter { !it.participation && it.genre.equals(genre, ignoreCase = true) }
        .mapNotNull { it.cover }.distinct().shuffled(Random(today() + genre.hashCode())).take(count)

/**
 * Teinte stable d'un genre : la même formule que `ui.components.hueOf` (pochettes de repli), sans
 * que les données dépendent de l'interface.
 */
private fun hueOf(text: String): Float = Math.floorMod(text.lowercase().hashCode(), 360).toFloat()

/** Un mix par genre assez fourni, pochettes comprises. */
fun genreMixes(genres: List<GenreMix>, albums: List<Album>, texts: MixTexts = MixTexts.App): List<Mix> =
    genres.filter { it.tracks >= 10 }.map { g ->
        // « 40 titres · 6 artistes » : [dailyGenreMixes] et Android Auto gardent ce qui suit « · »
        val subtitle = "${texts.count(R.plurals.core_tracks, g.tracks)} · ${texts.count(R.plurals.core_artists, g.artists)}"
        Mix("genre", g.name, subtitle, texts.text(R.string.core_mix_genre_tag), genre = g.name, hue = hueOf(g.name), covers = genreCovers(albums, g.name))
    }

/** Les deux mix de genre du jour (ils tournent chaque jour). */
fun dailyGenreMixes(all: List<Mix>, texts: MixTexts = MixTexts.App): List<Mix> {
    val usable = all.take(8)
    if (usable.isEmpty()) return emptyList()
    return (0 until minOf(2, usable.size)).map { usable[(today() + it) % usable.size].let { m -> m.copy(subtitle = texts.text(R.string.core_mix_daily_subtitle, m.subtitle.substringAfter(" · "))) } }
}

/** Un mix par décennie qui compte au moins quelques albums. */
fun decadeMixes(albums: List<Album>, texts: MixTexts = MixTexts.App): List<Mix> =
    albums.filter { !it.participation && (it.year ?: 0) in 1900..2100 }
        .groupBy { it.year!! / 10 * 10 }
        .filterValues { it.size >= 5 }
        .toSortedMap(compareByDescending { it })
        .map { (decade, list) ->
            // « Années 60 », mais « Années 1900 » (pas « Années 0 ») et « Années 2000 »
            val label = texts.text(R.string.core_mix_decade_title, if (decade in 1910..1999) "${decade % 100}" else "$decade")
            Mix(
                "decennie", label, texts.count(R.plurals.core_mix_decade_subtitle, list.size.toLong(), decade, decade + 9), "$decade", decade = decade,
                hue = (decade * 7 % 360).toFloat(),
                covers = list.mapNotNull { it.cover }.distinct().shuffled(Random(today() + decade)).take(4),
            )
        }
