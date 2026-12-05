package dev.rustmusic.android.playback

import androidx.media3.common.Player
import dev.rustmusic.android.data.AppJson
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class PlayerQueueTest {

    private fun events(vararg e: Int): (Int) -> Boolean = { it in e }

    @Test fun `le premier etat relit toute la file`() {
        assertEquals(Rebuild.Queue, rebuildFor(full = true, events()))
        assertEquals(Rebuild.Queue, rebuildFor(full = true, events(Player.EVENT_IS_PLAYING_CHANGED)))
    }

    @Test fun `un changement de file la relit`() {
        assertEquals(Rebuild.Queue, rebuildFor(full = false, events(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_IS_PLAYING_CHANGED)))
    }

    @Test fun `changer de morceau ou d'ordre ne relit que l'ordre`() {
        for (e in listOf(
            Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
            Player.EVENT_REPEAT_MODE_CHANGED, Player.EVENT_POSITION_DISCONTINUITY,
        )) {
            assertEquals(Rebuild.Order, rebuildFor(full = false, events(e, Player.EVENT_IS_PLAYING_CHANGED)))
        }
    }

    @Test fun `lecture, pause et chargement ne relisent rien`() {
        val cheap = events(
            Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED,
            Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_IS_LOADING_CHANGED, Player.EVENT_MEDIA_METADATA_CHANGED,
        )
        assertEquals(Rebuild.None, rebuildFor(full = false, cheap))
    }

    @Test fun `une liste de meme contenu reste la meme instance`() {
        val old = listOf(track("a"), track("b"))
        val same = old.toList()
        assertSame(old, same.orSame(old))
        val other = listOf(track("a"))
        assertSame(other, other.orSame(old))
        assertSame(other, other.orSame(null))
    }

    @Test fun `un morceau n'est decode qu'une fois`() {
        val json = AppJson.encodeToString(Track.serializer(), track("dec-1", title = "Une fois"))
        val first = DecodedTracks.decode(json)
        assertEquals("Une fois", first?.title)
        // Même texte, autre instance (relu depuis un autre élément) : le même morceau décodé
        assertSame(first, DecodedTracks.decode(String(json.toCharArray())))
        assertNull(DecodedTracks.decode("pas du json"))
        assertSame(first, DecodedTracks.decode(json))
    }

    @Test fun `le morceau range a la creation est celui qu'on relirait`() {
        val gains = """{"custom_tags":[["REPLAYGAIN_TRACK_GAIN","-6.43 dB"],["LABEL","X"]]}"""
        val original = track("dec-2", artist = "Artiste", duration = 201.37, thumbnail = "c.jpg", tags = gains)
            .copy(trackNumber = 3, favorite = true, rating = 4.5, libraryId = 2)
        val stored = original.copy(tags = original.gainTagsOnly())
        val json = AppJson.encodeToString(Track.serializer(), stored)
        // Ce que garde le cache à la création de l'élément équivaut au décodage de son texte
        assertEquals(stored, AppJson.decodeFromString(Track.serializer(), json))
        DecodedTracks.put(json, stored)
        assertSame(stored, DecodedTracks.decode(json))
    }

    @Test fun `la suite et le passe d'un appareil du reseau`() {
        val queue = (0 until 450).map { track("q$it") }
        for (index in listOf(0, 1, 199, 200, 201, 250, 449)) {
            val around = Around(queue, index)
            // Les mêmes listes que l'ancien calcul
            assertEquals(queue.withIndex().drop(index + 1).take(200), around.upNext)
            assertEquals(queue.withIndex().take(index).toList().takeLast(200), around.played)
        }
        val empty = Around(emptyList(), 0)
        assertEquals(emptyList<IndexedValue<Track>>(), empty.upNext)
        assertEquals(emptyList<IndexedValue<Track>>(), empty.played)
    }
}
