package app.cartucho

import org.junit.Assert.*
import org.junit.Test

class PadsTest {
    @Test fun `el primer mando que aprieta es el jugador 1, tenga el numero que tenga`() {
        val p = Pads(false)
        assertNull(p.port("fantasma", false)) // Está conectado, pero nadie lo toca.
        assertEquals(0, p.port("consola", true)); assertEquals(0, p.port("consola", false))
        assertEquals(1, p.port("bluetooth", true)); assertEquals(0, p.port("consola", true)); assertEquals(1, p.port("bluetooth", false))
        assertNull(p.port("fantasma", false))
    }

    @Test fun `caben cuatro, y los demas comparten el ultimo`() {
        val p = Pads(false)
        assertEquals(listOf(0, 1, 2, 3, 3, 0), listOf("a", "b", "c", "d", "e", "a").map { p.port(it, true) })
        assertNull(p.port("e", false))
    }

    @Test fun `en una portatil cualquier mando es el jugador 1`() {
        val p = Pads(true)
        assertEquals(listOf(0, 0, 0), listOf(p.port("a", false), p.port("b", true), p.port("c", true)))
        assertTrue(Pads.ALONE.all { id -> CONSOLES.any { it.id == id } })
    }
}
