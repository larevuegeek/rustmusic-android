package dev.rustmusic.android

import dev.rustmusic.android.data.Album
import dev.rustmusic.android.data.Track

/** Un morceau minimal pour les tests : seuls l'identifiant, le chemin et le titre sont requis. */
fun track(
    id: String,
    path: String = "/music/$id.flac",
    title: String = "Titre $id",
    artist: String? = null,
    duration: Double? = null,
    thumbnail: String? = null,
    tags: String? = null,
) = Track(id = id, path = path, title = title, artist = artist, duration = duration, thumbnailPath = thumbnail, tags = tags)

fun album(id: String, year: Int?, genre: String? = null, participation: Boolean = false, cover: String? = "cover-$id.jpg") =
    Album(id = id, libraryId = 1, title = "Album $id", year = year, genre = genre, participation = participation, coverUrl = cover)
