package app.cartucho

import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.io.IOException

/** Lo que no se puede perder: las partidas, de qué juego es cada una y lo que Android copia. */
class SavesTest {
    private val dir = File.createTempFile("partidas", "").also { it.delete(); it.mkdirs() }
    @After fun clean() { dir.deleteRecursively() }

    private fun fails(f: () -> Unit) = try { f(); false } catch (e: IOException) { true }

    @Test fun siNoSePuedeGuardarSeDice() {
        // En lugar del archivo hay una carpeta con algo: se escribe la nueva, pero no se puede poner en su sitio.
        val f = File(dir, "juego.1"); File(f, "algo").run { parentFile!!.mkdirs(); writeText("x") }
        assertTrue(fails { writeState(f, ByteArray(100)) }); assertEquals(listOf("juego.1"), dir.list()!!.toList()); assertTrue(File(f, "algo").exists())
        // Y donde no se puede ni escribir.
        assertTrue(fails { writeState(File(dir, "no hay/juego.1"), ByteArray(100)) })
    }

    @Test fun laAnteriorSigueHastaTenerLaNueva() {
        val f = File(dir, "juego.auto"); writeState(f, ByteArray(100) { 1 }); val busy = File(f.path + ".tmp").also { it.mkdirs() }; File(busy, "x").writeText("x")
        assertTrue(fails { writeState(f, ByteArray(100) { 2 }) }); assertArrayEquals(ByteArray(100) { 1 }, readState(f))
    }

    /** La memoria de un cartucho de DS puede llegar a 8 MB: se guarda comprimida y hay que leerla igual. */
    @Test fun memoriaGrande() { val b = ByteArray(8 shl 20) { (it / 1000).toByte() }; val f = File(dir, "juego.srm"); writeState(f, b); assertTrue(f.length() < b.size / 10); assertArrayEquals(b, readState(f)) }

    @Test fun marca() {
        val f = File(dir, "partida.txt"); assertEquals("", Mark.read(f).how)
        assertTrue(Mark("guardando", "gb/Un juego largo.gb", "content://x/1", 1234567).write(f)); assertTrue(Mark("bien", "gb/a.gb", "content://x", 9).write(f))
        Mark.read(f).run { assertEquals(listOf("bien", "gb/a.gb", "content://x", 9L), listOf(how, id, uri, began)) }
        // La de la 0.20 solo tenía dos líneas.
        f.writeText("jugando\ngb/a.gb"); Mark.read(f).run { assertEquals(listOf("jugando", "gb/a.gb", "", 0L), listOf(how, id, uri, began)) }
    }

    private fun g(console: String, path: String) = path.substringAfterLast('/').let { Game(console, it, "content://a/tree/primary%3AJuegos/document/" + java.net.URLEncoder.encode("primary:Juegos/$path", "UTF-8").replace("+", "%20"), it) }

    @Test fun juegosQueSeLlamanIgual() {
        val a = g("dc", "Dreamcast/Carrera/disc.gdi"); val b = g("dc", "Dreamcast/Pelea + Extra/disc.gdi"); val c = g("ps1", "PSX/Carrera/disc.cue"); val all = listOf(a, b, c)
        val no = { _: Game, _: Game -> false }; val yes = { _: Game, _: Game -> true }
        // Mientras no se juegue a otro, cada uno lleva el nombre de su archivo: las partidas de siempre siguen valiendo.
        assertEquals("disc.gdi", saveKey(a, all, emptyMap(), { 0 }, no))
        // A Carrera ya se ha jugado: Pelea se guarda aparte, y para siempre.
        val last = { x: Game -> if (x == a) 5L else 0L }; val k = saveKey(b, all, emptyMap(), last, no)
        assertEquals("disc [Pelea + Extra].gdi", k); val apart = mapOf(b.uri to k)
        assertEquals(k, saveKey(b, listOf(b), apart, { 9 }, no))
        assertEquals("disc.gdi", saveKey(a, all, apart, { if (it == b) 9 else 5 }, no))
        // En otra consola no estorba, y una copia del mismo juego comparte la partida.
        assertEquals("disc.cue", saveKey(c, all, emptyMap(), last, no)); assertEquals("disc.gdi", saveKey(b, all, emptyMap(), last, yes))
        // El mismo juego sin comprimir, en la misma carpeta, también.
        val z = g("snes", "SNES/Juego.zip"); val s = g("snes", "SNES/Juego.sfc"); assertEquals("Juego.sfc", saveKey(s, listOf(z, s), emptyMap(), { if (it == z) 5 else 0 }, no))
        // Dos carpetas que se llaman igual no acaban con el mismo nombre.
        val d = g("dc", "Otra/Pelea + Extra/disc.gdi"); assertEquals("disc [Pelea + Extra 2].gdi", saveKey(d, all + d, apart, last, no))
    }

    @Test fun discosDeUnaLista() {
        val l = "primary:Juegos/PSX/Juego.m3u"
        assertEquals(listOf("primary:juegos/psx/disco 1.chd"), pathsOf(l, "Disco 1.chd"))
        assertEquals(listOf("primary:juegos/psx-data/disco 1.chd", "primary:juegos/psx/disco 1.chd"), pathsOf(l, "../psx-data/Disco 1.chd"))
        assertEquals(listOf("primary:juegos/psx/juego/disco 1.chd", "primary:juegos/psx/disco 1.chd"), pathsOf(l, ".\\Juego\\Disco 1.chd"))
        // Uno que se llama igual en otra carpeta no es de esta lista.
        assertFalse("primary:juegos/psx/otro/disco 1.chd" in pathsOf(l, "Disco 1.chd"))
    }

    @Test fun cadaGrupoLosSuyos() {
        val p = listOf(Post(1, 1048576, 10, "Juego.gba")); val t = mapOf(1 to CONSOLES.first { it.id == "gba" }); val one = -1001234567890L; val two = -1009876543210L
        val a = remotes(p, t, group = one).single(); val b = remotes(p, t, group = two).single()
        assertNotEquals(a.game.uri, b.game.uri); assertTrue(a.game.remote)
        assertEquals(a.game.uri, unline(line(a), one).game.uri); assertEquals(a.game.uri, modern("tg:1/1048576", one))
        assertNull(modern(a.game.uri, two)); assertNull(modern("content://1/2", one)); assertNull(modern("tg:1/1048576", 0))
        // Uno descargado de otro grupo no tapa al que tiene aquí el mismo número.
        val here = listOf(Game("gba", "Otro", "content://1", "Otro.gba")); assertEquals(listOf("Juego", "Otro"), blend(here, listOf(b), mapOf(a.game.uri to "content://1")).map { it.title })
    }

    @Test fun loQueCopiaAndroid() {
        fun put(p: String, n: Int) = File(dir, p).run { parentFile!!.mkdirs(); writeBytes(ByteArray(n)) }
        put("files/cores/a.so", 9000); put("files/system/bios.bin", 900); put("files/saves/ps2/Grande.auto", 5000); put("files/saves/gb/Chico.auto", 50); put("files/saves/gb/Chico.1", 40); put("files/saves/gb/Chico.1.png", 60)
        put("files/saves/gb/Chico.srm", 80); put("files/ajustes/gb.txt", 10); put("shared_prefs/cartucho.xml", 100); put("files/saves/gb/Roto.1.tmp", 5)
        fun names(room: Long) = kept(File(dir, "files"), File(dir, "shared_prefs"), room).map { it.name }
        assertEquals(listOf("cartucho.xml", "gb.txt", "Chico.srm", "Chico.1", "Chico.auto", "Chico.1.png", "Grande.auto"), names(Long.MAX_VALUE))
        assertEquals(listOf("cartucho.xml", "gb.txt", "Chico.srm", "Chico.1", "Chico.auto", "Chico.1.png"), names(1000))
        assertEquals(listOf("cartucho.xml", "gb.txt", "Chico.srm"), names(200))
    }

    /** El mismo emulador con otra fecha no es una versión nueva: la anterior se perdería por nada. */
    @Test fun emuladorIgual() {
        assertTrue(sameCore("2026-12-22 42adadc8", "2026-12-23 42adadc8")); assertFalse(sameCore("2026-12-22 42adadc8", "2026-12-22 00000000")); assertFalse(sameCore(null, null)); assertFalse(sameCore("2026-12-22 42adadc8", null))
    }

    /** Un ajuste que no se ha podido guardar lo dice, y se guarda en cuanto se puede. */
    @Test fun ajustesSinSitio() {
        val d = File(dir, "ajustes"); val o = Opt("app_audio", Tab.SOUND, "", "", listOf("a" to "A", "b" to "B"), "a")
        File(d, "gb").run { parentFile!!.mkdirs(); writeText("aquí tendría que ir una carpeta") }
        val c = Choices(d, "gb", "gambatte", "Juego.gb"); c.set(o, "b"); assertTrue(c.lost); assertEquals("b", c.value(o)); assertFalse(c.write())
        File(d, "gb").delete(); assertTrue(c.write()); assertFalse(c.lost); assertEquals("b", Choices(d, "gb", "gambatte", "Juego.gb").value(o))
    }

    @Test fun cuadernoSinSitio() {
        val f = File(dir, "no/pruebas.txt"); File(dir, "no").writeText("x"); val b = Notebook(f); b.start("gb/a", "x", emptyMap()); assertTrue(b.broken)
        File(dir, "no").delete(); b.trying(Try(mapOf("a" to "b"), true)); assertFalse(b.broken); assertEquals("gb/a", Notebook(f).game)
    }
}
