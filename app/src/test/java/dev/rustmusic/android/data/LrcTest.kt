package dev.rustmusic.android.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcTest {

    @Test fun `un horodatage donne l'instant en millisecondes`() {
        assertEquals(listOf(LyricLine(83_450, "Bonjour")), parseLrc("[01:23.45]Bonjour"))
    }

    @Test fun `les fractions d'un, deux ou trois chiffres et le separateur deux-points`() {
        val lines = parseLrc("[00:01.5]a\n[00:02.25]b\n[00:03.125]c\n[00:04:50]d\n[00:05]e")
        assertEquals(listOf(1_500L, 2_250L, 3_125L, 4_500L, 5_000L), lines.map { it.timeMs })
    }

    @Test fun `plusieurs horodatages sur une ligne la repetent, le tout trie`() {
        val lines = parseLrc("[00:30.00][00:10.00]Refrain\n[00:20.00]Couplet")
        assertEquals(
            listOf(LyricLine(10_000, "Refrain"), LyricLine(20_000, "Couplet"), LyricLine(30_000, "Refrain")),
            lines,
        )
    }

    @Test fun `les balises de mot sont retirees et le texte rogne`() {
        assertEquals("Un deux", parseLrc("[00:01.00]  <00:01.00>Un <00:01.50>deux  ").single().text)
    }

    @Test fun `les metadonnees et le decalage ne sont pas des lignes`() {
        val lines = parseLrc("[ar:Artiste]\n[ti:Titre]\n[offset:+500]\n[00:01.00]Texte")
        // Le décalage n'est pas appliqué : seul l'horodatage compte
        assertEquals(listOf(LyricLine(1_000, "Texte")), lines)
    }

    @Test fun `une ligne horodatee vide est gardee, une ligne blanche ignoree`() {
        val lines = parseLrc("[00:01.00]Texte\n\n   \n[00:05.00]\n[00:06.00]Fin")
        assertEquals(listOf(LyricLine(1_000, "Texte"), LyricLine(5_000, ""), LyricLine(6_000, "Fin")), lines)
    }

    @Test fun `un texte sans horodatage ne donne rien`() {
        assertTrue(parseLrc("Paroles sans repères\nsur deux lignes").isEmpty())
        assertTrue(parseLrc("").isEmpty())
    }

    @Test fun `les minutes au-dela de 59 et les crochets dans le texte`() {
        val line = parseLrc("[123:04.00]Dans [le] texte").single()
        assertEquals(123 * 60_000L + 4_000, line.timeMs)
        assertEquals("Dans [le] texte", line.text)
    }
}
