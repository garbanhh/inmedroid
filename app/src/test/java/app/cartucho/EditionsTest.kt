package app.cartucho

import org.junit.Assert.*
import org.junit.Test

/** Cada colección nombra las versiones a su manera. Los ejemplos imitan las formas que hay en una lista de verdad. */
class EditionsTest {
    private fun of(file: String, c: String = "snes") = Edition.of(Game(c, Classifier.title(file, c), "tg:1", file))
    private fun title(file: String, c: String = "snes") = Classifier.title(file, c)
    private fun check(file: String, badge: String, name: String, c: String = "snes") { val e = of(file, c); assertEquals(file, "$badge/$name", "${e.badge}/${e.name}") }

    @Test fun elIdioma() {
        check("Juego (Spain).zip", "ES", "Español"); check("Juego (S).zip", "ES", "Español"); check("Juego (ES).iso", "ES", "Español", "psp"); check("Juego (SP).iso", "ES", "Español", "psp")
        check("Juego (Europe) (En,Fr,De,Es,It).zip", "ES", "Español y 4 idiomas más"); check("Juego (Europe) (En,Es).zip", "ES", "Español e inglés"); check("Juego (EU) (ES - IT).iso", "ES", "Español e italiano", "psp")
        check("Juego (France).zip", "FR", "Francia"); check("Juego (F).zip", "FR", "Francia"); check("Juego (FR).iso", "FR", "Francia", "psp"); check("Juego (G).zip", "DE", "Alemania"); check("Juego (EU) (GE).iso", "EU", "Europa", "psp")
        check("Juego (USA).zip", "US", "Estados Unidos"); check("Juego (U) [!].zip", "US", "Estados Unidos"); check("Juego (Japan).zip", "JP", "Japón"); check("Juego (J).zip", "JP", "Japón"); check("Juego (USA, Europe).zip", "EU", "Europa y Estados Unidos")
        check("Juego (World).zip", "W", "Todo el mundo"); check("Juego.zip", "?", "Idioma desconocido"); check("Juego (E) (M5).zip", "EU", "Europa"); assertEquals("5 idiomas, no dice cuáles", of("Juego (E) (M5).zip").about)
        assertEquals("No dice los idiomas", of("Juego (Europe).zip").about); assertEquals("Su nombre no lo dice", of("Juego.zip").about)
        // La letra «B» es Brasil en Master System, y las palabras del título no cuentan.
        check("Juego (B).zip", "BR", "Brasil", "sms"); check("Spanish Castle.zip", "?", "Idioma desconocido"); check("Juego - Spanish Version.zip", "ES", "Español")
    }

    @Test fun traduccionesDeAficionados() {
        for (n in listOf("Juego (J) [T+Spa100%_Alguien].zip", "Juego (J) [T-Spa].zip", "Juego_J_T_Spa_Alguien.zip", "Juego (Japan) [T+Spa1.0_Uno].zip")) { val e = of(n); assertTrue(n, e.spanish && e.fan); assertEquals(n, 0, e.shelf); assertTrue(n, "Traducida por" in e.about) }
        assertEquals("EN", of("Juego (J) [T+Eng1.0_Alguien].zip").badge); assertEquals("Traducida por aficionados, versión 0.80a, sin terminar • Japón", of("Juego_J_T+Ger0_80a.zip").about); assertEquals("Traducida por Alguien, versión 1.00 • Japón", of("Juego_J_T+Eng1_00_Alguien.zip").about); assertEquals("Traducida al 98 % por Alguien • Japón", of("Juego_J_T_Eng_98_Alguien.zip").about); assertEquals("Traducida por Uno Dos (antigua) • Japón", of("Juego (J) [T-Spa100%_Uno_Dos].zip").about); assertTrue(of("Juego (J) [T+Spa100%_A].zip").rank < of("Juego (J) [T+Spa40%_A].zip").rank)
        assertTrue(of("Juego (Spain).zip").rank < of("Juego (J) [T+Spa].zip").rank)
    }

    /** En los ordenadores los juegos van en caras, partes y cintas, y no siempre lo dicen entre paréntesis. */
    @Test fun carasPartesYCintas() {
        fun p(file: String, c: String) = of(file, c).let { "${it.disc} ${it.by}: ${it.piece}" }
        assertEquals("3 cara de disco: Disco 2, cara A", p("Juego (USA) (Disk 2 Side A).zip", "c64")); assertEquals("2 cara: Cara B", p("Juego (Europe) (Side B).zip", "c64")); assertEquals("2 disco: Disco 2", p("Juego (USA) (Disk 2).zip", "c64"))
        assertEquals("1 parte: Parte 1", p("Juego (1987)(Casa)[Part 1 of 2].z80", "zx")); assertEquals("4 cara de cinta: Cinta 2, cara B", p("Juego (1987)(Casa)(Tape 2 Side B).tzx", "zx")); assertEquals("1 parte: Parte 1-2", p("Juego (1984)(Casa)[Part 1-2 of 5].tzx", "zx"))
        assertEquals("3 cara de cinta: Cinta 2, cara C", p("Juego (1987)(Casa)(Tape 2 Side C).tzx", "zx")); assertEquals("2 disco: Disco 2", p("Juego (F) (1988) (Disk 2 of x) [h1].zip", "cpc")); assertEquals("1 cara de disco: Disco 1, cara A/B", p("Juego (Europe) (Disk 1 Side A/B).zip", "c64"))
        // Ni una revista de discos ni el nombre de la casa son un trozo del juego.
        for (n in listOf("Juego (CP Verlag - Magic Disk 4) (Germany).zip", "Juego (Program One, Inc.) (USA).zip", "Juego (C. Disc) (USA).zip")) assertEquals(n, 0, of(n, "c64").disc)
        // En las demás consolas no cambia nada.
        assertEquals(0, of("Juego (USA) (Side A).zip", "snes").disc); assertEquals(2, of("Juego (USA) (Disc 2).chd", "ps1").disc)

        fun v(c: String, vararg n: String) = versionsOf(n.map { Game(c, Classifier.title(it, c), "tg:$it", it) }).map { it.about.substringAfterLast("• ") + " x" + it.games.size }
        assertEquals(listOf("4 caras x4"), v("c64", "J (USA) (Disk 2 Side B).zip", "J (USA) (Disk 1 Side A).zip", "J (USA) (Disk 2 Side A).zip", "J (USA) (Disk 1 Side B).zip")); assertEquals(listOf("2 partes x2"), v("zx", "J (1987)(Casa)[Part 2 of 2].z80", "J (1987)(Casa)[Part 1 of 2].z80"))
        // La cara B de una versión no completa las partes de otra.
        assertEquals(2, v("zx", "J (1987)(Casa)[Part 1 of 2].z80", "J (1987)(Casa)(Side B).tzx").size); assertEquals(listOf("Cara B x1"), v("c64", "J (USA) (Side B).zip")); assertEquals(listOf("3 caras, no todas x3"), v("c64", "J (USA) (Disk 1 Side B).zip", "J (USA) (Disk 2 Side A).zip", "J (USA) (Disk 2 Side B).zip"))
    }

    @Test fun lasCopias() {
        assertEquals(Edition.BROKEN, of("Juego (U) [b1].zip").kind); assertEquals(Edition.CHANGED, of("Juego (U) [h1C].zip").kind); assertEquals(Edition.TRIAL, of("Juego (USA) (Beta).zip").kind); assertEquals(Edition.TRIAL, of("Juego (Europe) (Demo) (Kiosk).nds", "nds").kind)
        assertEquals(0, of("Juego (U) [!].zip").kind); assertEquals(0, of("Juego (U) [a1].zip").kind); assertEquals("Revisión 1", of("Juego (Europe) (Rev 1).zip").about.substringAfter("• ")); assertEquals(1, of("Juego (Europe) (Rev A).zip").rev)
        assertEquals(2, of("Juego (Europe) (Disc 2).chd", "ps1").disc); assertEquals(4, of("Juego (U) [b1].zip").shelf)
        // Las primeras, en español; las últimas, las que tienen algo raro.
        val l = listOf("Juego (Spain).zip", "Juego (Europe) (En,Es).zip", "Juego (J) [T+Spa].zip", "Juego (Europe) (Rev 1).zip", "Juego (Europe).zip", "Juego (USA).zip", "Juego (France).zip", "Juego (Japan).zip", "Juego.zip", "Juego (USA) (Beta).zip", "Juego (U) [h1].zip", "Juego (U) [b1].zip")
        assertEquals(l, l.shuffled(kotlin.random.Random(4)).sortedBy { of(it).rank })
    }

    @Test fun recreativas() {
        Arcade.load(sequenceOf("a\t\tJuego (World 910522)", "b\ta\tJuego (Japan, set 2)", "c\ta\tJuego (Ver 2.1J 1994/02/07)", "d\ta\tJuego (ver EAA)", "e\ta\tJuego (bootleg?)", "f\t\tJuego (4 Players)"))
        assertEquals(listOf("W", "JP", "JP", "EU", "?", "?"), "abcdef".map { of("$it.zip", "arcade").badge }); assertEquals(Edition.CHANGED, of("e.zip", "arcade").kind)
    }

    @Test fun nombresCortos() {
        Pocket.load(sequenceOf("gg/fulanoj\t\tFulano (Japan)", "gg/fulano\t\tFulano (Euro, USA)", "nes/menganoc\t\tMengano (Hack, Spanish v0.9)"))
        assertEquals("Fulano", title("fulanoj.zip", "gg")); check("fulanoj.zip", "JP", "Japón", "gg"); assertEquals("Fulano", title("fulanop12.zip", "gg")); assertEquals("Prototipo 12", of("fulanop12.zip", "gg").notes.last())
        assertTrue(of("menganoc.zip", "nes").let { it.spanish && it.fan && it.kind == 0 }); assertEquals("fulanoj", title("fulanoj.zip", "md")); assertEquals("nolaconozco", title("nolaconozco.zip", "gg"))
    }

    @Test fun mismoJuego() {
        fun same(vararg t: String) = assertEquals(t.joinToString(), 1, t.map { bond("snes", plain(it)) }.toSet().size)
        same("The Smurfs", "Smurfs, The", "Smurfs"); same("Rocky II", "Rocky 2"); same("Tom & Jerry", "Tom and Jerry", "Tom - Jerry"); same("Mega Man VII", "Megaman 7", "Mega Man 7"); same("Zelda - Link's Awakening", "Zelda: Links Awakening"); same("Pokémon", "Pokemon")
        fun other(vararg t: String) = assertEquals(t.joinToString(), t.size, t.map { bond("snes", plain(it)) }.toSet().size)
        // Ante la duda, son juegos distintos.
        other("Juego", "Juego 2", "Juego 3", "Juego A", "Juego X", "Juego V", "Juego+", "Super Juego", "Juego DX"); other("Wrestling", "Wrestling A"); other("Mega Man X", "Mega Man 10"); other("Alien vs. Predator", "Aliens vs. Predator"); other("Gin", "Kin"); other("Liga 9 5", "Liga 95"); other("Soul Blade", "Soul Blader")
        assertNotEquals(bond("nes", "JUEGO"), bond("snes", "JUEGO"))
    }

    @Test fun lasTraduccionesTerminadasVanAntes() {
        fun about(s: String) = of("Juego (J) [T+Spa${s}_Uno].zip").about.removeSuffix(" • Japón").removePrefix("Traducida ")
        assertEquals("por Uno, versión 1.01", about("101")); assertEquals("por Uno, versión 0.50, sin terminar", about("050")); assertEquals("por Uno, versión 0.01b, sin terminar", about("001b"))
        assertEquals("por Uno", about("100%")); assertEquals("al 40 % por Uno", about("40%")); assertEquals("por Uno, sin terminar", about("Beta"))
        val l = listOf("101", "100%", "", "0.98", "050", "001b").map { of("Juego (J) [T+Spa${it}_Uno].zip").rank }
        assertEquals(l.sorted(), l); assertTrue(of("Juego (J) [T+Spa90%_Uno].zip").rank < of("Juego (J) [T+Spa15%_Uno].zip").rank)
    }

    private fun versions(vararg f: String, c: String = "ps1") = versionsOf(f.mapIndexed { i, n -> Game(c, Classifier.title(n, c), "tg:$i", n) }).map { v -> v.games.map { it.file.substringAfter("Juego").substringBeforeLast('.').trim() } to v.about }

    @Test fun losDiscosVanJuntos() {
        val l = versions("Juego (Europe) (Disc 2).chd", "Juego (Europe) (Disc 1).chd", "Juego (Spain) (Disc 1).chd", "Juego (Spain) (Disc 2).chd", "Juego (Spain) (Disc 3).chd", "Juego (USA).chd", "Juego (Japan) (Disc 2).chd")
        assertEquals(listOf(listOf("(Spain) (Disc 1)", "(Spain) (Disc 2)", "(Spain) (Disc 3)"), listOf("(Europe) (Disc 1)", "(Europe) (Disc 2)"), listOf("(USA)"), listOf("(Japan) (Disc 2)")), l.map { it.first })
        assertEquals(listOf("3 discos", "2 discos", "En inglés", "Disco 2"), l.map { it.second.substringAfterLast("• ") })
        // Uno de los discos lleva una revisión: siguen siendo del mismo juego. Dos copias del mismo disco, no.
        assertEquals(listOf(2), versions("Juego (USA) (Disc 1) (Rev 1).chd", "Juego (USA) (Disc 2).chd").map { it.first.size }); assertEquals(listOf(2, 2), versions("Juego (USA) (Disc 1).chd", "Juego (USA) (Disc 1) (Alt).chd", "Juego (USA) (Disc 2).chd", "Juego (USA) (Disc 2) (Alt).chd").map { it.first.size })
    }

    @Test fun ningunaSeLeeIgualQueOtra() {
        val l = versions("Juego (U) [!].zip", "Juego (USA).zip", "Juego (U) [h1C].zip", "Juego (U) [h2C].zip", "Juego (U) [h3].zip", "Juego (USA) (Rumble Version).zip", "Juego (J).zip", c = "snes")
        assertEquals(l.size, l.map { it.second + if ("(J)" in it.first[0]) "J" else "" }.toSet().size); assertEquals("(U) [!]", l[0].first[0])
        assertTrue(l.any { it.second.endsWith("Copia retocada 3") }); assertTrue(l.any { it.second.endsWith("Copia 2") }); assertTrue(l.any { it.second.endsWith("Con vibración") })
    }
}
