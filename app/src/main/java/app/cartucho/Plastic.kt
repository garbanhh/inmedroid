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

private val EMBLEMS = mapOf(
    "Nintendo" to listOf("M9 4H15V9H20V15H15V20H9V15H4V9H9Z" to true),
    "Sega" to listOf("M12 3.5A8.5 8.5 0 1 0 12 20.5A8.5 8.5 0 1 0 12 3.5Z" to true, "M10.2 6.5H13.8V10.2H17.5V13.8H13.8V17.5H10.2V13.8H6.5V10.2H10.2Z" to false),
    "Sony" to listOf("M12 3A9 9 0 1 0 12 21A9 9 0 1 0 12 3Z" to true, "M12 9.4A2.6 2.6 0 1 0 12 14.6A2.6 2.6 0 1 0 12 9.4Z" to false),
    "Arcade" to listOf("M12 2.5A4 4 0 1 0 12 10.5A4 4 0 1 0 12 2.5ZM11 10H13V16H11ZM4.500 16H19.500V20H4.500Z" to true),
)
private val EMBLEM_PATHS = HashMap<String, List<Pair<androidx.compose.ui.graphics.Path, Boolean>>>()
internal fun hasEmblem(brand: String) = brand in EMBLEMS
/** Una pieza que recuerda a la marca; no es su logotipo. [c] es el color de debajo. */
internal fun DrawScope.emblem(brand: String, c: Color, size: Float) {
    val l = EMBLEM_PATHS.getOrPut(brand) { (EMBLEMS[brand] ?: EMBLEMS.getValue("Arcade")).map { (d, on) -> path(d).asComposePath() to on } }
    val k = size / 24
    withTransform({ translate((this@emblem.size.width - size) / 2, (this@emblem.size.height - size) / 2); scale(k, k, Offset.Zero) }) {
        l.forEach { (p, on) -> drawPath(p, if (on) Color.White else c) }
        if (brand == "Sony") drawCircle(c.copy(alpha = .6f), 6f, Offset(12f, 12f), style = Stroke(1f))
    }
}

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
