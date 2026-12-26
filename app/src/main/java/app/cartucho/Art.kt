package app.cartucho

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fotos de Evan-Amos (Wikimedia Commons), menos la de NAOMI, que es de Coentor, la de Pokémon Mini, que es de Sesu Prime, las de ZX Spectrum, Amstrad CPC y Amiga, que son de Bill Bertram, la de MSX, de Doppelgangland, y la de X68000, de htomari. La de Uzebox es un dibujo nuestro. Las licencias están en [CREDITS]. */
private val PHOTOS = mapOf(
    "psp" to R.drawable.photo_psp, "gba" to R.drawable.photo_gba, "snes" to R.drawable.photo_snes, "md" to R.drawable.photo_md,
    "n64" to R.drawable.photo_n64, "ps1" to R.drawable.photo_ps1, "dc" to R.drawable.photo_dc, "gc" to R.drawable.photo_gc,
    "nes" to R.drawable.photo_nes, "gb" to R.drawable.photo_gb, "gbc" to R.drawable.photo_gbc, "sms" to R.drawable.photo_sms,
    "gg" to R.drawable.photo_gg, "vb" to R.drawable.photo_vb, "arcade" to R.drawable.photo_arcade,
    "ps2" to R.drawable.photo_ps2, "nds" to R.drawable.photo_nds, "3ds" to R.drawable.photo_3ds,
    "sg" to R.drawable.photo_sg, "s32x" to R.drawable.photo_s32x, "pce" to R.drawable.photo_pce, "ngp" to R.drawable.photo_ngp, "ws" to R.drawable.photo_ws,
    "a26" to R.drawable.photo_a26, "a52" to R.drawable.photo_a52, "a78" to R.drawable.photo_a78, "lynx" to R.drawable.photo_lynx, "naomi" to R.drawable.photo_naomi,
    "sat" to R.drawable.photo_sat, "mcd" to R.drawable.photo_mcd, "ngcd" to R.drawable.photo_ngcd, "pcecd" to R.drawable.photo_pcecd, "3do" to R.drawable.photo_3do,
    "jag" to R.drawable.photo_jag, "gw" to R.drawable.photo_gw, "mini" to R.drawable.photo_mini, "chf" to R.drawable.photo_chf, "o2" to R.drawable.photo_o2, "intv" to R.drawable.photo_intv, "cv" to R.drawable.photo_cv, "vec" to R.drawable.photo_vec, "sv" to R.drawable.photo_sv, "uze" to R.drawable.photo_uze,
    "zx" to R.drawable.photo_zx, "zx81" to R.drawable.photo_zx81, "cpc" to R.drawable.photo_cpc, "c64" to R.drawable.photo_c64, "msx" to R.drawable.photo_msx, "amiga" to R.drawable.photo_amiga, "x68k" to R.drawable.photo_x68k,
)

const val CREDITS = "Fotos de las consolas: Evan-Amos, en Wikimedia Commons. Son de dominio público, salvo SNES-Mod1, Dreamcast, Sega-SG-1000, Atari-7800, TurboDuo, 3DO-FZ1, Atari-Jaguar, Magnavox-Odyssey-2, Intellivision, Vectrex (…-Console-Set) y Sinclair-ZX81, con licencia CC BY-SA 3.0: creativecommons.org/licenses/by-sa/3.0. " +
    "Se han reducido de tamaño. La de Game Boy Color la recortó Gunnar.offel; a las de NES, 3DS, 32X y Supervision les hemos quitado el fondo. La de ColecoVision la recortó OliverGalvin.\n\nFoto de Pokémon Mini: Sesu Prime, en Wikimedia Commons (Pokemon mini), CC BY-SA 3.0. Foto de NAOMI: Coentor, en Wikimedia Commons (Del Tilt al Byte - 13), CC BY-SA 3.0, recortada. Fotos de ZX Spectrum, Amstrad CPC y Amiga: Bill Bertram, en Wikimedia Commons (ZXSpectrum48k, Amstrad CPC464 y Amiga500 system), CC BY-SA 2.5: creativecommons.org/licenses/by-sa/2.5, sin su fondo. Foto de X68000: htomari, en Wikimedia Commons (Sharp X68000 XVI), CC BY-SA 2.0: creativecommons.org/licenses/by-sa/2.0, sin su fondo. Foto de MSX: Doppelgangland y Ubcule (Sony HitBit HB-10P), dominio público. Dibujo de Arcade: publicdomainq, CC0, sin su fondo.\n\n" +
    "Logotipos de Nintendo, Sega, Sony, Atari, NEC, SNK y 3DO: Wikimedia Commons, dominio público. Son marcas de sus dueños, sin relación con Inmedroid.\n\nCarátulas: Libretro (github.com/libretro-thumbnails), de los dueños de cada juego. Nombres de los juegos: FinalBurn Neo, MAME 2003-Plus y Flycast.\n\nTelegram: TDLib (Boost 1.0), OpenSSL y ZXing (Apache 2.0). No es una app oficial de Telegram. Archivos .rar: libarchive, de Tim Kientzle (BSD)."

/** Las fotos ya preparadas para la tarjeta gráfica. Leerlas mientras se dibuja daba un tirón cada vez que se cambiaba de pantalla. */
internal object Photos {
    private val memory = object : LruCache<String, ImageBitmap>(28_000_000) { override fun sizeOf(k: String, b: ImageBitmap) = b.width * b.height * 4 }
    /** [cut] es cuánto se encoge al leerla: 2, a la mitad; 8, para los iconos. */
    fun cached(id: String, cut: Int = 1): ImageBitmap? = memory.get("$id#$cut")
    suspend fun load(ctx: Context, id: String, cut: Int = 1): ImageBitmap = cached(id, cut) ?: withContext(Dispatchers.IO) {
        val wide = ctx.resources.displayMetrics.run { maxOf(widthPixels, heightPixels) }
        val o = BitmapFactory.Options().apply { inScaled = false; inSampleSize = if (cut == 8) 8 else if (wide <= 720) cut * 2 else cut; inPreferredConfig = Bitmap.Config.HARDWARE }
        BitmapFactory.decodeResource(ctx.resources, PHOTOS.getValue(id), o).asImageBitmap()
    }.also { memory.put("$id#$cut", it) }
}

@Composable fun ConsolePhoto(id: String, m: Modifier, align: Alignment = Alignment.Center, cut: Int = 1) {
    val ctx = LocalContext.current
    var p by remember(id, cut) { mutableStateOf(Photos.cached(id, cut)) }
    LaunchedEffect(id, cut) { if (p == null) p = Photos.load(ctx, id, cut) }
    val x = p
    if (x == null) Box(m) else Image(x, null, m, align, ContentScale.Fit, filterQuality = FilterQuality.Medium)
}

/** Una carátula entera dentro del hueco. Si no tiene su misma forma, alrededor se ve ella misma, borrosa y oscura. */
@Composable fun Picture(a: Art, m: Modifier) = Canvas(m) {
    val near = a.ratio / (size.width / size.height) in .88f..1.14f
    if (!near) drawImage(a.tiny, dstSize = IntSize(size.width.toInt() + 1, size.height.toInt() + 1), colorFilter = ColorFilter.tint(Color(0x73000000), BlendMode.SrcAtop), filterQuality = FilterQuality.Low)
    val w = a.full.width; val h = a.full.height; val q = if (near) maxOf(size.width / w, size.height / h) else minOf(size.width / w, size.height / h)
    drawImage(a.full, dstOffset = IntOffset(((size.width - w * q) / 2).toInt(), ((size.height - h * q) / 2).toInt()), dstSize = IntSize((w * q + .5f).toInt(), (h * q + .5f).toInt()), filterQuality = FilterQuality.Medium)
}

/** Fondo con un patrón distinto según la consola. */
@Composable fun Wall(i: Int, m: Modifier) = Canvas(m) {
    val w = Color(0x12FFFFFF); val u = size.width / 400
    when (i % 3) {
        0 -> for (r in listOf(190, 150, 110, 70)) drawCircle(w, r * u, Offset(290 * u, size.height / 2))
        1 -> for (n in 0..5) drawPath(Path().apply {
            val x = n * 80 * u; val h = size.height
            moveTo(x - 60 * u, h); lineTo(x + 60 * u, 0f); lineTo(x + 95 * u, 0f); lineTo(x - 25 * u, h); close()
        }, w)
        else -> for (n in 0..79) drawRoundRect(w, Offset((n % 10 * 42 + 6) * u, (n / 10 * 40 + 4) * u), Size(20 * u, 20 * u), CornerRadius(5 * u, 5 * u))
    }
}
