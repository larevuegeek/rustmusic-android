package dev.rustmusic.android.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.ui.components.IconRow
import dev.rustmusic.android.ui.theme.Rm

/**
 * Une ligne de réglage : icône d'accent (ou [leading]), titre, sous-titre, et ce qu'on met à droite.
 * [verticalPadding] : 12 dp à côté d'une icône, 16 dans les cartes sans icônes ; [subtitleLines] :
 * lignes du sous-titre au plus.
 */
@Composable
internal fun SettingRow(
    title: String, subtitle: String?, icon: ImageVector? = null, leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null, verticalPadding: Dp = 12.dp, subtitleLines: Int = 2,
    trailing: @Composable () -> Unit = {},
) {
    IconRow(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = verticalPadding),
        leading = leading ?: icon?.let { { Icon(it, null, tint = Rm.colors.accentText, modifier = Modifier.size(22.dp)) } },
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, maxLines = subtitleLines, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing()
    }
}

/** Note discrète sous une carte de réglages : ce que fait le réglage, en une ou deux phrases. */
@Composable
internal fun SettingsNote(text: String) {
    Text(
        text, color = Rm.colors.tertiary, style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
    )
}
