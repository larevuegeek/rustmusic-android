package dev.rustmusic.android.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector

/** Les onglets possibles de la barre du bas : nom, icône, page de départ et description (réglages). */
enum class Tab(val label: String, val icon: ImageVector, val root: Any, val detail: String) {
    Home("Écouter", Icons.Rounded.Home, HomeRoute, "Reprise, raccourcis, nouveautés"),
    Mixes("Mix", Icons.Rounded.Album, MixesRoute, "Mix du jour, genres, décennies"),
    Library("Bibliothèque", Icons.Rounded.LibraryMusic, LibraryRoute, "Toutes les sections"),
    Search("Rechercher", Icons.Rounded.Search, SearchRoute, "Titres, albums, artistes"),
    Albums("Albums", Icons.Rounded.GridView, SectionRoute("Albums"), "Section de la bibliothèque"),
    Artists("Artistes", Icons.Rounded.Person, SectionRoute("Artists"), "Section de la bibliothèque"),
    Songs("Morceaux", Icons.Rounded.MusicNote, SectionRoute("Songs"), "Section de la bibliothèque"),
    Playlists("Playlists", Icons.AutoMirrored.Rounded.QueueMusic, SectionRoute("Playlists"), "Avec les titres aimés"),
    Genres("Genres", Icons.Rounded.Category, SectionRoute("Genres"), "Section de la bibliothèque"),
    Folders("Dossiers", Icons.Rounded.Folder, SectionRoute("Folders"), "Navigation dans les dossiers"),
    ;

    companion object {
        val Default = listOf(Home, Mixes, Library, Search)
        const val Max = 5
    }
}

/** Les onglets choisis, Écouter toujours en premier ; sinon ceux par défaut. */
fun tabsOf(names: List<String>): List<Tab> {
    val picked = names.mapNotNull { n -> Tab.entries.firstOrNull { it.name == n } }.distinct().filter { it != Tab.Home }.take(Tab.Max - 1)
    return if (picked.isEmpty()) Tab.Default else listOf(Tab.Home) + picked
}
