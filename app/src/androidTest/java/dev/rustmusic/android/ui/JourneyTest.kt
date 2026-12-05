package dev.rustmusic.android.ui

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Les parcours principaux, comme un utilisateur : onglets, album, lecture et pause, lecteur et
 * ses panneaux, recherche, éditeur de mix. Demande une session ouverte dans l'app sur l'appareil
 * (serveur de test). Rien n'est enregistré sur le serveur ; la lecture est mise en pause à la fin.
 */
@RunWith(AndroidJUnit4::class)
class JourneyTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val context = instrumentation.targetContext

    /** Le salut de l'accueil, qui change avec l'heure. */
    private val Home: BySelector = By.text(Pattern.compile("^(Bonjour|Bon après-midi|Bonsoir).*"))

    /** Le champ de recherche (son texte d'aide n'est pas exposé à l'accessibilité). */
    private val SearchField: BySelector = By.clazz("android.widget.EditText")

    /** La langue de l'app avant le test (vide : celle du téléphone), rendue à la fin. */
    private var appLocales = ""

    @Before fun launch() {
        // Les parcours cherchent les textes français : l'app est mise en français pendant le test,
        // quelle que soit la langue de l'appareil
        appLocales = device.executeShellCommand("cmd locale get-app-locales ${context.packageName}")
            .substringAfter('[', "").substringBefore(']', "")
        device.executeShellCommand("cmd locale set-app-locales ${context.packageName} --locales fr-FR")
        device.pressHome()
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        need(Home, "L'accueil (ouvrez une session dans l'app avant de lancer les tests)", 30_000)
        device.waitForIdle()
    }

    // La lecture ne continue pas après les tests
    @After fun pause() {
        device.findObject(By.res("now-playing"))?.let { device.pressBack(); device.pressBack() }
        device.findObject(By.res("mini-player"))?.findObject(By.desc("Pause"))?.click()
        // Sans --locales : de nouveau la langue du téléphone
        val restore = if (appLocales.isBlank()) "" else " --locales $appLocales"
        device.executeShellCommand("cmd locale set-app-locales ${context.packageName}$restore")
    }

    // ─── Parcours ───

    @Test fun lesOngletsSOuvrent() {
        openTab("Mix")
        need(By.text("Vos mix"), "La section « Vos mix »")
        openTab("Bibliothèque")
        need(By.text("Albums"), "La section Albums de la bibliothèque")
        openTab("Rechercher")
        need(SearchField, "Le champ de recherche")
        openTab("Écouter")
        need(Home, "L'accueil")
    }

    @Test fun unAlbumSeLitPuisSeMetEnPause() {
        playFirstAlbum()
        val start = elapsed()
        Thread.sleep(3_500)
        val later = elapsed()
        assertTrue("La lecture avance ($start s → $later s)", later >= start + 2)

        need(By.res("mini-player"), "Le mini-lecteur").findObject(By.desc("Pause"))!!.click()
        need(By.desc("Lecture"), "Le bouton Lecture après la pause")
        val paused = elapsed()
        Thread.sleep(2_000)
        assertEquals("Le temps ne bouge plus en pause", paused, elapsed())
    }

    @Test fun leLecteurOuvreSesPanneaux() {
        if (device.findObject(By.res("mini-player")) == null) playFirstAlbum()
        // Sur la pochette et le titre : sur un grand écran, le centre du mini-lecteur est son bouton lecture
        need(By.res("mini-player"), "Le mini-lecteur").visibleBounds.let { device.click(it.left + 60, it.centerY()) }
        need(By.res("now-playing"), "Le lecteur plein écran")
        for (panel in listOf("Paroles", "Infos", "À suivre")) {
            need(By.text(panel), "L'onglet $panel du lecteur").click()
            device.waitForIdle()
            assertTrue("Le lecteur reste ouvert sur $panel", device.hasObject(By.res("now-playing")))
        }
        // Retour : d'abord le panneau se referme, puis le lecteur
        device.pressBack()
        device.pressBack()
        assertTrue("Le lecteur se ferme", device.wait(Until.gone(By.res("now-playing")), 5_000))
        need(By.res("mini-player"), "Le mini-lecteur après fermeture")
    }

    @Test fun laRechercheTrouveUnAlbum() {
        openTab("Bibliothèque")
        openAlbumsSection()
        val title = need(By.res("album-card"), "Une pochette d'album")
            .children.firstNotNullOfOrNull { it.text?.takeIf(String::isNotBlank) }
            ?: throw AssertionError("Un titre d'album")
        openTab("Rechercher")
        need(SearchField, "Le champ de recherche").text = title
        // Le texte tapé, puis au moins un résultat qui porte ce titre
        assertTrue(
            "« $title » dans les résultats",
            device.wait({ device.findObjects(By.text(title)).size >= 2 }, 15_000),
        )
    }

    @Test fun lEditeurDeMixCompteLesTitresSansRienEnregistrer() {
        openTab("Mix")
        scrollUntil(By.text("Créer un mix")).click()
        need(By.text("Nouveau mix"), "L'éditeur de mix")
        need(By.text("Complétez un ingrédient"), "L'aperçu vide")
        // L'ingrédient proposé (« Genre contient ») : sa valeur est le second champ, sous le nom
        need(SearchField, "Les champs de l'éditeur")
        val fields = device.findObjects(SearchField).sortedBy { it.visibleBounds.top }
        assertTrue("Le nom et la valeur de l'ingrédient", fields.size >= 2)
        fields[1].text = "Rock"
        // Le serveur compte les titres qui suivent, en direct
        need(By.textContains("ces ingrédients"), "Le compte des titres", 15_000)
        assertTrue(
            "Des titres de rock dans la bibliothèque de test",
            device.wait({ device.hasObject(By.textEndsWith("suivent ces ingrédients")) || device.hasObject(By.textEndsWith("suit ces ingrédients")) }, 15_000),
        )
        // Un second ingrédient fait apparaître le choix « tous » ou « au moins un »
        scrollUntil(By.text("Ajouter un ingrédient")).click()
        need(By.text("Au moins un"), "Le choix tous ou au moins un")
        // Quitter sans enregistrer (le clavier d'abord, s'il est ouvert)
        device.pressBack()
        if (!device.wait(Until.gone(By.text("Nouveau mix")), 2_000)) device.pressBack()
        assertTrue("L'éditeur se ferme", device.wait(Until.gone(By.text("Nouveau mix")), 5_000))
        need(By.text("Créer un mix"), "Retour à l'onglet Mix")
    }

    // ─── Aides ───

    private fun need(selector: BySelector, what: String, timeout: Long = 10_000): UiObject2 =
        device.wait(Until.findObject(selector), timeout) ?: throw AssertionError("$what : introuvable")

    /** Un onglet du bas : le plus bas des éléments qui portent ce nom. */
    private fun openTab(label: String) {
        need(By.text(label), "L'onglet $label")
        device.findObjects(By.text(label)).maxBy { it.visibleBounds.centerY() }.click()
        device.waitForIdle()
    }

    private fun openAlbumsSection() {
        need(By.text("Albums"), "La section Albums")
        device.findObjects(By.text("Albums")).minBy { it.visibleBounds.centerY() }.click()
        need(By.res("album-card"), "Une pochette d'album", 15_000)
    }

    private fun playFirstAlbum() {
        openTab("Bibliothèque")
        openAlbumsSection()
        device.findObject(By.res("album-card")).click()
        need(By.text("Lire"), "Le bouton Lire de l'album", 15_000).click()
        need(By.res("mini-time"), "Le temps du mini-lecteur", 15_000)
        // Le temps de charger le début du morceau
        device.wait({ elapsed() >= 1 }, 15_000)
    }

    /** Les secondes écoulées, lues dans « 1:23 / 3:51 » du mini-lecteur. */
    private fun elapsed(): Int {
        repeat(3) {
            try {
                val text = need(By.res("mini-time"), "Le temps du mini-lecteur").text
                return text.substringBefore(" / ").split(":").fold(0) { acc, part -> acc * 60 + part.trim().toInt() }
            } catch (_: StaleObjectException) {
                // Le texte change chaque seconde : on le relit
            }
        }
        throw AssertionError("Temps du mini-lecteur illisible")
    }

    /**
     * Défiler jusqu'à voir [selector] dans le haut de l'écran : un élément déjà là mais caché sous
     * la barre d'onglets (ou le mini-lecteur) ne recevrait pas le toucher.
     */
    private fun scrollUntil(selector: BySelector): UiObject2 {
        val h = device.displayHeight
        repeat(10) {
            device.findObject(selector)?.takeIf { it.visibleBounds.centerY() in (h * 0.12).toInt()..(h * 0.7).toInt() }?.let { return it }
            // Un glissement vertical lent au milieu (la première liste « scrollable » peut être une
            // rangée horizontale, et un geste rapide lancerait la liste bien au-delà)
            val x = device.displayWidth / 2
            device.swipe(x, h * 6 / 10, x, h * 4 / 10, 120)
            Thread.sleep(700)
        }
        return need(selector, "$selector après défilement")
    }

    private fun UiDevice.wait(condition: () -> Boolean, timeout: Long): Boolean {
        val end = System.currentTimeMillis() + timeout
        while (System.currentTimeMillis() < end) {
            if (runCatching(condition).getOrDefault(false)) return true
            Thread.sleep(250)
        }
        return false
    }
}
