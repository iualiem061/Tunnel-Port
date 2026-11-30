package com.tunport.vpn

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.toArgb
import com.tunport.vpn.ui.components.tunnelSquares
import com.tunport.vpn.ui.theme.Amber
import kotlin.math.max
import kotlin.math.roundToInt

/** The large icon's size: the notification templates' right icon. */
internal const val TUNNEL_LARGE_ICON_DP = 48

/** "Back to normal" keeps a fading trace of the tunnel: the outer square at a third (the canvas's recovered board). */
internal const val TUNNEL_RECOVERED_LARGE_ICON_DEPTH = 0.35f

/** The large icon's tile, so the amber tunnel reads on light and dark shades alike (the canvas's Android board). */
private const val TUNNEL_LARGE_ICON_TILE_COLOR = 0xFF161616.toInt()

/** The tile's corner radius and the tunnel's size, relative to the tile: 12 and 32 of 44 on the canvas. */
private const val TUNNEL_LARGE_ICON_CORNER = 12f / 44f
private const val TUNNEL_LARGE_ICON_TUNNEL = 32f / 44f

/** The flag large icon's corner radius, relative to its side (8 of 44 on the canvas). */
private const val FLAG_LARGE_ICON_CORNER = 8f / 44f

/**
 * The connected location's flag as the notification's large icon: the
 * project's own flag art (res/drawable/flag_&lt;cc&gt;), center-cropped to the
 * square and given rounded corners, as the app's rounded-rectangle flag
 * treatment does. The notification shows a real image, never an emoji: an
 * emoji flag is a font glyph the shade may render as the wrong art or as
 * letter pair (the regional-indicator pairs on many Samsung shades).
 *
 * [source] is the decoded flag drawable's bitmap; null when it did not decode
 * (the caller then leaves the notification's large icon unset).
 */
internal fun countryFlagLargeIconBitmap(sizePx: Int, source: Bitmap): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val size = sizePx.toFloat()
    val corner = size * FLAG_LARGE_ICON_CORNER
    // the mask: the rounded square the flag fills
    val mask = Paint(Paint.ANTI_ALIAS_FLAG)
    canvas.drawRoundRect(0f, 0f, size, size, corner, corner, mask)
    // the flag, center-cropped to cover the square (flags ship at their true
    // aspect ratio; stretching one would slant its emblem)
    val scale = max(size / source.width, size / source.height)
    val dstW = (source.width * scale).roundToInt().coerceAtLeast(1)
    val dstH = (source.height * scale).roundToInt().coerceAtLeast(1)
    val crop = Bitmap.createScaledBitmap(source, dstW, dstH, true)
    val left = (sizePx - dstW) / 2f
    val top = (sizePx - dstH) / 2f
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }
    canvas.drawBitmap(crop, left, top, fill)
    return bitmap
}

/** Decodes the flag drawable [resId] as a bitmap, null when it is not bitmap art. */
internal fun countryFlagSourceBitmap(context: Context, resId: Int): Bitmap? =
    (context.getDrawable(resId) as? BitmapDrawable)?.bitmap

/**
 * The VPN notification's large icon while the connection is slow
 * (apple/DELAY.md §7.2): the amber tunnel on a dark rounded tile, [sizePx]
 * square, showing [depth] squares. A fractional depth draws its last square
 * partly faded, as the "back to normal" icon does. The geometry is
 * [tunnelSquares], the same as the connect screen's indicator.
 */
internal fun tunnelLargeIconBitmap(sizePx: Int, depth: Float): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val size = sizePx.toFloat()
    val corner = size * TUNNEL_LARGE_ICON_CORNER
    canvas.drawRoundRect(
        0f,
        0f,
        size,
        size,
        corner,
        corner,
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = TUNNEL_LARGE_ICON_TILE_COLOR },
    )

    val tunnelSize = size * TUNNEL_LARGE_ICON_TUNNEL
    val inset = (size - tunnelSize) / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        // square corners: rounded ones soften the tunnel
        strokeJoin = Paint.Join.MITER
        color = Amber.toArgb()
    }
    tunnelSquares(tunnelSize).forEachIndexed { index, square ->
        val visibility = (depth - index).coerceIn(0f, 1f)
        if (visibility <= 0f) {
            return@forEachIndexed
        }
        paint.strokeWidth = square.strokeWidth
        paint.alpha = (255f * visibility * square.opacity).roundToInt()
        canvas.drawRect(
            inset + square.start,
            inset + square.start,
            inset + square.end,
            inset + square.end,
            paint,
        )
    }
    return bitmap
}
