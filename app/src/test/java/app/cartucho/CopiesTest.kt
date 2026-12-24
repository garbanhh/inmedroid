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
    private fun back(z: ByteArray, to: File, strange: Boolean = false, keep: Set<String> = emptySet()) { val h = verify(z.inputStream()); Restore(to).run { prepare(z.inputStream(), compare(h, to).put.filter { groupOf(it.path) !in keep }.map { it.path }.toSet(), !strange); finish(); clear() } }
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

    /** Al abrir un juego manda la partida automática: poner una vieja junto a una memoria más nueva también es volver atrás. */
    @Test fun loMasNuevoPuedeEstarEnOtroArchivo() {
        a.put("saves/gb/Rio.gb.auto", "vieja", 1_000_000); a.put("saves/gb/Mar.gb.auto", "de la copia", 9_000_000); a.put("saves/gb/Mar.gb.srm", "igual", 8_000_000); val h = headOf(copy(a).inputStream())
        b.put("saves/gb/Rio.gb.srm", "después", 5_000_000); assertEquals(setOf("saves/gb/Rio.gb"), compare(h, b).newer)
        // La memoria de la consola es más vieja que la copia, o es la misma: no hay nada que preguntar.
        b.put("saves/gb/Rio.gb.srm", "antes", 900_000); b.put("saves/gb/Mar.gb.srm", "igual", 8_000_000); assertEquals(emptySet<String>(), compare(h, b).newer)
        // Una partida que solo está aquí, de otro juego, no cuenta.
        b.put("saves/gb/Rio 2.gb.srm", "otro", 99_000_000); assertEquals(emptySet<String>(), compare(h, b).newer)
        // Los que guardan en una tarjeta que comparten todos: se sabe por cuándo se jugó.
        assertEquals(setOf("saves/gb/Rio.gb"), compare(h, b, mapOf("saves/gb/Rio.gb" to 5_000_000L, "saves/gb/Mar.gb" to 9_030_000L, "saves/gb/Nada.gb" to 5_000_000L)).newer)
        // Si ya está todo como en la copia, da igual que se haya jugado después.
        val same = headOf(copy(b).inputStream()); assertEquals(emptySet<String>(), compare(same, b, mapOf("saves/gb/Rio.gb" to 99_000_000L)).newer)
    }

    // ---- Todo o nada ----

    private fun File.all() = walk().filter { it.isFile }.associate { it.relativeTo(this).invariantSeparatorsPath to it.readText() }
    /** Dos partidas que cambian, una que solo está en la copia, unos ajustes y algo que no se toca. */
    private fun scene(): ByteArray {
        a.put("saves/gb/a.gb.auto", "nueva a".repeat(20_000)); a.put("saves/gb/b.gb.srm", "nueva b"); a.put("saves/gb/c.gb.auto", "nueva c"); a.put("ajustes/gb.txt", "nuevos"); a.put("saves/gb/z.gb.auto", kotlin.random.Random(24).nextBytes(200_000).toString(Charsets.ISO_8859_1))
        b.put("saves/gb/a.gb.auto", "vieja a"); b.put("saves/gb/b.gb.srm", "vieja b"); b.put("ajustes/gb.txt", "viejos"); b.put("saves/gb/otro.gb.auto", "solo aquí"); return copy(a, listOf("opcion\ttheme\t1"))
    }
    private fun everything(z: ByteArray) = headOf(z.inputStream()).items.map { it.path }.toSet()

    @Test fun siSeCortaAlLeerNoCambiaNada() {
        val z = scene(); val was = b.all()
        for (n in listOf(z.size / 2, z.size / 4)) { assertTrue(refuses { Restore(b).prepare(z.copyOf(n).inputStream(), everything(z), true) }); assertEquals(was, b.all()) }
        // La tarjeta deja de responder a la mitad.
        val bad = object : java.io.InputStream() { val i = z.inputStream(); var n = 0; override fun read(): Int = if (n++ > z.size / 2) throw java.io.IOException("tarjeta") else i.read() }
        assertTrue(runCatching { Restore(b).prepare(bad, everything(z), true) }.exceptionOrNull() is java.io.IOException); assertEquals(was, b.all()); assertNull(Restore(b).finish())
        // Se apagó mientras se preparaba: al volver se tira lo que hubiera.
        b.put("recuperando/nuevo/saves/gb/a.gb.auto", "a medias"); assertNull(Restore(b).finish()); assertEquals(was, b.all())
    }

    @Test fun siSeApagaAlPonerloSeAcabaAlVolver() {
        val z = scene(); val r = Restore(b); r.prepare(z.inputStream(), everything(z), true, setOf("saves/gb/mia.gb")); assertEquals("vieja a", File(b, "saves/gb/a.gb.auto").readText())
        // Una ya estaba puesta y de otra solo se había quitado la vieja.
        fun go(from: String, to: String) { File(b, to).parentFile!!.mkdirs(); assertTrue(File(b, from).renameTo(File(b, to))) }
        go("saves/gb/a.gb.auto", "recuperando/antes/saves/gb/a.gb.auto"); go("recuperando/nuevo/saves/gb/a.gb.auto", "saves/gb/a.gb.auto"); go("saves/gb/b.gb.srm", "recuperando/antes/saves/gb/b.gb.srm")
        val job = Restore(b).finish()!!; assertTrue(job.same); assertEquals(setOf("saves/gb/mia.gb"), job.mine); assertEquals(1, Diary.read(job.head.diary).options["theme"]); assertEquals(everything(z), job.put.toSet())
        // Hasta que no se apuntan también los favoritos y los ajustes, sigue pendiente. Repetirlo no cambia nada.
        assertNotNull(Restore(b).finish()); Restore(b).clear(); assertNull(Restore(b).finish())
        assertEquals(a.all() + ("saves/gb/otro.gb.auto" to "solo aquí"), b.all()); assertEquals(1_000_000_000_000, File(b, "saves/gb/b.gb.srm").lastModified())
    }

    @Test fun siAlgoNoSePuedePonerVuelveTodo() {
        // Donde tendría que ir la carpeta de una, que es la última que se pone, hay un archivo.
        a.put("system/dc/vmu_save_A1.bin", "memoria"); val z = scene(); b.put("system/dc", "estorba"); val was = b.all(); val r = Restore(b); r.prepare(z.inputStream(), everything(z), false)
        assertTrue(runCatching { r.finish() }.exceptionOrNull() is java.io.IOException); assertEquals(was, b.all()); assertNull(Restore(b).finish())
    }

    /** Que un archivo acabe como los de la app no quiere decir que sea suyo. */
    @Test fun soloSeLimpiaLoQueCreoLaApp() {
        val f = File(dir, "a-medias.txt"); val d = Drafts(f); d.add("primary:Juegos/gba/Mío.gba$COMING"); d.add("primary:Juegos/gba/Otro.gba$COMING"); d.done("primary:Juegos/gba/Otro.gba$COMING")
        val e = Drafts(f); assertTrue("primary:Juegos/gba/Mío.gba$COMING" in e); assertFalse("primary:Juegos/gba/Otro.gba$COMING" in e); assertFalse("primary:Juegos/gba/Del usuario.gba$COMING" in e)
        e.done("primary:Juegos/gba/Mío.gba$COMING"); assertFalse("primary:Juegos/gba/Mío.gba$COMING" in Drafts(f)); assertFalse("x" in Drafts(File(dir, "no está")))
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
        val d = Diary(mapOf("theme" to 1), listOf(r, n), mapOf(r to Played(7, 99, 4321)), listOf(n), mapOf(r to "Un juego [gba].gba"), mapOf(20000L to 3), setOf("a:x/y"), linkedMapOf("Pendientes" to listOf(r), "Vacía" to emptyList()), mapOf("alt_arcade_x.zip" to true, "disc_ps1/Otro.chd.auto" to 1, "tuned_a" to "{x=1}"))
        a.put("saves/gb/a.gb.auto", "x"); val e = Diary.read(headOf(copy(a, d.lines()).inputStream()).diary + "cosa nueva\t1")
        assertEquals(d.options, e.options); assertEquals(d.favs, e.favs); assertEquals(7, e.played.getValue(r).times); assertEquals(99, e.played.getValue(r).last); assertEquals(4321, e.played.getValue(r).ms); assertEquals(d.picks, e.picks); assertEquals(d.apart, e.apart); assertEquals(d.days, e.days); assertEquals(d.hidden, e.hidden); assertEquals(d.lists, e.lists); assertEquals(d.games, e.games)
        assertEquals(r, Ref.of(r.uri)); assertEquals(n, Ref.of(n.uri))
    }

    @Test fun cuando() {
        val z = java.time.ZoneId.of("Europe/Madrid"); fun t(s: String) = java.time.LocalDateTime.parse(s).atZone(z).toInstant().toEpochMilli()
        val now = t("2026-12-24T16:00")
        assertEquals("Hoy a las 15:39", Rescue.whenWas(t("2026-12-24T15:39"), now, z)); assertEquals("Ayer a la 1:05", Rescue.whenWas(t("2026-12-23T01:05"), now, z)); assertEquals("2 de octubre a las 9:00", Rescue.whenWas(t("2026-10-02T09:00"), now, z)); assertEquals("2 de octubre de 2025 a las 9:00", Rescue.whenWas(t("2025-10-02T09:00"), now, z))
    }

    @Test fun fechaPorElNombre() {
        val t = Rescue.dateOf("Inmedroid 2026-12-24 18.07.21.zip")!!; assertEquals("24 de diciembre a las 18:07", Rescue.whenWas(t, t + 3 * 86_400_000L)); assertNull(Rescue.dateOf("Inmedroid.zip")); assertNull(Rescue.dateOf("juego 2026-12-24 18.07.21.zip"))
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

    @Test fun entreVariosElQueAcabaDeAparecer() {
        val g = at("gba", "gba/Origen/Rio.gba"); val other = at("gba", "gba/A/Rio.gba"); val to = at("gba", "gba/Z/Rio.gba"); fun go(vararg came: Game) = follow(mapOf(g.uri to Ref.of(g)), listOf(other, to), came.map { it.uri }.toSet())[g.uri]
        assertEquals(to, go(to)); assertEquals(other, go(other)); assertNotNull(go())
        // Aunque la copia que ya estaba tenga la carpeta más parecida.
        val near = at("gba", "Copias/gba/Origen/Rio.gba"); assertEquals(to, follow(mapOf(g.uri to Ref.of(g)), listOf(near, to), setOf(to.uri))[g.uri])
        // Dos que se mueven a la vez: cada uno, a su carpeta.
        val x = at("gba", "gba/Uno/Rio.gba"); val y = at("gba", "gba/Dos/Rio.gba"); val x2 = at("gba", "Todo/gba/Uno/Rio.gba"); val y2 = at("gba", "Todo/gba/Dos/Rio.gba")
        assertEquals(mapOf(x.uri to x2, y.uri to y2), follow(mapOf(x.uri to Ref.of(x), y.uri to Ref.of(y)), listOf(y2, x2), setOf(x2.uri, y2.uri)))
        // Con los «disc.gdi», otro juego recién copiado no se lleva lo de este.
        val d = at("dc", "dc/Sonic/disc.gdi"); val same = at("dc", "Otra/dc/Sonic/disc.gdi"); val crazy = at("dc", "dc/Crazy/disc.gdi"); assertEquals(same, follow(mapOf(d.uri to Ref.of(d)), listOf(same, crazy), setOf(crazy.uri))[d.uri])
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
