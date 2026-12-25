package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lo jugado a cada juego: que el tiempo sea el de verdad y que no se cuente dos veces ni se pierda lo de antes. */
class PlaysTest {
    @Test fun elRelojSoloSumaMientrasHayImagenes() {
        val c = Clock(); var t = 5_000_000L
        repeat(600) { c.tick(t); t += 16 }; assertEquals(599 * 16L, c.total)
        // Diez minutos con el menú abierto o la consola dormida: no suman.
        t += 600_000; c.tick(t); assertEquals(599 * 16L, c.total); t += 16; c.tick(t); assertEquals(600 * 16L, c.total)
        // Un juego que va a trompicones sí cuenta.
        repeat(10) { t += 400; c.tick(t) }; assertEquals(600 * 16L + 4000, c.total)
    }

    @Test fun seApuntaCadaMinuto() {
        val c = Clock(); var t = 0L; var n = 0; repeat(60 * 60 * 3 + 10) { if (c.tick(t)) n++; t += 17 }
        assertEquals((c.total / 60_000).toInt(), n); assertEquals(3, n)
        // Al reabrirse por un ajuste sigue desde donde iba, y no lo apunta de golpe.
        val d = Clock(200_000); assertFalse(d.tick(0)); assertFalse(d.tick(100)); assertEquals(200_100, d.total)
    }

    @Test fun cadaPartidaCuentaUnaVez() {
        fun m(began: Long, ms: Long) = Mark("bien", "nes/a.nes", "u", began, ms)
        assertNull(fresh(m(0, 900), 0, 0)); assertNull(fresh(m(5, 900), 9, 0))
        fresh(m(10, 900), 5, 700)!!.let { assertEquals(1, it.times); assertEquals(900, it.ms); assertEquals(10, it.last) }
        // La misma, después de volver a ella: solo lo nuevo.
        fresh(m(10, 1500), 10, 900)!!.let { assertEquals(0, it.times); assertEquals(600, it.ms) }
        assertNull(fresh(m(10, 1500), 10, 1500)); assertNull(fresh(m(10, 100), 10, 1500))
    }

    @Test fun seLeeLoDeLasVersionesAnteriores() {
        val m = readPlays("7\t99\tcontent://a\n3\t50\tcontent://b\t61000\n\nroto\n1\tx\tcontent://c")
        assertEquals(setOf("content://a", "content://b"), m.keys); assertEquals(0, m.getValue("content://a").ms); assertEquals(61000, m.getValue("content://b").ms)
        val again = readPlays(writePlays(m)); assertEquals(m.keys, again.keys); assertEquals(7, again.getValue("content://a").times); assertEquals(61000, again.getValue("content://b").ms)
        assertTrue(readPlays("").isEmpty()); assertEquals("", writePlays(emptyMap()))
    }

    @Test fun juntarYRecuperar() {
        val a = Played(3, 10, 100); val b = Played(2, 30, 50)
        (a + b).let { assertEquals(5, it.times); assertEquals(30, it.last); assertEquals(150, it.ms) }
        a.or(b).let { assertEquals(3, it.times); assertEquals(30, it.last); assertEquals(100, it.ms) }
    }

    @Test fun elTiempoSeDiceComoSeDice() {
        assertNull(spent(0)); assertNull(spent(59_000)); assertEquals("1 min", spent(60_000)); assertEquals("59 min", spent(3_599_000)); assertEquals("1 h", spent(3_600_000))
        assertEquals("3 h 20 min", spent(200 * 60_000L)); assertEquals("120 h", spent(120 * 3_600_000L + 900_000))
    }

    @Test fun elIdiomaSoloSiLoDiceElNombre() {
        fun g(f: String, c: String = "gba") = Game(c, "x", "u", f)
        assertEquals("Español", origin(g("Juego (Spain).gba"))); assertEquals("Europa", origin(g("Juego (Europe).gba"))); assertNull(origin(g("Juego.gba")))
        assertEquals("Español y 4 idiomas más", origin(g("Juego (Europe) (En,Fr,De,Es,It).gba")))
    }

    @Test fun lasListasSeDicenBien() {
        assertEquals("", said(emptyList())); assertEquals("uno", said(listOf("uno"))); assertEquals("Español e inglés", said(listOf("Español", "inglés"))); assertEquals("Francia, España e Italia", said(listOf("Francia", "España", "Italia")))
        assertEquals("agua y hielo", said(listOf("agua", "hielo"))); assertEquals("PSP y NES", said(listOf("PSP", "NES"))); assertEquals("inglés y español", said(listOf("inglés", "español")))
    }

    @Test fun laLetraPequenaCreceMasQueLaGrande() {
        assertEquals(24f, grown(24f, GROWTH)); assertEquals(32f, grown(32f, GROWTH)); assertTrue(grown(13f, GROWTH) / 13f > 1.2f)
        // Nunca se cambia el orden: lo que era más pequeño lo sigue siendo.
        var last = 0f; for (s in 8..40) grown(s.toFloat(), GROWTH_RICH).let { assertTrue(it > last); last = it }
    }

    @Test fun losNombresEnFilaNoSeTocan() {
        // Si caben, se quedan como estaban; si dos vecinos largos se tocarían, encogen todos lo mismo.
        assertEquals(16f, fitting(16f, 75f, listOf(listOf("NES", "GB", "SNES", "Virtual Boy"))))
        val s = fitting(16f, 75f, listOf(listOf("SG-1000", "M. System", "Mega Drive", "Game Gear"), listOf("Mega-CD", "32X"))); assertTrue(s < 16f && s > 12f)
        assertEquals(16f, fitting(16f, 75f, listOf(listOf("Un nombre muy largo y solo")))); assertEquals(16f, fitting(16f, 75f, emptyList()))
    }
}
