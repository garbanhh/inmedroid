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
        // Los de tipo CD vienen en .bin. Sus pistas de música y la BIOS también, y no son juegos.
        for (n in listOf("SLUS-20091 (0.10).bin", "Juego (Japan) (Track 1).bin", "Juego (Track 01).bin", "a.cso", "a.mdf", "a.nrg", "a.img")) assertEquals(n, "ps2", Classifier.file(n, c("ps2"))?.id)
        for (n in listOf("Juego (Japan) (Track 2).bin", "Juego (Track 12).bin", "SCPH-70004.bin", "scph39001.bin", "Juego.cue")) assertNull(n, Classifier.file(n, c("ps2")))
        assertNull(Classifier.file("a.bin", null))
        assertTrue(wanted(c("ps2"), "x/Juego (Track 1).bin")); assertFalse(wanted(c("ps2"), "x/Juego (Track 2).bin")); assertTrue(wanted(c("ps1"), "x/Juego (Track 2).bin"))
        assertEquals("psp", Classifier.file("algo.iso", c("psp"))?.id)
    }
    @Test fun lasDeDisco() {
        for ((f, id) in listOf("Sega Saturn" to "sat", "segacd" to "mcd", "Mega CD" to "mcd", "Neo Geo CD" to "ngcd", "neogeocd" to "ngcd", "pcenginecd" to "pcecd", "TurboGrafx-CD" to "pcecd", "3DO" to "3do", "neogeo" to "arcade", "pcengine" to "pce", "megadrive" to "md"))
            assertEquals(f, id, Classifier.folder(f)?.id)
        for (id in listOf("sat", "mcd", "pcecd", "ngcd", "3do")) { assertEquals(id, Classifier.file("Juego.chd", c(id))?.id); assertEquals(id, Classifier.file("Juego.cue", c(id))?.id); assertNull(Classifier.file("Juego (Track 1).bin", c(id))) }
        // Las que no saben cambiar de disco con el juego abierto.
        assertEquals(setOf("sat", "3do", "pcecd", "zx", "zx81"), CORES.filterValues { it.one }.keys); assertEquals(setOf("ngcd", "pcecd", "3do"), CORES.filterValues { it.old }.keys)
    }
    @Test fun lasNuevas() {
        for ((n, id) in listOf("a.pce" to "pce", "a.sgx" to "pce", "a.ngc" to "ngp", "a.ws" to "ws", "a.wsc" to "ws", "a.32x" to "s32x", "a.sg" to "sg", "a.lnx" to "lynx", "a.a26" to "a26", "a.a52" to "a52", "a.a78" to "a78", "a.bs" to "snes")) assertEquals(n, id, Classifier.file(n, null)?.id)
        assertEquals("sg", Classifier.file("flicky.bin", c("sg"))?.id); assertNull(Classifier.file("naomi.zip", c("naomi"))); assertEquals("naomi", Classifier.file("crzytaxi.zip", c("naomi"))?.id)
    }
    @Test fun quienTieneDiscos() = assertEquals(listOf("nes", "ps1", "dc", "gc", "ps2", "mcd", "sat", "pcecd", "3do", "cpc", "c64", "msx", "amiga", "x68k").toSet(), CONSOLES.filter { it.discs }.map { it.id }.toSet())

    @Test fun lasRarezas() {
        for ((n, id) in listOf("a.jag" to "jag", "a.j64" to "jag", "a.mgw" to "gw", "a.min" to "mini", "a.chf" to "chf", "a.int" to "intv", "a.col" to "cv", "a.vec" to "vec", "a.sv" to "sv", "a.uze" to "uze")) assertEquals(n, id, Classifier.file(n, null)?.id)
        for (id in listOf("chf", "o2", "intv", "cv", "vec")) { assertEquals(id, Classifier.file("Juego (USA).bin", c(id))?.id); assertEquals(id, Classifier.file("juego.zip", c(id))?.id) }
        assertNull(Classifier.file("coleco.zip", c("cv"))); assertNull(Classifier.file("ChannelF.zip", c("chf"))); assertEquals("chf", Classifier.file("coleco.zip", c("chf"))?.id)
        // Hay cuatro «Donkey Kong» de fabricantes distintos: no son versiones de un mismo juego.
        assertEquals("Donkey Kong (Nintendo, Multi Screen)", Classifier.title("Donkey Kong (Nintendo, Multi Screen).zip", "gw")); assertEquals("Condor (VTech, Time & Fun)", Classifier.title("Condor (VTech, Time & Fun).zip", "gw"))
        assertNotEquals(bond("gw", plain("Donkey Kong (Coleco)")), bond("gw", plain("Donkey Kong (Nintendo, Multi Screen)")))
    }
    /** ColecoVision: los chips del cartucho, cada uno en su archivo. */
    @Test fun juegosEnTrozos() {
        assertEquals(listOf("a.1", "a.2", "a.3"), chips(listOf("a.2", "a.3", "a.1"))); assertEquals((1..11).map { "x.$it" }, chips((1..11).map { "x.$it" }.sorted()))
        assertEquals(listOf("sword-chip1-a176.bin", "sword-chip2-d5ba.bin"), chips(listOf("sword-chip2-d5ba.bin", "sword-chip1-a176.bin")))
        assertEquals(listOf("c-smurf prgm.1", "c-smurf prgm.2", "smurf-3"), chips(listOf("smurf-3", "c-smurf prgm.1", "c-smurf prgm.2")))
        // Uno solo, o dos juegos distintos, no son trozos.
        for (l in listOf(listOf("a.rom"), listOf("a.1"), listOf("uno.rom", "otro.rom"), listOf("a.1", "b.1"), emptyList())) assertEquals(emptyList<String>(), chips(l))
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
