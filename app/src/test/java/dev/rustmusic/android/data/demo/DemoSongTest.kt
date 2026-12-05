package dev.rustmusic.android.data.demo

import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DemoSongTest {

    private fun bytes(song: DemoSong, from: Long, until: Long): ByteArray {
        val buffer = Buffer()
        song.source(from, until).use { src -> while (src.read(buffer, 8192) != -1L) Unit }
        return buffer.readByteArray()
    }

    @Test
    fun leFichierAnnonceSaTailleEtLaRespecte() {
        val song = DemoSong(42, DemoStyle.LOFI, 12.0, 44100, 16)
        val all = bytes(song, 0, song.totalBytes)
        assertEquals(song.totalBytes, all.size.toLong())
        assertEquals("RIFF", String(all, 0, 4))
        assertEquals("data", String(all, 36, 4))
    }

    @Test
    fun uneLectureEnCoursDeRouteDonneLesMemesOctets() {
        for (bits in listOf(16, 24)) {
            val song = DemoSong(7, DemoStyle.SYNTHWAVE, 10.0, 48000, bits)
            val all = bytes(song, 0, song.totalBytes)
            // Un décalage qui tombe au milieu d'une trame
            val from = 44L + 123_457L
            val part = bytes(song, from, from + 50_000)
            assertArrayEquals(all.copyOfRange(from.toInt(), from.toInt() + 50_000), part)
        }
    }

    @Test
    fun chaqueStyleSonneSansSaturer() {
        for (style in DemoStyle.entries) {
            val song = DemoSong(3, style, 60.0, 44100, 16)
            val all = bytes(song, 0, song.totalBytes)
            var peak = 0
            var sum = 0.0
            var n = 0
            var i = 44
            while (i + 1 < all.size) {
                val v = (all[i].toInt() and 0xff) or (all[i + 1].toInt() shl 8)
                peak = maxOf(peak, kotlin.math.abs(v))
                sum += v.toDouble() * v
                n++
                i += 2
            }
            val rms = kotlin.math.sqrt(sum / n) / 32767
            println("$style : crête ${peak * 100 / 32767} %, efficace ${"%.3f".format(rms)}")
            assertTrue("$style trop faible", rms > 0.04)
            assertTrue("$style sature", peak < 32700)
            // Pour écouter : app/build/demo-wav/
            File("build/demo-wav").apply { mkdirs() }.resolve("${style.name.lowercase()}.wav").writeBytes(all)
        }
    }
}
