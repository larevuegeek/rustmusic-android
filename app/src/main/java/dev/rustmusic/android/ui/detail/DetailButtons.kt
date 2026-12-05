package dev.rustmusic.android.ui.detail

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.catching
import dev.rustmusic.android.data.readable
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.Glyphs
import dev.rustmusic.android.ui.components.PrimaryButton
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.glassPill
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.launch

/** Bouton secondaire en verre (la pastille de la barre d'onglets). */
@Composable
internal fun GlassButton(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(50.dp).glassPill(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Rm.colors.label, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = Rm.colors.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Bouton rond en verre de la barre du haut (cœur, « … »). */
@Composable
internal fun GlassRound(icon: ImageVector, description: String, tint: Color = Rm.colors.label, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).glassPill(CircleShape).clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(19.dp)) }
}

/**
 * Lire et Aléatoire sur toute la largeur, sous l'en-tête d'une page de téléphone : la pilule
 * d'accent et le bouton en verre. Les grands écrans ont [PosterButtons].
 */
@Composable
internal fun PlayShuffleButtons(onPlay: () -> Unit, onShuffle: () -> Unit, modifier: Modifier = Modifier, playLabel: String = stringResource(R.string.browse_play)) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PrimaryButton(playLabel, Icons.Rounded.PlayArrow, onPlay, Modifier.weight(1f))
        GlassButton(stringResource(R.string.browse_shuffle), Icons.Rounded.Shuffle, Modifier.weight(1f), onShuffle)
    }
}

/** En haut à droite d'une page : [leading] (le cœur) puis « … ». */
@Composable
internal fun TopActions(onMore: () -> Unit, moreLabel: String = stringResource(R.string.browse_more_options), leading: @Composable () -> Unit = {}) {
    Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        leading()
        GlassRound(Icons.Rounded.MoreHoriz, moreLabel, onClick = onMore)
    }
}

/** Ce que dit le cœur « tout aimer », selon qu'on aime ([like] vrai) ou qu'on retire. */
internal class LikeAllTexts(
    /** La description du cœur vide. */
    val likeLabel: String,
    val dialogTitle: (like: Boolean) -> String,
    val dialogText: (like: Boolean) -> String,
    /** Le toast une fois fait. */
    val done: (like: Boolean) -> String,
)

/**
 * Le cœur qui aime ou retire tous les [tracks]. Retirer demande toujours confirmation ; avec
 * [askToLike] (toute une discographie), aimer aussi, et la boîte attend la fin de l'opération.
 */
@Composable
internal fun LikeAllButton(tracks: List<Track>, texts: LikeAllTexts, askToLike: Boolean) {
    val app = LocalContext.current.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val liked by app.repository.liked.collectAsStateWithLifecycle()
    val allLiked = tracks.isNotEmpty() && tracks.all { it.path in liked }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun setLiked(on: Boolean) = scope.launch {
        catching { tracks.filter { (it.path in liked) != on }.forEach { app.repository.setLiked(it, on) } }
            .onSuccess { nav.toast(texts.done(on)) }
            .onFailure { nav.toast(it.readable()) }
        if (askToLike) { busy = false; confirm = false }
    }

    GlassRound(
        if (allLiked) Glyphs.Liked else Glyphs.Like, if (allLiked) stringResource(R.string.browse_unlike_all) else texts.likeLabel,
        tint = if (allLiked) Rm.colors.accentText else Rm.colors.label,
    ) { if (allLiked || askToLike) confirm = true else setLiked(true) }

    if (confirm) {
        val on = !allLiked
        RmDialog(
            texts.dialogTitle(on), onDismiss = { confirm = false },
            confirm = stringResource(if (on) R.string.browse_like_confirm else R.string.browse_remove), danger = !on, busy = busy,
            onConfirm = {
                if (askToLike) { busy = true; setLiked(on) }
                else { confirm = false; setLiked(false) }
            },
        ) {
            Text(texts.dialogText(on), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
