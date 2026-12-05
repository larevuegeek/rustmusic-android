package dev.rustmusic.android.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.plural
import dev.rustmusic.android.str
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.components.ChoiceMenu
import dev.rustmusic.android.ui.components.Grouped
import dev.rustmusic.android.ui.components.RmDialog
import dev.rustmusic.android.ui.components.Separator
import dev.rustmusic.android.ui.components.SizeStyle
import dev.rustmusic.android.ui.components.TextAction
import dev.rustmusic.android.ui.components.formatBytes
import dev.rustmusic.android.ui.theme.Rm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tailles proposées pour le cache d'écoute, en Mo. */
private val CacheSizes = listOf(512, 1024, 2048, 5120, 10240)

private data class Usage(val audio: Long, val tracks: Int, val covers: Long)

/**
 * Stockage : le cache d'écoute (taille au choix, place prise, morceaux gardés en entier) et
 * celui des pochettes, chacun avec « Vider ».
 */
@Composable
fun StorageCard() {
    val context = LocalContext.current
    val app = context.app
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val session by app.store.state.collectAsStateWithLifecycle()
    var version by remember { mutableIntStateOf(0) }
    var sizeMenu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val usage by produceState<Usage?>(null, version) {
        value = withContext(Dispatchers.IO) {
            Usage(app.audioCache.usedBytes, app.audioCache.completeCount, SingletonImageLoader.get(context).diskCache?.size ?: 0)
        }
    }
    val maxBytes = session.audioCacheMb * 1024L * 1024L

    Grouped {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.settings_storage_cache), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp)).clickable { sizeMenu = true }.padding(start = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(sizeLabel(session.audioCacheMb), color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium)
                        Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Rm.colors.secondary, modifier = Modifier.size(18.dp))
                    }
                }
                ChoiceMenu(
                    sizeMenu, stringResource(R.string.settings_storage_cache), CacheSizes.map { sizeLabel(it) }, CacheSizes.indexOf(session.audioCacheMb).coerceAtLeast(0),
                    onDismiss = { sizeMenu = false }, offsetY = 32.dp,
                ) { i ->
                    sizeMenu = false
                    val mb = CacheSizes[i]
                    scope.launch {
                        app.store.update { it.copy(audioCacheMb = mb) }
                        withContext(Dispatchers.IO) { app.audioCache.resize(mb * 1024L * 1024L) }
                        version++
                    }
                }
            }
            Text(
                stringResource(R.string.settings_storage_cache_desc),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 2.dp),
            )
            Spacer(Modifier.height(14.dp))
            // Jauge : place prise sur la limite choisie
            val used = usage?.audio ?: 0L
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Rm.colors.label.copy(alpha = 0.08f))) {
                Box(
                    Modifier.fillMaxHeight().fillMaxWidth((used.toFloat() / maxBytes).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(3.dp)).background(Rm.colors.accent),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    usage?.let { "${formatBytes(it.audio, SizeStyle.Cache)} · ${plural(R.plurals.settings_storage_kept_tracks, it.tracks)}" } ?: "…",
                    color = Rm.colors.secondary, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f),
                )
                if (used > 0) TextAction(stringResource(R.string.settings_clear)) { confirmClear = true }
            }
        }
        Separator(start = 16.dp)
        SettingRow(
            stringResource(R.string.settings_storage_covers), usage?.let { formatBytes(it.covers, SizeStyle.Cache) } ?: "…",
            verticalPadding = 16.dp, subtitleLines = Int.MAX_VALUE,
        ) {
            if ((usage?.covers ?: 0) > 0) TextAction(stringResource(R.string.settings_clear)) {
                scope.launch {
                    val loader = SingletonImageLoader.get(context)
                    loader.memoryCache?.clear()
                    // Effacer le disque prend du temps : jamais sur le fil principal
                    withContext(Dispatchers.IO) { loader.diskCache?.clear() }
                    version++
                    nav.toast(str(R.string.settings_storage_covers_cleared))
                }
            }
        }
    }

    if (confirmClear) {
        RmDialog(
            stringResource(R.string.settings_storage_clear_title), onDismiss = { confirmClear = false }, confirm = stringResource(R.string.settings_clear), danger = true,
            onConfirm = {
                confirmClear = false
                scope.launch {
                    withContext(Dispatchers.IO) { app.audioCache.clear() }
                    version++
                    nav.toast(str(R.string.settings_storage_cache_cleared))
                }
            },
        ) {
            Text(
                stringResource(R.string.settings_storage_clear_text),
                color = Rm.colors.secondary, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun sizeLabel(mb: Int) =
    if (mb >= 1024) stringResource(R.string.settings_size_gb, mb / 1024) else stringResource(R.string.settings_size_mb, mb)
