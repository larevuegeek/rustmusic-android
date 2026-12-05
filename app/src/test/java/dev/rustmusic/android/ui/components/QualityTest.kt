package dev.rustmusic.android.ui.components

import dev.rustmusic.android.album
import dev.rustmusic.android.data.Track
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Locale

class QualityTest {

    private lateinit var locale: Locale

    // Comme sur un téléphone réglé en français : « 44,1 kHz »
    @Before fun french() { locale = Locale.getDefault(); Locale.setDefault(Locale.FRANCE) }
    @After fun restore() = Locale.setDefault(locale)

    @Test fun `un FLAC 16 bit 44,1 kHz est sans perte`() {
        val q = quality("flac", 16, 44100)!!
        assertEquals("Lossless", q.label)
        assertTrue(q.lossless)
        assertFalse(q.hiRes)
    }

    @Test fun `24 bit ou plus de 48 kHz, c'est du Hi-Res`() {
        assertEquals(Quality("Hi-Res 24/96", hiRes = true, lossless = true), quality("flac", 24, 96000))
        assertEquals(Quality("Hi-Res 16/88,2", hiRes = true, lossless = true), quality(".FLAC", 16, 88200))
        // Sans fréquence connue, juste « Hi-Res »
        assertEquals("Hi-Res", quality("flac", 24, null)!!.label)
    }

    @Test fun `le DSD se reconnait a l'extension ou au 1 bit`() {
        assertEquals("DSD", quality("dsf", null, null)!!.label)
        assertEquals("DSD", quality("wav", 1, 2822400)!!.label)
    }

    @Test fun `un format avec perte garde son nom`() {
        val q = quality("mp3", null, 44100)!!
        assertEquals("MP3", q.label)
        assertFalse(q.lossless)
    }

    @Test fun `un format avec perte n'est jamais Hi-Res`() {
        assertEquals(Quality("MP3", hiRes = false, lossless = false), quality("mp3", 24, 96000))
        assertEquals(Quality("AAC", hiRes = false, lossless = false), quality("AAC", null, 96000))
        // 1 bit sur un MP3 n'est pas du DSD
        assertEquals("MP3", quality("mp3", 1, 48000)!!.label)
        // Format inconnu : on se fie aux mesures
        assertEquals("Hi-Res 24/96", quality(null, 24, 96000)!!.label)
    }

    @Test fun `sans format ni mesure, pas de badge`() = assertNull(quality(null, null, null))

    @Test fun `la ligne technique d'un morceau`() {
        val t = Track(id = "1", path = "/a.flac", title = "A", extension = "flac", bitsPerSample = 24, sampleRate = 44100)
        assertEquals("FLAC · 24 bit · 44,1 kHz", t.qualityLine())
        val mp3 = Track(id = "2", path = "/b.mp3", title = "B", audioFormat = ".mp3", bitsPerSample = 1, sampleRate = 48000)
        // 1 bit ne veut rien dire pour un MP3 : il n'est pas affiché
        assertEquals("MP3 · 48 kHz", mp3.qualityLine())
        assertNull(Track(id = "3", path = "/c", title = "C").qualityLine())
    }

    @Test fun `un album n'a de badge que s'il est Hi-Res`() {
        assertNull(album("a", 2000).quality())
        assertNull(album("a", 2000).copy(maxBits = 16, maxSampleRate = 44100).quality())
        assertEquals("Hi-Res 24/192", album("a", 2000).copy(maxBits = 24, maxSampleRate = 192000).quality()!!.label)
    }
}
