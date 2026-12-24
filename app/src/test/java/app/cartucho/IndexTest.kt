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
    /** El que representa a cada juego, buscado uno a uno: primero los de la consola y luego el que más interesa. */
    private fun heads(l: List<Game>) = l.groupBy { it.console to bondOf(it.key) }.values.map { f -> f.minWith(compareBy<Game>({ it.remote }, { it.rank }).then(Library.ORDER)) }.sortedWith(Library.ORDER)

    @Test fun elPuestoEsElMismoQueRecorriendoLaLista() {
        val l = many(3000); for (g in l) assertSame(g, l[l.place(g)])
        assertEquals(-1, l.place(null)); assertEquals(-1, l.place(l[5].copy(uri = "otra"))); assertEquals(-1, emptyList<Game>().place(l[0]))
    }

    @Test fun repartoPorConsolas() {
        val l = many(3000); val x = index(l); assertTrue(x.cloudy); assertFalse(Index(l.filter { !it.remote }).cloudy)
        val h = heads(l); assertTrue(h.size in 100 until l.size); assertEquals(h.filter { !it.remote }, x.own)
        for (c in listOf("nes", "snes", "psp")) for (s in 0..2) assertEquals(h.filter { it.console == c && (s == 0 || it.remote == (s == 2)) }, x.of(c, s))
        assertEquals(emptyList<Game>(), x.of("gba", 0)); assertSame(l[9], x[l[9].uri]); assertNull(x["nada"])
    }

    @Test fun buscar() {
        val l = many(3000); val x = index(l)
        for (q in listOf("M", "SUPER", "ZELDA 3", "ANGEL", "THE", "Z", "NOHAY", "X")) {
            val s = Sought(q); assertTrue(q, l.all { q !in it.key || s.rank(it.key) >= 0 })
            val slow = l.filter { s.rank(it.key) >= 0 }.sortedWith(compareBy({ s.rank(it.key) }, { if (s.rank(it.key) % 2 == 1) it.key.length else 0 }, { if (s.rank(it.key) == 0 && !s.exact(it.key)) 1 else 0 }, { if (s.rank(it.key) == 0) unarticled(it.key) else "" })).map(x::head).distinct(); assertEquals(q, slow.take(30), x.search(q, 30))
            // Los que ahora no se ven en las listas van detrás, pero están.
            assertEquals(q, (slow.filter { !it.remote } + slow.filter { it.remote }).take(30), x.search(q, 30) { !it.remote })
        }
        assertEquals(emptyList<Game>(), x.search("", 30))
        // Con miles que lo llevan por el medio, el que empieza así sale igual.
        val big = (List(2000) { Game("nes", "Gran Zorro $it", "tg:$it", "") } + Game("nes", "Zorro", "tg:z", "")).sortedWith(Library.ORDER)
        assertEquals("Zorro", index(big).search("ZORRO", 30)[0].title)
    }

    /** Los nombres son de los que se usan en las listas públicas de cada consola. */
    @Test fun buscarSinElNombreExacto() {
        fun r(q: String, n: String) = Sought(q).rank(plain(n))
        assertEquals(1, r("Pokemon Esmeralda", "Pokémon - Edicion Esmeralda")); assertEquals(3, r("esmeralda pokemon", "Pokemon - Edicion Esmeralda"))
        assertEquals(1, r("POKEMON VERSION ESMERALDA", "Pokemon - Edicion Esmeralda")); assertEquals(1, r("POKE ESM", "Pokemon - Edicion Esmeralda"))
        assertEquals(0, r("POKEMON - ED", "Pokemon - Edicion Esmeralda")); assertEquals(2, r("EDICION ESMERALDA", "Pokemon - Edicion Esmeralda"))
        assertEquals(-1, r("POKEMON ESMERALDA", "Pokemon - Edicion Rubi")); assertEquals(-1, r("POKEMON ESMERALDA", "Pokemon - Emerald Version"))
        assertEquals(3, r("ZELDA OCARINA OF TIME", "Legend of Zelda, The - Ocarina of Time")); assertEquals(0, r("THE LEGEND OF ZELDA", "Legend of Zelda, The - Ocarina of Time"))
        // Juntas o separadas, y con guiones o apóstrofos por medio.
        for ((q, n) in listOf("MEGAMAN 2" to "Mega Man 2", "MEGA MAN 2" to "Megaman 2", "SPIDERMAN" to "Spider-Man 2", "SPIDER MAN 2" to "Spiderman 2", "ASSASSINS CREED" to "Assassin's Creed - Bloodlines", "FIFA 98" to "FIFA98", "FIFA98" to "FIFA 98 - Road to World Cup", "CRASH 3" to "Crash Bandicoot 3 - Warped")) assertTrue("$q en $n", r(q, n) in 0..4)
        // Los números, en cifras o romanos. Los cortos no valen por el medio de otra palabra.
        assertEquals(1, r("FINAL FANTASY 7", "Final Fantasy VII")); assertEquals(1, r("FINAL FANTASY VII", "Final Fantasy 7")); assertEquals(-1, r("FINAL FANTASY 7", "Final Fantasy VIII")); assertEquals(-1, r("FINAL FANTASY 9", "Final Fantasy XII"))
        assertEquals(-1, r("SONIC 3", "Sonic Jam 1993")); assertEquals(-1, r("", "Sonic")); assertEquals(-1, r("-", "Sonic")); assertEquals(0, r("ALPHA", "Alpha")); assertEquals(4, r("ONIC", "Sonic"))
        val l = listOf("Pokemon - Edicion Esmeralda", "Pokemon - Edicion Rubi", "Esmeralda", "Mapa de Pokemon Esmeralda").mapIndexed { i, n -> Game("gba", n, "tg:$i", "$n.zip") }.sortedWith(Library.ORDER)
        assertEquals(listOf("Pokemon - Edicion Esmeralda", "Mapa de Pokemon Esmeralda"), index(l).search("POKEMON ESMERALDA", 30).map { it.title })
        // El que solo es eso, antes que los que llevan más cosas.
        val f = listOf("Crisis Core - Final Fantasy 7", "Final Fantasy - Legend of the 7th King", "Final Fantasy VII", "Final Fantasy VIII").mapIndexed { i, n -> Game("ps1", n, "tg:$i", "$n.zip") }.sortedWith(Library.ORDER)
        assertEquals("Final Fantasy VII", index(f).search("FINAL FANTASY 7", 30)[0].title); assertEquals(3, index(f).search("FINAL FANTASY 7", 30).size)
    }

    @Test fun versionesDeUnJuego() {
        val l = many(3000); val x = index(l); val f = l.groupBy { it.console to bondOf(it.key) }; val h = heads(l).associateBy { it.console to bondOf(it.key) }
        for (g in l) { val k = g.console to bondOf(g.key); assertEquals(f.getValue(k).toSet(), x.files(g).toSet()); assertEquals(f.getValue(k).size, x.files(g).size); assertSame(h.getValue(k), x.head(g)); assertSame(h.getValue(k), x.head(g.uri)) }
        assertNull(x.head("nada"))
    }

    @Test fun elQueRepresenta() {
        fun g(uri: String, file: String, c: String = "psp") = Game(c, Classifier.title(file, c), uri, file)
        val eu = g("tg:1", "Juego (EU) (EN - FR).iso"); val es = g("tg:2", "Juego (EU) (EN - ES).iso"); val us = g("content://3", "Juego (US).iso"); val fr = g("content://4", "Juego (FR).iso"); val other = g("tg:5", "Juego 2 (ES).iso")
        fun x(l: List<Game>, origins: Map<String, Game> = emptyMap(), picks: Set<String> = emptySet()) = l.sortedWith(Library.ORDER).let { Index(it.filter { g -> !g.remote }, it, origins, picks) }
        // En la nube, el que está en español. En la consola, el que ya se tiene; y entre los que se tienen, el que se haya elegido.
        assertSame(es, x(listOf(eu, es, other)).head(eu)); assertSame(us, x(listOf(eu, es, us)).head(eu)); assertSame(us, x(listOf(es, us, fr)).head(es)); assertSame(fr, x(listOf(es, us, fr), picks = setOf(fr.uri)).head(es))
        assertEquals(listOf(us, other), x(listOf(eu, es, us, fr, other)).of("psp", 0)); assertEquals(listOf(us), x(listOf(eu, es, us, fr, other)).of("psp", 1)); assertEquals(listOf(other), x(listOf(eu, es, us, fr, other)).of("psp", 2))
        // El mismo título en otra consola es otro juego.
        assertEquals(1, x(listOf(es, g("tg:9", "Juego (ES).iso", "ps1"))).files(es).size)
        // Uno descargado que dentro del .zip se llamaba de otra manera sigue siendo de su juego, y se sabe qué versión es.
        val odd = g("content://6", "SLES-01234.iso"); val y = x(listOf(es, odd, other), mapOf(odd.uri to eu)); assertSame(odd, y.head(es)); assertEquals(listOf("ES", "EU"), y.versions(es).map { it.edition.badge })
        assertEquals(listOf(false, true), y.versions(es).map { it.here })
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

    /** Pasó de verdad: el de PSP salía en el puesto 31, detrás de todos los que empiezan por «Simpsons», y parecía que no estaba. */
    @Test fun buscarSinArticulo() {
        val names = listOf("psp" to "Los Simpsons - El Videojuego (ES).iso", "psp" to "Die Simpsons - Das Spiel (GE).iso", "psp" to "Simpson 1 - 2 Videogioco (IT).iso", "nds" to "Simpson, Les - Le Jeu (France).nds", "nds" to "Simpson, Los - El Videojuego (Spain).nds", "nds" to "Simpsons Game, The (Europe).nds",
            "ps2" to "Simpsons, The - Road Rage (EU).zip", "gb" to "Bart Simpson's Escape from Camp Deadly (USA, Europe).zip", "psp" to "Lemmings (EU).iso")
        val x = index(names.mapIndexed { i, (c, f) -> Game(c, Classifier.title(f, c), "tg:x/1/$i", f) }.sortedWith(Library.ORDER)); fun top(q: String, n: Int = 1) = x.search(q, 200).take(n).map { it.console + " " + it.title }
        assertEquals(listOf("psp Los Simpsons - El Videojuego"), top("SIMPSONS")); assertEquals(listOf("psp Los Simpsons - El Videojuego"), top("LOS SIMPSONS")); assertEquals(listOf("psp Los Simpsons - El Videojuego"), top("LOS SIMPSON"))
        assertEquals(listOf("nds Simpson, Los - El Videojuego", "psp Los Simpsons - El Videojuego"), top("SIMPSON", 2))
        // Con el nombre de la consola, delante o detrás.
        for (q in listOf("SIMPSONS PSP", "PSP SIMPSONS", "LOS SIMPSONS PSP")) { val l = x.search(q, 200); assertEquals(q, "Los Simpsons - El Videojuego", l[0].title); assertTrue(q, l.all { it.console == "psp" }) }
        assertEquals(listOf("ps2 Simpsons, The - Road Rage"), top("SIMPSONS PLAYSTATION 2", 9)); assertEquals("gba" to "TETRIS", consoleIn("TETRIS GAME BOY ADVANCE")); assertNull(consoleIn("PSP")); assertNull(consoleIn("SIMPSONS"))
        assertEquals("SIMPSONS", unarticled("LOS SIMPSONS")); assertEquals("LOS", unarticled("LOS")); assertEquals("LEMMINGS", unarticled("LEMMINGS"))
    }

    @Test fun laConsolaQueSeEscribeVaDelante() {
        fun g(id: String, file: String) = Game(id, Classifier.title(file, id), "content://x/$id/$file", file)
        val x = Index(listOf(g("nes", "Super Mario Bros. (USA).nes"), g("gba", "Classic NES Series - Super Mario Bros. (USA).gba"), g("nds", "Mario Kart DS (Europe).nds"), g("nds", "Mario Party DS (Europe).nds"), g("gba", "Mario Kart - Super Circuit (Europe).gba")).sortedWith(Library.ORDER))
        fun found(q: String) = x.search(q, 200).map { it.console + " " + it.title.substringBefore(" (") }
        // El de Game Boy Advance también lleva «NES» en el nombre: no se esconde, pero va detrás.
        assertEquals(listOf("nes", "gba"), x.search("MARIO NES", 200).map { it.console }); assertEquals("nes", x.search("NES MARIO", 200)[0].console)
        // Si un juego se llama justo así, va el primero.
        assertEquals("nds Mario Kart DS", found("MARIO KART DS")[0]); assertEquals("gba", x.search("MARIO GBA", 200)[0].console); assertTrue(found("MARIO").size == 5)
    }

    @Test fun soloEnEspanol() {
        fun far(t: String, f: String) = Game("gba", t, "tg:x/1/" + f.hashCode(), f)
        val es = far("Aventura", "Aventura (Spain).zip"); val en = far("Aventura", "Aventura (USA).zip"); val many = far("Carrera", "Carrera (Europe) (En,Fr,Es).zip"); val usa = far("Tren", "Tren (USA).zip"); val none = far("Barco", "Barco.zip")
        val l = listOf(es, en, many, usa, none).sortedWith(Library.ORDER); val x = index(l)
        assertEquals(listOf("Aventura", "Carrera"), x.of("gba", 0, true).map { it.title }); assertEquals(4, x.of("gba", 0).size); assertEquals(0, x.of("gba", 1, true).size); assertEquals(0, x.of("snes", 0, true).size)
        assertTrue(x.spanish(en)); assertFalse(x.spanish(usa)); assertFalse(x.spanish(none))
        // Si se ha descargado el inglés, el juego sigue saliendo: en la nube está el español.
        val here = Game("gba", "Aventura", "content://a", "Aventura (USA).gba"); val y = index((l + here).sortedWith(Library.ORDER))
        assertEquals(here, y.of("gba", 0, true).first()); assertEquals(1, y.of("gba", 1, true).size)
    }
}
