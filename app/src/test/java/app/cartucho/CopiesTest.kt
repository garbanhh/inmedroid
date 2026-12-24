package app.cartucho

import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** La copia de seguridad: qué lleva, que vuelve igual y que nunca pisa lo que no debe. */
class CopiesTest {
    private val dir = File.createTempFile("copia", "").also { it.delete(); it.mkdirs() }
    @After fun clean() { dir.deleteRecursively() }
    private val a = File(dir, "a"); private val b = File(dir, "b")
    private fun File.put(path: String, t: String, at: Long = 1_000_000_000_000) = File(this, path).run { parentFile!!.mkdirs(); writeText(t); setLastModified(at) }
    private fun copy(from: File, diary: List<String> = emptyList(), device: String = "RG"): ByteArray = ByteArrayOutputStream().also { o -> itemsIn(from).let { l -> pack(o, Head(5, device, "0.24", l.map { it.first }, diary), l.map { it.second }) } }.toByteArray()
    private fun back(z: ByteArray, to: File, strange: Boolean = false, keep: Set<String> = emptySet()) { val h = verify(z.inputStream()); unpack(z.inputStream(), to, compare(h, to).put.filter { groupOf(it.path) !in keep }.map { it.path }.toSet(), strange) }
    private fun refuses(f: () -> Unit) = try { f(); false } catch (e: Problem) { true }

    @Test fun queLleva() {
        for (p in listOf("saves/gba/juego.gba.auto", "saves/gba/juego.gba.1", "saves/gba/juego.gba.1.png", "saves/gba/juego.gba.srm", "saves/psp/SAVEDATA/ULES1/DATA.BIN", "saves/gc/User/GC/EUR/Card A/x.gci", "ajustes/gba.txt", "ajustes/gba/juego.gba.txt",
            "system/dc/vmu_save_B1.bin", "system/dc/dc_nvmem.bin", "system/pcsx2/memcards/Mcd001.ps2")) a.put(p, p)
        for (p in listOf("saves/gba/juego.gba.auto.tmp", "saves/gba/juego.gba.probando", "saves/psp/NAND/flash0/font/a.pgf", "saves/gc/User/Cache/x", "saves/gc/User/Logs/y", "ajustes/gba.txt.antes", "system/dc/dc_boot.bin", "system/pcsx2/bios/scph.bin", "system/PPSSPP/compat.ini", "cores/mgba.so", "biblioteca.tsv")) a.put(p, "no")
        val h = headOf(copy(a).inputStream()); assertEquals(11, h.items.size); assertTrue(h.items.none { File(a, it.path).readText() == "no" })
        // El juego de GBA, el de PSP, el de GameCube, la memoria de Dreamcast y la tarjeta de PS2.
        assertEquals(5, h.saves)
    }

    @Test fun vuelveIgual() {
        a.put("saves/gb/Un juego ñ [1].gb.auto", "x".repeat(300_000), 1_700_000_001_000); a.put("ajustes/gb.txt", "k=v"); a.put("system/pcsx2/memcards/Mcd001.ps2", "tarjeta")
        val z = copy(a); back(z, b); for (p in listOf("saves/gb/Un juego ñ [1].gb.auto", "ajustes/gb.txt", "system/pcsx2/memcards/Mcd001.ps2")) assertEquals(File(a, p).readText(), File(b, p).readText())
        assertEquals(1_700_000_001_000, File(b, "saves/gb/Un juego ñ [1].gb.auto").lastModified()); assertTrue(compare(headOf(z.inputStream()), b).put.isEmpty()); assertTrue(b.walk().none { it.name.endsWith(".tmp") || it.name.endsWith(".antes") })
    }

    @Test fun laPartidaMasNuevaNoSePisa() {
        a.put("saves/gb/a.gb.auto", "vieja", 1_000_000); a.put("saves/gb/a.gb.1", "hueco", 1_000_000); a.put("saves/gb/b.gb.srm", "de la copia", 9_000_000); val z = copy(a); val h = headOf(z.inputStream())
        b.put("saves/gb/a.gb.auto", "nueva", 5_000_000); b.put("saves/gb/a.gb.1", "hueco", 1_000_000); b.put("saves/gb/b.gb.srm", "de antes", 2_000_000); b.put("saves/gb/c.gb.auto", "solo aquí")
        val p = compare(h, b); assertEquals(setOf("saves/gb/a.gb"), p.newer); assertEquals(setOf("saves/gb/a.gb.auto", "saves/gb/b.gb.srm"), p.put.map { it.path }.toSet())
        back(z, b, keep = p.newer); assertEquals("nueva", File(b, "saves/gb/a.gb.auto").readText()); assertEquals("de la copia", File(b, "saves/gb/b.gb.srm").readText()); assertEquals("solo aquí", File(b, "saves/gb/c.gb.auto").readText())
        back(z, b); assertEquals("vieja", File(b, "saves/gb/a.gb.auto").readText())
    }

    @Test fun deOtraConsolaLosAjustesSePuedenDeshacer() {
        a.put("ajustes/ps1/a.cue.txt", "nuevo"); a.put("ajustes/ps1.txt", "nuevo"); b.put("ajustes/ps1.txt", "el que iba bien"); val z = copy(a); back(z, b, strange = true)
        assertEquals("nuevo", File(b, "ajustes/ps1.txt").readText()); assertEquals("el que iba bien", File(b, "ajustes/ps1.txt.antes").readText()); assertEquals("", File(b, "ajustes/ps1/a.cue.txt.antes").readText())
    }

    @Test fun dañadaNoSeUsa() {
        a.put("saves/gb/a.gb.auto", "abc".repeat(50_000)); a.put("saves/gb/b.gb.auto", "def".repeat(50_000)); val z = copy(a)
        assertTrue(refuses { verify(z.copyOf(z.size / 2).inputStream()) }); assertTrue(refuses { verify(z.clone().also { it[z.size / 3] = (it[z.size / 3] + 1).toByte() }.inputStream()) }); assertTrue(refuses { verify("hola".byteInputStream()) }); assertTrue(refuses { headOf(ByteArray(0).inputStream()) })
        // Un .zip cualquiera, que podría ser un juego.
        val o = ByteArrayOutputStream(); ZipOutputStream(o).use { it.putNextEntry(ZipEntry("juego.gb")); it.write(1) }; assertTrue(refuses { headOf(o.toByteArray().inputStream()) })
        // Una copia a la que le han quitado un archivo.
        val s = ByteArrayOutputStream(); ZipOutputStream(s).use { w -> ZipInputStream(z.inputStream()).let { r -> while (true) { val e = r.nextEntry ?: break; if (e.name.endsWith("b.gb.auto")) continue; w.putNextEntry(ZipEntry(e.name)); r.copyTo(w) } } }; assertTrue(refuses { verify(s.toByteArray().inputStream()) })
    }

    /** Una copia trucada no puede escribir fuera de donde van las partidas y los ajustes. */
    @Test fun noEscribeDondeNoDebe() {
        for (p in listOf("saves/gb/a.auto", "ajustes/gb.txt", "ajustes/gb/a.gb.txt", "system/dc/vmu_save_B1.bin", "system/pcsx2/memcards/Mcd001.ps2")) assertTrue(p, allowed(p))
        for (p in listOf("cores/mgba.so", "../shared_prefs/cartucho.xml", "saves/../cores/x.so", "saves/gb/../../cores/x.so", "saves/a", "ajustes/x.so", "system/pcsx2/bios/x.bin", "system/dolphin-emu/Sys/x", "/etc/x", "saves//x", "saves\\gb\\x", "partida.txt")) assertFalse(p, allowed(p))
        val f = File(dir, "x").apply { writeText("malo") }; val o = ByteArrayOutputStream(); pack(o, Head(1, "", "", listOf(Item("cores/mgba.so", 1, 4, java.util.zip.CRC32().apply { update("malo".toByteArray()) }.value)), emptyList()), listOf(f)); assertTrue(refuses { verify(o.toByteArray().inputStream()) })
    }

    @Test fun apuntes() {
        val r = Ref("gba", "Juegos/gba/Un juego (Spain).gba"); val n = Ref("ps1", "Otro.chd", "Otro (Europe).zip")
        val d = Diary(mapOf("theme" to 1), listOf(r, n), mapOf(r to Played(7, 99)), listOf(n), mapOf(r to "Un juego [gba].gba"), mapOf(20000L to 3), setOf("a:x/y"), linkedMapOf("Pendientes" to listOf(r), "Vacía" to emptyList()), mapOf("alt_arcade_x.zip" to true, "disc_ps1/Otro.chd.auto" to 1, "tuned_a" to "{x=1}"))
        a.put("saves/gb/a.gb.auto", "x"); val e = Diary.read(headOf(copy(a, d.lines()).inputStream()).diary + "cosa nueva\t1")
        assertEquals(d.options, e.options); assertEquals(d.favs, e.favs); assertEquals(7, e.played.getValue(r).times); assertEquals(99, e.played.getValue(r).last); assertEquals(d.picks, e.picks); assertEquals(d.apart, e.apart); assertEquals(d.days, e.days); assertEquals(d.hidden, e.hidden); assertEquals(d.lists, e.lists); assertEquals(d.games, e.games)
        assertEquals(r, Ref.of(r.uri)); assertEquals(n, Ref.of(n.uri))
    }

    @Test fun cuando() {
        val z = java.time.ZoneId.of("Europe/Madrid"); fun t(s: String) = java.time.LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli()
        val now = t("2026-12-24T16:00")
        assertEquals("Hoy a las 15:39", Rescue.whenWas(t("2026-12-24T15:39"), now, z)); assertEquals("Ayer a la 1:05", Rescue.whenWas(t("2026-12-23T01:05"), now, z)); assertEquals("2 de octubre a las 9:00", Rescue.whenWas(t("2026-10-02T09:00"), now, z)); assertEquals("2 de octubre de 2025 a las 9:00", Rescue.whenWas(t("2025-10-02T09:00"), now, z))
    }

    // ---- Seguir a un juego que cambia de sitio ----

    private fun at(console: String, path: String) = path.substringAfterLast('/').let { Game(console, it, "content://a/tree/primary%3AJuegos/document/" + java.net.URLEncoder.encode("primary:Juegos/$path", "UTF-8").replace("+", "%20"), it) }
    private fun move(from: Game, vararg now: Game, came: Boolean = true) = follow(mapOf(from.uri to Ref.of(from)), now.toList(), if (came) now.map { it.uri }.toSet() else emptySet())[from.uri]

    @Test fun sigueAlJuegoMovido() {
        val g = at("gba", "gba/Un juego+ (Spain).gba"); val to = at("gba", "gba/Rol/Un juego+ (Spain).gba")
        assertEquals(to, move(g, at("gba", "gba/Otro.gba"), to)); assertNull(move(g, at("gba", "gba/Otro.gba"), at("gb", "gb/Un juego+ (Spain).gba")))
        // Por la dirección sola también se sabe de qué consola era.
        assertEquals(Ref("gba", "Juegos/gba/Un juego+ (Spain).gba"), Ref.of(g.uri)); assertNull(Ref.of("content://a/tree/x/document/primary%3AFotos%2Fa.jpg")); assertNull(Ref.of("tg:1/2"))
        // De dos iguales, el de la carpeta más parecida.
        val x = at("gba", "Copias/gba/Rol/a.gba"); assertEquals(x, move(at("gba", "gba/Rol/a.gba"), at("gba", "gba/Otros/a.gba"), x))
    }

    @Test fun losQueSeLlamanTodosIgual() {
        val g = at("dc", "dc/Sonic/disc.gdi"); assertNull(move(g, at("dc", "dc/Crazy/disc.gdi"), came = false)); assertEquals("dc/Sonic", move(g, at("dc", "dc/Crazy/disc.gdi"), at("dc", "Otra/dc/Sonic/disc.gdi"), came = false)!!.let { "dc/Sonic" })
        // Se ha cambiado el nombre a su carpeta: ha desaparecido uno y ha aparecido otro.
        val r = at("dc", "dc/Sonic Adventure/disc.gdi"); assertEquals(r, move(g, r)); assertNull(move(g, r, at("dc", "dc/Crazy/disc.gdi")))
    }

    @Test fun losDeLaNube() {
        val far = Game("gba", "Un juego", "tg:x/1/2", "Un juego (Spain).zip"); val g = at("gba", "gba/Un juego (Spain).gba"); assertEquals(far, move(g, far))
        // Al revés: apuntado en la nube, y ahora está aquí con el nombre que tenía dentro del .zip.
        val here = Game("gba", "Un juego", at("gba", "gba/dentro.gba").uri, "dentro.gba", name = "Un juego (Spain).zip"); assertEquals(here, follow(mapOf("x" to Ref.of(far)), listOf(here))["x"])
    }
}

class StreamTest {
    @Test fun cuantoFalta() {
        val p = Stream(); assertFalse(p.add(0, 0)); assertFalse(p.add(1000, 1_000_000)); assertEquals(0L, p.speed)
        assertTrue(p.add(2000, 2_000_000)); assertEquals(1_000_000L, p.speed)
        assertTrue(p.add(4000, 6_000_000)); assertEquals(1_300_000L, p.speed)
        // Otro archivo, o un rato con la consola dormida, no cuentan como que va despacio.
        assertFalse(p.add(6000, 0)); assertEquals(1_300_000L, p.speed); assertFalse(p.add(600_000, 1000)); assertEquals(1_300_000L, p.speed)
        p.clear(); assertEquals(0L, p.speed)
    }
    @Test fun rato() = assertEquals(listOf("menos de 1 min", "2 min", "59 min", "1 h", "1 h 1 min", "12 h", "3 días"), listOf(20L, 61, 59 * 60, 3600, 3601, 12 * 3600 + 900, 3 * 86400).map(::span))
}
