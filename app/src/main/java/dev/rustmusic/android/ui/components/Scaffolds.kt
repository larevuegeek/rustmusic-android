package dev.rustmusic.android.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.rustmusic.android.R
import dev.rustmusic.android.ui.LocalNavigator
import dev.rustmusic.android.ui.player.AmbientGlow
import dev.rustmusic.android.ui.theme.Rm

/** Hauteur occupée en bas par le mini-lecteur et la barre d'onglets. */
val LocalBottomInset = compositionLocalOf { 0.dp }

/** Écran large (tablette, téléphone pliant ouvert) : barre d'onglets à gauche, mises en page plus larges. */
val LocalWide = compositionLocalOf { false }

/** À partir de cette largeur, l'app passe en mise en page tablette. */
val WideMinWidth = 600.dp

/**
 * Largeur du contenu (l'écran moins la barre latérale), tenue à jour par l'écran principal. Lue
 * aussi par les grilles construites dans les LazyColumn, hors des fonctions @Composable.
 */
object ContentWidth {
    var value by mutableStateOf(0.dp)
    var wide by mutableStateOf(false)
}

/**
 * Écran racine d'un onglet : grand titre en tête de liste, petit titre flouté en haut dès
 * qu'on fait défiler (comme les apps iOS).
 */
@Composable
fun RootScaffold(
    title: String,
    state: LazyListState = rememberLazyListState(),
    trailing: @Composable (() -> Unit)? = null,
    refreshing: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    header: @Composable (() -> Unit)? = null,
    largeTitle: @Composable (() -> Unit)? = null,
    /** Décor fixe derrière la liste : par défaut la lueur d'ambiance (couleur du morceau joué). */
    backdrop: @Composable (() -> Unit)? = { AmbientGlow() },
    /** Par-dessus la liste (ex. l'alphabet des artistes). */
    overlay: @Composable (BoxScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val collapsed by remember { derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 90 } }
    val alpha by animateFloatAsState(if (collapsed) 1f else 0f, label = "bar")
    val bottom = LocalBottomInset.current

    Box(Modifier.fillMaxSize().background(Rm.colors.background)) {
        backdrop?.invoke()
        val list: @Composable () -> Unit = {
            LazyColumn(state = state, contentPadding = PaddingValues(bottom = bottom + 24.dp), modifier = Modifier.fillMaxSize()) {
                item(key = "__top") { Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars)) }
                item(key = "__title") { if (largeTitle != null) largeTitle() else LargeTitle(title, trailing = trailing) }
                if (header != null) item(key = "__header") { header() }
                content()
            }
        }
        if (onRefresh != null) PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh) { list() } else list()
        overlay?.invoke(this)

        // Barre compacte
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { this.alpha = alpha }
                .background(Rm.colors.bar.copy(alpha = 0.94f))
                .statusBarsPadding()
                .height(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider(Modifier.align(Alignment.BottomCenter), thickness = 1.dp, color = Rm.colors.separator)
        }
    }
}

/** Place occupée par la barre du haut d'un [DetailScaffold] (barre d'état comprise). */
@Composable
fun TopBarSpace() {
    // Un seul élément : les enfants d'un item de LazyColumn se superposent
    Spacer(Modifier.statusBarsPadding().height(48.dp))
}

/**
 * Écran de détail (album, artiste, playlist) : chevron de retour, titre qui apparaît en haut
 * quand l'en-tête est passé. [overImage] : l'en-tête est une grande image (boutons sur fond sombre).
 */
@Composable
fun DetailScaffold(
    title: String,
    state: LazyListState = rememberLazyListState(),
    overImage: Boolean = false,
    collapseAfter: Int = 1,
    actions: @Composable (() -> Unit)? = null,
    contentTop: Dp = 0.dp,
    /** Sur grand écran, la largeur maximale du contenu, centré (formulaires). */
    maxContentWidth: Dp? = null,
    content: LazyListScope.() -> Unit,
) {
    val nav = LocalNavigator.current
    // Sur grand écran, l'en-tête en affiche garde son grand titre plus bas : la barre se pose plus tôt
    val threshold = with(LocalDensity.current) { (if (LocalWide.current) 300.dp else 150.dp).toPx() }
    // La barre se pose dès que l'en-tête (premier élément) est presque sorti, sans attendre qu'il ait disparu
    val collapsed by remember {
        derivedStateOf {
            state.firstVisibleItemIndex >= collapseAfter || state.firstVisibleItemIndex in 1 until collapseAfter ||
                state.layoutInfo.visibleItemsInfo.firstOrNull()?.let { it.index == 0 && it.offset + it.size < threshold } == true
        }
    }
    // Le fondu n'est lu qu'au dessin ; la composition ne suit que le passage à mi-chemin
    val alphaState = animateFloatAsState(if (collapsed) 1f else 0f, label = "bar")
    val alpha by alphaState
    val onImage by remember(overImage) { derivedStateOf { overImage && alphaState.value < 0.5f } }
    val bottom = LocalBottomInset.current

    BoxWithConstraints(Modifier.fillMaxSize().background(Rm.colors.background)) {
        // Marges qui ramènent le contenu à [maxContentWidth], centré ; la liste défile toujours sur toute la largeur
        val side = maxContentWidth?.let { ((maxWidth - it) / 2).coerceAtLeast(0.dp) } ?: 0.dp
        val bar = Rm.colors.bar
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(start = side, end = side, top = contentTop, bottom = bottom + 24.dp),
            modifier = Modifier.fillMaxSize(),
            content = content,
        )

        Box(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(bar.copy(alpha = 0.94f * alpha)) }
                .statusBarsPadding()
                .height(48.dp),
        ) {
            if (overImage) SystemBarIcons(lightIcons = onImage || Rm.colors.isDark)
            Row(Modifier.fillMaxSize().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = nav::back) {
                    Box(
                        Modifier.size(40.dp).clip(CircleShape)
                            .background(if (onImage) Color(0x8C0B0D0C) else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBackIos, stringResource(R.string.comp_back),
                            tint = if (onImage) Color.White else Rm.colors.label,
                            modifier = Modifier.size(20.dp).padding(start = 5.dp),
                        )
                    }
                }
                Text(
                    title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).graphicsLayer { this.alpha = alpha }.padding(horizontal = 4.dp),
                )
                actions?.invoke()
            }
            HorizontalDivider(Modifier.align(Alignment.BottomCenter).graphicsLayer { this.alpha = alpha }, thickness = 1.dp, color = Rm.colors.separator)
        }
    }
}
