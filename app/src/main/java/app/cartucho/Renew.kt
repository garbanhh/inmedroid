package app.cartucho

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Las versiones nuevas de Inmedroid: cuándo se mira si hay, qué se cuenta y los pasos para ponerla. De bajarla e instalarla se encarga [Updater]. */
internal class Renew(ctx: Context, private val scope: CoroutineScope, private val prefs: SharedPreferences, private val app: App) {
    private val updater = Updater(ctx)
    val version get() = updater.name
    /** La versión nueva que hay, si la hay. Se guarda, para que el botón siga ahí aunque Android cierre la app. */
    var release by mutableStateOf(updater.newer(prefs.getString("nueva", null))); private set
    /** Cómo va su descarga, de 0 a 1; null si no hay nada en marcha. */
    var progress by mutableStateOf<Float?>(null); private set
    /** Algo que contar en la pantalla de actualizar. */
    var note by mutableStateOf(""); private set
    var from = Screen.HOME; private set
    private var asked = false
    /** Se ha abierto la pantalla del permiso y falta ver con qué se vuelve. */
    private var asking = false
    private var checking = false

    /** Al abrir la app: cuenta si se acaba de actualizar y sigue con lo que quedara a medias. */
    fun start() {
        Installed.tell = { t -> scope.launch { failed(t) } }
        val before = prefs.getLong("version", 0)
        if (before != updater.code) { prefs.edit { putLong("version", updater.code); remove("permiso") }; scope.launch(Dispatchers.IO) { updater.clean() }; if (before in 1 until updater.code) app.say("Inmedroid se ha actualizado a la versión ${updater.name}", 5000) }
        // Al dar el permiso, Android puede cerrar la app: al volver se sigue donde estaba.
        if (prefs.getBoolean("permiso", false)) { prefs.edit { remove("permiso") }; scope.launch { look(false); if (release != null) { open(); if (updater.allowed()) update() } } }
        else scope.launch { delay(3000); lookIfOld() }
    }

    /** Dos veces al día como mucho. */
    fun lookIfOld() { if (progress == null && app.device.online && System.currentTimeMillis() - prefs.getLong("mirado", 0) > 43_200_000) scope.launch { look(false) } }

    suspend fun look(tell: Boolean) {
        if (checking) return; checking = true
        try {
            val t = withContext(Dispatchers.IO) { updater.latest() }
            prefs.edit { putLong("mirado", System.currentTimeMillis()); putString("nueva", t) }; release = updater.newer(t); app.fixSelection()
            if (tell && release == null) app.say("Ya tienes la última versión, la ${updater.name}")
        } catch (e: java.io.IOException) {
            android.util.Log.w("Cartucho", "buscar versión: $e")
            if (tell) app.say(if (app.device.online) "No se ha podido mirar. Prueba dentro de un rato" else "No hay conexión a internet")
        } finally { checking = false }
    }

    fun open() { if (app.screen != Screen.UPDATE) from = app.screen; if (progress == null) note = ""; app.memory.remove(Screen.UPDATE); app.go(Screen.UPDATE) }

    /** Cuenta qué ha pasado y deja marcado el botón para volver a probar. */
    private fun failed(t: String) { progress = null; note = t; if (app.screen == Screen.UPDATE) app.select("doupdate") else app.say(t) }

    fun update() {
        if (release == null || progress != null) return
        if (!updater.allowed() && !asked) {
            asked = true; asking = true; prefs.edit { putBoolean("permiso", true) }
            note = "Activa el permiso para Inmedroid y vuelve atrás: seguirá solo."; return app.host.open(updater.permission())
        }
        progress = 0f; note = ""; app.fixSelection()
        scope.launch {
            // Lo guardado puede ser de hace días: se mira cuál es la última de verdad.
            look(false); val r = release ?: return@launch failed("Ya tienes la última versión")
            try {
                withContext(Dispatchers.IO) { updater.download(r) { progress = it }; progress = 1f; updater.install() }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) {
                android.util.Log.w("Cartucho", "actualizar", e)
                failed(e.message.takeIf { e is Problem } ?: if (app.device.online) "La descarga se ha cortado. Prueba otra vez" else "No hay conexión a internet")
            }
        }
    }

    /** Al volver de otra pantalla de Android: la del permiso o la que pregunta si se instala. */
    fun back() {
        lookIfOld()
        if (asking) {
            asking = false; prefs.edit { remove("permiso") }
            if (app.screen == Screen.UPDATE) if (updater.allowed()) update() else note = "Sin ese permiso, Android no deja que Inmedroid se actualice."
        } else if (progress == 1f) scope.launch {
            // Si se ha salido de la pregunta de Android sin contestar, no avisa nadie.
            delay(20_000); if (progress == 1f) failed("No se ha instalado. Puedes hacerlo cuando quieras")
        }
    }
}
