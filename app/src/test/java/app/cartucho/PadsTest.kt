package app.cartucho

import android.view.MotionEvent
import org.junit.Assert.*
import org.junit.Test

class PadsTest {
    @Test fun mandoQueSeDesconecta() {
        val h = Hands(); h.used(7, 0, true); assertTrue(h.lost(7, 500_000)); assertTrue(h.away); assertFalse(h.lost(7, 500_001)); assertFalse(h.lost(9, 1))
        // Dos jugadores: que se vaya cualquiera para el juego. Pero uno olvidado, que se apaga solo mientras se juega con la consola, no.
        h.used(1, 1000, true); h.used(2, 2000, true); assertTrue(h.lost(1, 3000)); h.used(3, 4000, true); h.used(0, 600_000, false); assertFalse(h.lost(3, 600_001)); assertFalse(h.lost(0, 600_002))
    }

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

    @Test fun ejesDeLaPalancaDerecha() {
        val z = MotionEvent.AXIS_Z; val rz = MotionEvent.AXIS_RZ; val rx = MotionEvent.AXIS_RX; val ry = MotionEvent.AXIS_RY
        assertEquals(z to rz, rightAxes { it in setOf(z, rz) }); assertEquals(rx to ry, rightAxes { it in setOf(rx, ry) })
        // Con los cuatro, RX y RY suelen ser los gatillos.
        assertEquals(z to rz, rightAxes { true }); assertEquals(z to rz, rightAxes { false })
        assertEquals(rx to ry, rightAxes { it in setOf(z, rx, ry) })
    }

    @Test fun palancaQueHaceDeBotones() {
        val s = Stick()
        s.move(.4f, -.2f); assertEquals(0 to 0, s.x to s.y)
        s.move(.6f, -.9f); assertEquals(1 to -1, s.x to s.y)
        // Al volver, aguanta hasta que se suelta de verdad.
        s.move(.4f, -.4f); assertEquals(1 to -1, s.x to s.y)
        s.move(.3f, .8f); assertEquals(0 to 1, s.x to s.y)
        s.move(-1f, 0f); assertEquals(-1 to 0, s.x to s.y)
    }

    @Test fun botonYPalancaALaVez() {
        val p = Presses()
        assertEquals(true, p.set(0, 5, 1, true)); assertNull(p.set(0, 5, 2, true)); assertNull(p.set(0, 5, 1, false)); assertEquals(false, p.set(0, 5, 2, false))
        assertNull(p.set(0, 5, 2, false)); assertEquals(true, p.set(1, 5, 2, true)); assertEquals(true, p.set(0, 5, 2, true))
    }

    /** En las consolas que no tenían otra palanca, la derecha no aprieta nada por su cuenta; en PSP mueve la cámara con los botones. */
    @Test fun palancaDerechaDeCadaConsola() {
        for (id in listOf("nes", "gb", "gbc", "gba", "snes", "md", "sms", "gg", "dc", "sg", "s32x", "pce", "ngp", "ws", "lynx", "a26", "naomi", "sat", "mcd", "pcecd", "ngcd", "3do", "jag", "gw", "mini", "chf", "o2", "vec", "sv", "uze")) assertEquals(id, Right.NONE, CORES.getValue(id).right[0])
        for (id in listOf("n64", "ps1", "ps2", "gc", "3ds", "nds", "vb", "arcade", "a52", "a78", "intv", "cv")) assertEquals(id, listOf(Right.OWN), CORES.getValue(id).right)
        assertEquals(Right.BUTTONS, CORES.getValue("psp").right[0])
        CORES.values.mapNotNull { it.alt }.forEach { assertEquals(it.lib, listOf(Right.OWN), it.right) }
    }
}
