package dev.rustmusic.android

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import dev.rustmusic.android.ui.components.formatCount

// Les textes de l'app sont dans res/values*/strings*.xml : le français par défaut (values/, comme
// le serveur, qui se replie sur le français), puis anglais, espagnol, allemand et italien.
// Dans un écran : `stringResource(R.string.x)` et `plural(R.plurals.x, n)`. Hors de Compose
// (erreurs, rappels d'un clic, notifications, Android Auto, widget) : `str(R.string.x)`.

/** Les ressources de l'app, dans sa langue (celle du téléphone, ou celle choisie pour l'app). */
private val res: Resources get() = RustMusicApp.instance.resources

/** Un texte hors de Compose, avec ses éventuels arguments (`%1$s`…). */
fun str(@StringRes id: Int, vararg args: Any): String = res.getString(id, *args)

/**
 * « 1 titre », « 10 638 titres » hors de Compose : le nombre groupé par milliers (`%1$s` dans la
 * ressource), puis le mot accordé selon les règles de la langue.
 */
fun pluralStr(@PluralsRes id: Int, n: Long): String = res.getQuantityString(id, n.quantity(), formatCount(n))

/** « 1 titre », « 10 638 titres » dans un écran. */
@Composable
@ReadOnlyComposable
fun plural(@PluralsRes id: Int, n: Long): String = pluralStringResource(id, n.quantity(), formatCount(n))

@Composable
@ReadOnlyComposable
fun plural(@PluralsRes id: Int, n: Int): String = plural(id, n.toLong())

private fun Long.quantity(): Int = coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
