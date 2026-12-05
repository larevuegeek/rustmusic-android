package dev.rustmusic.android.ui.player

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.rustmusic.android.R
import dev.rustmusic.android.app
import dev.rustmusic.android.data.LyricLine
import dev.rustmusic.android.data.Lyrics
import dev.rustmusic.android.data.Track
import dev.rustmusic.android.data.parseLrc
import dev.rustmusic.android.ui.theme.DisplayFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs

/** Les paroles du morceau : synchronisées (la ligne chantée suit la lecture), en texte simple, ou rien. */
@Composable
fun LyricsPanel(track: Track, modifier: Modifier = Modifier) {
    val app = LocalContext.current.app
    // Serveur injoignable : quelques nouveaux essais avant de le dire (un échec n'est pas une absence)
    val lyrics by produceState<Pair<String, Result<Lyrics?>>?>(null, track.path) {
        var result = app.repository.lyricsResult(track.path)
        for (wait in listOf(3_000L, 10_000L)) {
            if (result.isSuccess) break
            delay(wait)
            result = app.repository.lyricsResult(track.path)
        }
        value = track.path to result
    }
    val loaded = lyrics?.takeIf { it.first == track.path }?.second
    val found = loaded?.getOrNull()

    Box(modifier.fillMaxWidth().padding(top = 6.dp).fadeEdges()) {
        when {
            loaded == null -> CircularProgressIndicator(Modifier.align(Alignment.Center).size(28.dp), color = OnPlayer, strokeWidth = 2.dp)
            loaded.isFailure -> EmptyPanel(R.drawable.ph_microphone_stage_duotone, stringResource(R.string.player_lyrics_unavailable_title), stringResource(R.string.player_lyrics_unavailable_text), Modifier.align(Alignment.Center))
            !found?.synced.isNullOrBlank() -> SyncedLyrics(remember(found) { parseLrc(found!!.synced!!) })
            !found?.plain.isNullOrBlank() -> Text(
                found!!.plain!!,
                color = OnPlayer.copy(alpha = 0.88f), style = LyricStyle.copy(fontSize = 21.sp, lineHeight = 30.sp),
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 24.dp, bottom = 64.dp),
            )
            else -> EmptyPanel(R.drawable.ph_microphone_stage_duotone, stringResource(R.string.player_lyrics_empty_title), stringResource(R.string.player_lyrics_empty_text), Modifier.align(Alignment.Center))
        }
    }
}

/** Le texte des paroles : Sora extra-grasse, serrée, comme les titres de l'app. */
private val LyricStyle = TextStyle(fontFamily = DisplayFamily, fontWeight = FontWeight.ExtraBold, fontSize = 27.sp, lineHeight = 34.sp, letterSpacing = (-0.02).em)

/** Panneau vide : l'icône duotone du bureau, un titre et une phrase. */
@Composable
private fun EmptyPanel(@DrawableRes icon: Int, title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(icon), null, tint = OnPlayer.copy(alpha = 0.55f), modifier = Modifier.size(54.dp))
        Spacer(Modifier.height(14.dp))
        Text(title, color = OnPlayer, fontFamily = DisplayFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(text, color = OnPlayer.copy(alpha = 0.55f), fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SyncedLyrics(lines: List<LyricLine>) {
    val player = LocalContext.current.app.player
    val position by player.position.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val current by remember(lines) {
        derivedStateOf { lines.indexOfLast { it.timeMs <= position + 250 }.coerceAtLeast(0) }
    }
    var userScrolling by remember { mutableStateOf(false) }

    // Seul un glissement du doigt suspend le suivi : le défilement automatique ne compte pas
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collectLatest { interaction ->
            when (interaction) {
                is DragInteraction.Start -> userScrolling = true
                is DragInteraction.Stop, is DragInteraction.Cancel -> { delay(2500); userScrolling = false }
            }
        }
    }
    LaunchedEffect(current) {
        if (!userScrolling && lines.isNotEmpty()) {
            listState.animateScrollToItem(current, scrollOffset = -listState.layoutInfo.viewportSize.height / 4)
        }
    }

    LazyColumn(state = listState, contentPadding = PaddingValues(top = 40.dp, bottom = 200.dp), modifier = Modifier.fillMaxSize()) {
        items(lines.size) { i ->
            val line = lines[i]
            val active = i == current
            val distance = abs(i - current)
            // La ligne chantée est nette ; les autres s'estompent et se floutent avec la distance
            val alpha by animateFloatAsState(
                when { active -> 1f; userScrolling -> 0.6f; distance == 1 -> 0.42f; else -> 0.26f }, label = "lyric",
            )
            val blur by animateDpAsState(if (active || userScrolling) 0.dp else (minOf(distance, 3) * 1.1f).dp, label = "lyricBlur")
            val scale by animateFloatAsState(if (active) 1f else 0.97f, label = "lyricScale")
            Text(
                line.text.ifBlank { "♪" },
                color = OnPlayer, style = LyricStyle,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { player.seekTo(line.timeMs) }
                    .graphicsLayer {
                        this.alpha = alpha; scaleX = scale; scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    // Comme blur(blur, BlurredEdgeTreatment.Unbounded), mais le rayon animé n'est lu qu'au dessin
                    .then(
                        if (Build.VERSION.SDK_INT >= 31) Modifier.graphicsLayer {
                            val radius = blur.toPx()
                            renderEffect = if (radius > 0f) BlurEffect(radius, radius, TileMode.Decal) else null
                        } else Modifier,
                    )
                    .padding(vertical = 10.dp, horizontal = 4.dp),
            )
        }
    }
}
