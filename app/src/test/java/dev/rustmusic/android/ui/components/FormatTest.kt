package dev.rustmusic.android.ui.components

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Locale

class FormatTest {

    // Les formats suivent la langue de l'app : ces tests vérifient le français (langue par défaut)
    private lateinit var locale: Locale
    @Before fun french() { locale = Locale.getDefault(); Locale.setDefault(Locale.FRANCE) }
    @After fun restore() = Locale.setDefault(locale)

    @Test fun `le temps s'affiche en minutes et secondes`() {
        assertEquals("0:00", formatTime(0.0))
        assertEquals("0:09", formatTime(9.9))
        assertEquals("3:51", formatTime(231.0))
        assertEquals("59:59", formatTime(3599.0))
    }

    @Test fun `au-dela d'une heure les heures apparaissent`() {
        assertEquals("1:00:00", formatTime(3600.0))
        assertEquals("2:03:04", formatTime(7384.0))
    }

    @Test fun `un temps absent ou negatif vaut zero`() {
        assertEquals("0:00", formatTime(null))
        assertEquals("0:00", formatTime(-12.0))
    }

    @Test fun `une longue duree se dit en minutes puis en heures`() {
        assertEquals("0 min", formatLongDuration(30.0))
        assertEquals("42 min", formatLongDuration(42 * 60.0 + 59))
        assertEquals("1 h 0 min", formatLongDuration(3600.0))
        assertEquals("2 h 15 min", formatLongDuration(2 * 3600.0 + 15 * 60))
    }

    @Test fun `l'initiale garde un emoji entier`() {
        assertEquals("🎧", firstGrapheme("🎧 Rock"))
        assertEquals("É", firstGrapheme("  élise")?.uppercase())
        assertEquals(null, firstGrapheme("   "))
        assertEquals(null, firstGrapheme(null))
    }

    @Test fun `la duree compacte et la duree en jours`() {
        assertEquals("42 min", formatLongDuration(42 * 60.0, compact = true))
        assertEquals("2 h 05", formatLongDuration(2 * 3600.0 + 5 * 60, compact = true))
        assertEquals("47 h 59 min", formatLongDuration(47 * 3600.0 + 59 * 60, days = true))
        assertEquals("3 j 4 h", formatLongDuration(76 * 3600.0 + 30 * 60, days = true))
    }

    @Test fun `les milliers sont separes par une espace fine`() {
        assertEquals("999", formatCount(999))
        assertEquals("4 812", formatCount(4_812))
        assertEquals("1 234 567", formatCount(1_234_567))
    }

    @Test fun `une decimale au plus, a la francaise`() {
        assertEquals("44,1", decimal(44.1))
        assertEquals("48", decimal(48.0))
        assertEquals("11", decimal(11.025))
        assertEquals("2,8", decimal(2.8224))
    }

    @Test fun `la frequence en kHz, absente si inconnue`() {
        assertEquals("44,1", formatKhz(44_100))
        assertEquals("96", formatKhz(96_000))
        assertNull(formatKhz(0))
    }

    @Test fun `le debit en kbit par seconde`() {
        assertEquals(320, kbps(320))
        assertEquals(1411, kbps(1_411_200))
        assertNull(kbps(0))
        assertNull(kbps(null))
    }

    @Test fun `la taille d'un fichier en unites decimales`() {
        assertEquals("999 o", formatBytes(999))
        assertEquals("1,2 Mo", formatBytes(1_234_567))
        assertEquals("150 Mo", formatBytes(150_000_000))
        assertEquals("4,2 Go", formatBytes(4_200_000_000, SizeStyle.File))
    }

    @Test fun `la taille d'un morceau toujours en Mo`() {
        assertEquals("33,6 Mo", formatBytes(35_232_153, SizeStyle.Megabytes))
    }

    @Test fun `la taille d'un cache`() {
        assertEquals("Vide", formatBytes(0, SizeStyle.Cache))
        assertEquals("< 1 Mo", formatBytes(500, SizeStyle.Cache))
        assertEquals("312 Mo", formatBytes(312L * MB, SizeStyle.Cache))
        assertEquals("1,5 Go", formatBytes(1536L * MB, SizeStyle.Cache))
    }

    @Test fun `la taille d'une bibliotheque`() {
        assertEquals("512 Mo", formatBytes(512L * MB, SizeStyle.Library))
        assertEquals("950 Go", formatBytes(950L * 1024 * MB, SizeStyle.Library))
        assertEquals("1,2 To", formatBytes(1229L * 1024 * MB, SizeStyle.Library))
    }

    private companion object {
        const val MB = 1024L * 1024
    }

    @Test fun `en anglais, separateurs et unites a l'anglaise`() {
        Locale.setDefault(Locale.US)
        assertEquals("1,234,567", formatCount(1_234_567))
        assertEquals("44.1", decimal(44.1))
        assertEquals("3 d 4 h", formatLongDuration(76 * 3600.0 + 30 * 60, days = true))
        assertEquals("312 MB", formatBytes(312_000_000))
    }
}
