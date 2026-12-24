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
class Loaded(val path: String? = null, val files: List<VirtualFile> = emptyList(), val links: Map<String, () -> ParcelFileDescriptor?> = emptyMap())

/** Archivos que nombra un índice de disco (.cue, .gdi o .m3u). */
internal fun sheetFiles(name: String, text: String): List<String> = when (name.substringAfterLast('.').lowercase()) {
    "cue" -> Regex("^\\s*FILE\\s+(?:\"([^\"]+)\"|(\\S+))", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)).findAll(text).map { it.groupValues[1] + it.groupValues[2] }.toList()
    "gdi" -> text.lines().drop(1).mapNotNull { Regex("^\\s*\\d+\\s+\\d+\\s+\\d+\\s+\\d+\\s+(?:\"([^\"]+)\"|(\\S+))").find(it)?.let { m -> m.groupValues[1] + m.groupValues[2] } }
    "m3u" -> text.lines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
    else -> emptyList()
}.distinct()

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
        else -> null
    }
}

class Loader(private val ctx: Context, private val console: Console, private val core: Core, private val uri: Uri, private val name: String, private val discs: List<Pair<String, Uri>> = emptyList(), private val progress: (Float) -> Unit) {
    private val cr = ctx.contentResolver
    private val dir = File(ctx.cacheDir, "juego").apply { deleteRecursively(); mkdirs() }

    fun load(): Loaded {
        bios()
        val ext = name.substringAfterLast('.').lowercase()
        if (console.id == "arcade") {
            val near = Library.siblings(cr, uri); val f = copy(uri, name)
            arcadeExtras(name, near.keys).forEach { copy(near.getValue(it), it) }
            return Loaded(f.path)
        }
        if (ext == "zip") return Loaded(unzip().path)
        if (ext == "7z") return Loaded(un7z().path)
        if (BIOS[console.id]?.must == true && biosFiles(PlayActivity.system(ctx), console.id).isEmpty())
            throw NoBios("${console.name} necesita la BIOS de tu consola: un archivo que suele llamarse «scph» y cinco números. Elígelo y se coloca solo en su sitio. Solo hay que hacerlo una vez.")
        if (console.id == "3ds" && open(uri).use { sealed(it.head()) })
            throw Problem("Este juego está cifrado: conserva la protección original de Nintendo, y ${console.emulator} solo abre los que no la llevan. No tiene que ver con que viniera comprimido.")
        if (!core.stream && !core.link) return Loaded(copy(uri, name).path)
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
        if (core.link) return link(out, whole)
        return Loaded(files = out.map { (n, f) -> VirtualFile("/juego/$n", f() ?: throw Problem("No se puede abrir «$n»")) })
    }

    /** Por cada archivo del juego deja uno hueco con el mismo nombre y tamaño, que no ocupa nada: al abrirlo, [Puente] pone el de verdad. */
    private fun link(all: Map<String, () -> ParcelFileDescriptor?>, name: String): Loaded {
        val links = LinkedHashMap<String, () -> ParcelFileDescriptor?>()
        for ((n, f) in all) {
            val t = File(dir, n); if (t.exists()) continue
            val bytes = (f() ?: throw Problem("No se puede abrir «$n»")).use(ParcelFileDescriptor::getStatSize)
            if (bytes < 0) throw Problem("El juego está en un sitio que no se puede leer directamente. Cópialo a la memoria de la consola o a la tarjeta")
            java.io.RandomAccessFile(t, "rw").use { it.setLength(bytes) }; t.setReadOnly(); links[t.path] = f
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
        var e = z.nextEntry; while (e != null && (e.isDirectory || !fits(e.name))) e = z.nextEntry
        if (e == null) none() else write(z, File(dir, e.name.substringAfterLast('/')), e.size)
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
        for ((n, u, bytes) in Library.bios(cr, uri) { biosFor(console.id, it) != null }) {
            val to = File(sys, biosFor(console.id, n)!!)
            if (to.length() != bytes) { to.parentFile!!.mkdirs(); open(u).use { i -> to.outputStream().use { i.copyTo(it) } } }
        }
    }.onFailure { android.util.Log.w("Cartucho", "BIOS", it) }
}
