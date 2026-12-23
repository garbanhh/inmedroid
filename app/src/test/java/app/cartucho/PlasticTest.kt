package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** El tema «Con detalle» necesita algunas cosas de cada consola. Si se añade una y falta algo, se sabe aquí. */
class PlasticTest {
    @Test fun `cada consola tiene su año y sus datos`() {
        for (c in CONSOLES) { val f = FACTS[c.id]; assertTrue("Falta ${c.id} en FACTS", f != null); assertTrue(c.id, f!!.year in 1970..2030 && f.bits.isNotBlank()) }
        assertEquals("Sobran consolas en FACTS", emptySet<String>(), FACTS.keys - CONSOLES.map { it.id }.toSet())
    }

    @Test fun `cada consola y cada marca tiene su relieve`() {
        assertEquals(emptyList<String>(), (CONSOLES.map { it.id } + BRANDS.map { it.name }).filterNot(::hasRelief))
        assertEquals(emptyList<String>(), BRANDS.map { it.name }.filterNot(::hasEmblem))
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
