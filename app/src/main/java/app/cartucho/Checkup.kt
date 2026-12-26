package app.cartucho

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract as DC
import android.system.Os
import android.system.OsConstants
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Qué le pasa a un archivo de juego. */
internal enum class Fault { EMPTY, HALF, FALSE, SEALED }

private fun ByteArray.begins(vararg x: Int) = size >= x.size && x.indices.all { this[it].toInt() and 255 == x[it] }
private fun ByteArray.long(i: Int, n: Int = 8) = (0 until n).sumOf { (this[i + it].toLong() and 255) shl (8 * it) }

/**
 * Lo que se nota de un archivo sin abrirlo entero: por cómo empieza ([head]) y, en los .zip, por cómo acaba ([tail]).
 * Solo dice lo que es seguro; null no quiere decir que el juego funcione. [console]: en 3DS se mira también si está cifrado.
 */
internal fun faultOf(file: String, console: String, size: Long, head: ByteArray, tail: () -> ByteArray): Fault? {
    if (size == 0L) return Fault.EMPTY
    when (file.substringAfterLast('.').lowercase()) {
        "zip" -> {
            if (!head.begins('P'.code, 'K'.code)) return Fault.FALSE
            // Al final va el índice de lo que hay dentro. Si no está, falta un trozo.
            val t = tail(); return if ((t.size - 22 downTo 0).any { t[it].toInt() == 'P'.code && t[it + 1].toInt() == 'K'.code && t[it + 2].toInt() == 5 && t[it + 3].toInt() == 6 }) null else Fault.HALF
        }
        "7z" -> {
            if (!head.begins('7'.code, 'z'.code, 0xBC, 0xAF, 0x27, 0x1C)) return Fault.FALSE
            // Al principio dice dónde acaba.
            return if (head.size >= 32 && 32 + head.long(12) + head.long(20) > size) Fault.HALF else null
        }
        "rar" -> if (!head.begins('R'.code, 'a'.code, 'r'.code, '!'.code)) return Fault.FALSE
        "chd" -> if (!head.begins(*"MComprHD".map { it.code }.toIntArray())) return Fault.FALSE
    }
    if (console == "3ds" && sealed(head)) return Fault.SEALED
    return null
}

/** Mira un archivo por los dos extremos: ver [faultOf]. */
internal fun flaw(cr: ContentResolver, u: Uri, file: String, console: String, size: (Long) -> Unit = {}): Fault? = cr.openFileDescriptor(u, "r")!!.use { p ->
    val n = p.statSize; if (n < 0) return null; size(n)
    fun read(at: Long, k: Int): ByteArray { val b = ByteArray(k); Os.lseek(p.fileDescriptor, at, OsConstants.SEEK_SET); var i = 0; while (i < k) { val r = Os.read(p.fileDescriptor, b, i, k - i); if (r <= 0) break; i += r }; return b.copyOf(i) }
    // El índice de un .zip va casi siempre en lo último; con un comentario largo, algo antes.
    faultOf(file, console, n, read(0, if (console == "3ds") HEAD else 32)) { read((n - 1024).coerceAtLeast(0), 1024).let { t -> if (n <= 1024 || (0..t.size - 4).any { t[it].toInt() == 80 && t[it + 1].toInt() == 75 && t[it + 2].toInt() == 5 && t[it + 3].toInt() == 6 }) t else read((n - 66_000).coerceAtLeast(0), 66_000) } }
}

/**
 * Un código que sale igual para dos archivos iguales. Se lee entero hasta [WHOLE_UP_TO]; de uno más grande, trozos repartidos de punta a punta, que con varios gigas leerlo todo tarda minutos.
 * Con pocos trozos, una traducción de aficionados pasaría por el original: a veces solo cambia unas letras.
 */
internal fun imprint(size: Long, read: (Long, Int) -> ByteArray): Long {
    val c = java.util.zip.CRC32(); val step = if (size <= WHOLE_UP_TO) CHUNK.toLong() else maxOf(CHUNK.toLong(), (size - CHUNK) / PIECES)
    var at = 0L; while (at < size) { c.update(read(at, minOf(CHUNK.toLong(), size - at).toInt())); at += step }
    if (size > CHUNK) c.update(read(size - CHUNK, CHUNK)); return c.value
}
private const val CHUNK = 1 shl 16
private const val PIECES = 1500
private const val WHOLE_UP_TO = 200_000_000L

/** Los discos que faltan entre los que hay, [have], y los que se sabe que existen, [known]. Con solo el primero no se sabe cuántos son: se da por hecho que hay otro. */
internal fun gaps(have: Set<Int>, known: Set<Int>): List<Int> = if (have.isEmpty()) emptyList() else (1..maxOf(have.max(), known.maxOrNull() ?: 0, 2)).filter { it !in have }

/** Algo que se ha mirado. [level]: 2 si hay algo que no va a funcionar, 1 si conviene hacer algo y 0 si está bien. [act]: lo que hace la A para arreglarlo. */
class Finding(val id: String, val level: Int, val title: String, val text: String, val verb: String = "", val game: Game? = null, val act: () -> Unit = {})

/** Cuántos juegos con el mismo problema se dicen uno a uno. */
private const val MANY = 25
private const val LOW = 1_000_000_000L
private const val MONTH = 30 * 86_400_000L

/** «Comprobar mi consola»: lo repasa todo de una vez y dice qué falla y cómo se arregla. No cambia nada por su cuenta. */
class Checkup(private val ctx: Context, private val scope: CoroutineScope, private val app: App) {
    private val cr = ctx.contentResolver
    /** Lo que se ha encontrado, primero lo más grave; null si aún no se ha mirado nunca. */
    var list by mutableStateOf<List<Finding>?>(null); private set
    /** Cuánto va, de 0 a 1; null si no se está mirando. */
    var progress by mutableFloatStateOf(-1f); private set
    private var job: Job? = null
    /** Lo que ocupa cada archivo de los que se han mirado, por su dirección. */
    private val sizes = HashMap<String, Long>()

    fun rows(): List<List<String>> = listOf(listOf("ck:again")) + list.orEmpty().map { listOf("ck:" + it.id) }
    fun at(id: String) = if (id.startsWith("ck:")) list.orEmpty().firstOrNull { it.id == id.drop(3) } else null
    fun activate(id: String) { if (id == "again") run() else at("ck:$id")?.act?.invoke() }

    fun run() {
        job?.cancel(); job = scope.launch {
            progress = 0f
            try {
                val l = look().sortedByDescending { it.level }; list = l
                app.fixSelection(); if (app.sel == "ck:again") l.firstOrNull()?.let { if (it.level > 0) app.select("ck:" + it.id) }
            } finally { progress = -1f }
        }
    }

    private suspend fun look(): List<Finding> {
        val out = ArrayList<Finding>(); fun ok(id: String, t: String, s: String) { out += Finding(id, 0, t, s) }
        val folder = app.folder ?: return listOf(Finding("folder", 2, "No has elegido la carpeta de juegos", "Sin ella no hay juegos ni copias de seguridad", "ELEGIR") { app.pickFolder() })
        app.measure(); val s = app.space; app.rescue.look(); val saves = withContext(Dispatchers.IO) { savesIn(ctx.filesDir).isNotEmpty() }; val copies = app.rescue.list.orEmpty()
        // La copia también se lee entera, y eso cuenta para saber cuánto falta.
        val share = if (saves && copies.any { it.head != null }) .7f else 1f
        val scan = withContext(Dispatchers.IO) { val r = Library(cr, Uri.parse(folder)); runCatching { r.scan() to r.halves }.getOrNull() }
        if (scan == null) return listOf(Finding("folder", 2, "No se puede leer la carpeta de juegos", "Mira que la tarjeta esté bien puesta. Si la has cambiado de sitio, elígela otra vez", "ELEGIR") { app.pickFolder() })
        val here = scan.first; ok("folder", "Carpeta de juegos", "Se lee bien: ${count(here.size)}")

        // El espacio.
        if (s != null) {
            val low = listOfNotNull(("la tarjeta" to s.free).takeIf { s.card && s.free in 0 until LOW }, ("la consola" to s.inner).takeIf { s.inner in 0 until LOW })
            if (low.isEmpty()) ok("room", "Espacio", "Quedan ${size(s.free)}")
            else out += Finding("room", if (low.any { it.second < LOW / 5 }) 2 else 1, "Queda poco espacio", low.joinToString(" y ") { "En ${it.first} quedan ${size(it.second)}" } + ". Sin sitio no se guardan las partidas", "HACER SITIO") { app.activate("room") }
        }
        // Solo las que empezó la app: que un archivo se llame igual no quiere decir que sea suyo.
        val drafts = Drafts.of(ctx); scan.second.filter { it.id in drafts }.takeIf { it.isNotEmpty() && app.cloud.queue.isEmpty() }?.let { h ->
            out += Finding("halves", 1, if (h.size == 1) "Hay una descarga a medias" else "Hay ${h.size} descargas a medias", (if (h.size == 1) "Es un resto que ya no sirve: «${h[0].name}», ${size(h[0].size)}" else "Son restos que ya no sirven: «${h[0].name}» y ${h.size - 1} más, ${size(h.sumOf { it.size })}"), "QUITAR") {
                if (app.cloud.queue.isNotEmpty()) app.say("Espera a que acaben las descargas")
                else if (app.confirm("ck:halves", "¿Quitar los restos de descargas? Pulsa A otra vez")) scope.launch { withContext(Dispatchers.IO) { h.forEach { if (it.id in drafts && runCatching { DC.deleteDocument(cr, it.uri) }.getOrDefault(false)) drafts.done(it.id) } }; app.say("Restos quitados"); run() }
            }
        }

        // Los emuladores y sus BIOS.
        val used = CONSOLES.filter { c -> here.any { it.console == c.id } }
        val without = used.filter { it.id !in app.installed && available(CORES.getValue(it.id)) }; val never = used.filter { !available(CORES.getValue(it.id)) }
        if (without.isNotEmpty()) out += Finding("cores", 1, "Falta el emulador de " + names(without), "Se descarga solo al abrir un juego, pero hace falta internet. Mejor tenerlo ya", "INSTALAR") { app.installAll(without) }
        if (never.isNotEmpty()) out += Finding("never", 2, "Esta consola no puede con " + names(never), "Su emulador no existe para el procesador que lleva")
        if (app.updates.isNotEmpty()) out += Finding("updates", 1, "Hay emuladores con novedades", "Arreglan fallos de algunos juegos", "VER") { app.activate("emus") }
        val sick = withContext(Dispatchers.IO) { CONSOLES.filter { it.id in app.installed }.groupBy { CORES.getValue(it.id).lib }.values.filter { ensureActive(); !app.cores.sound(CORES.getValue(it[0].id)) }.flatten() }
        if (sick.isNotEmpty()) out += Finding("sick", 2, "Está dañado el emulador de " + names(sick), "Sus juegos no se abren o se cierran solos. Tus partidas están bien", "REPARARLO") { app.mend(sick) }
        if (used.isNotEmpty() && without.isEmpty() && never.isEmpty() && sick.isEmpty() && app.updates.isEmpty()) ok("cores", "Emuladores", "Están todos los que hacen falta")
        val bios = withContext(Dispatchers.IO) { used.filter { needs(it.id, here) && !hasBios(it.id, here) } }
        for (c in bios) out += Finding("bios:" + c.id, 2, "Falta la BIOS de ${c.name}", if (BIOS[c.id]?.must == true) "Sin ella no se abre ningún juego" else when (c.id) { "nes" -> "La piden tus juegos de disco, los .fds"; "msx" -> "La piden tus juegos de disco y de cinta"; "amiga" -> "La piden tus juegos de disco duro, los .lha"; else -> "La piden tus juegos de Satellaview, los .bs" }, "INSTALAR") { app.showCore(c.id) }
        if (bios.isEmpty() && used.any { needs(it.id, here) }) ok("bios", "BIOS", "Están las que hacen falta")

        // Los juegos: si el archivo está entero, si están todos sus trozos y todos sus discos.
        val bad = ArrayList<Finding>(); sizes.clear()
        withContext(Dispatchers.IO) {
            here.forEachIndexed { i, g -> ensureActive(); if (i % 8 == 0) progress = share * i / here.size; broken(g)?.let { bad += it } }
        }
        bad += discs(here); if (bad.isEmpty() && here.isNotEmpty()) ok("games", "Juegos", "Ninguno está a medias ni le falta un disco")
        bad += withContext(Dispatchers.IO) { twice(here) { ensureActive() } }; val worst = bad.groupBy { it.title.substringBefore('«') }
        for ((_, l) in worst) { out += l.take(MANY); if (l.size > MANY) out += Finding("more:" + l[0].id, l[0].level, "Y ${l.size - MANY} juegos más con lo mismo", "Arregla estos y vuelve a comprobar") }
        if (here.isNotEmpty()) (here.size - app.covers.got).let { n -> ok("covers", "Carátulas", if (n <= 0) "Están todas" else "Faltan $n. Puedes elegirlas tú, en la pantalla de cada juego") }

        // Las partidas.
        // Leer solo el principio de la copia no basta: puede haberse estropeado por dentro. Si la última no está bien, se busca otra que sí.
        val spoilt = ArrayList<String>(); var last: Head? = null
        if (saves) for (c in copies) { val h = c.head ?: continue; if (app.rescue.sound(c) { progress = share + (1 - share) * it }) { last = h; break }; spoilt += Rescue.whenWas(h.at).replaceFirstChar { it.lowercase() } }
        // Las que ya se sabe que no se pueden leer están al final, sin fecha: la dice su nombre. Si son más viejas que la buena, dan igual.
        if (saves) copies.filter { it.head == null }.mapNotNull { Rescue.dateOf(it.name) }.filter { it > (last?.at ?: 0) + 1000 }.forEach { spoilt += Rescue.whenWas(it).replaceFirstChar { c -> c.lowercase() } }
        if (spoilt.isNotEmpty()) { app.rescue.look(); out += Finding("copy", if (last == null) 2 else 1, "Tu copia de seguridad está dañada", "No sirve la de ${spoilt[0]}" + (last?.let { ", pero sí la de " + Rescue.whenWas(it.at).replaceFirstChar { c -> c.lowercase() } } ?: "") + ". Guarda otra", "GUARDAR OTRA") { app.activate("copy") } }
        else if (saves && last == null) out += Finding("copy", 1, "Tus partidas no tienen copia", "Si se estropea la consola, se pierden", "GUARDARLAS") { app.activate("copy") }
        else if (saves && System.currentTimeMillis() - last!!.at > MONTH) out += Finding("copy", 1, "La copia de tus partidas es vieja", "Es de " + Rescue.whenWas(last.at).replaceFirstChar { it.lowercase() }, "GUARDAR OTRA") { app.activate("copy") }
        else if (saves) ok("copy", "Copia de seguridad", Rescue.whenWas(last!!.at))

        // La nube.
        val c = app.cloud
        if (c.group != null) {
            if (c.failed.isNotEmpty()) out += Finding("loads", 1, if (c.failed.size == 1) "Una descarga no ha podido acabar" else "${c.failed.size} descargas no han podido acabar", "Mira por qué y vuelve a probar", "VER") { app.activate("loads") }
            if (c.paused) out += Finding("paused", 1, "Las descargas están en pausa", "No seguirán hasta que tú lo digas", "VER") { app.activate("loads") }
            if (c.note.isNotEmpty()) out += Finding("cloud", 1, "La nube tiene un problema", c.note, "VER") { app.activate("cloud") } else if (c.failed.isEmpty()) ok("cloud", "Nube", "Conectada a ${c.group!!.name}")
        }
        app.release?.let { r -> out += Finding("update", 1, "Hay una versión nueva de Inmedroid", "La ${r.name}", "ACTUALIZAR") { app.activate("update") } }
        return out
    }

    private fun names(l: List<Console>) = l.map(::nick).let { if (it.size > 4) it.take(3).joinToString(", ") + " y ${it.size - 3} más" else said(it) }

    /** Hay juegos que no se abren sin la BIOS. */
    private fun needs(c: String, here: List<Game>) = if (BIOS[c]?.must == true) true else when (c) { "nes" -> here.any { it.console == c && it.file.endsWith(".fds", true) }; "snes" -> here.any { it.console == c && it.file.endsWith(".bs", true) }; "msx" -> here.any { it.console == c && (it.file.endsWith(".cas", true) || it.file.endsWith(".dsk", true)) }; "amiga" -> here.any { it.console == c && it.file.endsWith(".lha", true) }; else -> false }
    /** Está puesta, o en la carpeta BIOS de los juegos, de donde se coge sola. */
    private fun hasBios(c: String, here: List<Game>) = biosFiles(PlayActivity.system(ctx), c).isNotEmpty() ||
        runCatching { Library.bios(cr, Uri.parse(here.first { it.console == c }.uri)) { biosFor(c, it) != null }.isNotEmpty() }.getOrDefault(true)

    private fun broken(g: Game): Finding? {
        val u = Uri.parse(g.uri); val open: () -> Unit = { app.showGame(app.headOf(g.uri) ?: g) }
        if (g.file.substringAfterLast('.').lowercase() in SHEETS) {
            val x = try { Library.lost(cr, u) } catch (e: CancellationException) { throw e } catch (e: Exception) { return Finding("bad:" + g.uri, 2, "No se puede leer «${g.title}»", "La tarjeta puede estar fallando. Copia el juego otra vez", "VER", g, open) }
            if (x.hollow.isNotEmpty()) return Finding("bad:" + g.uri, 2, "Está vacío: «${g.title}»", "«${x.hollow[0]}»" + (if (x.hollow.size > 1) " y ${x.hollow.size - 1} más no llevan" else " no lleva") + " nada dentro. " + if (app.cloud.canDrop(g.uri)) "Quítalo y descárgalo otra vez" else "Cópialo otra vez", "VER", g, open)
            val l = x.gone; if (l.isEmpty()) return null
            return Finding("lost:" + g.uri, 2, "A «${g.title}» le falta un archivo", "No está «${l[0]}»" + (if (l.size > 1) " ni ${l.size - 1} más" else "") + ". Cópialo junto al juego", "VER", g, open)
        }
        val f = try {
            flaw(cr, u, g.file, g.console) { sizes[g.uri] = it }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { return Finding("bad:" + g.uri, 2, "No se puede leer «${g.title}»", "La tarjeta puede estar fallando. Copia el juego otra vez", "VER", g, open) }
        val again = if (app.cloud.canDrop(g.uri)) "Quítalo y descárgalo otra vez" else "Cópialo otra vez"
        return when (f) {
            null -> null
            Fault.EMPTY -> Finding("bad:" + g.uri, 2, "Está vacío: «${g.title}»", again, "VER", g, open)
            Fault.HALF -> Finding("bad:" + g.uri, 2, "Está a medias: «${g.title}»", "Le falta un trozo. $again", "VER", g, open)
            Fault.FALSE -> Finding("bad:" + g.uri, 2, "Está dañado: «${g.title}»", "Por dentro no es un .${g.file.substringAfterLast('.').lowercase()}. $again", "VER", g, open)
            Fault.SEALED -> Finding("bad:" + g.uri, 2, "Está cifrado: «${g.title}»", "${CONSOLES.first { it.id == "3ds" }.emulator} no puede abrirlo así", "VER", g, open)
        }
    }

    /** Los que están dos veces, en dos carpetas o con dos nombres. No se quita ninguno: solo se dice dónde están. */
    private fun twice(here: List<Game>, alive: () -> Unit): List<Finding> =
        here.filter { (sizes[it.uri] ?: 0) > 0 && it.file.substringAfterLast('.').lowercase() !in SHEETS }.groupBy { it.console to sizes.getValue(it.uri) }.values.filter { it.size > 1 }.flatMap { l ->
            val n = sizes.getValue(l[0].uri)
            l.groupBy { g -> runCatching { cr.openFileDescriptor(Uri.parse(g.uri), "r")!!.use { p -> imprint(n) { at, k ->
                alive(); val b = ByteArray(k); Os.lseek(p.fileDescriptor, at, OsConstants.SEEK_SET); var i = 0; while (i < k) { val r = Os.read(p.fileDescriptor, b, i, k - i); if (r <= 0) break; i += r }; b
            } } }.getOrElse { if (it is CancellationException) throw it; -1L } }.filter { (k, v) -> k >= 0 && v.size > 1 }.values
        }.map { l ->
            val mine = l.firstOrNull { app.cloud.canDrop(it.uri) }; val g = mine ?: l[0]
            Finding("twice:" + g.uri, 1, "Está ${if (l.size == 2) "dos" else "${l.size}"} veces: «${g.title}»", "Sobran ${size(sizes.getValue(g.uri) * (l.size - 1))}. En " + l.take(2).joinToString(" y en ") { "«${place(it)}»" } + if (mine != null) ". Puedes quitar una" else "", "VER", g) { app.showGame(app.headOf(g.uri) ?: g) }
        }
    /** En qué carpeta está y cómo se llama. */
    private fun place(g: Game) = Uri.decode(g.uri.substringAfterLast('/')).substringAfter(':').split('/').takeLast(2).joinToString("/")

    /** Los juegos de varios discos a los que les falta alguno. */
    private fun discs(here: List<Game>): List<Finding> = here.mapNotNull { app.headOf(it.uri) }.distinctBy { it.uri }.flatMap { head ->
        app.discsAt(head).mapNotNull { (have, known) ->
            // En los ordenadores las partes se abren sueltas, y no siempre hay una cara B: solo falta lo que se sabe que existe.
            val old = head.console in PIECED; val l = gaps(have, known).filter { !old || it in known }; if (l.isEmpty()) return@mapNotNull null; val cloud = l.all { it in known }
            Finding("disc:" + head.uri + have, 1, if (old) "A «${head.title}» le falta una parte" else "Le falta un disco a «${head.title}»", (if (have == setOf(1) && !cloud) "Solo está el 1. Si tiene más, no podrás acabarlo" else (if (l.size == 1) "Falta el ${l[0]}" else "Faltan el " + l.dropLast(1).joinToString(", ") + " y el " + l.last()) + if (cloud) ", y está en tu nube: ábrelo y descárgalo" else ""), "VER", head) { app.showGame(head) }
        }
    }
}
