package app.cartucho

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.core.graphics.PathParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Los dibujos del tema «Con detalle». Están todos hechos aquí: ni son fotos ni llevan logotipos.

/** Lo que el tema «Con detalle» cuenta de una consola: el año en que salió, cómo era y la franja de las cajas de sus juegos. */
internal class Facts(val year: Int, val bits: String, val band: Band? = null)

/**
 * La franja de color de una caja. [side] dice dónde va: arriba, a la izquierda o a la derecha, y [size], lo que ocupa.
 * [colors] van de arriba abajo si [down] y si no de izquierda a derecha; cada uno con dónde empieza.
 */
internal class Band(val side: Char, val size: Float, val down: Boolean, val ink: Long, vararg val colors: Pair<Float, Long>)

private const val W = 0xFFFFFFFF
internal val FACTS = mapOf(
    "nes" to Facts(1983, "8 bits"),
    "gb" to Facts(1989, "8 bits", Band('l', .125f, true, W, 0f to 0xFFA9ADB6, 1f to 0xFF7D828D)),
    "snes" to Facts(1990, "16 bits", Band('l', .16f, false, W, 0f to 0xFF0C0C10, 1f to 0xFF23232B)),
    "vb" to Facts(1995, "32 bits"),
    "n64" to Facts(1996, "64 bits", Band('r', .17f, true, W, 0f to 0xFF2D8A55, .4f to 0xFFE9B52F, .7f to 0xFFD2453D, 1f to 0xFF3A55C0)),
    "gbc" to Facts(1998, "8 bits", Band('l', .125f, true, W, 0f to 0xFFD2453D, .25f to 0xFFE9B52F, .5f to 0xFF3D9A55, .75f to 0xFF2A9FB5, 1f to 0xFF7A55D6)),
    "gba" to Facts(2001, "32 bits", Band('l', .125f, true, W, 0f to 0xFF4A3A9C, 1f to 0xFF2C2268)),
    "gc" to Facts(2001, "Mini discos", Band('t', .09f, false, W, 0f to 0xFF2B2568, 1f to 0xFF2B2568)),
    "nds" to Facts(2004, "32 bits", Band('l', .125f, true, 0xFF3A3D46, 0f to 0xFFE9EBEF, 1f to 0xFFE9EBEF)),
    "3ds" to Facts(2011, "32 bits", Band('l', .125f, true, 0xFFB3303A, 0f to 0xFFF2F3F5, 1f to 0xFFF2F3F5)),
    "sms" to Facts(1985, "8 bits", Band('t', .09f, true, 0xFFC23A34, 0f to 0xFFFFFFFF, 1f to 0xFFE2E5EA)),
    "md" to Facts(1988, "16 bits", Band('t', .09f, true, W, 0f to 0xFF0E0E12, .88f to 0xFF0E0E12, .9f to 0xFFD2453D, 1f to 0xFFD2453D)),
    "gg" to Facts(1990, "8 bits", Band('t', .09f, false, W, 0f to 0xFF14161A, .6f to 0xFF14161A, .601f to 0xFFD2453D, .73f to 0xFFD2453D, .731f to 0xFF3D9A55, .86f to 0xFF3D9A55, .861f to 0xFF3A62C8, 1f to 0xFF3A62C8)),
    "dc" to Facts(1998, "128 bits", Band('l', .125f, false, W, 0f to 0xFFE87A2A, 1f to 0xFFC65A1C)),
    "ps1" to Facts(1994, "32 bits", Band('l', .125f, false, W, 0f to 0xFF1D1F24, 1f to 0xFF0C0C0F)),
    "ps2" to Facts(2000, "128 bits", Band('t', .09f, false, W, 0f to 0xFF101A3C, 1f to 0xFF2B4A9B)),
    "psp" to Facts(2004, "32 bits", Band('t', .09f, false, W, 0f to 0xFF23262E, 1f to 0xFF565C6B)),
    "arcade" to Facts(1971, "A monedas"),
    "a26" to Facts(1977, "8 bits", Band('t', .09f, true, W, 0f to 0xFF17130F, .6f to 0xFF17130F, .601f to 0xFF8A5528, 1f to 0xFF5F3817)),
    "a52" to Facts(1982, "8 bits", Band('t', .09f, true, 0xFF1C1E22, 0f to 0xFFDDE0E4, 1f to 0xFF9EA4AD)),
    "sg" to Facts(1983, "8 bits", Band('l', .125f, false, W, 0f to 0xFF2459A8, .82f to 0xFF2459A8, .821f to 0xFFC8402F, 1f to 0xFFC8402F)),
    "a78" to Facts(1986, "8 bits", Band('t', .09f, false, W, 0f to 0xFF15161A, .7f to 0xFF15161A, .701f to 0xFFC8402F, .8f to 0xFFE08A2B, .9f to 0xFF3D9A55, 1f to 0xFF3A62C8)),
    "pce" to Facts(1987, "8 bits", Band('l', .125f, true, 0xFFC2552B, 0f to 0xFFF4F1EA, 1f to 0xFFDAD5C9)),
    "lynx" to Facts(1989, "16 bits", Band('t', .09f, false, 0xFFF0A020, 0f to 0xFF1B1C20, 1f to 0xFF3E4148)),
    "s32x" to Facts(1994, "32 bits", Band('t', .09f, true, 0xFFF2C230, 0f to 0xFF0E0E12, .85f to 0xFF0E0E12, .86f to 0xFFF2C230, 1f to 0xFFF2C230)),
    "naomi" to Facts(1998, "A monedas"),
    "ngp" to Facts(1998, "16 bits", Band('l', .125f, true, W, 0f to 0xFF4C80B4, 1f to 0xFF28496E)),
    "ws" to Facts(1999, "16 bits", Band('t', .09f, false, W, 0f to 0xFF1F7FB2, .5f to 0xFF2FA6CE, 1f to 0xFF1F7FB2)),
    "pcecd" to Facts(1988, "8 bits", Band('l', .125f, true, W, 0f to 0xFFB23A55, 1f to 0xFF7A2238)),
    "mcd" to Facts(1991, "16 bits", Band('t', .09f, true, W, 0f to 0xFF0E0E12, .88f to 0xFF0E0E12, .9f to 0xFF3A6FD0, 1f to 0xFF3A6FD0)),
    "3do" to Facts(1993, "32 bits", Band('t', .09f, false, W, 0f to 0xFF121216, .7f to 0xFF121216, .701f to 0xFFD2322B, .8f to 0xFFD2322B, .801f to 0xFF2A3FB0, .9f to 0xFF2A3FB0, .901f to 0xFFE8C22A, 1f to 0xFFE8C22A)),
    "sat" to Facts(1994, "32 bits", Band('l', .125f, true, W, 0f to 0xFF3A3F48, 1f to 0xFF14161B)),
    "ngcd" to Facts(1994, "16 bits", Band('l', .125f, true, 0xFFE9C75A, 0f to 0xFF1D1A12, 1f to 0xFF0E0C08)),
    "chf" to Facts(1976, "8 bits", Band('t', .09f, true, 0xFF3A2A12, 0f to 0xFFE8B23A, .5f to 0xFFE8B23A, .501f to 0xFFD9772B, 1f to 0xFFC9482B)),
    "o2" to Facts(1978, "8 bits", Band('t', .09f, false, W, 0f to 0xFF17181C, .6f to 0xFF17181C, .601f to 0xFF2F7F9A, 1f to 0xFF1D5266)),
    "intv" to Facts(1979, "16 bits", Band('t', .09f, true, 0xFFF0D9A8, 0f to 0xFF1B1410, .7f to 0xFF1B1410, .701f to 0xFF9A6A34, 1f to 0xFF7A4F22)),
    "gw" to Facts(1980, "Pantalla fija"),
    "cv" to Facts(1982, "8 bits", Band('t', .09f, false, W, 0f to 0xFF101114, .55f to 0xFF101114, .551f to 0xFFC8402F, .7f to 0xFFE0A02B, .85f to 0xFF3D9A55, 1f to 0xFF3A62C8)),
    "vec" to Facts(1982, "8 bits", Band('l', .125f, true, 0xFFBFD6FF, 0f to 0xFF0C0E14, 1f to 0xFF1D2534)),
    "sv" to Facts(1992, "8 bits", Band('l', .125f, true, 0xFF10201C, 0f to 0xFF56C2AE, 1f to 0xFF2F8C7C)),
    "jag" to Facts(1993, "64 bits", Band('t', .09f, true, W, 0f to 0xFF0E0E12, .86f to 0xFF0E0E12, .87f to 0xFFC8262B, 1f to 0xFFC8262B)),
    "mini" to Facts(2001, "8 bits", Band('l', .125f, true, W, 0f to 0xFF2E7FC2, 1f to 0xFF1C4F86)),
    "uze" to Facts(2008, "8 bits", Band('t', .09f, false, W, 0f to 0xFF2B2144, .5f to 0xFF6A4FA8, 1f to 0xFF2B2144)),
    "zx81" to Facts(1981, "8 bits", Band('t', .09f, true, W, 0f to 0xFF15161A, .82f to 0xFF15161A, .821f to 0xFFC8302C, 1f to 0xFFC8302C)),
    "zx" to Facts(1982, "8 bits", Band('t', .09f, false, W, 0f to 0xFF101114, .6f to 0xFF101114, .601f to 0xFFD2322B, .7f to 0xFFD2322B, .701f to 0xFFE8C22A, .8f to 0xFFE8C22A, .801f to 0xFF3D9A55, .9f to 0xFF3D9A55, .901f to 0xFF2FA6CE, 1f to 0xFF2FA6CE)),
    "c64" to Facts(1982, "8 bits", Band('t', .09f, true, 0xFF3A2C1C, 0f to 0xFFD9CDB4, .86f to 0xFFC7B998, .861f to 0xFF3E50B8, 1f to 0xFF3E50B8)),
    "cpc" to Facts(1984, "8 bits", Band('t', .09f, true, W, 0f to 0xFF1D1F24, .7f to 0xFF1D1F24, .701f to 0xFFD2322B, .8f to 0xFFD2322B, .801f to 0xFF3D9A55, .9f to 0xFF3D9A55, .901f to 0xFF3A62C8, 1f to 0xFF3A62C8)),
    "msx" to Facts(1983, "8 bits", Band('t', .09f, true, W, 0f to 0xFF1D1F26, .8f to 0xFF1D1F26, .801f to 0xFF2F6FC2, 1f to 0xFF2F6FC2)),
    "amiga" to Facts(1985, "16 bits", Band('t', .09f, false, W, 0f to 0xFF7A1F1C, .6f to 0xFFC23A2E, 1f to 0xFFE08A3A)),
    "x68k" to Facts(1987, "16 bits", Band('l', .125f, true, W, 0f to 0xFF3A3D45, 1f to 0xFF15161A)),
)

/** Mezcla dos colores como los mezclan los programas de dibujo: [t] es cuánto hay del segundo. */
internal fun mix(a: Color, b: Color, t: Float) = Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, a.alpha + (b.alpha - a.alpha) * t)

/** Un relieve del plástico, sobre un papel de 340 × 330. Lo que más se ve es la franja de arriba a la derecha. */
private class Relief(draw: Relief.() -> Unit) {
    private val full = Path(); private val lines = ArrayList<Pair<Path, Float>>()
    init { draw() }
    fun box(x: Number, y: Number, w: Number, h: Number, r: Number = 2) = full.addRoundRect(x.toFloat(), y.toFloat(), x.toFloat() + w.toFloat(), y.toFloat() + h.toFloat(), r.toFloat(), r.toFloat(), Path.Direction.CW)
    fun dot(x: Number, y: Number, r: Number) = full.addCircle(x.toFloat(), y.toFloat(), r.toFloat(), Path.Direction.CW)
    fun ring(x: Number, y: Number, r: Number, w: Number) { lines += Path().apply { addCircle(x.toFloat(), y.toFloat(), r.toFloat(), Path.Direction.CW) } to w.toFloat() }
    fun line(d: String, w: Number = 3) { lines += path(d) to w.toFloat() }
    /** Un dibujo suelto, colocado donde se diga. */
    fun shape(d: String, x: Number = 0, y: Number = 0, size: Float = 1f) = full.addPath(path(d), Matrix().apply { setScale(size, size); postTranslate(x.toFloat(), y.toFloat()) })
    fun turn(degrees: Float, x: Float, y: Float) = full.transform(Matrix().apply { setRotate(degrees, x, y) })
    fun paint(c: android.graphics.Canvas, p: Paint) {
        p.style = Paint.Style.FILL; c.drawPath(full, p); p.style = Paint.Style.STROKE
        for ((l, w) in lines) { p.strokeWidth = w; c.drawPath(l, p) }
    }
}
private fun path(d: String) = PathParser.createPathFromPathData(d)
private const val CROSS = "M-4 -12H4A2 2 0 0 1 6 -10V-6H10A2 2 0 0 1 12 -4V4A2 2 0 0 1 10 6H6V10A2 2 0 0 1 4 12H-4A2 2 0 0 1 -6 10V6H-10A2 2 0 0 1 -12 4V-4A2 2 0 0 1 -10 -6H-6V-10A2 2 0 0 1 -4 -12Z"
private val STAR = (0..9).joinToString("", postfix = "Z") { i -> val a = -PI / 2 + i * PI / 5; val q = if (i % 2 == 1) .45 else 1.0; (if (i == 0) "M" else "L") + "%.3f %.3f".format(java.util.Locale.ROOT, cos(a) * q, sin(a) * q) }

/** El relieve de cada consola y de cada marca: lo que se recuerda de su carcasa, sin copiar ningún logotipo. */
private val RELIEFS = mapOf<String, Relief.() -> Unit>(
    // Las ranuras de la tapa.
    "nes" to { for (i in 0..6) box(122, 12 + i * 11, 240, 5, 1); box(-20, 246, 400, 5, 1); box(-20, 257, 400, 5, 1) },
    // El altavoz, en diagonal.
    "gb" to { for (i in 0..6) box(196 + i * 21, 4, 9, 96, 4.5); turn(-32f, 270f, 60f); line("M0 306H250Q316 306 340 262") },
    // Los cuatro botones del mando.
    "snes" to { listOf(262 to 24, 228 to 54, 296 to 54, 262 to 84).forEach { (x, y) -> dot(x, y, 17) }; line("M182 -10Q160 54 182 118"); line("M340 122Q300 118 262 122T182 118"); line("M-10 290Q170 260 350 290") },
    // El visor.
    "vb" to { shape("M200 16H356V76H322L308 60H280L266 76H200Q176 76 176 46T200 16Z"); for (i in 0..7) box(-10, 236 + i * 11, 360, 2.5, 1) },
    "n64" to { line("M206 -8Q206 58 250 62T294 -8", 9); line("M182 -8Q182 86 250 86T318 -8", 4); line("M340 104Q270 124 200 104T60 110", 4); line("M-10 300Q90 262 170 300T350 300", 4) },
    "gbc" to { for (y in 0..5) for (x in 0..8) dot(202 + x * 17 + y % 2 * 8.5, 14 + y * 14.5, 3.6); for (y in 0..2) for (x in 0..19) dot(8 + x * 17 + y % 2 * 8.5, 280 + y * 14.5, 2.4) },
    "gba" to { line("M150 -6Q168 98 340 104", 5); line("M176 -6Q194 76 340 82", 5); line("M202 -6Q220 54 340 60", 5); line("M-10 262Q60 322 170 318T350 262", 4) },
    "gc" to { for (y in 0..4) for (x in 0..8) box(186 + x * 18, 10 + y * 17, 10, 9, 2.5); box(-20, 262, 380, 4); box(-20, 272, 380, 4) },
    // Las dos pantallas.
    "nds" to { line("M196 8H330A8 8 0 0 1 338 16V44H188V16A8 8 0 0 1 196 8Z", 4); box(188, 50, 150, 6, 3); line("M188 62H338V92A8 8 0 0 1 330 100H196A8 8 0 0 1 188 92Z", 4); line("M-10 290H350") },
    "3ds" to { line("M190 30H290V96H190Z"); line("M206 20H306V86H206Z"); line("M222 10H322V76H222Z"); line("M-10 280H350M-10 290H350M-10 300H350", 2.5) },
    // La cuadrícula de sus cajas.
    "sms" to { for (i in 0..14) box(118 + i * 17, -6, 1.8, 130, 0); for (i in 0..7) box(118, 5 + i * 17, 240, 1.8, 0); for (i in 0..20) box(i * 17, 250, 1.8, 90, 0); for (i in 0..4) box(0, 256 + i * 17, 340, 1.8, 0) },
    // El círculo de la tapa.
    "md" to { for (r in 30..100 step 14) ring(256, 52, r, if (r == 30) 6 else 3); line("M-10 276H140L158 294H350", 4) },
    "gg" to { for (i in 0..4) shape("M196 -6H211L149 120H134Z", i * 32); for (i in 0..11) dot(18 + i * 28, 296, 5) },
    "dc" to { ring(262, 46, 64, 4); ring(262, 46, 46, 3); shape("M262 32L276 56H248Z"); line("M-10 280Q170 316 350 280", 4) },
    // El disco.
    "ps1" to { for (r in 20..76 step 14) ring(262, 50, r, 3); dot(262, 50, 8); for (i in 0..8) box(-10, 262 + i * 7, 360, 2.5, 1) },
    "ps2" to { for (i in 0..12) box(180 + i * 13, -6, 6, if (i % 4 == 3) 112 else 76); for (i in 0..25) box(i * 13, 286, 6, 60) },
    "psp" to { for (i in 0..4) (i * 15).let { line("M110 ${22 + it}Q170 ${-6 + it} 230 ${22 + it}T350 ${22 + it}", 2.6) }; for (i in 0..3) (i * 13).let { line("M-10 ${272 + it}Q80 ${246 + it} 170 ${272 + it}T350 ${272 + it}", 2.6) } },
    "arcade" to { for (i in 0..5) shape("M150 -6H168L134 52L168 110H150L116 52Z", i * 38); for (i in 0..13) dot(14 + i * 24, 292, 3.6) },
    // Las ranuras largas y la madera de debajo.
    "a26" to { for (i in 0..8) box(118, 6 + i * 11, 250, 5, 1); line("M-10 276Q90 268 180 276T350 274", 2.6); line("M-10 290Q110 284 200 291T350 288", 2.6); line("M-10 304Q70 298 170 305T350 302", 2.6) },
    // La banda de aluminio, entre dos rejillas.
    "a52" to { for (i in 0..17) box(140 + i * 12, -6, 5, 34, 1); line("M130 40H350M130 84H350", 4); for (i in 0..17) box(140 + i * 12, 96, 5, 24, 1); box(-20, 262, 400, 4); box(-20, 274, 400, 4) },
    // El borde inclinado y las rayas de colores.
    "a78" to { line("M170 -10L128 124", 4); for (i in 0..3) line("M${196 - i * 5} ${30 + i * 16}H350", 5); line("M-10 284H350M-10 296H350", 3) },
    // La tapa de la ranura, con sus rejillas a los lados.
    "sg" to { line("M206 12H306V62H206Z", 4); for (i in 0..5) box(150, 14 + i * 9, 44, 4, 1); for (i in 0..5) box(318, 14 + i * 9, 44, 4, 1); box(130, 84, 230, 5, 1); box(130, 96, 230, 3, 1); box(-20, 270, 400, 5, 1) },
    // La curva de la tapa, como una seta.
    "s32x" to { line("M150 96Q180 6 262 4T372 70", 5); line("M168 104Q200 28 262 26T360 90", 4); line("M188 112Q216 50 262 48T344 108", 3); line("M-10 286Q90 260 170 286T350 286", 4) },
    // La ranura de las tarjetas.
    "pce" to { line("M196 -10V56Q196 72 212 72H312Q328 72 328 56V-10", 5); box(214, 12, 96, 9, 3); line("M216 34H308V72", 3); for (i in 0..3) box(-10, 268 + i * 10, 360, 3, 1) },
    // La palanca redonda y el altavoz.
    "ngp" to { ring(226, 52, 34, 5); ring(226, 52, 22, 3); dot(226, 52, 10); for (y in 0..4) for (x in 0..3) dot(286 + x * 13, 26 + y * 13, 3.4); line("M-10 292Q170 312 350 280", 4) },
    // Los dos rombos de botones.
    "ws" to { for ((x, y) in listOf(214 to 22, 286 to 74)) for ((a, b) in listOf(0 to -20, 20 to 0, 0 to 20, -20 to 0)) shape("M0 -10Q9 -9 10 0Q9 9 0 10Q-9 9 -10 0Q-9 -9 0 -10Z", x + a, y + b); line("M-10 282Q80 306 170 288T350 300", 4) },
    // La forma de hueso y los puntos del altavoz.
    "lynx" to { line("M120 14Q180 -4 236 14T350 14", 4); line("M120 104Q180 122 236 104T350 104", 4); for (y in 0..4) for (x in 0..11) dot(170 + x * 15, 30 + y * 14, 3.2); line("M-10 292Q90 274 170 290T350 290", 4) },
    // La marquesina y la barra de luces.
    "naomi" to { line("M160 60L176 4H340L356 60Z", 4); for (i in 0..13) box(154 + i * 15, 74, 9, 12, 2); line("M150 100H360", 3); for (i in 0..13) dot(14 + i * 24, 292, 5) },
    // La tapa del disco y, delante, los dos botones largos.
    "sat" to { line("M148 -10Q150 88 256 90T364 -10", 5); ring(256, 22, 44, 4); ring(256, 22, 26, 3); box(176, 104, 46, 10, 5); box(290, 104, 46, 10, 5); line("M-10 278H120Q140 278 150 292H350", 4) },
    // La tapa redonda, al lado de las rejillas de la Mega Drive.
    "mcd" to { ring(292, 46, 60, 5); ring(292, 46, 42, 3); dot(292, 46, 9); for (i in 0..6) box(150, 6 + i * 14, 62, 6, 1); line("M-10 276H150L168 294H350", 4) },
    // Las dos tapas: la de los discos y la de las tarjetas.
    "pcecd" to { line("M254 -10V108", 4); ring(202, 44, 36, 4); ring(202, 44, 14, 3); line("M270 20H346M270 66H346", 4); box(276, 38, 62, 9, 3); line("M140 108H350", 4); for (i in 0..2) box(-10, 272 + i * 12, 360, 3, 1) },
    // La tapa en punta y las costillas de los lados.
    "ngcd" to { line("M138 -10L176 84H336L374 -10", 5); line("M172 -10L198 62H314L340 -10", 3); dot(256, 106, 8); for (i in 0..11) box(i * 29, 284, 12, 60, 2) },
    // La bandeja, entre las dos columnas de las esquinas.
    "3do" to { ring(166, 60, 24, 5); ring(346, 60, 24, 5); line("M190 26H322M190 94H322", 5); box(204, 52, 104, 7, 2); box(290, 72, 18, 6, 3); line("M-10 284H350M-10 298H350", 4) },
    // Los dos discos de números de la derecha y la raya roja.
    "jag" to { line("M130 -10Q150 90 240 96T372 60", 5); ring(256, 34, 40, 4); for (i in 0..5) box(150, 6 + i * 9, 44, 4, 1); line("M-10 286H120L140 300H350", 4) },
    // Las dos pantallas, una encima de otra, y sus tornillos.
    "gw" to { line("M166 -6H346V50H166Z", 4); line("M166 66H346V122H166Z", 4); box(184, 8, 144, 28, 3); box(184, 80, 144, 28, 3); for ((x, y) in listOf(16 to 292, 40 to 292, 300 to 292, 324 to 292)) dot(x, y, 6) },
    // La pantalla redonda y la cruceta.
    "mini" to { ring(248, 40, 66, 5); line("M206 12H290V66H206Z", 4); shape(CROSS, 340, 96, 1.4f); line("M-10 288Q90 304 170 286T350 294", 4) },
    // La tapa ahumada y los cuatro botones largos.
    "chf" to { line("M146 -10V72Q146 84 158 84H356", 4); for (i in 0..3) box(168 + i * 44, 98, 32, 12, 3); for (i in 0..6) box(166, 8 + i * 10, 190, 3, 1); box(-20, 268, 400, 4); box(-20, 280, 400, 4) },
    // El teclado plano.
    "o2" to { for (y in 0..3) for (x in 0..7) box(138 + x * 27 + y * 6, 10 + y * 25, 21, 18, 3); line("M130 114H360", 3); line("M-10 282H350M-10 294H350", 3) },
    // El disco del mando y sus números.
    "intv" to { ring(318, 40, 42, 5); ring(318, 40, 24, 3); for (y in 0..3) for (x in 0..2) box(160 + x * 34, 2 + y * 28, 26, 20, 3); box(-20, 262, 400, 4); for (i in 0..8) box(i * 40, 278, 28, 40, 1) },
    // La rejilla del altavoz del mando y la tapa delantera.
    "cv" to { for (i in 0..8) box(150, 4 + i * 12, 96, 5, 2); ring(306, 44, 34, 5); dot(306, 44, 14); line("M-10 270H350", 4); line("M-10 282H350", 2.5) },
    // Trazos de luz, como los que dibujaba.
    "vec" to { line("M236 -4L280 96L236 72L192 96Z", 4); line("M320 20L352 34L330 62L306 44Z", 3); line("M160 20L176 30L166 50L148 40Z", 3); for ((x, y) in listOf(150 to 84, 304 to 104, 340 to 90, 214 to 14)) dot(x, y, 3.4); line("M-10 300L60 270L110 292L170 262L240 296L350 268", 3) },
    // La bisagra por la que se doblaba y su cruceta en rombo.
    "sv" to { for (i in 0..4) box(140, 60 + i * 7, 230, 3.4, 1); line("M150 -10V48H360", 4); shape("M0 -20L20 0L0 20L-20 0Z", 182, 116); for (i in 0..2) box(300, 100 + i * 10, 44, 3, 1); line("M-10 280Q170 316 350 280", 4) },
    // Las pistas de una placa.
    // Las teclas de goma, y la franja de colores de la esquina.
    "zx" to { for (r in 0..2) for (i in 0..5) box(96 + i * 41 + r * 12, 10 + r * 33, 29, 20, 4); for (i in 0..3) line("M${-20 + i * 16} 330L${70 + i * 16} 240", 8) },
    // Un plástico liso con las teclas pintadas.
    "zx81" to { for (r in 0..3) for (i in 0..6) line("M${92 + i * 36} ${8 + r * 27}h30v20h-30z", 2); line("M-10 262H350", 2); for (i in 0..8) box(-6 + i * 40, 276, 26, 4, 1) },
    // El teclado con sus cuatro teclas de función a la derecha.
    "c64" to { for (r in 0..3) for (i in 0..5) box(74 + i * 29 + r * 7, 8 + r * 26, 24, 20, 5); for (r in 0..3) box(286, 8 + r * 26, 42, 20, 5); line("M-10 270H350", 2); for (i in 0..22) box(4 + i * 15, 282, 7, 30, 2) },
    // Las teclas, los números aparte y la cinta al lado.
    "cpc" to { for (r in 0..3) for (i in 0..4) box(84 + i * 27 + r * 6, 8 + r * 27, 22, 21, 3); for (r in 0..3) for (i in 0..2) box(252 + i * 28, 8 + r * 27, 23, 21, 3); line("M18 246H132V306H18z", 3); ring(50, 276, 11, 3); ring(100, 276, 11, 3) },
    // Las cuatro flechas en cruz, que estaban en casi todos.
    "msx" to { for (r in 0..2) for (i in 0..3) box(88 + i * 27 + r * 8, 12 + r * 30, 22, 24, 3); box(262, 6, 30, 38, 4); box(262, 84, 30, 34, 4); box(222, 48, 48, 32, 4); box(286, 48, 48, 32, 4); box(-20, 264, 400, 5, 1); for (i in 0..4) box(8 + i * 34, 282, 28, 12, 2) },
    // Las rayas de arriba y la disquetera del lado.
    "amiga" to { for (i in 0..13) box(100 + i * 18, -4, 9, 46, 1); for (r in 0..1) for (i in 0..6) box(104 + i * 32 + r * 10, 58 + r * 28, 26, 22, 4); line("M8 262H190V306H8z", 3); box(24, 276, 128, 7, 2); box(162, 290, 18, 8, 2) },
    // Las dos torres, con el asa en medio y sus disqueteras.
    "x68k" to { line("M168 -10V124H238V-10M258 -10V124H328V-10", 4); for (i in 0..1) { box(178, 14 + i * 24, 50, 8, 2); box(268, 60 + i * 10, 50, 4, 1) }; for (i in 0..5) box(176, 72 + i * 8, 54, 3, 1); line("M238 8H258", 6); line("M-10 268H350M-10 280H350", 3) },
    // Lo que tienen todos: teclas, y el cursor esperando a que escribas.
    "Ordenadores" to { for (r in 0..2) for (i in 0..5) box(98 + i * 40 + r * 14, 10 + r * 34, 32, 27, 6); box(150, 112, 130, 22, 6); line("M24 262l16 12l-16 12", 5); box(54, 280, 26, 7, 1) },
    "uze" to { for (i in 0..5) line("M${150 + i * 14} -10V${30 + i * 8}L${190 + i * 22} ${62 + i * 8}H360", 3); for (i in 0..5) dot(150 + i * 14, 106, 4); line("M-10 276H90L110 296H350", 3); line("M-10 288H80L100 308H350", 3) },
    "Otras" to { for (y in 0..4) for (x in 0..5) when ((x + y * 2) % 4) { 0 -> ring(28 + x * 58, 34 + y * 66, 16, 4); 1 -> box(14 + x * 58, 22 + y * 66, 28, 24, 5); 2 -> shape(CROSS, 28 + x * 58, 34 + y * 66, 1.25f); else -> shape("M0 -16L16 12H-16Z", 28 + x * 58, 34 + y * 66) } },
    "3DO" to { for (y in 0..5) for (x in 0..6) when ((x + y) % 3) { 0 -> shape("M0 -14L14 0L0 14L-14 0Z", 22 + x * 50, 28 + y * 56); 1 -> box(10 + x * 50, 18 + y * 56, 24, 20, 6); else -> dot(22 + x * 50, 28 + y * 56, 12) } },
    "Atari" to { for (i in 0..6) { line("M${170 - i * 24} -10Q${166 - i * 24} 190 ${50 - i * 40} 340", 4); line("M${190 + i * 24} -10Q${194 + i * 24} 190 ${310 + i * 40} 340", 4) } },
    "NEC" to { for (i in 0..11) box(-20, 10 + i * 27, 60 + i * 47 % 190, 8, 1); for (i in 0..11) box(120 + i * 61 % 150, 22 + i * 27, 260, 4, 1) },
    "SNK" to { for (i in 0..8) for (j in 0..7) if ((i + j) % 3 != 0) shape("M0 0H24L14 16H-10Z", i * 40, 12 + j * 40) },
    "Bandai" to { for (i in 0..7) for (j in 0..7) if ((i * 3 + j) % 4 < 2) ring(20 + i * 44, 20 + j * 42, 13, 3) else dot(20 + i * 44, 20 + j * 42, 6) },
    "Nintendo" to { for (y in 0..4) for (x in 0..6) shape(CROSS, 20 + x * 54 + y % 2 * 27, 28 + y * 70, 1.15f) },
    "Sega" to { for (i in 0..16) { val n = 150 + i * 53 % 170; shape("M0 0H${n}L${n - 7} 9H-7Z", i * 37 % 120 - 20, 8 + i * 20) } },
    "Sony" to { for (r in 24..184 step 20) ring(262, 70, r, 3); dot(262, 70, 9) },
    "Arcade" to { for (y in 0..4) for (x in 0..5) if ((x + y) % 2 == 1) shape(STAR, 28 + x * 58, 34 + y * 66, 13f) else dot(28 + x * 58, 34 + y * 66, 4) },
)
/** El de una consola que aún no tenga el suyo. */
private val PLAIN: Relief.() -> Unit = { for (i in 0..5) box(150, 14 + i * 14, 210, 5, 1); box(-20, 262, 400, 5, 1) }
internal fun hasRelief(id: String) = id in RELIEFS

/** Los relieves ya dibujados. Son muchas formas pequeñas: se pintan una vez, fuera del hilo que dibuja, y luego es una sola imagen. */
internal object Reliefs {
    private val memory = object : LruCache<String, ImageBitmap>(9_000_000) { override fun sizeOf(k: String, b: ImageBitmap) = b.width * b.height * 4 }
    fun cached(id: String, w: Int, h: Int): ImageBitmap? = memory.get("$id#$w#$h")
    suspend fun load(id: String, w: Int, h: Int): ImageBitmap = cached(id, w, h) ?: withContext(Dispatchers.Default) { paint(id, w, h) }.also { memory.put("$id#$w#$h", it) }
    /** Los cantos de un panel: arriba y a la izquierda les da la luz; abajo y a la derecha, no. [r] es lo redondo de las esquinas y [k], lo que mide un punto. */
    suspend fun rim(w: Int, h: Int, r: Float, k: Float): ImageBitmap { val id = "canto$r"; return cached(id, w, h) ?: withContext(Dispatchers.Default) {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun box(x: Float, y: Float) = Path().apply { addRoundRect(x, y, x + w, y + h, r, r, Path.Direction.CW) }
        val all = box(0f, 0f)
        for ((x, y, ink) in listOf(Triple(2f, 0f, 0x1AFFFFFF), Triple(-2f, 0f, 0x24000000), Triple(0f, -5f, 0x3D000000), Triple(0f, 2f, 0x66FFFFFF))) { p.color = ink; c.drawPath(Path().apply { op(all, box(x * k, y * k), Path.Op.DIFFERENCE) }, p) }
        fixed(b)
    }.also { memory.put("$id#$w#$h", it) } }
    private fun fixed(b: Bitmap) = (b.copy(Bitmap.Config.HARDWARE, false)?.also { b.recycle() } ?: b).asImageBitmap()
    private fun paint(id: String, w: Int, h: Int): ImageBitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(b); val r = Relief(RELIEFS[id] ?: PLAIN)
        // Pegado arriba a la derecha, llenando el hueco.
        val s = maxOf(w / 340f, h / 330f); c.translate(w - 340 * s, 0f); c.scale(s, s)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        // Hundido: la sombra, y un poco más abajo el borde al que le da la luz.
        for ((ink, y) in listOf(android.graphics.Color.WHITE to 1.7f, android.graphics.Color.BLACK to 0f)) {
            val n = c.saveLayerAlpha(null, 51); c.translate(0f, y); p.color = ink; r.paint(c, p); c.restoreToCount(n)
        }
        return fixed(b)
    }
}

/** Una sombra suave que se estira debajo de lo que haga falta. Difuminar de verdad en cada imagen costaría demasiado. */
internal object Shade {
    /** El dibujo mide 64 de lado y lo que da sombra, los 40 del centro. */
    val soft: ImageBitmap by lazy {
        val b = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        android.graphics.Canvas(b).drawRoundRect(RectF(12f, 12f, 52f, 52f), 4f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { maskFilter = BlurMaskFilter(7f, BlurMaskFilter.Blur.NORMAL) })
        b.asImageBitmap()
    }
}

/** El fondo de la pantalla: dónde se nota el color de la consola y un dibujo muy leve de crucetas y botones. Son solo formas, sin color. */
internal object Backdrop {
    fun glow(): ImageBitmap {
        val w = 160; val h = 120; val px = IntArray(w * h)
        fun part(x: Int, y: Int, cx: Float, cy: Float, rx: Float, ry: Float, end: Float): Float { val dx = (x * 4 - cx) / rx; val dy = (y * 4 - cy) / ry; return (1 - kotlin.math.sqrt(dx * dx + dy * dy) / end).coerceIn(0f, 1f) }
        for (y in 0 until h) for (x in 0 until w) { val a = 1 - (1 - .30f * part(x, y, 486f, 240f, 440f, 330f, .78f)) * (1 - .17f * part(x, y, 26f, 499f, 300f, 220f, .8f)); px[y * w + x] = (a * 255 + .5f).toInt() shl 24 }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    }
    fun pads(w: Int, h: Int, unit: Float): ImageBitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8); val c = android.graphics.Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val tile = path("M12 6H16V11H21V15H16V20H12V15H7V11H12ZM40 34H44V39H49V43H44V48H40V43H35V39H40Z").apply { addCircle(42f, 13f, 6f, Path.Direction.CW); addCircle(14f, 41f, 6f, Path.Direction.CW) }
        c.scale(unit, unit); val all = Path(); for (y in 0..(h / unit / 56).toInt()) for (x in 0..(w / unit / 56).toInt()) all.addPath(tile, x * 56f, y * 56f)
        // Se va apagando hacia la derecha, donde está lo importante.
        val uw = w / unit; val uh = h / unit
        p.shader = android.graphics.LinearGradient(0f, 0f, uw * .62f, uh * .3f, android.graphics.Color.BLACK, android.graphics.Color.TRANSPARENT, android.graphics.Shader.TileMode.CLAMP)
        c.drawPath(all, p); return b.asImageBitmap()
    }
}

/** El rótulo de una marca: su color, su logotipo y lo ancho que es por cada parte de alto. Son dibujos de una sola tinta. */
internal class Sign(val color: Long, val logo: Int, val ratio: Float)
/** De dónde salen, en la nota «Licencias». Arcade no es una marca: lleva la foto de la máquina y su nombre, como cualquier otra que no esté aquí. */
internal val SIGNS = mapOf(
    "Nintendo" to Sign(0xFFE4000F, R.drawable.marca_nintendo, 4.06f), "Sega" to Sign(0xFF0060A8, R.drawable.marca_sega, 3f), "Sony" to Sign(0xFF141418, R.drawable.marca_sony, 5.68f),
    "Atari" to Sign(0xFFD4141E, R.drawable.marca_atari, 4.04f), "NEC" to Sign(0xFF1414A0, R.drawable.marca_nec, 3.68f), "SNK" to Sign(0xFF0086CC, R.drawable.marca_snk, 4.33f),
    "3DO" to Sign(0xFF101014, R.drawable.marca_3do, 3.43f),
)

private val DOTS = listOf(listOf(0 to 0), listOf(-1 to -1, 1 to 1), listOf(-1 to -1, 0 to 0, 1 to 1), listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1), listOf(-1 to -1, 1 to -1, 0 to 0, -1 to 1, 1 to 1), listOf(-1 to -1, -1 to 0, -1 to 1, 1 to -1, 1 to 0, 1 to 1))
private val AROUND = listOf(2 to 3, 3 to 1, 1 to 2, 5 to 1, 1 to 4, 4 to 5)
private val FACES by lazy { listOf("M20 3L35 11L20 19L5 11Z" to 0xFFFFFFFF, "M5 11L20 19V37L5 29Z" to 0xFFD9D9E2, "M35 11L20 19V37L35 29Z" to 0xFFB3B3C2).map { (d, c) -> path(d).asComposePath() to Color(c) } }
/** Un dado con tres caras a la vista; arriba, la del [n]. */
internal fun DrawScope.die(n: Int) = withTransform({ scale(size.width / 40, size.width / 40, Offset.Zero) }) {
    FACES.forEach { (p, c) -> drawPath(p, c) }
    fun face(cx: Float, cy: Float, ux: Float, uy: Float, vx: Float, vy: Float, q: Int) = DOTS[q - 1].forEach { (a, b) -> drawOval(Color(0xFF26232E), Offset(cx + a * ux + b * vx - 1.7f, cy + a * uy + b * vy - 1.5f), Size(3.4f, 3f)) }
    val (left, right) = AROUND[n - 1]
    face(20f, 11f, 4f, 2.1f, -4f, 2.1f, n); face(12.5f, 24f, 3.9f, 2.1f, 0f, 4.6f, left); face(27.5f, 24f, 3.9f, -2.1f, 0f, 4.6f, right)
}
