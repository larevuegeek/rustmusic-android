package dev.rustmusic.android.data

import androidx.annotation.StringRes
import dev.rustmusic.android.R
import dev.rustmusic.android.str
import retrofit2.HttpException
import java.io.IOException

/**
 * Un refus de l'API, avec le message du serveur. [textRes] : un texte de l'app à montrer à la
 * place de [message] (traduit à l'affichage, par [readable]).
 */
class ApiException(message: String, @StringRes val textRes: Int? = null) : Exception(message)

/** Message lisible pour une erreur réseau ou de l'API. */
fun Throwable.readable(): String = when (this) {
    is ApiException -> textRes?.let { str(it) } ?: message ?: str(R.string.core_error_server)
    is HttpException -> when (code()) {
        401 -> str(R.string.core_error_session_expired)
        403 -> str(R.string.core_error_forbidden)
        404 -> str(R.string.core_error_not_found)
        503 -> str(R.string.core_error_busy)
        else -> str(R.string.core_error_server_code, code())
    }
    is IOException -> str(R.string.core_error_unreachable)
    else -> message ?: str(R.string.core_error_unexpected)
}

/**
 * Pour les écritures dont on n'attend rien : le serveur répond souvent `data: null` quand tout va
 * bien. Une requête refusée lève le premier message du serveur, sinon [fallback], sinon « Requête
 * refusée » (traduit à l'affichage).
 */
fun Envelope<*>.requireValid(fallback: String? = null) {
    if (valid) return
    val message = errors.values.firstOrNull() ?: fallback
    throw if (message != null) ApiException(message) else ApiException("Requête refusée", R.string.core_error_request_refused)
}

/** Les données d'une réponse acceptée ; une réponse refusée ou vide lève une [ApiException]. */
fun <T> Envelope<T>.unwrap(): T {
    requireValid()
    return data ?: throw ApiException("Réponse vide", R.string.core_error_empty_response)
}
