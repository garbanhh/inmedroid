package app.cartucho

import org.junit.Assert.*
import org.junit.Test

class CloudTest {
    private fun c(id: String) = CONSOLES.first { it.id == id }
    private var n = 0L
    private fun p(topic: Int, name: String, size: Long = 10) = Post(topic, ++n, size, name)

    @Test fun temas() {
        val want = mapOf("3DS" to "3ds", "ARCADE" to "arcade", "CPS1" to "arcade", "CPS2" to "arcade", "CPS3" to "arcade", "FBNEO" to "arcade", "MAME" to "arcade", "NEOGEO" to "arcade", "DREAMCAST" to "dc", "FC" to "nes", "NES" to "nes",
            "GB" to "gb", "GBA" to "gba", "GBC" to "gbc", "GG" to "gg", "MASTERSYSTEM" to "sms", "MEGADRIVE" to "md", "N64" to "n64", "NDS" to "nds", "NGC" to "gc", "WII" to "gc", "PS" to "ps1", "PS2" to "ps2", "PSP" to "psp", "PSP MINIS" to "psp",
            "SFC" to "snes", "SNES" to "snes", "VIRTUALBOY" to "vb",
            "SUFAMI" to "snes", "SATELLAVIEW" to "snes", "PCENGINE" to "pce", "SGX" to "pce", "NGP" to "ngp", "WSWANC" to "ws", "SEGA32X" to "s32x", "SG1000" to "sg", "ATARILYNX" to "lynx", "ATARI2600" to "a26", "ATARI5200" to "a52", "ATARI7800" to "a78", "NAOMI" to "naomi", "ATOMISWAVE" to "naomi",
            "SATURN" to "sat", "SEGACD" to "mcd", "NEOGEOCD" to "ngcd", "PCENGINECD" to "pcecd", "3DO" to "3do",
            "ATARIJAGUAR" to "jag", "JAGUAR" to "jag", "GAMEANDWATCH" to "gw", "POKEMINI" to "mini", "CHANNELF" to "chf", "ODYSSEY" to "o2", "O2EM" to "o2", "INTELLIVISION" to "intv", "COLECOVISION" to "cv", "VECTREX" to "vec", "SUPERVISION" to "sv", "UZEBOX" to "uze",
            "ZXSPECTRUM" to "zx", "Z80SPECTRUM" to "zx", "SPECTRUM" to "zx", "ZX81" to "zx81", "AMSTRADCPC" to "cpc", "GX4000" to "cpc", "C64" to "c64",
            "MSX" to "msx", "MSX2" to "msx", "AMIGA500" to "amiga", "AMIGACD32" to "amiga", "X68000" to "x68k")
        want.forEach { (t, id) -> assertEquals(t, id, Classifier.topic("$t - Un nombre largo")?.id) }
        assertEquals("snes", Classifier.topic("SNES - Super Nintendo Entertainment System")?.id)
        assertEquals("ps1", Classifier.topic("🎮 PlayStation")?.id)
        "ATARI800,ATARIST,DOS,N-GAGE,SCUMMVM,APPLE2,General".split(',')
            .forEach { assertNull(it, Classifier.topic("$it - Otro nombre")) }
    }

    /** Las BIOS de estas dos van entre los juegos, y no se juegan. */
    @Test fun laBiosNoEsUnJuego() {
        val r = remotes(listOf(p(1, "coleco.zip"), p(1, "zenji.zip"), p(2, "channelf.zip"), p(2, "alieninv.zip")), mapOf(1 to c("cv"), 2 to c("chf")))
        assertEquals(setOf("cv/zenji.zip", "chf/alieninv.zip"), r.map { it.game.console + "/" + it.game.file }.toSet())
    }

    /** En NAOMI, como en Arcade, el .zip es el juego. En las demás nuevas, lo que cuenta es lo de dentro. */
    @Test fun temasDeLasNuevas() {
        assertFalse(packed(c("naomi"), "crzytaxi.zip")); assertTrue(packed(c("pce"), "Juego (Japan).rar"))
        val r = remotes(listOf(p(1, "naomi.zip"), p(1, "awbios.zip"), p(1, "crzytaxi.zip"), p(2, "Juego (Japan).zip")), mapOf(1 to c("naomi"), 2 to c("ws")))
        assertEquals(setOf("naomi/crzytaxi.zip", "ws/Juego (Japan).zip"), r.map { it.game.console + "/" + it.game.file }.toSet())
    }

    @Test fun juegosDeCadaTema() {
        val t = mapOf(1 to c("snes"), 2 to c("ps1"), 3 to c("arcade"))
        val r = remotes(listOf(p(1, "Mi Juego (Europe).zip"), p(1, "leeme.txt"), p(2, "Disco.chd"), p(2, "Otro (USA).7z"), p(2, "pista 01.bin"), p(3, "neogeo.zip"), p(3, "pelea.zip"), p(9, "suelto.gba")), t)
        assertEquals(setOf("snes/Mi Juego", "ps1/Disco", "ps1/Otro", "arcade/pelea"), r.map { it.game.console + "/" + it.game.title }.toSet())
        assertTrue(r.all { it.game.remote })
    }

    @Test fun grupoSinTemas() = assertEquals(listOf("gba"), remotes(listOf(p(0, "suelto.gba"), p(0, "raro.zip"), p(0, "foto.jpg")), emptyMap()).map { it.game.console })

    @Test fun partidos() {
        val t = mapOf(2 to c("ps2"))
        val r = remotes(listOf(p(2, "Grande.iso.002", 5), p(2, "Grande.iso.001", 9), p(2, "Roto.iso.001"), p(2, "Roto.iso.003"), p(2, "Sin principio.iso.002")), t)
        assertEquals(1, r.size); assertEquals("Grande.iso", r[0].game.file); assertEquals(14, r[0].size)
        assertEquals(listOf("Grande.iso.001", "Grande.iso.002"), r[0].posts.map { it.name })
    }

    @Test fun discoEnVariosArchivos() {
        val r = remotes(listOf(p(2, "Uno.cue", 1), p(2, "Uno (Track 1).bin", 50), p(2, "Uno (Track 2).bin", 7), p(2, "Una.bin", 900), p(3, "Uno.bin", 900)), mapOf(2 to c("ps1")))
        assertEquals(58, r.single().size); assertEquals(1, r.single().posts.size)
    }

    @Test fun repetidos() {
        val a = p(1, "Juego.zip", 1); val b = p(1, "juego.zip", 2)
        assertEquals(2, remotes(listOf(a, b), mapOf(1 to c("nes"))).single().size)
        val fb = p(4, "sf.zip", 3); val mame = p(5, "sf.zip", 4)
        assertEquals(3, remotes(listOf(fb, mame), mapOf(4 to c("arcade"), 5 to c("arcade")), setOf(5)).single().size)
    }

    @Test fun juntarConLosDeLaConsola() {
        val here = listOf(Game("snes", "Ya Esta", "content://1", "Ya Esta.sfc"), Game("ps1", "Bajado", "content://2", "disco raro.cue"))
        val r = remotes(listOf(p(1, "Ya Esta.zip"), p(1, "Nuevo.zip"), p(2, "Bajado.7z"), p(2, "Bajado y borrado.7z")), mapOf(1 to c("snes"), 2 to c("ps1")))
        fun uri(f: String) = r.first { it.game.file == f }.game.uri
        val all = blend(here, r, mapOf(uri("Bajado.7z") to "content://2", uri("Bajado y borrado.7z") to "content://3"))
        assertEquals(listOf("Bajado", "Bajado y borrado", "Nuevo", "Ya Esta"), all.map { it.title })
        assertSame(here, blend(here, emptyList(), emptyMap()))
    }

    /** El que por dentro del .zip se llamaba con un código sigue llamándose como en la nube, con su misma carátula. */
    @Test fun conservaElNombre() {
        val r = remotes(listOf(p(2, "Agente Secreto (Europe).7z")), mapOf(2 to c("ps2"))).single().game
        val raw = Game("ps2", "SLUS-20265", "content://9", "SLUS-20265.iso"); val g = raw.named(r.file)
        assertEquals("Agente Secreto", g.title); assertEquals("SLUS-20265.iso", g.file); assertEquals(r.key, g.key)
        assertEquals(coverKey(r.console, r.name), coverKey(g.console, g.name)); assertEquals(Edition.of(r).name, Edition.of(g).name)
        assertSame(g, g.named(r.file)); assertEquals(raw.file, raw.name)
        // Sin saber de dónde salió, por el nombre se ve que ya está en la consola.
        assertEquals(listOf(g), blend(listOf(g), remotes(listOf(p(2, "Agente Secreto (Europe).7z")), mapOf(2 to c("ps2"))), emptyMap()))
    }

    @Test fun comprimidos() {
        assertTrue(packed(c("ps1"), "a.7z")); assertFalse(packed(c("snes"), "a.7z")); assertFalse(packed(c("ps1"), "a.chd"))
        assertEquals(listOf(true, true, false, false, false), listOf("Juego/juego.cue", "Juego/pista 1.bin", "leeme.txt", "foto.jpg", ".oculto.cue").map { wanted(c("ps1"), it) })
    }

    @Test fun clave() {
        val h = "0123456789abcdef0123456789ABCDEF"
        val want = 1234567 to h.lowercase()
        assertEquals(want, readKey("1234567\n$h")); assertEquals(want, readKey("api_id = 1234567\r\napi_hash: $h\r\n")); assertEquals(want, readKey("$h 1234567"))
        assertEquals(want, readKey("Test configuration: 149.154.167.40:443 DC 2\nApp api_id:\n1234567\nApp api_hash:\n$h\nShort name: inmedroid 99999"))
        assertNull(readKey("1234567")); assertNull(readKey("")); assertNull(readKey(h))
    }

    @Test fun soloLectura() {
        val bad = Regex("send|edit|create|set(?!Log|Tdlib)|add|remove|toggle|pin|leave|join|forward|import|upload|report|ban|invite|view|open", RegexOption.IGNORE_CASE)
        assertEquals(emptyList<String>(), ALLOWED.filter { bad.containsMatchIn(it) })
        assertEquals(listOf("deleteFile"), ALLOWED.filter { it.startsWith("delete") })
    }

    @Test fun rarEnteroYPorPartes() {
        val c = CONSOLES.first { it.id == "3ds" }; val a = CONSOLES.first { it.id == "arcade" }
        val l = listOf(Post(1, 1, 10, "Uno (Europe).rar"), Post(1, 2, 20, "Dos.part2.rar"), Post(1, 3, 30, "Dos.part1.rar"), Post(1, 4, 5, "Falta.part2.rar"), Post(2, 5, 5, "sf2.rar"), Post(1, 6, 5, "Tres.cia"))
        val t = mapOf(1 to c, 2 to a); val r = remotes(l, t)
        assertEquals(listOf("Dos", "Uno"), r.map { it.game.title }.sorted())
        r.first { it.game.title == "Dos" }.let { assertEquals(listOf(3L, 2L), it.posts.map { p -> p.id }); assertEquals(50L, it.size); assertEquals("Dos.rar", it.game.file) }
        assertEquals("2 en .rar, 1 en .cia", strangers(l, t, r))
    }

    @Test fun juegoDe3dsCifrado() {
        fun part(flag: Int, at: Int = 0) = ByteArray(at + 0x200).also { "NCCH".toByteArray().copyInto(it, at + 0x100); it[at + 0x18F] = flag.toByte() }
        fun card(flag: Int) = part(flag, 0x4000).also { "NCSD".toByteArray().copyInto(it, 0x100); it[0x120] = 0x20 }
        assertTrue(sealed(card(0))); assertTrue(sealed(card(1))); assertFalse(sealed(card(4)))
        assertTrue(sealed(part(0))); assertFalse(sealed(part(4)))
        assertFalse(sealed(ByteArray(0))); assertFalse(sealed(ByteArray(HEAD))); assertFalse(sealed(card(0).copyOf(0x110)))
    }

    @Test fun laListaPreparadaVuelveIgual() {
        val t = mapOf(1 to c("snes"), 2 to c("ps1"), 3 to c("ps2"))
        val r = remotes(listOf(p(1, "Mi_Juego_Europe_!.zip", 5), p(2, "Disco (USA).cue", 1), p(2, "Disco (USA).bin", 700), p(3, "Grande (Spain).iso.001", 20), p(3, "Grande (Spain).iso.002", 7), p(3, "Otro.part1.rar", 3), p(3, "Otro.part2.rar", 4), p(0, "acción.gba", 9)), t)
        assertEquals(5, r.size)
        for (a in r) { val b = unline(line(a)); assertEquals(a.game, b.game); assertEquals(a.size, b.size); assertEquals(a.posts.map { listOf(it.topic, it.id, it.size, it.name) }, b.posts.map { listOf(it.topic, it.id, it.size, it.name) }) }
    }
    @Test fun gruposQueSalen() {
        assertEquals(true, standing("chatMemberStatusCreator", false, true, true))
        assertEquals(true, standing("chatMemberStatusAdministrator", false, false, false))
        assertEquals(false, standing("chatMemberStatusMember", false, false, false))
        assertEquals(false, standing("chatMemberStatusRestricted", true, false, false))
        assertNull(standing("chatMemberStatusRestricted", false, false, false))
        assertNull(standing("chatMemberStatusMember", false, true, false))
        assertNull(standing("chatMemberStatusMember", false, false, true))
        assertNull(standing("chatMemberStatusLeft", false, false, false))
        assertNull(standing("chatMemberStatusBanned", false, false, false))
    }

    @Test fun zipDentroDeOtro() = kotlinx.coroutines.runBlocking {
        fun zip(vararg l: String) = java.io.ByteArrayOutputStream().also { o -> java.util.zip.ZipOutputStream(o).use { z -> l.forEach { z.putNextEntry(java.util.zip.ZipEntry(it)); if (!it.endsWith("/")) z.write(it.toByteArray()); z.closeEntry() } } }.toByteArray()
        suspend fun pass(id: String, peek: Boolean, vararg l: String) = ArrayList<Pair<String, String>>().also { r -> nested(c(id), zip(*l).inputStream(), peek) { n, i -> r += n to i().use { it.readBytes().decodeToString() } } }
        assertEquals(listOf("leeme.txt" to "leeme.txt", "Juego/Juego (EU).iso" to "Juego/Juego (EU).iso"), pass("gc", true, "Juego/", "leeme.txt", "Juego/Juego (EU).iso", "otro.txt"))
        assertEquals(4, pass("ps1", false, "a.bin", "b.bin", "a.cue", "nota.txt").size)
        // Las pistas de antes también cuentan: por ellas se sabe que hace falta una carpeta.
        assertEquals(listOf("a.bin", "b.bin", "a.cue"), pass("ps1", true, "a.bin", "b.bin", "a.cue", "nota.txt").map { it.first })
    }

    /** Un .zip con la ficha de archivos grandes al final, aunque no le haga falta: así los hace el programa con que se subieron, y el abridor de Android los da por rotos. */
    @Test fun zipConFichaDeGrande() = kotlinx.coroutines.runBlocking {
        val f = java.io.File.createTempFile("grande", ".zip"); val o = java.util.zip.CRC32().let { crc ->
            val name = "Juego (EU).iso".toByteArray(); val data = "contenido del disco".toByteArray(); crc.update(data)
            val b = java.nio.ByteBuffer.allocate(1000).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            fun head() { b.putShort(20).putShort(0).putShort(0).putInt(0).putInt(crc.value.toInt()).putInt(data.size).putInt(data.size).putShort(name.size.toShort()).putShort(0) }
            b.putInt(0x04034b50); head(); b.put(name).put(data); val cen = b.position()
            b.putInt(0x02014b50).putShort(45); head(); b.putShort(0).putShort(0).putShort(0).putInt(0).putInt(0).put(name); val end = b.position()
            b.putInt(0x06064b50).putLong(44).putShort(45).putShort(45).putInt(0).putInt(0).putLong(1).putLong(1).putLong((end - cen).toLong()).putLong(cen.toLong())
            b.putInt(0x07064b50).putInt(0).putLong(end.toLong()).putInt(1)
            b.putInt(0x06054b50).putShort(0).putShort(0).putShort(1).putShort(1).putInt(end - cen).putInt(cen).putShort(0)
            b.array().copyOf(b.position())
        }
        f.writeBytes(o); val r = ArrayList<Pair<String, String>>()
        unpacked(listOf(f), "zip") { n, i -> r += n to i().use { it.readBytes().decodeToString() } }; f.delete()
        assertEquals(listOf("Juego (EU).iso" to "contenido del disco"), r)
    }

    @Test fun sinSitio() {
        assertTrue(full(java.io.IOException("copiar", java.io.IOException("write failed: ENOSPC (No space left on device)")))); assertFalse(full(java.io.IOException("otra cosa")))
    }

    @Test fun partesConLaMarcaDeLaPagina() = try {
        Marks.known = setOf("pagina")
        val t = mapOf(1 to c("gc"))
        val r = remotes(listOf(p(1, "Mi_Juego_EU_zip_Pagina_es_part2.rar", 3), p(1, "Mi_Juego_EU_zip_Pagina_es_part1.rar", 4), p(1, "Otro (EU)_zip.part1 - Pagina.es.rar", 5), p(1, "Otro (EU)_zip.part2 - Pagina.es.rar", 6), p(1, "Falta (EU)_zip.part2 - Pagina.es.rar", 6)), t)
        assertEquals(listOf("Mi Juego" to 7L, "Otro" to 11L), r.map { it.game.title to it.size }.sortedBy { it.first })
        assertEquals(listOf(4L, 3L), r.first { it.game.title == "Mi Juego" }.posts.map { it.size })
    } finally { Marks.known = emptySet() }
}
