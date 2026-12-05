package dev.rustmusic.android.ui.components

import java.text.BreakIterator
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.util.Locale

// Les textes chiffrés de l'app, dans la langue de l'app (`Locale.getDefault()`, qui suit aussi la
// langue choisie pour l'app seule sur Android 13+). En français : virgule décimale, espace fine
// insécable (U+202F) entre les milliers, unités abrégées (« min », « Mo », « kHz »).

private const val THIN_SPACE = '\u202F'

private val french get() = Locale.getDefault().language == "fr"

/** Les unités de taille : en octets à la française, en bytes ailleurs, comme le système. */
private val sizeUnits get() = if (french) listOf("o", "Ko", "Mo", "Go", "To") else listOf("B", "KB", "MB", "GB", "TB")

/** L'abréviation de « jour » dans les durées : « 3 j 4 h », « 3 d 4 h »… */
private val dayUnit get() = when (Locale.getDefault().language) { "fr" -> "j"; "de" -> "T"; "it" -> "g"; else -> "d" }

/** Un cache vide. */
private val emptyWord get() = when (Locale.getDefault().language) { "fr" -> "Vide"; "de" -> "Leer"; "es" -> "Vacío"; "it" -> "Vuoto"; else -> "Empty" }

/** « 3:51 », « 1:02:03 » : une position ou une durée de morceau ; absente ou négative, « 0:00 ». */
fun formatTime(seconds: Double?): String {
    val total = (seconds ?: 0.0).toLong().coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/**
 * Une longue durée : « 42 min », « 2 h 15 min ».
 * [compact] : « 2 h 05 », sans « min » (listes serrées). [days] : « 3 j 4 h » dès 48 heures.
 */
fun formatLongDuration(seconds: Double, compact: Boolean = false, days: Boolean = false): String {
    val minutes = (seconds / 60).toLong()
    val hours = minutes / 60
    return when {
        days && hours >= 48 -> "${hours / 24} $dayUnit ${hours % 24} h"
        hours == 0L -> "$minutes min"
        compact -> "$hours h ${(minutes % 60).toString().padStart(2, '0')}"
        else -> "$hours h ${minutes % 60} min"
    }
}

/**
 * « 10 638 » (« 10,638 » en anglais) : un nombre groupé par milliers. Pour le nombre suivi du mot
 * accordé (« 10 638 titres »), `plural()` de Strings.kt.
 */
fun formatCount(n: Long): String =
    if (french) String.format(Locale.ROOT, "%,d", n).replace(',', THIN_SPACE)
    else NumberFormat.getIntegerInstance(Locale.getDefault()).format(n)

/** Un nombre à une décimale au plus : « 44,1 » (« 44.1 » en anglais), « 48 ». */
fun decimal(value: Double): String {
    val tenths = Math.round(value * 10)
    val separator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
    return if (tenths % 10 == 0L) (tenths / 10).toString() else "${tenths / 10}$separator${Math.abs(tenths % 10)}"
}

/** Une fréquence d'échantillonnage en kHz : « 44,1 », « 96 » ; null si elle est inconnue. */
fun formatKhz(rate: Int): String? = if (rate > 0) decimal(rate / 1000.0) else null

/** Le débit en kbit/s, que le serveur le donne en bit/s ou déjà en kbit/s ; null s'il est inconnu. */
fun kbps(bitrate: Int?): Int? = bitrate?.takeIf { it > 0 }?.let { if (it > 10_000) it / 1000 else it }

/** Les façons de dire une taille, selon ce qu'on mesure. */
enum class SizeStyle {
    /** Un fichier, un album : unités décimales, une décimale sous 100 (« 4,2 Mo », « 312 Mo »). */
    File,
    /** Toujours en Mo (binaires), une décimale (« 33,6 Mo ») : la fiche technique d'un morceau. */
    Megabytes,
    /** Un cache : Mo entiers puis Go à une décimale (« 312 Mo », « 1,5 Go »), « < 1 Mo », « Vide ». */
    Cache,
    /** Une bibliothèque : Mo puis Go entiers, To à une décimale (« 950 Go », « 1,2 To »). */
    Library,
}

/** Une taille en octets, dans le style de ce qu'elle mesure (voir [SizeStyle]). */
fun formatBytes(bytes: Long, style: SizeStyle = SizeStyle.File): String = when (style) {
    SizeStyle.File -> {
        val units = sizeUnits
        var v = bytes.toDouble()
        var i = 0
        while (v >= 1000 && i < units.lastIndex) { v /= 1000; i++ }
        if (v >= 100 || i == 0) "${v.toInt()} ${units[i]}" else "${oneDecimal(v)} ${units[i]}"
    }
    SizeStyle.Megabytes -> "${oneDecimal(bytes / MIB)} ${sizeUnits[2]}"
    SizeStyle.Cache -> when {
        bytes >= GIB -> "${oneDecimal(bytes / GIB)} ${sizeUnits[3]}"
        bytes >= MIB -> "${noDecimal(bytes / MIB)} ${sizeUnits[2]}"
        bytes > 0 -> "< 1 ${sizeUnits[2]}"
        else -> emptyWord
    }
    SizeStyle.Library -> when {
        bytes >= TIB -> "${oneDecimal(bytes / TIB)} ${sizeUnits[4]}"
        bytes >= GIB -> "${noDecimal(bytes / GIB)} ${sizeUnits[3]}"
        else -> "${noDecimal(bytes / MIB)} ${sizeUnits[2]}"
    }
}

private const val MIB = 1024.0 * 1024
private const val GIB = MIB * 1024
private const val TIB = GIB * 1024

/** Arrondi à une décimale, gardée même nulle : « 4,0 ». */
private fun oneDecimal(v: Double) = "%.1f".format(Locale.getDefault(), v)

private fun noDecimal(v: Double) = "%.0f".format(Locale.getDefault(), v)

/** Premier caractère visible d'un texte (emoji, lettre accentuée), jamais une moitié de paire UTF-16. */
fun firstGrapheme(text: String?): String? {
    val s = text?.trim().orEmpty()
    if (s.isEmpty()) return null
    val breaks = BreakIterator.getCharacterInstance().apply { setText(s) }
    val end = breaks.next().takeIf { it != BreakIterator.DONE } ?: s.length
    return s.substring(0, end)
}
