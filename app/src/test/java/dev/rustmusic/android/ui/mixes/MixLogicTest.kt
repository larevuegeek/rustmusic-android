package dev.rustmusic.android.ui.mixes

import dev.rustmusic.android.R
import dev.rustmusic.android.album
import dev.rustmusic.android.data.GenreMix
import dev.rustmusic.android.data.Mix
import dev.rustmusic.android.data.MixTexts
import dev.rustmusic.android.data.SmartField
import dev.rustmusic.android.data.SmartLimit
import dev.rustmusic.android.data.SmartOperator
import dev.rustmusic.android.data.SmartRule
import dev.rustmusic.android.data.SmartVocabulary
import dev.rustmusic.android.data.dailyGenreMixes
import dev.rustmusic.android.data.decadeMixes
import dev.rustmusic.android.data.genreMixes
import dev.rustmusic.android.track
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MixLogicTest {

    /** Sans ressources Android (test JVM) : les textes des mix se lisent « id(arguments) » et « id[nombre,arguments] ». */
    private val texts = object : MixTexts {
        override fun text(id: Int, vararg args: Any) = "$id(${args.joinToString()})"
        override fun count(id: Int, n: Long, vararg args: Any) = "$id[${listOf(n, *args).joinToString()}]"
    }

    private val vocab = SmartVocabulary(
        fields = listOf(SmartField("genre", "text", "Genre"), SmartField("year", "number", "Année"), SmartField("favorite", "bool", "Aimé")),
        operators = mapOf(
            "text" to listOf(SmartOperator("is", "est"), SmartOperator("contains", "contient")),
            "number" to listOf(SmartOperator("is", "est"), SmartOperator("between", "entre", arity = 2)),
            "bool" to listOf(SmartOperator("true", "oui", arity = 0)),
        ),
    )

    @Test fun `les ingredients deviennent des regles, les incomplets sont ignores`() {
        val rules = rulesOf(
            listOf(
                Ingredient("genre", "is", " Jazz "),
                Ingredient("genre", "contains", ""),          // vide : ignoré
                Ingredient("year", "between", "1950", "1969"),
                Ingredient("year", "between", "1950", ""),    // borne manquante : ignoré
                Ingredient("favorite", "true"),               // sans valeur
            ),
            vocab, "all", 50,
        )
        assertEquals("all", rules.match)
        assertEquals(SmartLimit(50, "random", false), rules.limit)
        assertEquals(
            listOf(
                SmartRule("genre", "is", JsonPrimitive("Jazz")),
                SmartRule("year", "between", JsonArray(listOf(JsonPrimitive("1950"), JsonPrimitive("1969")))),
                SmartRule("favorite", "true"),
            ),
            rules.rules,
        )
    }

    @Test fun `un groupe venu du bureau passe tel quel`() {
        val group = SmartRule(match = "any", rules = listOf(SmartRule("genre", "is", JsonPrimitive("Rock"))))
        val ing = group.toIngredient()
        assertEquals(group, ing.raw)
        assertEquals(listOf(group), rulesOf(listOf(ing), vocab, "any", 30).rules)
    }

    @Test fun `une regle se relit en ingredient, aller et retour`() {
        val list = listOf(
            SmartRule("genre", "is", JsonPrimitive("Jazz")),
            SmartRule("year", "between", JsonArray(listOf(JsonPrimitive("1950"), JsonPrimitive("1969")))),
            SmartRule("favorite", "true"),
        )
        val ings = list.map { it.toIngredient() }
        assertEquals(Ingredient("year", "between", "1950", "1969"), ings[1])
        assertEquals(list, rulesOf(ings, vocab, "all", 100).rules)
    }

    @Test fun `le vocabulaire donne les operateurs du type du champ`() {
        assertEquals(listOf("is", "between"), vocab.operators("year").map { it.key })
        assertEquals(2, vocab.operator("year", "between")!!.arity)
        // Champ inconnu : traité comme du texte
        assertEquals(listOf("is", "contains"), vocab.operators("inconnu").map { it.key })
    }

    @Test fun `l'apercu d'un tirage`() {
        val tracks = listOf(
            track("1", artist = "Miles Davis", duration = 600.0, thumbnail = "a"),
            track("2", artist = "Miles Davis", duration = 600.0, thumbnail = "a"),
            track("3", artist = "Bill Evans", duration = 600.0, thumbnail = "b"),
            track("4", artist = "Coltrane", duration = 600.0, thumbnail = "c"),
            track("5", artist = "Abbey Lincoln", duration = 600.0, thumbnail = "d"),
            track("6", artist = " ", duration = 600.0, thumbnail = "e"),
        )
        val p = mixPreview(tracks)
        assertEquals(listOf("a", "b", "c", "d"), p.covers)
        // Le plus présent d'abord, puis par ordre alphabétique ; « et d'autres » au-delà de trois
        // (les textes se font à l'affichage, dans la langue de l'app)
        assertEquals(listOf("Miles Davis", "Abbey Lincoln", "Bill Evans"), p.artists)
        assertTrue(p.moreArtists)
        assertEquals(6, p.count)
        assertEquals(3600.0, p.duration, 0.0)
        val one = mixPreview(listOf(track("1", artist = "Coltrane")))
        assertEquals(listOf("Coltrane"), one.artists)
        assertEquals(false, one.moreArtists)
    }

    @Test fun `un mix par decennie assez fournie, la plus recente d'abord`() {
        val albums = (1..5).map { album("s$it", 1960 + it) } +
            (1..6).map { album("n$it", 2010 + it % 10) } +
            (1..4).map { album("e$it", 1985) } +                         // trop peu
            (1..5).map { album("p$it", 1975, participation = true) } +  // participations : ignorées
            listOf(album("x", null), album("y", 3000))
        val mixes = decadeMixes(albums, texts)
        // « Années 2010 », mais « Années 60 »
        assertEquals(listOf(texts.text(R.string.core_mix_decade_title, "2010"), texts.text(R.string.core_mix_decade_title, "60")), mixes.map { it.title })
        assertEquals(2010, mixes[0].decade)
        assertEquals(texts.count(R.plurals.core_mix_decade_subtitle, 6, 2010, 2019), mixes[0].subtitle)
        assertEquals(4, mixes[0].covers.size)
    }

    @Test fun `un mix par genre seulement a partir de 10 titres`() {
        val albums = listOf(album("1", 2000, "Jazz"), album("2", 2001, "jazz"), album("3", 2002, "Rock"))
        val mixes = genreMixes(listOf(GenreMix("Jazz", 40, 6), GenreMix("Polka", 3, 1)), albums, texts)
        assertEquals(listOf("Jazz"), mixes.map { it.title })
        assertEquals("${texts.count(R.plurals.core_tracks, 40)} · ${texts.count(R.plurals.core_artists, 6)}", mixes[0].subtitle)
        assertEquals(setOf("cover-1.jpg", "cover-2.jpg"), mixes[0].covers.toSet())
    }

    @Test fun `deux mix de genre par jour, pris parmi les huit premiers`() {
        val all = (1..12).map { Mix("genre", "G$it", "$it titres · 2 artistes", "GENRE", genre = "G$it", hue = 0f) }
        val daily = dailyGenreMixes(all, texts)
        assertEquals(2, daily.size)
        assertTrue(daily.all { m -> all.take(8).any { it.genre == m.genre } })
        assertTrue(daily.all { it.subtitle == texts.text(R.string.core_mix_daily_subtitle, "2 artistes") })
        assertEquals(emptyList<Mix>(), dailyGenreMixes(emptyList(), texts))
    }
}
