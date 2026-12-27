package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Con archivos inventados: tienen el tamaño y las marcas de los de verdad, y nada más. */
class BiosTest {
    private fun biosFrom(console: String, file: String, b: ByteArray) = app.cartucho.biosFrom(console, file, b).singleOrNull()
    private val mb = 1 shl 20
    private fun made(size: Int, vararg at: Pair<Int, String>) = ByteArray(size).also { b -> for ((i, t) in at) t.toByteArray(Charsets.ISO_8859_1).copyInto(b, i) }
    private fun bytes(size: Int, vararg x: Int) = ByteArray(size).also { b -> x.forEachIndexed { i, v -> b[i] = v.toByte() } }
    private fun zip(vararg n: String) = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> n.forEach { z.putNextEntry(ZipEntry(it)); z.write(1) } } }.toByteArray()
    private val two = made(4 * mb, 0x2700 to "RESET\u0000", 0x2720 to "ROMVER\u0000")
    private val one = made(mb / 2, 0x108 to "Sony Computer Entertainment Inc.")

    @Test fun play2() {
        assertEquals("pcsx2/bios/scph-70004_bios_v12_eur_200.bin", biosFrom("ps2", "SCPH-70004_BIOS_V12_EUR_200.BIN", two))
        // Con cualquier otro nombre también vale, y se guarda con uno que luego se reconoce.
        val to = biosFrom("ps2", "Mi BIOS (Europa).rom0", two)!!
        assertEquals("pcsx2/bios/ps2-mibioseuropa.bin", to); assertEquals(to, biosFor("ps2", baseName(to)))
        assertNull(biosFrom("ps2", "scph1001.bin", one)); assertNull(biosFrom("ps2", "scph-70004.bin", ByteArray(4 * mb)))
        assertNull(biosFrom("ps2", "SCPH-70004.bin", ByteArray(100)))
        assertEquals("pcsx2/bios/scph-70004.nvm", biosFrom("ps2", "SCPH-70004.nvm", ByteArray(1024)))
    }

    @Test fun lasDemas() {
        assertEquals("scph5501.bin", biosFrom("ps1", "SCPH5501.BIN", one)); assertEquals("scphplay.bin", biosFrom("ps1", "Play.bin", one)); assertNull(biosFrom("ps1", "scph5501.bin", two))
        assertEquals("scphplay.bin", biosFor("ps1", "scphplay.bin"))
        assertEquals("disksys.rom", biosFrom("nes", "FDS bios.bin", ByteArray(8192))); assertNull(biosFrom("nes", "disksys.rom", ByteArray(40976)))
        assertEquals("gba_bios.bin", biosFrom("gba", "x.bin", bytes(16384, 0x18, 0, 0, 0xEA))); assertNull(biosFrom("gba", "gba_bios.bin", ByteArray(16384)))
        assertEquals("gb_bios.bin", biosFrom("gb", "dmg.bin", bytes(256, 0x31, 0xFE, 0xFF))); assertEquals("gbc_bios.bin", biosFrom("gb", "cgb.bin", bytes(2304, 0x31, 0xFE, 0xFF)))
        assertEquals("dc/dc_boot.bin", biosFrom("dc", "boot.bin", ByteArray(2 * mb))); assertEquals("dc/dc_flash.bin", biosFrom("dc", "flash.bin", ByteArray(131072)))
        assertEquals("bios_MD.bin", biosFrom("md", "tmss.md", made(2048, 0x100 to "SEGA"))); assertEquals("bios.gg", biosFrom("gg", "gg.bin", ByteArray(1024)))
        assertEquals("bios_U.sms", biosFrom("sms", "BIOS_U.sms", ByteArray(8192))); assertEquals(3, app.cartucho.biosFrom("sms", "sms.bin", ByteArray(131072)).size); assertNull(biosFrom("sms", "a.sms", ByteArray(9000)))
        assertNull(biosFrom("snes", "bios.bin", ByteArray(8192)))
    }

    @Test fun recreativas() {
        assertEquals("fbneo/neogeo.zip", biosFrom("arcade", "neogeo (1).zip", zip("a"))); assertEquals("fbneo/neogeo.zip", biosFrom("arcade", "bios.zip", zip("sp-s2.sp1", "sfix.sfix")))
        assertEquals("fbneo/pgm.zip", biosFrom("arcade", "placa.zip", zip("pgm_m01s.rom"))); assertNull(biosFrom("arcade", "sf2.zip", zip("sf2.03"))); assertNull(biosFrom("arcade", "neogeo.zip", ByteArray(50)))
    }

    @Test fun lasDeLasNuevas() {
        assertEquals("dc/naomi.zip", biosFrom("naomi", "naomi (1).zip", zip("a"))); assertEquals("dc/awbios.zip", biosFrom("naomi", "atomis.zip", zip("bios0.ic23"))); assertEquals("dc/naomi.zip", biosFrom("naomi", "bios.zip", zip("epr-21576h.ic27")))
        assertNull(biosFrom("naomi", "crzytaxi.zip", zip("epr-21684.ic22"))); assertNull(biosFrom("naomi", "naomi.zip", ByteArray(50)))
        val town = ByteArray(1 shl 20).also { "Satellaview BS-X     ".toByteArray().copyInto(it, 0x7FC0) }
        assertEquals("BS-X.bin", biosFrom("snes", "BS-X BIOS (J) [!].sfc", town)); assertNull(biosFrom("snes", "BS-X.bin", ByteArray(1 shl 20)))
        assertEquals("lynxboot.img", biosFrom("lynx", "boot.bin", ByteArray(512))); assertEquals("5200.rom", biosFrom("a52", "atari.bin", ByteArray(2048))); assertNull(biosFrom("a52", "juego.a52", ByteArray(16384)))
    }

    @Test fun lasDeLasRarezas() {
        // Si no es la de siempre, vale con que se llame como debe y mida lo mismo.
        assertEquals("colecovision.rom", biosFrom("cv", "coleco.rom", ByteArray(8192))); assertNull(biosFrom("cv", "colecoa.rom", ByteArray(8192))); assertNull(biosFrom("cv", "coleco.rom", ByteArray(100))); assertNull(biosFrom("cv", "zenji.rom", ByteArray(8192)))
        assertEquals("exec.bin", biosFrom("intv", "EXEC.BIN", ByteArray(8192))); assertEquals("grom.bin", biosFrom("intv", "grom.bin", ByteArray(2048))); assertNull(biosFrom("intv", "grom.bin", ByteArray(8192)))
        assertEquals("o2rom.bin", biosFrom("o2", "o2rom.bin", ByteArray(1024))); assertNull(biosFrom("o2", "o2rom.bin", ByteArray(2048))); assertEquals("sl31254.bin", biosFrom("chf", "sl31254.bin", ByteArray(1024)))
        val d = java.nio.file.Files.createTempDirectory("bios").toFile()
        // De Intellivision hacen falta los dos archivos; de las demás, uno.
        assertTrue(lacksBios(d, "intv")); File(d, "exec.bin").writeBytes(ByteArray(8192)); assertTrue(lacksBios(d, "intv")); File(d, "grom.bin").writeBytes(ByteArray(2048)); assertFalse(lacksBios(d, "intv"))
        assertTrue(lacksBios(d, "cv")); File(d, "colecovision.rom").writeBytes(ByteArray(8192)); assertFalse(lacksBios(d, "cv")); assertFalse(lacksBios(d, "chf")); assertFalse(lacksBios(d, "nes")); d.deleteRecursively()
    }

    @Test fun lasDeDisco() {
        val sat = made(mb / 2, 0 to "SEGA SEGASATURN "); assertEquals("saturn_bios.bin", biosFrom("sat", "mi saturno.bin", sat)); assertEquals("sega_101.bin", biosFrom("sat", "SEGA_101.BIN", sat))
        assertNull(biosFrom("sat", "saturn_bios.bin", ByteArray(mb / 2))); assertNull(biosFrom("sat", "saturn_bios.bin", ByteArray(100)))
        for ((z, n) in listOf("E" to "bios_CD_E.bin", "U" to "bios_CD_U.bin", "J" to "bios_CD_J.bin")) {
            assertEquals(n, biosFrom("mcd", "arranque.bin", made(mb / 8, 0x100 to "SEGA MEGA DRIVE ", 0x120 to "MEGA-CD BOOT ROM", 0x1F0 to z))); assertEquals(n, biosFor("mcd", n.lowercase()))
        }
        assertNull(biosFrom("mcd", "bios_CD_E.bin", ByteArray(mb / 8)))
        assertEquals("neocd/neocd-fronti.rom", biosFrom("ngcd", "Front i.bin", bytes(mb / 2, 0x00, 0x10, 0xF3, 0x00))); assertEquals("neocd/neocd.bin", biosFrom("ngcd", "neocd.bin", bytes(mb / 2, 0x10, 0x00, 0x00, 0xF3)))
        assertEquals("neocd/neocd.zip", biosFor("ngcd", "neocd.zip")); assertNull(biosFrom("ngcd", "neocd.bin", ByteArray(mb / 2)))
        // La de PC Engine CD se reconoce por su contenido exacto: las tarjetas 1 y 2 no sirven para todos los juegos.
        assertNull(biosFrom("pcecd", "syscard3.pce", ByteArray(262144))); assertEquals("syscard3.pce", biosFor("pcecd", "syscard3.pce")); assertNull(biosFor("pcecd", "syscard1.pce"))
    }

    @Test fun zonasDeMegaCd() {
        val d = kotlin.io.path.createTempDirectory().toFile(); assertEquals("la europea, «bios_CD_E.bin» y la americana, «bios_CD_U.bin» y la japonesa, «bios_CD_J.bin»", lackingZones(d))
        File(d, "bios_CD_E.bin").writeBytes(ByteArray(1)); File(d, "bios_CD_J.bin").writeBytes(ByteArray(1)); assertEquals("la americana, «bios_CD_U.bin»", lackingZones(d))
        File(d, "bios_CD_U.bin").writeBytes(ByteArray(1)); assertEquals("", lackingZones(d)); d.deleteRecursively()
    }

    @Test fun lasQueYaEstan() {
        val d = kotlin.io.path.createTempDirectory().toFile(); val p = File(d, "pcsx2/bios").apply { mkdirs() }
        File(p, "scph-70004.nvm").writeBytes(ByteArray(1024)); File(d, "scph5501.bin").writeBytes(one)
        // Lo que deja el emulador al lado no es una BIOS.
        assertTrue(biosFiles(d, "ps2").isEmpty()); assertEquals(1, biosFiles(d, "ps1").size); assertTrue(biosFiles(d, "nes").isEmpty())
        File(p, "scph-70004.bin").writeBytes(two); assertEquals(1, biosFiles(d, "ps2").size); d.deleteRecursively()
    }

    @Test fun ajuste() {
        for ((id, b) in BIOS) {
            val c = CONSOLES.first { it.id == id }; val l = optionsOf(c, CORES.getValue(id), false, false)
            assertEquals(id, BIOS_KEY, l.first { it.tab == Tab.SYSTEM }.key); assertTrue("$id: ${b.about.length}", b.about.length <= 110)
            if (b.turn != null) { val (o, v) = biosTurn(id, l)!!; assertTrue(o.key != BIOS_KEY && o.values.any { it.first == v }) }
        }
        assertTrue(optionsOf(CONSOLES.first { it.id == "n64" }, CORES.getValue("n64"), false, false).none { it.key == BIOS_KEY })
    }

    // ---- El tema de las BIOS: nadie dice de qué consola es cada una ----

    private fun pack(vararg l: Pair<String, ByteArray>) = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> l.forEach { (n, b) -> z.putNextEntry(ZipEntry(n)); z.write(b) } } }.toByteArray()
    private fun stock(system: File, name: String, b: ByteArray): Stocked { val f = File(system, "bajado.tmp").apply { parentFile!!.mkdirs(); writeBytes(b) }; return kotlinx.coroutines.runBlocking { stockBios(system, name, f) }.also { f.delete() } }
    private fun place() = java.nio.file.Files.createTempDirectory("bios").toFile()
    private val saturn = made(mb / 2, 0 to "SEGA SEGASATURN ")
    private val mega = made(mb / 8, 0x100 to "SEGA", 0x120 to "BOOT", 0x1F0 to "E")
    private val neo = bytes(mb / 2, 0x00, 0x10, 0xF3, 0x00)

    @Test fun seSabeDeCualEs() {
        fun of(n: String, b: ByteArray) = biosAny(n, b).keys.toList()
        assertEquals(listOf("sat"), of("x.bin", saturn)); assertEquals(listOf("mcd"), of("x.bin", mega)); assertEquals(listOf("ps2"), of("x.bin", two)); assertEquals(listOf("ps1"), of("x.bin", one)); assertEquals(listOf("ngcd"), of("x.bin", neo))
        assertEquals(listOf("gba"), of("x", bytes(16384, 0x18, 0, 0, 0xEA))); assertEquals(listOf("gb"), of("x", bytes(256, 0x31, 0xFE, 0xFF))); assertEquals(listOf("gbc"), of("x", bytes(2304, 0x31, 0xFE, 0xFF)))
        assertEquals(listOf("intv"), of("exec.bin", ByteArray(8192))); assertEquals(listOf("x68k"), of("cgrom.dat", ByteArray(786432))); assertEquals(listOf("arcade"), of("skns.zip", pack("a" to neo)))
    }

    @Test fun porElTamañoSoloNoVale() {
        // Miden lo mismo que la BIOS de varias consolas, pero nada dice que lo sean.
        for (n in listOf(512, 1024, 2048, 8192, 16384, 32768, 131072, 262144, mb / 2, 2 * mb)) assertEquals("$n", emptyMap<String, List<String>>(), biosAny("copiadora.bin", ByteArray(n)))
        assertEquals(listOf("nes"), biosAny("disksys.rom", ByteArray(8192)).keys.toList()); assertEquals(listOf("a52"), biosAny("5200.rom", ByteArray(2048)).keys.toList())
        assertEquals(listOf("sms"), biosAny("bios_U.sms", ByteArray(8192)).keys.toList()); assertEquals(listOf("dc"), biosAny("dc_flash.bin", ByteArray(131072)).keys.toList())
    }

    @Test fun cadaUnaASuSitio() {
        val d = place(); val r = stock(d, "todas.zip", pack("a/saturn_bios.bin" to saturn, "b.bin" to mega, "neogeo.zip" to pack("sfix.sfix" to ByteArray(9)), "leeme.txt" to ByteArray(30)))
        assertEquals(setOf("sat", "mcd", "arcade"), r.of); assertEquals(r.of, r.fresh); assertEquals(setOf("saturn_bios.bin", "bios_CD_E.bin", "fbneo/neogeo.zip"), r.at)
        r.at.forEach { assertTrue(it, File(d, it).length() > 0) }
        // Otra vez lo mismo: está todo, y no se ha puesto nada nuevo.
        val again = stock(d, "todas.zip", pack("a/saturn_bios.bin" to saturn)); assertEquals(setOf("sat"), again.of); assertTrue(again.fresh.isEmpty()); assertEquals(setOf("saturn_bios.bin"), again.at)
        val none = stock(d, "Wild Card.zip", pack("copiadora.sfc" to ByteArray(32768))); assertTrue(none.of.isEmpty() && none.at.isEmpty())
        d.deleteRecursively()
    }

    @Test fun laQueYaEstabaNoSeCambia() {
        val d = place(); File(d, "saturn_bios.bin").writeBytes(ByteArray(mb / 2) { 7 }); stock(d, "saturn_bios.bin", saturn).let { assertEquals(setOf("sat"), it.of); assertTrue(it.at.isEmpty() && it.fresh.isEmpty()) }; assertEquals(7, File(d, "saturn_bios.bin").readBytes()[0].toInt())
        // Una vacía no es ninguna.
        File(d, "bios_CD_E.bin").writeBytes(ByteArray(0)); assertTrue(biosFiles(d, "mcd").isEmpty()); assertEquals(setOf("mcd"), stock(d, "x.bin", mega).fresh); assertEquals(1, biosFiles(d, "mcd").size)
        d.deleteRecursively()
    }

    @Test fun conUnaDePlayStation2Basta() {
        val d = place(); assertEquals(setOf("ps2"), stock(d, "SCPH-70004.bin", two).fresh)
        val other = stock(d, "SCPH-39001.bin", two); assertEquals(setOf("ps2"), other.of); assertTrue(other.at.isEmpty() && other.fresh.isEmpty()); assertEquals(1, biosFiles(d, "ps2").size)
        // Lo que va con la suya sí se pone.
        assertEquals(setOf("pcsx2/bios/scph-70004.nvm"), stock(d, "SCPH-70004.nvm", ByteArray(1024)).at)
        d.deleteRecursively()
    }

    @Test fun laDeNeoGeoCdValeParaLasDos() {
        val d = place(); val r = stock(d, "neocdz.zip", pack("neocd.bin" to neo, "000-lo.lo" to ByteArray(131072))); assertEquals(setOf("arcade", "ngcd"), r.of); assertEquals(setOf("fbneo/neocdz.zip", "neocd/neocd.bin"), r.at)
        // Lleva una pieza de la de Neo Geo, pero no es la de Neo Geo.
        val e = place(); val z = stock(e, "neocd.zip", pack("neocd.bin" to neo, "front-sp1.bin" to neo, "000-lo.lo" to ByteArray(131072))); assertEquals(setOf("ngcd"), z.of); assertEquals(setOf("neocd/neocd.bin", "neocd/front-sp1.bin"), z.at)
        assertEquals(setOf("fbneo/neogeo.zip"), stock(e, "neogeo (1).zip", pack("a" to ByteArray(9))).at); e.deleteRecursively()
        // La que venía con los juegos de ColecoVision es suya, y no de Arcade.
        assertEquals(setOf("cv"), stock(d, "coleco.zip", pack("coleco.rom" to ByteArray(8192), "czz50.rom" to ByteArray(16384))).of)
        d.deleteRecursively()
    }

    @Test fun elTemaYLoApuntado() {
        for (n in listOf("neogeo.zip", "SCPH-70004.bin", "kick34005.A500", "MSX.ROM")) assertTrue(n, biosNamed(n)); for (n in listOf("msx.zip", "Super Wild Card BIOS.zip")) assertFalse(n, biosNamed(n))
        for (n in listOf("BIOS", "Bios", "bios", "🕹 BIOS", "Mis BIOS", "BIOS - Todas")) assertTrue(n, biosTopic(n)); for (n in listOf("Biosfera", "SNES", "General", "PS2 - BIOS")) assertFalse(n, biosTopic(n))
        val k = Kit(7, 99, "BS-X BIOS (J) [!].zip", listOf("snes"), listOf("BS-X.bin"), 32); val b = Kit.of(k.line())!!
        assertEquals(k.line(), b.line()); assertEquals(listOf("BS-X.bin"), b.at); assertEquals("BS-X BIOS (J) [!].zip", b.name); assertTrue(Kit.of(Kit(1, 2, "x", emptyList(), emptyList(), 3).line())!!.of.isEmpty()); assertNull(Kit.of("rota"))
    }
}
