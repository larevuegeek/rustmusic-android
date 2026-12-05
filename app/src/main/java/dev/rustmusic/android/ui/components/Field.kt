package dev.rustmusic.android.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.theme.Rm

/**
 * Champ de saisie de l'app : cadre arrondi, libellé flottant, accent au focus. [password] ajoute
 * l'œil qui montre le texte ; [onGlass] : posé sur une carte en verre (fond voilé de noir).
 */
@Composable
fun Field(
    value: String, onChange: (String) -> Unit, label: String,
    keyboard: KeyboardOptions = KeyboardOptions.Default, actions: KeyboardActions = KeyboardActions.Default,
    password: Boolean = false,
    leading: ImageVector? = null,
    onGlass: Boolean = false,
    transformation: VisualTransformation = VisualTransformation.None,
    textStyle: TextStyle? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Indique au gestionnaire de mots de passe ce que contient le champ. */
    autofill: ContentType? = null,
) {
    val c = Rm.colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    var visible by remember { mutableStateOf(false) }
    val fill = when {
        !onGlass -> c.background
        focused -> Color.Black.copy(alpha = if (c.isDark) 0.36f else 0.06f)
        else -> Color.Black.copy(alpha = if (c.isDark) 0.28f else 0.04f)
    }
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) }, singleLine = true,
        interactionSource = interaction,
        leadingIcon = leading?.let { icon -> { Icon(icon, null, tint = if (focused) c.accentText else c.secondary, modifier = Modifier.size(20.dp)) } },
        keyboardOptions = keyboard, keyboardActions = actions,
        visualTransformation = if (password && !visible) PasswordVisualTransformation() else transformation,
        textStyle = textStyle ?: LocalTextStyle.current,
        trailingIcon = trailing ?: if (password) {
            {
                IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, stringResource(if (visible) R.string.comp_password_hide else R.string.comp_password_show), tint = c.secondary)
                }
            }
        } else null,
        shape = RoundedCornerShape(14.dp),
        // Fond transparent : Material peindrait aussi le fond derrière le libellé, au-dessus de la bordure.
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedBorderColor = c.accent.copy(alpha = 0.55f),
            unfocusedBorderColor = if (onGlass && c.isDark) Color.White.copy(alpha = 0.08f) else c.border,
            focusedLabelColor = c.accentText, unfocusedLabelColor = c.secondary, cursorColor = c.accent,
            focusedTextColor = c.label, unfocusedTextColor = c.label,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .then(if (autofill != null) Modifier.semantics { contentType = autofill } else Modifier)
            // Le fond, dessiné seulement à l'intérieur du cadre (la bordure commence 8 dp plus bas, sous le libellé)
            .drawBehind {
                val top = 8.dp.toPx()
                drawRoundRect(fill, Offset(0f, top), Size(size.width, size.height - top), CornerRadius(14.dp.toPx()))
            },
    )
}
