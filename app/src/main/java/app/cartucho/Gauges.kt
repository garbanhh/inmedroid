package app.cartucho

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.os.SystemClock
import java.io.File
import java.util.Locale

/**
 * Lo que puede salir en el panel de datos. [short] es su nombre en el panel; [title] y [hint], en los ajustes; [on], si sale de fábrica.
 * El orden es el del panel.
 */
enum class Datum(val short: String, val title: String, val hint: String, val on: Boolean = false) {
    FPS("FPS", "FPS", "Las imágenes que se ven cada segundo. Muchos juegos van a 30, y en ellos es lo normal.", true),
    VARY("Variación", "Variación", "La cifra más baja y la más alta de imágenes por segundo en el último minuto.", true),
    GRAPH("", "Gráfica", "Lo que dura cada imagen. Si la línea es plana, va fluido; cada pico es un tirón.", true),
    MS("Imagen", "Tiempo por imagen", "Los milisegundos que se ve cada una: unos 17 si va a 60 por segundo, y 33 si va a 30."),
    SPEED("Velocidad", "Velocidad del juego", "Si baja del 100 %, el juego va a cámara lenta: la consola no puede con él."),
    CPU("CPU", "Procesador (CPU)", "Lo que gasta el juego de todo el procesador. Lo que gastan otras apps no se puede ver.", true),
    CORE("Núcleo", "Núcleo más cargado", "Si llega al 100 %, el procesador no da más de sí, aunque el total sea bajo."),
    CLOCK("Reloj", "Reloj de la CPU", "La velocidad a la que va ahora. Baja sola para gastar menos, o si hace mucho calor."),
    GPU("GPU", "Parte gráfica (GPU)", "Cuánto trabaja la parte que dibuja. Si llega al 100 %, prueba a bajar la definición.", true),
    HEAT("Temp.", "Temperatura", "La del procesador. Si sube mucho, la consola va más despacio para enfriarse.", true),
    WARM("Temp. bat.", "Temp. de la batería", "Se parece a lo caliente que notas la consola. Lo normal jugando es menos de 40 °C."),
    RAM("RAM", "Memoria (RAM)", "La que está ocupada en toda la consola, y la que tiene.", true),
    BATTERY("Batería", "Batería", "La que queda.", false),
    POWER("Consumo", "Consumo", "Los vatios que gasta la consola ahora mismo. Cuantos menos, más dura la batería."),
    SIZE("Definición", "Definición del juego", "El tamaño de la imagen que hace el juego, antes de llenar la pantalla."),
    TIME("Hora", "Hora", "La de la consola.");

    val key get() = "app_p_" + name.lowercase()
}

/** Lo que se ha leído de una vez. [level]: 0 si está bien, 1 si hay que fijarse y 2 si está mal; lo que no es ni bueno ni malo no sale ahí. [graph]: lo que ha durado cada imagen, y [target], lo que tendría que durar. */
class Reading(val text: Map<Datum, String>, val level: Map<Datum, Int> = emptyMap(), val graph: List<Float> = emptyList(), val target: Float = 1000 / 60f) {
    companion object {
        /** Para enseñar cómo queda el panel sin un juego en marcha. */
        val SAMPLE = Reading(
            mapOf(Datum.FPS to "60", Datum.VARY to "54 – 60", Datum.MS to "16,7 ms", Datum.SPEED to "100 %", Datum.CPU to "38 %", Datum.CORE to "81 %", Datum.CLOCK to "2,0 GHz", Datum.GPU to "64 %", Datum.HEAT to "62 °C", Datum.WARM to "36 °C",
                Datum.RAM to "2,4 / 3,8 GB", Datum.BATTERY to "78 %", Datum.POWER to "4,1 W", Datum.SIZE to "640×480", Datum.TIME to "18:30"),
            mapOf(Datum.FPS to 0, Datum.VARY to 0, Datum.MS to 0, Datum.SPEED to 0, Datum.CPU to 0, Datum.CORE to 0, Datum.GPU to 0, Datum.HEAT to 0, Datum.WARM to 0, Datum.RAM to 0, Datum.BATTERY to 0),
            List(Gauges.VIEW) { i -> 16.7f + (if (i % 37 == 20) 14f else 0f) + (i * 7 % 5) * .25f })
    }
}

/**
 * Lee cómo va la consola, sin permisos especiales. Android cierra muchas de estas puertas a las apps, y cuáles depende del fabricante:
 * lo que aquí no se puede leer, no se ofrece en los ajustes ([gone]). No se debe llamar desde el hilo que dibuja.
 */
class Gauges(private val ctx: Context) {
    private var pulse = IntArray(7)
    private var at = 0L
    private var spent = 0L
    private var threads = emptyMap<String, Long>()
    /** Las imágenes por segundo y lo fluido que ha ido en el último minuto. */
    private val fps = ArrayDeque<Float>()
    private val pace = ArrayDeque<Int>()
    private val memory = ActivityManager.MemoryInfo()

    /** Lo primero que se lee al volver al juego no cuenta para la variación: ahí está el tirón de cerrar el menú. */
    private var first = true

    /** Se empieza a contar desde ahora: hay que llamarlo cada vez que el juego vuelve a moverse. */
    @Synchronized fun start() { first = true; pulse = Puente.pulse(); at = SystemClock.elapsedRealtime(); spent = ticks("/proc/self/stat"); threads = emptyMap() }

    /** Lo que ha pasado desde la última vez, solo de lo que se pide. */
    @Synchronized fun read(want: Set<Datum>): Reading {
        val now = SystemClock.elapsedRealtime(); val gone = ((now - at) / 1000f).coerceAtLeast(.001f); val a = pulse; val b = Puente.pulse(); pulse = b; at = now
        val text = HashMap<Datum, String>(); val level = HashMap<Datum, Int>()
        fun put(d: Datum, t: String?, l: Int? = null) { if (t != null) { text[d] = t; if (l != null) level[d] = l } }

        val seen = ((b[3] - b[4]) - (a[3] - a[4])) / gone; val beat = Beat(a, b); val flow = flow(beat)
        if (!first) { fps += seen; pace += flow; if (fps.size > 60) { fps.removeFirst(); pace.removeFirst() } }; first = false
        put(Datum.FPS, "${Math.round(seen)}", flow)
        if (fps.isNotEmpty()) put(Datum.VARY, "${Math.round(fps.min())} – ${Math.round(fps.max())}", pace.max())
        put(Datum.SPEED, percent(beat.speed), if (beat.seconds < .3f) 0 else grade(1 - beat.speed, .07f, .2f))
        val view = Puente.view(VIEW); val took = view.drop(2)
        if (took.isNotEmpty()) put(Datum.MS, short(took.takeLast(30).average().toFloat()) + " ms", flow)
        if (view[0] > 0) put(Datum.SIZE, "${view[0].toInt()}×${view[1].toInt()}")

        if (Datum.CPU in want) { val t = ticks("/proc/self/stat"); (((t - spent) / HZ) / gone / CORES).coerceIn(0f, 1f).let { put(Datum.CPU, percent(it), grade(it, .75f, .9f)) }; spent = t }
        if (Datum.CORE in want) {
            val t = File("/proc/self/task").list().orEmpty().associateWith { ticks("/proc/self/task/$it/stat") }
            // Uno que no estaba la vez anterior no dice cuánto ha gastado en este rato.
            if (threads.isNotEmpty()) (t.maxOf { (k, v) -> v - (threads[k] ?: v) } / HZ / gone).coerceIn(0f, 1f).let { put(Datum.CORE, percent(it), grade(it, .85f, .97f)) }
            threads = t
        }
        if (Datum.CLOCK in want) clocks.mapNotNull { peek(it)?.toFloatOrNull() }.maxOrNull()?.let { put(Datum.CLOCK, short(it / 1e6f) + " GHz") }
        if (Datum.GPU in want) gpu?.let(::peek)?.let(::busy)?.let { put(Datum.GPU, percent(it), grade(it, .85f, .97f)) }
        val hot = (Datum.HEAT in want || Datum.WARM in want) && hot()
        if (Datum.HEAT in want) heat.mapNotNull { peek(it)?.let(::degrees) }.maxOrNull()?.let { put(Datum.HEAT, "${Math.round(it)} °C", if (hot) 2 else grade(it, 70f, 85f)) }
        if (Datum.RAM in want) {
            ctx.getSystemService(ActivityManager::class.java).getMemoryInfo(memory); val used = memory.totalMem - memory.availMem
            put(Datum.RAM, "${short(used / GB)} / ${short(memory.totalMem / GB)} GB", if (memory.lowMemory) 2 else grade(used.toFloat() / memory.totalMem, .85f, .93f))
        }
        if (Datum.WARM in want || Datum.BATTERY in want || Datum.POWER in want) battery(ctx)?.let { i ->
            i.getIntExtra("temperature", 0).takeIf { it > 0 }?.let { it / 10f }?.let { put(Datum.WARM, "${Math.round(it)} °C", if (hot) 2 else grade(it, 40f, 45f)) }
            (i.getIntExtra("level", 0).toFloat() / i.getIntExtra("scale", 100).coerceAtLeast(1)).let { put(Datum.BATTERY, percent(it), grade(1 - it, .8f, .9f)) }
            put(Datum.POWER, if (i.getIntExtra("plugged", 0) != 0) "Cargando" else watts(current(ctx), i.getIntExtra("voltage", 0))?.let { short(it) + " W" })
        }
        if (Datum.TIME in want) put(Datum.TIME, java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("H:mm")))
        return Reading(text, level, took, 1000f / (Math.round(b[2] / 1000f).takeIf { it > 1 } ?: 60))
    }

    /** Android dice que está bajando la velocidad porque la consola se ha calentado. */
    private fun hot() = android.os.Build.VERSION.SDK_INT >= 29 && ctx.getSystemService(PowerManager::class.java).currentThermalStatus >= PowerManager.THERMAL_STATUS_MODERATE

    companion object {
        /** Cuántas imágenes caben en la gráfica. */
        const val VIEW = 120
        private const val GB = 1024f * 1024 * 1024
        private val CORES = Runtime.getRuntime().availableProcessors()
        private val HZ by lazy { android.system.Os.sysconf(android.system.OsConstants._SC_CLK_TCK).coerceAtLeast(1).toFloat() }

        private val clocks by lazy { (0 until CORES).map { "/sys/devices/system/cpu/cpu$it/cpufreq/scaling_cur_freq" }.filter { peek(it)?.toFloatOrNull() != null } }
        private val heat by lazy {
            // Hay consolas que no dejan ver la lista de sensores, pero sí leerlos.
            val all = (File("/sys/class/thermal").list()?.filter { it.startsWith("thermal_zone") } ?: List(40) { "thermal_zone$it" }).mapNotNull { z -> val d = "/sys/class/thermal/$z"; peek("$d/type")?.let { t -> "$d/temp".takeIf { f -> peek(f)?.let(::degrees) != null }?.let { t to it } } }
            processor(all)
        }
        private val gpu by lazy {
            val devfreq = File("/sys/class/devfreq").list().orEmpty().filter { n -> listOf("gpu", "mali", "kgsl").any { it in n } }.map { "/sys/class/devfreq/$it/load" }
            (listOf("/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage", "/sys/class/misc/mali0/device/utilization", "/sys/kernel/gpu/gpu_busy", "/sys/module/ged/parameters/gpu_loading") + devfreq).firstOrNull { f -> peek(f)?.let(::busy) != null }
        }

        /** Lo que no se puede leer en esta consola. Se mira una vez. */
        fun gone(ctx: Context): Set<Datum> = missing ?: buildSet {
            val t = SystemClock.elapsedRealtime()
            if (clocks.isEmpty()) add(Datum.CLOCK); if (gpu == null) add(Datum.GPU); if (heat.isEmpty()) add(Datum.HEAT)
            val i = battery(ctx); if (i == null || i.getIntExtra("temperature", 0) <= 0) add(Datum.WARM)
            if (i == null || !i.getBooleanExtra("present", true)) add(Datum.BATTERY)
            if (watts(current(ctx), i?.getIntExtra("voltage", 0) ?: 0) == null) add(Datum.POWER)
            android.util.Log.i("Cartucho", "panel: temperaturas en ${heat.size} sitios, gráfica en $gpu, sin " + joinToString { it.name } + ", en ${SystemClock.elapsedRealtime() - t} ms")
        }.also { missing = it }
        @Volatile private var missing: Set<Datum>? = null

        private fun battery(ctx: Context) = ctx.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        private fun current(ctx: Context) = ctx.getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        private fun peek(f: String) = runCatching { File(f).readText().trim() }.getOrNull()?.ifEmpty { null }
        private fun ticks(f: String) = peek(f)?.let(::spentBy) ?: 0L
        private fun short(v: Float) = String.format(Locale.forLanguageTag("es"), "%.1f", v)
        private fun percent(v: Float) = "${Math.round(v * 100)} %"
    }
}

/** 0 si está bien, 1 a partir de [some] y 2 a partir de [bad]. */
internal fun grade(v: Float, some: Float, bad: Float) = if (v >= bad) 2 else if (v >= some) 1 else 0

/**
 * Cómo de fluido va: mal si el juego pierde velocidad, o si la pantalla se salta imágenes que el juego sí ha hecho.
 * Que haya pocas no es malo por sí solo: en los logotipos y las cargas casi no cambia nada, y muchos juegos van a 30.
 */
internal fun flow(b: Beat) = if (b.seconds < .3f) 0 else maxOf(grade(1 - b.speed, .07f, .2f), grade(1 - b.seen, .1f, .25f))

/** Lo que ha trabajado un proceso o un hilo, según su archivo «stat». El nombre va entre paréntesis y puede llevar espacios y más paréntesis. */
internal fun spentBy(stat: String): Long = stat.substringAfterLast(')').trim().split(' ').let { (it.getOrNull(11)?.toLongOrNull() ?: 0) + (it.getOrNull(12)?.toLongOrNull() ?: 0) }

/** Grados de un sensor: cada fabricante los da a su manera, en milésimas, en décimas o enteros. Lo que no puede ser una temperatura de una consola encendida no vale. */
internal fun degrees(s: String): Float? = s.toFloatOrNull()?.let { if (it > 1000) it / 1000 else if (it > 150) it / 10 else it }?.takeIf { it in 5f..130f }

/** De todos los sensores (nombre y archivo), los del procesador; si ninguno dice que lo es, los del chip entero. */
internal fun processor(all: List<Pair<String, String>>): List<String> = listOf(listOf("cpu"), listOf("soc", "tsens", "mtkts", "ap_", "ap-", "big", "little"))
    .firstNotNullOfOrNull { names -> all.filter { (t, _) -> t.lowercase().let { n -> names.any { it in n } && listOf("gpu", "batt", "chg", "charger").none { it in n } } }.map { it.second }.ifEmpty { null } }.orEmpty()

/** La parte de la gráfica que se usa, de 0 a 1: «37 %», «37» o, en otros, «37@850000000». */
internal fun busy(s: String): Float? = Regex("^(\\d{1,3})(?:\\s*%|\\s*@.*|\\s*)$").find(s)?.groupValues?.get(1)?.toFloatOrNull()?.takeIf { it <= 100 }?.let { it / 100 }

/** Vatios, con la corriente en microamperios y el voltaje en milivoltios. Hay consolas que dan la corriente en miliamperios: jugando, menos de 15 no puede ser. */
internal fun watts(current: Int, millivolts: Int): Float? {
    if (current == 0 || current == Int.MIN_VALUE || millivolts <= 0) return null
    val i = Math.abs(current.toLong()); return (if (i < 15_000) i / 1000f else i / 1e6f) * millivolts / 1000
}
