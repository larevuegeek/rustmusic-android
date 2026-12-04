package dev.rustmusic.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.rustmusic.android.ui.theme.Rm
import dev.rustmusic.android.ui.theme.TextFamily

/**
 * Boîte de dialogue de l'app : le panneau sombre du menu de choix (reflet léger, liseré clair),
 * titre Sora ExtraBold, « Annuler » en texte et l'action en pilule (accent, ou rouge si elle
 * retire quelque chose).
 */
@Composable
fun RmDialog(
    title: String,
    onDismiss: () -> Unit,
    confirm: String? = null,
    onConfirm: () -> Unit = {},
    danger: Boolean = false,
    busy: Boolean = false,
    confirmEnabled: Boolean = true,
    dismiss: String = "Annuler",
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Rm.colors
    val shape = RoundedCornerShape(24.dp)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .shadow(28.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(c.surfaceHigh.copy(alpha = 0.98f))
                .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.07f), Color.White.copy(alpha = 0.01f), Color.White.copy(alpha = 0.03f))))
                .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.10f))), shape)
                .padding(start = 22.dp, end = 16.dp, top = 22.dp, bottom = 14.dp),
        ) {
            Text(
                title, color = c.label, modifier = Modifier.padding(end = 6.dp),
                style = TextStyle(fontFamily = TextFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = (-0.02).em),
            )
            Spacer(Modifier.height(10.dp))
            Column(Modifier.padding(end = 6.dp)) { content() }
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dismiss, color = c.secondary, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(CircleShape).clickable(onClick = onDismiss).padding(horizontal = 14.dp, vertical = 10.dp),
                )
                if (confirm != null) {
                    val enabled = confirmEnabled && !busy
                    val bg = if (danger) c.danger.copy(alpha = 0.16f) else c.accent
                    val fg = if (danger) c.danger else c.onAccent
                    Box(
                        Modifier.clip(CircleShape).background(if (enabled) bg else Color.White.copy(alpha = 0.06f))
                            .clickable(enabled = enabled, onClick = onConfirm).padding(horizontal = 18.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = fg, strokeWidth = 2.dp)
                        else Text(confirm, color = if (enabled) fg else Color.White.copy(alpha = 0.38f), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** Interrupteur de l'app : piste d'accent allumée, voile clair éteinte, pastille blanche. */
@Composable
fun RmSwitch(checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val c = Rm.colors
    Switch(
        checked = checked, onCheckedChange = onChange, enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = c.accent, checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White.copy(alpha = 0.85f), uncheckedTrackColor = Color.White.copy(alpha = 0.12f),
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}
