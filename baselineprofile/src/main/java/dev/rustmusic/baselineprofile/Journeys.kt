package dev.rustmusic.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.Until

const val PACKAGE = "dev.rustmusic.android"

/** Lancer l'app et attendre l'accueil (session déjà ouverte sur l'appareil). */
fun MacrobenchmarkScope.startAndWaitForHome() {
    pressHome()
    startActivityAndWait()
    // Le splash animé passe, puis l'accueil (« Bonjour, … », « Bonsoir, … » selon l'heure) ; sinon on est sur la connexion
    check(device.wait(Until.hasObject(By.text(java.util.regex.Pattern.compile("^(Bonjour|Bon après-midi|Bonsoir).*"))), 20_000)) {
        "Accueil introuvable : ouvrez une session dans l'app sur cet appareil avant de lancer la mesure"
    }
    device.waitForIdle()
}

/** Faire défiler la liste principale de l'écran courant, aller puis retour. */
fun MacrobenchmarkScope.scrollMain() {
    listOf(Direction.DOWN, Direction.DOWN, Direction.UP).forEach { fling(it) }
}

/** Un geste sur la liste, retrouvée à chaque fois (Compose la recompose en défilant). */
private fun MacrobenchmarkScope.fling(direction: Direction) {
    repeat(3) {
        val list = device.findObject(By.scrollable(true)) ?: return
        try {
            list.setGestureMargin(device.displayWidth / 5)
            list.fling(direction)
            device.waitForIdle()
            return
        } catch (_: StaleObjectException) {
            // Nœud remplacé entre-temps : on recommence avec le nouveau
        }
    }
}

/** Toucher un onglet du bas par son nom, s'il est dans la barre. */
fun MacrobenchmarkScope.openTab(label: String): Boolean {
    val tab = device.findObject(By.text(label)) ?: return false
    tab.click()
    device.wait(Until.hasObject(By.scrollable(true)), 5_000)
    device.waitForIdle()
    return true
}

/** Le parcours type : accueil, puis chaque onglet principal, en faisant défiler. */
fun MacrobenchmarkScope.mainJourney() {
    startAndWaitForHome()
    scrollMain()
    listOf("Mix", "Bibliothèque", "Playlists", "Rechercher").forEach { label ->
        if (openTab(label) && label != "Rechercher") scrollMain()
    }
    openTab("Écouter")
}
