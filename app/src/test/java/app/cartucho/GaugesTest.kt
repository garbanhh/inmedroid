package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** El panel de datos: lo que se lee de la consola y cómo se guarda lo elegido. */
class GaugesTest {
    private fun temp() = File(java.nio.file.Files.createTempDirectory("panel").toFile(), "ajustes")
    private fun list(id: String, gone: Set<Datum> = emptySet()) = optionsOf(CONSOLES.first { it.id == id }, CORES.getValue(id), false, true, gone)
    private fun look(d: File, id: String, game: String? = null, gone: Set<Datum> = emptySet()): PanelLook { val l = list(id, gone); val c = Choices(d, id, CORES.getValue(id).lib, game); return PanelLook.of { k -> l.find { it.key == k }?.let(c::value) } }

    @Test fun trabajoDeUnHilo() {
        assertEquals(1500L, spentBy("1234 (app.cartucho) S 1 2 3 4 5 6 7 8 9 10 1000 500 0 0 20 0"))
        assertEquals(30L, spentBy("77 (GL (hilo) 3) R 1 2 3 4 5 6 7 8 9 10 10 20 0 0"))
        assertEquals(0L, spentBy("")); assertEquals(0L, spentBy("1 (a) S 1"))
    }
    @Test fun gradosDeCadaFabricante() {
        assertEquals(45.5f, degrees("45500")!!, .01f); assertEquals(45.5f, degrees("455")!!, .01f); assertEquals(45f, degrees("45")!!, .01f)
        listOf("0", "-40000", "abc", "", "-273000", "1").forEach { assertNull(it, degrees(it)) }
    }
    @Test fun sensorDelProcesador() {
        // Los de un T618, los de un Snapdragon y los de una consola que no dice cuál es.
        assertEquals(listOf("a", "b"), processor(listOf("cpu-thmzone" to "a", "cputop-thmzone" to "b", "gpu-thmzone" to "c", "soc-thmzone" to "d", "battery" to "e")))
        assertEquals(listOf("d"), processor(listOf("gpu-thmzone" to "c", "soc-thmzone" to "d", "chg-therm" to "x", "battery" to "e")))
        assertEquals(emptyList<String>(), processor(listOf("battery" to "e", "ac" to "f"))); assertEquals(emptyList<String>(), processor(emptyList()))
    }
    @Test fun usoDeLaGrafica() {
        assertEquals(.37f, busy("37 %")!!, .001f); assertEquals(.37f, busy("37")!!, .001f); assertEquals(.37f, busy("37@850000000")!!, .001f); assertEquals(1f, busy("100%")!!, .001f)
        listOf("850000000", "", "ocupada", "101", "37 12").forEach { assertNull(it, busy(it)) }
    }
    @Test fun vatios() {
        assertEquals(4f, watts(-1_000_000, 4000)!!, .001f); assertEquals(4f, watts(1000, 4000)!!, .001f)
        assertNull(watts(0, 4000)); assertNull(watts(Int.MIN_VALUE, 4000)); assertNull(watts(1000, 0))
    }
    @Test fun colores() { assertEquals(0, grade(.5f, .75f, .9f)); assertEquals(1, grade(.75f, .75f, .9f)); assertEquals(2, grade(.95f, .75f, .9f)) }

    @Test fun fluidez() {
        // vueltas, décimas de milésima, ritmo por mil, imágenes, perdidas, sonido y sonido por segundo.
        fun f(runs: Int, images: Int, lost: Int, wall: Int = 10_000) = flow(Beat(IntArray(7), intArrayOf(runs, wall, 60_000, images, lost, runs * 735, 44_100)))
        assertEquals(0, f(60, 60, 0)); assertEquals(0, f(60, 30, 0)); assertEquals(0, f(60, 2, 0)) // A 30, y un logotipo quieto.
        assertEquals(1, f(54, 54, 0)); assertEquals(2, f(40, 40, 0)) // Va a cámara lenta.
        assertEquals(1, f(60, 60, 8)); assertEquals(2, f(60, 60, 18)) // Va a su velocidad, pero a saltos.
        assertEquals(0, f(2, 2, 0, 1000)) // Aún no hay bastante para decirlo.
    }
    @Test fun deFabrica() {
        val d = temp(); val k = look(d, "psp")
        assertFalse(k.on); assertTrue(k.top && k.left); assertFalse(k.line)
        assertEquals(listOf(Datum.FPS, Datum.VARY, Datum.GRAPH, Datum.CPU, Datum.GPU, Datum.HEAT, Datum.RAM), k.items)
        // Si no se puede leer la temperatura del procesador ni la gráfica, no se ofrecen, y sale la de la batería.
        val gone = setOf(Datum.GPU, Datum.HEAT)
        assertEquals(listOf(Datum.FPS, Datum.VARY, Datum.GRAPH, Datum.CPU, Datum.WARM, Datum.RAM), look(d, "psp", gone = gone).items)
        assertTrue(list("psp", gone).none { it.key == Datum.GPU.key || it.key == Datum.HEAT.key })
    }
    @Test fun elMismoEnTodasLasConsolas() {
        val d = temp(); val l = list("psp"); val on = l.first { it.key == "app_panel" }; val clock = l.first { it.key == Datum.TIME.key }; val res = l.first { it.key == "ppsspp_internal_resolution" }
        val c = Choices(d, "psp", "ppsspp", "a.iso"); c.set(on, "yes"); c.set(clock, "yes"); c.set(res, "1440x816")
        assertFalse(c.here(on)); assertFalse(c.shared(on)); assertTrue(c.here(res))
        listOf("psp", "nes", "ps2").forEach { id -> look(d, id, "otro").let { assertTrue(id, it.on); assertTrue(id, Datum.TIME in it.items) } }
        // «Volver a lo de fábrica» es de los ajustes del juego: el panel no se toca.
        c.clear(l); assertEquals(res.def, c.value(res)); assertEquals("yes", c.value(on)); assertTrue(look(d, "nes").on)
        // Tampoco se deshace si un juego se cierra solo con ajustes nuevos.
        Choices(d, "psp", "ppsspp", "a.iso").run { set(res, "960x544"); set(clock, "no") }; assertTrue(Choices.undo(d, "psp", "a.iso"))
        assertTrue(look(d, "psp").on); assertFalse(Datum.TIME in look(d, "psp").items)
        Choices(d, "nes", "x").set(on, "no"); assertFalse(look(d, "psp", "a.iso").on); d.parentFile!!.deleteRecursively()
    }
    @Test fun loQueYaTeniaPuesto() {
        fun with(vararg v: Pair<String, String>, f: (File) -> Unit) { val d = temp(); v.forEach { (n, x) -> File(d, n).run { parentFile!!.mkdirs(); writeText("app_info=$x\napp_filter=crt\n") } }; d.mkdirs(); Choices.panel(d); f(d); d.parentFile!!.deleteRecursively() }
        with("nes.txt" to "fps") { val k = look(it, "nes"); assertTrue(k.on && k.top && !k.left && k.line); assertEquals(listOf(Datum.FPS), k.items) }
        with("psp/a.iso.txt" to "time") { assertEquals(listOf(Datum.BATTERY, Datum.TIME), look(it, "gba").items) }
        with("nes.txt" to "all", "gb.txt" to "none") { assertEquals(listOf(Datum.FPS, Datum.BATTERY, Datum.TIME), look(it, "nes").items) }
        with("nes.txt" to "none") { assertFalse(File(it, "todas.txt").exists()); assertFalse(look(it, "nes").on) }
        // Solo una vez: si después se quita todo, no vuelve.
        with("nes.txt" to "fps") { d -> val c = Choices(d, "nes", CORES.getValue("nes").lib); list("nes").filter { it.everywhere }.forEach { c.set(it, it.def) }; Choices.panel(d); assertFalse(look(d, "nes").on) }
    }
    @Test fun muestra() { Datum.entries.filter { it != Datum.GRAPH }.forEach { assertTrue(it.name, it in Reading.SAMPLE.text) }; assertTrue(Reading.SAMPLE.graph.size <= Gauges.VIEW) }
}
