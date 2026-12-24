package app.cartucho

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract as DC
import android.system.Os
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Una copia guardada. [head] es lo que lleva; null si no se puede leer. */
class CopyFile internal constructor(val uri: Uri, val name: String, val size: Long, internal val head: Head?)

/** Cuántas copias de las que hace la app se quedan. Las que traiga el usuario de otro sitio no se tocan. */
private const val KEEP = 3
/** Mientras se escribe lleva otro nombre: una copia a medias no se puede confundir con una entera. */
private const val PART = ".a-medias"
/** Lo que se deja libre siempre. */
private const val SPARE = 30_000_000L

/** Guardar y recuperar la copia de seguridad: su pantalla y lo que hace cada botón. Lo que va dentro está en [pack] y [Diary]. */
class Rescue(private val ctx: Context, private val scope: CoroutineScope, private val app: App) {
    private val prefs = ctx.getSharedPreferences("cartucho", Context.MODE_PRIVATE)
    private val cr = ctx.contentResolver
    private val drafts = Drafts.of(ctx)
    /** Las que hay, de la más nueva a la más vieja; null mientras se miran. */
    var list by mutableStateOf<List<CopyFile>?>(null); private set
    /** Lo que se está haciendo, y cuánto va de 0 a 1. */
    var busy by mutableStateOf(""); private set
    var progress by mutableFloatStateOf(0f); private set
    /** Hay partidas más nuevas que las de la copia: falta que el usuario diga con cuáles se queda. */
    class Ask internal constructor(val copy: CopyFile, internal val head: Head, internal val plan: Plan) { val count get() = plan.newer.size }
    var ask by mutableStateOf<Ask?>(null); private set

    fun rows(): List<List<String>> = if (ask != null) listOf(listOf("cp:mine"), listOf("cp:theirs")) else listOf(listOf("cp:save", "cp:file")) + list.orEmpty().indices.map { listOf("cp:$it") }
    fun at(id: String) = if (id.startsWith("cp:")) id.drop(3).toIntOrNull()?.let { list.orEmpty().getOrNull(it) } else null

    fun open() { ask = null; scope.launch { look() } }
    internal suspend fun look() {
        val f = app.folder
        list = if (f == null) emptyList() else withContext(Dispatchers.IO) { runCatching {
            val lib = Library(cr, Uri.parse(f)); val dir = lib.box(BACKUPS, false) ?: return@runCatching emptyList()
            lib.docs(dir).filter { it.second.name.endsWith(".zip", true) }.map { (u, d) -> CopyFile(u, d.name, d.size, if (u to d.size in spoilt) null else read(u)) }.sortedByDescending { it.head?.at ?: 0 }
        }.getOrDefault(emptyList()) }
        app.fixSelection()
    }
    /** Las que se han leído enteras y no están bien: su dirección y lo que ocupan. */
    private val spoilt = java.util.Collections.synchronizedSet(HashSet<Pair<Uri, Long>>())
    /** Lee la copia entera para saber si serviría. [tell] recibe cuánto va, de 0 a 1. */
    internal suspend fun sound(c: CopyFile, tell: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val total = c.head!!.items.sumOf { it.size }.coerceAtLeast(1)
        try { cr.openInputStream(c.uri)!!.use { verify(it) { n -> ensureActive(); tell(n.toFloat() / total) } }; true } catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "copia dañada", e); if (e is Problem) spoilt += c.uri to c.size; false }
    }
    /** Lo que dice la copia de sí misma, o null si está dañada. Entera solo se lee al recuperarla y en «Comprobar mi consola». */
    private fun read(u: Uri): Head? = runCatching { if (flaw(cr, u, "copia.zip", "") != null) null else cr.openInputStream(u)!!.use(::headOf) }.getOrNull()

    /** Hay una copia en la carpeta que se acaba de elegir, y aquí aún no se ha jugado a nada: casi seguro que es una consola nueva. */
    suspend fun found(): CopyFile? { look(); return list?.firstOrNull { it.head != null } }

    fun activate(id: String) {
        when (id) {
            "save" -> save()
            "file" -> if (app.folder == null) app.pickFolder() else app.pickCopy()
            "mine", "theirs" -> ask?.let { a -> ask = null; app.fixSelection(); work("Recuperando") { if (id == "theirs") { write(a.copy.uri); put(a.copy, a.head, a.plan, emptySet()) } else put(a.copy, a.head, a.plan, a.plan.newer) } }
            else -> at("cp:$id")?.let(::recover)
        }
    }
    /** Se ha elegido un archivo de otro sitio. */
    fun chosen(u: Uri?) { u ?: return; scope.launch {
        val c = withContext(Dispatchers.IO) { CopyFile(u, "", 0, read(u)) }
        if (c.head == null) return@launch app.say("Ese archivo no es una copia de Inmedroid, o está dañado", 5000)
        // Se queda arriba de la lista, marcada, para que se vea de cuándo es antes de recuperarla.
        list = listOf(c) + list.orEmpty().filter { it.uri != u }; app.select("cp:0"); app.say("Pulsa A para recuperar esta copia", 4000)
    } }

    /** Borrar una copia de la carpeta. Se pide dos veces. */
    fun drop(id: String) {
        val c = at(id) ?: return; if (busy.isNotEmpty()) return app.say("Espera a que termine")
        if (!app.confirm("copia " + c.uri, "¿Borrar esta copia? No se puede deshacer. Pulsa X otra vez")) return
        scope.launch { val ok = withContext(Dispatchers.IO) { runCatching { DC.deleteDocument(cr, c.uri) }.getOrDefault(false) }; look(); app.say(if (ok) "Copia borrada" else "No se ha podido borrar") }
    }

    private fun work(what: String, f: suspend () -> Unit) {
        if (busy.isNotEmpty()) return app.say("Espera a que termine")
        busy = what; progress = 0f
        scope.launch {
            try { app.calm(); f() } catch (e: CancellationException) { throw e } catch (e: Exception) {
                android.util.Log.w("Cartucho", "copia", e)
                app.say(e.message.takeIf { e is Problem } ?: if (full(e)) "No queda sitio" else "No se ha podido. ¿Está puesta la tarjeta?", 6000)
            } finally { busy = ""; look() }
        }
    }
    private fun counter(total: Long): (Long) -> Unit = { n -> val p = if (total <= 0) 1f else n.toFloat() / total; if (p - progress > .01f || p < progress) progress = p }

    private fun save() {
        if (app.folder == null) return app.pickFolder()
        work("Guardando la copia") { val h = write(null); app.say("Copia guardada: " + inside(h), 5000) }
    }

    /** Hace una copia y, antes de darla por buena, la vuelve a leer entera. [using] no se borra aunque sea de las viejas. */
    private suspend fun write(using: Uri?): Head = gate.withLock {
        val tree = Uri.parse(app.folder ?: throw Problem("Primero elige tu carpeta de juegos")); val diary = app.diary().lines(); val was = busy; busy = "Guardando la copia"
        val h = withContext(Dispatchers.IO) {
            val lib = Library(cr, tree); val dir = runCatching { lib.box(BACKUPS, true) }.getOrNull() ?: throw Problem("No se puede escribir en tu carpeta de juegos")
            // Lo que quedara de una copia que se cortó. Si no consta que la empezara la app, no se toca.
            lib.docs(dir).filter { it.second.name.endsWith(PART) && it.second.id in drafts }.forEach { (u, d) -> if (runCatching { DC.deleteDocument(cr, u) }.getOrDefault(false)) drafts.done(d.id) }
            val found = itemsIn(ctx.filesDir); val now = System.currentTimeMillis(); val h = Head(now, android.os.Build.MODEL, app.version, found.map { it.first }, diary); val total = h.items.sumOf { it.size }
            val name = OURS + STAMP.withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(now)) + ".zip"
            val t = DC.createDocument(cr, dir, "application/octet-stream", name + PART) ?: throw Problem("No se puede escribir en tu carpeta de juegos"); val id = DC.getDocumentId(t); drafts.add(id)
            try {
                (cr.openFileDescriptor(t, "w") ?: throw Problem("No se puede escribir en tu carpeta de juegos")).use { p ->
                    val room = runCatching { Os.fstatvfs(p.fileDescriptor).let { it.f_bavail * it.f_frsize } }.getOrDefault(Long.MAX_VALUE)
                    if (room < total + SPARE) throw Problem("No queda sitio para la copia: hacen falta ${size(total + SPARE)}")
                    val o = FileOutputStream(p.fileDescriptor).buffered(1 shl 16); pack(o, h, found.map { it.second }, counter(total)); o.flush(); Os.fsync(p.fileDescriptor)
                }
                busy = "Comprobando la copia"; progress = 0f; cr.openInputStream(t)!!.use { verify(it, counter(total)) }
                DC.renameDocument(cr, t, name) ?: throw Problem("No se puede escribir en tu carpeta de juegos"); drafts.done(id)
            } catch (e: Throwable) { if (runCatching { DC.deleteDocument(cr, t) }.getOrDefault(false)) drafts.done(id); throw e }
            val mine = prefs.getString("copias", "")!!.lines().filter { it.isNotEmpty() } + name; val there = lib.docs(dir).filter { it.second.name in mine && it.first != using }.sortedByDescending { it.second.name }
            there.drop(KEEP).forEach { runCatching { DC.deleteDocument(cr, it.first) } }
            prefs.edit { putString("copias", there.take(KEEP).joinToString("\n") { it.second.name }) }; h
        }
        busy = was; progress = 0f; h
    }

    private fun recover(c: CopyFile) {
        if (busy.isNotEmpty()) return app.say("Espera a que termine")
        val h = c.head ?: return app.say("Esta copia está dañada y no se puede usar", 4000)
        if (!app.confirm("recuperar " + c.uri, "¿Recuperar ${inside(h)}? Lo que solo esté en la consola no se borra. Pulsa A otra vez", 7000)) return
        work("Revisando la copia") {
            val last = app.lastPlayed()
            val (head, plan) = withContext(Dispatchers.IO) { val x = try { cr.openInputStream(c.uri)!!.use { verify(it, counter(h.items.sumOf { i -> i.size })) } } catch (e: Problem) { spoilt += c.uri to c.size; throw e }; x to compare(x, ctx.filesDir, last) }
            if (plan.newer.isEmpty()) put(c, head, plan, emptySet()) else { ask = Ask(c, head, plan); app.fixSelection(); app.select("cp:mine") }
        }
    }

    /** Pone en la consola lo de la copia, menos las partidas de [mine]. O todo, o nada: ver [Restore]. */
    private suspend fun put(c: CopyFile, head: Head, plan: Plan, mine: Set<String>) = gate.withLock {
        busy = "Recuperando"; progress = 0f; val same = head.device == android.os.Build.MODEL; val what = plan.put.filter { groupOf(it.path) !in mine }; val r = Restore(ctx.filesDir)
        val job = try { withContext(Dispatchers.IO) {
            val need = what.sumOf { it.size } + SPARE; if (ctx.filesDir.usableSpace < need) throw Problem("No queda sitio en la consola: hacen falta ${size(need)}")
            val tell = counter(head.items.sumOf { x -> x.size })
            cr.openInputStream(c.uri)!!.use { r.prepare(it, what.mapTo(HashSet()) { x -> x.path }, same, mine) { n -> ensureActive(); tell(n) } }
            r.finish()!!
        } } catch (e: CancellationException) { throw e } catch (e: Exception) {
            android.util.Log.w("Cartucho", "recuperar", e)
            throw Problem((if (e is Problem) e.message + "." else if (full(e)) "No queda sitio." else "No se ha podido. ¿Está puesta la tarjeta?") + " No ha cambiado nada")
        }
        adopt(r, job)
        val n = what.mapNotNullTo(HashSet()) { groupOf(it.path) }.size
        app.say(if (n == 0) "Listo. Las partidas ya estaban como en la copia, y han vuelto los ajustes y favoritos" else "Listo: ${if (n == 1) "1 partida recuperada" else "$n partidas recuperadas"}, con tus ajustes y favoritos", 6000)
    }
    private suspend fun adopt(r: Restore, job: Restore.Job) { app.adopt(Diary.read(job.head.diary), job.same, job.mine); withContext(Dispatchers.IO) { r.clear() } }

    /** Si la consola se apagó mientras se recuperaba una copia, acaba de poner las partidas. Va antes de que se pueda abrir un juego. Devuelve lo que falta, que necesita la lista de juegos. */
    internal suspend fun resume(): (suspend () -> Unit)? = gate.withLock {
        val r = Restore(ctx.filesDir)
        try { withContext(Dispatchers.IO) { r.finish() }?.let { job -> { adopt(r, job); app.say("Se apagó mientras recuperabas una copia. Ya he acabado: está todo", 7000) } } } catch (e: CancellationException) { throw e } catch (e: Exception) {
            android.util.Log.w("Cartucho", "acabar de recuperar", e); { app.say("No se pudo acabar de recuperar la copia. Prueba otra vez", 7000) }
        }
    }

    companion object {
        /** Android puede rehacer la pantalla a la mitad, y con ella la app entera: que no trabajen las dos a la vez con los mismos archivos. */
        private val gate = Mutex()
        private const val OURS = "Inmedroid "
        private val STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss")
        /** Cuándo se hizo una copia, por su nombre: para las que no se pueden leer. Null si no es de las que hace la app. */
        internal fun dateOf(name: String): Long? = if (!name.startsWith(OURS)) null else runCatching { java.time.LocalDateTime.parse(name.removePrefix(OURS).removeSuffix(".zip"), STAMP).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
        internal fun inside(h: Head) = h.saves.let { if (it == 1) "1 partida" else "$it partidas" } + ", ajustes y favoritos"
        private val DAY = DateTimeFormatter.ofPattern("d 'de' MMMM", java.util.Locale.forLanguageTag("es")); private val YEAR = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", java.util.Locale.forLanguageTag("es")); private val TIME = DateTimeFormatter.ofPattern("H:mm")
        /** «Hoy a las 15:39», «12 de octubre a las 9:05». */
        internal fun whenWas(ms: Long, now: Long = System.currentTimeMillis(), zone: ZoneId = ZoneId.systemDefault()): String {
            val t = Instant.ofEpochMilli(ms).atZone(zone); val n = Instant.ofEpochMilli(now).atZone(zone); val d = t.toLocalDate()
            return (if (d == n.toLocalDate()) "Hoy" else if (d == n.toLocalDate().minusDays(1)) "Ayer" else if (d.year == n.year) t.format(DAY) else t.format(YEAR)) + (if (t.hour == 1) " a la " else " a las ") + t.format(TIME)
        }
    }
}
