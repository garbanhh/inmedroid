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
open class Problem(message: String) : Exception(message)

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
class Core(val lib: String, val ratio: Float, val options: Map<String, String> = emptyMap(), val analog: Boolean = false, val stream: Boolean = false,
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
    /** Hace vibrar el mando en los juegos que vibraban. */
    val rumble: Boolean = false,
    /** Versión de OpenGL ES que necesita, como 0x30002 para la 3.2. */
    val gl: Int = 0,
    /** Solo existe para procesadores ARM de 64 bits. */
    val arm64: Boolean = false,
    /** No sabe cambiar de disco con el juego abierto: para poner otro, hay que abrirlo otra vez con ese. */
    val one: Boolean = false,
    /** Da por malos los discos .chd de las versiones antiguas, y hay que ponerles el dato que echa en falta. Ver puente.c. */
    val old: Boolean = false,
    /** Sabe guardar la partida a mitad. Si no, el menú no lo ofrece: un botón que no puede hacer nada sobra. */
    val keeps: Boolean = true,
    /** Lo que puede hacer la palanca derecha; lo primero, si no se cambia en los ajustes. */
    val right: List<Right> = listOf(Right.NONE),
    /** El ordenador llevaba ratón, y el emulador solo entiende uno de verdad: lo mueve la palanca derecha. Ver puente.c. */
    val mouse: Boolean = false)

/** Archivos que un emulador necesita a su lado: un [zip] del servidor de Libretro, o [files] sueltos de su código oficial ([base]) que van en [into]. */
class Extra(val zip: String = "", val base: String = "", val into: String = "", val files: List<String> = emptyList(),
    /** Las carpetas que son solo suyas, dentro de la de archivos del sistema: lo que se cuenta como suyo y se quita con él. */
    val mine: List<String> = listOf(into.ifEmpty { if (zip == "Dolphin") "dolphin-emu/Sys" else zip }))

private val arm = (Build.SUPPORTED_ABIS as Array<String>?)?.contains("arm64-v8a") == true

/** Falso si el emulador no existe para el procesador de esta consola. */
fun available(c: Core) = !c.arm64 || arm
fun noEmulator(c: Console) = "${c.name} necesita un procesador ARM de 64 bits, y el de esta consola es distinto."

/** Las que ya tenían otra palanca, o algo que se le parece. */
private val OWN = listOf(Right.OWN)
private fun three(lib: String, options: Map<String, String>, alt: Core? = null) = Core(lib, 0f, options, analog = true, link = true, name = lib.replaceFirstChar { it.uppercase() }, alt = alt, gl = 0x30002, right = OWN)
private val citra = three("citra", mapOf("citra_touch_touchscreen" to "enabled"))
private val azahar = three("azahar", mapOf("citra_graphics_api" to "OpenGL"), citra)

val CORES: Map<String, Core> = run {
    val a = KeyEvent.KEYCODE_BUTTON_A; val b = KeyEvent.KEYCODE_BUTTON_B; val x = KeyEvent.KEYCODE_BUTTON_X; val y = KeyEvent.KEYCODE_BUTTON_Y
    val gambatte = Core("gambatte", 10 / 9f, rumble = true); val genesis = Core("genesis_plus_gx", 4 / 3f)
    mapOf(
        "nes" to Core("nestopia", 4 / 3f), "gb" to gambatte, "gbc" to gambatte, "gba" to Core("mgba", 1.5f, rumble = true),
        "snes" to Core("snes9x", 4 / 3f), "md" to genesis, "sms" to genesis, "gg" to genesis,
        "arcade" to Core("fbneo", 4 / 3f, right = OWN, rumble = true, name = "FinalBurn Neo", alt = Core("mame2003_plus", 4 / 3f, mapOf("mame2003-plus_skip_disclaimer" to "enabled", "mame2003-plus_skip_warnings" to "enabled"), name = "MAME 2003-Plus", right = OWN)),
        // Virtual Boy tenía una segunda cruceta: es la palanca derecha.
        "vb" to Core("mednafen_vb", 384 / 224f, right = OWN),
        "n64" to Core("mupen64plus_next_gles3", 4 / 3f, analog = true, map = mapOf(a to b, b to y, y to a), right = OWN, rumble = true),
        "ps1" to Core("pcsx_rearmed", 4 / 3f, analog = true, stream = true, right = OWN, rumble = true),
        // La PSP solo tenía una palanca, y muchos juegos mueven la cámara con los cuatro botones.
        "psp" to Core("ppsspp", 16 / 9f, analog = true, link = true, extra = Extra(zip = "PPSSPP"), right = listOf(Right.BUTTONS, Right.CROSS, Right.NONE)),
        // "vblank_pacing": sin él, los juegos de 30 imágenes por segundo van al doble de velocidad y el sonido llega a golpes.
        "dc" to Core("flycast", 4 / 3f, mapOf("reicast_vblank_pacing" to "enabled", "reicast_per_content_vmus" to "VMU A1"), analog = true, link = true, map = mapOf(a to b, b to a, x to y, y to x), right = listOf(Right.NONE, Right.BUTTONS, Right.CROSS), rumble = true),
        "gc" to Core("dolphin", 4 / 3f, analog = true, link = true, plug = true, extra = Extra(zip = "Dolphin"), right = OWN, rumble = true),
        // LibretroDroid pinta con OpenGL; sin este ajuste usaría Vulkan.
        "ps2" to Core("armsx2", 4 / 3f, arm64 = true, options = mapOf("armsx2_renderer" to "OpenGL"), analog = true, link = true, right = OWN,
            extra = Extra(base = "https://raw.githubusercontent.com/ARMSX2/ARMSX2/master/bin/resources/", into = "pcsx2/resources", files = listOf("GameIndex.yaml", "fonts/Roboto-Regular.ttf") +
                listOf("ffx_a.h", "ffx_a_fsr1.h", "ffx_cas.h", "ffx_fsr1.h", "fxaa.fx").map { "shaders/common/$it" } +
                listOf("cas", "convert", "imgui", "interlace", "merge", "present", "shadeboost", "tfx_fs", "tfx_vgs").map { "shaders/opengl/$it.glsl" })),
        "sg" to genesis, "s32x" to Core("picodrive", 4 / 3f), "pce" to Core("mednafen_pce", 4 / 3f, plug = true),
        // Estos llaman A al botón que en la consola era el B, y al revés.
        "ngp" to Core("mednafen_ngp", 160 / 152f, map = mapOf(a to b, b to a)), "ws" to Core("mednafen_wswan", 224 / 144f), "lynx" to Core("handy", 160 / 102f),
        // Solo tenía un botón, y el emulador lo pone en B. La palanca hace de rueda en los juegos que la usaban.
        "a26" to Core("stella", 4 / 3f, analog = true, map = mapOf(a to b, x to a)),
        // La palanca derecha marca los números de su mando.
        "a52" to Core("a5200", 4 / 3f, analog = true, right = OWN), "a78" to Core("prosystem", 4 / 3f, right = OWN),
        // Los botones van como en Arcade: B es el primero de la máquina y A, el segundo.
        "naomi" to Core("flycast", 4 / 3f, mapOf("reicast_vblank_pacing" to "enabled"), analog = true, link = true, right = listOf(Right.NONE, Right.BUTTONS, Right.CROSS), rumble = true),
        // La memoria de estas consolas era una para todos los juegos y se llenaba enseguida: aquí cada juego tiene la suya.
        "mcd" to Core("genesis_plus_gx", 4 / 3f, mapOf("genesis_plus_gx_system_bram" to "per game", "genesis_plus_gx_cart_bram" to "per game"), link = true),
        "ngcd" to Core("neocd", 4 / 3f, mapOf("neocd_per_content_saves" to "On"), link = true, old = true),
        "pcecd" to Core("mednafen_pce", 4 / 3f, link = true, plug = true, one = true, old = true), "3do" to Core("opera", 4 / 3f, link = true, one = true, old = true),
        // La de Saturn se queda compartida: hay juegos que miran las partidas de otros. De que siempre parezca tener sitio se ocupa [SaturnMemory].
        "sat" to Core("yabasanshiro", 4 / 3f, analog = true, link = true, one = true, gl = 0x30000),
        "jag" to Core("virtualjaguar", 4 / 3f, mapOf("virtualjaguar_enhancement_profile" to "performance")), "sv" to Core("potator", 1f), "uze" to Core("uzem", 4 / 3f), "mini" to Core("pokemini", 1.5f, rumble = true),
        // Cada maquinita tiene su forma, y la dice el emulador.
        "gw" to Core("gw", 0f, keeps = false),
        // Su mando era un puño que se empujaba, se levantaba y se giraba: cada botón es uno de esos gestos.
        "chf" to Core("freechaf", 4 / 3f),
        // Solo tenía un botón, y el emulador lo pone en B.
        "o2" to Core("o2em", 4 / 3f, map = mapOf(a to b, b to a)),
        // La palanca derecha marca los números de su mando; en ColecoVision, los dos botones de más del mando grande.
        "intv" to Core("freeintv", 4 / 3f, right = OWN), "cv" to Core("gearcoleco", 4 / 3f, right = OWN),
        // Los cuatro botones iban en fila, del 1 al 4, y se disparaba con el último: aquí va en A.
        "vec" to Core("vecx", 330 / 410f, analog = true, map = mapOf(a to y, b to x, x to b, y to a)),
        // Los ordenadores. Las cintas y los discos sueltos de un juego de Spectrum se abren de uno en uno.
        "zx" to Core("fuse", 4 / 3f, one = true), "zx81" to Core("81", 4 / 3f, one = true), "cpc" to Core("cap32", 24 / 17f, mapOf("cap32_combokey" to "disabled")),
        // Su mando solo tenía un botón, y el emulador lo pone en B. Select enseñaría el teclado de VICE, y dos de sus atajos chocan con teclas del nuestro.
        "c64" to Core("vice_x64", 4 / 3f, mapOf("vice_mapper_select" to "---", "vice_mapper_statusbar" to "---", "vice_mapper_joyport_switch" to "---", "vice_retropad_options" to "jump"), map = mapOf(a to b, b to a)),
        // Los cartuchos arrancan con una BIOS libre, C-BIOS, que viene en el código oficial del emulador. Su .zip no vale: lleva también las de los fabricantes.
        "msx" to Core("bluemsx", 4 / 3f, extra = Extra(base = "https://raw.githubusercontent.com/libretro/blueMSX-libretro/master/system/bluemsx/", mine = listOf("Databases", "Machines"), files = Msx.FILES)),
        // El disparo es su botón 1, que el emulador pone en B. Las palancas mueven el ratón. Lo que guardan los juegos va aparte: el disco es una copia que se tira al salir.
        "amiga" to Core("puae", 4 / 3f, mapOf("puae_mapper_select" to "---", "puae_mapper_statusbar" to "---", "puae_mapper_mouse_toggle" to "---", "puae_floppy_write_redirect" to "enabled", "puae_analogmouse" to "right"), map = mapOf(a to b, b to a), right = OWN),
        // Sin esto recordaría los últimos discos y los volvería a poner con otro juego. L2 abriría el menú del emulador.
        "x68k" to Core("px68k", 4 / 3f, mapOf("px68k_save_fdd_path" to "disabled", "px68k_save_hdd_path" to "disabled", "px68k_j2k_p1_l2" to "none", "px68k_j2k_p1_r2" to "none", "px68k_j2k_p2_l2" to "none"), right = OWN, mouse = true),
        // Azahar es el heredero de Citra, pero su núcleo solo existe para procesadores ARM.
        "3ds" to if (arm) azahar else citra,
        // La memoria rápida de melonDS falla en Android y deja la pantalla en negro.
        "nds" to Core("melondsds", 0f, mapOf("melonds_jit_fast_memory" to "disabled", "melonds_number_of_screen_layouts" to "1"), right = OWN, rumble = true),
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
    /** El código de control de lo que se instaló, para saber después si se ha estropeado. Los de antes de la 0.25 no lo tienen. */
    private fun seal(c: Core) = File(dir, c.lib + ".crc")
    /** Se escribe al terminar de descargar los archivos propios del emulador. */
    private fun ready(c: Core) = File(dir, c.lib + ".listo")
    fun has(c: Core): Boolean = file(c).exists() && (c.extra == null || ready(c).exists()) && (c.alt == null || file(c.alt).exists())
    /** Fecha y código de control de la versión instalada, como "2026-12-22 efd892da". */
    fun version(c: Core) = runCatching { note(c).readText() }.getOrNull()
    /** Al actualizar, la que había se guarda: las de Libretro salen cada día, y alguna puede venir con un fallo. */
    private fun spare(f: File) = File(f.path + ".antes")
    /** La versión que se quedó guardada, si la hay. */
    fun other(c: Core) = spare(file(c)).takeIf { it.exists() }?.let { runCatching { spare(note(c)).readText() }.getOrNull() }
    /** Pone la versión guardada y guarda la que había. Haciéndolo otra vez, se vuelve a la de ahora. */
    fun swap(c: Core) = listOfNotNull(c, c.alt?.takeIf { other(it) != null }).forEach { k ->
        for (f in listOf(file(k), note(k))) { val t = File(f.path + ".tmp"); if (!f.renameTo(t) || !spare(f).renameTo(f) || !t.renameTo(spare(f))) throw Problem("No se ha podido cambiar de versión. Prueba otra vez") }
        // El código de control va con su archivo; puede que alguno de los dos no lo tenga.
        val s = seal(k); val t = File(s.path + ".tmp"); s.renameTo(t); spare(s).renameTo(s); t.renameTo(spare(s))
    }
    /** Lo propio de un emulador, aparte del núcleo. En esas mismas carpetas puede haber BIOS y tarjetas de memoria: solo cuenta esto. */
    private fun own(c: Core) = c.extra?.mine.orEmpty().filter { it.isNotEmpty() }.map { File(system, it) }
    private fun all(c: Core): List<File> = listOf(ready(c), file(c), note(c), seal(c), spare(file(c)), spare(note(c)), spare(seal(c))) + own(c) + c.alt?.let(::all).orEmpty()
    /** Lo que ocupa con todo lo suyo. */
    fun weight(c: Core) = all(c).sumOf { f -> f.walk().filter { it.isFile }.sumOf { it.length() } }
    /** Lo quita. Las partidas, la BIOS y los ajustes se quedan: al volver a descargarlo, todo sigue como estaba. */
    fun remove(c: Core) = all(c).forEach { it.deleteRecursively() }
    /** Hay una más nueva que ofrecer: ni es la que está puesta ni la que se quitó para volver atrás. */
    fun offers(c: Core, index: Map<String, Latest>) = index[c.lib]?.version.let { it != null && !sameCore(it, version(c)) && !sameCore(it, other(c)) }

    /** El núcleo está entero: es lo que se instaló o, si no se apuntó, al menos no le falta un trozo. */
    fun sound(c: Core) = listOfNotNull(c, c.alt).all(::fine)
    private fun fine(k: Core): Boolean { val f = file(k); if (!f.exists()) return true; val s = runCatching { seal(k).readText().toLong() }.getOrNull(); return if (s != null) crcOf(f) == s else whole(f) }
    /** Olvida qué versión es la dañada, para que al llegar la nueva no se quede como «la anterior». El archivo sigue ahí hasta entonces: si la descarga falla, no se pierde nada. */
    fun scrap(c: Core) = listOfNotNull(c, c.alt).filterNot(::fine).forEach { note(it).delete() }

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
            val b = Web.bytes(e.base + n.replace(" ", "%20")); progress((i + 1f) / e.files.size)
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
            val sum = crcOf(so); so.setReadOnly()
            // La misma otra vez no se guarda: se perdería la anterior de verdad.
            if (file(c).exists() && version(c) != null && !sameCore(version(c), new.version)) { file(c).renameTo(spare(file(c))); note(c).renameTo(spare(note(c))); spare(seal(c)).delete(); seal(c).renameTo(spare(seal(c))) } else file(c).delete()
            if (!so.renameTo(file(c))) { spare(file(c)).renameTo(file(c)); spare(note(c)).renameTo(note(c)); spare(seal(c)).renameTo(seal(c)); throw IOException("no se pudo guardar") }
            note(c).writeText(new.version); seal(c).writeText("$sum")
        } catch (e: java.util.zip.ZipException) { throw Problem("La descarga ha llegado mal. Prueba otra vez")
        } finally { zip.delete(); so.delete() }
    }
}

/** Un programa de Android (ELF) dice al principio dónde acaba su último índice, que va al final: si el archivo no llega hasta ahí, le falta un trozo. */
internal fun whole(f: File): Boolean = runCatching {
    val h = ByteArray(64); java.io.DataInputStream(f.inputStream()).use { it.readFully(h) }; val b = java.nio.ByteBuffer.wrap(h).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    if (b.getInt(0) != 0x464C457F) return@runCatching false
    val (at, each, n) = if (h[4].toInt() == 2) Triple(b.getLong(40), b.getShort(58), b.getShort(60)) else Triple(b.getInt(32).toLong(), b.getShort(46), b.getShort(48))
    f.length() >= at + each * n
}.getOrDefault(false)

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

/** El mismo emulador: lo dice su código de control. Libretro lo publica cada día con la fecha nueva, aunque no haya cambiado nada. */
internal fun sameCore(a: String?, b: String?) = a != null && b != null && a.substringAfter(' ') == b.substringAfter(' ')
