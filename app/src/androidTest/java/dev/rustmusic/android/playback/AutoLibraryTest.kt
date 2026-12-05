package dev.rustmusic.android.playback

import android.content.ComponentName
import android.util.Log
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaBrowser
import androidx.media3.session.SessionToken
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.rustmusic.android.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Parcourt la bibliothèque comme Android Auto : onglets, album, lecture, recherche, pochette.
 * Demande une session ouverte dans l'app sur l'appareil.
 */
@RunWith(AndroidJUnit4::class)
class AutoLibraryTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun log(msg: String) = Log.i("AutoLibraryTest", msg)

    private suspend fun browser(): MediaBrowser =
        MediaBrowser.Builder(context, SessionToken(context, ComponentName(context, PlaybackService::class.java))).buildAsync().await()

    private suspend fun MediaBrowser.children(id: String): List<MediaItem> {
        val result = getChildren(id, 0, 500, null).await()
        assertEquals("enfants de $id", 0, result.resultCode)
        return result.value!!.toList().also { list ->
            log("$id → ${list.size} : " + list.take(6).joinToString(" | ") { "${it.mediaMetadata.title}" })
        }
    }

    @Test
    fun browseLikeAndroidAuto() = runBlocking {
        withContext(Dispatchers.Main) {
            withTimeout(120_000) {
                val b = browser()
                val root = b.getLibraryRoot(null).await().value!!
                val tabs = b.children(root.mediaId)
                // Dans la langue de l'app, quelle que soit celle de l'appareil
                val expected = listOf(R.string.core_tab_home, R.string.core_tab_mixes, R.string.core_tab_playlists, R.string.core_tab_library)
                    .map { context.getString(it) }
                assertEquals(expected, tabs.map { it.mediaMetadata.title.toString() })
                tabs.forEach { assertTrue("onglet ${it.mediaMetadata.title} vide", b.children(it.mediaId).isNotEmpty()) }

                // Bibliothèque → Ajoutés récemment → un album → ses morceaux
                val albums = b.children(AutoLibrary.ALBUMS)
                val album = albums.first()
                val tracks = b.children(album.mediaId)
                assertTrue(tracks.isNotEmpty())
                b.children(AutoLibrary.ARTISTS)
                b.children(AutoLibrary.GENRES)

                // Pochette lue à travers le relais
                val art = album.mediaMetadata.artworkUri!!
                // Hors du fil principal, comme les appels d'Android Auto (autre processus, fil de binder)
                val bytes = withContext(Dispatchers.IO) { context.contentResolver.openInputStream(art)!!.use { it.readBytes().size } }
                log("pochette $art → $bytes octets")
                assertTrue(bytes > 1000)

                // Recherche (vocale ou clavier)
                val search = b.search("Beatles", null).await()
                assertEquals(0, search.resultCode)
                delay(1500)
                val found = b.getSearchResult("Beatles", 0, 50, null).await().value!!.toList()
                log("recherche Beatles → ${found.size} : " + found.take(5).joinToString(" | ") { "${it.mediaMetadata.title}" })
                assertTrue(found.isNotEmpty())

                // Choisir le 2e morceau de l'album : tout l'album part, à partir de lui
                b.setMediaItem(tracks[1.coerceAtMost(tracks.lastIndex)])
                b.prepare(); b.play()
                withTimeout(30_000) { while (b.mediaItemCount < tracks.size || b.playbackState != Player.STATE_READY) delay(200) }
                log("lecture : ${b.currentMediaItem?.mediaMetadata?.title} (${b.currentMediaItemIndex + 1}/${b.mediaItemCount})")
                assertEquals(tracks.size, b.mediaItemCount)
                assertEquals(1.coerceAtMost(tracks.lastIndex), b.currentMediaItemIndex)

                // Un mix (élément jouable) : remplacé par son tirage
                val mix = b.children(AutoLibrary.MIXES).first()
                b.setMediaItem(mix); b.prepare()
                withTimeout(30_000) { while (b.mediaItemCount < 2) delay(200) }
                log("mix ${mix.mediaMetadata.title} → ${b.mediaItemCount} morceaux")
                b.pause()
                b.release()
            }
        }
    }
}
