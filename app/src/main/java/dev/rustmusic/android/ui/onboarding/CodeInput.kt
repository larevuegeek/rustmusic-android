package dev.rustmusic.android.ui.onboarding

import android.net.Uri
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.components.Overline
import dev.rustmusic.android.ui.theme.MonoStyle
import dev.rustmusic.android.ui.theme.Rm

/**
 * Saisie du code : une case par caractère, en deux blocs de 5 au style des autres champs
 * (même fond, mêmes coins, bordure verte sur le bloc en cours). Un vrai champ invisible reçoit
 * le clavier et le collage ; un lien `rustmusic://` collé lance directement l'appairage.
 */
@Composable
internal fun CodeInput(
    code: String,
    length: Int,
    normalize: (String) -> String,
    onChange: (String) -> Unit,
    onLink: ((Uri) -> Unit)? = null,
    onDone: () -> Unit,
    numeric: Boolean = false,
    autofill: ContentType? = null,
    /** Largeur fixe des cases (centrées) ; sinon elles se partagent toute la largeur. */
    cellWidth: Dp? = null,
) {
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val caret by rememberInfiniteTransition(label = "caret").animateFloat(
        1f, 0.15f, infiniteRepeatable(tween(560), RepeatMode.Reverse), label = "blink",
    )
    // Pas de poignée ni de surlignage de sélection : le champ réel est invisible
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(Color.Transparent, Color.Transparent)) {
        BasicTextField(
            value = TextFieldValue(code, TextRange(code.length)),
            onValueChange = { v ->
                val raw = v.text.trim()
                if (onLink != null && raw.startsWith("rustmusic://")) onLink(Uri.parse(raw)) else onChange(normalize(v.text))
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                keyboardType = if (numeric) KeyboardType.NumberPassword else KeyboardType.Ascii,
                imeAction = ImeAction.Done, autoCorrectEnabled = false,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = TextStyle(color = Color.Transparent),
            modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { focused = it.isFocused }
                .then(if (autofill != null) Modifier.semantics { contentType = autofill } else Modifier),
            decorationBox = { inner ->
                Box {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        for (i in 0 until length) {
                            // 3 dp entre les cases, un espace plus large entre les deux moitiés
                            if (i > 0) Spacer(Modifier.width(if (i == length / 2) (if (cellWidth != null) 16.dp else 10.dp) else (if (cellWidth != null) 6.dp else 3.dp)))
                            CodeCell(code.getOrNull(i), active = focused && i == code.length, caret = caret, modifier = if (cellWidth != null) Modifier.width(cellWidth) else Modifier.weight(1f))
                        }
                    }
                    Box(Modifier.matchParentSize().alpha(0f)) { inner() }
                }
            },
        )
    }
}

/** Une case du code, au style des champs : fond sombre, liseré discret, bordure verte sur la case en cours. */
@Composable
private fun CodeCell(char: Char?, active: Boolean, caret: Float, modifier: Modifier) {
    val c = Rm.colors
    val shape = RoundedCornerShape(10.dp)
    val container = Color.Black.copy(alpha = if (c.isDark) (if (active) 0.36f else 0.28f) else (if (active) 0.06f else 0.04f))
    val edge = when {
        active -> c.accent.copy(alpha = 0.7f)
        char != null -> if (c.isDark) Color.White.copy(alpha = 0.16f) else c.borderStrong
        else -> if (c.isDark) Color.White.copy(alpha = 0.08f) else c.border
    }
    Box(
        modifier.height(42.dp).clip(shape).background(container).border(1.dp, edge, shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            char != null -> Text(char.toString(), color = c.label, style = MonoStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold))
            active -> Box(Modifier.width(2.dp).height(18.dp).graphicsLayer { alpha = caret }.background(c.accent))
            else -> Box(Modifier.size(4.dp).clip(CircleShape).background(c.tertiary.copy(alpha = 0.6f)))
        }
    }
}

/** En-tête d'une saisie de code : « CODE » à gauche, « Coller » à droite. */
@Composable
internal fun CodeHeader(onPaste: () -> Unit) {
    val c = Rm.colors
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Overline(stringResource(R.string.onboard_code_overline), Modifier.padding(start = 4.dp), color = c.heading)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(CircleShape).clickable(onClick = onPaste).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.ContentPaste, null, tint = c.accentText, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
            Text(stringResource(R.string.onboard_paste), color = c.accentText, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Petite indication sous une saisie de code. */
@Composable
internal fun CodeHint(icon: ImageVector, text: String) {
    val c = Rm.colors
    Row(Modifier.fillMaxWidth().padding(start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.tertiary, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = c.tertiary, style = MaterialTheme.typography.bodySmall)
    }
}
