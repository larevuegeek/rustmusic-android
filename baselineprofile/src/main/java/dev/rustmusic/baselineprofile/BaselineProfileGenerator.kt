package dev.rustmusic.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Génère le profil de l'app : le code exécuté au lancement et dans les écrans principaux sera
 * compilé à l'installation plutôt qu'interprété aux premières utilisations.
 *
 * `./gradlew :app:generateBaselineProfile` (session ouverte sur l'émulateur branché).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        mainJourney()
    }
}
