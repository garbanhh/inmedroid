package app.cartucho

import org.junit.Assert.*
import org.junit.Test

class EmulatorsTest {
    @Test fun archivosDeUnDisco() {
        assertEquals(listOf("Mi juego (Track 1).bin", "Mi juego (Track 2).bin"), sheetFiles("a.cue", "FILE \"Mi juego (Track 1).bin\" BINARY\r\n  TRACK 01 MODE2/2352\r\nFILE \"Mi juego (Track 2).bin\" BINARY"))
        assertEquals(listOf("a.bin"), sheetFiles("a.CUE", "file a.bin binary\nfile a.bin binary"))
        assertEquals(listOf("track01.bin", "track 02.raw"), sheetFiles("a.gdi", "2\n1 0 4 2352 track01.bin 0\n2 756 0 2352 \"track 02.raw\" 0\n"))
        assertEquals(listOf("d1.chd", "d2.chd"), sheetFiles("a.m3u", "#EXTM3U\r\nd1.chd\r\n\r\nd2.chd\r\n"))
        assertEquals(emptyList<String>(), sheetFiles("a.chd", "loquesea"))
    }
    @Test fun discosEnOtraCarpeta() {
        val m = "../psx-data/Mi juego Disco 1.chd\n../psx-data/Mi juego Disco 2.chd\n"
        assertEquals("Mi juego Disco 1.chd\nMi juego Disco 2.chd\n", flatten(m, sheetFiles("a.m3u", m)))
        assertEquals("pista.bin", baseName("cd\\pista.bin")); assertEquals("a.bin", baseName("a.bin"))
    }
    @Test fun loQueNecesitaUnaRecreativa() {
        val all = listOf("neogeo.zip", "sf2.zip", "sf2ce.zip", "mslug.zip", "sf2ce.txt", "a.zip")
        assertEquals(listOf("neogeo.zip", "sf2.zip"), arcadeExtras("sf2ce.zip", all))
        assertEquals(listOf("neogeo.zip"), arcadeExtras("mslug.zip", all))
    }
    @Test fun cadaBiosASuConsola() {
        assertEquals("scph5501.bin", biosFor("ps1", "SCPH5501.BIN"))
        assertEquals("disksys.rom", biosFor("nes", "disksys.rom"))
        assertEquals("fbneo/neogeo.zip", biosFor("arcade", "neogeo.zip"))
        assertNull(biosFor("gba", "scph5501.bin")); assertNull(biosFor("snes", "gba_bios.bin")); assertNull(biosFor("arcade", "sf2.zip"))
    }
    @Test fun biosDeDreamcastYPs2() {
        assertEquals("dc/dc_boot.bin", biosFor("dc", "DC_BOOT.BIN")); assertNull(biosFor("dc", "scph5501.bin"))
        assertEquals("pcsx2/bios/scph-70004_bios_v12_eur_200.bin", biosFor("ps2", "SCPH-70004_BIOS_V12_EUR_200.BIN"))
        assertEquals("pcsx2/bios/ps2-0200e-20040614.bin", biosFor("ps2", "ps2-0200e-20040614.bin"))
        // La de PS1 no vale para PS2, ni al revés.
        assertNull(biosFor("ps2", "scph5501.bin")); assertNull(biosFor("ps2", "dc_boot.bin"))
    }
    @Test fun listaDeNucleos() {
        val i = coreIndex("2026-12-22 efd892da flycast_libretro_android.so.zip\n2026-12-20 0011aabb azahar_libretro.so.zip\r\n2026-12-20 1 otra.txt\n\nruido\n")
        assertEquals(setOf("flycast", "azahar"), i.keys)
        assertEquals("2026-12-22 efd892da", i.getValue("flycast").version); assertEquals("azahar_libretro.so.zip", i.getValue("azahar").file)
    }
    private fun zip(vararg files: Pair<String, String>) = java.io.File.createTempFile("cartucho", ".zip").apply {
        java.util.zip.ZipOutputStream(outputStream()).use { z -> files.forEach { (n, t) -> z.putNextEntry(java.util.zip.ZipEntry(n)); z.write(t.toByteArray()); z.closeEntry() } }
    }
    @Test fun archivosDelEmulador() {
        val to = createTempDirectory(); val z = zip("PPSSPP/a.txt" to "hola", "PPSSPP/flash0/font/b.pgf" to "x")
        unpack(z, to); assertEquals("hola", java.io.File(to, "PPSSPP/a.txt").readText()); assertTrue(java.io.File(to, "PPSSPP/flash0/font/b.pgf").exists())
        // Un .zip malicioso no puede escribir fuera de su carpeta.
        val bad = zip("../fuera.txt" to "no"); runCatching { unpack(bad, to) }; assertFalse(java.io.File(to.parentFile, "fuera.txt").exists())
        z.delete(); bad.delete(); to.deleteRecursively()
    }
    private fun createTempDirectory() = java.nio.file.Files.createTempDirectory("cartucho").toFile()
    @Test fun partidasComprimidas() {
        val dir = createTempDirectory(); val f = java.io.File(dir, "juego.1")
        val small = ByteArray(1000) { it.toByte() }; writeState(f, small); assertEquals(1000L, f.length()); assertArrayEquals(small, readState(f))
        val big = ByteArray(20 shl 20).also { java.util.Random(1).nextBytes(it); it.fill(0, 1 shl 20) }; writeState(f, big)
        assertTrue(f.length() < 2 shl 20); assertArrayEquals(big, readState(f))
        // Una partida pequeña que casualmente empieza como un .gz se lee tal cual.
        val odd = ByteArray(100).also { it[0] = 0x1f; it[1] = 0x8b.toByte() }; writeState(f, odd); assertArrayEquals(odd, readState(f))
        assertEquals(listOf("juego.1"), dir.list()!!.toList()); dir.deleteRecursively()
    }
    @Test fun laMarcaNuncaQuedaEnOtraPestana() {
        val tabs = listOf("t:HOME", "t:CONSOLES", "t:FAVS", "search", "quick"); val home = listOf(tabs, listOf("g:1", "g:2"), listOf("w:random"))
        assertEquals("g:1", startAt(home, null, "t:HOME")); assertEquals("g:2", startAt(home, "g:2", "t:HOME"))
        // Lo recordado ya no existe, o era una pestaña.
        assertEquals("g:1", startAt(home, "g:9", "t:HOME")); assertEquals("g:1", startAt(home, "t:CONSOLES", "t:HOME")); assertEquals("g:1", startAt(home, "quick", "t:HOME"))
        // Una pantalla vacía, como Favoritos sin favoritos.
        assertEquals("t:FAVS", startAt(listOf(tabs), null, "t:FAVS")); assertEquals("t:FAVS", startAt(listOf(tabs), "t:CONSOLES", "t:FAVS"))
        assertEquals("a:1", startAt(listOf(tabs, listOf("appsort", "apphid"), listOf("a:1")), null, "t:APPS"))
        assertEquals("sethome", startAt(listOf(listOf("sethome", "later")), null, "t:ASKHOME"))
    }
    @Test fun tamanos() {
        assertEquals("0 MB", size(0)); assertEquals("1 MB", size(800)); assertEquals("512 MB", size(512_000_000)); assertEquals("1,0 GB", size(999_900_000))
        assertEquals("45,2 GB", size(45_230_000_000)); assertEquals("117 GB", size(117_388_187_250)); assertEquals("1,5 TB", size(1_500_000_000_000))
    }
    /** Si cambiara, se perderían las carátulas que ya están descargadas. */
    @Test fun nombreDeLaCaratulaGuardada() {
        for (n in listOf("Tetris.gb", "Pokémon – Edición Roja (Spain).gb", "")) assertEquals(
            "gb/" + java.security.MessageDigest.getInstance("SHA-1").digest(n.toByteArray()).joinToString("", limit = 10, truncated = "") { "%02x".format(it) }, coverKey("gb", n))
    }
    @Test fun todasLasConsolasTienenEmulador() {
        assertEquals(CONSOLES.map { it.id }.toSet(), CORES.keys)
        CORES.forEach { (id, c) ->
            c.sharp?.let { assertEquals(id, 3, it.second.size) }
            c.layout?.let { l -> assertTrue(id, l.second.size > 1 && l.second.map { it.second }.toSet().size == l.second.size) }
        }
    }
}
