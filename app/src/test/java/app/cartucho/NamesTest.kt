package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class NamesTest {
    private fun list(n: String) = Catalog(File("src/main/assets/listas/$n.txt").readLines())
    private val snes = list("Nintendo_-_Super_Nintendo_Entertainment_System"); private val gba = list("Nintendo_-_Game_Boy_Advance")
    private fun loadArcade() = Arcade.load(File("src/main/assets/arcade.tsv").readLines().asSequence())

    @Test fun mismoNombreExacto() {
        assertEquals("Legend of Zelda, The - The Minish Cap (Europe) (En,Fr,De,Es,It)", gba.same("Legend of Zelda, The - The Minish Cap (Europe) (En,Fr,De,Es,It)"))
        // El archivo de carátulas cambia los signos que no admiten los nombres de archivo.
        assertEquals("Legend of Zelda, The - A Link to the Past _ Four Swords (Europe) (En,Fr,De,Es,It)", gba.same("Legend of Zelda, The - A Link to the Past & Four Swords (Europe) (En,Fr,De,Es,It)"))
    }
    @Test fun nombresEscritosDeOtraForma() {
        val c = Catalog(listOf("Pokemon - Emerald Version (USA, Europe)", "Dr. Mario (World)", "Street Fighter II Turbo (Europe)", "Road Trip - Shifting Gears (USA)", "Tails Adventure ~ Tails Adventures (World)"))
        assertEquals("Pokemon - Emerald Version (USA, Europe)", c.same("Pokémon Emerald"))
        assertEquals("Dr. Mario (World)", c.same("dr mario [!]"))
        assertEquals("Street Fighter II Turbo (Europe)", c.same("Street Fighter 2 Turbo (U)"))
        assertEquals("Road Trip - Shifting Gears (USA)", c.same("Shifting Gears - Road Trip"))
        assertEquals("Tails Adventure ~ Tails Adventures (World)", c.same("Tails Adventures (Europe)"))
    }
    @Test fun prefiereLaMismaRegionYLuegoLaEspanola() {
        val c = Catalog(listOf("Juego (Japan)", "Juego (USA)", "Juego (Europe)", "Juego (Spain)", "Juego (Europe) (Beta)"))
        assertEquals("Juego (USA)", c.same("Juego (U) [!]")); assertEquals("Juego (Japan)", c.same("Juego (Japan) (Rev 1)"))
        assertEquals("Juego (Spain)", c.same("Juego")); assertEquals("Juego (Spain)", c.same("Juego (S)"))
    }
    @Test fun casiIguales() {
        assertEquals("Street Fighter II (Europe)", snes.near("Street Fighter II - The World Warrior (S)"))
        val c = Catalog(listOf("CTR - Crash Team Racing (Europe)", "Tasmanian Devil - Munching Madness (Europe)", "Jeep Jamboree - Off-Road Adventure (USA)", "Otro juego (USA)"))
        assertEquals("CTR - Crash Team Racing (Europe)", c.near("Crash Team Racing")); assertEquals("Tasmanian Devil - Munching Madness (Europe)", c.near("Tazmanian Devil - Munching Madness"))
        assertEquals("Jeep Jamboree - Off-Road Adventure (USA)", c.near("Jeep Jamboree (USA)"))
    }
    @Test fun noConfundeJuegosDistintos() {
        val c = Catalog(listOf("Sonic The Hedgehog (World)", "Final Fantasy VII (Europe)", "Mega Man X5 (USA)", "Spider-Man (USA)"))
        for (n in listOf("Sonic The Hedgehog Spinball", "Final Fantasy VIII", "Mega Man X6", "Spider-Man vs. The Kingpin", "Tetris", "???")) assertNull(n, c.same(n) ?: c.near(n))
    }
    @Test fun arcade() {
        loadArcade(); assertEquals("Donkey Kong", Arcade.title("dkong.zip")); assertEquals("Puzzle De Pon!", Classifier.title("puzzledp.zip", "arcade"))
        assertEquals("nolaconozco", Classifier.title("nolaconozco.zip", "arcade")); assertTrue(Arcade.names("nolaconozco.zip").isEmpty())
        val fb = list("FBNeo_-_Arcade_Games"); assertNotNull(Arcade.names("kof96.zip").firstNotNullOfOrNull(fb::same))
    }
    @Test fun paraElegir() {
        val l = gba.similar("Legend of Zelda, The - The Minish Cap (Europe)", 24)
        assertTrue(l[0].startsWith("Legend of Zelda, The - The Minish Cap")); assertEquals(l.size, l.toSet().size); assertTrue(l.size in 5..24)
        assertTrue(gba.containing("minish", 6).all { "Minish" in it }); assertTrue(gba.containing("  ", 6).isEmpty())
        assertEquals("España", edition("Algo (Spain)")); assertEquals("", edition("Algo"))
    }
    @Test fun naomi() {
        Arcade.load(listOf("arcade", "naomi").asSequence().flatMap { File("src/main/assets/$it.tsv").readLines() })
        assertEquals("Crazy Taxi", Classifier.title("crzytaxi.zip", "naomi")); assertEquals("The King of Fighters XI", Classifier.title("kofxi.zip", "naomi")); assertEquals("Donkey Kong", Classifier.title("dkong.zip", "arcade"))
        // Los que iban en disco necesitan algo más que el .zip.
        assertEquals("gdl-0010", Arcade.disc("ikaruga.zip")); assertNull(Arcade.disc("crzytaxi.zip")); assertNull(Arcade.disc("dkong.zip"))
        assertEquals("ngbc", Arcade.parent("ngbcj.zip")); assertNull(Arcade.parent("crzytaxi.zip"))
    }
    @Test fun nombresCortosDeLasNuevas() {
        Pocket.load(File("src/main/assets/cortos.tsv").readLines().asSequence())
        assertEquals("Flicky", Classifier.title("flicky.zip", "sg")); assertTrue("(SGX)" in labelOf("granzort.zip", "pce")); assertEquals("Daimakaimura", Classifier.title("daimakai.pce", "pce"))
    }
    @Test fun todasLasListasEstanDentro() {
        val names = File("src/main/java/app/cartucho/Covers.kt").readText().substringAfter("val SHELVES").substringBefore("\n)").let { Regex("\"([A-Za-z0-9_-]+_-_[^\"]+|MAME|Atomiswave|Handheld_Electronic_Game)\"").findAll(it).map { m -> m.groupValues[1] }.toSet() }
        assertEquals(57, names.size)
        // De las maquinitas solo hay cajas: ni una pantalla de título.
        for (n in names) for (k in listOf("", ".titulos")) File("src/main/assets/listas/$n$k.txt").let { assertTrue("$n$k", it.exists() && (it.length() > 0 || n == "Handheld_Electronic_Game" && k != "")) }
    }

    /** Pasó de verdad: al abrir la app, unos juegos de Arcade se quedaban con el nombre del archivo, porque otro estaba leyendo la lista en ese momento. */
    @Test fun dosPreguntanALaVez() {
        val names = ShortNames(); val going = java.util.concurrent.CountDownLatch(1)
        names.source = { going.countDown(); Thread.sleep(150); names.load(sequenceOf("garou\t\tGarou - Mark of the Wolves (NGM-2530)")) }
        val first = java.util.concurrent.FutureTask { names.title("garou.zip") }; Thread(first).start(); going.await()
        assertEquals("Garou - Mark of the Wolves", names.title("garou.zip")); assertEquals("Garou - Mark of the Wolves", first.get())
    }
}
