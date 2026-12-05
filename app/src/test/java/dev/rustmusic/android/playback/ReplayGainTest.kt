package dev.rustmusic.android.playback

import dev.rustmusic.android.data.AppJson
import dev.rustmusic.android.track
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReplayGainTest {

    private fun tags(vararg pairs: Pair<String, String>) =
        """{"title":"x","custom_tags":[${pairs.joinToString(",") { (k, v) -> """["$k","$v"]""" }}]}"""

    @Test fun `les gains se lisent dans les tags bruts`() {
        val t = track("1", tags = tags("replaygain_track_gain" to "-6.43 dB", "REPLAYGAIN_ALBUM_GAIN" to "+1,5 dB"))
        assertEquals(Gains(-6.43f, 1.5f), t.gains())
    }

    @Test fun `des tags absents, illisibles ou absurdes ne donnent aucun gain`() {
        assertEquals(Gains(null, null), track("1").gains())
        assertEquals(Gains(null, null), track("1", tags = "pas du json").gains())
        assertEquals(Gains(null, null), track("1", tags = "{cassé").gains())
        assertEquals(Gains(null, null), track("1", tags = tags("REPLAYGAIN_TRACK_GAIN" to "99999 dB")).gains())
        assertEquals(Gains(null, null), track("1", tags = tags("REPLAYGAIN_TRACK_GAIN" to "fort")).gains())
    }

    @Test fun `la file garde seulement les tags ReplayGain`() {
        val t = track("1", tags = tags("ARTIST" to "A", "REPLAYGAIN_TRACK_GAIN" to "-3 dB", "LABEL" to "B"))
        val kept = AppJson.parseToJsonElement(t.gainTagsOnly()!!).jsonObject["custom_tags"]!!.jsonArray
        assertEquals(1, kept.size)
        // Et ce qu'on a gardé se relit pareil
        assertEquals(Gains(-3f, null), track("2", tags = t.gainTagsOnly()).gains())
    }

    @Test fun `sans ReplayGain, rien a garder`() {
        assertNull(track("1", tags = tags("ARTIST" to "A")).gainTagsOnly())
        assertNull(track("1").gainTagsOnly())
    }
}
