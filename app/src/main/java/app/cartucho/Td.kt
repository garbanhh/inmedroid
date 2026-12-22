package app.cartucho

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import org.drinkless.tdlib.JsonClient
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.concurrent.thread

/** Por donde van y vienen los mensajes con TDLib, la pieza oficial de Telegram. */
interface Wire {
    /** Lo que haga falta antes de empezar; [progress] va de 0 a 1 si hay que descargar algo. */
    fun prepare(ctx: Context, progress: (Float) -> Unit) {}
    fun create(): Int
    fun send(client: Int, text: String)
    fun receive(seconds: Double): String?
}

/**
 * TDLib pesa más que toda la app, así que no va dentro: se descarga la primera vez que se conecta con Telegram.
 * La fabrica GitHub a partir del código oficial (.github/workflows/tdlib.yml), y aquí están las sumas de lo que salió.
 */
private object Native : Wire {
    private const val VERSION = "1.8.71"
    private val SUMS = mapOf(
        "arm64-v8a" to "05370759c5664a7a44d556ceeedbe0f34fa570753d57e9d886d1bd3df6482740",
        "armeabi-v7a" to "12b539900c41895c73acf00e86170bbc1e00e49ba54e58f310289c35dc487571",
        "x86_64" to "6feb09c5241ffb37ec7d0199c69b1dbd58eca649bfaf5c927e8c937f4e68ab1e",
    )
    private var loaded = false

    override fun prepare(ctx: Context, progress: (Float) -> Unit) {
        if (loaded) return
        val lib = File(ctx.noBackupFilesDir, "telegram/tdlib-$VERSION.so")
        if (!lib.exists()) {
            val abi = Build.SUPPORTED_ABIS.firstOrNull { it in SUMS } ?: throw Problem("Telegram no funciona en el procesador de esta consola.")
            val gz = File(lib.path + ".gz"); val part = File(lib.path + ".parte")
            try {
                Web.file("https://github.com/garbanhh/inmedroid/releases/download/tdlib-$VERSION/tdlib-$abi.so.gz", gz, progress)
                if (sum(gz) != SUMS.getValue(abi)) throw IOException("la pieza de Telegram ha llegado mal")
                GZIPInputStream(gz.inputStream()).use { i -> part.outputStream().use { i.copyTo(it, 1 shl 16) } }
                lib.parentFile!!.listFiles { f -> f.name.startsWith("tdlib-") && f.name.endsWith(".so") }.orEmpty().forEach { it.delete() }
                part.setReadOnly(); if (!part.renameTo(lib)) throw IOException("no se pudo guardar")
            } finally { gz.delete(); part.delete() }
        }
        try { System.load(lib.path) } catch (e: UnsatisfiedLinkError) { android.util.Log.w("Cartucho", "TDLib: $e"); lib.delete(); throw IOException("no se puede abrir TDLib") }
        loaded = true
    }

    override fun create() = JsonClient.createClientId()
    override fun send(client: Int, text: String) = JsonClient.send(client, text)
    override fun receive(seconds: Double): String? = JsonClient.receive(seconds)
}

/**
 * Lo único que la app puede pedirle a Telegram: entrar, leer y descargar. «getSupergroupFullInfo» solo mira cuántos son en un grupo.
 * No hay nada que escriba, cambie ni borre en un grupo. «deleteFile» solo quita la copia temporal de esta consola.
 */
internal val ALLOWED = setOf(
    "setLogVerbosityLevel", "setTdlibParameters", "requestQrCodeAuthentication", "checkAuthenticationPassword", "logOut", "close",
    "loadChats", "getChat", "getSupergroupFullInfo", "getForumTopics", "searchChatMessages", "getMessage", "downloadFile", "cancelDownloadFile", "deleteFile",
)

class TdError(val code: Int, val text: String) : IOException("Telegram $code: $text") {
    /** Segundos que Telegram pide esperar cuando se le pregunta demasiado deprisa. */
    val wait get() = if (code == 429) Regex("""\d+""").find(text)?.value?.toLongOrNull() ?: 30 else 0
}

internal val JSONObject.type: String get() = optString("@type")
internal fun json(type: String, vararg p: Pair<String, Any?>) = JSONObject().put("@type", type).apply { p.forEach { (k, v) -> put(k, v ?: JSONObject.NULL) } }

/** Una sesión de TDLib. [update] recibe lo que Telegram cuenta sin que se le pregunte, siempre desde el mismo hilo. */
class Td(private val update: (JSONObject) -> Unit) {
    private val id = wire.create()
    private val waiting = ConcurrentHashMap<Long, CompletableDeferred<JSONObject>>()
    private val count = AtomicLong()
    @Volatile var closed = false; private set

    init {
        thread(name = "telegram", isDaemon = true) {
            while (!closed) {
                val j = JSONObject(wire.receive(1.0) ?: continue)
                if (j.optInt("@client_id") != id) continue
                val n = j.optLong("@extra")
                if (n > 0) { waiting.remove(n)?.complete(j); continue }
                if (j.type == "updateAuthorizationState" && j.getJSONObject("authorization_state").type == "authorizationStateClosed") closed = true
                try { update(j) } catch (e: org.json.JSONException) { android.util.Log.w("Cartucho", "telegram ${j.type}: $e") }
            }
            waiting.values.forEach { it.complete(json("error", "code" to 500, "message" to "cerrado")) }
        }
    }

    suspend fun ask(type: String, vararg p: Pair<String, Any?>): JSONObject {
        check(type in ALLOWED) { "$type no está permitido" }
        if (closed) throw TdError(500, "cerrado")
        val n = count.incrementAndGet(); val d = CompletableDeferred<JSONObject>(); waiting[n] = d
        try {
            wire.send(id, json(type, *p).put("@extra", n).toString())
            return d.await().also { if (it.type == "error") throw TdError(it.optInt("code"), it.optString("message")) }
        } finally { waiting.remove(n) }
    }

    companion object { /** Las pruebas ponen aquí un Telegram de mentira. */ var wire: Wire = Native }
}
