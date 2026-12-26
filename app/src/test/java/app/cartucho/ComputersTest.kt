package app.cartucho

import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** MSX, Amiga y X68000: cómo se llaman sus juegos, qué ordenador se monta y qué se teclea. */
class ComputersTest {
    @After fun olvida() { Marks.known = emptySet() }
    private fun title(f: String, c: String) = Classifier.title(f, c)
    private fun discs(c: String, vararg n: String) = versionsOf(n.mapIndexed { i, f -> Game(c, Classifier.title(f, c), "tg:$i", f) }).map { v -> v.games.map { it.file } }

    @Test fun losNombresDeAmiga() {
        Marks.known = setOf("pagina")
        assertEquals("Gata de Mar 2", title("Gata de Mar 2_Disk11 - Pagina.es.zip", "amiga")); assertEquals("Gata de Mar 2 (Disk 11)", labelOf("Gata de Mar 2_Disk11 - Pagina.es.zip", "amiga"))
        assertEquals("Gata", title("Gata (AGA)_DiskB - Pagina.es.zip", "amiga")); assertEquals("Gata (Unk)", labelOf("ZZZ-UNK-Gata - Pagina.es.zip", "amiga"))
        // Los de WHDLoad van pegados. Con la versión detrás se sabe que lo son.
        assertEquals("Perro Verde 2 (v1.4) (AGA)", labelOf("PerroVerde2_v1.4_AGA_0044.lha", "amiga")); assertEquals("Perro Verde (v1.02) (CD32)", labelOf("PerroVerde_V1.02_CD32 - Pagina.es.lha", "amiga"))
        assertEquals("Perro Verde (AGA)", labelOf("PerroVerdeAGA.zip", "amiga")); assertEquals("Perro De La Huerta", labelOf("PerroDeLaHuerta.zip", "amiga"))
        assertEquals("PerroVerde", labelOf("PerroVerde.zip", "amiga")); assertEquals("PerroVerdeAGA", labelOf("PerroVerdeAGA.zip", "snes"))
    }
    @Test fun losNombresDeX68000() {
        Marks.known = setOf("pagina")
        assertEquals("Luna Llena (1993) (Disk 2)", labelOf("Luna_Llena_1993Casa_Disk_2_of_2Disk_B_Pagina_es.zip", "x68k"))
        assertEquals("Luna Llena (v0.999) (1995) (Disk 2)", labelOf("Luna_Llena_v0_999_1995TNB_CosaDisk_2_Pagina_es.zip", "x68k"))
        assertEquals("Luna Llena", title("Luna Llena (199x)(Casa)(Disk 1 of 2)(Disk A) - Pagina.es.zip", "x68k"))
    }
    @Test fun comoPideElJuegoCadaDisco() {
        assertEquals("Disk 2", discTag("Luna (1993)(Casa)(Disk 3 of 4)(Disk 2) - Pagina.es.zip")); assertEquals("System", discTag("Luna (1993)(Casa)(Disk 1 of 4)(System).dim"))
        assertEquals("Disk B", discTag("Luna_Llena_1993Casa_Disk_2_of_2Disk_B_Pagina_es.zip")); assertEquals("Disk A", discTag("Luna_1993CasaDisk_1_of_2Disk_Aa2_Pagina_es.zip")); assertEquals("Data", discTag("Luna_1993CasaDisk_2_of_2Dataa_Pagina_es.zip")); assertEquals("Data B", discTag("Luna_1993CasaDisk_2_of_2Data_B_Pagina_es.zip"))
        for (n in listOf("Luna (1993)(Casa)(Disk 1 of 2).dim", "Luna (1993)(Casa)(Disk 1 of 2)[a].dim", "Gata_Disk2 - Pagina.es.zip", "Luna_1993CasaDisk_2_of_2_Pagina_es.zip")) assertEquals(n, "", discTag(n))
    }
    @Test fun losDiscosDeUnJuego() {
        // Algunos de Amiga empiezan por el 0, y ese va delante.
        assertEquals(listOf(listOf("Gata_Disk0.zip", "Gata_Disk1.zip", "Gata_Disk2.zip")), discs("amiga", "Gata_Disk2.zip", "Gata_Disk1.zip", "Gata_Disk0.zip"))
        assertEquals((1..11).map { "Gata_Disk$it.zip" }, discs("amiga", *(1..11).map { "Gata_Disk$it.zip" }.sorted().toTypedArray()).single())
        // De los discos que no cambian solo se guardó una copia: valen para todas las versiones.
        val l = discs("x68k", "Luna (1990)(Casa)(Disk 1 of 2).zip", "Luna (1990)(Casa)(Disk 1 of 2)[a].zip", "Luna (1990)(Casa)(Disk 1 of 2)[a2].zip", "Luna (1990)(Casa)(Disk 2 of 2).zip")
        assertEquals(3, l.size); assertTrue(l.all { it.size == 2 && it[1] == "Luna (1990)(Casa)(Disk 2 of 2).zip" }); assertEquals(3, l.map { it[0] }.toSet().size)
    }

    @Test fun elArranqueDeWhdload() {
        assertNull(slaveOf(listOf("Gata/Gata.info", "Gata/disk.1"), "Gata"))
        assertEquals("Gata/Gata.Slave", slaveOf(listOf("Gata.info", "Gata/disk.1", "Gata/Gata.Slave"), "GataAGA"))
        // El de más afuera; y entre iguales, el que se llama como el juego.
        assertEquals("Gata/Gata.slave", slaveOf(listOf("Gata/otros/A.slave", "Gata/Ayuda.slave", "Gata/Gata.slave"), "Gata"))
    }
    @Test fun losDisquetesEnBlanco() {
        val d = kotlin.io.path.createTempDirectory().toFile()
        fun disk(tracks: Int, size: Int, used: Int = 0, mark: Int = -1) = ByteArray(12 + tracks * 12 + size).also { b -> "UAE-1ADF".toByteArray().copyInto(b); b[11] = tracks.toByte(); for (t in 0 until tracks) { b[12 + t * 12 + 3] = 1; b[12 + t * 12 + 6] = 0x31 }; if (used > 0) b[12 + 11] = used.toByte(); if (mark >= 0) b[12 + tracks * 12 + mark] = 1 }
        fun put(n: String, b: ByteArray) = File(d, n).apply { writeBytes(b) }
        val blank = put("a_save.adf", disk(166, 200_000)); val used = put("b_save.adf", disk(166, 200_000, used = 8)); val written = put("c_save.adf", disk(166, 200_000, mark = 199_999))
        val game = put("d.auto", ByteArray(40)); val other = put("e_save.adf", ByteArray(500)); val cut = put("f_save.adf", disk(166, 0).copyOf(300))
        assertTrue(blankDisk(blank)); for (f in listOf(used, written, other, cut)) assertFalse(f.name, blankDisk(f))
        sweepDisks(d); assertEquals(setOf("b_save.adf", "c_save.adf", "d.auto", "e_save.adf", "f_save.adf"), d.list()!!.toSet()); assertTrue(game.exists()); d.deleteRecursively()
    }

    @Test fun elOrdenadorDeMsx() {
        assertNull(Msx.forDisk(emptySet())); assertNull(Msx.forTape(setOf("MSX2EXT.ROM"))); assertNull(Msx.forDisk(setOf("MSX.ROM", "MSX2.ROM", "MSX2EXT.ROM")))
        val all = Msx.ROMS.toSet(); assertEquals("MSX2+", Msx.forDisk(all)); assertEquals("MSX", Msx.forTape(all)); assertEquals("MSX2", Msx.forDisk(all - "MSX2PEXT.ROM"))
        assertEquals("MSX2", Msx.forTape(setOf("MSX2.ROM", "MSX2EXT.ROM")))
        // Sin las de los fabricantes, la libre; con ellas, de la libre solo queda la música de MSX2+. La disquetera, solo para los discos.
        for (k in listOf("MSX", "MSX2", "MSX2+")) {
            val free = Msx.machine(k, emptySet(), false); val own = Msx.machine(k, all, true)
            assertTrue(k, "cbios_main" in free && "msx/" !in free); assertTrue(k, "cbios_main" !in own && "PANASONICDISK.ROM" in own); assertFalse(k, "DISK.ROM" in Msx.machine(k, all, false))
            assertTrue(own.contains("\r\n[Slots]\r\n")); assertTrue(k, "PHILIPSDISK.ROM" in Msx.machine(k, all - "PANASONICDISK.ROM", true))
        }
        assertTrue(Msx.FILES.size > 3 && Msx.FILES.all { it.startsWith("Databases/") || "C-BIOS" in it })
    }
    @Test fun loQueSeTeclea() {
        fun tape(kind: Int) = byteArrayOf(0x1F, 0xA6.toByte(), 0xDE.toByte(), 0xBA.toByte(), 0xCC.toByte(), 0x13, 0x7D, 0x74) + ByteArray(10) { kind.toByte() } + "JUEGO ".toByteArray()
        assertEquals(listOf("bload\"cas:\",r"), Msx.order(tape(0xD0))); assertEquals(listOf("cload", "run"), Msx.order(tape(0xD3))); assertEquals(listOf("run\"cas:\""), Msx.order(tape(0xEA))); assertTrue(Msx.order(ByteArray(64)).isEmpty())
        // Las comillas no están en el mismo sitio en un teclado japonés.
        assertEquals(listOf('a'.code, SHIFTED or 39, Keyboard.ENTER), Msx.keys(listOf("a\""), false)); assertEquals(listOf('a'.code, SHIFTED or '2'.code, Keyboard.ENTER), Msx.keys(listOf("a\""), true))
        val two = Msx.keys(listOf("cload", "run"), false); assertEquals(5 + 1 + 12 + 3 + 1, two.size); assertEquals(12, two.count { it == 0 })
        assertTrue(Msx.sound("Otro juego").isEmpty()); assertNotEquals(Msx.sound("Snatcher (1988)"), Msx.sound("SD Snatcher (1990)"))
    }
}
