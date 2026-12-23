package app.cartucho

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.IntentCompat
import androidx.core.content.pm.PackageInfoCompat
import java.io.File

/** Donde se publican las versiones de Inmedroid. */
internal const val PAGE = "https://github.com/garbanhh/inmedroid/releases/"

/** Una versión publicada: [code] es su número interno, que siempre sube, y [name] el que se enseña. [ready] es la lista de lo que conviene dejar preparado, con su comprobación; puede faltar. */
class Release(val code: Long, val name: String, val file: String, val sha256: String, val notes: List<String>, val ready: Pair<String, String>? = null) {
    val url get() = at(file)
    fun at(file: String) = PAGE + "download/v$name/$file"
}

/**
 * Lee «version.txt», que acompaña a cada versión: líneas «dato=valor» y, con un guion delante, sus novedades.
 * Devuelve null si le falta algo o no tiene la forma esperada.
 */
internal fun release(text: String): Release? {
    val lines = text.lines().map { it.trim() }
    fun get(k: String, shape: String) = lines.firstOrNull { it.startsWith("$k=") }?.substringAfter('=')?.takeIf { it.matches(Regex(shape)) }
    return Release(
        get("codigo", "\\d{1,9}")?.toLong() ?: return null, get("nombre", "\\d+(\\.\\d+)+") ?: return null,
        get("archivo", "[A-Za-z0-9._-]+\\.apk") ?: return null, get("sha256", "[0-9a-f]{64}") ?: return null,
        lines.filter { it.startsWith("- ") }.map { it.drop(2) },
        get("lista", "[A-Za-z0-9._-]+\\.dm")?.let { f -> get("lista_sha256", "[0-9a-f]{64}")?.let { f to it } },
    )
}

/** Busca, descarga e instala las versiones nuevas de la propia app. */
class Updater(private val ctx: Context) {
    private val pm = ctx.packageManager
    private val info = pm.getPackageInfo(ctx.packageName, 0)
    val name: String = info.versionName.orEmpty()
    val code = PackageInfoCompat.getLongVersionCode(info)
    private val apk = File(ctx.cacheDir, "cartucho-nueva.apk")
    private val dm = File(ctx.cacheDir, "cartucho-nueva.dm")
    val ready get() = dm.exists()

    /** Lo que se publicó con la última versión. */
    fun latest(): String = Web.text(PAGE + "latest/download/version.txt").also { release(it) ?: throw java.io.IOException("version.txt no se entiende") }
    /** La versión que describe [text], o null si ya se tiene. */
    fun newer(text: String?): Release? = text?.let(::release)?.takeIf { it.code > code }

    private fun good(r: Release): Boolean {
        return apk.exists() && sum(apk) == r.sha256
    }

    /** La descarga y comprueba que ha llegado entera. Si ya estaba, no la baja otra vez. */
    fun download(r: Release, progress: (Float) -> Unit) {
        // La lista es un extra: si no llega bien, se instala sin ella.
        dm.delete(); if (Build.VERSION.SDK_INT >= 31 && !Installed.plain) r.ready?.let { (f, sha) -> runCatching { Web.file(r.at(f), dm) {} }; if (dm.exists() && sum(dm) != sha) dm.delete() }
        if (good(r)) return
        Web.file(r.url, apk, progress)
        if (!good(r)) { apk.delete(); throw Problem("La descarga ha llegado mal. Prueba otra vez") }
    }

    /** Android pide permiso una vez para que una app pueda instalar versiones nuevas. */
    fun allowed() = pm.canRequestPackageInstalls()
    fun permission() = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + ctx.packageName))

    /** Se la entrega a Android, que comprueba que lleva la misma firma y la pone encima. Lo que pase llega a [Installed]. */
    fun install() {
        val pi = pm.packageInstaller
        // Los restos de un intento anterior ocupan sitio.
        pi.mySessions.forEach { runCatching { pi.abandonSession(it.sessionId) } }
        val id = pi.createSession(PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName); setSize(apk.length())
            // Desde Android 12, y con el permiso ya dado, se actualiza sin más preguntas.
            if (Build.VERSION.SDK_INT >= 31) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        })
        pi.openSession(id).use { s ->
            s.openWrite("cartucho", 0, apk.length()).use { o -> apk.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            // Con la lista al lado y el mismo nombre, Android deja la app preparada al instalarla; sin ella lo hace otro día, mientras carga.
            if (dm.exists() && !Installed.plain) s.openWrite("cartucho.dm", 0, dm.length()).use { o -> dm.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            s.commit(PendingIntent.getBroadcast(ctx, id, Intent(ctx, Installed::class.java).setAction("app.cartucho.INSTALAR"), flags).intentSender)
        }
    }

    fun clean() { apk.delete(); dm.delete() }
}

/** Recibe de Android cómo va la instalación. */
class Installed : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            // Se vuelve a abrir sola donde Android lo permite; si es la pantalla principal, ya lo hace él.
            runCatching { ctx.startActivity(Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }; return
        }
        when (val s = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> IntentCompat.getParcelableExtra(i, Intent.EXTRA_INTENT, Intent::class.java)?.let {
                runCatching { ctx.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { tell?.invoke("Esta consola no deja instalar desde aquí") }
            }
            PackageInstaller.STATUS_SUCCESS -> {}
            PackageInstaller.STATUS_FAILURE_ABORTED -> tell?.invoke("No se ha instalado. Puedes hacerlo cuando quieras")
            else -> {
                android.util.Log.w("Cartucho", "actualizar: $s ${i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}")
                // Si iba con la lista, puede ser culpa suya: se prueba otra vez sin ella, sin molestar a nadie.
                val u = Updater(ctx.applicationContext)
                if (u.ready && !plain) { plain = true; kotlin.concurrent.thread { runCatching { u.install() }.onFailure { tell?.invoke("Android no ha podido instalarla") } }; return }
                tell?.invoke(if (s == PackageInstaller.STATUS_FAILURE_STORAGE) "No queda espacio en la consola" else "Android no ha podido instalarla")
            }
        }
    }
    companion object { var tell: ((String) -> Unit)? = null; @Volatile var plain = false }
}
