package dev.rustmusic.android.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Pixels de la lueur par dp d'icône : le flou efface tout détail, une demi-résolution suffit. */
private const val GlowScale = 0.5f

/** Les lueurs déjà calculées, par icône, couleur, taille et flou. */
private val glows = LruCache<String, Glow>(64)

/** Une lueur : l'image floutée et sa marge autour de l'icône, rapportée au côté de l'icône. */
private class Glow(val image: ImageBitmap, val margin: Float)

/**
 * La lueur floue d'une icône, de couleur [color], au rendu de `Icon(tint = color)` suivi de
 * `Modifier.blur(radius, BlurredEdgeTreatment.Unbounded)` : calculée une fois puis mise en cache,
 * elle ne coûte plus qu'une image à dessiner (grilles de genres qui défilent). [modifier] donne la
 * taille de l'icône ; la lueur déborde autour.
 */
@Composable
fun GlowIcon(@DrawableRes icon: Int, color: Color, radius: Dp, side: Dp, modifier: Modifier) {
    val context = LocalContext.current
    val key = "$icon-${color.toArgb()}-${side.value}-${radius.value}"
    val glow by produceState(glows.get(key), key) {
        if (value == null) value = withContext(Dispatchers.Default) { renderGlow(context, icon, color, radius, side) }.also { glows.put(key, it) }
    }
    Spacer(
        modifier.drawBehind {
            val g = glow ?: return@drawBehind
            val margin = (size.width * g.margin).roundToInt()
            drawImage(
                g.image,
                dstOffset = IntOffset(-margin, -margin),
                dstSize = IntSize(size.width.roundToInt() + 2 * margin, size.height.roundToInt() + 2 * margin),
            )
        },
    )
}

/** Dessine l'icône en masque, la floute, puis la teinte : un flou d'une forme unie, sans halo sombre. */
private fun renderGlow(context: Context, @DrawableRes icon: Int, color: Color, radius: Dp, side: Dp): Glow {
    val iconPx = (side.value * GlowScale).roundToInt().coerceAtLeast(1)
    val sigma = blurSigma(radius.value) * GlowScale
    val pad = ceil(3 * sigma).toInt()
    val full = iconPx + 2 * pad
    val bitmap = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
    ContextCompat.getDrawable(context, icon)?.mutate()?.apply {
        setTint(android.graphics.Color.WHITE)
        setBounds(pad, pad, pad + iconPx, pad + iconPx)
        draw(Canvas(bitmap))
    }
    val pixels = IntArray(full * full)
    bitmap.getPixels(pixels, 0, full, 0, 0, full, full)
    // Couleur unie partout : seul l'alpha se floute, puis la teinte et son opacité s'appliquent
    for (i in pixels.indices) pixels[i] = (pixels[i] and 0xFF000000.toInt()) or 0xFFFFFF
    gaussianBlur(pixels, full, full, sigma)
    val argb = color.toArgb()
    val rgb = argb and 0xFFFFFF
    val alpha = (argb ushr 24) / 255f
    for (i in pixels.indices) pixels[i] = (((pixels[i] ushr 24) * alpha).roundToInt() shl 24) or rgb
    bitmap.setPixels(pixels, 0, full, 0, 0, full, full)
    return Glow(bitmap.asImageBitmap(), pad.toFloat() / iconPx)
}
