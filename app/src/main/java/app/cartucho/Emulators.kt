package app.cartucho

import android.content.Context
import android.os.Build
import android.view.KeyEvent
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/** Error que se puede enseñar tal cual a quien usa la app. */
class Problem(message: String) : Exception(message)

/** Suma SHA-256 de un archivo: dice si ha llegado entero y es el que tiene que ser. */
internal fun sum(f: File): String {
    val d = java.security.MessageDigest.getInstance("SHA-256"); f.inputStream().use { i -> val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; d.update(b, 0, n) } }
    return d.digest().joinToString("") { "%02x".format(it) }
}

internal object Web {
    private fun connect(url: String, open: Int = 15000, read: Int = 20000): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = open; c.readTimeout = read; c.setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
        if (c.responseCode != 200) { val n = c.responseCode; c.disconnect(); throw if (n == 404) Missing() else IOException("HTTP $n") }
        return c
    }
    /** Un archivo pequeño, o null si no existe. No cierra la conexión, para que el siguiente llegue antes. */
    fun bytes(url: String): ByteArray? = try { connect(url, 7000, 10000).inputStream.use { it.readBytes() } } catch (e: Missing) { null }
    /** Recorre un JSON largo sin guardarlo entero en memoria. */
    fun <T> json(url: String, read: (android.util.JsonReader) -> T): T = connect(url).run { try { android.util.JsonReader(inputStream.bufferedReader()).use(read) } finally { disconnect() } }
    class Missing : IOException("HTTP 404")
    fun text(url: String): String = connect(url).run { try { inputStream.bufferedReader().readText() } finally { disconnect() } }
    /** Descarga a un archivo e informa del avance, de 0 a 1. */
    fun file(url: String, to: File, progress: (Float) -> Unit) {
        val c = connect(url)
        try {
            val total = c.contentLengthLong
            if (total > 0 && to.parentFile!!.usableSpace < total * 3) throw Problem("No queda espacio en la consola")
            c.inputStream.use { i -> to.outputStream().use { o ->
                val buf = ByteArray(1 shl 16); var done = 0L; var told = 0L
                while (true) {
                    val n = i.read(buf); if (n < 0) break
                    o.write(buf, 0, n); done += n
                    if (total > 0 && done - told > total / 100) { told = done; progress(done.toFloat() / total) }
                }
                if (total > 0 && done != total) throw IOException("descarga incompleta")
            } }
        } finally { c.disconnect() }
    }
}

/**
 * Núcleo de Libretro que se ejecuta dentro de la app.
 * [options] son sus ajustes; [analog], si usa la palanca; [stream], si sabe leer el juego sin copiarlo antes.
 */
class Core(val lib: String, val ratio: Float, val options: Map<String, String> = emptyMap(), val analog: Boolean = false, val stream: Boolean = false, val pad: String = "",
    /** Botón de la consola portátil -> botón que espera el núcleo, para que A sea A en todas. */
    val map: Map<Int, Int> = emptyMap(),
    /** Otro núcleo para la misma consola, por si con el primero no se abre un juego. */
    val name: String = "", val alt: Core? = null,
    /** Juegos de varios gigas: el núcleo los lee donde están, a través de [Puente]. */
    val link: Boolean = false,
    /** No asigna los botones hasta que se le dice qué mandos hay conectados. */
    val plug: Boolean = false,
    /** Archivos propios del emulador, que se descargan con él. */
    val extra: Extra? = null,
    /** Ajuste de la definición de la imagen, con sus valores para normal, doble y triple. */
    val sharp: Pair<String, List<String>>? = null,
    /** Ajuste de cómo se colocan las dos pantallas y sus valores, por su nombre en el menú. */
    val layout: Pair<String, List<Pair<String, String>>>? = null,
    /** Versión de OpenGL ES que necesita, como 0x30002 para la 3.2. */
    val gl: Int = 0,
    /** Solo existe para procesadores ARM de 64 bits. */
    val arm64: Boolean = false,
    /** Lo que puede hacer la palanca derecha; lo primero, si no se cambia en el menú del juego. */
    val right: List<Right> = listOf(Right.NONE))

/** Archivos que un emulador necesita a su lado: un [zip] del servidor de Libretro, o [files] sueltos de su código oficial ([base]) que van en [into]. */
class Extra(val zip: String = "", val base: String = "", val into: String = "", val files: List<String> = emptyList())

private val arm = (Build.SUPPORTED_ABIS as Array<String>?)?.contains("arm64-v8a") == true

/** Falso si el emulador no existe para el procesador de esta consola. */
fun available(c: Core) = !c.arm64 || arm
fun noEmulator(c: Console) = "${c.name} necesita un procesador ARM de 64 bits, y el de esta consola es distinto."

/** Las que ya tenían otra palanca, o algo que se le parece. */
private val OWN = listOf(Right.OWN)
/** Citra y su heredero, Azahar, tienen los mismos ajustes, pero llaman distinto a los valores. */
private fun three(lib: String, options: Map<String, String>, sharp: List<String>, layout: List<String>, alt: Core? = null) = Core(lib, 0f, options, analog = true, link = true, name = lib.replaceFirstChar { it.uppercase() }, alt = alt, gl = 0x30002, right = OWN,
    sharp = "citra_resolution_factor" to sharp, layout = "citra_layout_option" to listOf("Una al lado de otra", "Una sobre otra", "Grande la de arriba", "Solo la de arriba").zip(layout))
private val citra = three("citra", mapOf("citra_touch_touchscreen" to "enabled"), listOf("1x (Native)", "2x", "3x"), listOf("Side by Side", "Default Top-Bottom Screen", "Large Screen, Small Screen", "Single Screen Only"))
private val azahar = three("azahar", mapOf("citra_graphics_api" to "OpenGL"), listOf("1", "2", "3"), listOf("side_by_side", "default", "large_screen", "single_screen"), citra)

val CORES: Map<String, Core> = run {
    val a = KeyEvent.KEYCODE_BUTTON_A; val b = KeyEvent.KEYCODE_BUTTON_B; val x = KeyEvent.KEYCODE_BUTTON_X; val y = KeyEvent.KEYCODE_BUTTON_Y
    val gambatte = Core("gambatte", 10 / 9f); val genesis = Core("genesis_plus_gx", 4 / 3f)
    mapOf(
        "nes" to Core("nestopia", 4 / 3f), "gb" to gambatte, "gbc" to gambatte, "gba" to Core("mgba", 1.5f),
        "snes" to Core("snes9x", 4 / 3f), "md" to genesis, "sms" to genesis, "gg" to genesis,
        "arcade" to Core("fbneo", 4 / 3f, right = OWN, name = "FinalBurn Neo", alt = Core("mame2003_plus", 4 / 3f, mapOf("mame2003-plus_skip_disclaimer" to "enabled", "mame2003-plus_skip_warnings" to "enabled"), name = "MAME 2003-Plus", right = OWN)),
        // Virtual Boy tenía una segunda cruceta: es la palanca derecha.
        "vb" to Core("mednafen_vb", 384 / 224f, mapOf("vb_right_analog_to_digital" to "enabled"), right = OWN),
        "n64" to Core("mupen64plus_next_gles3", 4 / 3f, analog = true, map = mapOf(a to b, b to y, y to a), right = OWN),
        "ps1" to Core("pcsx_rearmed", 4 / 3f, analog = true, stream = true, pad = "dualshock", right = OWN),
        // La PSP solo tenía una palanca, y muchos juegos mueven la cámara con los cuatro botones.
        "psp" to Core("ppsspp", 16 / 9f, analog = true, link = true, extra = Extra(zip = "PPSSPP"), right = listOf(Right.BUTTONS, Right.CROSS, Right.NONE),
            sharp = "ppsspp_internal_resolution" to listOf("480x272", "960x544", "1440x816")),
        // "vblank_pacing": sin él, los juegos de 30 imágenes por segundo van al doble de velocidad y el sonido llega a golpes.
        "dc" to Core("flycast", 4 / 3f, mapOf("reicast_vblank_pacing" to "enabled", "reicast_per_content_vmus" to "VMU A1"), analog = true, link = true, map = mapOf(a to b, b to a, x to y, y to x), right = listOf(Right.NONE, Right.BUTTONS, Right.CROSS),
            sharp = "reicast_internal_resolution" to listOf("640x480", "1280x960", "1920x1440")),
        "gc" to Core("dolphin", 4 / 3f, analog = true, link = true, plug = true, extra = Extra(zip = "Dolphin"), right = OWN,
            sharp = "dolphin_efb_scale" to listOf("1", "2", "3"),
            layout = "dolphin_wiimote_default_device" to listOf("Wiimote y Nunchuk" to "nunchuk", "Wiimote de lado" to "sideways", "Wiimote" to "upright", "Mando clásico" to "classic_pro", "Mando de GameCube" to "gamecube")),
        // LibretroDroid pinta con OpenGL; sin este ajuste usaría Vulkan.
        "ps2" to Core("armsx2", 4 / 3f, arm64 = true, options = mapOf("armsx2_renderer" to "OpenGL"), analog = true, link = true, right = OWN, sharp = "armsx2_upscale" to listOf("1x", "2x", "3x"),
            extra = Extra(base = "https://raw.githubusercontent.com/ARMSX2/ARMSX2/master/bin/resources/", into = "pcsx2/resources", files = listOf("GameIndex.yaml", "fonts/Roboto-Regular.ttf") +
                listOf("ffx_a.h", "ffx_a_fsr1.h", "ffx_cas.h", "ffx_fsr1.h", "fxaa.fx").map { "shaders/common/$it" } +
                listOf("cas", "convert", "imgui", "interlace", "merge", "present", "shadeboost", "tfx_fs", "tfx_vgs").map { "shaders/opengl/$it.glsl" })),
        // Azahar es el heredero de Citra, pero su núcleo solo existe para procesadores ARM.
        "3ds" to if (arm) azahar else citra,
        // La memoria rápida de melonDS falla en Android y deja la pantalla en negro.
        "nds" to Core("melondsds", 0f, mapOf("melonds_jit_fast_memory" to "disabled", "melonds_number_of_screen_layouts" to "1"), right = OWN,
            layout = "melonds_screen_layout1" to listOf("Una al lado de otra" to "left-right", "Una sobre otra" to "top-bottom", "Grande la de arriba" to "hybrid-top", "Grande la de abajo" to "hybrid-bottom", "Solo la de arriba" to "top", "Solo la de abajo" to "bottom")),
    )
}

/** Descarga, comprueba y guarda los núcleos. Salen del servidor oficial de Libretro (los de RetroArch). */
class Cores(ctx: Context) {
    private val dir = File(ctx.filesDir, "cores").apply { mkdirs() }
    private val system = PlayActivity.system(ctx)
    private val tmp = ctx.cacheDir
    private val base = "https://buildbot.libretro.com/nightly/android/latest/" + abi() + "/"
    private val assets = "https://buildbot.libretro.com/assets/system/"

    private fun abi() = Build.SUPPORTED_ABIS.firstOrNull { it in setOf("arm64-v8a", "armeabi-v7a", "x86_64", "x86") } ?: "arm64-v8a"
    fun file(c: Core) = File(dir, c.lib + ".so")
    private fun note(c: Core) = File(dir, c.lib + ".txt")
    /** Se escribe al terminar de descargar los archivos propios del emulador. */
    private fun ready(c: Core) = File(dir, c.lib + ".listo")
    fun has(c: Core): Boolean = file(c).exists() && (c.extra == null || ready(c).exists()) && (c.alt == null || file(c.alt).exists())
    /** Fecha y código de control de la versión instalada, como "2026-12-22 efd892da". */
    fun version(c: Core) = runCatching { note(c).readText() }.getOrNull()

    /** Lo último publicado de cada núcleo. */
    fun latest(): Map<String, Latest> = coreIndex(Web.text("$base.index-extended"))

    fun install(c: Core, index: Map<String, Latest> = latest(), progress: (Float) -> Unit) {
        val parts = listOfNotNull<((Float) -> Unit) -> Unit>(c.alt?.let { a -> { p -> get(a, index, p) } }, c.extra?.let { e -> { p -> extra(c, e, p) } }, { p -> get(c, index, p) })
        parts.forEachIndexed { i, f -> f { progress((i + it) / parts.size) } }
    }

    private fun extra(c: Core, e: Extra, progress: (Float) -> Unit) {
        ready(c).delete()
        if (e.zip.isNotEmpty()) {
            val zip = File(tmp, e.zip + ".zip")
            try { Web.file(assets + e.zip + ".zip", zip, progress); unpack(zip, system) } finally { zip.delete() }
        }
        val to = File(system, e.into)
        e.files.forEachIndexed { i, n ->
            val b = Web.bytes(e.base + n); progress((i + 1f) / e.files.size)
            // Si una versión nueva deja de traer un archivo suelto, no pasa nada; el primero es el imprescindible.
            if (b != null) File(to, n).run { parentFile!!.mkdirs(); writeBytes(b) } else if (i == 0) throw IOException("falta $n")
        }
        ready(c).writeText("")
    }

    private fun get(c: Core, index: Map<String, Latest>, progress: (Float) -> Unit) {
        val new = index[c.lib] ?: throw Problem("Este emulador no está disponible para el procesador de tu consola")
        val zip = File(tmp, c.lib + ".zip"); val so = File(dir, c.lib + ".tmp")
        try {
            Web.file(base + new.file, zip, progress)
            // Al leerlo hasta el final, el propio .zip comprueba que ha llegado bien. El código de la lista no sirve para eso:
            // cuando publican dos versiones el mismo día, la lista y el archivo no coinciden durante horas.
            ZipInputStream(zip.inputStream().buffered()).use { z ->
                var e = z.nextEntry; while (e != null && !e.name.endsWith(".so")) e = z.nextEntry
                if (e == null) throw IOException("sin núcleo")
                so.outputStream().use { o -> val b = ByteArray(1 shl 16); while (true) { val n = z.read(b); if (n < 0) break; o.write(b, 0, n) } }
            }
            so.setReadOnly(); file(c).delete()
            if (!so.renameTo(file(c))) throw IOException("no se pudo guardar")
            note(c).writeText(new.version)
        } catch (e: java.util.zip.ZipException) { throw Problem("La descarga ha llegado mal. Prueba otra vez")
        } finally { zip.delete(); so.delete() }
    }
}

/** Versión publicada de un núcleo: su fecha y código de control, como "2026-12-22 efd892da", y el archivo donde está. */
class Latest(val version: String, val file: String)

/** Lee la lista del servidor. Casi todos los archivos se llaman "x_libretro_android.so.zip", pero alguno va sin "_android". */
internal fun coreIndex(text: String): Map<String, Latest> = text.lines().mapNotNull { l ->
    l.trim().split(' ').takeIf { it.size == 3 && it[2].endsWith(".so.zip") }?.let { it[2].substringBefore("_libretro") to Latest(it[0] + " " + it[1], it[2]) }
}.toMap()

/** Descomprime [zip] dentro de [to], sin dejar que nada se salga de esa carpeta. */
internal fun unpack(zip: File, to: File) {
    val root = to.canonicalPath + File.separator
    ZipInputStream(zip.inputStream().buffered()).use { z ->
        while (true) {
            val e = z.nextEntry ?: break; val f = File(to, e.name)
            if (!(f.canonicalPath + File.separator).startsWith(root)) throw IOException("ruta no válida")
            if (e.isDirectory) f.mkdirs() else { f.parentFile!!.mkdirs(); f.outputStream().use { z.copyTo(it) } }
        }
    }
}
