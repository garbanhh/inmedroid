package app.cartucho

import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.CRC32
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Carpeta de la copia de seguridad, dentro de la de juegos. [Library.scan] no entra en ella. */
internal const val BACKUPS = "Copias de Inmedroid"
/** Lo primero que va en la copia: qué es y qué lleva. */
private const val INDEX = "copia.txt"
private const val FORMAT = 1

/** Un archivo de la copia: dónde va dentro de la app, cuándo se cambió, cuánto ocupa y su suma, para saber si es el mismo. */
internal class Item(val path: String, val at: Long, val size: Long, val crc: Long)

/** Lo que una copia dice de sí misma. [diary] es lo que no son archivos: ver [Diary]. */
internal class Head(val at: Long, val device: String, val version: String, val items: List<Item>, val diary: List<String>) {
    /** De cuántos juegos lleva partida. Las que van en una tarjeta de memoria cuentan como una. */
    val saves get() = items.mapNotNullTo(HashSet()) { groupOf(it.path) }.size

    fun write(): String = buildString {
        append("Copia de seguridad de Inmedroid\t$FORMAT\t$at\t$version\t$device\n")
        for (i in items) append("archivo\t${i.at}\t${i.size}\t${i.crc}\t${i.path}\n")
        for (d in diary) append(d).append('\n')
    }
    companion object {
        fun read(t: String): Head {
            val l = t.lines(); val h = l[0].split('\t'); if (h.size < 5 || !h[0].startsWith("Copia de seguridad de Inmedroid")) throw Problem("Ese archivo no es una copia de Inmedroid")
            if (h[1].toInt() > FORMAT) throw Problem("Esa copia es de una versión más nueva de Inmedroid. Actualiza y prueba otra vez")
            val items = ArrayList<Item>(); val diary = ArrayList<String>()
            for (x in l.drop(1)) if (x.startsWith("archivo\t")) x.split('\t', limit = 5).let { items += Item(it[4], it[1].toLong(), it[2].toLong(), it[3].toLong()) } else if (x.isNotEmpty()) diary += x
            return Head(h[2].toLong(), h[4], h[3], items, diary)
        }
    }
}

/** Lo que los emuladores vuelven a hacer solos: no hay que llevárselo. */
private val AGAIN = setOf("cache", "caches", "shaders", "shader_cache", "logs", "log", "dump", "screenshots", "textures", "resourcepacks", "flash0", "ipl")
/** Partidas que algunos emuladores dejan entre los archivos del sistema: la memoria de Dreamcast y las tarjetas de PlayStation 2. */
private val CARD = Regex("""dc/(vmu_save_.*|.*nvmem.*)|(.*/)?memcards/.+|.*\.(ps2|mcd|mcr|srm|sav|eep)""", RegexOption.IGNORE_CASE)

/** Todas las partidas que hay en la app, con el sitio de cada una dentro de ella. */
internal fun savesIn(files: File): List<Pair<String, File>> {
    fun all(d: String, skip: (List<String>) -> Boolean) = File(files, d).let { root -> root.walk().onEnter { it == root || it.name.lowercase() !in AGAIN }.filter { it.isFile }.map { it.relativeTo(root).invariantSeparatorsPath to it }.filter { (p, _) -> !skip(p.split('/')) }.map { (p, f) -> "$d/$p" to f }.toList() }
    // Los vacíos solo son marcas de Android.
    return (all("saves") { p -> p.last().let { it.endsWith(".tmp") || it.endsWith(".probando") } } + all("system") { p -> !CARD.matches(p.joinToString("/")) }).filter { it.second.length() > 0 }
}
private fun settingsIn(files: File) = File(files, "ajustes").let { r -> r.walk().filter { it.isFile && it.name.endsWith(".txt") }.map { "ajustes/" + it.relativeTo(r).invariantSeparatorsPath to it }.toList() }

private val SLOT = Regex("""(.+?)(\.auto|\.\d|\.srm)?(\.png)?""")
/** De qué partida es parte un archivo: las de un mismo juego (la automática, sus huecos, su memoria) van juntas. Null si no es de una partida. */
internal fun groupOf(path: String): String? {
    val p = path.split('/'); if (p[0] == "ajustes" || p.size < 3) return null
    return if (p[0] == "saves" && p.size == 3) "saves/${p[1]}/" + SLOT.matchEntire(p[2])!!.groupValues[1] else p.dropLast(1).joinToString("/")
}

/** Una copia no puede escribir en cualquier sitio de la app: solo donde van las partidas y los ajustes. */
internal fun allowed(path: String): Boolean {
    val p = path.split('/'); if (p.size < 2 || p.any { it.isEmpty() || it == "." || it == ".." } || '\\' in path || '\u0000' in path) return false
    return when (p[0]) { "saves" -> p.size > 2; "ajustes" -> p.last().endsWith(".txt"); "system" -> CARD.matches(path.removePrefix("system/")); else -> false }
}

private fun crcOf(f: File) = CRC32().also { c -> f.inputStream().use { i -> val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; c.update(b, 0, n) } } }.value

/** Lo que iría ahora en una copia. */
internal fun itemsIn(files: File): List<Pair<Item, File>> = (settingsIn(files) + savesIn(files)).filter { '\t' !in it.first && '\n' !in it.first }.map { (p, f) -> Item(p, f.lastModified(), f.length(), crcOf(f)) to f }

/** Escribe la copia. [tell] recibe los bytes que van. No la cierra, para que se pueda obligar a la tarjeta a guardarla. */
internal fun pack(o: OutputStream, head: Head, files: List<File>, tell: (Long) -> Unit = {}) {
    val z = ZipOutputStream(o, Charsets.UTF_8).apply { setLevel(Deflater.BEST_SPEED) }; var done = 0L
    z.putNextEntry(ZipEntry(INDEX)); z.write(head.write().toByteArray()); z.closeEntry()
    head.items.forEachIndexed { i, x ->
        z.putNextEntry(ZipEntry(x.path).apply { time = x.at })
        files[i].inputStream().use { s -> val b = ByteArray(1 shl 16); while (true) { val n = s.read(b); if (n < 0) break; z.write(b, 0, n); done += n; tell(done) } }
        z.closeEntry()
    }
    z.finish(); z.flush()
}

/** Lee solo lo que la copia dice de sí misma, que va lo primero. */
internal fun headOf(i: InputStream): Head = try {
    ZipInputStream(i, Charsets.UTF_8).let { z -> if (z.nextEntry?.name != INDEX) throw Problem("Ese archivo no es una copia de Inmedroid"); Head.read(z.readBytes().decodeToString()) }
} catch (e: IllegalArgumentException) { throw Problem("La copia está dañada") } catch (e: IndexOutOfBoundsException) { throw Problem("La copia está dañada") }

/** Recorre la copia entera. Falla si le falta algo, si algo no es como se guardó o si quiere escribir donde no debe. [each] recibe cada archivo mientras se lee. */
private fun walk(i: InputStream, tell: (Long) -> Unit, each: (Item) -> OutputStream?): Head {
    try {
        val z = ZipInputStream(i.buffered(1 shl 16), Charsets.UTF_8)
        if (z.nextEntry?.name != INDEX) throw Problem("Ese archivo no es una copia de Inmedroid")
        val head = Head.read(z.readBytes().decodeToString()); val left = head.items.associateByTo(HashMap()) { it.path }; var done = 0L; val b = ByteArray(1 shl 16)
        while (true) {
            val e = z.nextEntry ?: break; val x = left.remove(e.name) ?: throw Problem("La copia está dañada"); if (!allowed(x.path)) throw Problem("La copia está dañada")
            val o = each(x); val c = CRC32(); var n = 0L
            try { while (true) { val k = z.read(b); if (k < 0) break; c.update(b, 0, k); n += k; if (n > x.size) break; o?.write(b, 0, k); done += k; tell(done) } } finally { o?.close() }
            if (n != x.size || c.value != x.crc) throw Problem("La copia está dañada")
        }
        if (left.isNotEmpty()) throw Problem("La copia está dañada"); return head
    } catch (e: java.util.zip.ZipException) { throw Problem("La copia está dañada") } catch (e: java.io.EOFException) { throw Problem("La copia está dañada") } catch (e: IllegalArgumentException) { throw Problem("La copia está dañada") } catch (e: IndexOutOfBoundsException) { throw Problem("La copia está dañada") }
}
internal fun verify(i: InputStream, tell: (Long) -> Unit = {}): Head = walk(i, tell) { null }

/** Qué cambiaría al recuperar una copia: los archivos que hay que poner y, de ellos, los de partidas que en la consola son más nuevas. */
internal class Plan(val put: List<Item>, val newer: Set<String>)
internal fun compare(head: Head, files: File): Plan {
    val put = head.items.filter { x -> File(files, x.path).let { !it.isFile || it.length() != x.size || crcOf(it) != x.crc } }
    // Las horas se guardan con distinta precisión en cada sitio: dos segundos no son una partida más nueva.
    return Plan(put, put.filter { x -> File(files, x.path).let { it.isFile && it.lastModified() > x.at + 2000 } }.mapNotNullTo(LinkedHashSet()) { groupOf(it.path) })
}

/** Pone en la app lo de [what], leyéndolo de la copia. Cada archivo se cambia de golpe, cuando el nuevo ya está entero. [strange]: la copia es de otra consola. */
internal fun unpack(i: InputStream, files: File, what: Set<String>, strange: Boolean, tell: (Long) -> Unit = {}) {
    var last: Pair<File, Item>? = null
    fun settle() { val (t, x) = last ?: return; last = null; val f = File(files, x.path); if (!t.renameTo(f)) { t.delete(); throw IOException("no se puede poner ${x.path}") }; f.setLastModified(x.at) }
    try {
        walk(i, tell) { x ->
            settle(); if (x.path !in what) return@walk null
            val f = File(files, x.path); f.parentFile!!.mkdirs()
            // Lo que iba bien en otra consola puede no ir en esta: con la copia de antes, si el juego se cierra, vuelve lo que había.
            if (strange && x.path.startsWith("ajustes/")) File(f.path + ".antes").let { b -> if (!b.exists()) if (f.exists()) f.copyTo(b) else b.createNewFile() }
            val t = File(f.path + ".tmp"); last = t to x; val o = FileOutputStream(t)
            object : DataOutputStream(o) { override fun close() { flush(); runCatching { o.fd.sync() }.onFailure { o.close(); throw it }; o.close() } }
        }
        settle()
    } finally { last?.first?.delete() }
}

/** Lo que se apunta de los juegos y del menú. Los juegos van como [Ref], para reconocerlos en otra consola; de la nube no sale nada más que su nombre. */
internal class Diary(val options: Map<String, Int>, val favs: List<Ref>, val played: Map<Ref, Played>, val picks: List<Ref>, val apart: Map<Ref, String>,
    val days: Map<Long, Int>, val hidden: Set<String>, val lists: Map<String, List<Ref>>, val games: Map<String, Any>) {
    fun lines(): List<String> = buildList {
        fun put(vararg x: Any) { val l = x.map { it.toString() }; if (l.none { s -> '\t' in s || '\n' in s }) add(l.joinToString("\t")) }
        fun ref(r: Ref) = arrayOf<Any>(r.console, r.name, r.path)
        options.forEach { (k, v) -> put("opcion", k, v) }; favs.forEach { put("favorito", *ref(it)) }; played.forEach { (r, p) -> put("jugado", p.times, p.last, *ref(r)) }; picks.forEach { put("elegido", *ref(it)) }
        apart.forEach { (r, n) -> put("aparte", n, *ref(r)) }; days.forEach { (d, n) -> put("dia", d, n) }; hidden.forEach { put("oculta", it) }
        lists.forEach { (n, l) -> put("lista", n); l.forEach { put("en", n, *ref(it)) } }
        games.forEach { (k, v) -> put("partida", when (v) { is Boolean -> "si"; is Int -> "numero"; is String -> "texto"; else -> return@forEach }, k, v) }
    }
    companion object {
        /** Lo que no se entienda se deja pasar: una copia de una versión posterior puede traer cosas nuevas. */
        fun read(l: List<String>): Diary {
            val options = LinkedHashMap<String, Int>(); val favs = ArrayList<Ref>(); val played = LinkedHashMap<Ref, Played>(); val picks = ArrayList<Ref>(); val apart = LinkedHashMap<Ref, String>()
            val days = LinkedHashMap<Long, Int>(); val hidden = LinkedHashSet<String>(); val lists = LinkedHashMap<String, MutableList<Ref>>(); val games = LinkedHashMap<String, Any>()
            for (s in l) runCatching {
                val x = s.split('\t'); fun ref(i: Int) = Ref(x[i], x[i + 2], x[i + 1])
                when (x[0]) {
                    "opcion" -> options[x[1]] = x[2].toInt(); "favorito" -> favs += ref(1); "jugado" -> played[ref(3)] = Played(x[1].toInt(), x[2].toLong()); "elegido" -> picks += ref(1); "aparte" -> apart[ref(2)] = x[1]
                    "dia" -> days[x[1].toLong()] = x[2].toInt(); "oculta" -> hidden += x[1]; "lista" -> { lists.getOrPut(x[1]) { ArrayList() } }; "en" -> lists.getOrPut(x[1]) { ArrayList() } += ref(2)
                    "partida" -> games[x[2]] = when (x[1]) { "si" -> x[3].toBooleanStrict(); "numero" -> x[3].toInt(); else -> x[3] }
                }
            }
            return Diary(options, favs, played, picks, apart, days, hidden, lists, games)
        }
    }
}
