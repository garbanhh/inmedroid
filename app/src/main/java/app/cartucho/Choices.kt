package app.cartucho

import android.content.Context
import android.content.SharedPreferences
import java.io.File

/**
 * Lo que se ha cambiado en los ajustes de un emulador. Hay un archivo por consola y, si hace falta, otro por juego;
 * solo se apunta lo que no es de fábrica, así que si mejora lo de fábrica, mejora para todos.
 * Lo que es de Inmedroid y no de una consola, como el panel de datos, va en otro archivo, que es el mismo para todas.
 * Son archivos y no SharedPreferences porque los escriben dos procesos, el launcher y el del juego, y aquellas no se enteran de lo que hace el otro.
 */
class Choices(dir: File, console: String, private val lib: String, game: String? = null) {
    private val files = files(dir, console, game)
    private val maps = files.map(::read)
    private val whole = File(dir, WHOLE); private val common = read(whole)
    /** Hay un juego abierto, así que se puede elegir para quién son los cambios. */
    val inGame = game != null
    /** Los cambios son solo para este juego. Se empieza siempre así: lo que le va bien a uno puede irle mal a otro. */
    var alone = inGame

    // Cada emulador apunta lo suyo aparte: Azahar y Citra llaman igual a los ajustes, pero no a los valores.
    private fun id(o: Opt) = if (o.key.startsWith("app_")) o.key else "$lib.${o.key}"
    private fun saved(o: Opt, from: Int) = (from downTo 0).firstNotNullOfOrNull { i -> maps[i][id(o)]?.takeIf { v -> o.values.any { it.first == v } } }

    /** El valor que toca: el del juego; si no, el de la consola; y si no, el de fábrica. */
    fun value(o: Opt) = (if (o.everywhere) common[o.key]?.takeIf { v -> o.values.any { it.first == v } } else saved(o, maps.lastIndex)) ?: o.def
    /** Este juego tiene un valor suyo. */
    fun here(o: Opt) = inGame && !o.everywhere && id(o) in maps[1]
    /** Lo que se ve aquí viene de lo elegido para todos los juegos de la consola. */
    fun shared(o: Opt) = inGame && !o.everywhere && !here(o) && value(o) != o.def

    fun set(o: Opt, v: String, just: Boolean = alone) {
        if (o.everywhere) { if (v == o.def) common -= o.key else common[o.key] = v; write(); return }
        val only = inGame && (o.own || just); val under = if (only) saved(o, 0) ?: o.def else o.def
        val m = maps[if (only) 1 else 0]; if (v == under) m -= id(o) else m[id(o)] = v
        if (inGame && !only) maps[1] -= id(o) // Si no, seguiría mandando el del juego y no se notaría el cambio.
        write()
    }

    /** Quita los cambios de este juego o, si no son solo para él, todos los de la consola. */
    fun clear(options: List<Opt>) {
        val all = options.filter { !it.everywhere }
        if (inGame) maps[1].clear()
        // Lo elegido para toda la consola seguiría mandando en él, así que se le apunta lo de fábrica.
        if (inGame && alone) all.filter { value(it) != it.def }.forEach { maps[1][id(it)] = it.def } else maps[0].clear()
        write()
    }

    /** Algo de lo elegido no se ha podido guardar, casi siempre porque no queda sitio: vale mientras no se cierre el juego. */
    var lost = false; private set
    /** Guarda lo que falte. Devuelve si está todo guardado. */
    fun write(): Boolean {
        lost = files.withIndex().count { (i, f) -> maps[i] != read(f) && runCatching {
            // Antes de tocarlo por primera vez, una copia: vuelve sola si el juego se cierra con los cambios. Vacía quiere decir que no había nada.
            val old = before(f); f.parentFile!!.mkdirs()
            if (!old.exists()) if (f.exists()) { val t = File(old.path + ".tmp"); f.copyTo(t, true); check(t.renameTo(old)) } else old.createNewFile()
            save(f, maps[i])
        }.isFailure } + (if (common != read(whole) && runCatching { whole.parentFile!!.mkdirs(); if (common.isEmpty()) whole.writeText("") else save(whole, common) }.isFailure) 1 else 0) > 0
        return !lost
    }

    /** Hay cambios con los que aún no se ha visto funcionar el juego. */
    val untested get() = files.any { before(it).exists() }
    /** El juego funciona con los cambios: ya no hace falta poder volver atrás. */
    fun works() = files.forEach { before(it).delete() }

    companion object {
        fun dir(c: Context) = File(c.filesDir, "ajustes")
        /** Lo que vale en todas las consolas. */
        private const val WHOLE = "todas.txt"
        private fun files(dir: File, console: String, game: String?) = listOfNotNull(File(dir, "$console.txt"), game?.let { File(dir, "$console/$it.txt") })
        private fun before(f: File) = File(f.path + ".antes")
        private fun read(f: File): MutableMap<String, String> = if (!f.exists()) HashMap() else runCatching { f.readLines().filter { '=' in it }.associateTo(HashMap()) { it.substringBefore('=') to it.substringAfter('=') } }.getOrDefault(HashMap())
        private fun save(f: File, m: Map<String, String>) {
            if (m.isEmpty()) { f.delete(); return }
            val t = File(f.path + ".tmp"); t.writeText(m.toSortedMap().entries.joinToString("") { "${it.key}=${it.value}\n" }); check(t.renameTo(f))
        }

        /** Deshace los cambios que no se han llegado a ver funcionar. Devuelve si había alguno. */
        fun undo(dir: File, console: String, game: String) = files(dir, console, game).map { f ->
            val old = before(f); if (!old.exists()) return@map false
            if (old.length() > 0) old.renameTo(f) else { f.delete(); old.delete() }; true
        }.any { it }

        /** Hasta la 0.22 había un ajuste, «Datos en pantalla», con tres cosas que enseñar. Quien lo tenía puesto lo encuentra ahora en el panel. Se hace una vez. */
        fun panel(dir: File) {
            val f = File(dir, WHOLE); if (f.exists()) return
            val old = dir.walk().filter { it.isFile && it.name.endsWith(".txt") }.mapNotNull { read(it)["app_info"] }.toSet() - "none"; if (old.isEmpty()) return
            val time = if (old == setOf("fps")) "no" else "yes"; val fps = if (old == setOf("time")) "no" else "yes"
            val m = Datum.entries.associate { it.key to "no" } + mapOf(Datum.FPS.key to fps, Datum.TIME.key to time, Datum.BATTERY.key to time, "app_panel" to "yes", "app_p_place" to "tr", "app_p_form" to "line")
            runCatching { save(f, m) }
        }

        /** Pasa a los archivos lo elegido en las versiones anteriores a la 0.14, que solo tenían siete ajustes. Se hace una vez. */
        fun migrate(dir: File, prefs: () -> SharedPreferences) {
            if (dir.exists()) return
            dir.mkdirs(); val old = prefs(); val all = HashMap<File, HashMap<String, String>>()
            fun put(console: String, game: String?, key: String, v: String?) { if (v != null) all.getOrPut(files(dir, console, game).last()) { HashMap() }[key] = v }
            for ((k, v) in old.all) { val c = k.substringAfter('_', ""); when {
                k == "swap" -> if (v == true) CONSOLES.forEach { put(it.id, null, "app_swap", "yes") }
                k.startsWith("filter_") -> put(c, null, "app_filter", listOf("sharp", "soft", "crt", "lcd").getOrNull(v as Int))
                k.startsWith("fill_") -> if (v == true) put(c, null, "app_size", "fill")
                k.startsWith("right_") -> { val core = CORES[c.substringBefore('_')]; put(c.substringBefore('_'), c.substringAfter('_'), "app_right", core?.right?.getOrNull(v as Int)?.name) }
                k.startsWith("pad_") -> put("gc", c, "dolphin.dolphin_wiimote_default_device", listOf("nunchuk", "sideways", "upright", "classic_pro", "gamecube").getOrNull(v as Int))
                k == "screens" -> put("nds", null, "melondsds.melonds_screen_layout1", listOf("left-right", "top-bottom", "hybrid-top", "hybrid-bottom", "top", "bottom").getOrNull(v as Int))
                k == "screens_3ds" -> {
                    put(c, null, "azahar.citra_layout_option", listOf("side_by_side", "default", "large_screen", "single_screen").getOrNull(v as Int))
                    put(c, null, "citra.citra_layout_option", listOf("Side by Side", "Default Top-Bottom Screen", "Large Screen, Small Screen", "Single Screen Only").getOrNull(v))
                }
                k.startsWith("sharp_") -> { val i = v as Int; when (c) {
                    "psp" -> put(c, null, "ppsspp.ppsspp_internal_resolution", listOf("480x272", "960x544", "1440x816").getOrNull(i))
                    "dc" -> put(c, null, "flycast.reicast_internal_resolution", listOf("640x480", "1280x960", "1920x1440").getOrNull(i))
                    "gc" -> put(c, null, "dolphin.dolphin_efb_scale", listOf("1", "2", "3").getOrNull(i))
                    "ps2" -> put(c, null, "armsx2.armsx2_upscale", listOf("1x", "2x", "3x").getOrNull(i))
                    "3ds" -> { put(c, null, "azahar.citra_resolution_factor", listOf("1", "2", "3").getOrNull(i)); put(c, null, "citra.citra_resolution_factor", listOf("1x (Native)", "2x", "3x").getOrNull(i)) }
                } }
            } }
            all.forEach { (f, m) -> runCatching { f.parentFile!!.mkdirs(); save(f, m) } }
        }
    }
}

internal const val UNSAVED = "No queda sitio para guardar los ajustes: se perderán al cerrar el juego"
