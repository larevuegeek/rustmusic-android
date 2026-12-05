package dev.rustmusic.android.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.data.Album

/** Où commence chaque lettre parmi les éléments d'une liste groupée (indices locaux, clés visibles). */
class LetterIndex {
    var letters by mutableStateOf<List<Char>>(emptyList())
    /** Lettre → indice local de son titre de section. */
    var start: Map<Char, Int> = emptyMap()
    /** Clé d'un élément → son indice local : retrouve où la liste groupée commence. */
    var localOf: Map<Any, Int> = emptyMap()
}

/** Un élément d'une liste groupée : la lettre d'un groupe, une rangée de grille ou une ligne. */
sealed interface GroupEntry<out T> {
    val key: Any
    class Header(val letter: Char, override val key: Any) : GroupEntry<Nothing>
    class Cells<T>(val items: List<T>, override val key: Any) : GroupEntry<T>
    class Single<T>(val item: T, override val key: Any) : GroupEntry<T>
}

/**
 * Une liste groupée calculée une fois (à garder dans un `remember`) : la liste paresseuse n'a plus
 * qu'à émettre ses éléments. [size] : le nombre d'éléments rangés ; [columns] : le nombre de
 * colonnes en grille, null en lignes.
 */
class LetterLayout<T>(
    val size: Int,
    val entries: List<GroupEntry<T>>,
    val columns: Int?,
    val start: Map<Char, Int>,
    val localOf: Map<Any, Int>,
    val letters: List<Char>,
)

/**
 * Range [list] (déjà triée) : avec [letter], en groupes sous des lettres d'accent (clé
 * [headerKey], « # » en premier) ; en rangées de [columns] (clé [rowKey]) ou en lignes (clé
 * [itemKey]). Note où commence chaque lettre, pour l'alphabet du bord.
 */
fun <T> letterLayout(
    list: List<T>,
    letter: ((T) -> Char)?,
    columns: Int?,
    headerKey: (Char) -> Any,
    rowKey: (List<T>) -> Any,
    itemKey: (T) -> Any,
): LetterLayout<T> {
    val groups: List<Pair<Char?, List<T>>> =
        if (letter != null) list.groupBy(letter).toList().sortedBy { (l, _) -> if (l == '#') ' ' else l }
        else listOf(null to list)
    val entries = ArrayList<GroupEntry<T>>()
    val start = HashMap<Char, Int>()
    val localOf = HashMap<Any, Int>()
    groups.forEach { (l, members) ->
        if (l != null) {
            val key = headerKey(l)
            start[l] = entries.size; localOf[key] = entries.size
            entries += GroupEntry.Header(l, key)
        }
        if (columns != null) members.chunked(columns).forEach { row ->
            val key = rowKey(row)
            localOf[key] = entries.size
            entries += GroupEntry.Cells(row, key)
        } else members.forEach { m ->
            val key = itemKey(m)
            localOf[key] = entries.size
            entries += GroupEntry.Single(m, key)
        }
    }
    return LetterLayout(list.size, entries, columns, start, localOf, if (letter != null) groups.mapNotNull { it.first } else emptyList())
}

/** Les rangées d'une liste groupée en grille : marges de chaque rangée, écart et cases. */
class GroupGrid<T>(
    val rowModifier: Modifier,
    val spacing: Dp = 0.dp,
    val cell: @Composable (T, Modifier) -> Unit,
)

/**
 * Les éléments d'une liste groupée ([layout]) : en grille ([grid]) ou en ligne ([row]) ; si [index]
 * est donné, il apprend où commence chaque lettre. [type] distingue ses rangées et lignes de celles
 * des autres listes, pour le recyclage.
 */
fun <T> LazyListScope.letterGroupedItems(
    layout: LetterLayout<T>,
    index: LetterIndex?,
    type: String,
    grid: GroupGrid<T>,
    row: @Composable (T) -> Unit,
) {
    val entries = layout.entries
    val cellsType = "$type-cells"
    val rowType = "$type-row"
    items(
        entries.size,
        key = { entries[it].key },
        contentType = {
            when (entries[it]) {
                is GroupEntry.Header -> LetterHeaderType
                is GroupEntry.Cells -> cellsType
                is GroupEntry.Single -> rowType
            }
        },
    ) { i ->
        when (val e = entries[i]) {
            is GroupEntry.Header -> LetterHeader(e.letter)
            is GroupEntry.Cells -> GridRow(e.items, layout.columns ?: e.items.size, grid.rowModifier, grid.spacing, grid.cell)
            is GroupEntry.Single -> row(e.item)
        }
    }
    if (index != null) {
        index.start = layout.start
        index.localOf = layout.localOf
        index.letters = layout.letters
    }
}

private const val LetterHeaderType = "letter"

/** La lettre d'accent au-dessus d'un groupe (albums ou artistes triés par nom). */
@Composable
private fun LetterHeader(letter: Char) =
    Overline("$letter", Modifier.fillMaxWidth().padding(start = 20.dp, top = 18.dp, bottom = 4.dp))

/** Les albums groupés (voir [albumItems]) : à calculer une fois, dans un `remember`. */
fun albumLayout(list: List<Album>, letter: ((Album) -> Char)?, columns: Int?): LetterLayout<Album> = letterLayout(
    list, letter, columns,
    headerKey = { "alh-$it" },
    rowKey = { row -> "alr-" + row.joinToString { it.id } },
    itemKey = { "al-" + it.id },
)

/**
 * Les albums en grille (deux colonnes sur un téléphone) ou en liste, selon [layout] ; avec des
 * lettres, groupés sous des lettres d'accent et indexés dans [index] pour l'alphabet du bord,
 * comme les artistes.
 */
fun LazyListScope.albumItems(
    layout: LetterLayout<Album>, index: LetterIndex?,
    endPadding: Dp = 20.dp, onOpen: (Album) -> Unit,
) = letterGroupedItems(
    layout, index, "album",
    grid = GroupGrid(Modifier.padding(start = 20.dp, end = endPadding, top = 9.dp, bottom = 9.dp), spacing = 14.dp) { a, cell ->
        AlbumCard(a.title, a.artist.ifBlank { null }, a.cover, width = null, badge = a.quality(), year = a.year, modifier = cell) { onOpen(a) }
    },
) { a -> AlbumListRow(a, endPadding) { onOpen(a) } }
