package app.cartucho

import org.junit.Assert.*
import org.junit.Test

class ClassifierTest {
    private fun c(id: String) = CONSOLES.first { it.id == id }
    @Test fun carpetas() {
        assertEquals("md", Classifier.folder("Mega Drive")?.id)
        assertEquals("ps1", Classifier.folder("Sony - PlayStation")?.id)
        CONSOLES.forEach { assertEquals(it.id, Classifier.folder(it.folder)?.id) }
        assertNull(Classifier.folder("Fotos"))
    }
    @Test fun extensionPropiaEnCualquierSitio() {
        assertEquals("gba", Classifier.file("juego1.GBA", null)?.id)
        assertEquals("gba", Classifier.file("suelto.gba", c("psp"))?.id)
    }
    @Test fun extensionDudosaNecesitaCarpeta() {
        assertNull(Classifier.file("algo.iso", null))
        assertEquals("ps2", Classifier.file("algo.iso", c("ps2"))?.id)
        assertEquals("psp", Classifier.file("algo.iso", c("psp"))?.id)
    }
    @Test fun ignoraLoQueNoEsJuego() {
        assertNull(Classifier.file("pista.bin", c("ps1")))
        assertNull(Classifier.file("leeme.txt", c("gba")))
        assertNull(Classifier.file(".oculto.gba", c("gba")))
    }
    @Test fun titulos() {
        assertEquals("Mi Juego", Classifier.title("Mi Juego (Europe) (En,Es) [!].gba"))
        assertEquals("(Demo)", Classifier.title("(Demo).gba"))
        assertEquals("un juego", Classifier.title("un_juego.sfc"))
    }
    @Test fun extensionesPropiasSinRepetir() {
        val all = CONSOLES.flatMap { it.own }
        assertEquals(all.size, all.toSet().size)
    }

    @org.junit.Test fun saltaDeLetraEnLetra() {
        val l = listOf("1942", "Asteroides", "Atlas", "Bruma", "Cometa", "Coral")
        org.junit.Assert.assertEquals(listOf(1, 3, 4, 5), listOf(0, 1, 3, 4).map { jumpLetter(l, it, 1) })
        org.junit.Assert.assertEquals(listOf(4, 3, 1, 1, 0, 0), listOf(5, 4, 3, 2, 1, 0).map { jumpLetter(l, it, -1) })
    }
}
