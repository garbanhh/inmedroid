package app.cartucho

import java.io.File

// Busca los mejores ajustes de un juego para la consola en la que está.
// Repite la misma escena con distintos ajustes, sin el tope de la pantalla, y se queda con lo que mejor se ve sin que el juego vaya lento.
// Aquí está lo que se decide, que no sabe nada de Android; probarlo de verdad lo hace PlayActivity. Ver docs/tecnica/Optimizar un juego.md.

/** Ajustes de un emulador que no están como de fábrica: clave y valor. */
typealias Values = Map<String, String>

/**
 * Algo que se puede quitar para ganar velocidad.
 * [loss]: cuánto se nota, de 1 a 5. [risky]: en algún juego deja la imagen mal, así que se compara con la buena.
 * [trial]: lo que además hace falta para medirlo, cuando el emulador solo lo aplica si ve que va lento.
 */
class Step(val loss: Int, vararg set: Pair<String, String>, val risky: Boolean = false, val trial: Values = emptyMap()) { val set: Values = mapOf(*set) }

/**
 * Lo que se puede mover en un emulador. [size] es el ajuste de definición y [sizes] sus valores, de menos a más, con los puntos que mide cada uno de ancho.
 * [threads]: repartos de trabajo entre núcleos. No quitan nada, pero según la consola ayudan o estorban, así que se prueban.
 * [steps]: de lo que menos se nota a lo que más. [ratio]: la forma de la imagen entera, para saber cuánto ocupa en la pantalla.
 * [extras]: los que se pueden subir por encima de lo de fábrica. Si alguien lo ha hecho y el juego va bien así, se queda.
 */
class Recipe(val size: String = "", val sizes: List<Pair<String, Int>> = emptyList(), val threads: List<Values> = emptyList(), val steps: List<Step> = emptyList(), val ratio: Float = 4 / 3f, val extras: List<String> = emptyList()) {
    /** Todos los ajustes que toca. Los demás los deja como estén. */
    val keys = (listOf(size).filter { it.isNotEmpty() } + threads.flatMap { it.keys } + steps.flatMap { it.set.keys } + extras).distinct()
    /** El valor lo pone algún escalón, no una persona. */
    fun ours(k: String, v: String) = steps.any { it.set[k] == v } || threads.any { it[k] == v }
    /** Alguien ha puesto [v] para que el juego quede mejor que con [def]. Un número más bajo no es un adorno: es un recorte. */
    fun extra(k: String, v: String, def: String?) = k in extras && !ours(k, v) && !(number(v) ?: 0f).let { n -> number(def)?.let { n < it } ?: false }
    private fun number(v: String?) = v?.trimEnd('%')?.toFloatOrNull()
}

/** Lo que hace falta para optimizar un juego: la receta, los ajustes de los que se parte y los que tiene ahora, sin repetir lo que está igual. */
class Setup(val recipe: Recipe, val factory: Values, val before: Values)
/**
 * Hay ajustes que existen para arreglar juegos que se ven mal. Si alguien ha elegido uno a propósito, se respeta y no se prueba otra cosa.
 * [factory] y [now]: los valores de fábrica y los de ahora de todos los ajustes de la receta.
 */
fun setupOf(r: Recipe, factory: Values, now: Values): Setup {
    val fixed = now.filter { (k, v) -> factory[k] != v && !r.ours(k, v) && r.steps.any { it.risky && k in it.set } }; val from = factory + fixed
    return Setup(Recipe(r.size, r.sizes, r.threads, r.steps.filter { s -> s.set.keys.none { it in fixed } }, r.ratio, r.extras), from, now.filter { (k, v) -> from[k] != v })
}

private class Cook(lib: String) {
    private val prefix = PREFIXES[lib].orEmpty()
    private fun p(l: Array<out Pair<String, String>>) = l.map { (k, v) -> prefix + k to v }
    fun step(loss: Int, vararg set: Pair<String, String>, risky: Boolean = false, trial: Pair<String, String>? = null) = Step(loss, *p(set).toTypedArray(), risky = risky, trial = p(listOfNotNull(trial).toTypedArray()).toMap())
    fun with(vararg set: Pair<String, String>) = p(set).toMap()
    fun key(k: String) = prefix + k
    fun keys(vararg k: String) = k.map(::key)
}

/**
 * La receta de cada emulador. Los de las consolas antiguas no tienen: van sobrados.
 * No están los ajustes que no se notan en la velocidad, ni los que el juego solo mira al encenderse: aquí se sigue la partida donde estaba.
 */
fun recipeOf(lib: String): Recipe = with(Cook(lib)) { when (lib) {
    "ppsspp" -> Recipe(key("internal_resolution"), listOf("480x272" to 480, "960x544" to 960, "1440x816" to 1440, "1920x1088" to 1920), ratio = 16 / 9f, extras = keys("texture_scaling_level", "locked_cpu_speed"), steps = listOf(
        step(1, "texture_anisotropic_filtering" to "disabled"), step(1, "lower_resolution_for_effects" to "Balanced", "depth_raster" to "off"), step(3, "internal_resolution" to "480x272"),
        step(2, "skip_gpu_readbacks" to "enabled", risky = true), step(3, "frameskip" to "1", "auto_frameskip" to "enabled", trial = "auto_frameskip" to "disabled"),
        step(4, "frameskip" to "2", "auto_frameskip" to "enabled", trial = "auto_frameskip" to "disabled"), step(5, "skip_buffer_effects" to "enabled", risky = true)))
    "flycast" -> Recipe(key("internal_resolution"), listOf("320x240" to 320, "640x480" to 640, "960x720" to 960, "1280x960" to 1280, "1920x1440" to 1920), extras = keys("sh4clock", "anisotropic_filtering"), steps = listOf(
        step(1, "delay_frame_swapping" to "disabled"), step(1, "anisotropic_filtering" to "off"), step(2, "auto_skip_frame" to "some"), step(2, "enable_dsp" to "disabled"),
        step(3, "alpha_sorting" to "per-strip (fast, least accurate)"), step(3, "sh4clock" to "160"), step(4, "internal_resolution" to "320x240"), step(4, "frame_skipping" to "1")))
    "mupen64plus_next_gles3" -> Recipe(key("43screensize"), listOf("320x240" to 320, "640x480" to 640, "960x720" to 960, "1280x960" to 1280), threads = listOf(with("ThreadedRenderer" to "True")), extras = keys("txEnhancementMode", "MultiSampling", "FXAA"), steps = listOf(
        step(1, "HybridFilter" to "False", "EnableLODEmulation" to "False"), step(1, "EnableCopyDepthToRDRAM" to "Off", risky = true), step(3, "43screensize" to "320x240"), step(3, "EnableCopyColorToRDRAM" to "Off", risky = true)))
    "dolphin" -> Recipe(key("efb_scale"), listOf("1" to 640, "2" to 1280, "3" to 1920, "4" to 2560), extras = keys("anti_aliasing", "max_anisotropy", "pixel_lighting", "cpu_clock_rate"), steps = listOf(
        step(2, "cpu_clock_rate" to "0.80"), step(2, "vi_skip" to "enabled"), step(3, "cpu_clock_rate" to "0.60"), step(4, "cpu_clock_rate" to "0.50")))
    "armsx2" -> Recipe(key("upscale"), listOf("1x" to 640, "2x" to 1280, "3x" to 1920, "4x" to 2560), threads = listOf(with("vu1_thread" to "on")), extras = keys("fxaa", "anisotropic_filtering", "blending_accuracy", "ee_cycle_rate"), steps = listOf(
        step(1, "hw_download_mode" to "Unsynchronized", risky = true), step(2, "blending_accuracy" to "Minimum", "mipmapping" to "disabled"), step(2, "ee_cycle_rate" to "75%"), step(3, "ee_cycle_skip" to "mild"),
        step(3, "hw_download_mode" to "Disabled", risky = true), step(4, "ee_cycle_rate" to "60%", "ee_cycle_skip" to "moderate"), step(5, "ee_cycle_rate" to "50%")))
    "azahar" -> Recipe(key("resolution_factor"), listOf("1" to 400, "2" to 800, "3" to 1200, "4" to 1600), ratio = 400 / 480f, extras = keys("texture_filter", "cpu_clock_percentage"), steps = listOf(
        step(1, "shaders_accurate_mul" to "disabled", risky = true), step(2, "cpu_clock_percentage" to "75"), step(3, "cpu_clock_percentage" to "50"), step(5, "cpu_clock_percentage" to "25")))
    "citra" -> Recipe(key("resolution_factor"), listOf("1x (Native)" to 400, "2x" to 800, "3x" to 1200), ratio = 400 / 480f)
    "pcsx_rearmed" -> Recipe(key("neon_enhancement_enable"), listOf("disabled" to 320, "enabled" to 640), steps = listOf(
        step(1, "spu_thread" to "enabled"), step(2, "spu_reverb" to "disabled", "spu_interpolation" to "off"), step(4, "frameskip_type" to "fixed_interval")))
    "fbneo" -> Recipe(extras = keys("cpu-speed-adjust", "sample-interpolation", "fm-interpolation"), steps = listOf(step(1, "sample-interpolation" to "disabled", "fm-interpolation" to "disabled"), step(3, "fixed-frameskip" to "1"), step(4, "cpu-speed-adjust" to "80%"), step(4, "fixed-frameskip" to "2")))
    // MAME cuenta las que se salta de cada doce: 6 es una de cada dos.
    "mame2003_plus" -> Recipe(steps = listOf(step(1, "sample_rate" to "22050"), step(3, "frameskip" to "6"), step(4, "frameskip" to "8")))
    // La Saturn ya viene con lo más ligero y saltando imágenes: solo queda probar quién calcula los suelos.
    "yabasanshiro" -> Recipe(key("resolution_mode"), listOf("original" to 320, "2x" to 640, "4x" to 1280), extras = keys("rbg_resolution_mode"), steps = listOf(step(1, "rbg_use_compute_shader" to "enabled", risky = true)))
    "opera" -> Recipe(key("high_resolution"), listOf("disabled" to 320, "enabled" to 640), extras = keys("cel_speed"), steps = listOf(step(1, "dsp_threaded" to "enabled", risky = true), step(3, "vdlp_bypass_clut" to "enabled", risky = true)))
    // De las consolas antiguas, la única que puede ir justa: el 32X lleva dos procesadores, y aquí se imitan paso a paso.
    "picodrive" -> Recipe(extras = keys("overclk68k", "fm_filter"), steps = listOf(step(4, "renderer" to "fast", risky = true)))
    // En la DS no hay nada que quitar: dibuja siempre igual. Lo que sí hay es otra forma de leer la memoria, que según el juego y la consola ayuda o falla.
    "melondsds" -> Recipe(steps = listOf(step(1, "jit_fast_memory" to "enabled", risky = true)))
    "virtualjaguar" -> Recipe(extras = keys("true_color", "risc_clock_scale", "m68k_clock_scale"), steps = listOf(step(2, "usefastblitter" to "enabled", risky = true)))
    "mgba" -> Recipe(steps = listOf(step(3, "frameskip" to "fixed_interval")), ratio = 1.5f)
    else -> Recipe()
} }

/** Lo rápido que va: [speed] es 1 si va a la velocidad del juego; [low], lo mismo en el peor medio segundo, y [usual], sin contar los tirones. */
class Pace(val speed: Float, val low: Float, val usual: Float)

/** [times]: las imágenes por segundo del juego, los segundos de sonido que ha hecho y, detrás, lo que ha tardado cada imagen. */
fun paceOf(times: FloatArray): Pace {
    val fps = times[0].takeIf { it > 1 } ?: 60f; val t = times.drop(2); if (t.isEmpty()) return Pace(0f, 0f, 0f)
    // Algunos avanzan más de una imagen en cada vuelta. El sonido, que va siempre a su ritmo, dice cuánto ha avanzado el juego de verdad.
    val more = (times[1] * fps / t.size).takeIf { it in 1.4f..4.2f } ?: 1f
    // Otros frenan solos para no pasarse, o lo hacen al saltar imágenes. No se sabe hasta dónde llegarían, pero a su velocidad van.
    if (t.size > HALF && t.count { it * fps / more in .94f..1.06f } > t.size * .8f) return Pace(Search.GOOD, 1f, Search.GOOD)
    fun speed(l: List<Float>) = more * l.size / (l.sum() * fps).coerceAtLeast(1e-6f)
    return Pace(speed(t), if (t.size <= HALF) speed(t) else t.windowed(HALF, HALF / 3).minOf(::speed), t.chunked(TURN).filter { it.size == TURN }.map(::speed).sorted().let { it.getOrElse(it.size / 2) { speed(t) } })
}
private const val HALF = 30
/** Muchos juegos solo cambian la imagen una vez de cada dos, tres o cuatro. Así cada grupo pesa lo mismo. */
private const val TURN = 12

/** Una prueba. [real]: a velocidad normal, como se juega; entonces [speed] es lo fluido que va y [low], solo la velocidad. Si no, corriendo todo lo que puede. */
class Trial(val values: Values, val real: Boolean, val speed: Float, val low: Float = speed, val how: How = How.OK)
enum class How { OK, CLOSED, UGLY }

/** Lo siguiente que hay que hacer: probar algo o terminar. */
sealed interface Next
class Try(val values: Values, val real: Boolean = false) : Next
/** Se acabó: lo que hay que dejar puesto y lo fluido que va. Sin [values], no se ha podido probar nada. [spare]: a la consola le sobra fuerza, aunque se escape alguna imagen. */
class End(val values: Values?, val speed: Float, val spare: Boolean = false) : Next

/**
 * Decide qué probar. No guarda nada: con las pruebas hechas dice siempre lo mismo, así que se puede cerrar y abrir el juego entre medias.
 * [factory]: cómo vienen de fábrica los ajustes de la receta. [shown]: los puntos de ancho que ocupa el juego en la pantalla.
 */
class Search(private val r: Recipe, private val factory: Values, private val shown: Int) {
    private fun clean(v: Values) = v.filter { (k, x) -> factory[k] != x }
    private fun with(base: Values, steps: Collection<Int>) = clean(steps.sorted().fold(base) { v, i -> v + r.steps[i].set })
    private fun Step.isIn(v: Values) = set.all { (k, x) -> v[k] == x }
    /** Lleva algo que en algún juego deja la imagen mal. */
    fun risky(v: Values) = r.steps.any { it.risky && it.isIn(v) }
    /** No se le ha quitado nada, así que su imagen sirve para comparar. */
    fun whole(v: Values) = r.steps.none { it.isIn(v) } && r.threads.none { t -> t.all { (k, x) -> v[k] == x } }
    /** Todos los ajustes de la receta, con los que solo hacen falta para medir. */
    fun full(t: Try) = factory + t.values + if (t.real) emptyMap() else r.steps.filter { it.isIn(t.values) }.fold(emptyMap()) { a, s -> a + s.trial }

    /** [before]: lo que había puesto al empezar. */
    fun next(before: Values, done: List<Trial>): Next = Turn(clean(before), done).next()

    /** Una decisión, con las pruebas que hay hasta ahora. */
    private inner class Turn(private val first: Values, done: List<Trial>) {
        private val reals = done.filter { it.real }
        private val races = done.filter { !it.real }.map { t -> if (reals.any { it.values == t.values && it.how != How.OK }) Trial(t.values, false, 0f, how = How.CLOSED) else t }
        private val falls = done.count { it.how == How.CLOSED }
        private fun of(v: Values) = races.find { it.values == v }
        /** Lo que tiene que sobrar en una carrera. Si algo que parecía ir sobrado luego no va fluido, en esta consola hace falta más. */
        private val need = reals.filter { it.how == How.OK && it.speed < FULL }.mapNotNull { of(it.values)?.speed }.maxOrNull()?.let { it * 1.08f }?.coerceIn(GOOD, PLENTY) ?: GOOD
        /** Con el doble de fuerza de la necesaria y el juego a su velocidad, si se escapan imágenes no es por la consola: el juego las hace a rachas, o estaba cargando. Quitarle cosas no lo arregla. */
        private fun plenty(t: Trial) = t.how == How.OK && t.speed >= PLENTY && t.low >= 1 && reals.any { it.values == t.values && it.low >= FULL }
        /** [more]: cuánto más de lo normal tiene que sobrar. Si se ha visto a velocidad normal, eso es lo que cuenta. */
        private fun ok(t: Trial, more: Float = 1f): Boolean {
            if (t.how != How.OK) return false
            if (!plenty(t)) reals.find { it.values == t.values }?.let { if (it.speed < FULL) return false else if (more == 1f) return true }
            return t.speed >= need * more && t.low >= more
        }

        fun next(): Next {
            if (falls >= FALLS || races.size >= MOST) return confirm(best() ?: return End(null, 0f))
            // Cómo va ahora. Si no va sobrado, también a velocidad normal, para poder decir cuánto mejora.
            val now = of(first) ?: return Try(first)
            if (now.how == How.OK && now.speed < SPARE * GOOD && reals.none { it.values == first }) return Try(first, true)
            // Se parte de lo de fábrica, con los adornos que se hayan puesto si la consola puede con ellos.
            var base = if (ok(now)) first.filter { (k, v) -> r.extra(k, v, factory[k]) } else emptyMap(); var b = of(base) ?: return Try(base)
            if (base.isNotEmpty() && !ok(b)) { base = emptyMap(); b = of(base) ?: return Try(base) }
            return if (ok(b)) up(base) else down(base, b)
        }

        /** Le sobra: a ver hasta dónde puede subir la definición. */
        private fun up(base: Values): Next {
            var top = base; val at = r.sizes.indexOfFirst { it.first == factory[r.size] }
            for ((v, wide) in if (at < 0) emptyList() else r.sizes.drop(at + 1)) {
                if (wide > shown * 2.05f) break // Más puntos de los que caben en la pantalla no se ven.
                val p = base + (r.size to v); val t = of(p) ?: return Try(p)
                if (!ok(t, if (wide > shown * 1.3f) SPARE else 1f)) break
                top = p
            }
            return confirm(top)
        }

        /** No llega: a ver qué es lo menos que hay que quitarle. */
        private fun down(base: Values, b: Trial): Next {
            // Repartir el trabajo no quita nada, así que va lo primero. Se queda solo si de verdad ayuda en esta consola.
            var start = base; var now = b
            for (th in r.threads) { val p = clean(start + th); val t = of(p) ?: return Try(p); if (t.how == How.OK && t.speed > now.speed * GAIN) { start = p; now = t } }
            if (ok(now)) return confirm(start)

            val ladder = ladder(); if (ladder.isEmpty()) return confirm(start)
            // El primer escalón con el que llega, partiendo por la mitad cada vez.
            var no = 0; var yes = ladder.size
            while (yes - no > 1) { val mid = (no + yes) / 2; val p = with(start, ladder.take(mid)); val t = of(p) ?: return Try(p); if (ok(t)) yes = mid else no = mid }
            var kept = ladder.take(yes).toSet(); val all = of(with(start, kept)) ?: return Try(with(start, kept))
            val enough = ok(all)
            if (!enough) kept = ladder.indices.map { ladder.take(it + 1) }.filter { l -> of(with(start, l))?.how == How.OK }.maxByOrNull { l -> of(with(start, l))!!.speed }?.toSet() ?: emptySet()
            // Lo que no sirve en este juego se devuelve a su sitio: si el que va justo es el procesador, bajar la definición no arregla nada.
            val mark = of(with(start, kept))?.speed ?: now.speed
            fun still(t: Trial) = if (enough) ok(t) else t.how == How.OK && t.speed >= mark * .97f
            if (enough && kept.size > 2) { val p = with(start, setOf(ladder[yes - 1])); val t = of(p) ?: return Try(p); if (ok(t)) return confirm(p) }
            for (i in kept.sortedByDescending { r.steps[it].loss }) {
                val p = with(start, kept - i); if (p == with(start, kept)) { kept = kept - i; continue }
                val t = of(p) ?: return Try(p); if (still(t)) kept = kept - i
            }
            return confirm(with(start, kept))
        }

        /** Los escalones que se pueden usar: sin los que cierran el juego o estropean la imagen. */
        private fun ladder(): List<Int> {
            val fine = races.filter { it.how == How.OK }; val out = HashSet<Int>()
            for (t in races) if (t.how != How.OK) {
                // La culpa es de lo que lleva esta prueba y no lleva ninguna de las que han ido bien; antes, de lo que se sabe que es delicado.
                val new = r.steps.indices.filter { i -> r.steps[i].isIn(t.values) && fine.none { r.steps[i].isIn(it.values) } }
                out += new.filter { r.steps[it].risky }.ifEmpty { new }
            }
            return r.steps.indices - out
        }

        private fun loss(v: Values) = r.steps.sumOf { s -> if (s.isIn(v)) s.loss else 0 } * 100 - r.sizes.indexOfFirst { it.first == (v[r.size] ?: factory[r.size]) }
        /** Si no se puede seguir probando: lo más bonito de lo que llega o, si nada llega, lo más rápido. */
        private fun best() = races.filter { it.how == How.OK }.let { l -> (l.filter(::ok).minByOrNull { loss(it.values) } ?: l.maxByOrNull { it.speed })?.values }

        /** Los ajustes elegidos, a velocidad normal: como se va a jugar. Si no va fluido, se sigue buscando con el listón más alto. */
        private fun confirm(v: Values): Next {
            val t = reals.find { it.values == v }
            if (t?.how == How.OK && (t.speed >= FULL || of(v)?.let(::plenty) == true)) return End(v, t.speed, t.speed < FULL)
            if (t == null && reals.size < REALS && falls < FALLS + 2) return Try(v, true)
            // Nada va fluido del todo. De lo visto a velocidad normal, lo mejor; y si dos van casi igual, lo más bonito.
            // Si lo que había al empezar va casi igual, se queda: nunca se cambia nada para no ganar nada.
            val l = reals.filter { it.how == How.OK }; val most = l.maxOfOrNull { it.speed } ?: return End(null, 0f)
            return (l.find { it.values == first && it.speed >= most - SAME } ?: l.filter { it.speed >= most - SAME }.minBy { loss(it.values) }).let { End(it.values, it.speed) }
        }
    }

    companion object {
        /** Lo que tiene que sobrar en una carrera para darlo por bueno: otras partes del juego son más pesadas que la que se mide. */
        const val GOOD = 1.15f
        /** Para dibujar más puntos de los que tiene la pantalla, que solo suaviza los bordes, tiene que sobrar bastante más. */
        const val SPARE = 1.4f
        private const val GAIN = 1.04f
        private const val PLENTY = 2f
        /** Dos medidas a velocidad normal que se diferencian en menos que esto son la misma. */
        private const val SAME = .05f
        /** Carreras como mucho, pruebas a velocidad normal y veces que se puede cerrar el juego. */
        private const val MOST = 14
        private const val REALS = 5
        private const val FALLS = 3
        /** A velocidad normal, por encima de esto va como tiene que ir. */
        const val FULL = .97f
    }
}

// ---- La imagen ----

/** Cuadros en los que se resume una imagen para compararla. */
const val CELLS = 16 * 12
/** Resume una imagen de [w]×[h] puntos en 16×12 colores. */
fun sketch(px: IntArray, w: Int, h: Int): IntArray = IntArray(CELLS) { c ->
    val x0 = c % 16 * w / 16; val x1 = (c % 16 + 1) * w / 16; val y0 = c / 16 * h / 12; val y1 = (c / 16 + 1) * h / 12; var r = 0; var g = 0; var b = 0
    for (y in y0 until y1) for (x in x0 until x1) { val p = px[y * w + x]; r += p shr 16 and 255; g += p shr 8 and 255; b += p and 255 }
    val n = ((x1 - x0) * (y1 - y0)).coerceAtLeast(1); (r / n shl 16) or (g / n shl 8) or (b / n)
}
private fun far(a: Int, b: Int) = listOf(16, 8, 0).sumOf { kotlin.math.abs((a shr it and 255) - (b shr it and 255)) } / 3
private fun flat(a: IntArray) = a.maxOf { far(it, a[0]) } < 6

/**
 * Si con unos ajustes el juego se ve mal, comparado con [good], que es la misma escena con los de fábrica.
 * Con [strict] se mira toda la imagen; sin él, solo que no se haya quedado vacía: quitar potencia o saltar imágenes mueve un poco la escena, y eso no es verse mal.
 */
fun ugly(good: IntArray?, now: IntArray?, strict: Boolean): Boolean {
    if (good == null || now == null || good.size != now.size || flat(good)) return false
    if (flat(now)) return true
    return strict && good.indices.count { far(good[it], now[it]) > 40 } > good.size / 6
}

// ---- Mientras se juega ----

/** Cómo ha ido el juego entre dos lecturas de [Puente.pulse]. [speed]: la parte de su velocidad que ha alcanzado; [seen]: 1 menos la parte del tiempo en que ha faltado en la pantalla una imagen que el juego sí había hecho. */
class Beat(a: IntArray, b: IntArray) {
    val seconds = (b[1] - a[1]) / 1e4f
    // Al saltar imágenes hay emuladores que avanzan dos en cada vuelta: con contar vueltas no basta, y se mira también el sonido.
    private val steps = (b[0] - a[0]) * 1000f / b[2].coerceAtLeast(1); private val sound = (b[5] - a[5]).toFloat() / b[6].coerceAtLeast(1)
    val speed = (maxOf(steps, sound) / seconds.coerceAtLeast(1e-4f)).coerceAtMost(1f)
    // Se compara con todas las que caben y no con las que ha hecho el juego: en una escena casi quieta hace tan pocas que un par sueltas parecerían la mitad.
    val seen = (1 - (b[4] - a[4]) / (seconds * b[2] / 1000f).coerceAtLeast(1f)).coerceIn(0f, 1f)
}

/** Vigila si un juego va lento. No salta por un tirón suelto ni por una carga: tiene que pasar la mitad del último medio minuto. */
class Watch {
    private val last = ArrayDeque<Beat>()
    private fun bad(b: Beat) = b.speed < .93f || b.seen < .8f
    /** Lo de un segundo. Devuelve si va lento, y ahora mismo también. */
    fun add(b: Beat): Boolean {
        if (b.seconds < .3f) return false
        last += b; if (last.size > 30) last.removeFirst()
        return bad(b) && last.size >= 15 && last.count(::bad) * 2 >= last.size
    }
    /** Lo fluido que ha ido en los segundos en que iba lento: 1 es todo. */
    val level get() = last.filter(::bad).let { l -> if (l.isEmpty()) 1f else l.map { it.speed * it.seen }.average().toFloat() }
    fun clear() = last.clear()
}

// ---- Lo que se lleva hecho ----

/**
 * Las pruebas de un juego, apuntadas en un archivo: algunos ajustes obligan a cerrar y abrir el juego, y otros pueden cerrarlo solos.
 * Lo que se está probando se apunta antes de empezar. Si al volver sigue ahí, es que el juego se cerró con eso.
 */
class Notebook(private val f: File) {
    var game = ""; private set
    /** El emulador con el que se está probando. */
    var lib = ""; private set
    var before: Values = emptyMap(); private set
    var good: IntArray? = null; private set
    val trials = ArrayList<Trial>()
    var now: Try? = null; private set
    /** Se repite el momento más lento del juego ([Peak]) y no el punto en el que estaba la partida. */
    var peak = false; private set

    init { if (f.exists()) runCatching { f.readLines().forEach { l -> val (k, v) = l.split('\t', limit = 2); when (k) {
        "juego" -> game = v; "emulador" -> lib = v; "antes" -> before = read(v); "escena" -> peak = v == "lenta"
        "imagen" -> good = v.split(',').map { it.toInt() }.toIntArray()
        "probando" -> now = v.split('\t').let { Try(read(it[1]), it[0] == "normal") }
        "prueba" -> v.split('\t').let { trials += Trial(read(it[4]), it[0] == "normal", it[1].toFloat(), it[2].toFloat(), How.valueOf(it[3])) }
    } } }.onFailure { game = "" } }

    fun start(game: String, lib: String, before: Values, peak: Boolean = false) { this.game = game; this.lib = lib; this.before = before; this.peak = peak; good = null; trials.clear(); now = null; save() }
    fun trying(t: Try) { now = t; save() }
    fun keep(t: Trial) { trials += t; now = null; save() }
    fun picture(p: IntArray) { good = p; save() }
    /** Al final se repite el punto en el que estaba la partida: el momento guardado no se ha podido abrir. Lo medido en otra escena no vale. */
    fun here() { peak = false; good = null; trials.clear(); now = null; save() }
    /** El juego se ha cerrado con lo que se estaba probando. Devuelve si había algo a medias. */
    fun closed(): Boolean { val t = now ?: return false; keep(Trial(t.values, t.real, 0f, 0f, How.CLOSED)); return true }
    fun end() { game = ""; f.delete() }

    private fun read(s: String): Values = s.split(';').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
    private fun Values.text() = toSortedMap().entries.joinToString(";") { "${it.key}=${it.value}" }
    private fun pace(real: Boolean) = if (real) "normal" else "carrera"
    /** No se ha podido apuntar, casi siempre porque no queda sitio. Sin esto apuntado no se puede cerrar el juego y seguir probando: repetiría siempre lo mismo. */
    var broken = false; private set
    private fun save() { broken = runCatching(::write).isFailure }
    private fun write() {
        val t = File(f.path + ".tmp"); f.parentFile!!.mkdirs()
        t.writeText((listOf("juego\t$game", "emulador\t$lib", "antes\t${before.text()}", "escena\t" + if (peak) "lenta" else "esta") + listOfNotNull(good?.let { "imagen\t" + it.joinToString(",") }) +
            trials.map { "prueba\t${pace(it.real)}\t${it.speed}\t${it.low}\t${it.how}\t${it.values.text()}" } + listOfNotNull(now?.let { "probando\t${pace(it.real)}\t${it.values.text()}" })).joinToString("\n"))
        if (!t.renameTo(f)) throw java.io.IOException("no se pudo apuntar")
    }
}
