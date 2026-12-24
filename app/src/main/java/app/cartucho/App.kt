package app.cartucho

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings as AndroidSettings
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

enum class Screen(val tab: String?) {
    HOME("Inicio"), CONSOLES("Consolas"), FAVS("Favoritos"), APPS("Apps"), SETTINGS("Ajustes"),
    SEARCH(null), EMUS(null), QUICK(null), APP(null), ASKHOME(null), LIBRARY(null), GAME(null), VERSIONS(null), COVER(null), CLOUD(null), PASS(null), TOPICS(null), TOPIC(null), EMU(null), OPTIONS(null), CREDITS(null), EMPTY(null), WELCOME(null), UPDATE(null), COPY(null), LOADS(null), ROOM(null), CHECK(null), LISTS(null);
    companion object { val tabs = entries.filter { it.tab != null } }
}

enum class Key { UP, DOWN, LEFT, RIGHT, A, B, X, Y, L, R, L2, R2, START, SELECT }

/** Veces que se ha jugado a un juego y cuándo fue la última. */
class Played(val times: Int, val last: Long)

class Setting(val id: String, val title: String, val hint: String, val options: List<String>)

/** Cuántos juegos salen como mucho al buscar. Son muchos más de los que nadie va a mirar: con otra palabra quedan pocos. */
private const val FOUND = 200

/** Al azar: los juegos que pasan por la pantalla y en cuál se para. */
class Roll(val games: List<Game>, val stop: Int)
/** Un aviso a la pantalla; [n] cambia siempre, para que dos iguales seguidos también se noten. */
class Nudge(val what: String, val n: Int)

val SETTINGS = listOf(
    Setting("cloud", "Mostrar juegos", "Los de la nube aún no se han descargado. También con Y", listOf("Todos", "Instalados", "En la nube")),
    Setting("theme", "Tema", "Cómo se dibujan los menús", listOf("Clásico", "Con detalle")),
    Setting("lang", "Idioma de los juegos", "Los que dicen en su nombre que están en español. También con START", listOf("Todos", "Solo en español")),
    Setting("look", "Apariencia", "Colores de los menús", listOf("Oscuro", "Claro", "Color de la consola")),
    Setting("games", "Ver los juegos en", "También puedes cambiarlo con X", listOf("Carátulas", "Lista")),
    Setting("covers", "Descargar carátulas", "De internet y solas. La colección entera, solo con wifi", listOf("Sí", "No")),
    Setting("empty", "Consolas sin juegos", "Las que aún están vacías", listOf("Mostrar", "Ocultar")),
    Setting("accent", "Color de los detalles", "Lo elegido y los botones activos", listOf("Según la consola", "Morado", "Azul", "Verde", "Naranja", "Rojo")),
    Setting("sound", "Sonido al moverte", "Un clic suave en los menús", listOf("Sí", "No")),
    Setting("apps", "Ordenar apps", "También puedes cambiarlo con X", listOf("Por nombre", "Por uso reciente")),
    Setting("hidden", "Apps ocultas", "Las ocultas con Y en la pantalla de apps", listOf("No mostrar", "Mostrar")),
)

/** Cuántos juegos pasan antes del que sale al azar, y lo que tarda en pararse. */
private const val ROLL = 11
internal const val ROLL_MS = 1050

/** Las listas que se ofrecen de primeras, cuántas puede haber y lo largo que puede ser un nombre. */
private val SUGGESTED = listOf("Pendientes", "Terminados", "Para jugar con amigos")
private const val MOST = 12
private const val LONG = 24

/** Cómo se ponen los títulos de la lista guardada. Al cambiarlo, la siguiente versión los vuelve a poner. */
private const val LIST = 5

/** Pantalla de Ajustes: secciones y las líneas de cada una. */
val SECTIONS = listOf(
    "Consola" to listOf("sethome", "quick", "sys"),
    "Juegos" to listOf("folder", "rescan", "emus", "s:games", "s:lang"),
    "Nube" to listOf("cloud", "s:cloud", "loads"),
    "Carátulas" to listOf("s:covers", "covers"),
    "Aspecto" to listOf("s:theme", "s:look", "s:accent", "s:empty", "s:sound"),
    "Apps" to listOf("s:apps", "s:hidden"),
    "Mantenimiento" to listOf("check", "copy", "room"),
    "Información" to listOf("update", "credits"),
)

/**
 * Estado del launcher. Cada pantalla se describe como filas de elementos ([rows]);
 * la cruceta mueve la selección ([sel]) por esas filas, sin depender del foco de Android.
 */
class App(private val ctx: Context, private val scope: CoroutineScope, private val host: Host) {
    interface Host { fun pickFolder(); fun pickBios(); fun pickCopy(); fun open(i: Intent); fun askHome(i: Intent); fun play(i: Intent): Boolean }
    /** Descarga o instalación en marcha. */
    class Work(val console: String, val text: String, val progress: Float)

    val device = Device(ctx)
    val covers = Covers(ctx, scope)
    val cloud = Telegram.of(ctx)
    private val prefs = ctx.getSharedPreferences("cartucho", Context.MODE_PRIVATE)

    var screen by mutableStateOf(Screen.HOME); private set
    var sel by mutableStateOf(""); private set
    var ci by mutableIntStateOf(CONSOLES.indexOfFirst { it.id == prefs.getString("cid", "gba") }.coerceAtLeast(0)); private set
    var game by mutableStateOf<Game?>(null); private set
    /** Todos los juegos, los de la consola y los que solo están en la nube, ya repartidos. */
    private var lib by mutableStateOf(Index())
    /** Los archivos que hay en la consola. */
    val games get() = lib.here
    /** Los juegos que hay en la consola: aunque se tengan dos versiones de uno, cuenta como uno. */
    val titles get() = lib.own
    /** De los juegos con varias versiones en la consola, la que se ha elegido para jugar. */
    private var picks = prefs.getStringSet("picks", emptySet())!!.toSet()
    /** Las listas que ha hecho el usuario, por su nombre, y los juegos de cada una. */
    var lists by mutableStateOf(loadLists()); private set
    /** La copia de seguridad. */
    val rescue = Rescue(ctx, scope, this)
    val room = Room(ctx, scope, this)
    val checkup = Checkup(ctx, scope, this)
    /** Las versiones de [game] mientras se elige una, y desde dónde se ha entrado. */
    var versions by mutableStateOf<List<Version>>(emptyList()); private set
    private var versionsFrom = Screen.GAME
    /** Lo último que se sabe de la carpeta; [lib] va detrás, en cuanto está preparado. */
    private var local = emptyList<Game>()
    var favs by mutableStateOf(prefs.getStringSet("favs", emptySet())!!.toSet()); private set
    var played by mutableStateOf(loadPlayed()); private set
    var folder by mutableStateOf(prefs.getString("folder", null)); private set
    var scanning by mutableStateOf(false); private set
    var installed by mutableStateOf<Set<String>>(emptySet()); private set
    var query by mutableStateOf(""); private set
    var toast by mutableStateOf(""); private set
    /** Carátulas entre las que elegir para [game], la página que se ve y si aún se están buscando. */
    var choices by mutableStateOf<List<Choice>>(emptyList()); private set
    var page by mutableIntStateOf(0); private set
    var looking by mutableStateOf(false); private set
    /** En la pantalla de buscar se escribe el nombre de una carátula, no el de un juego. */
    var naming by mutableStateOf(false); private set
    /** Carátulas cuyo nombre contiene lo escrito. */
    var found by mutableStateOf<List<Choice>>(emptyList()); private set
    private var lookJob: Job? = null
    var columns = 5
    /** Columnas de carátulas al lado de la lista de consolas. */
    var shelfColumns = 4
    var appColumns = 7
    /** Cuánto se encogen las carátulas al leerlas para las cuadrículas de esta pantalla. */
    var coverCut = 2
    var emuColumns = 3
    var keyColumns = 10
    /** Cuántos juegos recientes caben en Inicio sin desplazarse. */
    var homeSlots = 6
    var section by mutableIntStateOf(0); private set
    /** En Consolas se ha entrado en una marca: la lista es la de sus consolas. */
    var inside by mutableStateOf(false); private set
    /** Se está pasando deprisa de una consola a otra. */
    var passing by mutableStateOf(false); private set
    private var passed = 0L
    private var passJob: Job? = null
    private fun pass() {
        val now = android.os.SystemClock.uptimeMillis(); passing = now - passed < 300; passed = now; passJob?.cancel()
        if (passing) passJob = scope.launch { delay(180); passing = false }
    }
    /** La última consola que se miró de cada marca. */
    private val lastIn = HashMap<Int, Int>()
    var loaded by mutableStateOf(false); private set
    /** Hay juegos en Telegram sin descargar: solo entonces se puede elegir cuáles se ven. */
    val cloudy get() = lib.cloudy
    /** Qué juegos se ven en las consolas: 0 todos, 1 los instalados y 2 los de la nube. */
    val show get() = if (cloudy) option("cloud") else 0
    private val cache = java.io.File(ctx.filesDir, "biblioteca.tsv")
    /** Lo que ocupan los juegos (-1 si aún no se ha mirado) y lo que queda libre. */
    var gameBytes by mutableLongStateOf(prefs.getLong("gameBytes", -1)); private set
    var space by mutableStateOf<Space?>(null); private set
    private var lastScan = 0L
    /** La lista guardada ya la escribió esta versión. */
    private var fresh = prefs.getInt("lista", 0) == LIST
    /** Las marcas que se conocían al poner los títulos de [local]. */
    private var titled: Set<String>? = null
    private var scanTime = 0L
    var apps by mutableStateOf<List<AppItem>>(emptyList()); private set
    var app by mutableStateOf<AppItem?>(null); private set
    var hidden by mutableStateOf(prefs.getStringSet("hidden", emptySet())!!.toSet()); private set
    var favFilter by mutableStateOf("all"); private set
    /** Partidas de cada día (día desde 1970), para el cuadro de actividad. */
    var days by mutableStateOf(prefs.getString("days", "")!!.split(' ').mapNotNull { d -> d.split(':').takeIf { it.size == 2 }?.let { it[0].toLong() to it[1].toInt() } }.toMap()); private set
    private var appUse by mutableStateOf(prefs.getString("appUse", "")!!.lines().mapNotNull { l -> l.split('\t').takeIf { it.size == 2 }?.let { it[1] to it[0].toLong() } }.toMap())
    /** Pantalla que se ve debajo del panel rápido. */
    private var under = Screen.HOME
    val shown get() = if (screen == Screen.QUICK) under else screen
    private var appFrom = Screen.APPS
    private var searchFrom = Screen.HOME
    // Las versiones nuevas. Va aquí arriba porque la pantalla de inicio lo consulta nada más crearse.
    private val updater = Updater(ctx)
    val version get() = updater.name
    /** La versión nueva que hay, si la hay. Se guarda, para que el botón siga ahí aunque Android cierre la app. */
    var release by mutableStateOf(updater.newer(prefs.getString("nueva", null))); private set
    /** Cómo va su descarga, de 0 a 1; null si no hay nada en marcha. */
    var updating by mutableStateOf<Float?>(null); private set
    /** Algo que contar en la pantalla de actualizar. */
    var updateNote by mutableStateOf(""); private set
    private var updateFrom = Screen.HOME
    private var asked = false
    /** Se ha abierto la pantalla del permiso y falta ver con qué se vuelve. */
    private var asking = false
    private var checking = false

    private var options by mutableStateOf(SETTINGS.associate { it.id to prefs.getInt("opt_" + it.id, 0) })
    private var from = Screen.CONSOLES
    private val memory = HashMap<Screen, String>()
    private var toastJob: Job? = null
    /** Al pasar deprisa por las consolas, solo se apunta la última. */
    private var cidJob: Job? = null
    /** Por qué falló la última instalación; se queda escrito en la pantalla del emulador. */
    var failed by mutableStateOf(""); private set
    private var scanJob: Job? = null

    internal val cores = Cores(ctx)
    var work by mutableStateOf<Work?>(null); private set
    /** Consolas cuyo emulador tiene una versión más nueva. */
    var updates by mutableStateOf<Set<String>>(emptySet()); private set
    /** Juego que se abrirá en cuanto termine de instalarse su emulador. */
    private var next: Game? = null

    val console get() = CONSOLES[ci]
    /** La marca de la consola elegida (posición en [BRANDS]). */
    val brand get() = BRANDS.indexOfFirst { ci in it.consoles }
    fun option(id: String) = options.getValue(id)
    /** Está puesto el tema «Con detalle» ([Detail]). Los botones son los mismos en los dos; cambia cómo se dibuja. */
    val rich get() = option("theme") == 1
    /** Con «Con detalle»: el sorteo en marcha, la letra a la que se acaba de saltar y el borde contra el que se ha dado. */
    var roll by mutableStateOf<Roll?>(null); private set
    var letter by mutableStateOf<Nudge?>(null); private set
    var bump by mutableStateOf<Nudge?>(null); private set
    private var nudges = 0
    private var rollJob: Job? = null
    /** Solo se ven los juegos que están en español. En los favoritos, en las listas y en lo último jugado no se esconde nada: eso lo ha elegido el usuario. */
    val spanish get() = option("lang") == 1
    fun gamesOf(c: Console) = lib.of(c.id, show, spanish)
    /** Los que ya están en la consola, sin contar los de Telegram. */
    fun hereOf(c: Console) = lib.of(c.id, 1, spanish)
    fun libGames() = gamesOf(console)
    /** Cuántos juegos de una consola están en Telegram sin descargar, se vean o no. */
    fun cloudOf(c: Console) = lib.of(c.id, 2, spanish).size
    /** Por qué no se ve ningún juego de una consola. */
    fun emptiness(c: Console) = if (lib.of(c.id, 0).isEmpty()) "Pulsa A para añadir juegos." else if (spanish && lib.of(c.id, show).isNotEmpty()) "Ninguno dice que esté en español.\nPulsa START para verlos todos." else if (show == 1) "No tienes ninguno instalado.\nPulsa Y para ver los de la nube." else "No queda ninguno en la nube.\nPulsa Y para ver los instalados."
    /** Consolas que se enseñan (posiciones en [CONSOLES]), por marcas. */
    private val shownAll by derivedStateOf { BRANDS.flatMap { it.consoles }.let { l -> if (option("empty") == 1) l.filter { ready(CONSOLES[it]) }.ifEmpty { l } else l } }
    fun shownConsoles(b: Int = brand) = shownAll.filter { it in BRANDS[b].consoles }
    fun shownBrands() = BRANDS.indices.filter { shownConsoles(it).isNotEmpty() }
    // Estas listas se preguntan muchas veces por segundo: se calculan solo cuando cambia algo de lo que dependen.
    /** En los favoritos y al buscar, solo se dejan fuera los de la nube si se ha pedido no verlos. */
    private fun shows(g: Game) = show != 1 || !g.remote
    private val favList by derivedStateOf { favs.mapNotNull { lib.head(it) }.distinct().filter(::shows).sortedWith(Library.ORDER) }
    private val favCons by derivedStateOf { favList.map { it.console }.toSet().let { s -> CONSOLES.filter { it.id in s } } }
    /** Los juegos de cada lista del usuario, por su nombre. */
    private val listed by derivedStateOf { lists.mapValues { (_, s) -> s.mapNotNull { lib.head(it) }.distinct().filter(::shows).sortedWith(Library.ORDER) } }
    /** Lo que se puede ver en Favoritos: todos, las listas que tengan algo («#Pendientes») y, si los hay de varias, cada consola. */
    val favTabs by derivedStateOf { listOfNotNull("all".takeIf { favList.isNotEmpty() }) + listed.filterValues { it.isNotEmpty() }.keys.map { "#$it" } + if (favCons.size > 1) favCons.map { it.id } else emptyList() }
    /** El elegido; si ya no está, el primero. */
    val favTab by derivedStateOf { favFilter.takeIf { it in favTabs } ?: favTabs.firstOrNull() ?: "all" }
    private val favSome by derivedStateOf { favTab.let { t -> if (t == "all") favList else if (t.startsWith("#")) listed[t.drop(1)].orEmpty() else favList.filter { it.console == t } } }
    private val appList by derivedStateOf {
        val l = (if (option("hidden") == 1) apps else apps.filter { it.id !in hidden }).sortedBy { plain(it.name) }
        if (option("apps") == 1) l.sortedByDescending { appUse[it.id] ?: 0 } else l
    }
    private val recent by derivedStateOf { played.keys.mapNotNull { lib.head(it) }.distinct().sortedByDescending { playedOf(it)?.last ?: 0 } }
    /** Lo jugado a un juego, sumando todas sus versiones. */
    fun playedOf(g: Game): Played? = lib.files(g).mapNotNull { played[it.uri] }.let { l -> if (l.size < 2) l.firstOrNull() else Played(l.sumOf { it.times }, l.maxOf { it.last }) }
    /** Es favorito el juego, tenga la versión que tenga. */
    fun liked(g: Game) = favs.isNotEmpty() && lib.files(g).any { it.uri in favs }
    /** La versión de [g] que se está descargando o esperando, y en qué puesto de la cola está; -1 si ninguna. */
    fun turn(g: Game): Int = cloud.queue.let { q -> if (q.isEmpty()) -1 else lib.files(g).let { l -> q.indexOfFirst { u -> l.any { it.uri == u } } } }
    /** Lo que ocupa en la nube lo que se está descargando de [g] o, si no es nada, el propio [g] con todos sus discos. */
    fun cloudSize(g: Game): Long? {
        val q = turn(g); if (q >= 0) return cloud.remotes[cloud.queue.getOrNull(q) ?: g.uri]?.size
        return if (g.remote && lib.files(g).size > 1 && versionCount(g) == 1) lib.files(g).sumOf { cloud.remotes[it.uri]?.size ?: 0 } else cloud.remotes[g.uri]?.size
    }
    /** Lo que se está haciendo con la descarga de [g]; si va en varios discos, dice por cuál va. */
    fun doing(g: Game): String {
        val u = cloud.queue.firstOrNull() ?: return cloud.phase; if (lib.files(g).size == 1) return cloud.phase
        val part = disc?.takeIf { it.first === lib && it.second == u }?.third ?: discIn(g, u).also { disc = Triple(lib, u, it) }
        return if (part.isEmpty() || cloud.phase != "Descargando") cloud.phase else part
    }
    private var disc: Triple<Index, String, String>? = null
    /** Qué disco de [g] es el de la dirección [u]; vacío si va en uno solo. */
    fun discIn(g: Game, u: String) = lib.versions(g).firstOrNull { v -> v.games.any { it.uri == u } }?.takeIf { it.games.size > 1 }?.let { v -> "Disco ${v.games.indexOfFirst { it.uri == u } + 1} de ${v.games.size}" } ?: ""
    /** Cuántas versiones hay de un juego, contando como una las que van en varios discos. */
    fun versionCount(g: Game): Int = if (lib.files(g).size == 1) 1 else counted?.takeIf { it.first === lib && it.second == g }?.third ?: lib.versions(g).size.also { counted = Triple(lib, g, it) }
    private var counted: Triple<Index, Game, Int>? = null
    private var matches by mutableStateOf<List<Game>>(emptyList())
    /** Para qué texto son los resultados que se ven: se buscan aparte, sin parar el teclado. */
    var sought by mutableStateOf(""); private set
    private var findJob: Job? = null
    private fun find() {
        findJob?.cancel(); val w = query; val q = plain(w.trim())
        if (q.isEmpty()) { matches = emptyList(); sought = w; return }
        val l = lib; val cloud = show != 1; val es = spanish
        findJob = scope.launch { matches = withContext(Dispatchers.Default) { l.search(q, FOUND) { (cloud || !it.remote) && (!es || l.spanish(it)) } }; sought = w; fixSelection() }
    }
    fun favourites() = favList
    fun favConsoles() = favCons
    fun favShown() = favSome
    fun shownApps() = appList
    /** Los últimos juegos jugados, del más reciente al más antiguo. */
    fun recentGames() = recent.take(homeSlots)
    /** Lo último que se ha jugado de una marca, si se ha jugado a algo. */
    fun lastOf(b: Int) = recent.firstOrNull { g -> CONSOLES.indexOfFirst { it.id == g.console } in BRANDS[b].consoles }
    private fun loadPlayed() = prefs.getString("played", "")!!.lines().mapNotNull { l ->
        l.split('\t').takeIf { it.size == 3 }?.let { it[2] to Played(it[0].toInt(), it[1].toLong()) }
    }.toMap()
    fun results() = matches
    /** Por qué no sale nada: que un juego no esté no es lo mismo que que aún no se sepa. */
    fun missing() = if (cloud.loading || lib.let { cloud.remotes.isNotEmpty() && madeOf.getOrNull(1) !== cloud.remotes }) "Preparando la lista de la nube… Si está ahí, saldrá solo."
        else if (cloud.reading) "No hay ningún juego con ese nombre. Aún se está mirando Telegram: puede que falte." else "No hay ningún juego con ese nombre."
    fun ready(c: Console) = gamesOf(c).isNotEmpty()
    /** Cuántos archivos de este juego hay en la consola, entre versiones y discos. */
    fun copies(g: Game) = lib.files(g).count { !it.remote }
    /** Lo que ocupa un juego que está en la consola, con los discos que nombra; -1 si no se puede saber. */
    suspend fun weightOf(g: Game): Long = if (g.remote) -1 else withContext(Dispatchers.IO) {
        val cr = ctx.contentResolver; fun one(u: Uri) = runCatching { cr.openFileDescriptor(u, "r")!!.use { it.statSize } }.getOrDefault(0L)
        discsOf(g).map { Uri.parse(it.uri) }.flatMap { u -> listOf(u) + runCatching { Library.parts(cr, u) }.getOrDefault(emptyList()) }.distinct().sumOf { one(it).coerceAtLeast(0) }.let { if (it > 0) it else -1 }
    }
    suspend fun measure() { val f = folder; space = withContext(Dispatchers.IO) { device.space(f) } }

    init {
        go(if (folder == null) Screen.WELCOME else Screen.HOME)
        // Primero la última lista conocida, para que al encender salga todo al momento; luego se vuelve a mirar la carpeta.
        covers.on = option("covers") == 0
        scope.launch(Dispatchers.IO) { Choices.migrate(Choices.dir(ctx)) { ctx.getSharedPreferences("partida", Context.MODE_PRIVATE) }; Choices.panel(Choices.dir(ctx)); Gauges.gone(ctx) }
        Marks.load(prefs); titled = Marks.known
        Arcade.source = { Arcade.load(sequenceOf("arcade.tsv", "naomi.tsv").flatMap { f -> ctx.assets.open(f).bufferedReader().use { it.readLines() } }) }
        Pocket.source = { ctx.assets.open("cortos.tsv").bufferedReader().useLines(Pocket::load) }
        scope.launch {
            // La lista de la nube es larga: se va leyendo a la vez, y sale en cuanto está.
            val saved = async(Dispatchers.IO) { load() }; hearCloud(); val far = launch { cloud.load() }
            // Si todo lo anterior ya está leído, esto seguiría aquí mismo, con la app a medio crear, y se cerraba: que siga cuando esté entera.
            yield()
            covers.open(); put(saved.await())
            loaded = true; fixSelection(); startUpdates()
            android.util.Log.i("Cartucho", "juegos a la vista en ${android.os.SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime()} ms")
            far.join(); favs.map(cloud::renewed).toSet().let { if (it != favs) { favs = it; prefs.edit { putStringSet("favs", it) } } }
            if (cloud.remotes.isNotEmpty()) remix()
            // Mirar la carpeta da trabajo a la consola: que antes le dé tiempo a dibujar la pantalla.
            delay(1200); refresh(); covers.weigh()
            delay(6000); if (device.online) cloud.readIfOld()
        }
    }

    private fun load() = if (folder == null) emptyList() else runCatching {
        // Con el título ya puesto, si lo puso esta versión.
        cache.useLines { s -> s.mapNotNull { l -> l.split('\t').let { val name = it.getOrElse(5) { _ -> it.getOrElse(2) { "" } }; if (it.size in 5..6 && fresh) Game(it[0], it[3], it[1], it[2], it[4], name) else if (it.size in 5..6 || it.size == 3) Game(it[0], Classifier.title(name, it[0]), it[1], it[2], name = name) else null } }.toList() }.sortedWith(Library.ORDER)
    }.getOrDefault(emptyList())

    private fun save(l: List<Game>) = runCatching {
        prefs.edit { putInt("lista", LIST) }; val t = java.io.File(cache.path + ".tmp"); t.bufferedWriter().use { w -> l.forEach { if ('\t' !in it.file && '\n' !in it.file) w.append(it.console).append('\t').append(it.uri).append('\t').append(it.file).append('\t').append(it.title).append('\t').append(it.key).apply { if (it.name != it.file) append('\t').append(it.name) }.append('\n') } }; t.renameTo(cache)
    }

    /** Al volver de otra app: con bibliotecas grandes, solo si ha pasado un rato en proporción a lo que cuesta mirarla. */
    fun refreshIfOld() {
        // Al arrancar ya se mira sola, cuando está puesta la lista de la última vez.
        if (!loaded) return
        if (System.currentTimeMillis() - lastScan > scanTime * 20) refresh() else checkInstalled()
    }
    private fun checkInstalled() { installed = CONSOLES.filter { cores.has(CORES.getValue(it.id)) }.map { it.id }.toSet(); lacking = installed.filter { BIOS[it]?.must == true && biosFiles(PlayActivity.system(ctx), it).isEmpty() }.toSet(); updates = updates intersect installed }

    // ---- Emuladores ----

    fun versionOf(c: Console) = cores.version(CORES.getValue(c.id))?.let(::day)
    /** El día de la versión que se guardó al actualizar, si la hay, para poder volver a ella. */
    fun spareOf(c: Console) = cores.other(CORES.getValue(c.id))?.let(::day)
    private fun day(v: String) = v.substringBefore(' ').split('-').reversed().joinToString("/")
    private fun swapCore(c: Console) = busy {
        val k = CORES.getValue(c.id); withContext(Dispatchers.IO) { cores.swap(k) }
        updates = updates - CONSOLES.filter { CORES.getValue(it.id).lib == k.lib }.map { it.id }.toSet(); say("${c.emulator}: puesta la versión del ${versionOf(c)}", 4000)
    }
    fun missingCores() = CONSOLES.filter { it.id !in installed && available(CORES.getValue(it.id)) }

    private fun trouble(e: Throwable) {
        if (e !is Problem) android.util.Log.w("Cartucho", "instalar", e)
        val t = e.message.takeIf { e is Problem } ?: if (full(e)) "No queda sitio en la consola" else if (device.online) "El servidor no responde. Prueba dentro de un rato" else "No hay conexión a internet"
        if (screen == Screen.EMU) failed = t else say(t)
    }

    /** Hace un trabajo de red cada vez, contando cómo va. */
    private fun busy(f: suspend CoroutineScope.() -> Unit) {
        if (work != null) return say("Espera a que termine la descarga")
        work = Work("", "Conectando…", 0f); failed = ""
        scope.launch { try { f() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { next = null; trouble(e) } finally { work = null; checkInstalled() } }
    }

    private suspend fun getCores(l: List<Console>) = withContext(Dispatchers.IO) {
        val index = cores.latest(); val libs = l.groupBy { CORES.getValue(it.id).lib }.values.toList()
        libs.forEachIndexed { i, same ->
            val c = same[0]
            // Alguno solo existe para un tipo de procesador: al instalarlos todos, no es motivo para parar.
            if (libs.size > 1 && CORES.getValue(c.id).lib !in index) return@forEachIndexed
            val text = "Descargando ${c.emulator}" + if (libs.size > 1) " (${i + 1} de ${libs.size})" else "…"
            work = Work(c.id, text, i.toFloat() / libs.size)
            cores.install(CORES.getValue(c.id), index) { work = Work(c.id, text, (i + it) / libs.size) }
            withContext(Dispatchers.Main) { checkInstalled(); updates = updates - same.map { it.id }.toSet() }
        }
    }

    private fun install(c: Console) = busy {
        val core = CORES.getValue(c.id)
        if (!available(core)) throw Problem(noEmulator(c))
        val last = if (cores.has(core)) withContext(Dispatchers.IO) { cores.latest()[core.lib]?.version } else null
        if (sameCore(last, cores.version(core))) say("Ya tienes la última versión de ${c.emulator}")
        else if (sameCore(last, cores.other(core))) say("No hay ninguna más nueva que la del ${spareOf(c)}, la que quitaste", 4000)
        else { getCores(CONSOLES.filter { CORES.getValue(it.id).lib == core.lib }); launchNext() }
    }

    /** Busca versiones nuevas de lo que ya está instalado; si ya se sabía que las había, las instala. */
    private fun updateAll() = busy {
        if (updates.isNotEmpty()) {
            getCores(CONSOLES.filter { it.id in updates }); say("Todo actualizado")
        } else {
            val found = withContext(Dispatchers.IO) {
                val index = cores.latest()
                CONSOLES.filter { c -> c.id in installed && cores.offers(CORES.getValue(c.id), index) }.map { it.id }.toSet()
            }
            updates = found; say(if (found.isEmpty()) "Todo está al día" else "Hay novedades: pulsa otra vez para actualizar")
        }
    }

    private fun launchNext() { val g = next ?: return; next = null; if (screen == Screen.EMU) go(Screen.GAME).also { select("play") }; start(g) }

    /** Al volver de otra pantalla: sigue con lo que estaba a medias y mira cómo acabó la última partida. */
    fun back2front() {
        covers.paused = false; lookIfOld(); if (loaded && device.online) cloud.readIfOld()
        if (asking) {
            asking = false; prefs.edit { remove("permiso") }
            if (screen == Screen.UPDATE) if (updater.allowed()) update() else updateNote = "Sin ese permiso, Android no deja que Inmedroid se actualice."
        } else if (updating == 1f) scope.launch {
            // Si se ha salido de la pregunta de Android sin contestar, no avisa nadie.
            delay(20_000); if (updating == 1f) notUpdated("No se ha instalado. Puedes hacerlo cuando quieras")
        }
        scope.launch {
            val m = PlayActivity.marker(ctx); if (!m.exists()) return@launch
            var left = 6; var wait = 60
            while (left > 0 && wait > 0) {
                val k = Mark.read(m); val how = k.how; val console = k.id.substringBefore('/'); val file = k.id.substringAfter('/')
                // Está escribiendo la partida, y las grandes tardan.
                if (how == "guardando") { if (gameProcess() == null) { m.delete(); return@launch say("La última partida no se ha llegado a guardar. Sigues teniendo la de antes", 5000) }; wait--; delay(500); continue }
                left--
                if (how.startsWith("sin ")) { m.delete(); return@launch say("No se ha podido guardar la partida" + if (how == "sin sitio") ": no queda sitio en la consola. Sigues teniendo la de antes" else ". Sigues teniendo la de antes", 6000) }
                // Se ha cambiado un ajuste que solo vale al abrir el juego: se abre otra vez.
                if (how.startsWith("repetir")) { m.delete(); for (i in 0 until 50) if (loaded) break else delay(100); gameOf(k)?.let { start(it, how != "repetir", again = true) }; return@launch }
                // Se están buscando los mejores ajustes de un juego: se abre otra vez para la prueba siguiente, también si se ha cerrado con la anterior.
                if (how == "probar" || how == "probando" && gameProcess() == null) {
                    m.delete(); for (i in 0 until 50) if (loaded) break else delay(100)
                    val g = gameOf(k); val ok = g != null && (how == "probar" || withContext(Dispatchers.IO) { Notebook(Tuning.file(ctx)).closed() })
                    if (ok) { tuning = g; start(g!!, tune = true) } else { stopTuning(); say("El juego se ha cerrado. Sus ajustes siguen como estaban", 5000) }
                    return@launch
                }
                if (how == "probando") { delay(500); continue }
                if (how != "jugando") return@launch
                if (gameProcess() == null) {
                    m.delete()
                    val back = k.id.isNotEmpty() && withContext(Dispatchers.IO) { Choices.undo(Choices.dir(ctx), console, file) }
                    return@launch say(if (back) "El juego se ha cerrado solo. He vuelto a poner los ajustes que tenía antes" else "El juego se ha cerrado solo. Si se repite, " + if (CONSOLES.find { it.id == console }?.let(::spareOf) != null) "vuelve a la versión anterior del emulador, en Ajustes → Emuladores" else "prueba a actualizar el emulador", 5000)
                }
                delay(500)
            }
        }
    }

    // ---- Ajustes de cada emulador ----

    /** Los del emulador de [console], mientras se están viendo. */
    var board by mutableStateOf<Board?>(null); private set
    private var optionsFrom = Screen.EMU
    /** Emuladores instalados que no abren nada hasta que se pone la BIOS de la consola. */
    var lacking by mutableStateOf<Set<String>>(emptySet()); private set
    private var emuFrom = Screen.EMUS

    /** Los ajustes de la consola elegida; si aún no tiene emulador, la pantalla para instalarlo. */
    private fun openCore(c: Int = ci) { ci = c; if (console.id in installed) openOptions() else { emuFrom = screen; go(Screen.EMU) } }

    private fun openOptions() {
        val k = CORES.getValue(console.id); optionsFrom = screen
        board = Board(Choices(Choices.dir(ctx), console.id, k.lib), optionsOf(console, k, ctx), false, ::say, install = ::pickBios).also { showBios(it); if (console.id in lacking) it.show(Tab.SYSTEM) }; go(Screen.OPTIONS)
    }
    private fun showBios(b: Board) { b.bios = biosFiles(PlayActivity.system(ctx), console.id).isNotEmpty() }

    /** Se apunta para qué consola es, por si Android cierra la app mientras se elige el archivo. */
    private fun pickBios() { prefs.edit { putString("bios", console.id) }; host.pickBios() }
    fun biosChosen(l: List<Uri>) {
        val c = CONSOLES.find { it.id == prefs.getString("bios", "") } ?: return; if (l.isEmpty()) return
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { installBios(ctx, c, l) } }
            r.onSuccess { t ->
                val k = CORES.getValue(c.id); biosTurn(c.id, optionsOf(c, k, ctx))?.let { (o, v) -> board?.takeIf { screen == Screen.OPTIONS && console == c }?.put(o, v) ?: Choices(Choices.dir(ctx), c.id, k.lib).set(o, v) }
                checkInstalled(); say(t)
            }.onFailure { say(it.message.takeIf { _ -> it is Problem } ?: "No se ha podido instalar", 5000) }
            if (console == c) board?.let(::showBios)
        }
    }

    /** El juego al que se le están probando ajustes. Entre prueba y prueba se cierra y se abre, y aquí se sigue viendo la misma pantalla. */
    var tuning by mutableStateOf<Game?>(null); private set
    /** Por qué prueba va. */
    var tuneStep = 0; private set
    /** Antes de que se vea el launcher: mira si el juego solo se ha cerrado para seguir con las pruebas. */
    fun peek() {
        val k = Mark.read(PlayActivity.marker(ctx))
        if (k.how.startsWith("prob")) tuneStep = Notebook(Tuning.file(ctx)).trials.size + 1
        tuning = if (k.how.startsWith("prob")) gameOf(k) else null
        // Una partida cuenta cuando el juego se ha llegado a ver: si falla al abrirse, no.
        if (k.began > prefs.getLong("contada", 0)) gameOf(k)?.let { prefs.edit { putLong("contada", k.began) }; remember(it, k.began) }
    }
    /** El juego del que habla el proceso del juego. Las listas pueden no estar leídas aún. */
    private fun gameOf(k: Mark) = lib[k.uri] ?: games.find { "${it.console}/${it.file}" == k.id }
    /** Deja las pruebas a medias. El juego se queda con los ajustes que tenía. */
    fun stopTuning() { tuning ?: return; tuning = null; Notebook(Tuning.file(ctx)).end(); PlayActivity.marker(ctx).delete(); say("No se ha cambiado nada") }

    private fun gameProcess() = (ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).runningAppProcesses.orEmpty().find { it.processName.endsWith(":game") }?.pid

    // ---- Versiones nuevas de Inmedroid ----

    /** Al abrir la app: cuenta si se acaba de actualizar y sigue con lo que quedara a medias. */
    private fun startUpdates() {
        Installed.tell = { t -> scope.launch { notUpdated(t) } }
        val before = prefs.getLong("version", 0)
        if (before != updater.code) { prefs.edit { putLong("version", updater.code); remove("permiso") }; scope.launch(Dispatchers.IO) { updater.clean() }; if (before in 1 until updater.code) say("Inmedroid se ha actualizado a la versión ${updater.name}", 5000) }
        // Al dar el permiso, Android puede cerrar la app: al volver se sigue donde estaba.
        if (prefs.getBoolean("permiso", false)) { prefs.edit { remove("permiso") }; scope.launch { look(false); if (release != null) { openUpdate(); if (updater.allowed()) update() } } }
        else scope.launch { delay(3000); lookIfOld() }
    }

    /** Dos veces al día como mucho. */
    private fun lookIfOld() { if (updating == null && device.online && System.currentTimeMillis() - prefs.getLong("mirado", 0) > 43_200_000) scope.launch { look(false) } }

    private suspend fun look(tell: Boolean) {
        if (checking) return; checking = true
        try {
            val t = withContext(Dispatchers.IO) { updater.latest() }
            prefs.edit { putLong("mirado", System.currentTimeMillis()); putString("nueva", t) }; release = updater.newer(t); fixSelection()
            if (tell && release == null) say("Ya tienes la última versión, la ${updater.name}")
        } catch (e: java.io.IOException) {
            android.util.Log.w("Cartucho", "buscar versión: $e")
            if (tell) say(if (device.online) "No se ha podido mirar. Prueba dentro de un rato" else "No hay conexión a internet")
        } finally { checking = false }
    }

    private fun openUpdate() { if (screen != Screen.UPDATE) updateFrom = screen; if (updating == null) updateNote = ""; memory.remove(Screen.UPDATE); go(Screen.UPDATE) }

    /** Cuenta qué ha pasado y deja marcado el botón para volver a probar. */
    private fun notUpdated(t: String) { updating = null; updateNote = t; if (screen == Screen.UPDATE) select("doupdate") else say(t) }

    private fun update() {
        if (release == null || updating != null) return
        if (!updater.allowed() && !asked) {
            asked = true; asking = true; prefs.edit { putBoolean("permiso", true) }
            updateNote = "Activa el permiso para Inmedroid y vuelve atrás: seguirá solo."; return host.open(updater.permission())
        }
        updating = 0f; updateNote = ""; fixSelection()
        scope.launch {
            // Lo guardado puede ser de hace días: se mira cuál es la última de verdad.
            look(false); val r = release ?: return@launch notUpdated("Ya tienes la última versión")
            try {
                withContext(Dispatchers.IO) { updater.download(r) { updating = it }; updating = 1f; updater.install() }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                android.util.Log.w("Cartucho", "actualizar", e)
                notUpdated(e.message.takeIf { e is Problem } ?: if (device.online) "La descarga se ha cortado. Prueba otra vez" else "No hay conexión a internet")
            }
        }
    }

    // ---- Juegos de Telegram ----

    /** Pone los juegos de la consola junto a los que solo están en Telegram. */
    private suspend fun put(l: List<Game>) { val old = local.ifEmpty { before }; local = l; before = emptyList(); rebuild(); chase(old) }
    /** Lo que había en la carpeta de juegos de antes, si se acaba de elegir otra. */
    private var before = emptyList<Game>()

    // ---- Seguir a los juegos que cambian de sitio ----

    /**
     * Lo apuntado de un juego va con su dirección, y al moverlo de carpeta cambia. Los que ya no están donde estaban se buscan entre los que hay ahora,
     * para que no pierdan el corazón, las veces jugadas ni su partida. [old] es lo que había antes de mirar.
     * Si no aparece, no se toca nada: puede que solo falte la tarjeta.
     */
    private suspend fun chase(old: List<Game>) {
        val l = lib; val marks = favs + lists.values.flatten(); val gone = (marks + played.keys + picks + apart.keys).filter { l[it] == null && !it.startsWith("tg:") }.toSet(); if (gone.isEmpty()) return
        val (near, far) = withContext(Dispatchers.Default) {
            val was = HashMap<String, Game>(); for (g in old) if (g.uri in gone) was[g.uri] = g
            val lost = HashMap<String, Ref>(); for (u in gone) (was[u]?.let(Ref::of) ?: Ref.of(u))?.let { lost[u] = it }
            val came = if (was.isEmpty()) emptySet() else l.here.mapTo(HashSet()) { it.uri }.also { s -> for (g in old) s -= g.uri }
            val a = follow(lost, l.here, came); a to follow(lost.filterKeys { it in marks && it !in a }, l.all.filter { it.remote })
        }
        if (l !== lib || near.isEmpty() && far.isEmpty()) return
        android.util.Log.i("Cartucho", "${near.size + far.size} juegos han cambiado de sitio")
        for ((u, g) in far) swapFav(u, g.uri)
        for ((u, g) in near) {
            swapFav(u, g.uri); if (sel == "g:$u") sel = gid(g)
            played[u]?.let { p -> val q = played[g.uri]; played = played - u + (g.uri to if (q == null) p else Played(p.times + q.times, maxOf(p.last, q.last))) }
            apart[u]?.let { n -> apart = apart - u + (g.uri to (apart[g.uri] ?: n)) }
        }
        val moved = picks.mapTo(HashSet()) { near[it]?.uri ?: it }; keepPlayed(); keepApart(); fixSelection()
        if (moved != picks) { picks = moved; prefs.edit { putStringSet("picks", picks) }; rebuild() }
    }
    private fun keepPlayed() = prefs.edit { putString("played", played.entries.joinToString("\n") { (u, p) -> "${p.times}\t${p.last}\t$u" }) }
    private fun keepApart() = prefs.edit { putString("aparte", apart.entries.joinToString("\n") { (u, n) -> "$u\t$n" }) }
    private fun keepDays() = prefs.edit { putString("days", days.entries.joinToString(" ") { (d, n) -> "$d:$n" }) }
    private fun loadLists(): Map<String, Set<String>> = LinkedHashMap<String, MutableSet<String>>().also { m -> prefs.getString("listas", "")!!.lines().forEach { l -> if (l.isNotEmpty()) l.split('\t').let { m.getOrPut(it[0]) { LinkedHashSet() }.apply { if (it.size > 1) add(it[1]) } } } }
    private fun keepLists() = prefs.edit { putString("listas", lists.entries.joinToString("\n") { (n, l) -> (listOf(n) + l.map { "$n\t$it" }).joinToString("\n") }) }

    // ---- Copia de seguridad ----

    internal fun pickFolder() = host.pickFolder()
    internal fun pickCopy() = host.pickCopy()
    /** Espera a que la última partida esté escrita del todo. */
    internal suspend fun calm() { var n = 120; while (n-- > 0 && Mark.read(PlayActivity.marker(ctx)).how == "guardando" && gameProcess() != null) delay(500) }
    /** Lo que apunta el proceso del juego; se vuelve a leer del disco, porque lo que recuerde el launcher puede ser viejo. */
    @Suppress("DEPRECATION") private fun notes() = ctx.getSharedPreferences("partida", Context.MODE_MULTI_PROCESS)

    /** Lo que se lleva la copia y no son archivos. */
    internal suspend fun diary(): Diary {
        fun ref(u: String) = lib[u]?.let(Ref::of) ?: Ref.of(u)
        val games = withContext(Dispatchers.IO) { notes().all.mapNotNull { (k, v) -> v?.let { k to it } }.toMap() }
        return Diary(options, favs.mapNotNull(::ref), played.entries.mapNotNull { (u, p) -> ref(u)?.let { it to p } }.toMap(), picks.mapNotNull(::ref), apart.entries.mapNotNull { (u, n) -> ref(u)?.let { it to n } }.toMap(), days, hidden, lists.mapValues { (_, l) -> l.mapNotNull(::ref) }, games)
    }

    /**
     * Pone lo que venía en una copia junto a lo que ya hay. Los juegos que aún no estén en esta consola se quedan apuntados, y cuando lleguen lo recuperan: [chase].
     * [same]: la copia se hizo en una consola igual. [mine]: las partidas que se han dejado como estaban.
     */
    internal suspend fun adopt(d: Diary, same: Boolean, mine: Set<String>) {
        val l = lib; val all = (d.favs + d.played.keys + d.picks + d.apart.keys + d.lists.values.flatten()).associateBy { it.uri }
        val (near, far) = withContext(Dispatchers.Default) { val a = follow(all, l.here); a to follow(all - a.keys, l.all.filter { it.remote }) }
        fun here(r: Ref) = near[r.uri]?.uri ?: r.uri
        fun any(r: Ref) = near[r.uri]?.uri ?: far[r.uri]?.uri ?: r.uri
        options = options + d.options.filter { (k, v) -> SETTINGS.any { it.id == k && v in it.options.indices } }
        prefs.edit { options.forEach { (k, v) -> putInt("opt_$k", v) } }; covers.on = option("covers") == 0
        favs = favs + d.favs.map(::any); hidden = hidden + d.hidden; prefs.edit { putStringSet("favs", favs); putStringSet("hidden", hidden) }
        played = played + d.played.map { (r, p) -> here(r).let { u -> u to (played[u]?.let { q -> Played(maxOf(p.times, q.times), maxOf(p.last, q.last)) } ?: p) } }; keepPlayed()
        apart = d.apart.entries.filter { it.value !in apart.values }.associate { (r, n) -> here(r) to n } + apart; keepApart()
        days = (days.keys + d.days.keys).associateWith { maxOf(days[it] ?: 0, d.days[it] ?: 0) }; keepDays()
        lists = LinkedHashMap(lists).also { m -> d.lists.forEach { (n, x) -> m[n] = m[n].orEmpty() + x.map(::any) } }; keepLists()
        withContext(Dispatchers.IO) { notes().edit(commit = true) { d.games.forEach { (k, v) ->
            // Los ajustes que «Optimizar» midió en otra consola no valen como medidos en esta. Y el disco que estaba puesto va con su partida.
            if (k.startsWith("tuned_") && !same || k.startsWith("disc_") && "saves/" + k.drop(5).substringBeforeLast('.') in mine) return@forEach
            when (v) { is Boolean -> putBoolean(k, v); is Int -> putInt(k, v); is String -> putString(k, v) }
        } } }
        picks = picks + d.picks.map(::here).filter { u -> l[u]?.let { g -> l.files(g).none { it.uri in picks } } ?: true }; prefs.edit { putStringSet("picks", picks) }; rebuild(); fixSelection()
    }
    private val building = Mutex()
    /** Con qué se hizo [lib]. */
    private var madeOf: List<Any> = emptyList()
    /** Vuelve a repartir los juegos si ha cambiado algo. Si cambia otra vez mientras tanto, se repite. */
    private suspend fun rebuild() = building.withLock {
        while (true) {
            if (Marks.known !== titled) { retitle(); continue }
            if (rename()) continue
            val l = local; val r = cloud.remotes; val g = cloud.got; val p = picks
            if (madeOf.isNotEmpty() && madeOf[0] === l && madeOf[1] === r && madeOf[2] === g && madeOf[3] === p) break
            val n = withContext(Dispatchers.Default) { Index(l, blend(l, r.values, g), HashMap<String, Game>().apply { for ((from, to) in g) r[from]?.let { put(to, it.game) } }, p) }
            if (l === local) { madeOf = listOf(l, r, g, p); lib = n; settle() }
        }
    }
    /** Los juegos descargados se llaman como en la nube, aunque dentro de su .zip viniera otro nombre. Devuelve si ha cambiado alguno. */
    private suspend fun rename(): Boolean {
        val n = cloud.names; val l = local; if (n.isEmpty()) return false
        val new = l.mapNotNull { g -> n[g.uri]?.takeIf { it.isNotEmpty() && it != g.name }?.let { g to g.named(it) } }; if (new.isEmpty()) return false
        val by = new.associate { it.first.uri to it.second }; for ((a, b) in new) covers.hand(a, b)
        val all = withContext(Dispatchers.Default) { l.map { by[it.uri] ?: it }.sortedWith(Library.ORDER) }
        if (l === local) { local = all; withContext(Dispatchers.IO) { save(all) } }
        return true
    }
    /** Se ha aprendido una marca nueva: los títulos guardados aún la llevan. */
    private suspend fun retitle() {
        val m = Marks.known; val l = local; var n = 0
        val new = withContext(Dispatchers.Default) { l.map { g -> val t = Classifier.title(g.name, g.console); if (t == g.title) g else { n++; Game(g.console, t, g.uri, g.file, name = g.name) } }.sortedWith(Library.ORDER) }
        if (l !== local) return
        titled = m; if (n > 0) { local = new; withContext(Dispatchers.IO) { save(new) } }
        // Con el nombre limpio pueden salir carátulas que antes no se encontraban.
        covers.forget()
    }
    /** Ha cambiado lo que hay en Telegram. */
    private fun remix() { scope.launch { rebuild(); chase(emptyList()); if (!cloudTold && lib.cloudy) { cloudTold = true; android.util.Log.i("Cartucho", "nube a la vista en ${android.os.SystemClock.elapsedRealtime() - android.os.Process.getStartElapsedRealtime()} ms (${lib.all.size} juegos)") } } }
    private var cloudTold = false
    /** Si el juego que se está viendo acaba de llegar de Telegram, o de quitarse de la consola, se pasa a ver el que ahora lo representa. */
    private fun settle() {
        fun now(uri: String): Game? = lib.head(uri) ?: (moved[uri] ?: cloud.got[uri])?.let { lib.head(it) }
        // Uno de la nube que ya no está en el grupo: no queda nada que enseñar de él.
        game?.let { g -> val n = now(g.uri); if (n == null) { if (g.remote && (screen == Screen.GAME || screen == Screen.VERSIONS)) go(from) } else if (n != g) game = n }
        if (sel.startsWith("g:")) now(sel.substring(2))?.let { sel = gid(it) }
        for (e in memory.entries) if (e.value.startsWith("g:")) now(e.value.substring(2))?.let { e.setValue(gid(it)) }
        if (shown == Screen.VERSIONS) game?.let { versions = lib.versions(it) }
        if (shown == Screen.SEARCH && !naming) find()
        leaveEmpty(); fixSelection()
    }
    /** La lista de una consola se ha quedado sin juegos que enseñar: se vuelve a las consolas. */
    private fun leaveEmpty() { if (ready(console)) return; if (screen == Screen.LIBRARY) go(Screen.CONSOLES) else if (screen == Screen.QUICK && under == Screen.LIBRARY) under = Screen.CONSOLES }
    private val moved = HashMap<String, String>()

    private fun hearCloud() {
        val told: (String) -> Unit = { say(it, maxOf(4000L, it.length * 65L)) }
        cloud.tell = told; cloud.changed = { if (loaded) remix() }; cloud.arrived = ::arrived
        // Si Android rehace la pantalla, los avisos son para la nueva.
        scope.coroutineContext[Job]?.invokeOnCompletion { if (cloud.tell === told) { cloud.tell = {}; cloud.changed = {}; cloud.arrived = { _, _ -> } } }
    }

    /** Un juego ha cambiado de dirección: sigue siendo favorito y sigue en sus listas. */
    private fun swapFav(a: String, b: String) {
        if (a in favs) { favs = favs - a + b; prefs.edit { putStringSet("favs", favs) } }
        if (lists.values.any { a in it }) { lists = lists.mapValues { (_, l) -> if (a in l) l - a + b else l }; keepLists() }
    }

    /** Un juego de Telegram ya está en la consola: sale al momento, sin esperar a que se mire toda la carpeta. */
    private fun arrived(from: String, to: String) {
        val r = cloud.remotes[from]?.game ?: return; val c = r.console; val file = android.provider.DocumentsContract.getDocumentId(Uri.parse(to)).substringAfterLast('/')
        // Con el primer disco ya se puede empezar, pero el juego no está entero.
        val v = (lib[from] ?: lib[to])?.takeIf { lib.files(it).size > 1 }?.let { g -> lib.versions(g).firstOrNull { g in it.games } }
        say("${r.title}: " + if (v != null && v.games.any { it.remote && it.uri != from }) "ya está el disco ${v.games.indexOfFirst { it.uri == from || it.uri == to } + 1} de ${v.games.size}" else "listo para jugar", 4000)
        swapFav(from, to); scope.launch {
            put(if (local.any { it.uri == to }) local else (local + Game(c, r.title, to, file, name = r.file)).sortedWith(Library.ORDER))
            // Si ya se tenía otra versión, se juega a la que se acaba de pedir. La lista guardada aún no lo lleva.
            lib[to]?.let { pick(discsOf(it)[0]) }; fresh = false; refresh()
        }
    }

    /** Descarga una versión, con todos sus discos; si ya se estaba descargando, lo para. */
    private fun fetch(l: List<Game>): Boolean {
        if (folder == null) { host.pickFolder(); return false }
        if (stop(l)) return false
        if (!device.online) { say("No hay conexión a internet"); return false }
        say(if (cloud.paused) "En la cola. Las descargas están en pausa" else if (cloud.queue.isEmpty()) "Descargando. Puedes seguir con otra cosa" else "En la cola: se descargará después"); l.forEach { cloud.download(it.uri) }; return true
    }
    private fun stop(l: List<Game>): Boolean {
        val q = l.filter { it.uri in cloud.queue }; if (q.isEmpty()) return false
        q.reversed().forEach { cloud.cancel(it.uri) }; say("Descarga cancelada"); return true
    }

    // ---- Listas del usuario ----

    /** Las que hay y, antes, las que se ofrecen de primeras, que no existen hasta que se mete un juego. */
    val listNames get() = SUGGESTED.map { s -> lists.keys.firstOrNull { it.equals(s, true) } ?: s }.let { l -> l + lists.keys.filter { it !in l } }
    fun listAt(id: String) = if (id.startsWith("ls:")) id.drop(3).toIntOrNull()?.let(listNames::getOrNull) else null
    /** Cabe otra. */
    val canList get() = lists.size < MOST
    /** Cuántos juegos se ven en una lista, y si está en ella [g], sea con la versión que sea. */
    fun listSize(n: String) = listed[n]?.size ?: 0
    fun inList(n: String, g: Game) = lists[n].let { s -> !s.isNullOrEmpty() && lib.files(g).any { it.uri in s } }
    /** El nombre que se está escribiendo es el de una lista: vacío si es nueva y, si no, el que tenía. */
    var label by mutableStateOf<String?>(null); private set

    private fun listAction(id: String) {
        val g = game ?: return
        if (id == "new") return openLabel("")
        if (id == "save") return saveLabel(g)
        val n = listAt("ls:$id") ?: return; val on = inList(n, g); val s = lists[n].orEmpty()
        lists = lists + (n to if (on) s - lib.files(g).map { it.uri }.toSet() else s + g.uri); keepLists(); say(if (on) "Quitado de «$n»" else "Puesto en «$n»")
    }
    private fun openLabel(old: String) { climb(Screen.SEARCH); query = old; naming = false; matches = emptyList(); label = old; go(Screen.SEARCH) }
    private fun saveLabel(g: Game) {
        val old = label ?: return; val n = query.trim().replace(Regex(" +"), " ").let { q -> if (q == old) q else q.lowercase().replaceFirstChar { it.uppercase() } }
        if (n.isEmpty()) return say("Escribe antes un nombre")
        if (n != old && listNames.any { it.equals(n, true) && !it.equals(old, true) }) return say("Ya hay una lista que se llama así")
        lists = if (old.isEmpty()) lists + (n to setOf(g.uri)) else lists.entries.associate { (k, v) -> (if (k == old) n else k) to v }
        if (favFilter == "#$old") favFilter = "#$n"
        keepLists(); label = null; query = ""; go(Screen.LISTS); select("ls:" + listNames.indexOf(n)); say(if (old.isEmpty()) "«${g.title}» está en «$n»" else "Ahora se llama «$n»")
    }
    private fun dropList() {
        val n = listAt(sel)?.takeIf { it in lists } ?: return
        if (!confirm("ls:$n", "¿Borrar la lista «$n»? Los juegos no se borran. Pulsa X otra vez")) return
        lists = lists - n; keepLists(); fixSelection(); say("Lista borrada")
    }

    // ---- La pantalla de descargas ----

    private var loadsFrom = Screen.SETTINGS
    private fun openLoads() { loadsFrom = screen; memory.remove(Screen.LOADS); go(Screen.LOADS) }
    /** Primero la cola, por su orden, y después las que no se han podido descargar. */
    val loads get() = cloud.queue + cloud.failed.keys.filter { it !in cloud.queue }
    /** Cómo se llama una descarga: el juego y, si va en varios, qué disco. */
    fun loadName(u: String): String { val t = cloud.remotes[u]?.game?.title.orEmpty(); val n = lib.head(u)?.let { discIn(it, u) }.orEmpty(); return if (n.isEmpty()) t else "$t, ${n.lowercase()}" }
    private fun loadRows() = loads.let { l -> if (l.isEmpty()) listOf(listOf("back")) else listOf(listOfNotNull("dl:pause".takeIf { cloud.queue.isNotEmpty() }, "dl:all")) + l.map { listOf("dl:$it") } }
    private fun load(u: String) {
        when (u) {
            "pause" -> if (cloud.paused) { cloud.resume(); say(if (device.online) "Las descargas siguen" else "Seguirán cuando haya internet") } else { cloud.pause(); say("Descargas en pausa. Lo que ya ha llegado no se pierde") }
            "all" -> if (confirm("dl:all", "¿Quitar ${loads.size.let { if (it == 1) "la única descarga" else "las $it descargas" }}? Pulsa A otra vez")) { cloud.cancelAll(); fixSelection(); say("Ya no se descarga nada") }
            in cloud.failed -> if (!device.online) say("No hay conexión a internet") else { cloud.download(u); say("Se intenta otra vez") }
            else -> cloud.queue.indexOf(u).let { i -> if (i == 0) load("pause") else if (i == 1) say("Ya es la siguiente") else if (i > 1) { cloud.sooner(u); say("Será la siguiente") } }
        }
    }
    /** Con la X se quita la que esté marcada. */
    private fun unload(id: String) {
        val u = id.removePrefix("dl:"); val l = loads; val i = l.indexOf(u); if (i < 0) return
        val name = loadName(u)
        if (u in cloud.queue && !confirm(id, "¿Cancelar la descarga de $name? Pulsa X otra vez")) return
        cloud.cancel(u); if (loads.isEmpty()) fixSelection() else select("dl:" + loads[i.coerceAtMost(loads.lastIndex)]); say("Quitado de las descargas")
    }

    // ---- Versiones de un juego ----

    /** Los discos del juego [g] que hay en la consola, si va en varios; si no, él solo. */
    private fun discsOf(g: Game): List<Game> = lib.files(g).let { f -> if (f.size == 1) f else lib.versions(g).firstOrNull { g in it.games }?.games?.filter { !it.remote }?.ifEmpty { null } ?: listOf(g) }

    /** Entre las versiones que hay en la consola, desde ahora se juega a [g]. */
    private suspend fun pick(g: Game) {
        val l = lib.files(g).filter { !it.remote }; if (l.size < 2 || g.uri in picks) return
        picks = picks - l.map { it.uri }.toSet() + g.uri; prefs.edit { putStringSet("picks", picks) }; rebuild()
    }

    private fun openVersions() {
        val g = game ?: return; versionsFrom = screen; versions = lib.versions(g); memory.remove(Screen.VERSIONS); go(Screen.VERSIONS)
        select("v:" + versions.indexOfFirst { g in it.games }.coerceAtLeast(0))
    }
    private fun leaveVersions() { go(versionsFrom); if (screen == Screen.GAME || screen == Screen.LIBRARY && option("games") == 1) select("play") }
    fun versionOf(id: String) = if (id.startsWith("v:")) versions.getOrNull(id.substring(2).toInt()) else null

    /** Se ha elegido una versión: si está en la consola, se juega; si no, se descarga lo que falte de ella. */
    private fun choose(v: Version) {
        if (stop(v.games)) return
        if (v.here) { leaveVersions(); scope.launch { pick(v.game); play(v.game) } } else if (fetch(v.missing)) leaveVersions()
    }

    /** Qué se ha pedido una vez, y hasta cuándo vale la segunda. */
    private var sure = "" to 0L
    /** Lo que no tiene vuelta atrás se pide dos veces, y las dos para lo mismo: [what]. Con otro botón en medio ([press]) se empieza de nuevo. */
    internal fun confirm(what: String, t: String, ms: Long = 5000): Boolean {
        val now = System.currentTimeMillis(); val yes = sure.first == what && now < sure.second
        sure = if (yes) "" to 0L else what to now + ms; if (yes) toast = "" else say(t, ms); return yes
    }

    /** Lo que se quitaría ahora de la consola: la versión marcada o el juego que se está viendo. */
    private fun droppable() = (if (screen == Screen.VERSIONS) versionOf(sel)?.games?.firstOrNull { cloud.canDrop(it.uri) } else if (screen == Screen.ROOM) room.gameAt(sel) else game)?.takeIf { cloud.canDrop(it.uri) }
    private var dropJob: Job? = null
    /** Antes de preguntar mira si sigue en Telegram: puede que alguien lo haya borrado del grupo, y entonces no habría de dónde volver a bajarlo. */
    private fun drop() {
        val g = droppable() ?: return; val what = "drop " + g.uri; val discs = discsOf(g).filter { cloud.canDrop(it.uri) }
        if (sure.first == what && confirm(what, "")) { remove(discs); return }
        dropJob?.cancel(); if (device.online) say("Mirando si sigue en Telegram…", 16_000)
        dropJob = scope.launch {
            val w = weightOf(g); val still = if (device.online) cloud.still(discs.map { it.uri }) else null
            if (droppable()?.uri != g.uri) { if (toast.startsWith("Mirando")) toast = ""; return@launch }
            val name = "«${g.name.substringBeforeLast('.')}»" + if (w > 0) " (${size(w)})" else ""
            confirm(what, when (still) {
                true -> "¿Quitar $name? Sigue en Telegram. Pulsa otra vez"
                false -> "OJO: $name ya no está en Telegram, y no lo podrás volver a bajar. Pulsa otra vez para quitarlo"
                null -> "No puedo comprobar si $name sigue en Telegram. Pulsa otra vez para quitarlo"
            }, 8000)
        }
    }
    private fun remove(l: List<Game>) = scope.launch {
        val out = HashSet<String>(); var whole = true; var others = false
        for (d in l) {
            val r = try { cloud.drop(d.uri) ?: continue } catch (e: Problem) { return@launch say(e.message!!, 5000) }
            others = others || r.others; if (!r.whole) { whole = false; continue }
            // Si ya no está en la nube, no queda nada que marcar como favorito.
            out += d.uri; if (r.from in cloud.remotes) { moved[d.uri] = r.from; swapFav(d.uri, r.from) } else { if (d.uri in favs) { favs = favs - d.uri; prefs.edit { putStringSet("favs", favs) } }; if (lists.values.any { d.uri in it }) { lists = lists.mapValues { (_, l) -> l - d.uri }; keepLists() } }
        }
        if (out.isNotEmpty()) put(local.filter { it.uri !in out })
        say(if (!whole) "No se ha podido quitar del todo. Prueba otra vez" else if (others) "Quitado. En su carpeta quedan archivos que no son del juego, y no los he tocado" else "Quitado de la consola", if (others || !whole) 5000 else 2600)
        if (screen == Screen.ROOM) room.look()
        if (screen == Screen.GAME && game?.uri in out && lib[game!!.uri] == null) { go(from); if (screen == Screen.SEARCH && !naming) find() }
        fresh = false; refresh()
    }

    private fun openCloud() { memory.remove(Screen.CLOUD); go(Screen.CLOUD); if (folder != null) cloud.connect() }

    /** La pantalla de Telegram ha pasado a otra cosa: se marca su primer botón. */
    fun cloudMoved() { if (screen == Screen.CLOUD) { memory.remove(Screen.CLOUD); sel = ""; fixSelection() } }

    private fun cloudRows(): List<List<String>> = when {
        folder == null -> listOf(listOf("folder", "back"))
        !cloud.hasKey -> listOf(listOf("tg:key", "back"))
        cloud.group != null -> listOf(listOfNotNull("tg:read", "topics".takeIf { cloud.topics.isNotEmpty() }), listOf("tg:sift", "tg:group"), listOf("tg:out"))
        cloud.link == Telegram.Link.PASSWORD -> listOf(listOf("tg:pass", "back"))
        cloud.link == Telegram.Link.LOST -> listOf(listOf("tg:retry", "back"))
        else -> cloud.groups.orEmpty().indices.map { listOf("tg:g$it") } + listOf(if (cloud.groups?.isEmpty() == true) listOf("tg:group", "back") else listOf("back"))
    }

    private fun cloudAction(id: String) {
        when (id) {
            "key", "retry" -> if (!device.online) say("No hay conexión a internet") else scope.launch { cloud.findKey(); fixSelection(); if (cloud.hasKey && cloud.note.isEmpty()) cloud.retry() }
            "pass" -> { secret = ""; letters = 0; memory.remove(Screen.PASS); go(Screen.PASS) }
            "read" -> if (!device.online) say("No hay conexión a internet") else if (cloud.reading) say("Ya se está leyendo la lista") else { say("Buscando juegos nuevos…"); cloud.read(true) }
            "sift" -> if (!device.online) say("No hay conexión a internet") else if (cloud.reading) say("Ya se está leyendo la lista") else { say("Mirando si se ha borrado algo del grupo. Con muchos archivos, tarda", 5000); cloud.sift() }
            "group" -> { cloud.other(); fixSelection() }
            "out" -> if (confirm("out", "Pulsa otra vez para desconectar. Tus juegos no se borran")) { cloud.disconnect(); go(Screen.SETTINGS) }
            else -> cloud.groups?.getOrNull(id.drop(1).toInt())?.let { cloud.choose(it); fixSelection() }
        }
    }

    /** El tema al que se le está eligiendo consola. */
    var topic by mutableStateOf<Topic?>(null); private set
    var topicLines = 6
    private val sortedTopics by derivedStateOf { cloud.topics.sortedWith(compareBy({ cloud.consoleOf(it) == null }, { plain(it.name) })) }
    fun topicPages() = (cloud.topics.size + emuColumns * topicLines - 1) / (emuColumns * topicLines)
    fun shownTopics() = sortedTopics.drop(page * emuColumns * topicLines).take(emuColumns * topicLines)

    /** La contraseña de Telegram mientras se escribe. No se guarda en ningún sitio. */
    var secret by mutableStateOf(""); private set
    /** Qué teclas se ven: minúsculas, mayúsculas o signos. */
    var letters by mutableIntStateOf(0); private set
    private fun nextCase(d: Int = 1) { letters = (letters + d + 3) % 3; fixSelection() }
    val secretKeys get() = when (letters) { 0 -> "abcdefghijklmnñopqrstuvwxyz0123456789"; 1 -> "ABCDEFGHIJKLMNÑOPQRSTUVWXYZ0123456789"; else -> ".,-_@#$%&*+=/\\()[]{}<>!¡?¿:;'\"~^|`€çáéíóúü" }.map { it.toString() }.chunked(11)
    private fun type(k: String) = when (k) {
        "case" -> nextCase()
        "del" -> secret = secret.dropLast(1)
        "ok" -> { cloud.password(secret); secret = ""; go(Screen.CLOUD) }
        else -> if (secret.length < 60) secret += k else {}
    }

    // ---- Biblioteca ----

    fun folderChosen(uri: Uri?) {
        if (uri == null) return say("No has elegido ninguna carpeta")
        ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        folder = uri.toString(); prefs.edit { putString("folder", folder) }
        before = local; local = emptyList(); madeOf = emptyList(); lib = Index(); remix(); if (screen == Screen.CLOUD) openCloud() else afterWelcome(); refresh(true)
    }

    private fun afterWelcome() = go(if (device.isHome) Screen.CONSOLES else Screen.ASKHOME)
    private var askedHome = 0L
    private fun askHome() { askedHome = System.currentTimeMillis(); host.askHome(device.homeIntent()) }
    fun homeAnswered() {
        // Si antes marcó «No volver a preguntar», Android responde al instante sin enseñar nada: se abre su lista.
        if (!device.isHome && System.currentTimeMillis() - askedHome < 700) return host.open(Intent(AndroidSettings.ACTION_HOME_SETTINGS))
        if (screen == Screen.ASKHOME && device.isHome) { go(Screen.CONSOLES); say("Listo: Inmedroid es tu pantalla principal") } }
    fun goHome() { if (screen != Screen.WELCOME && screen != Screen.ASKHOME) { memory.remove(Screen.HOME); go(Screen.HOME) } }

    fun refreshApps() { scope.launch {
        apps = withContext(Dispatchers.IO) { device.loadApps(apps) }
        if (screen == Screen.APP && apps.none { it.id == app?.id }) go(appFrom) else fixSelection()
    } }

    /** Se ha prometido decir qué se encuentra. Al volver de elegir la carpeta empieza otra búsqueda que anula la primera, y tiene que decirlo ella. */
    private var telling = false
    fun refresh(tell: Boolean = false) {
        checkInstalled()
        val f = folder ?: return; if (tell) telling = true
        scanJob?.cancel()
        scanJob = scope.launch {
            scanning = true; val t = System.currentTimeMillis(); val m = Marks.known
            try {
                val reader = Library(ctx.contentResolver, Uri.parse(f))
                val found = withContext(Dispatchers.IO) { runCatching { val old = local; reader.scan(old.associateBy { it.uri }).also { if (Marks.learn(it.view(Game::file))) Marks.save(prefs); if (it != old || !fresh) { save(it); fresh = true } } } }
                lastScan = System.currentTimeMillis(); scanTime = lastScan - t; android.util.Log.i("Cartucho", "carpeta mirada en $scanTime ms")
                found.onSuccess { l ->
                    if (reader.bytes != gameBytes) { gameBytes = reader.bytes; prefs.edit { putLong("gameBytes", gameBytes) } }
                    if (l != local || Marks.known !== m) { if (Marks.known !== m) titled = null; put(l) }
                    scope.launch { covers.sync(l, console.id) }
                    if (screen == Screen.EMPTY && hereOf(console).isNotEmpty()) go(if (ready(console)) Screen.LIBRARY else Screen.CONSOLES) else fixSelection()
                    val aloud = telling; telling = false; val copy = if (aloud && played.isEmpty()) rescue.found()?.head else null
                    if (copy != null) say("Aquí hay una copia de seguridad: ${Rescue.whenWas(copy.at).replaceFirstChar { it.lowercase() }}. Recupérala en Ajustes → Mantenimiento", 9000)
                    else if (aloud) say(when (titles.size) { 0 -> "Aún no hay juegos en esa carpeta"; 1 -> "1 juego encontrado"; else -> "${titles.size} juegos encontrados" })
                }.onFailure { telling = false; say("No se puede leer la carpeta de juegos. ¿Está puesta la tarjeta?") }
            } finally { scanning = false }
        }
    }

    // ---- Navegación ----

    fun gameOf(id: String) = if (id.startsWith("g:")) lib[id.substring(2)] else null

    val keyboard get() = ("ABCDEFGHIJKLMNÑOPQRSTUVWXYZ0123456789".map { it.toString() }).chunked(keyColumns)

    /** En qué fila está algo; -1 si no está. */
    private fun rowOf(r: List<List<String>>, id: String) = if (r is Rows) r.find(id, gameOf(id)) else r.indexOfFirst { id in it }

    fun rows(): List<List<String>> {
        val tabs = listOf(Screen.tabs.map { "t:" + it.name } + "search" + "quick")
        return when (screen) {
            Screen.HOME -> tabs + listOf(recentGames().map(::gid).ifEmpty { listOf("consoles") }, listOfNotNull("w:random".takeIf { !rich }, "w:favs", "w:down".takeIf { cloud.queue.isNotEmpty() }, "w:update".takeIf { release != null }))
            Screen.CONSOLES -> tabs + if (inside) shownConsoles().map { listOf("c:$it") } else shownBrands().map { listOf("b:$it") }
            Screen.FAVS -> return Rows(tabs + if (favTabs.size > 1) listOf(favTabs.map { "f:$it" }) else emptyList(), favShown(), columns)
            Screen.APPS -> tabs + listOf(listOf("appsort", "apphid")) + shownApps().map { it.id }.chunked(appColumns)
            Screen.APP -> listOfNotNull("aopen", "ahide", "ainfo", if (app?.system == true) null else "adel").map { listOf(it) }
            Screen.QUICK -> listOf(listOfNotNull("show".takeIf { cloudy }, "lang"), listOf("q:wifi", "q:bt"), listOf("q:vol"), listOf("q:bri"), listOf("q:air", "sys"))
            Screen.ASKHOME -> listOf(listOf("sethome", "later"))
            Screen.EMUS -> listOf(listOf("allcores", "updall")) + CONSOLES.indices.map { "e:$it" }.chunked(emuColumns)
            Screen.SETTINGS -> tabs + SECTIONS.indices.map { listOf("n:$it") } + SECTIONS[section].second.map { listOf(it) }
            Screen.SEARCH -> {
                val r = if (label != null) listOf("ls:save") else if (naming) found.indices.map { "x:$it" } else results().map(::gid); val k = keyboard.map { row -> row.map { "k:$it" } } + listOf(listOf("k: ", "k:del"))
                List(maxOf(r.size, k.size)) { i -> k.getOrElse(i) { emptyList() } + listOfNotNull(r.getOrNull(i)) }
            }
            Screen.LIBRARY -> return if (option("games") == 0) Rows(emptyList(), libGames(), shelfColumns) else Rows(emptyList(), libGames(), 1, listOf(listOf("play", "fav")))
            Screen.VERSIONS -> versions.indices.map { listOf("v:$it") }.ifEmpty { listOf(listOf("back")) }
            Screen.GAME -> listOfNotNull("play", "versions".takeIf { game?.let(::choosy) == true }, "fav", "cover", "lists", "drop".takeIf { game?.let { cloud.canDrop(it.uri) } == true }).let { l ->
                // En pantallas anchas el Clásico los pone en dos filas: con el de versiones, el de la carátula también baja.
                if (rich || emuColumns < 3) listOf(l) else 3.let { n -> listOf(l.take(n), l.drop(n)) } }
            Screen.COVER -> listOf(listOfNotNull("x:find", "x:none".takeIf { hasCover() })) + shownChoices().indices.map { "x:$it" }.chunked(columns)
            Screen.CLOUD -> cloudRows()
            Screen.PASS -> secretKeys.map { r -> r.map { "p:$it" } } + listOf(listOf("p:case", "p: ", "p:del", "p:ok"))
            Screen.TOPICS -> shownTopics().map { "tp:${it.id}" }.chunked(emuColumns).ifEmpty { listOf(listOf("back")) }
            Screen.TOPIC -> (CONSOLES.indices.map { "tc:$it" } + "tc:none").chunked(3)
            // Con el botón de la BIOS no cabe el de volver, que para eso está la B.
            Screen.EMU -> { val on = console.id in installed; val bios = on && console.id in BIOS
                if (work?.console == console.id) listOf(listOf("back")) else { val old = on && spareOf(console) != null
                    listOf(listOfNotNull("options".takeIf { on }, "bios".takeIf { bios }, "install", "back".takeIf { !bios && !old }), if (old) listOfNotNull("oldcore", "back".takeIf { !bios }) else emptyList()) } }
            Screen.OPTIONS -> listOf(listOf("board"))
            Screen.CREDITS -> listOf(listOf("back"))
            Screen.COPY -> rescue.rows()
            Screen.LOADS -> loadRows()
            Screen.ROOM -> room.rows()
            Screen.CHECK -> checkup.rows()
            Screen.LISTS -> listNames.indices.map { listOf("ls:$it") } + if (canList) listOf(listOf("ls:new")) else emptyList()
            Screen.UPDATE -> listOf(if (updating == null && release != null) listOf("doupdate", "back") else listOf("back"))
            Screen.EMPTY -> listOf(listOf("mkdir", "rescan"))
            Screen.WELCOME -> listOf(listOf("folder", "skip"))
        }.filter { it.isNotEmpty() }
    }

    /** El juego está en la consola y hay más versiones de él, o le falta algún disco: su ficha lleva un botón para verlas. Si no está, para eso es «Descargar». */
    fun choosy(g: Game) = !g.remote && (versionCount(g) > 1 || lib.files(g).any { it.remote })

    fun select(id: String) {
        sel = id; if (!onTop(id)) memory[screen] = id
        // Al marcar una marca se recuerda la última consola que se miró de ella.
        val to = if (id.startsWith("c:")) id.drop(2).toInt() else if (id.startsWith("b:")) id.drop(2).toInt().let { b -> shownConsoles(b).let { l -> ci.takeIf(l::contains) ?: lastIn[b]?.takeIf(l::contains) ?: l.firstOrNull { ready(CONSOLES[it]) } ?: l.first() } } else -1
        if (to >= 0) { if (to != ci && inside) pass(); ci = to; lastIn[brand] = to; cidJob?.cancel(); cidJob = scope.launch { delay(600); prefs.edit { putString("cid", console.id) } } }
        if (id.startsWith("n:")) section = id.drop(2).toInt()
        if (id.startsWith("f:")) favFilter = id.drop(2)
        gameOf(id)?.let { game = it }
    }

    fun fixSelection() {
        if (screen == Screen.CONSOLES && ci !in shownAll) ci = shownConsoles().firstOrNull() ?: shownAll.first()
        val r = rows(); if (rowOf(r, sel) >= 0) return
        select(startAt(r, if (screen == Screen.CONSOLES) marked() else memory[screen], "t:" + screen.name) { rowOf(r, it) >= 0 })
    }

    /** Lo que está marcado en la lista de marcas o en la de consolas. */
    private fun marked() = if (inside) "c:$ci" else "b:$brand"
    private fun enter(b: String) { select(b); inside = true; select("c:$ci") }
    /** Vuelve a la lista de consolas o a la de marcas. */
    private fun list(consoles: Boolean) { inside = consoles; go(Screen.CONSOLES) }

    fun go(to: Screen) {
        // Puede que la lista se haya quedado sin juegos: por ejemplo, al descargar el último de la nube.
        val s = if (to == Screen.LIBRARY && !ready(console)) Screen.CONSOLES else to
        if (s != Screen.CLOUD && s != Screen.PASS && s != Screen.QUICK) cloud.leave()
        // En «Con detalle», si el marco está arriba, arriba se queda: a la lista se baja con la cruceta.
        val up = rich && onTop(sel) && s.tab != null
        screen = s; failed = ""; sel = ""; fixSelection(); if (up) select("t:" + s.name)
    }

    private fun move(dx: Int, dy: Int) {
        val r = rows(); val y = rowOf(r, sel)
        if (y < 0) return fixSelection()
        if (screen == Screen.SETTINGS && y > 0) {
            // Dos columnas: secciones a la izquierda y sus ajustes a la derecha.
            val left = sel.startsWith("n:"); val lines = SECTIONS[section].second
            if (dx != 0) return if (left && dx > 0) select(lines[0]) else if (!left && dx < 0) select("n:$section") else Unit
            val l = if (left) SECTIONS.indices.map { "n:$it" } else lines
            return if (l.indexOf(sel) + dy < 0) select("t:SETTINGS") else l.getOrNull(l.indexOf(sel) + dy)?.let(::select) ?: Unit
        }
        val x = r[y].indexOf(sel)
        // De izquierda a derecha: marcas, consolas y juegos.
        if (dx != 0 && screen == Screen.CONSOLES && !onTop(sel)) return if (dx < 0) { if (inside) list(false) else Unit } else if (!inside) enter(sel) else if (ready(console)) openConsole() else Unit
        if (dx != 0) {
            if (sel == "q:vol") return device.stepVolume(dx)
            if (sel == "q:bri") return dim(device.brightness + dx * .1f)
            // En la lista, a la derecha están los botones del juego elegido.
            if (screen == Screen.LIBRARY && option("games") == 0 && dx < 0 && x == 0) return list(true)
            if (screen == Screen.LIBRARY && option("games") == 1) {
                if (dx > 0 && gameOf(sel) != null) return select("play")
                if (dx < 0 && sel == "play") return select(gid(game ?: return))
            }
            val to = r[y].getOrNull(x + dx) ?: return
            // Por las pestañas, lo que se marca es lo que se ve.
            if (to.startsWith("t:")) activate(to)
            return select(to)
        }
        if (screen == Screen.LIBRARY && (sel == "play" || sel == "fav")) { select(gid(game ?: return)); return move(0, dy) }
        if (screen == Screen.LIBRARY && r.getOrNull(y + dy)?.first() == "play") return
        val row = r.getOrNull(y + dy) ?: return
        select(when {
            screen == Screen.CONSOLES && y == 0 -> marked()
            row[0] == "n:0" -> "n:$section"
            // Lo primero de la lista, que es lo que se está viendo. Los botones que lleva encima quedan un paso más arriba.
            rich && onTop(sel) -> startAt(r, null, "t:" + screen.name)
            row[0] == "appsort" && !sel.startsWith("t:") && sel != "search" && sel != "quick" -> row[0]
            row[0].startsWith("t:") -> "t:" + screen.name
            row[0].startsWith("f:") -> "f:$favTab"
            r[y][0].startsWith("t:") || sel.startsWith("f:") -> row[0]
            (sel.startsWith("g:") || sel.startsWith("x:")) && screen == Screen.SEARCH -> row.last()
            else -> row[x.coerceAtMost(row.lastIndex)]
        })
    }

    fun dim(v: Float) { if (device.canDim) device.changeBrightness(v) else { say("Activa el permiso para cambiar el brillo desde aquí"); host.open(device.dimPermission()) } }

    /** Desde qué icono de arriba se abrió el panel rápido o la búsqueda, para volver a él. */
    private val above = HashMap<Screen, String>()
    private fun climb(to: Screen) { if (rich && onTop(sel)) above[to] = sel else above.remove(to) }
    private fun land(from: Screen) { above.remove(from)?.let { if (rowOf(rows(), it) >= 0) select(it) } }
    private fun openQuick() { under = screen; climb(Screen.QUICK); device.read(); memory.remove(Screen.QUICK); go(Screen.QUICK) }
    fun closeQuick() { if (screen == Screen.QUICK) { go(under); land(Screen.QUICK) } }
    private fun openSearch(cover: Boolean = false) { climb(Screen.SEARCH); query = ""; naming = cover; found = emptyList(); if (!cover) find(); searchFrom = screen; go(Screen.SEARCH) }
    private fun write(q: String) {
        if (label != null) { query = q.take(LONG); return }
        query = q; if (!naming) return find()
        lookJob?.cancel(); val g = game ?: return
        lookJob = scope.launch { delay(200); found = if (q.isBlank()) emptyList() else runCatching { covers.containing(g, q.trim(), 6) }.getOrDefault(emptyList()); fixSelection() }
    }

    // ---- Cambiar la carátula ----

    fun hasCover() = game?.let { covers.version(covers.key(it)) } != null
    /** Las que caben en la pantalla: dos filas. */
    fun pages() = (choices.size + columns * 2 - 1) / (columns * 2)
    fun shownChoices() = choices.drop(page * columns * 2).take(columns * 2)
    private fun pickCover() {
        val g = game ?: return
        choices = emptyList(); page = 0; looking = device.online; memory.remove(Screen.COVER); go(Screen.COVER); lookJob?.cancel()
        if (!device.online) return
        lookJob = scope.launch {
            try { choices = covers.similar(g) } catch (e: java.io.IOException) { say(if (device.online) "El servidor de carátulas no responde" else "No hay conexión a internet") } finally { looking = false }
            if (screen == Screen.COVER && choices.isNotEmpty()) select("x:0")
        }
    }
    private fun useCover(c: Choice) {
        val g = game ?: return
        scope.launch {
            try { covers.choose(g, c); say("Carátula cambiada"); if (screen == Screen.COVER || screen == Screen.SEARCH) { naming = false; go(Screen.GAME); select("cover") } }
            catch (e: java.io.IOException) { say("No se ha podido descargar esa carátula") }
        }
    }
    fun appOf(id: String) = if (id.startsWith("a:")) apps.find { it.id == id } else null
    private fun appMenu(a: AppItem) { appFrom = screen; app = a; memory.remove(Screen.APP); go(Screen.APP) }
    private fun openApp(a: AppItem) {
        appUse = appUse + (a.id to System.currentTimeMillis()); prefs.edit { putString("appUse", appUse.entries.joinToString("\n") { (k, v) -> "$v\t$k" }) }
        host.open(device.openIntent(a))
    }
    private fun toggle(set: Set<String>, key: String, id: String): Set<String> =
        (if (id in set) set - id else set + id).also { prefs.edit { putStringSet(key, it) } }

    /** Salta a la siguiente letra en las listas largas. */
    private fun letter(d: Int) {
        if (screen == Screen.VERSIONS) { val i = sel.drop(2).toIntOrNull() ?: return; val s = versions.map { it.edition.shelf }; (if (d > 0) s.indexOfFirst { it > s[i] } else s.indexOf(if (i > s.indexOf(s[i])) s[i] else s.filter { it < s[i] }.maxOrNull() ?: s[i])).let { if (it >= 0) select("v:$it") } }
        if (screen == Screen.APPS && option("apps") == 0) shownApps().let { l -> l.getOrNull(jumpLetter(l.map { plain(it.name) }, l.indexOfFirst { it.id == sel }, d))?.let { select(it.id); spell(it.name) } }
        if (screen == Screen.LIBRARY || screen == Screen.FAVS) (if (screen == Screen.FAVS) favShown() else libGames()).let { l -> l.getOrNull(jumpLetter(l.view { it.key }, l.place(gameOf(sel)), d))?.let { select(gid(it)); spell(it.title) } }
    }
    private fun spell(t: String) { letter = Nudge(plain(t).firstOrNull()?.takeIf { it.isLetter() }?.toString() ?: "#", ++nudges) }

    private fun cycle(id: String, d: Int) {
        val n = SETTINGS.first { it.id == id }.options.size; val v = (option(id) + d + n) % n
        options = options + (id to v); prefs.edit { putInt("opt_$id", v) }
        if (id == "cloud") { leaveEmpty(); if (screen != Screen.SETTINGS && screen != Screen.QUICK) say(listOf("Se ven todos los juegos", "Solo se ven los instalados", "Solo se ven los de la nube")[v]) }
        if (id == "lang") { leaveEmpty(); if (v == 1 && screen == Screen.SETTINGS) say("Solo se ven los que dicen en su nombre que están en español", 4000) }
        if ((id == "cloud" || id == "lang") && shown == Screen.SEARCH && !naming) find()
        fixSelection()
        if (id == "covers") covers.on = v == 0
    }

    fun say(t: String, ms: Long = 2600) { toastJob?.cancel(); toast = t; toastJob = scope.launch { delay(ms); toast = "" } }

    private fun random(l: List<Game>) {
        if (l.isEmpty()) return say("Aún no tienes juegos")
        val g = l.random(); if (!rich || l.size < 2) return openGame(g)
        // Las dos últimas no llegan al centro: están para que no se vea un hueco detrás del elegido.
        roll = Roll(List(ROLL + 3) { if (it == ROLL) g else l.random() }, ROLL)
        rollJob = scope.launch { delay(ROLL_MS + 650L); endRoll() }
    }
    /** Termina el sorteo y abre el juego en el que se ha parado. */
    fun endRoll() { val r = roll ?: return; rollJob?.cancel(); roll = null; openGame(r.games[r.stop]) }

    private fun openGame(g: Game) {
        from = screen; game = g; ci = CONSOLES.indexOfFirst { it.id == g.console }; go(Screen.GAME); select("play")
    }

    /** Abre un juego desde otra pantalla, a la que se vuelve con la B. */
    internal fun showGame(g: Game) = openGame(g)
    /** El juego de la biblioteca al que pertenece un archivo de la consola. */
    internal fun headOf(uri: String) = lib.head(uri)
    /** Los ajustes del emulador de una consola, donde está el botón de su BIOS. */
    internal fun showCore(c: String) = openCore(CONSOLES.indexOfFirst { it.id == c })
    internal fun installAll(l: List<Console>) = busy { getCores(l); checkInstalled(); say("Emuladores listos"); if (screen == Screen.CHECK) checkup.run() }
    /** De cada versión de [g] en varios discos que haya aquí: los números que hay y los que se sabe que existen, contando la nube. */
    internal fun discsAt(g: Game) = lib.versions(g).filter { v -> v.games.any { !it.remote } }.map { v -> v.games.filter { !it.remote }.mapTo(HashSet(), lib::disc) to v.games.mapTo(HashSet(), lib::disc) }.filter { 0 !in it.second }
    /** A dónde se vuelve desde una pantalla de mantenimiento: a los ajustes o, si se ha llegado desde ella, a la comprobación. */
    private var careFrom = Screen.SETTINGS
    private fun careOr() = if (screen == Screen.CHECK) Screen.CHECK else Screen.SETTINGS
    /** Se ha quitado algún emulador. */
    internal fun coresChanged() = checkInstalled()

    private fun openConsole() {
        inside = true
        if (!ready(console) && lib.of(console.id, 0).isNotEmpty()) return say(emptiness(console).replace('\n', ' ').trimEnd('.'), 4000)
        covers.prepare(console, gamesOf(console)); memory.remove(Screen.LIBRARY); go(if (ready(console)) Screen.LIBRARY else Screen.EMPTY) }

    private fun favourite(g: Game) {
        favs = if (liked(g)) favs - lib.files(g).map { it.uri }.toSet() else favs + g.uri
        prefs.edit { putStringSet("favs", favs) }; fixSelection()
        say(if (liked(g)) "Añadido a favoritos" else "Quitado de favoritos")
    }

    private fun remember(g: Game, at: Long) {
        played = played + (g.uri to Played((played[g.uri]?.times ?: 0) + 1, at))
        keepPlayed()
        val today = java.time.LocalDate.now().toEpochDay()
        days = days.filterKeys { it > today - 60 } + (today to (days[today] ?: 0) + 1)
        keepDays()
        memory.remove(Screen.HOME)
    }

    /** Jugar: si falta el emulador, primero se instala solo; si el juego está en Telegram, se descarga. */
    private fun play(g: Game) {
        if (g.remote) return if (stop(lib.files(g))) Unit else lib.versions(g).let { l -> if (l.size > 1) openVersions() else { fetch(l[0].missing); Unit } }
        val c = CONSOLES.first { it.id == g.console }; checkInstalled()
        if (c.id in installed) return start(g)
        if (work != null) return say("Espera a que termine la descarga")
        next = g; go(Screen.EMU); install(c)
    }

    /** Los juegos que se guardan con otro nombre porque ya hay uno que se llama igual: su dirección y ese nombre. */
    private var apart = prefs.getString("aparte", "")!!.lines().mapNotNull { l -> l.split('\t').takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
    private suspend fun keyOf(g: Game): String {
        val k = withContext(Dispatchers.IO) { saveKey(g, games, apart, { played[it.uri]?.last ?: 0 }, ::twins) }
        if (k != g.file && g.uri !in apart) { apart = apart + (g.uri to k); keepApart() }
        return k
    }
    /** Dos archivos son una copia del mismo juego: ocupan igual y empiezan igual. De los índices de disco no se puede saber, porque muchos son idénticos. */
    private fun twins(a: Game, b: Game): Boolean {
        if (ext(a.file) in SHEETS || ext(b.file) in SHEETS) return false
        fun look(g: Game) = runCatching { val u = Uri.parse(g.uri); ctx.contentResolver.openFileDescriptor(u, "r")!!.use { it.statSize } to ctx.contentResolver.openInputStream(u)!!.use { it.head() } }.getOrNull()
        val x = look(a) ?: return true; val y = look(b) ?: return true; return x.first == y.first && x.second.contentEquals(y.second)
    }

    /** Con [all], los ajustes que se cambien jugando empiezan siendo para todos los juegos de la consola. */
    private fun start(g: Game, all: Boolean = false, tune: Boolean = false, again: Boolean = false) {
        val c = CONSOLES.first { it.id == g.console }
        // Con una copia a medias, el juego cambiaría la partida mientras se guarda o se recupera.
        if (rescue.busy.isNotEmpty()) return say("Espera a que termine la copia de seguridad", 4000)
        scope.launch {
            // Si aún se está cerrando la partida anterior, se espera a que termine de guardarse.
            var left = 30; var wait = 300
            while (true) {
                val p = gameProcess() ?: break; val how = Mark.read(PlayActivity.marker(ctx)).how
                if (how == "guardando" && wait-- > 0) { if (wait == 295) say("Guardando la partida anterior…", 4000); delay(100); continue }
                if (how != "jugando" || --left <= 0) { if (left-- < -50) break; android.os.Process.killProcess(p); delay(60) } else delay(100)
            }
            val i = Intent(ctx, PlayActivity::class.java).putExtra("console", c.id).putExtra("title", g.title).putExtra("file", g.file).putExtra("key", keyOf(g)).putExtra("uri", g.uri).putExtra("all", all).putExtra("tune", tune).putExtra("again", again)
            if (tune) i.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
            if (tune && tuning == null) return@launch // Lo han dejado mientras se cerraba.
            // Un juego en varios discos se abre con todos, para poder cambiarlos sin salir.
            if ("m3u" in c.shared) discsOf(g).let { l -> if (l.size > 1) i.putExtra("discs", l.map { it.uri }.toTypedArray()).putExtra("names", l.map { it.file }.toTypedArray()) }
            // Mientras se juega, la memoria es para el juego.
            if (host.play(i)) { covers.paused = true; covers.free() }
        }
    }

    fun activate(id: String) {
        when {
            id.startsWith("t:") -> { if (id == "t:CONSOLES") list(false) else go(Screen.valueOf(id.drop(2))); if (rich) select(id) }
            id.startsWith("b:") -> enter(id)
            id.startsWith("f:") -> select(id)
            id.startsWith("n:") -> { select(id); select(SECTIONS[section].second[0]) }
            id.startsWith("a:") -> appOf(id)?.let(::openApp)
            id.startsWith("p:") -> type(id.drop(2))
            id.startsWith("tg:") -> cloudAction(id.drop(3))
            id.startsWith("cp:") -> rescue.activate(id.drop(3))
            id.startsWith("dl:") -> load(id.drop(3))
            id.startsWith("rm:") -> room.activate(id.drop(3))
            id.startsWith("ck:") -> checkup.activate(id.drop(3))
            id.startsWith("ls:") -> listAction(id.drop(3))
            id.startsWith("tp:") -> { topic = cloud.topics.find { "tp:${it.id}" == id }; memory.remove(Screen.TOPIC); go(Screen.TOPIC); select(topic?.let(cloud::consoleOf)?.let { "tc:${CONSOLES.indexOf(it)}" } ?: "tc:none") }
            id.startsWith("tc:") -> { val t = topic; if (t != null) cloud.assign(t, id.drop(3).toIntOrNull()?.let(CONSOLES::get)); go(Screen.TOPICS) }
            id.startsWith("g:") -> gameOf(id)?.let(::openGame)
            id.startsWith("v:") -> versionOf(id)?.let(::choose)
            id.startsWith("c:") -> { select(id); openConsole() }
            id.startsWith("e:") -> { ci = id.drop(2).toInt(); emuFrom = Screen.EMUS; go(Screen.EMU) }
            id.startsWith("s:") -> cycle(id.drop(2), 1)
            id == "k:del" -> write(query.dropLast(1))
            id.startsWith("k:") -> if (query.length < 24) write(query + id.drop(2))
            id == "x:find" -> openSearch(true)
            id == "x:none" -> game?.let { g -> scope.launch { covers.remove(g); say("Carátula quitada"); go(Screen.GAME); select("cover") } }
            id.startsWith("x:") -> (if (screen == Screen.SEARCH) found else shownChoices()).getOrNull(id.drop(2).toInt())?.let(::useCover)
            else -> when (id) {
                "install" -> install(console)
                "oldcore" -> swapCore(console)
                "allcores" -> missingCores().let { l -> if (l.isEmpty()) say("Ya están todos instalados") else busy { getCores(l); say("Emuladores listos") } }
                "updall" -> updateAll()
                "credits" -> go(Screen.CREDITS)
                "show" -> cycle("cloud", 1)
                "lang" -> cycle("lang", 1)
                "lists" -> { memory.remove(Screen.LISTS); go(Screen.LISTS) }
                "appsort" -> cycle("apps", 1)
                "apphid" -> cycle("hidden", 1)
                "consoles", "later" -> list(false)
                "skip" -> afterWelcome()
                "w:random" -> random(titles)
                "w:favs" -> go(Screen.FAVS)
                "w:update" -> openUpdate()
                "w:down", "loads" -> openLoads()
                "room" -> { careFrom = careOr(); memory.remove(Screen.ROOM); room.open(); go(Screen.ROOM) }
                "check" -> { memory.remove(Screen.CHECK); go(Screen.CHECK) }
                "cloud" -> { careFrom = careOr(); openCloud() }
                "topics" -> { page = 0; memory.remove(Screen.TOPICS); go(Screen.TOPICS) }
                "drop" -> drop()
                "update" -> if (release != null) openUpdate() else { say("Buscando versiones nuevas…"); scope.launch { look(true); if (release != null && screen == Screen.SETTINGS) openUpdate() } }
                "doupdate" -> update()
                "search" -> openSearch()
                "quick" -> openQuick()
                "emus" -> { careFrom = careOr(); go(Screen.EMUS) }
                "copy" -> { careFrom = careOr(); memory.remove(Screen.COPY); go(Screen.COPY); rescue.open() }
                "options" -> openOptions()
                "bios" -> pickBios()
                "sethome" -> askHome()
                "sys" -> host.open(Intent(AndroidSettings.ACTION_SETTINGS))
                "q:wifi" -> host.open(device.wifiIntent())
                "q:bt" -> host.open(Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS))
                "q:air" -> host.open(Intent(AndroidSettings.ACTION_AIRPLANE_MODE_SETTINGS))
                "q:vol" -> device.changeVolume(if (device.volume > 0) 0f else .5f)
                "q:bri" -> dim(if (device.brightness > .95f) .4f else 1f)
                "aopen" -> app?.let(::openApp)
                "ahide" -> app?.let { hidden = toggle(hidden, "hidden", it.id); say(if (it.id in hidden) "${it.name} ya no sale en Apps" else "${it.name} vuelve a salir en Apps") }
                "ainfo" -> app?.let { host.open(device.infoIntent(it.pkg)) }
                "adel" -> app?.let { host.open(device.removeIntent(it.pkg)) }
                "folder" -> host.pickFolder()
                "rescan" -> refresh(true)
                "play" -> game?.let(::play)
                "fav" -> game?.let(::favourite)
                "versions" -> openVersions()
                "cover" -> pickCover()
                "covers" -> { say(if (option("covers") == 1) "Activa antes la descarga de carátulas" else if (!device.online) "No hay conexión a internet" else "Buscando carátulas…"); scope.launch { covers.again(games, console.id) } }
                "back" -> back()
                "mkdir" -> makeFolder()
            }
        }
    }

    private fun makeFolder() {
        val f = folder ?: return host.pickFolder(); val c = console
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { Library(ctx.contentResolver, Uri.parse(f)).ensureFolder(c) } }
                .onSuccess { say("Carpeta $it lista. Copia ahí tus juegos") }
                .onFailure { say("No se pudo crear la carpeta") }
        }
    }

    private fun back() {
        when (screen) {
            Screen.GAME -> go(from)
            Screen.VERSIONS -> { val f = versionsFrom; leaveVersions(); if (f == Screen.GAME && game?.let(::choosy) == true) select("versions") }
            Screen.COVER -> { lookJob?.cancel(); go(Screen.GAME); select("cover") }
            Screen.EMU -> if (next != null) { next = null; go(Screen.GAME); select("play") } else { val i = ci; go(emuFrom); if (emuFrom == Screen.EMUS) select("e:$i") }
            Screen.OPTIONS -> { val i = ci; go(optionsFrom); if (optionsFrom == Screen.EMU || optionsFrom == Screen.EMUS) select(if (optionsFrom == Screen.EMU) "options" else "e:$i") }
            Screen.LIBRARY, Screen.EMPTY -> list(true)
            Screen.CONSOLES -> if (inside) list(false) else go(Screen.HOME)
            Screen.CREDITS, Screen.CHECK -> go(Screen.SETTINGS)
            Screen.LISTS -> { go(Screen.GAME); select("lists") }
            Screen.EMUS, Screen.CLOUD, Screen.COPY -> go(careFrom)
            Screen.LOADS -> go(loadsFrom)
            Screen.ROOM -> if (!room.back()) go(careFrom)
            Screen.PASS -> if (secret.isNotEmpty()) secret = secret.dropLast(1) else go(Screen.CLOUD)
            Screen.TOPICS -> openCloud()
            Screen.TOPIC -> go(Screen.TOPICS)
            Screen.QUICK -> closeQuick()
            Screen.UPDATE -> go(updateFrom)
            Screen.APP -> go(appFrom)
            Screen.ASKHOME -> go(Screen.CONSOLES)
            Screen.SEARCH -> if (query.isNotEmpty()) { sel = "k:del"; write(query.dropLast(1)) } else if (label != null) { label = null; go(Screen.LISTS) } else { naming = false; go(searchFrom); land(Screen.SEARCH) }
            Screen.HOME, Screen.WELCOME -> {}
            Screen.SETTINGS -> if (sel in SECTIONS[section].second) select("n:$section") else go(Screen.HOME)
            else -> go(Screen.HOME)
        }
    }

    private fun side(d: Int) {
        if (screen == Screen.COVER) { if (pages() > 1) { page = (page + d + pages()) % pages(); select("x:0") } }
        else if (screen == Screen.TOPICS) { if (topicPages() > 1) { page = (page + d + topicPages()) % topicPages(); fixSelection() } }
        else if (screen == Screen.PASS) nextCase(d)
        else if (screen == Screen.LIBRARY) {
            val with = BRANDS.flatMap { it.consoles }.filter { ready(CONSOLES[it]) }; if (with.size < 2) return
            pass(); ci = with[(with.indexOf(ci) + d + with.size) % with.size]; lastIn[brand] = ci; memory.remove(Screen.LIBRARY); go(Screen.LIBRARY)
        } else if (screen.tab != null) {
            val t = Screen.tabs; activate("t:" + t[(t.indexOf(screen) + d + t.size) % t.size].name)
        }
    }

    fun press(k: Key) {
        // Con el sorteo en marcha, cualquier botón va directo al resultado.
        if (roll != null) return endRoll()
        if (tuning != null) { if (k == Key.B) stopTuning(); return }
        if (k != Key.A && k != Key.X) sure = "" to 0L
        val before = sel; val was = screen; val place = board?.place; val same = listOf(device.volume, device.brightness, options, ci)
        act(k)
        if (rich && k <= Key.RIGHT && sel == before && screen == was && same == listOf(device.volume, device.brightness, options, ci)) bump = Nudge(k.name, ++nudges)
        if (option("sound") == 0 && (sel != before || screen != was || board?.place != place)) device.click()
    }

    private fun act(k: Key) {
        if (screen == Screen.OPTIONS && board?.press(k) == true) return
        when (k) {
            Key.UP -> move(0, -1); Key.DOWN -> move(0, 1); Key.LEFT -> move(-1, 0); Key.RIGHT -> move(1, 0)
            Key.A -> if (rich && sel == "t:" + screen.name) move(0, 1) else activate(sel)
            Key.B -> back()
            Key.L -> side(-1); Key.R -> side(1)
            Key.X -> if (screen == Screen.VERSIONS) drop() else if (screen == Screen.COPY) rescue.drop(sel) else if (screen == Screen.LOADS) unload(sel) else if (screen == Screen.ROOM) drop() else if (screen == Screen.LISTS) dropList() else if (screen == Screen.LIBRARY) cycle("games", 1) else if (screen == Screen.APPS) { cycle("apps", 1); say("Apps " + SETTINGS.first { it.id == "apps" }.options[option("apps")].lowercase()) } else if (screen == Screen.HOME || screen == Screen.FAVS) openSearch() else if (screen == Screen.CONSOLES) { if (inside) openCore() else random(shownConsoles().flatMap { hereOf(CONSOLES[it]) }.ifEmpty { titles }) }
            Key.L2 -> letter(-1); Key.R2 -> letter(1)
            Key.Y -> if (screen == Screen.LISTS) listAt(sel)?.takeIf { it in lists }?.let(::openLabel) else if (screen == Screen.EMUS) { if (sel.startsWith("e:")) openCore(sel.drop(2).toInt()) } else if (screen == Screen.CONSOLES) { if (cloudy) cycle("cloud", 1) } else appOf(sel)?.let(::appMenu) ?: (gameOf(sel) ?: game.takeIf { screen == Screen.GAME || screen == Screen.LIBRARY || screen == Screen.VERSIONS })?.let(::favourite)
            Key.START -> if (screen == Screen.QUICK) closeQuick() else if (screen != Screen.WELCOME && screen != Screen.ASKHOME) openQuick()
            Key.SELECT -> goHome()
        }
    }
}
