package app.cartucho

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.JsonToken
import android.util.LruCache
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Estante del archivo de carátulas de Libretro (github.com/libretro-thumbnails) donde se busca cada consola, por orden. */
private val SHELVES = mapOf(
    "nes" to listOf("Nintendo_-_Nintendo_Entertainment_System", "Nintendo_-_Family_Computer_Disk_System"),
    "gb" to listOf("Nintendo_-_Game_Boy", "Nintendo_-_Game_Boy_Color"), "gbc" to listOf("Nintendo_-_Game_Boy_Color", "Nintendo_-_Game_Boy"),
    "gba" to listOf("Nintendo_-_Game_Boy_Advance"), "psp" to listOf("Sony_-_PlayStation_Portable"),
    "snes" to listOf("Nintendo_-_Super_Nintendo_Entertainment_System", "Nintendo_-_Satellaview"),
    "md" to listOf("Sega_-_Mega_Drive_-_Genesis"), "sms" to listOf("Sega_-_Master_System_-_Mark_III"),
    "gg" to listOf("Sega_-_Game_Gear", "Sega_-_Master_System_-_Mark_III"), "arcade" to listOf("FBNeo_-_Arcade_Games", "MAME"),
    "vb" to listOf("Nintendo_-_Virtual_Boy"), "n64" to listOf("Nintendo_-_Nintendo_64"), "ps1" to listOf("Sony_-_PlayStation"),
    "dc" to listOf("Sega_-_Dreamcast"), "gc" to listOf("Nintendo_-_GameCube", "Nintendo_-_Wii"), "ps2" to listOf("Sony_-_PlayStation_2"),
    "nds" to listOf("Nintendo_-_Nintendo_DS", "Nintendo_-_Nintendo_DSi"), "3ds" to listOf("Nintendo_-_Nintendo_3DS", "Nintendo_-_Nintendo_3DS_Digital"),
    "sg" to listOf("Sega_-_SG-1000"), "s32x" to listOf("Sega_-_32X"), "pce" to listOf("NEC_-_PC_Engine_-_TurboGrafx_16", "NEC_-_PC_Engine_SuperGrafx"),
    "ngp" to listOf("SNK_-_Neo_Geo_Pocket_Color", "SNK_-_Neo_Geo_Pocket"), "ws" to listOf("Bandai_-_WonderSwan_Color", "Bandai_-_WonderSwan"),
    "a26" to listOf("Atari_-_2600"), "a52" to listOf("Atari_-_5200"), "a78" to listOf("Atari_-_7800"), "lynx" to listOf("Atari_-_Lynx"),
    "naomi" to listOf("Sega_-_Naomi", "Atomiswave", "Sega_-_Naomi_2"),
    "sat" to listOf("Sega_-_Saturn"), "mcd" to listOf("Sega_-_Mega-CD_-_Sega_CD"), "pcecd" to listOf("NEC_-_PC_Engine_CD_-_TurboGrafx-CD"), "ngcd" to listOf("SNK_-_Neo_Geo_CD"), "3do" to listOf("The_3DO_Company_-_3DO"),
    "jag" to listOf("Atari_-_Jaguar"), "cv" to listOf("Coleco_-_ColecoVision"), "chf" to listOf("Fairchild_-_Channel_F"), "o2" to listOf("Magnavox_-_Odyssey2"), "intv" to listOf("Mattel_-_Intellivision"),
    "vec" to listOf("GCE_-_Vectrex"), "sv" to listOf("Watara_-_Supervision"), "gw" to listOf("Handheld_Electronic_Game"), "mini" to listOf("Nintendo_-_Pokemon_Mini"),
    "zx" to listOf("Sinclair_-_ZX_Spectrum"), "zx81" to listOf("Sinclair_-_ZX_81"), "cpc" to listOf("Amstrad_-_CPC"), "c64" to listOf("Commodore_-_64"), "msx" to listOf("Microsoft_-_MSX", "Microsoft_-_MSX2"), "amiga" to listOf("Commodore_-_Amiga"), "x68k" to listOf("Sharp_-_X68000"), // La de GX4000 está vacía.
    "uze" to emptyList(), // Nadie las ha reunido.
)

/** Una imagen del archivo: la caja del juego o, si no la hay, su pantalla de título. */
data class Choice(val shelf: String, val name: String, val box: Boolean = true) {
    val url get() = "https://raw.githubusercontent.com/libretro-thumbnails/$shelf/master/${if (box) BOX else TITLE}/"
}
private const val BOX = "Named_Boxarts"
private const val TITLE = "Named_Titles"
private const val DAY = 86_400_000L
/** Día en que se hicieron las listas que van dentro de la app: 22 de diciembre de 2026. */
private const val LISTED = 1_797_897_600_000L
/** Lado mayor con el que se guardan, en píxeles. */
private const val SIDE = 600
/** Espacio que siempre se deja libre en la consola. */
private const val ROOM = 300_000_000L
/** Fallos seguidos con los que se da por hecho que el servidor no responde. */
private const val GIVE_UP = 6
/** Ha llegado algo que no es una imagen; por ejemplo, la página de entrada de un wifi público. */
private class Unreadable : IOException("no es una imagen")

/** Nombre con el que se guarda la carátula de un juego. */
internal fun coverKey(console: String, file: String): String {
    val h = MessageDigest.getInstance("SHA-1").digest(file.toByteArray()); val s = StringBuilder(console.length + 21).append(console).append('/')
    for (i in 0 until 10) { val b = h[i].toInt() and 255; s.append(HEX[b shr 4]).append(HEX[b and 15]) }
    return s.toString()
}
private const val HEX = "0123456789abcdef"

/** Imagen lista para dibujar, con una copia diminuta que, ampliada, sirve de fondo borroso. */
class Art(val bitmap: Bitmap) {
    init { bitmap.setHasMipMap(true) }
    val full: ImageBitmap = bitmap.asImageBitmap()
    val tiny: ImageBitmap by lazy { Bitmap.createScaledBitmap(bitmap, 6, 6, true).asImageBitmap() }
    val ratio = bitmap.width.toFloat() / bitmap.height
    /** Deja hecho fuera de la pantalla todo lo que se pueda, para que al dibujarla no haya que esperar. */
    fun prepare() { tiny; bitmap.prepareToDraw() }
}

/** Para lo que se está viendo. */
private const val FRONT = 6
private val QUICK = java.util.concurrent.Executors.newFixedThreadPool(FRONT) { r -> Thread(r, "caratulas a la vista") }.asCoroutineDispatcher()
/** Hilos con la prioridad más baja, para que los menús vayan igual de finos mientras se descarga. */
private val QUIET = java.util.concurrent.Executors.newFixedThreadPool(3) { r -> Thread({ android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND + 5); r.run() }, "caratulas") }.asCoroutineDispatcher()

/**
 * Carátulas de los juegos. Las busca en internet por el nombre del archivo, las descarga en segundo plano
 * y las guarda dentro de la app: en la carpeta de juegos no escribe nunca.
 */
class Covers(private val ctx: Context, private val scope: CoroutineScope) {
    private val conn = ctx.getSystemService(ConnectivityManager::class.java)
    private val dir = File(ctx.noBackupFilesDir, "caratulas").apply { mkdirs() }
    private val lists = File(dir, "listas").apply { mkdirs() }
    private val noneFile = File(dir, "sin.tsv")

    /** Carátulas guardadas; el número cambia cuando se cambia la imagen. */
    private val have = mutableStateMapOf<String, Int>()
    /** Juegos sin carátula y cuándo se buscó: 0 si la quitó el usuario. */
    private val none = HashMap<String, Long>()
    private val memory = object : LruCache<String, Art>((Runtime.getRuntime().maxMemory() / 8).toInt()) { override fun sizeOf(k: String, a: Art) = a.bitmap.byteCount }

    /** Juegos sin carátula que están en pantalla o a punto de estarlo, en el orden en que aparecieron, y en cuántos sitios. */
    private class Seen(val game: Game, var places: Int)
    private val seen = LinkedHashMap<String, Seen>()
    private val rest = ArrayDeque<Game>()
    private val running = HashSet<String>()
    /** Las que han fallado: cuántas veces y a partir de cuándo se vuelve a probar. */
    private class Retry(val times: Int, val at: Long)
    private val retries = HashMap<String, Retry>()
    /** Las que se ven tienen sus propias descargas, para no esperar a que acaben las del resto de la colección. */
    private var fronts = emptyList<Job>()
    private var jobs = emptyList<Job>()
    private var retry: Job? = null
    /** Fallos seguidos, de cualquier carátula. */
    @Volatile private var fails = 0
    @Volatile private var told = 0L
    private var ready = false

    /** Al volver internet, o al pasar de datos móviles a wifi, sigue con las que faltaban. */
    private var last = Link.NONE
    private val network = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) { scope.launch { val l = link(); if (l != last) { last = l; fails = 0; synchronized(this@Covers) { retries.clear() }; kick() } } }
        override fun onLost(n: Network) { scope.launch { last = link() } }
    }
    init { System.setProperty("http.maxConnections", "10"); conn.registerDefaultNetworkCallback(network); scope.coroutineContext.job.invokeOnCompletion { conn.unregisterNetworkCallback(network) } }

    var on = true; set(v) { field = v; if (v) kick() }
    /** Mientras se juega no se descarga nada. */
    var paused = false; set(v) { field = v; if (!v) kick() }
    /** Cuántas quedan por mirar mientras se está descargando; 0 si no hay nada en marcha. */
    var left by mutableIntStateOf(0); private set
    /** Cuántos juegos de la biblioteca tienen carátula. */
    var got by mutableIntStateOf(0); private set
    /** Lo que ocupan todas las carátulas guardadas; -1 si aún no se ha mirado. */
    var bytes by mutableLongStateOf(-1); private set
    /** Por qué está parado, para contarlo en Ajustes. */
    var trouble by mutableStateOf(""); private set

    fun key(g: Game) = coverKey(g.console, g.name)
    private fun file(k: String) = File(dir, "$k.webp")
    /** Número de la imagen guardada, o null si no tiene. */
    fun version(k: String) = have[k]

    /** Lee lo que ya está guardado. Se llama una vez, antes de nada. */
    suspend fun open() {
        val marks = withContext(Dispatchers.IO) {
            val s = dir.listFiles { f -> f.isDirectory && f != lists }.orEmpty().flatMap { d -> d.list().orEmpty().filter { it.endsWith(".webp") }.map { d.name + "/" + it.removeSuffix(".webp") } }
            val all = s.associateWith { 0 }; androidx.compose.runtime.snapshots.Snapshot.withMutableSnapshot { have.putAll(all) }
            runCatching { noneFile.readLines() }.getOrDefault(emptyList()).mapNotNull { l -> l.split('\t').takeIf { it.size == 2 }?.let { it[0] to (it[1].toLongOrNull() ?: 1) } }
        }
        synchronized(this) { none.putAll(marks) }; ready = true
    }

    /** Suma lo que ocupan. Con miles tarda un poco, así que se hace después de enseñar los juegos. */
    suspend fun weigh() { bytes = withContext(Dispatchers.IO) { dir.listFiles { f -> f.isDirectory && f != lists }.orEmpty().sumOf { d -> d.listFiles().orEmpty().sumOf { it.length() } } } }

    /** Pone en cola los juegos que no tienen, empezando por la consola [first]. */
    suspend fun sync(games: List<Game>, first: String) {
        if (!ready) return
        val had = have.toMap()
        val (n, l) = withContext(Dispatchers.Default) {
            val without = games.filter { key(it) !in had }
            games.size - without.size to without.filter { !given(key(it)) }.sortedBy { if (it.console == first) 0 else 1 + CONSOLES.indexOfFirst { c -> c.id == it.console } }
        }
        got = n
        synchronized(this) { rest.clear(); rest.addAll(l) }; kick()
    }

    /** Ya se buscó hace poco y no la hay, o el usuario no quiere que tenga. */
    @Synchronized private fun given(k: String) = none[k]?.let { it == 0L || System.currentTimeMillis() - it < 30 * DAY } ?: false

    /** Suelta todo lo que se puede volver a leer: al abrir un juego, para dejarle la memoria. */
    fun free() { memory.evictAll(); shelved.evictAll() }

    /** Se acaba de entrar en una consola: prepara su lista antes de que haga falta. */
    fun prepare(c: Console, l: List<Game>) { if (ready && on) scope.launch(QUIET) { if (l.any { missing(key(it)) }) runCatching { SHELVES.getValue(c.id).forEach { shelf(it, true).prepare() } } } }

    /** Este juego está en pantalla: pasa delante de los demás hasta que se llame a [leave]. */
    fun want(g: Game) {
        val k = key(g); if (k in have) return
        synchronized(this) { seen.getOrPut(k) { Seen(g, 0) }.places++ }; kick()
    }
    fun leave(g: Game) { val k = key(g); synchronized(this) { seen[k]?.let { if (--it.places <= 0) seen.remove(k) } } }

    /** Quita las guardadas, menos las de [keep], y dice cuánto ocupaban. Al volver a ver esos juegos, se descargan otra vez. */
    suspend fun wipe(keep: Collection<Game>): Long {
        val k = keep.mapTo(HashSet(), ::key); val l = have.keys.filter { it !in k }; l.forEach { have.remove(it); memory.remove(it) }
        val n = withContext(Dispatchers.IO) { l.sumOf { x -> file(x).let { f -> f.length().takeIf { f.delete() } ?: 0L } } }
        bytes = (bytes - n).coerceAtLeast(0); return n
    }

    /** Vuelve a buscar las que no se encontraron, con las listas recién descargadas. */
    suspend fun again(games: List<Game>, first: String) {
        synchronized(this) { none.entries.removeAll { it.value != 0L }; retries.clear(); fresh = System.currentTimeMillis() - DAY; tried.clear(); shelved.evictAll() }
        withContext(Dispatchers.IO) { saveNone() }; fails = 0; trouble = ""; sync(games, first)
    }

    /** Han cambiado los nombres con los que se buscan: las que no se encontraron se vuelven a mirar cuando toque. */
    suspend fun forget() {
        synchronized(this) { if (!none.entries.removeAll { it.value != 0L }) return }
        withContext(Dispatchers.IO) { saveNone() }; kick()
    }

    // ---- Descarga ----

    private enum class Link { NONE, PAID, FREE }
    /** Los datos del móvil solo se usan para lo que se está viendo; la colección entera, con wifi. */
    private fun link(): Link {
        val c = conn.activeNetwork?.let(conn::getNetworkCapabilities) ?: return Link.NONE
        return if (!c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) Link.NONE else if (c.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) Link.FREE else Link.PAID
    }

    private fun missing(k: String) = k !in have && k !in running && !given(k)
    private fun wait(k: String) = (retries[k]?.at ?: 0) - System.currentTimeMillis()
    @Synchronized private fun nextSeen(): Game? = seen.entries.firstOrNull { (k, _) -> missing(k) && wait(k) <= 0 }?.let { running += it.key; it.value.game }
    /** Cuánto falta para volver a probar alguna de las que se ven; null si no queda ninguna. */
    @Synchronized private fun waitSeen(): Long? = seen.keys.filter(::missing).minOfOrNull(::wait)
    @Synchronized private fun nextRest(): Game? {
        repeat(rest.size) {
            val g = rest.removeFirst(); val k = key(g)
            if (missing(k)) { if (wait(k) <= 0) { running += k; return g }; rest.addLast(g) }
        }
        return null
    }
    @Synchronized private fun size() = rest.size + running.size

    /** Pone en marcha las descargas que hagan falta y se puedan hacer. */
    fun kick() {
        if (!ready || !on || paused || fronts.count { it.isActive } == FRONT && jobs.any { it.isActive }) return
        val l = link(); if (l == Link.NONE) return
        if (dir.usableSpace < ROOM) { trouble = "No queda espacio en la consola"; return }
        if (waitSeen() != null) {
            fronts = fronts.filter { it.isActive }
            fronts = fronts + List(FRONT - fronts.size) { scope.launch(QUICK) { look() }.also { j -> scope.launch { j.join(); if (waitSeen() != null) kick() } } }
        }
        if (l != Link.FREE || jobs.any { it.isActive } || synchronized(this) { rest.isEmpty() }) return
        retry?.cancel()
        jobs = List(3) { scope.launch(QUIET) { work() } }
        scope.launch { jobs.forEach { it.join() }; left = 0; if (synchronized(this@Covers) { rest.isNotEmpty() } && !paused && on) later() }
    }
    /** Si el servidor falla, el resto de la colección se prueba otra vez cada vez más tarde. */
    private fun later() { retry?.cancel(); retry = scope.launch { delay(minOf(10_000L shl (fails / GIVE_UP).coerceAtMost(8), 1_800_000)); retry = null; kick() } }

    /** Descarga las que se están viendo. Si alguna falla, la vuelve a probar a los pocos segundos mientras siga en pantalla. */
    private suspend fun look() {
        while (on && !paused && link() != Link.NONE && dir.usableSpace >= ROOM) {
            val g = nextSeen()
            if (g != null) get(g) else delay((waitSeen() ?: return).coerceIn(50, 2000))
        }
    }

    /** Descarga la colección entera, en segundo plano. */
    private suspend fun work() {
        while (on && !paused && link() == Link.FREE && dir.usableSpace >= ROOM) {
            // Mientras falte alguna de las que se ven, toda la conexión es para ellas.
            if ((waitSeen() ?: 1) <= 0) { delay(150); continue }
            val g = nextRest() ?: return
            val t = System.currentTimeMillis(); if (t - told > 800) { told = t; left = size() }
            if (!get(g) && fails >= GIVE_UP) return
        }
    }

    /** Busca una carátula y la guarda. Falso si ha fallado internet; un fallo suelto no detiene a las demás. */
    private suspend fun get(g: Game): Boolean {
        val k = key(g)
        try {
            val art = find(g)?.let { fetch(it) }
            if (art == null) mark(k, System.currentTimeMillis()) else store(k, art, !g.remote)
            synchronized(this) { retries.remove(k) }; fails = 0; trouble = ""; return true
        } catch (e: IOException) {
            android.util.Log.w("Cartucho", "carátula de ${g.file}: $e")
            val n = synchronized(this) {
                val n = (retries[k]?.times ?: 0) + 1
                retries[k] = Retry(n, System.currentTimeMillis() + (2000L shl (n - 1).coerceAtMost(5)))
                fails++; if (rest.none { it.uri == g.uri }) rest.addLast(g); n
            }
            if (e is Unreadable && n >= 3) mark(k, System.currentTimeMillis())
            if (fails >= GIVE_UP && link() != Link.NONE) trouble = "El servidor de carátulas no responde. Lo intentaremos más tarde"
            return false
        } finally { synchronized(this) { running.remove(k) } }
    }

    /** [here]: el juego está en la consola, y no solo en Telegram. */
    private suspend fun store(k: String, a: Art, here: Boolean) {
        val f = file(k); f.parentFile!!.mkdirs(); val part = File(f.path + ".parte")
        @Suppress("DEPRECATION") part.outputStream().use { a.bitmap.compress(Bitmap.CompressFormat.WEBP, 82, it) }
        val more = part.length() - f.length(); if (!part.renameTo(f)) throw IOException("no se pudo guardar")
        withContext(Dispatchers.Main) {
            val v = (have[k] ?: -1) + 1
            have[k] = v; if (v == 0 && here) got++; if (bytes >= 0) bytes += more
        }
    }

    @Synchronized private fun mark(k: String, t: Long) { none[k] = t; noneFile.appendText("$k\t$t\n") }
    @Synchronized private fun saveNone() = noneFile.writeText(none.entries.joinToString("") { "${it.key}\t${it.value}\n" })

    // ---- Búsqueda ----

    /** Preparar una lista cuesta, y la consola que se está viendo no suele ser la que se descarga por detrás: caben las de las dos. */
    private val shelved = LruCache<String, Catalog>(12)
    private val locks = HashMap<String, Mutex>()
    /** Las listas anteriores a este momento se vuelven a descargar. */
    private var fresh = System.currentTimeMillis() - 30 * DAY

    /** Listas que ya se ha intentado renovar: GitHub solo deja pedir unas pocas por hora. */
    private val tried = HashSet<String>()

    /** Los nombres de un estante. Las listas van dentro de la app y se renuevan una vez al mes; si no se puede, valen las que hay. */
    private suspend fun shelf(id: String, box: Boolean): Catalog {
        val n = id + if (box) "" else ".titulos"
        return shelved.get(n) ?: synchronized(locks) { locks.getOrPut(n) { Mutex() } }.withLock { shelved.get(n) ?: run {
            val f = File(lists, "$n.txt")
            if (maxOf(f.lastModified(), LISTED) < fresh && synchronized(this) { tried.add(n) }) try {
                val names = Web.json("https://api.github.com/repos/libretro-thumbnails/$id/git/trees/master:${if (box) BOX else TITLE}") { r -> names(r) }
                if (names.isEmpty()) throw IOException("lista vacía")
                val part = File(f.path + ".parte"); part.writeText(names.joinToString("\n")); part.renameTo(f)
            } catch (e: IOException) { android.util.Log.w("Cartucho", "lista $n: $e") }
            Catalog((if (f.exists()) f.inputStream() else ctx.assets.open("listas/$n.txt")).bufferedReader().useLines { l -> l.filter { it.isNotEmpty() }.toList() }).also { shelved.put(n, it) }
        } }
    }

    private fun names(r: android.util.JsonReader): List<String> {
        val out = ArrayList<String>(); r.beginObject()
        while (r.hasNext()) if (r.nextName() == "tree" && r.peek() == JsonToken.BEGIN_ARRAY) {
            r.beginArray()
            while (r.hasNext()) { r.beginObject(); while (r.hasNext()) if (r.nextName() == "path") r.nextString().let { if (it.endsWith(".png")) out += it.dropLast(4) } else r.skipValue(); r.endObject() }
            r.endArray()
        } else r.skipValue()
        r.endObject(); return out
    }

    private fun shelvesOf(g: Game) = SHELVES.getValue(g.console).let { l ->
        // Los juegos de disquete de Famicom y los de Wii comparten consola con otros, pero tienen su propio estante.
        if (g.file.endsWith(".fds", true) || g.uri.contains("fds%2F", true) || g.file.endsWith(".wbfs", true) || g.file.endsWith(".bs", true)) l.reversed() else l
    }
    private fun namesOf(g: Game) = if (g.console in WHOLE) Arcade.names(g.file).ifEmpty { listOf(g.title) } else listOf(labelOf(g.name, g.console).let { n -> if (n.substringAfterLast('.', "").lowercase() in EXTENSIONS) n.substringBeforeLast('.') else n })

    /** La carátula de un juego: primero la del mismo nombre, luego una casi igual y, si no, su pantalla de título. */
    private suspend fun find(g: Game): Choice? {
        val names = namesOf(g); val l = shelvesOf(g)
        for (s in l) names.firstNotNullOfOrNull { shelf(s, true).same(it) }?.let { return Choice(s, it) }
        for (s in l) names.firstNotNullOfOrNull { shelf(s, true).near(it) }?.let { return Choice(s, it) }
        for (s in l) names.firstNotNullOfOrNull { shelf(s, false).same(it) }?.let { return Choice(s, it, false) }
        return null
    }

    private suspend fun fetch(c: Choice): Art? {
        var name = c.name + ".png"
        repeat(4) {
            val b = Web.bytes(c.url + Uri.encode(name)) ?: return null
            // Algunas son solo un texto con el nombre de otra carátula igual.
            if (b.size > 300) return Art(decode(b) ?: throw Unreadable())
            name = b.decodeToString().trim().substringAfterLast('/'); if (!name.endsWith(".png")) return null
        }
        return null
    }

    private fun decode(b: ByteArray): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(b, 0, b.size, o)
        val big = maxOf(o.outWidth, o.outHeight); if (big <= 0) return null
        var s = 1; while (big / (s * 2) >= SIDE) s *= 2
        val x = BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = s }) ?: return null
        val q = SIDE.toFloat() / maxOf(x.width, x.height); if (q >= 1) return x
        return Bitmap.createScaledBitmap(x, (x.width * q).toInt().coerceAtLeast(1), (x.height * q).toInt().coerceAtLeast(1), true)
    }

    // ---- Lo que usan las pantallas ----

    /** Las que ya están en memoria. [cut] es cuánto se pueden encoger (ver [cutFor]); si está una más grande, también vale. */
    fun cached(k: String, v: Int, cut: Int): Art? { var c = 1; while (c <= cut) { memory.get("$k#$v#$c")?.let { return it }; c *= 2 }; return null }
    suspend fun load(k: String, v: Int, cut: Int): Art? = cached(k, v, cut) ?: withContext(Dispatchers.IO) {
        BitmapFactory.decodeFile(file(k).path, BitmapFactory.Options().apply { inSampleSize = cut })?.let(::Art)?.also(Art::prepare)
    }.also { a ->
        if (a != null) memory.put("$k#$v#$cut", a)
        // El archivo está roto (se apagó la consola mientras se guardaba, por ejemplo): se descarga otra vez.
        else if (have[k] == v) { have.remove(k); got--; withContext(Dispatchers.IO) { file(k).delete() } }
    }
    /** Deja en memoria las de unos juegos que pronto se van a ver. */
    suspend fun warm(l: List<Game>, cut: Int) = l.forEach { g -> val k = key(g); have[k]?.let { load(k, it, cut) } }

    fun cached(c: Choice): Art? = memory.get(c.toString())
    suspend fun preview(c: Choice): Art? = cached(c) ?: withContext(Dispatchers.IO) { runCatching { fetch(c) }.getOrNull() }?.also { memory.put(c.toString(), it) }

    /** Las que más se parecen a un juego, para elegir otra. */
    suspend fun similar(g: Game): List<Choice> = withContext(Dispatchers.IO) {
        val names = namesOf(g); val l = shelvesOf(g); val out = LinkedHashSet<Choice>()
        for (s in l) names.firstNotNullOfOrNull { shelf(s, true).same(it) }?.let { out += Choice(s, it) }
        for (s in l) shelf(s, true).similar(names[0], if (s == l[0]) 24 else 6).forEach { out += Choice(s, it) }
        for (s in l) names.firstNotNullOfOrNull { shelf(s, false).same(it) }?.let { out += Choice(s, it, false) }
        out.toList()
    }
    /** Las que contienen lo que se ha escrito. */
    suspend fun containing(g: Game, q: String, max: Int): List<Choice> = withContext(Dispatchers.IO) { shelvesOf(g).flatMap { s -> shelf(s, true).containing(q, max).map { Choice(s, it) } }.take(max) }

    suspend fun choose(g: Game, c: Choice) {
        val a = preview(c) ?: throw IOException("sin imagen"); val k = key(g)
        withContext(Dispatchers.IO) { store(k, a, !g.remote); if (synchronized(this@Covers) { none.remove(k) } != null) saveNone() }
    }
    /** Un juego pasa a conocerse por otro nombre: si [to] aún no tiene carátula, se queda con la que tenía. */
    suspend fun hand(from: Game, to: Game) {
        val a = key(from); val b = key(to); if (a == b || a !in have || b in have) return
        if (withContext(Dispatchers.IO) { file(b).parentFile!!.mkdirs(); file(a).renameTo(file(b)) }) { have.remove(a); have[b] = 0 }
    }
    suspend fun remove(g: Game) { val k = key(g); if (have.remove(k) != null && !g.remote) got--; val less = withContext(Dispatchers.IO) { val f = file(k); f.length().also { f.delete(); mark(k, 0) } }; if (bytes >= 0) bytes -= less }

    private companion object { val EXTENSIONS = CONSOLES.flatMap { it.own + it.shared }.toSet() }
}
