package dev.rustmusic.android.ui.onboarding

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.components.Field
import dev.rustmusic.android.ui.components.GhostButton
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm

/** Connexion sans mot de passe : le code d'appairage créé sur l'interface web (ou un lien collé). */
@Composable
internal fun PairStep(step: Step.Pair, state: OnboardingState, vm: OnboardingViewModel) {
    val c = Rm.colors
    var url by remember { mutableStateOf(step.url ?: "") }
    var code by remember { mutableStateOf("") }
    val ready = code.length == PairCodeLength && url.isNotBlank()
    @Suppress("DEPRECATION") val clipboard = LocalClipboardManager.current
    val submit = { if (ready) vm.pair(url, code) }

    GlassTile(72.dp, 22.dp, Modifier.rise(0)) {
        Icon(Icons.Rounded.Key, null, tint = c.accent, modifier = Modifier.size(32.dp))
    }
    Title(
        stringResource(R.string.onboard_pair_code), stringResource(R.string.onboard_pair_subtitle),
        eyebrow = stringResource(R.string.onboard_pair_eyebrow),
    )

    PremiumCard(Modifier.rise(3)) {
        if (step.url == null) {
            Field(
                url, { url = it }, stringResource(R.string.onboard_server_address),
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next, autoCorrectEnabled = false),
                leading = Icons.Rounded.Link, onGlass = true,
            )
        } else {
            ServerChip(step.name, step.url)
            Spacer(Modifier.height(18.dp))
        }
        Spacer(Modifier.height(8.dp))
        CodeHeader(onPaste = {
            val pasted = clipboard.getText()?.text?.trim().orEmpty()
            if (pasted.startsWith("rustmusic://")) vm.handleUri(Uri.parse(pasted)) else code = normalizePairCode(pasted)
        })
        CodeInput(code, PairCodeLength, ::normalizePairCode, onChange = { code = it }, onLink = vm::handleUri, onDone = submit)
        Spacer(Modifier.height(10.dp))
        CodeHint(Icons.Rounded.Timer, stringResource(R.string.onboard_pair_hint))
        ErrorText(state.error)
        Spacer(Modifier.height(8.dp))
        StepButton(stringResource(R.string.onboard_pair_submit), state.busy, ready, trailing = Icons.AutoMirrored.Rounded.ArrowForward) { submit() }
    }

    Spacer(Modifier.height(18.dp))
    GhostButton(stringResource(R.string.onboard_scan_the_qr), Icons.Rounded.QrCodeScanner, { vm.go(Step.Scan(step)) }, Modifier.fillMaxWidth().rise(4))
    Spacer(Modifier.height(28.dp))
    PairHowTo(Modifier.rise(5))
}

private const val PairCodeLength = 10

/** Le code tel que le serveur l'attend : 10 lettres ou chiffres, sans tiret ni espace (« abcde-fghjk » → « ABCDEFGHJK »). */
private fun normalizePairCode(raw: String) = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(PairCodeLength)

/** Où trouver le code : trois étapes numérotées. */
@Composable
private fun PairHowTo(modifier: Modifier = Modifier) {
    val c = Rm.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Overline(stringResource(R.string.onboard_pair_howto_title), Modifier.padding(start = 4.dp, bottom = 2.dp), color = c.heading)
        listOf(
            stringResource(R.string.onboard_pair_step_open),
            stringResource(R.string.onboard_pair_step_settings),
            stringResource(R.string.onboard_pair_step_create),
        ).forEachIndexed { i, text ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassTile(28.dp, 14.dp) {
                    Text("${i + 1}", color = c.accentText, style = MonoStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                }
                Spacer(Modifier.width(12.dp))
                Text(text, color = c.soft, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
