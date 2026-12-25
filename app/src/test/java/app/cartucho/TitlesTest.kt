package app.cartucho

import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class TitlesTest {
    @After fun olvida() { Marks.known = emptySet() }
    private fun t(f: String) = Classifier.title(f, "snes")
    private fun many(end: String, n: Int = 20) = List(n) { "Juego $it (USA) - $end.zip" }

    @Test fun aprendeLaMarcaQueSeRepite() {
        assertFalse(Marks.learn(many("Pagina.es", 19))); assertEquals("Uno - Pagina.es", t("Uno (USA) - Pagina.es.zip"))
        assertTrue(Marks.learn(many("Pagina.es"))); assertEquals(setOf("pagina"), Marks.known)
        // Lo ya sabido no obliga a rehacer los títulos.
        assertFalse(Marks.learn(many("PAGINA.es")))
        listOf("Uno (USA) - Pagina.es.zip", "Uno (USA)_Pagina_es.zip", "Uno - pagina.zip", "Uno (U) [!] - Pagina.es.nes.zip", "Uno_U_!_Pagina_es_nes.zip", "Uno_USA_Pagina_es.zip", "Uno (USA).3ds - Pagina.es.rar", "Uno_USA_3ds_Pagina_es.rar", "Uno (USA) - Pagina.es.0.zip", "Uno (USA) - Pagina.es - Pagina.es.zip", "Uno_USA_Pagina_es_Pagina.zip").forEach { assertEquals(it, "Uno", t(it)) }
    }
    @Test fun losDeNeoGeoCd() {
        Marks.learn(many("Pagina.es")); fun n(f: String) = Classifier.title(f, "ngcd")
        assertEquals("Aviones Furiosos 2", n("aviones_furiosos_2_1994snkjp_us!alas_sonicas_2_Pagina_es.chd")); assertEquals("Aviones furiosos 2 (1994) (Japan, USA)", labelOf("Aviones_furiosos_2_1994snkjp_us!alas_2.chd", "ngcd"))
        assertEquals("Rey de la Lucha '97, The", n("rey_de_la_lucha_'97,_the_1997snkjp!_Pagina_es.chd")); assertEquals("Espadas II", n("espadas ii (1995)(adk)(jp)[!] - Pagina.es.chd"))
        assertEquals("Mil-1975", n("mil-1975 (1994)(snk)(jp-us)[!].chd")); assertEquals("Balones de la Calle", n("balones_de_la_calle_1995data_eastjp_us!mate_Pagina.chd"))
        // Los que ya llevan mayúsculas, y los nombres cortos de otras consolas, se quedan como están.
        assertEquals("Last Hope", n("Last Hope (World).chd")); assertEquals("un juego", t("un_juego (USA).sfc"))
        assertEquals("Burbujas", Classifier.title("Burbujas (USA).lossy.CHD", "pcecd"))
        for (f in listOf("Novia_del_Puerto_Japan_2M_Pagina_es.zip", "Novia del Puerto (Japan) (2M).zip", "Novia_del_Puerto_Japan_1M,_4M_Pagina.zip")) assertEquals(f, "Novia del Puerto", Classifier.title(f, "sat"))
    }
    @Test fun noQuitaLoQueNoEsMarca() {
        // Sin punto no es una página, y una palabra repetida puede ser parte del título.
        assertFalse(Marks.learn(List(50) { "Juego_${it}_Version_es.zip" })); assertFalse(Marks.learn(List(50) { "Juego $it Edicion.zip" }))
        Marks.learn(many("Pagina.es"))
        assertEquals("La Pagina Perdida", t("La Pagina Perdida (Spain).zip")); assertEquals("Pagina", t("Pagina.zip")); assertEquals("Paginas", t("Paginas.zip"))
        assertEquals("Mi Paginador", t("Mi Paginador.zip"))
    }
    @Test fun lasSeñasSinParentesis() {
        Marks.learn(many("Pagina.es"))
        fun x(f: String) = tidy("$f" + "_Pagina_es")
        assertEquals("Juego de Lucha II (J) [!]", x("Juego_de_Lucha_II_J_!"))
        assertEquals("Los Gatos Bandidos (USA) (Rev 1)", x("Los_Gatos_Bandidos_USA_Rev_1"))
        assertEquals("Calles (USA) (Rev A) (Beta) (1994-04-13)", x("Calles_USA_Rev_A_Beta_1994_04_13"))
        assertEquals("Los Cazas (UK) (1987) (Disk 2)", x("Los_Cazas_UK_1987_Disk_2_of_2")); assertEquals("Manta (U) (V1.0) [!]", x("Manta_U_V1_0_!"))
        assertEquals("Perro (Japan) (SGB Enhanced)", x("Perro_Japan_SGB_Enhanced")); assertEquals("Lucha (J) [T+Eng1 0 Alguien]", x("Lucha_J_T+Eng1_0_Alguien"))
        assertEquals("Diez Omni (Europe) (En,Fr,Ge)", x("Diez_Omni_EuropeEn,Fr,Ge"))
        assertEquals("Castillo (Europe) (En,Fr,De,Es,It)", x("Castillo_Europe_En,Fr,De,Es,It"))
        assertEquals("Ala III (Europe) (Disc 3)", x("Ala_III_Europe_Disc_3"))
        assertEquals("Crucero (1991) (Disk 4)", x("Crucero_1991U_S_CasaDisk_4_of_5cr_Alguien"))
        assertEquals("Vuelta [f1]", x("Vuelta_f1"))
        assertEquals("Dado (J) (V1.1) [T+Eng1 01 Autor]", x("Dado_J_V1_1_T+Eng1_01_Autor")); assertEquals("Dado (J) [V1 1 T+Kor1 01 Autor]", x("Dado_J_V1_1_T+Kor1_01_Autor")); assertEquals("Dado (E) [t1 Vidas, Saltos]", x("Dado_E_t1_Vidas,_Saltos"))
        assertEquals("Dado (U) [T Fre3 0 Autor]", x("Dado_U_T_Fre3_0_Autor")); assertEquals("Vitamina E Total", x("Vitamina_E_Total"))
        assertEquals("Alas (v1.001) (1999)", x("Alas_v1_001_1999CasaPALM5!")); assertEquals("Alas (v1.001) (1999)(Casa)(PAL)", tidy("Alas v1.001 (1999)(Casa)(PAL)"))
        assertEquals("Carrera 2000 (v1.004) (2000)", x("Carrera_2000_v1_004_2000CasaPAL!")); assertEquals("Alas V1.4", tidy("Alas V1.4"))
    }
    @Test fun loQueParecenSeñasPeroEsElTitulo() {
        assertEquals("Super Juego World", t("Super_Juego_World.sfc")); assertEquals("Super Juego World", t("Super_Juego_World_USA.sfc"))
        assertEquals("Vitamina S", t("Vitamina_S.sfc")); assertEquals("un juego", t("un_juego.sfc")); assertEquals("Uno & Otro", t("Uno _ Otro (U).sfc")); assertEquals("Mundial 2009", t("Mundial_2009.sfc")); assertEquals("Mundial 2009", t("Mundial_2009_Germany.sfc")); assertEquals("Demo", t("Demo.sfc"))
        assertEquals("Mi Juego x", t("Mi_Juego x.sfc"))
    }
}
