package dev.rustmusic.android.playback

import androidx.media3.common.C
import androidx.media3.exoplayer.source.ShuffleOrder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Random

class StartFirstShuffleOrderTest {

    /** L'ordre de lecture complet, du premier au dernier. */
    private fun ShuffleOrder.order(): List<Int> = buildList {
        var i = firstIndex
        while (i != C.INDEX_UNSET) { add(i); i = getNextIndex(i) }
    }

    @Test fun `une nouvelle file commence par le morceau choisi et joue tout`() {
        val order = StartFirstShuffleOrder(0, random = Random(1)).cloneAndSet(50, 37).order()
        assertEquals(37, order.first())
        assertEquals((0 until 50).toSet(), order.toSet())
        assertEquals(50, order.size)
    }

    @Test fun `lire ensuite passe juste apres le morceau qui precede dans la file`() {
        val base = StartFirstShuffleOrder(10, 4, Random(2))
        // Le morceau en cours est l'index 4 : insérer en 5 (deux titres)
        val order = base.cloneAndInsert(5, 2).order()
        assertEquals(listOf(4, 5, 6), order.take(3))
        assertEquals(12, order.toSet().size)
    }

    @Test fun `un ajout en fin de file passe en fin d'ordre`() {
        val order = StartFirstShuffleOrder(5, 2, Random(3)).cloneAndInsert(5, 3).order()
        assertEquals(setOf(5, 6, 7), order.takeLast(3).toSet())
    }

    @Test fun `retirer des titres garde l'ordre des autres`() {
        val base = StartFirstShuffleOrder(6, 0, Random(4))
        val before = base.order()
        val after = base.cloneAndRemove(1, 3).order()
        assertEquals(before.filter { it !in 1..2 }.map { if (it >= 3) it - 2 else it }, after)
    }
}
