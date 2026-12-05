package dev.rustmusic.android.data

import dev.rustmusic.android.track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResumeTest {

    private val queue = listOf(track("a"), track("b"), track("c"), track("b2", path = "/music/b.flac"))

    @Test fun `on reprend a l'index note s'il designe le meme morceau`() {
        val r = resumeFrom(queue, PlaybackPoint("/music/b.flac", 3, 42_000))!!
        assertEquals(3, r.index)
        assertEquals(42_000, r.positionMs)
        assertEquals(queue, r.tracks)
    }

    @Test fun `si la file a bouge on retrouve le morceau par son chemin`() {
        val r = resumeFrom(queue, PlaybackPoint("/music/c.flac", 0, 1_000))!!
        assertEquals(2, r.index)
        // Index hors de la file : le premier du même chemin
        assertEquals(1, resumeFrom(queue, PlaybackPoint("/music/b.flac", 99, 0))!!.index)
    }

    @Test fun `un morceau sorti de la file ne se reprend pas`() {
        assertNull(resumeFrom(queue, PlaybackPoint("/music/zz.flac", 0, 0)))
        assertNull(resumeFrom(emptyList(), PlaybackPoint("/music/a.flac", 0, 0)))
    }

    @Test fun `une file enorme est coupee a 500 titres`() {
        val big = (0 until 800).map { track("t$it") }
        val r = resumeFrom(big, PlaybackPoint("/music/t10.flac", 10, 0))!!
        assertEquals(500, r.tracks.size)
        assertEquals(10, r.index)
    }

    @Test fun `au-dela de 500 titres la part gardee entoure le morceau en cours`() {
        val big = (0 until 800).map { track("t$it") }
        val r = resumeFrom(big, PlaybackPoint("/music/t700.flac", 700, 0))!!
        assertEquals(500, r.tracks.size)
        assertEquals("/music/t700.flac", r.tracks[r.index].path)
    }
}
