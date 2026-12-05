package dev.rustmusic.android.data

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ModelsJsonTest {

    private val trackJson = """
        {"id":"t1","path":"/music/Miles/Kind of Blue/01.flac","title":"So What","artist":"Miles Davis",
         "album":"Kind of Blue","track_number":1,"disc_number":null,"duration":562.3,"bits_per_sample":24,
         "sample_rate":96000,"audio_format":"flac","play_count":12,"favorite":true,
         "champ_inconnu":{"le":"serveur peut en ajouter"}}
    """

    @Test fun `un morceau du serveur se lit, champs inconnus et nuls compris`() {
        val t = AppJson.decodeFromString(Track.serializer(), trackJson)
        assertEquals("So What", t.title)
        assertEquals(1, t.trackNumber)
        // null sur un champ non nullable : la valeur par défaut
        assertEquals(1, t.discNumber)
        assertEquals(24, t.bitsPerSample)
        assertTrue(t.favorite)
        assertTrue(t.isAvailable)
        assertNull(t.albumArtist)
    }

    @Test fun `une enveloppe valide se deballe`() {
        val env = AppJson.decodeFromString(Envelope.serializer(ListSerializer(Track.serializer())), """{"valid":true,"data":[$trackJson]}""")
        assertEquals("t1", env.unwrap().single().id)
    }

    @Test fun `une enveloppe refusee donne le message du serveur`() {
        val env = AppJson.decodeFromString(Envelope.serializer(Track.serializer()), """{"valid":false,"errors":{"login":"Identifiants invalides"}}""")
        try {
            env.unwrap(); fail()
        } catch (e: ApiException) {
            assertEquals("Identifiants invalides", e.message)
        }
        try {
            env.requireValid(); fail()
        } catch (e: ApiException) {
            assertEquals("Identifiants invalides", e.message)
        }
    }

    @Test fun `une enveloppe valide mais vide`() {
        val env = AppJson.decodeFromString(Envelope.serializer(Track.serializer()), """{"valid":true,"data":null}""")
        try {
            env.unwrap(); fail()
        } catch (e: ApiException) {
            assertEquals("Réponse vide", e.message)
        }
        env.requireValid() // une écriture n'attend rien : pas d'erreur
    }

    @Test fun `les erreurs se disent en francais`() {
        fun http(code: Int) = HttpException(Response.error<Any>(code, "".toResponseBody()))
        assertEquals("Session expirée, reconnectez-vous", http(401).readable())
        assertEquals("Introuvable", http(404).readable())
        assertEquals("Erreur du serveur (500)", http(500).readable())
        assertEquals("Serveur injoignable. Vérifiez votre connexion.", IOException("timeout").readable())
        assertEquals("Refusé", ApiException("Refusé").readable())
    }

    @Test fun `les regles d'un mix s'envoient au format du serveur`() {
        val rules = SmartRules("any", listOf(
            SmartRule("genre", "is", JsonPrimitive("Jazz")),
            SmartRule("year", "between", JsonArray(listOf(JsonPrimitive("1950"), JsonPrimitive("1969")))),
        ), SmartLimit(50, "random"))
        val json = AppJson.parseToJsonElement(AppJson.encodeToString(SmartRulesBody.serializer(), SmartRulesBody(rules))).jsonObject["rules"]!!.jsonObject
        assertEquals("any", json["match"]!!.jsonPrimitive.content)
        val first = (json["rules"] as JsonArray)[0].jsonObject
        assertEquals(setOf("field", "op", "value"), first.keys) // pas de « match » ni « rules » nuls
        assertEquals("""{"count":50,"sort":"random","desc":false}""", json["limit"].toString())
        // Et ça se relit à l'identique
        assertEquals(SmartRulesBody(rules), AppJson.decodeFromString(SmartRulesBody.serializer(), AppJson.encodeToString(SmartRulesBody.serializer(), SmartRulesBody(rules))))
    }

    @Test fun `un groupe de regles venu du bureau est reconnu`() {
        val r = AppJson.decodeFromString(SmartRule.serializer(), """{"match":"all","rules":[{"field":"genre","op":"is","value":"Rock"}]}""")
        assertTrue(r.isGroup)
        assertFalse(SmartRule("genre", "is", JsonPrimitive("Rock")).isGroup)
    }
}
