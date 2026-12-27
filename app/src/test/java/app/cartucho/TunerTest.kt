package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class TunerTest {
    private val libs = CONSOLES.flatMap { c -> generateSequence(CORES.getValue(c.id)) { it.alt }.map { c to it } } + (CONSOLES.first { it.id == "3ds" } to Core("azahar", 0f))
    private fun options(c: Console, k: Core) = optionsOf(c, k, false, true)
    private fun factory(r: Recipe, l: List<Opt>) = r.keys.associateWith { k -> l.first { it.key == k }.def }

    /** Una consola inventada: lo que tarda el procesador y la gráfica en cada imagen, según los ajustes. 1 es justo lo que da tiempo. */
    private class Machine(val lib: String, val cpu: Float, val gpu: Float, val threads: Float = 1f, val crash: (Values) -> Boolean = { false }, val ugly: (Values) -> Boolean = { false }, val noise: Float = 0f, val extra: Float = 1f, val seen: Float = 1f) {
        val c = CONSOLES.first { c -> generateSequence(CORES.getValue(c.id)) { it.alt }.any { it.lib == lib } || lib == "azahar" && c.id == "3ds" }
        val r = recipeOf(lib); val l = optionsOf(c, Core(lib, 0f), false, true); val factory = r.keys.associateWith { k -> l.first { it.key == k }.def }
        val dice = java.util.Random(7); var tries = 0; val log = ArrayList<String>()
        fun speed(v: Values): Float {
            val all = factory + v; var p = cpu; var g = gpu
            val base = r.sizes.find { it.first == factory[r.size] }?.second ?: 1; val now = r.sizes.find { it.first == all[r.size] }?.second ?: 1
            g *= .3f + .7f * now * now / (base * base)
            for ((k, x) in v) { val n = k.substringAfter('_').substringAfter('-')
                if (n.contains("cpu_clock") || n.contains("cycle_rate")) p *= x.trimEnd('%').toFloat().let { if (it > 2) it / 100 else it }
                if (n.contains("cycle_skip")) p *= if (x == "mild") .85f else .7f
                if (n.contains("skip_buffer") ) g *= .4f
                if (n.contains("readback") || n.contains("hw_download") || n.contains("CopyColor") || n.contains("CopyDepth")) p *= .9f
                if (n == "frameskip" || n.contains("frame_skipping")) { val s = x.toIntOrNull() ?: 1; g /= 1 + s; p *= .9f }
                if (n.contains("anisotropic") || n.contains("effects") && !n.contains("buffer") || n.contains("blending") || n.contains("alpha")) g *= .9f
                if (n.contains("dsp") || n.contains("spu")) p *= .92f
                if (n == "jit_fast_memory") p *= .85f
                if (n == "usefastblitter") p *= .55f
                if (r.threads.any { k in it }) p *= threads
            }
            return 1 / maxOf(p, g) * (1 + (dice.nextFloat() - .5f) * noise)
        }
        fun solve(before: Values = emptyMap(), w: Int = 640, h: Int = 480): End {
            val f = File.createTempFile("pruebas", ".txt"); f.delete(); Notebook(f).start("x/y", lib, before)
            while (true) {
                val book = Notebook(f) // Como si el juego se cerrara y se abriera en cada prueba.
                val n = Search(r, factory, minOf(w.toFloat(), h * r.ratio).toInt()).next(before, book.trials)
                if (n is End) { f.delete(); return n }
                n as Try; tries++; assertTrue("no acaba: $log", tries < 25); log += (if (n.real) "normal " else "") + n.values
                book.trying(n); val s = speed(n.values)
                if (crash(n.values)) { assertTrue(Notebook(f).closed()); continue }
                book.keep(Trial(n.values, n.real, if (n.real) minOf(1f, s / extra) * seen else s, if (n.real) minOf(1f, s / extra) else s, if (!n.real && ugly(n.values)) How.UGLY else How.OK))
            }
        }
        fun key(k: String) = PREFIXES.getValue(lib) + k
    }

    @Test fun lasRecetasExisten() {
        val bad = ArrayList<String>()
        for ((c, k) in libs) { val r = recipeOf(k.lib); val l = options(c, k)
            for ((key, v) in r.sizes.map { r.size to it.first } + r.threads.flatMap { it.toList() } + r.steps.flatMap { it.set.toList() + it.trial.toList() }) {
                val o = l.find { it.key == key }
                if (o == null) bad += "${k.lib}: no hay $key" else { if (o.values.none { it.first == v }) bad += "${k.lib}: $key no tiene $v"; if (o.fresh) bad += "$key solo se mira al encender" }
            }
            if (r.size.isNotEmpty() && r.sizes.none { it.first == l.find { o -> o.key == r.size }?.def }) bad += "${k.lib}: la definición de fábrica no está"
            if (r.sizes != r.sizes.sortedBy { it.second }) bad += "${k.lib}: tamaños desordenados"
            if (r.steps.any { it.loss !in 1..5 }) bad += "${k.lib}: pérdida rara"
        }
        assertEquals("", bad.joinToString("\n"))
        // Las consolas en las que un juego puede ir lento tienen algo que probar.
        for (id in listOf("psp", "dc", "n64", "gc", "ps2", "ps1", "arcade", "naomi", "s32x", "sat", "3do", "jag", "nds")) assertTrue(id, recipeOf(CORES.getValue(id).lib).steps.isNotEmpty())
    }

    @Test fun siSobraSubeLaDefinicion() {
        // GameCube con mucha gráfica de sobra: sube a doble, y no más porque en 640×480 no se vería.
        // Va sobrado, así que no hace falta mirar cómo iba a velocidad normal: dos carreras y la comprobación.
        Machine("dolphin", .5f, .1f).run { assertEquals(mapOf(key("efb_scale") to "2"), solve().values); assertEquals(3, tries) }
        // En una pantalla grande sí sigue subiendo.
        Machine("dolphin", .5f, .08f).run { assertEquals(mapOf(key("efb_scale") to "3"), solve(w = 1920, h = 1080).values) }
        // Va bien, pero sin tanto margen: se queda como viene.
        Machine("dolphin", .5f, .5f).run { assertEquals(emptyMap<String, String>(), solve().values) }
        // La PSP ya viene en doble, que en esta pantalla es lo máximo.
        Machine("ppsspp", .3f, .1f).run { assertEquals(emptyMap<String, String>(), solve().values); assertEquals(2, tries) }
    }
    @Test fun gráficaJusta() = Machine("ppsspp", .5f, 1.5f).run {
        // Con la definición original llega: no hace falta tocar nada más.
        val e = solve(); assertEquals(mapOf(key("internal_resolution") to "480x272"), e.values); assertEquals(1f, e.speed)
    }
    @Test fun procesadorJusto() {
        // Bajar la definición no arreglaría nada, así que se queda como estaba y se quita lo del procesador.
        Machine("dolphin", 1.2f, .3f).run { val e = solve(); assertEquals(setOf(key("cpu_clock_rate")), e.values!!.keys); assertEquals("0.60", e.values[key("cpu_clock_rate")]) }
        Machine("armsx2", 1.1f, .3f, threads = 1.1f).run { val e = solve(); assertTrue("$e ${e.values}", speed(e.values!!) >= Search.GOOD); assertFalse(key("vu1_thread") in e.values); assertFalse(key("blending_accuracy") in e.values) }
    }
    @Test fun repartirElTrabajo() {
        // Si en esta consola ayuda, basta con eso; si estorba, no se pone.
        Machine("mupen64plus_next_gles3", 1.05f, .3f, threads = .7f).run { assertEquals(mapOf(key("ThreadedRenderer") to "True"), solve().values) }
        Machine("mupen64plus_next_gles3", 1.0f, .3f, threads = 1.2f).run { assertFalse(key("ThreadedRenderer") in solve().values!!) }
    }
    @Test fun noLlega() = Machine("ppsspp", 2.5f, .5f).run {
        // Se queda con lo más rápido, pero devuelve lo que no ayuda: la gráfica no es el problema.
        val e = solve(); assertTrue(e.speed < Search.FULL); assertFalse("${e.values}", key("internal_resolution") in e.values!!); assertTrue(speed(e.values) > speed(emptyMap()) * 1.1f)
    }
    @Test fun loQueRompeElJuegoNoSePone() {
        Machine("armsx2", 1.3f, .4f, crash = { it["armsx2_ee_cycle_rate"] != null }).run { val e = solve(); assertFalse(crash(e.values!!)) }
        Machine("armsx2", 1.15f, .3f, ugly = { it["armsx2_hw_download_mode"] != null }).run { val e = solve(); assertFalse(ugly(e.values!!)); assertTrue(speed(e.values) >= 1) }
        // Se cierra solo a velocidad normal: tampoco se queda.
        Machine("armsx2", 1.3f, .4f).run { val e = solve(); assertFalse(e.values!!.isEmpty()) }
        // La memoria rápida de la DS ayuda en unas consolas, y en otras deja la pantalla en negro o cierra el juego: solo se queda si va bien.
        Machine("melondsds", 1.1f, .1f).run { assertEquals(mapOf(key("jit_fast_memory") to "enabled"), solve().values) }
        Machine("melondsds", 1.1f, .1f, ugly = { it.isNotEmpty() }).run { assertEquals(emptyMap<String, String>(), solve().values) }
        Machine("melondsds", 1.1f, .1f, crash = { it.isNotEmpty() }).run { assertEquals(emptyMap<String, String>(), solve().values) }
        Machine("melondsds", .5f, .1f).run { assertEquals(emptyMap<String, String>(), solve().values) }
        // Se cierra siempre: no se deja nada puesto.
        Machine("dolphin", .5f, .5f, crash = { true }).run { assertNull(solve().values) }
    }
    @Test fun loQueHabiaAntesSoloCuentaParaComparar() = Machine("dolphin", .5f, .5f).run {
        val old = mapOf(key("cpu_clock_rate") to "0.50"); assertEquals(emptyMap<String, String>(), solve(old).values); assertTrue(log[0].contains("0.50"))
    }
    @Test fun loElegidoAPropósitoSeRespeta() {
        // Alguien ha puesto la lectura exacta para arreglar un juego de N64: no se toca, ni se prueba quitarla.
        val r = recipeOf("mupen64plus_next_gles3"); val l = options(CONSOLES.first { it.id == "n64" }, Core("mupen64plus_next_gles3", 0f)); val f = factory(r, l)
        val copy = "mupen64plus-EnableCopyColorToRDRAM"; val sync = l.first { it.key == copy }.values.first { v -> v.first != f[copy] && !r.ours(copy, v.first) }.first
        setupOf(r, f, f + (copy to sync)).run { assertEquals(sync, factory[copy]); assertEquals(emptyMap<String, String>(), before); assertTrue(recipe.steps.none { copy in it.set }); assertEquals(r.steps.size - 1, recipe.steps.size) }
        // Lo que dejó otra optimización no es un arreglo: se vuelve a probar todo.
        setupOf(r, f, f + (copy to "Off")).run { assertEquals(f, factory); assertEquals(mapOf(copy to "Off"), before); assertEquals(r.steps.size, recipe.steps.size) }
        // Los adornos se quedan si la consola puede, y se quitan si no.
        Machine("ppsspp", .3f, .2f).run { val x = mapOf(key("texture_scaling_level") to "2x"); assertEquals(x, solve(x).values) }
        Machine("ppsspp", .3f, 1.5f).run { val x = mapOf(key("texture_scaling_level") to "2x"); assertFalse(key("texture_scaling_level") in solve(x).values!!) }
        // Más potencia de la normal es un adorno; menos, un recorte que ya no hace falta.
        Machine("dolphin", .3f, .5f).run { assertEquals("1.50", solve(mapOf(key("cpu_clock_rate") to "1.50")).values!![key("cpu_clock_rate")]); assertEquals(emptyMap<String, String>(), solve(mapOf(key("cpu_clock_rate") to "0.70")).values) }
    }
    @Test fun elListónSubeSiHaceFalta() {
        // En la carrera parecía llegar, pero a velocidad normal no: sigue buscando hasta que va fluido de verdad.
        Machine("dolphin", .8f, .3f, extra = 1.4f).run { val e = solve(); assertTrue("${e.values} ${e.speed}", e.speed >= Search.FULL); assertEquals(setOf(key("cpu_clock_rate")), e.values!!.keys) }
        // Si no hay manera de ganar algo que se note, no cambia nada.
        Machine("mgba", 3f, .1f, extra = 1.1f).run { assertEquals(emptyMap<String, String>(), solve().values) }
        Machine("mgba", 1.3f, .1f, extra = 1.1f).run { assertEquals(setOf(key("frameskip")), solve().values!!.keys) }
        // Le sobra el doble y va a su velocidad, pero se escapan imágenes: no es la consola, así que no se le quita nada. Y se dice lo que se ha medido.
        Machine("flycast", .2f, .05f, seen = .8f).run { val e = solve(); assertTrue(e.spare); assertEquals(.8f, e.speed); assertTrue("${e.values}", e.values!!.keys.all { it == key("internal_resolution") }) }
        // Si ni siquiera va a su velocidad, por mucho que la carrera diga que sobra, no se da por bueno.
        Machine("dolphin", .3f, .1f, extra = 4f).run { val e = solve(); assertFalse(e.spare); assertTrue(e.speed >= Search.FULL || e.speed > .8f); assertTrue(tries > 5) }
        // Y si nada llega, se queda con lo que mejor va de verdad.
        Machine("dolphin", 2.2f, .3f, extra = 1.4f).run { val e = solve(); assertTrue(e.speed < Search.FULL); assertTrue(e.speed > speed(emptyMap()) / 1.4f) }
    }
    @Test fun elResultadoDiceLoMedido() {
        val one = listOf("Definición" to "Original")
        Report(.53f, .52f, emptyList(), false).run { assertFalse(full); assertTrue(numbers); assertEquals("No puede ir mejor", title) }
        Report(.53f, .8f, one, false).run { assertFalse(full); assertTrue(numbers); assertTrue(title.contains("no del todo")) }
        Report(.53f, 1f, one, false).run { assertTrue(full); assertTrue(numbers); assertEquals("Ahora va fluido", title) }
        Report(1f, 1f, one, true).run { assertFalse(numbers); assertEquals("Ahora se ve mejor", title) }
        // Con fuerza de sobra pero imágenes que se escapan, no se presume de ir al 100 %.
        Report(.6f, .8f, one, false, spare = true).run { assertFalse(numbers); assertEquals("Listo", title); assertTrue(text.contains("le sobra")) }
        Report(0f, 0f, emptyList(), false, failed = true).run { assertFalse(numbers); assertTrue(text.contains("siguen como estaban")) }
    }
    /** Consolas y juegos de todas clases: siempre acaba, en pocas pruebas, y lo que elige es de fiar. */
    @Test fun muchasConsolas() {
        val d = java.util.Random(3); val bad = ArrayList<String>(); var most = 0; var total = 0; var n = 0
        for (lib in listOf("ppsspp", "flycast", "mupen64plus_next_gles3", "dolphin", "armsx2", "azahar", "pcsx_rearmed", "fbneo", "mgba", "melondsds")) repeat(150) {
            val m = Machine(lib, .2f + d.nextFloat() * 2, .1f + d.nextFloat() * 2, .7f + d.nextFloat() * .5f, noise = .03f, extra = 1 + d.nextFloat() * .4f); val e = m.solve(); val v = e.values!!
            val s = Machine(lib, m.cpu, m.gpu, m.threads).speed(v); val plain = Machine(lib, m.cpu, m.gpu, m.threads); val most1 = plain.run { r.steps.fold(emptyMap<String, String>()) { a, x -> a + x.set } }
            val x = m.extra; if (s < plain.speed(emptyMap()) * .94f && s / x < .95f) bad += "$lib más lento que antes: $v"
            if (plain.speed(emptyMap()) > 1.25f * x && v.keys.any { it != m.r.size }) bad += "$lib iba bien y le ha quitado $v"
            if (plain.speed(most1) > 1.3f * x && s / x < .95f) bad += "$lib podía ir bien y se queda en $s: $v"
            most = maxOf(most, m.tries); total += m.tries; n++
        }
        assertEquals("", bad.take(12).joinToString("\n")); assertTrue("pruebas: $most", most <= 19); println("pruebas: ${total.toFloat() / n} de media, $most como mucho")
    }

    @Test fun ritmo() {
        // 90 imágenes en un segundo y medio en un juego de 60: justo su velocidad.
        paceOf(floatArrayOf(60f, 1.5f) + FloatArray(90) { if (it % 2 == 0) 1 / 40f else 1 / 120f }).let { assertEquals(1f, it.speed, .001f); assertEquals(1f, it.low, .001f) }
        // Tan clavado que se nota que frena el propio emulador: a su velocidad va.
        paceOf(floatArrayOf(60f, 1.5f) + FloatArray(90) { 1 / 60f }).let { assertEquals(Search.GOOD, it.speed); assertEquals(1f, it.low) }
        // Dos imágenes del juego en cada vuelta: lo dice el sonido. Si no hay sonido, se cuentan las vueltas.
        paceOf(floatArrayOf(60f, 3f) + FloatArray(90) { if (it % 2 == 0) 1 / 40f else 1 / 60f }).let { assertEquals(1.6f, it.speed, .01f) }
        paceOf(floatArrayOf(60f, 3f) + FloatArray(90) { 1 / 30f }).let { assertEquals(Search.GOOD, it.speed) }
        paceOf(floatArrayOf(60f, 0f) + FloatArray(90) { 1 / 30f }).let { assertEquals(.5f, it.speed, .001f) }
        // Unos pocos tirones, como al preparar los efectos la primera vez, no cambian lo normal.
        paceOf(floatArrayOf(60f, 1.6f) + FloatArray(120) { if (it % 30 == 0) .3f else if (it % 2 == 0) 1 / 80f else 1 / 240f }).let { assertTrue(it.speed < 1.1f); assertEquals(2f, it.usual, .01f) }
        // Un trozo pesado se nota en el peor medio segundo, aunque la media sea buena.
        paceOf(floatArrayOf(60f, 2f) + FloatArray(90) { 1 / 120f } + FloatArray(30) { 1 / 45f }).let { assertTrue(it.speed > 1.3f); assertEquals(.75f, it.low, .01f) }
        assertEquals(0f, paceOf(floatArrayOf(60f, 0f)).speed, 0f)
    }
    @Test fun imagen() {
        fun paint(f: (Int, Int) -> Int) = sketch(IntArray(160 * 120) { f(it % 160, it / 160) }, 160, 120)
        fun gray(v: Int) = v shl 16 or (v shl 8) or v
        val good = paint { x, y -> gray((x + y) * 255 / 280) }; val dim = paint { x, y -> gray((x + y) * 240 / 280) }; val black = paint { _, _ -> 0 }; val half = paint { x, y -> if (y > 60) 0 else gray((x + y) * 255 / 280) }
        assertFalse(ugly(good, dim, true)); assertTrue(ugly(good, black, false)); assertTrue(ugly(good, half, true)); assertFalse(ugly(good, half, false))
        // Si con los ajustes buenos ya era una pantalla en negro, no se puede saber.
        assertFalse(ugly(black, good, true)); assertFalse(ugly(null, good, true))
    }
    @Test fun vaLento() {
        // Un segundo de un juego de 60: vueltas, imágenes nuevas y las que no se han visto.
        fun second(runs: Int, images: Int = runs, lost: Int = 0, sound: Int = 0) = Beat(IntArray(7), intArrayOf(runs, 10_000, 60_000, images, lost, sound, 44_100))
        Watch().run { repeat(60) { assertFalse(add(second(60))) } }
        // Un tirón de vez en cuando o una carga de diez segundos no son ir lento.
        Watch().run { repeat(60) { assertFalse(add(second(if (it % 5 == 0) 20 else 60))) } }
        Watch().run { repeat(20) { add(second(60)) }; repeat(10) { assertFalse(add(second(10))) } }
        Watch().run { var at = 0; repeat(20) { if (add(second(48)) && at == 0) at = it + 1 }; assertEquals(15, at) }
        // El juego va a su ritmo, pero sin enseñar la mitad de lo que dibuja: también se nota.
        Watch().run { var slow = false; repeat(20) { slow = add(second(60, 60, 30)) }; assertTrue(slow) }
        // Solo avisa cuando va lento en ese momento, para poder guardarlo, y dice cuánto.
        Watch().run { assertEquals(1f, level, 0f); repeat(20) { add(second(48)) }; assertFalse(add(second(60))); assertTrue(add(second(45))); assertEquals(.8f, level, .01f) }
        // En una escena casi quieta, un par de imágenes que falten no son la mitad del juego; perder la mitad de 30, sí.
        assertTrue(second(60, 10, 4).seen > .9f); assertEquals(.75f, second(60, 30, 15).seen, .01f)
        // Uno que dibuja 30 por segundo y las enseña todas va bien, aunque se salten vueltas repetidas.
        Watch().run { repeat(20) { assertFalse(add(second(60, 30, 0))) } }
        // Con imágenes saltadas da la mitad de vueltas, pero el sonido dice que va a su ritmo.
        Watch().run { repeat(20) { assertFalse(add(second(30, sound = 44_100))) } }
        assertEquals(1f, second(60, 0).seen, 0f)
    }
    @Test fun elMomentoMásLento() {
        val d = java.nio.file.Files.createTempDirectory("lentos").toFile()
        val a = Peak(d, "psp/uno.iso ppsspp", 0); val b = Peak(d, "psp/dos.iso ppsspp", 0); assertNull(a.file); assertEquals(1f, a.level); assertFalse(a.due)
        a.keep(ByteArray(10) { 1 }, .8f); b.keep(ByteArray(10) { 2 }, .5f); assertEquals(.8f, a.level); assertEquals(1, readState(a.file!!)[0].toInt()); assertEquals(.5f, b.level)
        // Uno peor ocupa el sitio del anterior, y al optimizar se queda la escena con lo que va ahora.
        a.keep(ByteArray(10) { 3 }, .6f); assertEquals(3, readState(a.file!!)[0].toInt()); assertEquals(2, d.listFiles()!!.size)
        assertTrue(a.due); val at = a.file!!.lastModified(); a.now(1f); assertEquals(1f, a.level); assertFalse(a.due); a.now(1f); assertFalse(a.due); assertEquals(3, readState(a.file!!)[0].toInt()); assertEquals(at, a.file!!.lastModified())
        // Después de optimizar, un trozo más pesado queda pendiente, aunque se cierre el juego. Si ya se sabe que no hay más que hacer, no.
        a.keep(ByteArray(10) { 4 }, .5f); assertTrue(a.due); assertEquals(.5f, a.level); a.keep(ByteArray(10) { 5 }, .4f, true); assertFalse(a.due); assertEquals(.4f, a.level); assertEquals(2, d.listFiles()!!.size)
        // El de otro emulador o el de otro disco no valen.
        assertNull(Peak(d, "psp/uno.iso otro", 0).file); assertNull(Peak(d, "psp/uno.iso ppsspp", 1).file)
        a.drop(); assertNull(a.file); assertNotNull(b.file)
        // No crecen sin fin: con las grandes se quedan las últimas.
        val big = File(d, "vieja.lento").also { java.io.RandomAccessFile(it, "rw").use { r -> r.setLength(Peak.ROOM) }; it.setLastModified(1000) }; a.keep(ByteArray(10), .7f); assertFalse(big.exists()); assertNotNull(a.file); assertNotNull(b.file)
        d.deleteRecursively()
    }
    @Test fun cuaderno() {
        val f = File.createTempFile("pruebas", ".txt"); f.delete()
        Notebook(f).run { assertEquals("", game); start("psp/Un juego = raro.iso", "ppsspp", mapOf("a" to "per-strip (fast, least accurate)")); picture(IntArray(CELLS) { it }); keep(Trial(mapOf("b" to "1"), false, 1.25f, 1.1f)); trying(Try(mapOf("c" to "2"), true)) }
        Notebook(f).run { assertEquals("psp/Un juego = raro.iso", game); assertEquals("ppsspp", lib); assertEquals("per-strip (fast, least accurate)", before["a"]); assertEquals(CELLS, good!!.size); assertEquals(1.25f, trials[0].speed); assertTrue(now!!.real); assertTrue(closed()) }
        Notebook(f).run { assertEquals(How.CLOSED, trials[1].how); assertTrue(trials[1].real); assertFalse(closed()); assertFalse(peak); end() }
        // Con el momento más lento: lo recuerda al abrirse otra vez y, si no se puede usar, empieza de cero donde estaba la partida.
        Notebook(f).run { start("psp/x.iso", "ppsspp", emptyMap(), true); keep(Trial(emptyMap(), false, 1f)); trying(Try(emptyMap(), true)) }
        Notebook(f).run { assertTrue(peak); assertEquals(1, trials.size); here() }
        Notebook(f).run { assertFalse(peak); assertTrue(trials.isEmpty()); assertNull(now); assertEquals("psp/x.iso", game); end() }
        assertFalse(f.exists())
    }
}
