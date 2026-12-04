package dev.rustmusic.android.playback

import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import dev.rustmusic.android.data.AppJson
import dev.rustmusic.android.data.Track

private const val EXTRA_TRACK = "rustmusic.track"

fun Track.toMediaItem(streamUrl: String, artworkUrl: String?): MediaItem {
    val extras = Bundle().apply { putString(EXTRA_TRACK, AppJson.encodeToString(Track.serializer(), this@toMediaItem.copy(tags = null))) }
    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setAlbumArtist(albumArtist)
        .setGenre(genre)
        .setTrackNumber(trackNumber)
        .setDiscNumber(discNumber)
        .setDurationMs(duration?.let { (it * 1000).toLong() })
        .setArtworkUri(artworkUrl?.toUri())
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
        .setExtras(extras)
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(streamUrl.toUri()).build())
        .setMediaMetadata(metadata)
        .build()
}

/** Le morceau d'origine, rangé dans les extras de l'élément. */
fun MediaItem.track(): Track? =
    mediaMetadata.extras?.getString(EXTRA_TRACK)?.let { runCatching { AppJson.decodeFromString(Track.serializer(), it) }.getOrNull() }

fun MediaItem.withPlayableUri(): MediaItem {
    if (localConfiguration != null) return this
    val uri = requestMetadata.mediaUri ?: return this
    return buildUpon().setUri(uri).build()
}
