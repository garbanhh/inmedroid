package app.cartucho

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract as DC
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Los juegos que el usuario guarda en un grupo de Telegram: los enseña y descarga los que elija.
 * En el grupo solo lee (ver [ALLOWED]). Deja elegir los grupos que creó o administra, y los privados de hasta [FRIENDS] personas
 * en los que está (ver [standing]): nunca los públicos, los canales de otros ni los grandes.
 * Hay uno para toda la app, porque TDLib no admite dos a la vez y las descargas siguen aunque Android rehaga la pantalla.
 */
class Telegram private constructor(private val ctx: Context) {
    enum class Link { NONE, STARTING, QR, PASSWORD, READY, LOST }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    // Aquí está la sesión: fuera de las copias de seguridad de Android.
    private val dir = File(ctx.noBackupFilesDir, "telegram")
    private val stateFile = File(dir, "conexion.json")
    private val listFile = File(dir, "lista.tsv")
    /** Los juegos que salieron de esa lista, ya con su título y por orden. */
    private val doneFile = File(dir, "preparada.tsv")
    private val gotFile = File(dir, "bajados.tsv")
    /** Lo que se hizo con cada archivo del tema de las BIOS. */
    private val kitFile = File(dir, "bios.tsv")
    private val cr = ctx.contentResolver
    private val prefs = ctx.getSharedPreferences("cartucho", Context.MODE_PRIVATE)

    private var key: Pair<Int, String>? = null
    val hasKey get() = keyed
    private var keyed by mutableStateOf(false)
    var link by mutableStateOf(Link.NONE); private set
    /** La primera vez hay que descargar la pieza de Telegram: cómo va, de 0 a 1. */
    var fetching by mutableStateOf<Float?>(null); private set
    /** Lo que lleva dentro el código QR. */
    var qr by mutableStateOf(""); private set
    /** La pista de la contraseña, si el usuario puso una. */
    var hint by mutableStateOf(""); private set
    /** Algo que contar en la pantalla de conectar. */
    var note by mutableStateOf(""); private set
    var groups by mutableStateOf<List<Group>?>(null); private set
    var group by mutableStateOf<Group?>(null); private set
    var topics by mutableStateOf<List<Topic>>(emptyList()); private set
    /** Consola que el usuario ha elegido para un tema; vacío si no quiere ninguna. */
    private var chosen by mutableStateOf<Map<Int, String>>(emptyMap())
    /** Se está leyendo la lista del grupo, y cuántos archivos se llevan vistos. */
    var reading by mutableStateOf(false); private set
    var seen by mutableIntStateOf(0); private set
    /** Todos los juegos del grupo, por su dirección, estén o no en la consola. */
    var remotes by mutableStateOf<Map<String, Remote>>(emptyMap()); private set
    /** Archivos que no se enseñan por estar en temas sin consola. */
    var apart = 0; private set
    /** Lo que ocupan todos juntos. */
    var bytes = 0L; private set
    /** Lo que hay en temas de consolas que sí van, pero en un formato que no se sabe abrir: cuántos de cada. */
    var strange by mutableStateOf(""); private set

    /** Lo que se está descargando (el primero) y lo que espera. */
    var queue by mutableStateOf<List<String>>(emptyList()); private set
    var progress by mutableFloatStateOf(0f); private set
    var phase by mutableStateOf(""); private set
    /** Las ha parado el usuario. Se quedan en la cola, y la que iba por la mitad sigue luego por donde iba. */
    var paused by mutableStateOf(false); private set
    private val halt = MutableStateFlow(false)
    /** Las que no se han podido descargar, y por qué, para volver a pedirlas. */
    var failed by mutableStateOf<Map<String, String>>(emptyMap()); private set
    /** Lo que llega por segundo; 0 mientras no se sabe. */
    var speed by mutableLongStateOf(0); private set
    private val pace = Stream()
    /** Los juegos descargados: dirección en el grupo, dirección en la consola y lo que hay que borrar para quitarlos. */
    private class Got(val at: String, val made: List<String>, val name: String)
    private var gotten by mutableStateOf<Map<String, Got>>(emptyMap())
    /** De cada juego descargado, dónde quedó en la consola; y, de cada uno de esos, cuál es en el grupo. */
    var got: Map<String, String> = emptyMap(); private set
    private var owners: Map<String, String> = emptyMap()
    /** Cómo se llamaba en el grupo cada juego descargado, por su dirección en la consola: por dentro de un .zip puede llamarse de cualquier manera. */
    var names: Map<String, String> = emptyMap(); private set
    private fun own(m: Map<String, Got>) { m.values.associate { it.at to it.name }.let { if (it != names) names = it }; got = m.mapValues { it.value.at }; owners = m.entries.filter { it.value.made.isNotEmpty() }.associate { it.value.at to it.key }; gotten = m }

    /** Avisan a la pantalla que haya: un texto corto, que ha cambiado la lista y que un juego ya está. */
    var tell: (String) -> Unit = {}
    var changed: () -> Unit = {}
    var arrived: (from: String, to: String) -> Unit = { _, _ -> }
    /** Se han puesto las BIOS de estas consolas. */
    var stocked: (Set<String>) -> Unit = {}

    /** Por dónde iba la primera lectura: -1 sin empezar, 0 terminada. */
    private var cursor = -1L
    private var lastRead = 0L
    private var loaded = false

    // ---- Lo que se guarda ----

    /** Los archivos se escriben por orden y en segundo plano: así no paran la pantalla ni se pisan. */
    private val disk = Dispatchers.IO.limitedParallelism(1)
    private fun write(f: () -> Unit) { scope.launch(disk) { try { f() } catch (e: IOException) { android.util.Log.w("Cartucho", "guardar: $e") } } }

    private fun post(x: String, topic: (Int) -> Boolean): Post? {
        val a = x.indexOf('\t'); val b = x.indexOf('\t', a + 1); val c = x.indexOf('\t', b + 1); if (a < 0 || b < 0 || c < 0) return null
        return Post(x.substring(0, a).toIntOrNull()?.takeIf(topic) ?: return null, x.substring(a + 1, b).toLongOrNull() ?: return null, x.substring(b + 1, c).toLongOrNull() ?: return null, x.substring(c + 1))
    }

    /**
     * Los archivos del grupo, de los temas que diga [topic]. Solo están en el disco: son muchos, y en la memoria
     * basta con los juegos que salen de ellos. En [seen] queda cuántos hay en total.
     */
    private suspend fun posts(topic: (Int) -> Boolean = { true }): List<Post> {
        var n = 0
        val l = withContext(disk) { runCatching { listFile.useLines { s -> s.mapNotNull { n++; post(it, topic) }.toList() } }.getOrDefault(emptyList()) }
        seen = n; return l
    }

    /** Lee lo guardado. No conecta con nadie. */
    suspend fun load() { try { fetch() } finally { loading = false } }
    /** Lo guardado aún no está listo: puede haber juegos que todavía no se ven. */
    var loading by mutableStateOf(true); private set
    private suspend fun fetch() {
        if (loaded) return
        val (o, g) = withContext(Dispatchers.IO) {
            Pair(runCatching { JSONObject(stateFile.readText()) }.getOrNull(),
                runCatching { gotFile.readLines() }.getOrDefault(emptyList()).mapNotNull { x -> x.split('\t').takeIf { it.size in 3..4 }?.let { it[0] to Got(it[1], it[2].split(' ').filter(String::isNotEmpty), it.getOrElse(3) { "" }) } }.toMap())
        }
        if (loaded) return; loaded = true
        if (o == null) return
        key = o.optString("hash").takeIf { it.isNotEmpty() }?.let { o.getInt("id") to it }; keyed = key != null
        group = o.optJSONObject("group")?.let { Group(it.getLong("id"), it.getString("name"), it.getBoolean("forum")) }
        topics = o.optJSONArray("topics").orEmpty().map { Topic(it.getInt("id"), it.getString("name")) }
        chosen = o.optJSONObject("chosen")?.let { c -> c.keys().asSequence().associate { it.toInt() to c.getString(it) } }.orEmpty()
        cursor = o.optLong("cursor", -1); lastRead = o.optLong("read")
        queue = o.optJSONArray("queue")?.let { a -> List(a.length()) { a.getString(it).let { u -> modern(u, group?.id ?: 0) ?: u } } }.orEmpty()
        failed = o.optJSONObject("failed")?.let { f -> f.keys().asSequence().associateWith(f::getString) }.orEmpty()
        kits = withContext(Dispatchers.IO) { runCatching { kitFile.readLines() }.getOrDefault(emptyList()) }.mapNotNull(Kit::of)
        own(g); if (!prepared()) sort()
        // Hasta la 0.17 no se apuntaba el nombre: se saca de la lista del grupo.
        if (g.values.any { it.name.isEmpty() }) { own(g.mapValues { (k, v) -> remotes[k]?.takeIf { v.name.isEmpty() }?.let { Got(v.at, v.made, it.game.file) } ?: v }); saveGot() }
        queue = queue.filter { it in remotes }; failed = failed.filterKeys { it in remotes }
        if (o.optBoolean("paused") && queue.isNotEmpty()) { still(true); progress = o.optDouble("at", 0.0).toFloat(); phase = PAUSED }
        gate.withLock { sweep() }; pump()
    }

    /**
     * Hasta la 0.20 no se apuntaba de qué grupo era cada juego descargado, y al cambiar de grupo se confundían unos con otros.
     * Los que siguen en el grupo elegido, y con el mismo nombre, son suyos; los demás se quedan como están y no se confunden con ninguno.
     */
    private fun adopt() {
        val id = group?.id ?: return; val m = gotten; var n = 0
        val new = m.mapKeys { (k, v) -> modern(k, id)?.takeIf { u -> u !in m && remotes[u]?.let { v.name.isEmpty() || it.game.file == v.name } == true }?.also { n++ } ?: k }
        if (n > 0) { own(new); saveGot() }
    }
    /** La dirección de ahora de un juego de la nube apuntado antes de la 0.21. */
    fun renewed(uri: String) = modern(uri, group?.id ?: 0)?.takeIf { it in remotes } ?: uri

    private fun save() {
        val cursor = cursor; val lastRead = lastRead; val queue = queue; val chosen = chosen; val topics = topics; val key = key; val group = group
        val held = if (paused) progress else -1f; val failed = failed
        write { write(cursor, lastRead, queue, chosen, topics, key, group, held, failed) }
    }
    private fun write(cursor: Long, lastRead: Long, queue: List<String>, chosen: Map<Int, String>, topics: List<Topic>, key: Pair<Int, String>?, group: Group?, held: Float, failed: Map<String, String>) {
        val o = JSONObject().put("cursor", cursor).put("read", lastRead).put("queue", JSONArray(queue)).put("chosen", JSONObject().apply { chosen.forEach { (k, v) -> put("$k", v) } })
            .put("topics", JSONArray().apply { topics.forEach { put(JSONObject().put("id", it.id).put("name", it.name)) } })
        key?.let { o.put("id", it.first).put("hash", it.second) }
        if (held >= 0) o.put("paused", true).put("at", held.toDouble())
        if (failed.isNotEmpty()) o.put("failed", JSONObject().apply { failed.forEach { (k, v) -> put(k, v) } })
        group?.let { o.put("group", JSONObject().put("id", it.id).put("name", it.name).put("forum", it.forum)) }
        dir.mkdirs(); val part = File(dir, "conexion.parte"); part.writeText(o.toString()); part.renameTo(stateFile)
    }
    private fun saveGot() { val m = gotten; write { dir.mkdirs(); val part = File(dir, "bajados.parte"); part.writeText(m.entries.joinToString("") { (k, v) -> "$k\t${v.at}\t${v.made.joinToString(" ")}\t${v.name}\n" }); part.renameTo(gotFile) } }

    /** Busca la clave en el archivo telegram.txt de la carpeta de juegos. */
    suspend fun findKey() {
        val f = prefs.getString("folder", null) ?: return
        val t = withContext(Dispatchers.IO) { runCatching { Library(cr, Uri.parse(f)).note("telegram.txt") }.getOrNull() }
        val k = t?.let(::readKey)
        note = if (t == null) "No encuentro telegram.txt en tu carpeta de juegos." else if (k == null) "En telegram.txt no están los dos datos: api_id y api_hash." else ""
        if (k != null) { key = k; keyed = true; save() }
    }

    // ---- Conexión ----

    private var td: Td? = null
    private val state = MutableStateFlow(Link.NONE)
    private val gate = Mutex()
    /** Telegram espera algo del usuario: que lea el código o que escriba su contraseña. */
    val asking get() = link == Link.QR || link == Link.PASSWORD
    /** El usuario está en la pantalla de conectar. */
    private var linking = false
    private var users = 0
    /** Un grupo que puede salir: si tiene temas, si es suyo y cuántos son (0 si aún no se sabe). */
    private class Place(val forum: Boolean, val own: Boolean, val members: Int)
    private val places = HashMap<Long, Place>()
    private val chats = LinkedHashMap<Long, Pair<Long, String>>()

    private fun set(l: Link) { link = l; state.value = l }

    private fun on(u: JSONObject) {
        when (u.type) {
            "updateAuthorizationState" -> auth(u.getJSONObject("authorization_state"))
            "updateFile" -> u.getJSONObject("file").let { f -> if (f.getInt("id") == fileId) advance(f.getJSONObject("local").optLong("downloaded_size")) }
            "updateSupergroup" -> u.getJSONObject("supergroup").let { s ->
                val public = (s.optJSONObject("usernames")?.optJSONArray("active_usernames")?.length() ?: 0) > 0 || s.optBoolean("has_location")
                place(-s.getLong("id"), s, public, s.optBoolean("is_channel"), s.optBoolean("is_forum"))
            }
            "updateBasicGroup" -> u.getJSONObject("basic_group").let { b -> if (b.optBoolean("is_active")) place(b.getLong("id"), b, false, false, false) else places.remove(b.getLong("id")) }
            "updateNewChat" -> u.getJSONObject("chat").let { c -> val t = c.getJSONObject("type"); val g = if (t.type == "chatTypeSupergroup") -t.getLong("supergroup_id") else if (t.type == "chatTypeBasicGroup") t.getLong("basic_group_id") else 0; if (g != 0L) chats[c.getLong("id")] = g to c.optString("title") }
        }
    }
    private fun place(k: Long, g: JSONObject, public: Boolean, channel: Boolean, forum: Boolean) {
        val s = g.getJSONObject("status")
        when (val own = standing(s.type, s.optBoolean("is_member"), public, channel)) { null -> places.remove(k); else -> places[k] = Place(forum, own, g.optInt("member_count")) }
    }

    private fun auth(a: JSONObject) {
        when (a.type) {
            "authorizationStateWaitTdlibParameters" -> call { t ->
                val k = key ?: return@call
                t.ask("setTdlibParameters", "use_test_dc" to false, "database_directory" to File(dir, "sesion").path, "files_directory" to File(dir, "descargas").path, "database_encryption_key" to "",
                    "use_file_database" to true, "use_chat_info_database" to true, "use_message_database" to false, "use_secret_chats" to false, "api_id" to k.first, "api_hash" to k.second,
                    "system_language_code" to "es", "device_model" to android.os.Build.MODEL.ifEmpty { "Android" }, "system_version" to "", "application_version" to (ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "1"))
            }
            "authorizationStateWaitPhoneNumber" -> if (linking) { lapsed = group != null; call { it.ask("requestQrCodeAuthentication", "other_user_ids" to JSONArray()) } } else set(Link.LOST)
            "authorizationStateWaitOtherDeviceConfirmation" -> { qr = a.getString("link"); set(if (linking) Link.QR else Link.LOST) }
            "authorizationStateWaitPassword" -> { hint = a.optString("password_hint"); set(if (linking) Link.PASSWORD else Link.LOST) }
            "authorizationStateReady" -> { note = ""; set(Link.READY) }
            "authorizationStateLoggingOut", "authorizationStateClosing" -> {}
            "authorizationStateClosed" -> { td = null; qr = ""; places.clear(); chats.clear(); set(Link.NONE) }
            else -> { note = "Telegram pide algo que solo se puede hacer desde su app. Ábrela en el móvil y vuelve a probar."; set(Link.LOST) }
        }
    }

    /** Un paso de la conexión: si falla, se cuenta en la pantalla. */
    private fun call(f: suspend (Td) -> Unit) { val t = td ?: return; scope.launch { try { f(t) } catch (e: TdError) { android.util.Log.w("Cartucho", "$e"); note = explain(e); set(Link.LOST) } } }

    private fun explain(e: Throwable) = when {
        e is Problem -> e.message!!
        full(e) -> NO_ROOM
        e !is TdError -> if (e is IOException) "Se ha cortado. Prueba otra vez." else "Algo ha fallado. Prueba otra vez."
        "API_ID" in e.text || "api_id" in e.text || "api_hash" in e.text -> "Telegram no acepta la clave. Repasa los dos datos de telegram.txt."
        "PASSWORD_HASH_INVALID" in e.text -> "Esa no es la contraseña."
        "download has failed" in e.text -> "Se ha cortado. Prueba otra vez."
        e.wait > 0 -> "Telegram pide esperar ${if (e.wait < 90) "${e.wait} segundos" else "${e.wait / 60 + 1} minutos"} antes de seguir."
        else -> "Telegram ha contestado: ${e.text}"
    }

    /** Abre la sesión y espera a que esté lista. */
    private suspend fun open(): Td {
        if (key == null) throw Problem("Falta la clave de Telegram.")
        val t = gate.withLock { td?.takeIf { !it.closed } ?: run {
            set(Link.STARTING)
            try { withContext(Dispatchers.IO) { dir.mkdirs(); Td.wire.prepare(ctx) { fetching = it }; Td { u -> scope.launch { on(u) } } } } catch (e: IOException) { set(Link.NONE); throw e } catch (e: Problem) { set(Link.NONE); throw e } finally { fetching = null }
        }.also { td = it; it.ask("setLogVerbosityLevel", "new_verbosity_level" to 1) } }
        val l = state.first { it == Link.READY || !linking && it != Link.STARTING }
        if (l != Link.READY) throw Problem("La sesión de Telegram está cerrada. Vuelve a entrar en Ajustes → Nube → Telegram.")
        return t
    }

    /** Cuándo se cortó la última descarga. */
    private var cut = 0L
    /**
     * Quita lo que hayan dejado las descargas que no acabaron: pueden ser gigas, y no salen en ningún sitio.
     * Solo con TDLib cerrada y la cola vacía. Lo de una descarga cortada se guarda una hora, por si se vuelve a pedir.
     */
    private suspend fun sweep() {
        if (td != null || queue.isNotEmpty() && !loose || cut != 0L && SystemClock.elapsedRealtime() - cut < HOUR) return
        withContext(Dispatchers.IO) {
            val l = File(dir, "descargas").walk().filter { it.isFile && it.name != ".nomedia" }.toList() + listOf(File(dir, "montar")).filter { it.exists() }
            if (l.isNotEmpty()) { android.util.Log.i("Cartucho", "restos de descargas: ${l.size} archivos, ${l.sumOf { it.length() } / 1_000_000} MB"); l.forEach { it.delete() } }
        }
        loose = false
    }
    /** Se ha quitado de la cola la que estaba parada a medias: lo que llevaba sobra, aunque queden otras esperando, que no han empezado. */
    private var loose = false

    private suspend fun shut() = gate.withLock {
        val t = td ?: return@withLock
        runCatching { t.ask("close") }; withTimeoutOrNull(8000) { while (td === t) delay(50) }
        if (td === t) { td = null; set(Link.NONE) }
        sweep()
        // TDLib suelta lo suyo al cerrarse, pero Android lo deja apartado para la app si no se le dice que ya no hace falta.
        scope.launch(Dispatchers.Default) { delay(1500); runCatching { Puente.trim() } }
    }

    /** Hace algo con la sesión abierta. Al rato de no usarla se cierra, para no gastar memoria mientras se juega. */
    private suspend fun <T> session(f: suspend (Td) -> T): T {
        users++
        try { return f(open()) } finally { users--; rest() }
    }
    /** Con el grupo ya elegido no hace falta seguir conectado, aunque se esté viendo su pantalla. */
    private fun rest() { scope.launch { delay(20_000); if (users == 0 && (!linking || group != null)) shut() } }

    private var linkJob: Job? = null
    /** Se había cerrado la sesión con el grupo ya elegido: al volver a entrar sigue siendo ese, con su lista. */
    private var lapsed = false
    /** Se entra en la pantalla de Telegram: conecta y, si aún no hay grupo, busca los suyos. */
    fun connect() {
        if (linking || key == null) return
        linking = true; note = ""
        linkJob = scope.launch {
            // Al abrir la app pudo encontrarse la sesión cerrada, y ahí no se podía pedir nada: se empieza de nuevo.
            if (group != null && state.value == Link.LOST) shut()
            try { session { t -> if (group == null) { find(t); awaitCancellation() } else if (lapsed) { lapsed = false; read(true) } } }
            catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "conectar", e); note = explain(e); if (group == null) set(Link.LOST) }
        }
    }
    /** Se sale de esa pantalla. */
    fun leave() {
        if (!linking) return
        linking = false; linkJob?.cancel(); note = ""; groups = null
        if (state.value != Link.READY) scope.launch { shut() } else if (users == 0) rest()
    }
    fun retry() { scope.launch { linking = false; linkJob?.cancel(); shut(); connect() } }

    fun password(p: String) { val t = td ?: return; note = ""; scope.launch { try { t.ask("checkAuthenticationPassword", "password" to p) } catch (e: TdError) { note = explain(e) } } }

    private suspend fun find(t: Td) {
        groups = null; loadChats(t)
        groups = chats.entries.map { it.key to it.value }.mapNotNull { (id, x) ->
            val p = places[x.first] ?: return@mapNotNull null
            if (p.own || members(t, x.first, p) in 1..FRIENDS) Group(id, x.second, p.forum) else null
        }.sortedBy { !it.forum }
    }

    /** Cuántas personas hay en un grupo; 0 si no se sabe, y entonces no sale. */
    private suspend fun members(t: Td, g: Long, p: Place): Int {
        if (p.members > 0 || g > 0) return p.members
        for (i in 0 until 3) try { return t.ask("getSupergroupFullInfo", "supergroup_id" to -g).optInt("member_count") } catch (e: TdError) { if (e.wait == 0L || e.wait > 60) return 0; delay(e.wait * 1000 + 500) }
        return 0
    }

    /** Pide la lista de conversaciones: TDLib no deja leer un grupo que aún no conoce. */
    private suspend fun loadChats(t: Td, until: Long = 0) {
        for (list in listOf("chatListMain", "chatListArchive")) for (i in 0 until 30) {
            if (until != 0L && until in chats) return
            try { t.ask("loadChats", "chat_list" to json(list), "limit" to 100) } catch (e: TdError) { if (e.code == 404) break; if (e.wait == 0L) throw e; delay(e.wait * 1000 + 500) }
        }
    }
    private suspend fun know(t: Td, id: Long) { if (id in chats) return; try { t.ask("getChat", "chat_id" to id) } catch (e: TdError) { loadChats(t, id); if (id !in chats) throw Problem("No encuentro el grupo «${group?.name}». ¿Sigues en él?") } }

    /** Vuelve a buscar los grupos, para elegir otro. */
    fun other() { forget(); group = null; save(); linking = false; linkJob?.cancel(); connect() }
    // Con el grupo elegido ya no hace falta la conexión con la que se buscó: si sigue abierta, la lectura no puede descansar.
    fun choose(g: Group) { group = g; forget(); save(); linkJob?.cancel(); read() }

    /** Olvida lo leído del grupo; lo ya descargado se queda. */
    private fun forget() {
        readJob?.cancel(); worker?.cancel(); write { listFile.delete(); doneFile.delete(); kitFile.delete() }; kits = emptyList(); topics = emptyList(); chosen = emptyMap(); remotes = emptyMap(); bytes = 0; strange = ""; seen = 0; queue = emptyList(); failed = emptyMap(); still(false); cursor = -1; lastRead = 0; changed()
    }

    /** Borra de la consola todo lo que se guardaba de Telegram y cierra la sesión también allí. Si eso último no se consigue, lo dice: sin contestación, la sesión sigue abierta en la cuenta. */
    fun disconnect() = scope.launch {
        forget(); group = null; save(); linking = false; linkJob?.cancel()
        val out = try { withTimeoutOrNull(20_000) { session { it.ask("logOut"); state.first { s -> s == Link.NONE }; true } } == true } catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "salir: $e"); state.value == Link.LOST && qr.isNotEmpty() }
        shut(); withContext(Dispatchers.IO) { File(dir, "sesion").deleteRecursively(); File(dir, "descargas").deleteRecursively() }
        tell(if (out) "Telegram desconectado" else "Borrado de esta consola, pero Telegram no ha contestado y la sesión puede seguir abierta. Ciérrala en el móvil: Ajustes → Dispositivos")
    }

    // ---- La lista de juegos ----

    private val homes by derivedStateOf { topics.associate { t -> t.id to (chosen[t.id]?.let { id -> CONSOLES.find { it.id == id } to true } ?: (Classifier.topic(t.name) to false)).first } }
    /** La consola de un tema: la que ha elegido el usuario o, si no, la que dice su nombre. */
    fun consoleOf(t: Topic): Console? = homes[t.id]
    fun assign(t: Topic, c: Console?) { chosen = chosen + (t.id to (c?.id ?: "")); save(); scope.launch { sort() } }
    private fun homesOf() = topics.mapNotNull { t -> consoleOf(t)?.let { t.id to it } }.toMap()
    /** Los temas donde se dejan las BIOS. Si a uno se le elige consola, pasa a ser de esa consola. */
    fun holdsBios(t: Topic) = consoleOf(t) == null && biosTopic(t.name)
    private fun stores() = topics.filter(::holdsBios).map { it.id }.toSet()
    private fun mameOf() = topics.filter { "MAME" in it.name.uppercase() }.map { it.id }.toSet()

    /** De qué salió la lista preparada. Si algo de esto cambia, o se actualiza la app, ya no vale. */
    private fun origin() = listOf(group?.id ?: 0, runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime }.getOrDefault(0), listFile.length(),
        homesOf().entries.joinToString(",") { "${it.key}:${it.value.id}" }, mameOf().sorted().joinToString(","), Marks.known.sorted().joinToString(",")).joinToString("|")

    /** Pone la lista que quedó preparada la última vez: repartir y ordenar miles de archivos cada vez que se abre la app cuesta. */
    private suspend fun prepared(): Boolean {
        val from = origin(); val start = System.currentTimeMillis(); val id = group?.id ?: 0
        val (head, l) = withContext(Dispatchers.IO) { runCatching { doneFile.bufferedReader().use { r ->
            if (r.readLine() != from) null else r.readLine().split('\t').let { it to r.lineSequence().map { s -> unline(s, id) }.toList() }
        } }.onFailure { if (it !is java.io.FileNotFoundException) android.util.Log.w("Cartucho", "lista preparada: $it") }.getOrNull() } ?: return false
        val m = withContext(Dispatchers.Default) { l.associateBy { it.game.uri } }
        bytes = l.sumOf { it.size }; remotes = m; adopt(); strange = head[2]; seen = head[0].toInt(); apart = head[1].toInt(); changed()
        android.util.Log.i("Cartucho", "nube leída en ${System.currentTimeMillis() - start} ms ($seen archivos, ${m.size} juegos)"); return true
    }
    private fun prepare() {
        val from = origin(); val head = "$seen\t$apart\t$strange"; val l = remotes
        write { val part = File(dir, "preparada.parte"); part.bufferedWriter().use { w -> w.append(from).append('\n').append(head).append('\n'); l.values.forEach { w.append(line(it)).append('\n') } }; part.renameTo(doneFile) }
    }

    /** Reparte los archivos entre las consolas. [keep]: ya está entera y se guarda preparada. */
    private suspend fun sort(keep: Boolean = true) {
        val start = System.currentTimeMillis(); val by = homesOf(); val mame = mameOf(); val id = group?.id ?: 0
        val stores = stores(); val (l, k) = posts { it == 0 || it in by || it in stores }.partition { it.topic !in stores }; val all = seen - k.size
        val (r, s, n) = withContext(Dispatchers.Default) {
            if (Marks.learn(l.view { it.name })) Marks.save(prefs)
            // Ordenados, para que juntarlos con los de la consola sea rápido.
            remotes(l, by, mame, id).sortedWith { a, b -> Library.ORDER.compare(a.game, b.game) }.let { r -> Triple(r.associateBy { it.game.uri }, strangers(l, by, r), r.sumOf { it.size }) }
        }
        if (id != (group?.id ?: 0)) return // Mientras tanto se ha elegido otro grupo.
        bytes = n; apart = all - l.size; remotes = r; adopt(); strange = s; changed(); if (keep) prepare()
        android.util.Log.i("Cartucho", "nube repartida en ${System.currentTimeMillis() - start} ms ($seen archivos, ${r.size} juegos)")
    }

    private var readJob: Job? = null
    /** Al abrir la app: mira si hay algo nuevo, dos veces al día como mucho. */
    fun readIfOld() { if (group != null && (cursor != 0L || System.currentTimeMillis() - lastRead > 43_200_000 || kits.isEmpty() && topics.any(::holdsBios))) read() }

    fun read(say: Boolean = false) {
        if (group == null || readJob?.isActive == true && reading) return
        readJob = scope.launch {
            reading = true
            // TDLib guarda en la memoria todo lo que lee y no lo suelta hasta que se cierra: cada tanto se cierra y se sigue.
            try {
                while (session { read(it) }) { android.util.Log.i("Cartucho", "tanda de Telegram leída, van $seen" + if (users == 0) "" else " (sigue abierto)"); if (users == 0) shut() }
                lastRead = System.currentTimeMillis(); save(); val said = stock(); if (said.isNotEmpty()) tell(said) else if (say) tell("Lista de Telegram al día")
            }
            catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "leer grupo", e); if (linking) note = explain(e) else if (say) tell(explain(e)) }
            finally { reading = false }
        }
    }

    // ---- Las BIOS del grupo ----

    /** Los archivos del tema de las BIOS que ya se han mirado. */
    var kits by mutableStateOf<List<Kit>>(emptyList()); private set
    /** Cuántas BIOS quedan por mirar. */
    var stocking by mutableIntStateOf(0); private set

    /**
     * Trae las BIOS que el usuario ha dejado en su tema y pone cada una en su consola. Solo se baja lo que no se ha mirado ya; lo que no se conocía se vuelve a mirar cuando cambia la app, que puede haber aprendido.
     * Devuelve lo que hay que contar, o nada si no ha cambiado nada.
     */
    private suspend fun stock(): String {
        val from = stores(); val all = if (from.isEmpty()) emptyList() else posts { it in from }
        val system = PlayActivity.system(ctx); val now = ctx.packageManager.getPackageInfo(ctx.packageName, 0).let { androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it).toInt() }
        val done = kits.associateBy { it.id }; val there = all.mapTo(HashSet()) { it.id }
        val old = kits.filter { it.id in there }; if (old.size != kits.size) { kits = old; saveKits() }
        val left = withContext(Dispatchers.IO) { all.filter { p -> done[p.id]?.let { k -> if (k.of.isEmpty()) k.by == now else k.at.all { File(system, it).length() > 0 } } != true } }
        if (left.isEmpty()) return ""
        // Si hay varias para el mismo sitio, se queda la primera: antes las que se llaman como siempre y, de las de Satellaview, la que mejor va.
        val best = bestSatelliteBios(left.map { it.name }); val fresh = LinkedHashSet<String>(); var bad = 0; stocking = left.size
        try {
            session { t -> know(t, group!!.id); for (p in left.sortedWith(compareBy({ it.name != best && !biosNamed(it.name) }, { it.name.lowercase() }))) {
                try {
                    val k = if (p.size > KIT) Stocked(emptySet(), emptySet(), emptySet()) else fetch(t, p) { f -> withContext(Dispatchers.IO) { stockBios(system, p.name, f) } }
                    kits = kits.filter { it.id != p.id } + Kit(p.id, p.size, p.name, k.of.toList(), k.at.toList(), now); saveKits(); fresh += k.fresh; if (k.fresh.isNotEmpty()) stocked(k.fresh)
                } catch (e: CancellationException) { throw e } catch (e: Exception) { if (full(e)) throw Problem("No queda sitio para las BIOS."); bad++; android.util.Log.w("Cartucho", "BIOS ${p.name}: $e"); if (e is TdError && e.wait > 0) throw e }
                stocking--
            } }
        } finally { stocking = 0 }
        android.util.Log.i("Cartucho", "BIOS del grupo: ${left.size} miradas, $bad mal, nuevas en ${fresh.joinToString()}")
        val names = CONSOLES.filter { it.id in fresh }.map { it.name }
        return when { names.isNotEmpty() -> "BIOS puestas: " + names.take(3).joinToString() + if (names.size > 3) " y ${names.size - 3} consolas más" else ""; bad > 0 -> "No se han podido traer $bad BIOS. Se probará otra vez"; else -> "" }
    }
    private fun saveKits() { val l = kits; write { dir.mkdirs(); val part = File(dir, "bios.parte"); part.writeText(l.joinToString("") { it.line() + "\n" }); part.renameTo(kitFile) } }

    /** Baja un archivo pequeño sin contar en la cola de descargas, se lo da a [use] y quita esa copia. */
    private suspend fun <T> fetch(t: Td, p: Post, use: suspend (File) -> T): T {
        val id = (document(t, p) ?: throw Gone(p.id)).getInt("id")
        try {
            val f = patient(t, "downloadFile", "file_id" to id, "priority" to 8, "offset" to 0, "limit" to 0, "synchronous" to true).getJSONObject("local")
            if (!f.optBoolean("is_downloading_completed")) throw Cut()
            return use(File(f.getString("path")))
        } finally { withContext(NonCancellable) { runCatching { t.ask("deleteFile", "file_id" to id) } } }
    }

    /** Cuántos archivos se llevan mirados al revisar el grupo entero, o -1 si no se está haciendo. */
    var sifted by mutableIntStateOf(-1); private set
    /**
     * Mira el grupo entero otra vez y quita de la lista lo que ya no está. Al buscar nuevos no se nota lo que alguien ha borrado, porque solo se pregunta por lo último.
     * No se toca nada hasta haberlo visto todo.
     */
    fun sift() {
        if (group == null || readJob?.isActive == true && reading) return
        readJob = scope.launch {
            reading = true; sifted = 0
            try {
                while (session { read(it) }) if (users == 0) shut()
                val g = group!!; val there = HashSet<Long>(); var from = 0L; var all = 0; var n = 0
                do {
                    from = session { t -> know(t, g.id); var f = from; var pages = 0; do { val p = page(t, g, f); p.posts.forEach { there += it.id }; n += p.raw; all = maxOf(all, p.total); f = p.next; sifted = n } while (f != 0L && ++pages < LEG); f }
                    if (from != 0L && users == 0) shut()
                } while (from != 0L)
                // El total que da Telegram es aproximado, pero si falta mucho es que no lo ha enseñado todo.
                if (n < all * 9L / 10 || there.isEmpty()) throw Problem("Telegram no ha enseñado el grupo entero. La lista se queda como estaba.")
                val gone = posts().filter { it.id !in there }.mapTo(HashSet()) { it.id }; if (gone.isNotEmpty()) lose(gone)
                tell(when (gone.size) { 0 -> "Está todo: no falta ningún archivo"; 1 -> "He quitado de la lista 1 archivo que ya no está en el grupo"; else -> "He quitado de la lista ${gone.size} archivos que ya no están en el grupo" })
            } catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "revisar grupo", e); if (linking) note = explain(e) else tell(explain(e)) }
            finally { reading = false; sifted = -1 }
        }
    }
    /** Quita de la lista estos archivos: ya no están en el grupo. */
    private suspend fun lose(ids: Set<Long>) {
        withContext(disk) {
            val part = File(dir, "lista.parte"); part.bufferedWriter().use { w -> listFile.useLines { s -> s.forEach { x -> if (x.split('\t', limit = 3).getOrNull(1)?.toLongOrNull() !in ids) w.append(x).append('\n') } } }
            if (!part.renameTo(listFile)) throw IOException("lista")
        }
        sort(); queue.filter { it in remotes }.let { if (it != queue) { queue = it; save() } }
    }

    /** Lee lo que falta. true: se ha parado para descansar y hay que seguir. */
    private suspend fun read(t: Td): Boolean {
        val g = group!!; know(t, g.id)
        if (g.forum) { val l = readTopics(t, g.id); if (l.isNotEmpty()) { topics = l; save() } }
        var shown = 0L; var pause = 0L
        // Repartir miles de archivos cuesta: cuanto más cueste, más se tarda en volver a hacerlo.
        suspend fun show() { val t = System.currentTimeMillis(); if (t - shown > pause) { sort(false); shown = System.currentTimeMillis(); pause = maxOf(2500, (shown - t) * 30) } }
        val old = posts(); val newest = old.maxOfOrNull { it.id } ?: 0
        // Lo publicado desde la última vez. Se apunta todo junto, para que no quede un hueco si se corta a medias.
        if (cursor >= 0 && newest > 0) {
            val fresh = ArrayList<Post>(); var from = 0L
            do { val p = page(t, g, from); val l = p.posts; val next = p.next; fresh += l.filter { it.id > newest }; from = if (l.any { it.id <= newest }) 0 else next } while (from != 0L)
            keep(fresh)
        }
        // La primera vez, todo, de lo más nuevo a lo más viejo. Si se corta, sigue por donde iba.
        // Si se cortó entre apuntar los archivos y apuntar por dónde iba, esa parte vuelve a llegar y no se apunta dos veces.
        val known = if (cursor == 0L) emptySet() else old.mapTo(HashSet()) { it.id }; var pages = 0
        while (cursor != 0L) { if (++pages > LEG) return true; val p = page(t, g, cursor.coerceAtLeast(0)); keep(p.posts.filter { it.id !in known }); cursor = p.next; save(); show() }
        sort(); return false
    }

    private suspend fun keep(l: List<Post>) { if (l.isEmpty()) return; seen += l.size; withContext(disk) { dir.mkdirs(); listFile.appendText(l.joinToString("") { "${it.topic}\t${it.id}\t${it.size}\t${it.name}\n" }) } }

    /** Si se pregunta demasiado deprisa, Telegram dice cuánto hay que esperar. */
    private suspend fun patient(t: Td, type: String, vararg p: Pair<String, Any?>): JSONObject {
        while (true) try { return t.ask(type, *p) } catch (e: TdError) { if (e.wait !in 1..900) throw e; android.util.Log.i("Cartucho", "$e"); delay(e.wait * 1000 + 500) }
    }

    /** Telegram corta a veces una descarga larga. Lo que ya ha llegado no se pierde, así que se sigue desde ahí; a la tercera sin avanzar, se deja. */
    private suspend fun fetch(t: Td, id: Int): JSONObject {
        var tries = 0; var at = progress
        while (true) try {
            idle()
            val f = patient(t, "downloadFile", "file_id" to id, "priority" to 16, "offset" to 0, "limit" to 0, "synchronous" to true).getJSONObject("local")
            if (paused && !f.optBoolean("is_downloading_completed")) continue
            return f
        } catch (e: TdError) {
            if (paused) continue
            if (progress > at) { at = progress; tries = 0 }
            if ("download has failed" !in e.text || ++tries > 3) throw e
            android.util.Log.i("Cartucho", "descarga cortada, se sigue: $e"); delay(tries * 2000L)
        }
    }

    private suspend fun readTopics(t: Td, chat: Long): List<Topic> {
        val out = LinkedHashMap<Int, Topic>(); var a = 0; var b = 0L; var c = 0
        while (true) {
            val r = patient(t, "getForumTopics", "chat_id" to chat, "query" to "", "icon_custom_emoji_id" to 0, "exclude_open" to false, "exclude_closed" to false, "offset_date" to a, "offset_message_id" to b, "offset_forum_topic_id" to c, "limit" to 100)
            val n = out.size
            r.getJSONArray("topics").orEmpty().forEach { x -> x.getJSONObject("info").let { out[it.getInt("forum_topic_id")] = Topic(it.getInt("forum_topic_id"), it.getString("name")) } }
            a = r.optInt("next_offset_date"); b = r.optLong("next_offset_message_id"); c = r.optInt("next_offset_forum_topic_id")
            if (out.size == n || a == 0 && b == 0L && c == 0) return out.values.toList()
        }
    }

    /** Cien mensajes con archivo, de los más nuevos a los más viejos, y por dónde seguir (0 si no hay más). [raw]: cuántos han llegado, valgan o no; [total]: cuántos dice Telegram que hay. */
    private class Page(val posts: List<Post>, val next: Long, val raw: Int, val total: Int)
    private suspend fun page(t: Td, g: Group, from: Long): Page {
        val r = patient(t, "searchChatMessages", "chat_id" to g.id, "topic_id" to null, "query" to "", "sender_id" to null, "from_message_id" to from, "offset" to 0, "limit" to 100, "filter" to json("searchMessagesFilterDocument"))
        val l = withContext(Dispatchers.Default) { r.getJSONArray("messages").orEmpty().mapNotNull { m ->
            val d = m.getJSONObject("content").takeIf { it.type == "messageDocument" }?.getJSONObject("document") ?: return@mapNotNull null
            val f = d.getJSONObject("document"); val name = d.optString("file_name").replace(ODD, " ").trim()
            if (name.isEmpty() || !m.optBoolean("can_be_saved", true)) null
            else Post(if (!g.forum) 0 else m.optJSONObject("topic_id")?.optInt("forum_topic_id")?.takeIf { it > 0 } ?: 1, m.getLong("id"), f.optLong("size").takeIf { it > 0 } ?: f.optLong("expected_size"), name)
        } }
        return Page(l, r.optLong("next_from_message_id"), r.optJSONArray("messages")?.length() ?: 0, r.optInt("total_count"))
    }

    // ---- Descargas ----

    private var worker: Job? = null
    private var current: Job? = null
    /** El archivo que se está bajando, lo que se llevaba antes de él y lo que se bajará en total. */
    @Volatile private var fileId = 0
    @Volatile private var before = 0L
    @Volatile private var total = 1L
    /** De uno en uno por ciento: así la pantalla no cambia con cada trocito que llega. */
    private fun advance(n: Long) {
        progress = ((before + n) * 100 / total).coerceIn(0, 100) / 100f
        if (pace.add(SystemClock.elapsedRealtime(), before + n)) speed = pace.speed
    }
    /** Cuántos segundos faltan para tener [bytes], al paso que va; null si no se sabe. */
    fun wait(bytes: Long) = if (speed < 1000 || paused) null else bytes / speed
    /** Lo que falta por llegar de toda la cola. */
    val rest get() = queue.mapIndexed { i, u -> (remotes[u]?.size ?: 0).let { if (i == 0) (it * (1 - progress)).toLong() else it } }.sum()

    fun download(uri: String) { if (uri in queue || uri !in remotes) return; failed = failed - uri; queue = queue + uri; save(); pump() }
    fun cancel(uri: String) {
        if (uri in failed) { failed = failed - uri; save(); return }
        val first = queue.firstOrNull() == uri; queue = queue - uri; if (first) drop(); save()
    }
    fun cancelAll() { queue = emptyList(); failed = emptyMap(); drop(); save() }
    /** Ya no se quiere la que iba la primera. Si estaba parada, no hay nada en marcha que quite lo que llevaba. */
    private fun drop() {
        if (worker?.isActive == true) current?.cancel() else { loose = true; progress = 0f; scope.launch { gate.withLock { sweep() } } }
        if (queue.isEmpty()) { still(false); if (worker?.isActive != true) phase = "" }
    }
    /** Pone [uri] detrás de la que se está descargando. */
    fun sooner(uri: String) { val i = queue.indexOf(uri); if (i > 1) { queue = listOf(queue[0], uri) + (queue.drop(1) - uri); save() } }

    private fun still(on: Boolean) { paused = on; halt.value = on; pace.clear(); speed = 0 }
    /** La que se ha parado del todo, para que no se tome por una que ha fallado. */
    private var held: String? = null
    private var running: String? = null
    /**
     * Para la cola sin perder lo que llevaba. Si solo se estaba bajando un archivo, se suelta la conexión y luego se sigue por donde iba.
     * De un juego en trozos, los que ya han llegado están a medio juntar: se queda esperando con todo abierto. Si ya ha llegado entero, se deja que acabe de guardarse.
     */
    fun pause() {
        if (paused || queue.isEmpty()) return
        still(true); save()
        if (worker?.isActive != true) phase = PAUSED
        else if (before == 0L) { held = running; current?.cancel() }
        else fileId.takeIf { it != 0 }?.let { id -> scope.launch { runCatching { td?.ask("cancelDownloadFile", "file_id" to id, "only_if_pending" to false) } } }
    }
    fun resume() { if (!paused) return; still(false); save(); pump() }
    /** Espera, si las descargas están en pausa, a que se quiten de ella. Mientras tanto la consola puede dormirse. */
    private suspend fun idle() {
        if (!halt.value) return
        val p = phase; phase = PAUSED; Downloads.stop()
        try { halt.first { !it } } finally { phase = p }
        withContext(Dispatchers.Main) { Downloads.start(ctx) }
    }

    private fun pump() {
        if (paused || worker?.isActive == true || queue.isEmpty()) return
        worker = scope.launch {
            Downloads.start(ctx)
            try {
                while (!paused) {
                    val u = queue.firstOrNull() ?: break; val r = remotes[u]; held = null; loose = false
                    if (r != null) { running = u; val j = launch { one(u, r) }; current = j; j.join() }
                    if (u in queue && held != u) { queue = queue - u; save() }
                }
            } finally {
                current = null; running = null; pace.clear(); speed = 0; Downloads.stop()
                if (paused && queue.isNotEmpty()) { phase = PAUSED; if (held == null) progress = 0f } else { progress = 0f; phase = ""; if (paused) still(false) }
            }
        }
    }

    private suspend fun one(u: String, r: Remote) {
        progress = 0f; phase = "Conectando"; before = 0; pace.clear(); speed = 0
        try {
            val g = session { t -> phase = "Descargando"; bring(t, r) }
            own(gotten + (u to g)); queue = queue - u; save(); saveGot()
            arrived(u, g.at)
        } catch (e: CancellationException) { throw e } catch (e: Gone) {
            tell("${r.game.title} ya no está en el grupo. Lo he quitado de la lista"); runCatching { lose(setOf(e.id)) }
        } catch (e: Exception) {
            android.util.Log.w("Cartucho", "descargar ${r.game.file}", e); val why = explain(e); tell("${r.game.title}: $why")
            if (u in queue) failed = failed + (u to why.replaceFirstChar { it.uppercase() })
            if (cut != 0L) scope.launch { delay(HOUR + 60_000); gate.withLock { sweep() } }
        }
    }

    /** Descarga un juego y lo deja en la carpeta de su consola. */
    private suspend fun bring(t: Td, r: Remote): Got { val disc = if (r.game.console == "naomi") Arcade.disc(r.game.file)?.let { "$it.chd" } else null; val posts = if (r.game.console == "arcade" || disc != null || r.game.file.substringAfterLast('.').lowercase() in SHEETS) posts() else emptyList(); val boards = topics.filter { consoleOf(it)?.id == "arcade" }.map { it.id }.toSet(); return withContext(Dispatchers.IO) {
        val folder = prefs.getString("folder", null) ?: throw Problem("Falta elegir la carpeta de juegos.")
        val c = CONSOLES.first { it.id == r.game.console }; val lib = Library(cr, Uri.parse(folder)); val name = r.game.file
        val near = posts.filter { it.topic == r.posts[0].topic }.associateBy { it.name.lowercase() }
        // De los de NAOMI que iban en disco, el .zip solo lleva la llave.
        if (disc != null && disc !in near) throw Problem("es de disco, y en el grupo solo está su llave. Falta «$disc», y sin él no se abre.")
        val out = Out(cr, lib.place(c), lib, Drafts.of(ctx)) { Device(ctx).space(folder)?.let { if (it.card) it.free else it.inner }.let { it == null || it < 0 || it > 100_000_000L } }
        know(t, group!!.id)
        // Una recreativa necesita a veces la BIOS de su placa o el juego del que sale: se traen también si están en el grupo.
        val all = if (c.id != "arcade") emptyMap() else (posts.filter { it.topic in boards }.associateBy { it.name.lowercase() } + near)
        val extra = if (c.id == "arcade") arcadeExtras(name, all.keys).filter { it !in out.had }.map(all::getValue) else emptyList()
        before = 0; total = (r.posts + extra).sumOf { it.size }.coerceAtLeast(1)
        room(folder, r.size + extra.sumOf { it.size }, (r.posts + extra).maxOf { it.size }.let { if (packed(c, name)) r.size.coerceAtLeast(it) else it })
        try {
            for (p in extra) out.put(p.name) { o -> pour(t, p, o) }
            // Esos los pueden usar otros juegos: al quitar este, se quedan.
            out.made.clear()
            if (packed(c, name)) return@withContext unpack(t, c, r, out)
            val at = out.put(name) { o -> r.posts.forEach { pour(t, it, o) } }
            usable(c, out, at)
            if (c.id in KITS) town(t, c)
            if (c.id == "snes" && r.size <= 1 shl 20 && runCatching { cr.openInputStream(at)!!.use { satellite(name, it) } }.getOrDefault(false)) town(t, c)
            if (disc != null && disc !in out.had) near.getValue(disc).let { p -> total += p.size; out.put(p.name) { o -> pour(t, p, o) } }
            // El índice de un disco no sirve sin los archivos que nombra.
            suspend fun follow(n: String, text: String) {
                for (x in sheetFiles(n, text).map(::baseName)) {
                    if (x.lowercase() in out.had) continue
                    val p = near[x.lowercase()] ?: throw Problem("Falta «$x» en el grupo, y sin él no funciona.")
                    total += p.size; val a = out.put(x) { o -> pour(t, p, o) }
                    if (x.substringAfterLast('.').lowercase() in SHEETS) follow(x, out.text(a))
                }
            }
            if (name.substringAfterLast('.').lowercase() in SHEETS) follow(name, out.text(at))
            Got(at.toString(), out.made.map { it.toString() }, name)
        } catch (e: Throwable) { withContext(NonCancellable) { out.undo() }; throw e }
    } }

    /** La BIOS que va entre los juegos de su consola en el grupo: se trae con el primero y se coloca en su sitio. Es la de ColecoVision, la de Channel F y la de Satellaview, que va con los de Super Nintendo. */
    private suspend fun town(t: Td, c: Console) {
        if (biosFiles(PlayActivity.system(ctx), c.id).isNotEmpty()) return
        val mine = topics.filter { consoleOf(it)?.id == c.id }.map { it.id }.toSet(); val all = posts { it in mine }.filter { p -> KITS[c.id]?.equals(p.name, true) ?: satelliteBios(p.name) }.associateBy { it.name }
        val p = all[(if (c.id in KITS) all.keys.firstOrNull() else bestSatelliteBios(all.keys)) ?: return]!!; val f = File(ctx.cacheDir, "bios-nube.${p.name.substringAfterLast('.')}")
        try { f.outputStream().use { pour(t, p, it) }; installBios(ctx, c, listOf(Uri.fromFile(f))) }
        catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "BIOS de la nube", e) } finally { f.delete() }
    }

    private fun room(folder: String, need: Long, big: Long) {
        val s = Device(ctx).space(folder) ?: return
        val spare = 200_000_000L
        // Cada archivo pasa primero por la memoria de la consola y luego se copia a la carpeta de juegos.
        val inner = if (s.card) big else big + need
        if (s.inner in 0 until inner + spare || s.card && s.free in 0 until need + spare) throw Problem("No queda sitio. Hacen falta ${size(inner + spare)} libres" + if (s.card) " en la memoria de la consola y ${size(need + spare)} en la tarjeta." else ".")
    }

    /** El archivo de un mensaje, o null si alguien lo ha borrado del grupo. */
    private suspend fun document(t: Td, p: Post): JSONObject? {
        val m = try { patient(t, "getMessage", "chat_id" to group!!.id, "message_id" to p.id) } catch (e: TdError) { if (e.code == 404) return null else throw e }
        return m.getJSONObject("content").optJSONObject("document")?.optJSONObject("document")
    }

    /** Baja un archivo a la memoria de la app, se lo da a [use] y quita esa copia. */
    private suspend fun <T> file(t: Td, p: Post, use: suspend (File) -> T): T {
        val f = document(t, p) ?: throw Gone(p.id)
        val id = f.getInt("id"); fileId = id
        try {
            advance(f.getJSONObject("local").optLong("downloaded_size"))
            val done = fetch(t, id)
            if (!done.optBoolean("is_downloading_completed")) throw Cut()
            fileId = 0; before += p.size; advance(0); if (before >= total) phase = "Guardando"
            return use(File(done.getString("path"))).also { runCatching { t.ask("deleteFile", "file_id" to id) } }
        } catch (e: CancellationException) {
            // La ha cancelado el usuario: se quita lo que se llevaba. Si solo está en pausa o se ha cerrado la app, sigue ahí para la próxima vez.
            val keep = held != null
            withContext(NonCancellable) { runCatching { t.ask("cancelDownloadFile", "file_id" to id, "only_if_pending" to false); if (!keep) t.ask("deleteFile", "file_id" to id) } }; throw e
        } catch (e: Exception) {
            // Si la descarga se ha cortado, lo que ya ha llegado sirve para seguir. Si lo que falla es el archivo, no se deja ocupando sitio.
            if (e is TdError || e is Cut) cut = SystemClock.elapsedRealtime() else withContext(NonCancellable) { runCatching { t.ask("deleteFile", "file_id" to id) } }
            throw e
        } finally { fileId = 0 }
    }
    private suspend fun pour(t: Td, p: Post, o: OutputStream) = file(t, p) { f -> f.inputStream().use { flow(it, o) } }

    /** Todas las partes de un .rar a la vez. */
    private suspend fun <T> files(t: Td, l: List<Post>, got: List<File> = emptyList(), use: suspend (List<File>) -> T): T =
        if (got.size == l.size) use(got) else file(t, l[got.size]) { files(t, l, got + it, use) }

    /** Un juego que no se va a poder abrir no se deja ocupando sitio. */
    private fun usable(c: Console, out: Out, u: Uri) { if (c.id == "3ds" && sealed(out.head(u))) throw Problem("está cifrado y ${c.emulator} no puede abrirlo. No se ha guardado.") }

    /** Descarga un juego comprimido y deja en la carpeta lo de dentro. */
    private suspend fun unpack(t: Td, c: Console, r: Remote, out: Out): Got {
        suspend fun open(l: List<File>): Got {
            phase = "Descomprimiendo"
            val names = ArrayList<String>(); var cia = false
            suspend fun each(peek: Boolean = false, act: suspend (String, () -> InputStream) -> Unit) {
                // Algunos llevan dentro otro .zip, y el juego está en ese.
                val use: suspend (String, () -> InputStream) -> Unit = { n, i -> if (n.endsWith(".zip", true) && !wanted(c, n)) nested(c, i(), peek, act) else act(n, i) }
                unpacked(l, ext(r.game.file), use)
            }
            try {
                each(true) { n, _ -> if (wanted(c, n)) names += n else if (n.endsWith(".cia", true)) cia = true }
                if (names.none { Classifier.file(baseName(it), c) == c }) throw Problem(if (cia && c.id == "3ds") "viene en .cia, y ${c.emulator} necesita .3ds o .cci." else "Dentro no hay ningún juego de ${c.name}.")
                // Con varias pistas o discos, cada juego va en su propia carpeta. Uno de un solo archivo se guarda con el nombre que tenía en el grupo.
                val whole = r.game.file.substringBeforeLast('.'); val alone = names.size == 1 && ext(names[0]) !in setOf("cue", "gdi", "m3u")
                val to = if (alone) out else out.folder(whole); val saves = File(ctx.filesDir, "saves/${c.id}").list().orEmpty()
                // Las partidas van con el nombre del archivo: si ya las hay con el de dentro, se respeta.
                fun called(b: String) = if (!alone || saves.any { it.startsWith(b.substringBeforeLast('.') + ".") }) b else whole + "." + ext(b)
                val at = LinkedHashMap<String, Uri>()
                each { n, i -> if (wanted(c, n)) called(baseName(n)).let { b -> at[b] = to.put(b) { o -> i().use { flow(it, o) } } } }
                val main = at.keys.filter { Classifier.file(it, c) == c }.sortedBy { listOf("m3u", "cue", "gdi").indexOf(it.substringAfterLast('.').lowercase()).let { i -> if (i < 0) 9 else i } }[0]
                usable(c, out, at.getValue(main))
                return Got(at.getValue(main).toString(), out.made.map { it.toString() }, r.game.file)
            } catch (e: org.apache.commons.compress.PasswordRequiredException) { throw Problem("Está protegido con contraseña.") }
            catch (e: org.apache.commons.compress.archivers.zip.UnsupportedZipFeatureException) { throw Problem(if (e.feature == org.apache.commons.compress.archivers.zip.UnsupportedZipFeatureException.Feature.ENCRYPTION) "Está protegido con contraseña." else "Está comprimido de una forma que no se puede abrir.") }
            catch (e: IOException) { android.util.Log.w("Cartucho", "abrir ${r.game.file}", e); throw Problem(if (full(e)) NO_ROOM else "El archivo está dañado y no se puede abrir. No se ha guardado.") }
            finally { phase = "Descargando" }
        }
        if (r.posts.size == 1 || volume(r.posts[0].name)) return files(t, r.posts) { open(it) }
        val whole = File(dir, "montar"); try { whole.outputStream().use { o -> r.posts.forEach { pour(t, it, o) } }; return open(listOf(whole)) } finally { whole.delete() }
    }

    /** Se puede quitar de la consola: lo descargó la app. */
    fun canDrop(uri: String) = uri in owners

    /** Lo que ocupa cada juego descargado, por su dirección en la consola. */
    suspend fun weights(): Map<String, Long> { val l = gotten.values.filter { it.made.isNotEmpty() }; return withContext(Dispatchers.IO) { l.associate { g -> g.at to g.made.sumOf { heft(cr, Uri.parse(it)) } }.filterValues { it > 0 } } }

    /** Los archivos que en la última comprobación ya no estaban en el grupo. */
    private var missing: Set<Long> = emptySet()
    /** Si estos juegos descargados siguen en el grupo enteros, para poder volver a bajarlos. null: no se ha podido preguntar. */
    suspend fun still(uris: List<String>): Boolean? {
        val l = uris.map { u -> val k = owners[u] ?: return false; (remotes[k] ?: return false) to gotten.getValue(k) }
        // De un disco en varios archivos, el juego es solo su índice: hacen falta también los que nombra.
        val names = l.filter { ext(it.first.game.file) in SHEETS }.flatMap { it.second.made }.mapTo(HashSet()) { Uri.decode(it).substringAfterLast('/').lowercase() }; val topics = l.map { it.first.posts[0].topic }
        val more = if (names.isEmpty()) emptyList() else posts { it in topics }.filter { it.name.lowercase() in names }
        return try { withTimeoutOrNull(15_000) { session { t -> know(t, group!!.id); (l.flatMap { it.first.posts } + more).filter { document(t, it) == null }.mapTo(HashSet()) { it.id } } }?.let { missing = it; it.isEmpty() } } catch (e: CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "comprobar: $e"); null }
    }

    /** Cómo ha ido al quitar un juego: su dirección en el grupo, si se ha podido con todo y si había algo del usuario, que se ha dejado. */
    class Dropped(val from: String, val whole: Boolean, val others: Boolean)
    /** Borra de la consola un juego descargado. Solo toca los archivos que creó la app al descargarlo; si alguno no se deja, sigue apuntado para poder volver a probar. */
    suspend fun drop(uri: String): Dropped? {
        val k = owners[uri] ?: return null; val g = gotten[k] ?: return null
        val (left, others) = withContext(Dispatchers.IO) {
            val f = prefs.getString("folder", null)?.let(Uri::parse); if (f == null || kind(cr, DC.buildDocumentUriUsingTree(f, DC.getTreeDocumentId(f))) == null) throw Problem("No se puede leer la carpeta de juegos. ¿Está puesta la tarjeta?")
            // El propio juego, lo último: si algo falla, sigue en la lista y se puede volver a quitar.
            erase(cr, g.made.map(Uri::parse).let { l -> listOf(l.filter { it.toString() == g.at }, l.filter { it.toString() != g.at }).flatten() })
        }
        own(if (left.isEmpty()) gotten - k else gotten + (k to Got(g.at, left.map { it.toString() }, g.name))); saveGot()
        // Si se acaba de ver que ya no está en el grupo, tampoco se ofrece para volver a descargarlo.
        if (left.isEmpty()) remotes[k]?.posts?.map { it.id }?.filter { it in missing }?.toSet()?.takeIf { it.isNotEmpty() }?.let { l -> runCatching { lose(l) } }
        return Dropped(k, left.isEmpty(), others)
    }

    companion object {
        /** Cuántas páginas de cien archivos se leen antes de cerrar TDLib y abrirla otra vez: son unos 55 MB. */
        private const val LEG = 150
        private const val HOUR = 3_600_000L
        /** Ninguna BIOS ocupa más, ni comprimida con otras. */
        private const val KIT = 200_000_000L
        const val PAUSED = "En pausa"
        @Volatile private var one: Telegram? = null
        fun of(ctx: Context) = one ?: synchronized(this) { one ?: Telegram(ctx.applicationContext).also { one = it } }
    }
}

/** Alguien ha borrado ese archivo del grupo. */
private class Gone(val id: Long) : IOException("ya no está en el grupo")

/** La descarga no ha llegado entera. */
private class Cut : IOException("descarga a medias")

/** Lo que no puede ir en el nombre de un archivo, o descuadraría la lista guardada. */
private val ODD = Regex("[\\t\\r\\n/\\\\]")

internal fun JSONArray?.orEmpty(): List<JSONObject> = if (this == null) emptyList() else List(length()) { getJSONObject(it) }
