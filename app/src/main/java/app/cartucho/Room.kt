package app.cartucho

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Un emulador instalado: para qué consolas sirve, lo que ocupa con todo lo suyo y cuántos juegos hay aquí que lo usen. */
class Tool(val core: Core, val consoles: List<Console>, val bytes: Long, val games: Int)

/** Los emuladores que hay en [lib] sirven a veces para varias consolas: uno solo por núcleo, y primero los que ocupan más. */
internal fun toolsOf(installed: Collection<String>, games: Map<String, Int>, bytes: (Core) -> Long): List<Tool> =
    CONSOLES.filter { it.id in installed }.groupBy { CORES.getValue(it.id).lib }.values
        .map { l -> CORES.getValue(l[0].id).let { c -> Tool(c, l, bytes(c), l.sumOf { games[it.id] ?: 0 }) } }.sortedByDescending { it.bytes }

/**
 * El espacio ocupado: cuánto es de cada cosa y qué se puede quitar. Solo se ofrece lo que se puede volver a descargar:
 * los juegos que trajo la app, los emuladores y las carátulas. Las partidas y los juegos que puso el usuario no se tocan.
 */
class Room(private val ctx: Context, private val scope: CoroutineScope, private val app: App) {
    /** Lo que ocupa cada cosa. -1: aún no se sabe. */
    class Sizes(val games: Long, val cores: Long, val covers: Long, val saves: Long, val cloud: Long)
    var sizes by mutableStateOf<Sizes?>(null); private set
    var tools by mutableStateOf<List<Tool>>(emptyList()); private set
    /** Los juegos que ha descargado la app y lo que ocupa cada uno, de más a menos; null mientras se miran. */
    var games by mutableStateOf<List<Pair<Game, Long>>?>(null); private set
    /** Qué se está viendo: todo (vacío), los juegos o los emuladores. */
    var page by mutableStateOf(""); private set
    private var job: Job? = null

    private val idle get() = tools.filter { it.games == 0 }
    /** Lo que ocupan los emuladores de consolas de las que no hay ningún juego. */
    val spare get() = idle.sumOf { it.bytes }

    fun rows(): List<List<String>> = when (page) {
        "games" -> games.orEmpty().map { listOf("rm:g:" + it.first.uri) }
        "cores" -> listOfNotNull(listOf("rm:idle").takeIf { idle.isNotEmpty() }) + tools.map { listOf("rm:c:" + it.core.lib) }
        else -> listOf("games", "cores", "covers", "saves", "cloud").map { listOf("rm:$it") }
    }.ifEmpty { listOf(listOf("back")) }

    fun open() { page = "" }
    /** Vuelve a la pantalla anterior dentro de esta; falso si ya se estaba en la primera. */
    fun back(): Boolean { if (page.isEmpty()) return false; val p = page; page = ""; app.select("rm:$p"); return true }
    fun gameAt(id: String) = if (id.startsWith("rm:g:")) games.orEmpty().firstOrNull { it.first.uri == id.drop(5) }?.first else null

    fun look() {
        job?.cancel(); job = scope.launch {
            app.measure(); app.covers.weigh(); val here = app.games.filter { !it.remote }.groupingBy { it.console }.eachCount(); val on = app.installed
            withContext(Dispatchers.IO) {
                val f = ctx.filesDir; val system = weight(File(f, "system")); val cards = savesIn(f).filter { it.first.startsWith("system/") }.sumOf { it.second.length() }
                val s = Sizes(app.gameBytes, weight(File(f, "cores")) + system - cards, app.covers.bytes, weight(File(f, "saves")) + cards, weight(File(ctx.noBackupFilesDir, "telegram")))
                val t = toolsOf(on, here, app.cores::weight); s to t
            }.let { (s, t) -> sizes = s; tools = t }
            games = app.cloud.weights().mapNotNull { (at, n) -> app.headOf(at)?.let { it to n } }.groupBy({ it.first.uri }, { it }).values.map { l -> l[0].first to l.sumOf { it.second } }.sortedByDescending { it.second }
            app.fixSelection()
        }
    }
    private fun weight(f: File) = f.walk().filter { it.isFile }.sumOf { it.length() }

    fun activate(id: String) {
        when {
            id == "games" || id == "cores" -> { page = id; app.select(rows()[0][0]) }
            id == "covers" -> if (app.confirm("rm:covers", "¿Quitar las carátulas de los juegos que no tienes aquí? Vuelven a bajar al verlos. Pulsa A otra vez")) scope.launch {
                val n = app.covers.wipe(app.games.filter { !it.remote } + app.favourites()); look(); app.say(if (n == 0L) "No había ninguna que quitar" else "Libres ${size(n)} más")
            }
            id == "saves" -> app.say("Las partidas no se quitan: son tuyas. Puedes guardarlas en Copia de seguridad", 5000)
            id == "cloud" -> app.say("Es la lista de tu grupo y el programa que se conecta a Telegram", 4000)
            id == "idle" -> idle.let { l -> if (app.confirm("rm:idle", "¿Quitar ${if (l.size == 1) "1 emulador" else "${l.size} emuladores"} (${size(spare)})? Se descargan solos al abrir un juego. Pulsa A otra vez")) drop(l) }
            id.startsWith("c:") -> tools.firstOrNull { it.core.lib == id.drop(2) }?.let { t ->
                if (app.confirm("rm:$id", "¿Quitar ${CONSOLES.first { it.id == t.consoles[0].id }.emulator} (${size(t.bytes)})? " + (if (t.games > 0) "Lo usan ${count(t.games)}, y habrá que volver a descargarlo para jugar. " else "Se descarga solo al abrir un juego. ") + "Pulsa A otra vez", 7000)) drop(listOf(t))
            }
            id.startsWith("g:") -> gameAt("rm:$id")?.let(app::showGame)
        }
    }
    private fun drop(l: List<Tool>) = scope.launch {
        withContext(Dispatchers.IO) { l.forEach { app.cores.remove(it.core) } }
        app.coresChanged(); look(); app.say("Libres ${size(l.sumOf { it.bytes })} más. Tus partidas siguen aquí", 4000)
    }
}
