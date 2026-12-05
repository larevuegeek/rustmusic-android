package dev.rustmusic.android.ui

import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.DirEntry
import dev.rustmusic.android.data.FolderPreview
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.track
import dev.rustmusic.android.ui.components.AlbumSort
import dev.rustmusic.android.ui.components.GroupEntry
import dev.rustmusic.android.ui.components.albumLayout
import dev.rustmusic.android.ui.components.initial
import dev.rustmusic.android.ui.components.letterLayout
import dev.rustmusic.android.ui.components.sortedByKey
import dev.rustmusic.android.ui.components.sortedFor
import dev.rustmusic.android.ui.detail.TrackSort
import dev.rustmusic.android.ui.detail.sortedFor
import dev.rustmusic.android.ui.library.FolderSort
import dev.rustmusic.android.ui.library.sortedFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Les tris à clés calculées une fois doivent donner exactement l'ordre des anciens tris (clés
 * recalculées à chaque comparaison), égalités comprises ; et les listes groupées, les mêmes
 * éléments que l'ancienne construction dans la liste.
 */
class SortingTest {

    private val names = listOf(
        "Zebra", "zebra", "Émilie", "emilie", "Ange", "ange", "Bach", "42nd Street", "…And Justice", "\"Heroes\"",
        "Ølafur", "  Spaces", "Café", "cafe", "B", "b", "",
    )

    private fun pick(r: Random) = names[r.nextInt(names.size)]

    private fun albums(seed: Int): List<Album> {
        val r = Random(seed)
        return List(200) { i ->
            Album(
                id = "a$i", libraryId = 1, title = pick(r), artist = pick(r), year = if (r.nextBoolean()) 1960 + r.nextInt(5) else null,
                createdAt = "2024-0${1 + r.nextInt(3)}", participation = r.nextInt(5) == 0,
            )
        }
    }

    @Test
    fun `sortedByKey garde l'ordre de sortedBy, égalités comprises`() {
        val r = Random(1)
        val list = List(500) { pick(r) to it }
        assertEquals(list.sortedBy { it.first.lowercase() }, list.sortedByKey { it.first.lowercase() })
        assertEquals(listOf(1), listOf(1).sortedByKey { it })
        assertEquals(emptyList<Int>(), emptyList<Int>().sortedByKey { it })
    }

    @Test
    fun `tri des albums identique à l'ancien`() {
        repeat(5) { seed ->
            val list = albums(seed)
            val title = list.sortedWith(compareBy({ it.title.initial().let { c -> if (c == '#') ' ' else c } }, { it.title.lowercase() }))
            val artist = list.sortedWith(compareBy({ it.artist.initial().let { c -> if (c == '#') ' ' else c } }, { it.artist.lowercase() }, { it.year ?: 0 }))
            assertEquals(title, list.sortedFor(AlbumSort.Title))
            assertEquals(artist, list.sortedFor(AlbumSort.Artist))
        }
    }

    @Test
    fun `tri des titres identique à l'ancien`() {
        val r = Random(7)
        val tracks = List(300) { i ->
            track("t$i", title = pick(r)).copy(
                artist = pick(r).takeIf { r.nextBoolean() }, album = pick(r).takeIf { r.nextBoolean() },
                trackNumber = r.nextInt(4).takeIf { it > 0 }, discNumber = 1 + r.nextInt(2),
            )
        }
        val trim = { t: Track -> t.title.trimStart { !it.isLetterOrDigit() }.lowercase() }
        assertEquals(tracks.sortedBy { it.title.lowercase() }, tracks.sortedFor(TrackSort.Title) { it })
        assertEquals(tracks.sortedBy { trim(it) }, tracks.sortedFor(TrackSort.Title, title = trim) { it })
        assertEquals(
            tracks.sortedWith(compareBy({ it.artist?.lowercase() ?: "" }, { it.album?.lowercase() ?: "" }, { it.trackNumber ?: 0 })),
            tracks.sortedFor(TrackSort.Artist) { it },
        )
        assertEquals(
            tracks.sortedWith(compareBy({ it.album?.lowercase() ?: "" }, { it.discNumber }, { it.trackNumber ?: 0 })),
            tracks.sortedFor(TrackSort.Album) { it },
        )
        // Avec leur position d'origine, comme dans une playlist
        val indexed = tracks.withIndex().toList()
        assertEquals(indexed.sortedBy { it.value.title.lowercase() }, indexed.sortedFor(TrackSort.Title) { it.value })
    }

    @Test
    fun `tri des dossiers identique à l'ancien`() {
        val r = Random(3)
        val folders = List(150) { i ->
            DirEntry(pick(r), "/m/$i", isDir = true, preview = FolderPreview(trackCount = r.nextLong(4), albumCount = r.nextLong(3)).takeIf { r.nextInt(6) > 0 })
        }
        val byName = compareBy<DirEntry> { it.name.lowercase() }
        assertEquals(folders.sortedWith(byName), folders.sortedFor(FolderSort.Name))
        assertEquals(folders.sortedWith(compareByDescending<DirEntry> { it.preview?.trackCount ?: 0L }.then(byName)), folders.sortedFor(FolderSort.Tracks))
        assertEquals(folders.sortedWith(compareByDescending<DirEntry> { it.preview?.albumCount ?: 0L }.then(byName)), folders.sortedFor(FolderSort.Albums))
    }

    /** L'ancienne construction, dans la liste : lettres, rangées ou lignes, avec leurs clés. */
    private fun <T> oldEntries(list: List<T>, letter: ((T) -> Char)?, columns: Int?, headerKey: (Char) -> Any, rowKey: (List<T>) -> Any, itemKey: (T) -> Any): List<Any> {
        val groups = if (letter != null) list.groupBy(letter).toList().sortedBy { (l, _) -> if (l == '#') ' ' else l } else listOf(null to list)
        val keys = mutableListOf<Any>()
        groups.forEach { (l, members) ->
            if (l != null) keys += headerKey(l)
            if (columns != null) members.chunked(columns).forEach { keys += rowKey(it) } else members.forEach { keys += itemKey(it) }
        }
        return keys
    }

    @Test
    fun `liste groupée identique à l'ancienne construction`() {
        val list = albums(11).filter { !it.participation }.sortedFor(AlbumSort.Title)
        val letter = { a: Album -> a.title.initial() }
        for (columns in listOf(null, 2, 3)) {
            val layout = albumLayout(list, letter, columns)
            val old = oldEntries(list, letter, columns, { "alh-$it" }, { row -> "alr-" + row.joinToString { it.id } }, { "al-" + it.id })
            assertEquals(old, layout.entries.map { it.key })
            assertEquals(list.size, layout.size)
            // Chaque élément une fois, dans l'ordre
            assertEquals(list, layout.entries.flatMap { e -> if (e is GroupEntry.Cells) e.items else if (e is GroupEntry.Single) listOf(e.item) else emptyList() })
            // « # » en premier, et chaque lettre pointe sur son titre
            assertEquals('#', layout.letters.first())
            layout.start.forEach { (l, i) -> assertEquals(l, (layout.entries[i] as GroupEntry.Header).letter) }
            layout.entries.forEachIndexed { i, e -> assertEquals(i, layout.localOf[e.key]) }
        }
        // Sans lettre : ni titres ni alphabet
        val plain = letterLayout(list, null, null, { it }, { it }, { it.id })
        assertTrue(plain.letters.isEmpty() && plain.start.isEmpty())
        assertEquals(list.map { it.id }, plain.entries.map { it.key })
    }
}
