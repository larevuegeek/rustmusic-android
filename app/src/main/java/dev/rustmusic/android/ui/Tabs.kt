package dev.rustmusic.android.ui

import androidx.annotation.StringRes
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
import dev.rustmusic.android.R
import dev.rustmusic.android.str

/** Les onglets possibles de la barre du bas : nom, icône, page de départ et description (réglages). */
enum class Tab(@StringRes val labelRes: Int, val icon: ImageVector, val root: Any, @StringRes val detailRes: Int) {
    Home(R.string.core_tab_home, Icons.Rounded.Home, HomeRoute, R.string.core_tab_home_detail),
    Mixes(R.string.core_tab_mixes, Icons.Rounded.Album, MixesRoute, R.string.core_tab_mixes_detail),
    Library(R.string.core_tab_library, Icons.Rounded.LibraryMusic, LibraryRoute, R.string.core_tab_library_detail),
    Search(R.string.core_tab_search, Icons.Rounded.Search, SearchRoute, R.string.core_tab_search_detail),
    Albums(R.string.core_tab_albums, Icons.Rounded.GridView, SectionRoute("Albums"), R.string.core_tab_section_detail),
    Artists(R.string.core_tab_artists, Icons.Rounded.Person, SectionRoute("Artists"), R.string.core_tab_section_detail),
    Songs(R.string.core_tab_songs, Icons.Rounded.MusicNote, SectionRoute("Songs"), R.string.core_tab_section_detail),
    Playlists(R.string.core_tab_playlists, Icons.AutoMirrored.Rounded.QueueMusic, SectionRoute("Playlists"), R.string.core_tab_playlists_detail),
    Genres(R.string.core_tab_genres, Icons.Rounded.Category, SectionRoute("Genres"), R.string.core_tab_section_detail),
    Folders(R.string.core_tab_folders, Icons.Rounded.Folder, SectionRoute("Folders"), R.string.core_tab_folders_detail),
    ;

    val label: String get() = str(labelRes)
    val detail: String get() = str(detailRes)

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
