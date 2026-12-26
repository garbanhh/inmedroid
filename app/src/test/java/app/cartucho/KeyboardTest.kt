package app.cartucho

import org.junit.Assert.*
import org.junit.Test

/** El teclado de los ordenadores: que estén las teclas que hacen falta y que se pueda llegar a todas con la cruceta. */
class KeyboardTest {
    private val all = Keyboard.ALL.entries
    private fun Keyboard.caps() = rows.flatten()

    @Test fun cadaOrdenadorTieneElSuyo() {
        assertEquals(PIECED, Keyboard.ALL.keys); assertEquals(PIECED, BRANDS.first { it.name == "Ordenadores" }.consoles.map { CONSOLES[it].id }.toSet())
        for ((id, k) in all) {
            val codes = k.caps().map { it.code }
            for (c in "abcdefghijklmnopqrstuvwxyz0123456789") assertTrue("$id: $c", c.code in codes)
            assertTrue(id, k.enter.code in codes && Keyboard.SPACE in codes); assertTrue(id, codes.all { it in 1 until 342 })
            // Cada fila llena el ancho: si una llevara muchas más teclas que otra, las suyas saldrían muy finas.
            val w = k.rows.map { r -> r.sumOf { it.wide.toDouble() } }; assertTrue("$id: $w", w.max() < w.min() * 1.3)
        }
    }

    @Test fun losBotonesDeFabricaExisten() {
        for ((id, k) in all) for ((b, c) in k.buttons) { assertTrue("$id: $b", b in Keyboard.BUTTONS.values); assertTrue("$id: $b=$c", c == Keyboard.NOTHING || k.caps().any { it.code == c }) }
        for (p in Keyboard.PRESETS.values) for (b in p.keys) assertTrue(b, b in Keyboard.BUTTONS.values)
    }

    @Test fun seLlegaATodasLasTeclas() {
        for ((id, k) in all) {
            val seen = HashSet<Cap>(); val t = Typer(k) { _, _ -> }
            // De izquierda a derecha por todas las filas.
            repeat(k.rows.size) { repeat(k.rows.maxOf { it.size }) { seen += t.current; t.move(1, 0) }; t.move(0, 1) }
            assertEquals(id, emptyList<Cap>(), k.caps().filter { it !in seen })
        }
    }

    @Test fun apretarYSoltar() {
        val k = Keyboard.ALL.getValue("c64"); val log = ArrayList<String>(); val t = Typer(k) { c, down -> log += (if (down) "+" else "-") + c.code }
        t.press(); t.release(); assertEquals(2, log.size); assertEquals(log[0].drop(1), log[1].drop(1)); log.clear()
        // La mayúscula se queda puesta hasta que se escribe otra tecla, y se suelta después de ella.
        val shift = k.caps().first { it.stays }; t.press(shift); assertEquals(listOf("+${shift.code}"), log); val other = k.caps().first { it.code == 'a'.code }; t.press(other); t.release()
        assertEquals(listOf("+${shift.code}", "+97", "-97", "-${shift.code}"), log)
        log.clear(); t.press(shift); t.rest(); assertEquals(listOf("+${shift.code}", "-${shift.code}"), log)
    }

    /** Lo dice el propio programa: el sitio por el que seguía es donde empieza la pantalla. */
    @Test fun zx81QueNoArrancaSolo() {
        fun p(next: Int) = ByteArray(200).also { b -> fun w(at: Int, v: Int) { b[at - 0x4009] = v.toByte(); b[at - 0x4009 + 1] = (v shr 8).toByte() }; w(0x400C, 0x6ed6); w(0x4029, next) }
        assertTrue(unstarted(p(0x6ed6))); assertFalse(unstarted(p(0x6ed0))); assertFalse(unstarted(ByteArray(10)))
    }
}
