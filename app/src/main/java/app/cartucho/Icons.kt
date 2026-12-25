package app.cartucho

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Iconos propios, dibujados con trazo sobre una cuadrícula de 24 × 24. */
private val ICONS = mapOf(
    "search" to "M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16.2 16.2L20.5 20.5",
    "bt" to "M7 7L17 17L12 21.5V2.5L17 7L7 17",
    "volume" to "M4 9.5H7.5L12 5.5V18.5L7.5 14.5H4ZM15.5 9a4.5 4.5 0 0 1 0 6M18 6.5a8 8 0 0 1 0 11",
    "mute" to "M4 9.5H7.5L12 5.5V18.5L7.5 14.5H4ZM16 9.5L21 14.5M21 9.5L16 14.5",
    "sun" to "M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8M12 2.5V4.5M12 19.5V21.5M2.5 12H4.5M19.5 12H21.5M5.3 5.3L6.7 6.7M17.3 17.3L18.7 18.7M5.3 18.7L6.7 17.3M17.3 6.7L18.7 5.3",
    "tune" to "M4 7H13M19 7H20M16 4.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5M4 17H5M11 17H20M8 14.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5",
    "home" to "M4 11L12 4L20 11V20H14.5V14H9.5V20H4Z",
    "folder" to "M3.5 6H9.5L11.5 8.5H20.5V18.5H3.5Z",
    "refresh" to "M18.7 14a7 7 0 1 1-1.2-6.3L19.5 9.5M19.5 4.5V9.5H14.5",
    "pad" to "M7.5 7H16.5C20 7 22 12 21.4 15.5C20.8 18.5 18 18 16.5 15.5H7.5C6 18 3.2 18.5 2.6 15.5C2 12 4 7 7.5 7ZM8 9.5V13M6.2 11.2H9.8M16 11.2V11.3",
    "contrast" to "M12 4a8 8 0 1 0 0 16a8 8 0 1 0 0-16M12 4V20M15 6.5V17.5M18 9V15",
    "list" to "M4 6H20M4 12H20M4 18H20",
    "box" to "M3.5 5H20.5V9.5H3.5ZM5 9.5V19.5H19V9.5M10 13.5H14",
    "disk" to "M4 6.5C4 3.2 20 3.2 20 6.5C20 9.8 4 9.8 4 6.5V17.5C4 20.8 20 20.8 20 17.5V6.5M4 12C4 15.3 20 15.3 20 12",
    "check" to "M4.5 12.5L10 18L19.5 7",
    "talk" to "M4 5H20V16H11.5L7 20V16H4ZM8 9H16M8 12.2H13",
    "pause" to "M8 5.5V18.5M16 5.5V18.5",
    "alert" to "M12 4L21 19.5H3ZM12 10V14.5M12 17V17.1",
    "info" to "M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17M12 11V16.5M12 7.5V7.6",
    "phone" to "M6.5 3H17.5V21H6.5ZM10.5 18H13.5",
    "dice" to "M5 5H19V19H5ZM9 9V9.1M15 15V15.1M12 12V12.1M15 9V9.1M9 15V15.1",
    "heart" to "M12 20C5 15 3.5 12 3.5 9C3.5 4.5 9.5 3 12 7.5C14.5 3 20.5 4.5 20.5 9C20.5 12 19 15 12 20Z",
    "games" to "M4 5H10V11H4ZM14 5H20V11H14ZM4 15H10V20H4ZM14 15H20V20H14Z",
    "eye" to "M2.5 12C7 5 17 5 21.5 12C17 19 7 19 2.5 12ZM12 9.5a2.5 2.5 0 1 0 0 5a2.5 2.5 0 1 0 0-5",
    "plane" to "M12 3V20M12 9.5L3.5 14.5M12 9.5L20.5 14.5M12 17.5L8.5 20M12 17.5L15.5 20",
    "cloud" to "M7.5 18.5H17a4 4 0 0 0 .8-7.9A6 6 0 0 0 6.3 9.4A4.6 4.6 0 0 0 7.5 18.5Z",
    "trash" to "M4.5 6.5H19.5M9 6.5V4H15V6.5M6.5 6.5L7.5 20.5H16.5L17.5 6.5",
    "down" to "M12 4V15M7 10.5L12 15.5L17 10.5M4.5 20H19.5",
    "plus" to "M12 5V19M5 12H19",
    "clock" to "M12 3.5a8.5 8.5 0 1 0 0 17a8.5 8.5 0 1 0 0-17M12 7.5V12L15 14.5",
    "play" to "M8 5L19 12L8 19Z",
    "stop" to "M7 7H17V17H7Z",
    "next" to "M9.5 5.5L16 12L9.5 18.5",
    "moon" to "M19.5 14.5A8 8 0 1 1 9.5 4.5A6.5 6.5 0 0 0 19.5 14.5Z",
    "chip" to "M6 6H18V18H6ZM10 10H14V14H10ZM9 6V3M15 6V3M9 21V18M15 21V18M6 9H3M6 15H3M21 9H18M21 15H18",
    "letter" to "M9 4v3h5v12h3V7h5V4H9zM2 12h3v7h3v-7h3V9H2v3z",
    "bolt" to "M7 2v11h3v9l7-12h-4l4-8z",
    "brush" to "M14 4.5L19.5 10L11 18.5L5.5 13ZM5.5 13C3.5 14.5 5 18 3 20.5C7 21.5 9.5 20.5 11 18.5M9 9.500L14.500 15",
    "cards" to "M8 8H20V20H8ZM16 8V4H4V16H8",
    "image" to "M4 5H20V19H4ZM4 16.5L9 11.5L13 15.5L15.5 13L20 17M15.5 8.7V8.8",
)

/**
 * Cada icono se traza una sola vez por tamaño y se guarda como una silueta, que al dibujar se tiñe del color que toque.
 * Repetir una imagen le cuesta a la gráfica mucho menos que volver a trazar las líneas, y en pantalla hay más de veinte. Solo se usa en el hilo de la pantalla.
 */
private val MASKS = HashMap<Triple<String, Int, Boolean>, ImageBitmap>()
/** El trazo puede salirse un poco de su cuadro: la silueta lleva este margen. */
private const val SPARE = 3
private fun mask(id: String, px: Int, full: Boolean) = MASKS.getOrPut(Triple(id, px, full)) {
    val p = PathParser().parsePathString(ICONS.getValue(id)).toPath(); val side = px + 2 * SPARE
    ImageBitmap(side, side, ImageBitmapConfig.Alpha8).also { b -> CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(b), Size(side.toFloat(), side.toFloat())) {
        translate(SPARE.toFloat(), SPARE.toFloat()) { scale(px / 24f, Offset.Zero) { if (full) drawPath(p, Color.Black); drawPath(p, Color.Black, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
    } }
}

@Composable fun Icon(id: String, c: Color, size: Dp = 20.dp, m: Modifier = Modifier, full: Boolean = false) = Icon(id, { c }, size, m, full)
/** Con un color que se mira al dibujar: mientras cambia, no se rehace nada. */
@Composable fun Icon(id: String, by: () -> Color, size: Dp = 20.dp, m: Modifier = Modifier, full: Boolean = false) {
    Canvas(m.size(size)) { val px = this.size.width.roundToInt(); if (px > 0) drawImage(mask(id, px, full), Offset(-SPARE.toFloat(), -SPARE.toFloat()), colorFilter = ColorFilter.tint(by())) }
}

@Composable fun WifiIcon(net: Net, bars: Int, online: Boolean, c: Color, size: Dp = 20.dp) = Canvas(Modifier.size(size)) {
    val u = this.size.width / 24; val dim = c.copy(alpha = .3f); val on = net == Net.WIFI
    val s = Stroke(2.4f * u, cap = StrokeCap.Round)
    drawCircle(if (on) c else dim, 1.8f * u, Offset(12 * u, 18.5f * u))
    for (n in 1..3) { val r = (1.5f + n * 4.2f) * u; drawArc(if (on && bars >= n) c else dim, -135f, 90f, false, Offset(12 * u - r, 18.5f * u - r), Size(2 * r, 2 * r), style = s) }
    // Tachado si está apagado; un punto rojo si hay wifi pero no internet.
    if (net == Net.OFF) drawLine(c, Offset(4 * u, 4 * u), Offset(20 * u, 20 * u), 2.2f * u, StrokeCap.Round)
    if (on && !online) drawCircle(Color(0xFFFF6B6B), 3 * u, Offset(20.5f * u, 18.5f * u))
}

@Composable fun BatteryIcon(level: Int, charging: Boolean, c: Color) = Canvas(Modifier.size(25.dp, 13.dp)) {
    val h = size.height; val w = size.width * .9f; val k = 1.6.dp.toPx(); val g = k * 1.9f
    drawRoundRect(c, Offset(k / 2, k / 2), Size(w - k, h - k), CornerRadius(3.dp.toPx()), Stroke(k))
    drawRoundRect(c, Offset(w + k * .4f, h * .32f), Size(size.width - w - k * .4f, h * .36f), CornerRadius(k))
    val fill = if (charging) Color(0xFF4CC26B) else if (level <= 15) Color(0xFFFF6B6B) else c
    drawRoundRect(fill, Offset(g, g), Size((w - 2 * g) * level.coerceIn(4, 100) / 100, h - 2 * g), CornerRadius(1.5.dp.toPx()))
    if (charging) drawPath(Path().apply {
        moveTo(w * .56f, h * .08f); lineTo(w * .36f, h * .56f); lineTo(w * .49f, h * .56f); lineTo(w * .44f, h * .92f); lineTo(w * .64f, h * .42f); lineTo(w * .51f, h * .42f); close()
    }, Color.White)
}
