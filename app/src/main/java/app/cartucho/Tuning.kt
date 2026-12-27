package app.cartucho

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.PixelCopy
import com.swordfish.libretrodroid.GLRetroView
import kotlinx.coroutines.delay
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/** Lo que enseña la pantalla de optimizar: la pregunta, la espera y el resultado. */
sealed interface Tune {
    /** [at]: cuándo se guardó el momento más lento de este juego; 0 si no hay ninguno. */
    class Ask(val at: Long) : Tune
    /** [doing]: los ajustes que se están probando. [step]: cuántas pruebas van. [real]: a la velocidad del juego, y no corriendo todo lo que puede. */
    class Run(val doing: String, val step: Int, val real: Boolean = false) : Tune
    class Done(val report: Report) : Tune
    /** Se cierra para volver a la partida. */
    data object Leave : Tune
}

/** El resultado: [before] y [after] son lo fluido que va (1 es todo) y [changes], los ajustes que han cambiado, con lo que tienen ahora. [nicer]: ha subido la definición. */
class Report(val before: Float, val after: Float, val changes: List<Pair<String, String>>, val nicer: Boolean, spare: Boolean = false, failed: Boolean = false) {
    val full = after >= Search.FULL || spare
    /** Se enseñan los números: solo cuando dicen algo. */
    val numbers = !failed && !spare && before > 0 && minOf(before, after) < Search.FULL
    val title = when {
        failed -> "No se ha podido probar"
        changes.isEmpty() && full -> "Ya va lo mejor posible"
        changes.isEmpty() -> "No puede ir mejor"
        full && before < Search.FULL && !spare -> "Ahora va fluido"
        full && nicer -> "Ahora se ve mejor"
        full -> "Listo"
        else -> "Va mejor, pero no del todo"
    }
    val text = when {
        failed -> "El juego se cierra al repetir esta escena. Prueba en otro momento de la partida. Sus ajustes siguen como estaban."
        spare -> "A tu consola le sobra fuerza con este juego. Si notas algún tirón, es del propio juego."
        changes.isEmpty() && full -> "A este juego le van bien los ajustes que ya tenía."
        changes.isEmpty() -> "Los ajustes que ya tenía son los que mejor le van. Este juego pide más de lo que da esta consola."
        full && nicer && before >= Search.FULL -> "A la consola le sobra fuerza, así que la he usado en la imagen."
        full -> "Estos ajustes son los que mejor se ven sin que vaya lento."
        else -> "Es lo máximo que da esta consola con este juego."
    }
}

/** Prueba de verdad unos ajustes en el juego que está abierto. Se llama fuera del hilo de la pantalla, porque espera a la gráfica. */
class Tuning(val setup: Setup, private val book: Notebook, shown: Int, private val power: PowerManager) {
    val search = Search(setup.recipe, setup.factory, shown)
    /** La última vez que se ha visto avanzar. Si pasa demasiado, es que el juego se ha colgado. */
    @Volatile var alive = SystemClock.elapsedRealtime(); private set
    fun beat() { alive = SystemClock.elapsedRealtime() }
    fun next() = search.next(setup.before, book.trials)

    suspend fun attempt(t: Try, scene: ByteArray, v: GLRetroView): Trial {
        cool(); Puente.still(true)
        if (!back(v, scene)) return Trial(t.values, t.real, 0f, how = How.UGLY)
        val head = race(HEAD, 10f)
        if (t.real) return pace().let { Trial(t.values, true, if (it.seconds < 1) 0f else it.speed * (it.seen + .05f).coerceAtMost(1f), it.speed) } // Alguna imagen suelta que falte no se nota.
        // La misma imagen de la misma escena, con unos ajustes y con otros.
        if (head.size == HEAD + 2) picture(v)?.let { p -> if (book.good == null && search.whole(t.values)) book.picture(p) else if (ugly(book.good, p, search.risky(t.values))) return Trial(t.values, false, 0f, how = How.UGLY) }
        val run = race(LONG, 4f); var p = paceOf(run)
        // La primera vez el emulador prepara los efectos de la escena, y eso da tirones que luego no se repiten. Si es por eso, se mide otra vez.
        if ((p.speed < Search.GOOD || p.low < 1) && p.usual >= Search.GOOD) { back(v, scene); race(HEAD, 10f); paceOf(race(LONG, 4f)).let { if (it.speed > p.speed) p = it } }
        android.util.Log.i("Optimizar", "%s: %.2f, lo peor %.2f, normal %.2f; %d imágenes a %.2f por segundo y %.2f s de sonido".format(t.values, p.speed, p.low, p.usual, run.size - 2, run[0], run[1]))
        return Trial(t.values, false, p.speed, p.low)
    }

    /** Vuelve al principio de la escena. */
    fun back(v: GLRetroView, scene: ByteArray): Boolean { beat(); return runCatching { v.unserializeState(scene) }.getOrDefault(false).also { beat() } }

    private suspend fun race(count: Int, limit: Float): FloatArray { beat(); Puente.race(count, limit, 0); while (true) { delay(20); Puente.times()?.let { beat(); return it } } }

    /** A velocidad normal, como se juega. Si no llega, el Puente tarda unos segundos en saber cómo se ve mejor, así que cuenta lo que venga después. */
    private suspend fun pace(): Beat {
        Puente.still(false); delay(600); var a = Puente.pulse(); delay(4000); var b = Puente.pulse(); beat()
        if (Beat(a, b).let { it.speed < Search.FULL || it.seen < .95f }) { a = b; delay(4000); b = Puente.pulse() }; Puente.still(true); beat()
        val r = Beat(a, b); android.util.Log.i("Optimizar", "normal: velocidad %.2f, visto %.2f de %d imágenes".format(r.speed, r.seen, b[3] - a[3]))
        return r
    }

    /** Con la consola muy caliente, Android la frena y la medida saldría mal: se la deja descansar un poco. */
    private suspend fun cool() { if (android.os.Build.VERSION.SDK_INT >= 29) for (i in 0 until 20) { if (power.currentThermalStatus < PowerManager.THERMAL_STATUS_SEVERE) return; delay(1000); beat() } }

    private suspend fun picture(v: GLRetroView): IntArray? {
        delay(80); val b = Bitmap.createBitmap(160, 120, Bitmap.Config.ARGB_8888)
        val ok = suspendCoroutine { c -> runCatching { PixelCopy.request(v, b, { r -> c.resume(r == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper())) }.onFailure { c.resume(false) } }
        return if (!ok) null else IntArray(160 * 120).also { b.getPixels(it, 0, 160, 0, 0, 160, 120) }.let { sketch(it, 160, 120) }
    }

    companion object {
        /** Imágenes que se dejan pasar antes de medir, y las que se miden. */
        private const val HEAD = 60
        private const val LONG = 240
        /** Sin avanzar en este tiempo (milisegundos), el juego se ha colgado. */
        const val STUCK = 40_000
        fun file(c: android.content.Context) = java.io.File(c.filesDir, "pruebas.txt")
    }
}
