package app.cartucho

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.swordfish.libretrodroid.VirtualFile
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Juego listo para el núcleo: un archivo ([path]) o los originales ya abiertos ([files]). [links] son archivos huecos y cómo abrir los de verdad: ver [Puente]. */
class Loaded(val path: String? = null, val files: List<VirtualFile> = emptyList(), val links: Map<String, () -> ParcelFileDescriptor?> = emptyMap(),
    /** Ajustes que pide este juego en concreto. Mandan los que haya elegido quien juega. */
    val options: Map<String, String> = emptyMap(),
    /** Archivo con la memoria del aparato, si este juego la comparte con otros. */
    val common: String? = null,
    /** Lo que hay que teclear para que arranque, en los ordenadores antiguos. */
    val typing: List<Int> = emptyList(),
    /** Cuántas imágenes hay que esperar antes de teclearlo. Lo de fábrica es lo que tarda el ZX81 en cargar un juego. */
    val pause: Int = 150,
    /** Algo que conviene saber antes de jugar: se dice al abrirlo. */
    val warn: String = "")

/** Archivos que nombra un índice de disco (.cue, .gdi o .m3u). */
internal fun sheetFiles(name: String, text: String): List<String> = when (name.substringAfterLast('.').lowercase()) {
    "cue" -> Regex("^\\s*FILE\\s+(?:\"([^\"]+)\"|(\\S+))", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)).findAll(text).map { it.groupValues[1] + it.groupValues[2] }.toList()
    "gdi" -> text.lines().drop(1).mapNotNull { Regex("^\\s*\\d+\\s+\\d+\\s+\\d+\\s+\\d+\\s+(?:\"([^\"]+)\"|(\\S+))").find(it)?.let { m -> m.groupValues[1] + m.groupValues[2] } }
    "m3u" -> text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
    else -> emptyList()
}.distinct()

/** Cómo acaba el nombre de una descarga que aún no está entera. */
internal const val COMING = ".descargando"
internal val SHEETS = setOf("cue", "gdi", "m3u")
/** Dónde puede estar un archivo que nombra una lista de discos, en minúsculas: en la ruta que dice o, si no, junto a ella. [list] es el identificador de la lista. */
internal fun pathsOf(list: String, path: String): List<String> {
    val home = list.lowercase().split('/').dropLast(1); var at = home
    for (p in path.lowercase().replace('\\', '/').split('/')) if (p == "..") at = at.dropLast(1) else if (p.isNotEmpty() && p != ".") at = at + p
    return listOf(at, home + baseName(path).lowercase()).map { it.joinToString("/") }.distinct()
}
internal fun baseName(path: String) = path.replace('\\', '/').substringAfterLast('/')
internal fun flatten(text: String, files: List<String>) = files.sortedByDescending { it.length }.fold(text) { t, f -> t.replace(f, baseName(f)) }

/** BIOS de placas de recreativa: van junto a los juegos y varios las comparten. */
internal val BOARDS = setOf("neogeo", "neocdz", "pgm", "skns", "decocass", "isgsm", "midssio", "nmk004", "ym2608", "cchip", "bubsys", "namcoc69", "namcoc70", "namcoc75", "coleco", "qsound")

/** Lo mismo en las placas de Sega y de Sammy que abre Flycast. */
internal val SEGA_BOARDS = setOf("naomi", "naomi2", "naomigd", "awbios", "segasp", "hod2bios", "f355bios", "f355dlx", "airlbios")

/** Las BIOS de Neo Geo CD, con los nombres que les da MAME. Las demás empiezan por «neocd». */
private val NEO_CD = setOf("neocd.zip", "neocdz.zip", "neocd.bin", "front-sp1.bin", "top-sp1.bin", "uni-bioscd.rom")

/** Las de Amiga, cada una de un modelo. */
internal val KICKS = listOf("kick33180.A500", "kick34005.A500", "kick37175.A500", "kick37350.A600", "kick40063.A600", "kick39106.A1200", "kick40068.A1200", "kick39106.A4000", "kick40068.A4000", "kick34005.CDTV", "kick40060.CD32", "kick40060.CD32.ext")
/** Los juegos de Amiga que venían en un disco duro o se han pasado a uno. */
private val HARD = setOf("lha", "hdf", "hdz", "slave")
/**
 * El archivo con el que arranca un juego de Amiga preparado para disco duro con WHDLoad, que es una carpeta entera: el de más afuera y, si hay
 * varios, el que se llama como el juego. Null si ahí no hay ninguno.
 */
internal fun slaveOf(names: List<String>, game: String): String? {
    fun plain(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
    val g = plain(game)
    return names.filter { it.endsWith(".slave", true) }.minWithOrNull(compareBy({ n -> n.count { it == '/' } }, { n -> if (plain(baseName(n).substringBeforeLast('.')).let { it.isNotEmpty() && (g.startsWith(it) || it.startsWith(g)) }) 0 else 1 }, { it.length }, { it }))
}
/**
 * PUAE deja al lado de las partidas un disquete en blanco de 2 MB por cada uno que se mete, para apuntar ahí lo que grabe el juego. Casi ninguno
 * graba: estos se quitan, y el emulador los vuelve a hacer cuando los necesita. Tras la cabecera van las pistas, a cero si no se ha grabado nada.
 */
internal fun sweepDisks(dir: File) = dir.listFiles().orEmpty().filter { it.name.endsWith("_save.adf") && blankDisk(it) }.forEach { it.delete() }
internal fun blankDisk(f: File): Boolean = runCatching { f.inputStream().buffered(1 shl 16).use { i ->
    val h = ByteArray(12); if (i.read(h) != 12 || String(h, 0, 8, Charsets.US_ASCII) != "UAE-1ADF") return false
    repeat((h[10].toInt() and 255 shl 8) + (h[11].toInt() and 255)) { val t = ByteArray(12); if (i.read(t) != 12 || (8..11).any { n -> t[n] != 0.toByte() }) return false }
    val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; for (x in 0 until n) if (b[x] != 0.toByte()) return false }
    true
} }.getOrDefault(false)

/** Las de Odyssey 2: la suya y las de las otras tres versiones de la máquina. */
internal val O2_BIOS = listOf("o2rom.bin", "c52.bin", "g7400.bin", "jopac.bin")

/** Los discos que estos emuladores cambian sin salir del juego. Las cintas y los cartuchos no: se abren solos. */
private val SWAPS = mapOf("cpc" to setOf("dsk"), "c64" to setOf("d64", "g64", "d71", "d81", "x64", "nib"), "msx" to setOf("dsk"),
    "amiga" to setOf("adf", "adz", "dms", "ipf", "fdi"), "x68k" to setOf("dim", "xdf", "2hd", "hdm", "88d", "d88", "dup", "img"))

/** Los juegos de Amiga que piden el modelo grande. */
private val AGA = Regex("""(?<![A-Za-z])AGA(?![A-Za-z])""")
private val DIGITS = Regex("""\d+""")
private val CHIP = Regex("""chip(\d+)"""); private val LAST = Regex("""(\d+)$""")
/**
 * Un cartucho repartido en trozos, uno por cada chip que llevaba dentro: «rockbolt.1» y «rockbolt.2».
 * Devuelve los nombres en el orden en que van, o nada si no son trozos de un mismo juego.
 */
internal fun chips(files: List<String>): List<String> {
    val l = files.map { f -> val n = baseName(f).lowercase(); f to (CHIP.find(n) ?: LAST.find(n) ?: LAST.find(n.substringBeforeLast('.')))?.groupValues?.get(1)?.toIntOrNull() }
    if (l.size < 2 || l.any { it.second == null } || l.map { it.second }.toSet().size < l.size) return emptyList()
    return l.sortedBy { it.second }.map { it.first }
}

/** WonderSwan: el juego se jugaba con la consola de pie. Lo dice él mismo, casi al final. */
internal fun standing(rom: ByteArray) = rom.size >= 65536 && rom[rom.size - 4].toInt() and 1 == 1

/** Satellaview: lo que se bajaba por satélite lleva su propia cabecera. Es lo mismo que mira Snes9x para saber si le hace falta la BIOS de aquel aparato. */
internal fun satellite(rom: ByteArray) = rom.size <= 1 shl 20 && intArrayOf(0x7fc0, 0xffc0).any { at ->
    fun b(i: Int) = rom[at + i].toInt() and 255
    rom.size >= at + 32 && b(26).let { it == 0x33 || it == 0xFF } && b(21).let { it == 0 || it and 131 == 128 } && b(24) in setOf(32, 33, 48, 49) &&
        b(22).let { m -> m == 0xFF && b(23) == 0xFF || m and 15 == 0 && m <= 0xC0 && (m > 0 || b(23) > 0) }
}
/** Lo mismo, con el archivo tal como viene: suelto o en un .zip. */
internal fun satellite(file: String, i: InputStream): Boolean {
    if (!file.endsWith(".zip", true)) return satellite(i.readBytes())
    return ZipInputStream(i.buffered()).use { z -> generateSequence { z.nextEntry }.firstOrNull { !it.isDirectory && it.name.substringAfterLast('.').lowercase() in setOf("bs", "sfc", "smc") }?.let { satellite(z.readBytes()) } ?: false }
}
/** Cómo se llama la BIOS de Satellaview entre los juegos de Super Nintendo: «BS-X BIOS (J) [!].zip». */
internal fun satelliteBios(file: String) = plain(file).filter(Char::isLetterOrDigit).let { "BSX" in it && "BIOS" in it }
/** De las que haya, primero la que no limita cuántas veces se abre cada juego, y luego la original. */
internal fun bestSatelliteBios(files: Collection<String>) = files.filter(::satelliteBios).minByOrNull { f -> if ("ANTIDRM" in plain(f)) 0 else if ("[!]" in f) 1 else if ("[f" in f || "[b" in f) 3 else 2 }

/** Con qué terminación hay que darle el juego al núcleo, si no le vale la que trae. [label] es su nombre con sus señas. */
internal fun extensionFor(console: String, file: String, label: String): String? = when {
    // Genesis Plus GX sabe de qué consola es por la terminación, y con .bin lo toma por uno de Mega Drive.
    console == "sg" && !file.endsWith(".sg", true) -> "sg"
    // Los de SuperGrafx suelen venir como .pce, y así solo reconoce los cinco oficiales.
    console == "pce" && "(SGX)" in label && !file.endsWith(".sgx", true) -> "sgx"
    else -> null
}

/** Archivos que hacen falta además de [game]: las BIOS y el juego original, cuyo nombre suele ser el principio del de la versión. */
internal fun arcadeExtras(game: String, all: Collection<String>): List<String> {
    fun name(f: String) = f.lowercase().substringBeforeLast('.')
    val g = name(game)
    return all.filter { n -> val b = name(n); (n.endsWith(".zip", true) || n.endsWith(".7z", true)) && b != g && (b in BOARDS || b.length >= 3 && g.startsWith(b)) }
}

/** Dónde espera cada núcleo un archivo de la carpeta BIOS, o null si a esa consola no le hace falta. */
internal fun biosFor(console: String, file: String): String? {
    val n = file.lowercase()
    return when (console) {
        "nes" -> n.takeIf { it == "disksys.rom" }
        "gb", "gbc" -> n.takeIf { it == "gb_bios.bin" || it == "gbc_bios.bin" }
        "gba" -> n.takeIf { it == "gba_bios.bin" }
        // Este núcleo distingue las mayúsculas.
        "md" -> "bios_MD.bin".takeIf { it.equals(n, true) }
        "sms" -> listOf("bios_E.sms", "bios_U.sms", "bios_J.sms").find { it.equals(n, true) }
        "gg" -> n.takeIf { it == "bios.gg" }
        "ps1" -> n.takeIf { it.endsWith(".bin") && it.startsWith("scph") || it == "psxonpsp660.bin" }
        "nds" -> n.takeIf { it == "bios7.bin" || it == "bios9.bin" || it == "firmware.bin" }
        "dc" -> n.takeIf { it == "dc_boot.bin" || it == "dc_flash.bin" }?.let { "dc/$it" }
        // Las de PS2 no tienen un nombre fijo: "SCPH-70004_BIOS_V12_EUR_200.BIN", "ps2-0200e-20040614.bin"… Las de PS1 llevan menos cifras.
        "ps2" -> n.takeIf { it.substringAfterLast('.') in setOf("bin", "rom", "mec", "nvm", "rom1", "rom2", "erom") && (it.startsWith("ps2") || Regex("^scph[-_ ]?\\d{5}").containsMatchIn(it)) }?.let { "pcsx2/bios/$it" }
        "arcade" -> n.takeIf { it.removeSuffix(".zip") in BOARDS }?.let { "fbneo/$it" }
        "naomi" -> n.takeIf { it.removeSuffix(".zip") in SEGA_BOARDS && it.endsWith(".zip") }?.let { "dc/$it" }
        "lynx" -> n.takeIf { it == "lynxboot.img" }
        "snes" -> "BS-X.bin".takeIf { it.equals(n, true) }
        "sat" -> n.takeIf { it == "saturn_bios.bin" || it == "sega_101.bin" || it == "mpr-17933.bin" }
        "mcd" -> listOf("bios_CD_E.bin", "bios_CD_U.bin", "bios_CD_J.bin").find { it.equals(n, true) }
        "pcecd" -> n.takeIf { it == "syscard3.pce" }
        "ngcd" -> n.takeIf { it in NEO_CD || it.startsWith("neocd") && it.endsWith(".rom") }?.let { "neocd/$it" }
        "a52" -> n.takeIf { it == "5200.rom" }
        // La de ColecoVision tiene varios nombres, según de dónde salga.
        "cv" -> "colecovision.rom".takeIf { n == it || n == "coleco.rom" || n == "os7.u2" }
        "intv" -> n.takeIf { it == "exec.bin" || it == "grom.bin" }
        "o2" -> n.takeIf { it in O2_BIOS }
        "chf" -> n.takeIf { it == "sl31253.bin" || it == "sl90025.bin" || it == "sl31254.bin" }
        "mini" -> n.takeIf { it == "bios.min" }
        "x68k" -> n.takeIf { it == "iplrom.dat" || it == "cgrom.dat" }?.let { "keropi/$it" }
        // PUAE distingue las mayúsculas.
        "amiga" -> KICKS.find { it.equals(n, true) }
        "msx" -> Msx.ROMS.find { it.equals(n, true) }?.let { "msx/$it" }
        else -> null
    }
}

class Loader(private val ctx: Context, private val console: Console, private val core: Core, private val uri: Uri, private val name: String, private val discs: List<Pair<String, Uri>> = emptyList(),
    /** El nombre con el que lo ve el núcleo. Algunos guardan la partida con él, y todos los discos de un juego tienen que dar con la misma. */
    private val called: String = name, private val progress: (Float) -> Unit) {
    private val cr = ctx.contentResolver
    private val dir = File(ctx.cacheDir, "juego").apply { deleteRecursively(); mkdirs() }

    fun load(): Loaded {
        bios()
        if (console.id == "amiga") sweepDisks(File(ctx.filesDir, "saves/amiga"))
        if (console.id == "sat") runCatching { SaturnMemory.ready(File(ctx.filesDir, "saves/sat/yabasanshiro/backup.bin")) }.onFailure { android.util.Log.w("Cartucho", "memoria de Saturn", it) }
        val ext = name.substringAfterLast('.').lowercase()
        if (console.id == "arcade") {
            val near = Library.siblings(cr, uri); val f = copy(uri, name)
            arcadeExtras(name, near.keys).forEach { copy(near.getValue(it), it) }
            return Loaded(f.path)
        }
        if (console.id == "naomi") return board()
        KITS[console.id]?.let(::kit)
        if (lacksBios(PlayActivity.system(ctx), console.id))
            throw NoBios("${console.name} necesita la BIOS de tu consola: ${BIOS.getValue(console.id).file}. Se coloca sola en su sitio, y solo hay que hacerlo una vez.")
        if (console.id == "amiga" && ext == "zip" && discs.size < 2) installed()?.let { return ready(it) }
        if (console.id in SWAPS) images()?.let { return it }
        if (ext == "zip") return ready(unzip())
        if (ext == "7z") return ready(un7z())
        if (console.id == "3ds" && open(uri).use { sealed(it.head()) })
            throw Problem("Este juego está cifrado: conserva la protección original de Nintendo, y ${console.emulator} solo abre los que no la llevan. No tiene que ver con que viniera comprimido.")
        if (!core.stream && !core.link) return ready(copy(uri, name))
        // Los discos no se copian: pueden ocupar más de 1 GB.
        val out = LinkedHashMap<String, () -> ParcelFileDescriptor?>()
        fun add(n: String, u: Uri, near: Library.Near, at: List<String> = near.start) {
            if (n in out) return
            out[n] = { cr.openFileDescriptor(u, "r") }
            // Algunos juegos protegidos llevan al lado un .sbi con el mismo nombre.
            near.find(at, n.substringBeforeLast('.') + ".sbi")?.let { (s, _) -> out[n.substringBeforeLast('.') + ".sbi"] = { cr.openFileDescriptor(s, "r") } }
            if (n.substringAfterLast('.').lowercase() !in SHEETS) return
            val text = open(u).bufferedReader().use { it.readText() }; val l = sheetFiles(n, text)
            for (x in l) near.find(at, x)?.let { (f, dir) -> add(baseName(x), f, near, dir) } ?: throw Problem("Falta el archivo «${baseName(x)}», que hace falta para «$n».")
            // El núcleo los ve todos juntos, así que el índice no puede nombrar otras carpetas.
            if (l.any { it != baseName(it) }) { val t = File(dir, n).apply { writeText(flatten(text, l)) }; out[n] = { ParcelFileDescriptor.open(t, ParcelFileDescriptor.MODE_READ_ONLY) } }
        }
        val whole = if (discs.size > 1) name.substringBeforeLast('.') + ".m3u" else name
        if (discs.size > 1) File(dir, whole).let { t -> t.writeText(discs.joinToString("\n") { it.first }); out[whole] = { ParcelFileDescriptor.open(t, ParcelFileDescriptor.MODE_READ_ONLY) } }
        for ((n, u) in if (discs.size > 1) discs else listOf(name to uri)) add(n, u, Library.Near(cr, u))
        if (called != name && discs.size < 2) { val same = called.substringBeforeLast('.') + "." + ext; out[same] = out.remove(whole)!!; return link(out, same) }
        if (core.link) return link(out, whole)
        return Loaded(files = out.map { (n, f) -> VirtualFile("/juego/$n", f() ?: throw Problem("No se puede abrir «$n»")) })
    }

    /** Un juego de cartucho ya copiado: se le pone la terminación que entiende el núcleo y se mira si pide algo especial. */
    private fun ready(f: File): Loaded {
        val x = extensionFor(console.id, f.name, labelOf(f.name, console.id) + labelOf(name, console.id))
        // PUAE guarda lo que se graba en el disquete con el nombre del archivo: dentro de los .zip, muchos se llaman igual.
        val g = if (console.id == "amiga" && f.extension.lowercase().let { it != "m3u" && it != "slave" }) File(dir, called.substringBeforeLast('.') + "." + f.extension).also { if (f != it && !f.renameTo(it)) throw Problem("No se puede preparar el juego") } else if (x == null) f else File(dir, f.name.substringBeforeLast('.') + ".$x").also { if (!f.renameTo(it)) throw Problem("No se puede preparar el juego") }
        if (console.id == "snes" && g.length() <= 1 shl 20 && satellite(g.readBytes())) { town(); return Loaded(g.path, common = "Satellaview.comun") }
        if (console.id == "msx") return Msx.load(g, name, PlayActivity.system(ctx))
        // Sin la BIOS, el emulador pone una libre: con ella van algunos juegos de disquete, y ninguno de los de disco duro.
        val aga = AGA.containsMatchIn(name); val kick = console.id != "amiga" || biosFiles(PlayActivity.system(ctx), "amiga").any { it.name.endsWith(if (aga || g.extension.lowercase() in HARD) ".A1200" else ".A500") }
        if (!kick && g.extension.lowercase() in HARD) throw NoBios("Los juegos de disco duro y de CD32 de Amiga necesitan la BIOS del ordenador: el archivo «kick40068.A1200». Se coloca sola en su sitio, y solo hay que hacerlo una vez.")
        return Loaded(g.path, warn = if (kick) "" else "Sin la BIOS del Amiga este juego puede no arrancar. Se pone en Consolas, en los ajustes del emulador", options = when (console.id) {
            "ws" -> if (standing(g.readBytes())) mapOf("wswan_rotate_display" to "portrait") else emptyMap()
            // Los cartuchos son de los últimos modelos: la consola GX4000 y los ordenadores que salieron con ella.
            "cpc" -> if (g.name.endsWith(".cpr", true)) mapOf("cap32_model" to "6128+") else emptyMap()
            // El emulador pide una en concreto: se le dice cuál hay.
            "o2" -> O2_BIOS.firstOrNull { File(PlayActivity.system(ctx), it).exists() }?.let { mapOf("o2em_bios" to it) }.orEmpty()
            "amiga" -> if (aga) mapOf("puae_model" to "A1200") else emptyMap()
            else -> emptyMap()
        }, typing = if (console.id == "zx81" && g.name.endsWith(".p", true) && unstarted(g.readBytes())) RUN else emptyList())
    }

    /** Si la BIOS está junto a los juegos, como en las colecciones de nombres cortos, se coloca sola. */
    private fun kit(name: String) {
        if (biosFiles(PlayActivity.system(ctx), console.id).isNotEmpty()) return
        val u = Library.siblings(cr, uri).entries.find { it.key.equals(name, true) }?.value ?: return
        runCatching { kotlinx.coroutines.runBlocking { installBios(ctx, console, listOf(u)) } }.onFailure { android.util.Log.w("Cartucho", name, it) }
    }

    /** Los juegos de Satellaview se abren desde el programa de aquel aparato. Si está entre los juegos, se coloca solo. */
    private fun town() {
        val sys = PlayActivity.system(ctx); if (biosFiles(sys, console.id).isNotEmpty()) return
        val near = Library.siblings(cr, uri)
        bestSatelliteBios(near.keys)?.let { n -> runCatching { kotlinx.coroutines.runBlocking { installBios(ctx, console, listOf(near.getValue(n))) } }.onFailure { android.util.Log.w("Cartucho", "BS-X", it) } }
        if (biosFiles(sys, console.id).isEmpty()) throw NoBios("Es un juego de Satellaview, y para abrirlo hace falta la BIOS de aquel aparato: el archivo «BS-X.bin». Elígelo y se coloca solo en su sitio. Solo hay que hacerlo una vez.")
    }

    /** NAOMI y Atomiswave: el .zip es el propio juego y el núcleo lo lee donde está. A su lado puede hacer falta el original del que sale, o su disco. */
    private fun board(): Loaded {
        val near = Library.Near(cr, uri); val out = LinkedHashMap<String, () -> ParcelFileDescriptor?>(); val g = name.substringBeforeLast('.')
        fun add(n: String, u: Uri) { out[n] = { cr.openFileDescriptor(u, "r") } }
        add(name, uri)
        Arcade.parent(name)?.let { p -> near.find(near.start, "$p.zip")?.let { add("$p.zip", it.first) } }
        Arcade.disc(name)?.let { d -> add("$g/$d.chd", (near.find(near.start, "$g/$d.chd") ?: throw Problem("Este juego iba en un disco, y el .zip solo lleva su llave. Falta el disco: el archivo «$d.chd», que va en la misma carpeta.")).first) }
        // Flycast busca la BIOS por su nombre, primero en su carpeta y luego junto al juego. Muchos .zip ya la llevan dentro, pero ahí no la mira: se le da el propio juego con ese nombre.
        for (b in SEGA_BOARDS) add("$b.zip", near.find(near.start, "$b.zip")?.first ?: uri)
        return link(out, name)
    }

    /** Por cada archivo del juego deja uno hueco con el mismo nombre y tamaño, que no ocupa nada: al abrirlo, [Puente] pone el de verdad. */
    private fun link(all: Map<String, () -> ParcelFileDescriptor?>, name: String): Loaded {
        val links = LinkedHashMap<String, () -> ParcelFileDescriptor?>()
        for ((n, f) in all) {
            val t = File(dir, n); if (t.exists()) continue
            val bytes = (f() ?: throw Problem("No se puede abrir «$n»")).use(ParcelFileDescriptor::getStatSize)
            if (bytes < 0) throw Problem("El juego está en un sitio que no se puede leer directamente. Cópialo a la memoria de la consola o a la tarjeta")
            t.parentFile!!.mkdirs(); java.io.RandomAccessFile(t, "rw").use { it.setLength(bytes) }; t.setReadOnly(); links[t.path] = f
        }
        return Loaded(File(dir, name).path, links = links)
    }

    private fun open(u: Uri) = cr.openInputStream(u) ?: throw Problem("No se puede abrir el juego")
    private fun size(u: Uri) = runCatching { cr.openFileDescriptor(u, "r")!!.use(ParcelFileDescriptor::getStatSize) }.getOrDefault(-1L)

    private fun write(i: InputStream, f: File, total: Long): File {
        if (total > dir.usableSpace) throw Problem("No queda espacio en la consola para preparar este juego")
        f.outputStream().use { o ->
            val b = ByteArray(1 shl 17); var done = 0L
            while (true) { val n = i.read(b); if (n < 0) break; o.write(b, 0, n); done += n; if (total > 0) progress((done.toFloat() / total).coerceAtMost(1f)) }
        }
        return f
    }

    private fun copy(u: Uri, n: String) = open(u).use { write(it, File(dir, n), size(u)) }

    private fun fits(n: String) = n.substringAfterLast('.', "").lowercase().let { x -> x != "zip" && x != "7z" && (x in console.own || x in console.shared) }
    private fun none(): Nothing = throw Problem("Dentro de este archivo comprimido no hay ningún juego de ${console.name}.")

    private fun unzip(): File = ZipInputStream(open(uri).buffered()).use { z ->
        if (console.id == "cv") return whole(generateSequence { z.nextEntry }.filter { !it.isDirectory }.associate { it.name to z.readBytes() })
        var e = z.nextEntry; while (e != null && (e.isDirectory || !fits(e.name))) e = z.nextEntry
        if (e == null) none() else write(z, File(dir, e.name.substringAfterLast('/')), e.size)
    }

    /** Amiga: un juego de WHDLoad que viene como carpeta dentro de un .zip. Se saca entera y se devuelve el archivo con el que arranca. Nada, si no es uno de estos. */
    private fun installed(): File? {
        // Los nombres no siempre van en UTF-8. Leídos letra a letra, ninguno falla.
        fun <T> each(use: (ZipInputStream, Sequence<java.util.zip.ZipEntry>) -> T) = ZipInputStream(open(uri).buffered(), Charsets.ISO_8859_1).use { z -> use(z, generateSequence { z.nextEntry }.filter { !it.isDirectory }) }
        val s = slaveOf(each { _, l -> l.map { it.name.replace('\\', '/') }.toList() }, called.substringBeforeLast('.')) ?: return null
        // El nombre del archivo queda en la ruta: por él sabe el emulador si es de un modelo concreto, «AGA» o «CD32».
        val home = File(dir, called.substringBeforeLast('.')); val total = size(uri)
        each { z, l -> l.forEach { e -> val p = e.name.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }; if (p.isNotEmpty() && ".." !in p) write(z, File(home, p.joinToString("/")).apply { parentFile!!.mkdirs() }, if (e.size < 0) total else e.size) } }
        return File(home, s)
    }

    /** Los ordenadores: todos los discos del juego, también los que vengan juntos en un .zip o los que diga una lista, y otra lista con ellos para poder cambiarlos. Nada, si solo hay uno. */
    private fun images(): Loaded? {
        val kinds = SWAPS.getValue(console.id); val out = ArrayList<String>()
        fun keep(n: String, i: InputStream, total: Long) { val x = n.substringAfterLast('.').lowercase(); if (x in kinds) { val f = (if (console.id == "amiga") called.substringBeforeLast('.') + " " else "") + "${out.size + 1}.$x"; write(i, File(dir, f), total); out += f } }
        val near by lazy { Library.Near(cr, uri) }
        val all = if (!name.endsWith(".m3u", true)) discs else sheetFiles(name, open(uri).bufferedReader().use { it.readText() }).map { x -> baseName(x) to (near.find(near.start, x)?.first ?: throw Problem("Falta el archivo «${baseName(x)}», que hace falta para «$name».")) }
        for ((n, u) in all.ifEmpty { listOf(name to uri) }) {
            if (!n.endsWith(".zip", true)) { if (all.isEmpty()) return null; open(u).use { keep(n, it, size(u)) }; continue }
            // Dentro del .zip pueden venir en cualquier orden.
            val had = out.size; val names = ArrayList<String>()
            ZipInputStream(open(u).buffered()).use { z -> generateSequence { z.nextEntry }.filter { !it.isDirectory }.forEach { e -> val n0 = out.size; keep(e.name, z, e.size); if (out.size > n0) names += e.name.lowercase().replace(DIGITS) { it.value.padStart(4, '0') } } }
            val l = out.drop(had); for ((i, k) in l.indices.sortedWith(compareBy { names[it] }).withIndex()) out[had + i] = l[k]
        }
        if (all !== discs && out.size == 1) return ready(File(dir, out[0]))
        if (out.size < 2) { out.forEach { File(dir, it).delete() }; return null }
        return ready(File(dir, name.substringBeforeLast('.') + ".m3u").apply { writeText(out.joinToString("\n")) })
    }

    /** ColecoVision: el juego puede venir en trozos, y el emulador lo quiere entero. Ocupan muy poco: se juntan en la memoria. */
    private fun whole(all: Map<String, ByteArray>): File {
        val l = chips(all.keys.toList()).ifEmpty { listOf(all.keys.firstOrNull(::fits) ?: none()) }
        return File(dir, if (l.size > 1) name.substringBeforeLast('.') + ".rom" else baseName(l[0])).apply { outputStream().use { o -> l.forEach { o.write(all.getValue(it)) } } }
    }

    private fun un7z(): File = (cr.openFileDescriptor(uri, "r") ?: throw Problem("No se puede abrir el juego")).use { fd ->
        SevenZFile.builder().setSeekableByteChannel(FileInputStream(fd.fileDescriptor).channel).get().use { z ->
            val e = z.entries.firstOrNull { !it.isDirectory && fits(it.name) } ?: none()
            z.getInputStream(e).use { write(it, File(dir, e.name.substringAfterLast('/')), e.size) }
        }
    }

    /** Si en la carpeta de juegos hay una llamada BIOS, sus archivos se ponen donde los buscan los núcleos. */
    private fun bios() = runCatching {
        val sys = PlayActivity.system(ctx)
        // NeoCD guarda aquí una tarjeta de memoria para todos, y un juego nuevo empezaría con la de otro. La de cada uno ya la guarda la app.
        if (console.id == "ngcd") File(sys, "neocd/neocd.srm").delete()
        for ((n, u, bytes) in Library.bios(cr, uri) { biosFor(console.id, it) != null }) {
            val to = File(sys, biosFor(console.id, n)!!)
            if (to.length() != bytes && weighs(biosFor(console.id, n)!!, bytes)) { to.parentFile!!.mkdirs(); open(u).use { i -> to.outputStream().use { i.copyTo(it) } } }
        }
    }.onFailure { android.util.Log.w("Cartucho", "BIOS", it) }
}
