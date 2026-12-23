package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El tema «Con detalle» necesita algunas cosas de cada consola. Si se añade una y falta algo, se sabe aquí. */
class PlasticTest {
    @Test fun `el marco no se sale de lo que se ve`() {
        // Lo que se ve va de 100 a 300.
        assertEquals(0f, push(120f, 200f, 120f, 200f), 0f); assertEquals(-50f, push(250f, 350f, 250f, 300f), 0f); assertEquals(30f, push(70f, 170f, 100f, 170f), 0f)
        // Algo más alto que la lista no tiene arreglo: se queda donde está.
        assertEquals(0f, push(50f, 350f, 100f, 300f), 0f)
    }
    @Test fun `la lista solo se mueve cuando hace falta`() {
        // Seis filas y caben dos.
        assertEquals(listOf(0, 0, 1, 2, 3, 4), (0..5).runningFold(0) { t, at -> follow(t, at, 2, 6) }.drop(1))
        assertEquals(listOf(4, 4, 3, 2, 1, 0), (5 downTo 0).runningFold(4) { t, at -> follow(t, at, 2, 6) }.drop(1))
        assertEquals(0, follow(0, 0, 2, 1)); assertEquals(3, follow(9, 4, 2, 5))
    }
    @Test fun `cada consola tiene su año y sus datos`() {
        for (c in CONSOLES) { val f = FACTS[c.id]; assertTrue("Falta ${c.id} en FACTS", f != null); assertTrue(c.id, f!!.year in 1970..2030 && f.bits.isNotBlank()) }
        assertEquals("Sobran consolas en FACTS", emptySet<String>(), FACTS.keys - CONSOLES.map { it.id }.toSet())
    }

    @Test fun `cada consola y cada marca tiene su relieve`() {
        assertEquals(emptyList<String>(), (CONSOLES.map { it.id } + BRANDS.map { it.name }).filterNot(::hasRelief))
        // Un rótulo de una marca que ya no se llama así no saldría nunca.
        assertEquals(emptyList<String>(), SIGNS.keys.filter { n -> BRANDS.none { it.name == n } })
    }

    @Test fun `las franjas de las cajas están bien puestas`() {
        for ((id, f) in FACTS) { val b = f.band ?: continue
            assertTrue(id, b.side in "tlr" && b.size in .05f.. .25f && b.colors.size > 1)
            assertEquals("$id: los colores van en orden", b.colors.map { it.first }.sorted(), b.colors.map { it.first })
            assertTrue(id, b.colors.first().first == 0f && b.colors.last().first == 1f)
        }
    }

    @Test fun `el tema de siempre es el primero`() {
        val s = SETTINGS.first { it.id == "theme" }
        assertEquals("Clásico", s.options[0]); assertEquals(2, s.options.size)
        assertTrue("s:theme" in SECTIONS.first { it.first == "Aspecto" }.second)
    }
}
