package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

/** Lo que se hizo para que la app vaya igual de bien con 41.000 juegos tiene que dar lo mismo que recorrerlos uno a uno. */
class IndexTest {
    private val words = listOf("Mario", "Super", "Zelda", "Ángel", "Ñu", "3D", "Out", "Run", "Final", "Fantasy", "Pokémon", "Sonic", "of", "the", "X")
    private fun many(n: Int, r: Random = Random(7)) = List(n) { i ->
        val t = List(1 + r.nextInt(3)) { words.random(r) }.joinToString(" ") + if (r.nextInt(4) == 0) " ${r.nextInt(9)}" else ""
        Game(listOf("nes", "snes", "psp").random(r), t, (if (r.nextInt(5) == 0) "content://" else "tg:") + i, "$t.zip")
    }.sortedWith(Library.ORDER)
    private fun index(l: List<Game>) = Index(l.filter { !it.remote }, l)

    @Test fun elPuestoEsElMismoQueRecorriendoLaLista() {
        val l = many(3000); for (g in l) assertSame(g, l[l.place(g)])
        assertEquals(-1, l.place(null)); assertEquals(-1, l.place(l[5].copy(uri = "otra"))); assertEquals(-1, emptyList<Game>().place(l[0]))
    }

    @Test fun repartoPorConsolas() {
        val l = many(3000); val x = index(l); assertTrue(x.cloudy); assertFalse(Index(l.filter { !it.remote }).cloudy)
        for (c in listOf("nes", "snes", "psp")) for (s in 0..2) assertEquals(l.filter { it.console == c && (s == 0 || it.remote == (s == 2)) }, x.of(c, s))
        assertEquals(emptyList<Game>(), x.of("gba", 0)); assertSame(l[9], x[l[9].uri]); assertNull(x["nada"])
    }

    @Test fun buscar() {
        val l = many(3000); val x = index(l)
        for (q in listOf("M", "SUPER", "ZELDA 3", "ANGEL", "THE", "Z", "NOHAY", "X")) {
            val slow = l.filter { q in it.key }.sortedBy { !it.key.startsWith(q) }.take(30); assertEquals(q, slow, x.search(q, 30))
            assertEquals(q, l.filter { q in it.key && !it.remote }.sortedBy { !it.key.startsWith(q) }.take(30), x.search(q, 30) { !it.remote })
        }
        assertEquals(emptyList<Game>(), x.search("", 30))
        // Con miles que lo llevan por el medio, el que empieza así sale igual.
        val big = (List(2000) { Game("nes", "Gran Zorro $it", "tg:$it", "") } + Game("nes", "Zorro", "tg:z", "")).sortedWith(Library.ORDER)
        assertEquals("Zorro", index(big).search("ZORRO", 30)[0].title)
    }

    @Test fun filas() {
        val l = many(103); val head = listOf(listOf("t:HOME", "search"), listOf("f:all")); val tail = listOf(listOf("play", "fav"))
        for (n in listOf(1, 4, 5)) {
            val slow = head + l.map(::gid).chunked(n) + tail; val r = Rows(head, l, n, tail); assertEquals(slow, r.toList()); assertEquals(slow.size, r.size)
            for (g in l) assertEquals(slow.indexOfFirst { gid(g) in it }, r.find(gid(g), g))
            for (id in listOf("search", "f:all", "fav", "nada")) assertEquals(slow.indexOfFirst { id in it }, r.find(id, null))
            assertEquals(-1, r.find("g:x", l[0].copy(uri = "x")))
        }
        assertEquals(head, Rows(head, emptyList(), 4).toList())
        assertEquals("g:" + l[0].uri, startAt(Rows(head, l, 4), null, "t:FAVS")); assertEquals("t:HOME", startAt(Rows(head, emptyList(), 4), "g:x", "t:HOME"))
    }

    @Test fun letrasSinPrepararLaLista() {
        val l = many(500); val names = l.map { it.key }
        for (i in l.indices step 7) for (d in listOf(1, -1)) assertEquals(jumpLetter(names, i, d), jumpLetter(l.view { it.key }, i, d))
    }

    /** El que se escribió a mano, contra la expresión regular que sustituye. */
    @Test fun quitarParentesis() {
        val old = Regex("""\s*[(\[][^)\]]*[)\]]"""); val r = Random(3)
        val l = listOf("Sonic (Europe) [!]", "(Demo)", "a (b", "a (b [c) d] e", "a) b (c)", " (x) ", "a  (b)(c) d", "[a](b", "", "sin nada", "a\t(b)") + List(5000) { String(CharArray(r.nextInt(14)) { "ab ()[]".random(r) }) }
        for (s in l) assertEquals("«$s»", s.replace(old, ""), unbracket(s))
    }

    @Test fun mezclaConLaNube() {
        val r = Random(5); val cloud = many(2000).mapIndexed { i, g -> Remote(g.copy(uri = "tg:$i"), 1, emptyList()) }
        val local = cloud.filter { r.nextInt(6) == 0 }.map { it.game.copy(uri = "content://" + it.game.uri, file = it.game.title.uppercase() + ".7Z") }.distinctBy { it.console + it.file } + Game("nes", "Solo aquí", "content://a", "Solo aquí.nes")
        val got = mapOf(cloud[3].game.uri to "content://a", cloud[4].game.uri to "content://borrado")
        fun stem(g: Game) = g.console + "/" + g.file.substringBeforeLast('.').lowercase()
        val names = local.map(::stem).toSet(); val uris = local.map { it.uri }.toSet()
        val slow = (local + cloud.map { it.game }.filter { stem(it) !in names && got[it.uri] !in uris }).sortedWith(compareBy({ it.key }, { it.uri }))
        assertEquals(slow, blend(local, cloud.shuffled(r), got)); assertTrue(slow.size > 1000)
    }

    @Test fun cuantoSeEncogenLasCaratulas() {
        // Se guardan con 600 de lado: encogidas siguen llenando la casilla.
        for (px in 40..340) assertTrue("$px", 600 / cutFor(px) >= px * .88)
        assertEquals(1, cutFor(400))
    }

    @Test fun trozosYPartes() {
        val psp = CONSOLES.first { it.id == "psp" }; fun p(i: Long, n: String) = Post(1, i, 10, n)
        val r = remotes(listOf(p(1, "Uno.iso.001"), p(2, "Uno.iso.002"), p(3, "Dos.PART1.RAR"), p(4, "Dos.part2.rar"), p(5, "Tres.iso"), p(6, "Cuatro.rar"), p(7, ".001"), p(8, "x.0a1")), mapOf(1 to psp))
        assertEquals(mapOf("Uno.iso" to 2, "Dos.rar" to 2, "Tres.iso" to 1, "Cuatro.rar" to 1), r.associate { it.game.file to it.posts.size })
    }
}
