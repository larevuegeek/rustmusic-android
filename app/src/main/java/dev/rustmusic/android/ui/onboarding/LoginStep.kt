package dev.rustmusic.android.ui.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.components.Field
import dev.rustmusic.android.ui.theme.Rm

/** Identifiant et mot de passe, sur le serveur choisi. */
@Composable
internal fun LoginStep(step: Step.Login, state: OnboardingState, vm: OnboardingViewModel) {
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    val canSubmit = login.isNotBlank() && password.isNotEmpty()

    val submit = { if (canSubmit) vm.login(login, password) }

    Logo()
    Title(
        stringResource(R.string.onboard_login_title), stringResource(R.string.onboard_login_subtitle),
        eyebrow = stringResource(R.string.onboard_login_eyebrow),
    )

    PremiumCard(Modifier.rise(3)) {
        ServerChip(step.name, step.url, onChange = { vm.go(Step.Server) })
        Spacer(Modifier.height(14.dp))
        Field(
            login, { login = it }, stringResource(R.string.onboard_login_username),
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next, capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            leading = Icons.Rounded.Person, onGlass = true, autofill = ContentType.Username + ContentType.EmailAddress,
        )
        Field(
            password, { password = it }, stringResource(R.string.onboard_login_password), password = true,
            keyboard = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            actions = KeyboardActions(onDone = { submit() }),
            leading = Icons.Rounded.Lock, onGlass = true, autofill = ContentType.Password,
        )
        ErrorText(state.error)
        Spacer(Modifier.height(8.dp))
        StepButton(stringResource(R.string.onboard_login_submit), state.busy, canSubmit, trailing = Icons.AutoMirrored.Rounded.ArrowForward) { submit() }
    }

    Spacer(Modifier.height(18.dp))
    AltButtons(
        onScan = { vm.go(Step.Scan(step)) },
        onPair = { vm.go(Step.Pair(step.url, step.name)) },
        Modifier.rise(4),
    )
    Spacer(Modifier.height(14.dp))
    InfoNote(stringResource(R.string.onboard_login_note), Modifier.rise(4))
}

/** Le code à 6 chiffres de l'application d'authentification, après le mot de passe. */
@Composable
internal fun TwoFactorStep(step: Step.TwoFactor, state: OnboardingState, vm: OnboardingViewModel) {
    val c = Rm.colors
    var code by remember { mutableStateOf("") }
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val digits = { raw: String -> raw.filter(Char::isDigit).take(TotpLength) }
    val submit = { if (code.length == TotpLength) vm.verify(step.challenge, code) }

    GlassTile(72.dp, 22.dp, Modifier.rise(0)) {
        Icon(Icons.Rounded.Shield, null, tint = c.accent, modifier = Modifier.size(32.dp))
    }
    Title(
        stringResource(R.string.onboard_2fa_title), stringResource(R.string.onboard_2fa_subtitle),
        eyebrow = stringResource(R.string.onboard_2fa_eyebrow),
    )

    PremiumCard(Modifier.rise(3)) {
        CodeHeader(onPaste = {
            code = digits(clipboard.getText()?.text.orEmpty())
            if (code.length == TotpLength && !state.busy) vm.verify(step.challenge, code)
        })
        CodeInput(
            code, TotpLength, digits,
            onChange = { new ->
                // Toucher le champ (sélection seule) rappelle aussi onChange : on ne renvoie pas le même code
                val changed = new != code
                code = new
                // Le dernier chiffre saisi valide directement, comme sur les sites
                if (changed && new.length == TotpLength && !state.busy) vm.verify(step.challenge, new)
            },
            onDone = submit, numeric = true, autofill = ContentType.SmsOtpCode, cellWidth = 40.dp,
        )
        Spacer(Modifier.height(10.dp))
        CodeHint(Icons.Rounded.Timer, stringResource(R.string.onboard_2fa_hint))
        ErrorText(state.error)
        Spacer(Modifier.height(8.dp))
        StepButton(stringResource(R.string.onboard_2fa_submit), state.busy, code.length == TotpLength, trailing = Icons.AutoMirrored.Rounded.ArrowForward) { submit() }
    }

    Spacer(Modifier.height(18.dp))
    InfoNote(stringResource(R.string.onboard_2fa_note), Modifier.rise(4))
}

private const val TotpLength = 6
