package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Los ajustes de los emuladores. La lista de los que existen de verdad (opciones.txt) sale de los propios emuladores con herramientas/opciones.js. */
class OptionsTest {
    /** Los emuladores que no traen ni un ajuste. */
    private val NONE = setOf("gw", "uzem")
    private class Real(val def: String, val values: List<String>)
    private val real = javaClass.getResource("/opciones.txt")!!.readText().lines().filter { it.isNotBlank() }.map { it.split('\t') }
        .groupBy { it[0] }.mapValues { (_, l) -> l.associate { it[1] to Real(it[2], it[3].split('|')) } }
    /** Cada consola con cada uno de sus emuladores, con la pantalla apaisada y casi cuadrada. */
    private val all = CONSOLES.flatMap { c -> generateSequence(CORES.getValue(c.id)) { it.alt }.toList().flatMap { k -> listOf(true, false).map { w -> Triple(c, k, optionsOf(c, k, w, true)) } } } +
        CORES.getValue("3ds").let { k -> if (k.lib == "azahar") emptyList() else listOf(true, false).map { w -> Triple(CONSOLES.first { it.id == "3ds" }, Core("azahar", 0f, right = k.right), optionsOf(CONSOLES.first { it.id == "3ds" }, Core("azahar", 0f, analog = true, right = k.right), w, true)) } }

    @Test fun existenEnLosEmuladores() {
        val bad = LinkedHashSet<String>()
        for ((_, k, l) in all) { val r = real[k.lib] ?: if (k.lib == "citra" || k.lib in NONE) continue else fail("falta ${k.lib}").let { continue }
            for (o in l) if (!o.key.startsWith("app_")) { val x = r[o.key]
                if (x == null) bad += "${k.lib}: no existe ${o.key}"
                else { (o.values.map { it.first } - x.values.toSet()).forEach { bad += "${o.key}: no admite «$it», sino ${x.values}" }; if (!o.ours && o.def != x.def) bad += "${o.key}: de fábrica es «${x.def}», no «${o.def}»" }
            }
            for ((key, v) in k.options) if (r[key]?.values?.contains(v) != true) bad += "${k.lib}: no admite $key = $v"
        }
        assertEquals("", bad.joinToString("\n"))
    }
    @Test fun estanBienPuestos() {
        val bad = LinkedHashSet<String>()
        for ((c, k, l) in all) {
            val at = "${c.id}/${k.lib}"
            l.groupBy { it.key }.filter { it.value.size > 1 }.forEach { bad += "$at: repetido ${it.key}" }
            l.groupBy { it.tab to it.name }.filter { it.value.size > 1 }.forEach { bad += "$at: dos se llaman ${it.key}" }
            l.forEachIndexed { i, o ->
                if (o.key == BIOS_KEY) return@forEachIndexed // Es un botón.
                if (o.values.size < 2 || o.def !in o.values.map { it.first }) bad += "$at: ${o.key} sin el valor de fábrica"
                if (o.values.map { it.second }.toSet().size != o.values.size) bad += "$at: ${o.key} tiene dos valores con el mismo nombre"
                // El que manda va antes y en la misma pantalla; si no, no se entendería por qué aparece.
                o.needs?.let { (key, v) -> val p = l.take(i).find { it.key == key && it.tab == o.tab }; if (p == null || !p.values.map { it.first }.containsAll(v)) bad += "$at: ${o.key} depende de $key" }
                if (o.reopen && o.fresh) bad += "${o.key}: ¿se retoma la partida o se empieza de nuevo?"
            }
        }
        assertEquals("", bad.joinToString("\n"))
    }
    /** En una pantalla de 640×480 caben el nombre con su valor en una línea y la explicación en dos. En «Panel» hay menos sitio, porque al lado se ve cómo queda. */
    @Test fun caben() {
        val bad = LinkedHashSet<String>()
        for ((_, _, l) in all) for (o in l) {
            if (o.hint.length > 122) bad += "${o.hint.length}: ${o.hint}"
            o.values.maxOf { it.second.length }.let { if (o.name.length + it > if (o.everywhere) 22 else 46) bad += "${o.name}: ${o.name.length} + $it" }
        }
        assertEquals("", bad.joinToString("\n"))
    }
    @Test fun todasTienenDeSobra() {
        // Estos emuladores casi no tienen ajustes propios: se enseñan todos los que hacen algo.
        val few = mapOf("mednafen_ngp" to 8, "handy" to 11, "prosystem" to 10, "mednafen_vb" to 13, "gw" to 6, "uzem" to 7, "freechaf" to 9, "freeintv" to 10, "potator" to 9, "vecx" to 13, "81" to 8)
        for ((c, k, l) in all) if (k.lib != "citra") { l.count { !it.everywhere }.let { n -> assertTrue("${c.id}/${k.lib}: $n", n >= (few[k.lib] ?: 14)) }; assertEquals("${c.id}/${k.lib}", Tab.entries - Tab.GAME - (if (c.id in Keyboard.ALL) emptySet() else setOf(Tab.KEYS)), l.map { it.tab }.distinct().let { t -> (t + Tab.SPEED + Tab.SYSTEM).distinct().sorted() }) }
    }

    private fun temp() = java.nio.file.Files.createTempDirectory("ajustes").toFile()
    private val psp = CONSOLES.first { it.id == "psp" }; private val core = CORES.getValue("psp")
    private val list = optionsOf(psp, core, false, false)
    private fun opt(key: String) = list.first { it.key == key }

    @Test fun cadaJuegoPuedeTenerLosSuyos() {
        val d = temp(); val res = opt("ppsspp_internal_resolution"); val right = opt("app_right")
        // Si no se dice otra cosa, lo que se cambia en un juego no lo nota ningún otro.
        Choices(d, "psp", "ppsspp", "a.iso").run { assertTrue(alone); set(res, "1440x816"); assertTrue(here(res)) }
        assertEquals("960x544", Choices(d, "psp", "ppsspp", "b.iso").value(res)); assertEquals("960x544", Choices(d, "psp", "ppsspp").value(res)); assertFalse(File(d, "psp.txt").exists())
        val a = Choices(d, "psp", "ppsspp", "a.iso"); a.alone = false; a.set(res, "480x272"); a.set(right, "CROSS")
        // La definición, ahora para todos; el joystick derecho, siempre de cada juego.
        Choices(d, "psp", "ppsspp", "b.iso").let { assertEquals("480x272", it.value(res)); assertTrue(it.shared(res)); assertEquals("BUTTONS", it.value(right)); assertTrue(it.alone) }
        val b = Choices(d, "psp", "ppsspp", "b.iso"); b.set(res, "1440x816"); assertTrue(b.here(res)); assertFalse(b.shared(res))
        assertEquals("480x272", Choices(d, "psp", "ppsspp", "a.iso").value(res)); assertEquals("480x272", Choices(d, "psp", "ppsspp").value(res))
        val again = Choices(d, "psp", "ppsspp", "b.iso"); assertTrue(again.alone); assertEquals("1440x816", again.value(res))
        // Al cambiarlo para todos deja de mandar el del juego; si no, parecería que no hace nada.
        again.alone = false; again.set(res, "960x544"); assertEquals("960x544", again.value(res)); assertFalse(again.here(res))
        assertFalse(File(d, "psp/b.iso.txt").exists()); assertFalse(File(d, "psp.txt").exists())
        d.deleteRecursively()
    }
    @Test fun deFabricaSoloEnEsteJuego() {
        val d = temp(); val res = opt("ppsspp_internal_resolution"); val skip = opt("ppsspp_skip_buffer_effects")
        Choices(d, "psp", "ppsspp").set(res, "480x272")
        // Un juego puede volver a lo de fábrica aunque la consola tenga otra cosa, y los demás no se enteran.
        Choices(d, "psp", "ppsspp", "a.iso").run { set(skip, "enabled"); clear(list); assertEquals("960x544", value(res)); assertEquals("disabled", value(skip)) }
        Choices(d, "psp", "ppsspp", "a.iso").run { assertEquals("960x544", value(res)); assertFalse(shared(res)) }
        assertEquals("480x272", Choices(d, "psp", "ppsspp", "b.iso").value(res))
        Choices(d, "psp", "ppsspp", "b.iso").run { alone = false; clear(list) }; assertFalse(File(d, "psp.txt").exists())
        // La BIOS se pone para toda la consola aunque se haga desde un juego.
        Board(Choices(d, "psp", "ppsspp", "a.iso"), list, true).run { put(skip, "enabled"); assertTrue(alone) }
        assertEquals("enabled", Choices(d, "psp", "ppsspp", "b.iso").value(skip)); d.deleteRecursively()
    }
    @Test fun valoresQueYaNoExisten() {
        val d = temp(); File(d, "psp.txt").writeText("ppsspp.ppsspp_internal_resolution=9999\nruido\n")
        assertEquals("960x544", Choices(d, "psp", "ppsspp").value(opt("ppsspp_internal_resolution"))); d.deleteRecursively()
    }
    @Test fun vuelveAtrasSiElJuegoSeCierra() {
        val d = temp(); val res = opt("ppsspp_internal_resolution"); val skip = opt("ppsspp_skip_buffer_effects")
        Choices(d, "psp", "ppsspp", "a.iso").run { alone = false; set(res, "480x272"); assertTrue(untested); works(); assertFalse(untested) }
        Choices(d, "psp", "ppsspp", "a.iso").run { alone = false; set(res, "1440x816"); set(skip, "enabled"); alone = true; set(res, "1920x1088") }
        assertTrue(Choices.undo(d, "psp", "a.iso"))
        Choices(d, "psp", "ppsspp", "a.iso").run { assertEquals("480x272", value(res)); assertEquals("disabled", value(skip)); assertFalse(here(res)); assertFalse(untested) }
        assertFalse(Choices.undo(d, "psp", "a.iso")); d.deleteRecursively()
    }
    @Test fun loDeAntesNoSePierde() {
        val d = File(temp(), "ajustes"); val old = mapOf("filter_nes" to 2, "filter_psp" to 0, "fill_nes" to true, "fill_gb" to false, "swap" to true, "sharp_psp" to 2, "screens" to 2, "screens_3ds" to 1, "pad_Un juego_raro.iso" to 1, "right_psp_Otro_juego.iso" to 1, "alt_arcade_x.zip" to true, "disc_ps1/x.1" to 1)
        var asked = 0
        repeat(2) { Choices.migrate(d) { asked++; java.lang.reflect.Proxy.newProxyInstance(javaClass.classLoader, arrayOf(android.content.SharedPreferences::class.java)) { _, _, _ -> old } as android.content.SharedPreferences } }
        assertEquals(1, asked)
        fun read(c: String, game: String? = null, lib: String = CORES.getValue(c).lib): (String) -> String { val k = CORES.getValue(c); val l = optionsOf(CONSOLES.first { it.id == c }, k, true, true); val x = Choices(d, c, lib, game); return { key -> x.value(l.first { it.key == key }) } }
        read("nes").let { assertEquals("crt", it("app_filter")); assertEquals("fill", it("app_size")); assertEquals("yes", it("app_swap")) }
        read("gb").let { assertEquals("keep", it("app_size")); assertEquals("sharp", it("app_filter")) }
        read("psp").let { assertEquals("sharp", it("app_filter")); assertEquals("1440x816", it("ppsspp_internal_resolution")); assertEquals("BUTTONS", it("app_right")) }
        assertEquals("CROSS", read("psp", "Otro_juego.iso")("app_right")); assertEquals("hybrid-top", read("nds")("melonds_screen_layout1"))
        assertEquals("sideways", read("gc", "Un juego_raro.iso")("dolphin_wiimote_default_device")); assertEquals("nunchuk", read("gc")("dolphin_wiimote_default_device"))
        d.parentFile!!.deleteRecursively()
    }

    @Test fun botones() {
        val d = temp(); val seen = ArrayList<String>(); val b = Board(Choices(d, "psp", "ppsspp", "a.iso"), list, true) { seen += it.key }
        assertEquals(Tab.GAME, b.tab); b.press(Key.R); assertEquals(Tab.PICTURE, b.tab); b.press(Key.L); b.press(Key.L); assertEquals(Tab.PANEL, b.tab); b.press(Key.L); assertEquals(Tab.SYSTEM, b.tab); repeat(3) { b.press(Key.R) }
        // Con A sale la lista entera, y lo que se elige se aplica.
        assertEquals("ppsspp_internal_resolution", b.current!!.key); b.press(Key.A); assertEquals(1, b.pick); b.tall = 2
        b.press(Key.RIGHT); assertEquals(3, b.pick); b.press(Key.RIGHT); assertEquals(3, b.pick); b.press(Key.LEFT); assertEquals(1, b.pick); b.press(Key.DOWN); b.press(Key.A)
        assertEquals(-1, b.pick); assertEquals("1440x816", b.value(b.current!!)); assertEquals(listOf("ppsspp_internal_resolution"), seen)
        b.press(Key.X); assertEquals("960x544", b.value(b.current!!)); assertEquals(2, seen.size)
        // Los que dependen de otro salen solo cuando hacen falta.
        assertFalse(b.rows.any { it.key == "ppsspp_texture_scaling_type" }); while (b.current!!.key != "ppsspp_texture_scaling_level") b.press(Key.DOWN); b.press(Key.RIGHT)
        assertTrue(b.rows.any { it.key == "ppsspp_texture_scaling_type" })
        // B cierra la lista y, si no hay, el menú: eso es cosa de quien lo enseña.
        b.press(Key.A); assertTrue(b.press(Key.B)); assertEquals(-1, b.pick); assertFalse(b.press(Key.B))
        // Al volver a abrirlo tras cambiar algo, sigue en el mismo sitio; si no se ha tocado nada, por el principio.
        b.open(); assertEquals(Tab.PICTURE, b.tab); b.open(); assertEquals(Tab.GAME, b.tab)
        // Volver a lo de fábrica pregunta antes.
        b.show(Tab.SYSTEM); b.press(Key.UP); assertEquals("app_reset", b.current!!.key); b.press(Key.RIGHT); b.press(Key.A); assertEquals(0, b.pick); b.press(Key.DOWN); seen.clear(); b.press(Key.A)
        assertEquals(listOf("ppsspp_texture_scaling_level"), seen); assertFalse(File(d, "psp/a.iso.txt").exists()); assertFalse(File(d, "psp.txt").exists())
        d.deleteRecursively()
    }
    @Test fun soloLoQueElEmuladorConoce() {
        val d = temp(); val b = Board(Choices(d, "psp", "ppsspp", "a.iso"), list, true); b.show(Tab.PICTURE)
        b.limit(mapOf("ppsspp_internal_resolution" to setOf("480x272", "960x544"), "ppsspp_texture_filtering" to setOf("Auto")))
        assertEquals(listOf("ppsspp_internal_resolution", "app_filter", "app_size"), b.rows.map { it.key }); assertEquals(2, b.rows[0].values.size); d.deleteRecursively()
    }
    /** Lo que necesita algo que nuestra app no le da al emulador: saldría en el menú y no haría nada. */
    @Test fun nadaQueNoHagaNada() {
        val dead = listOf("mgba_frameskip" to "auto", "genesis_plus_gx_frameskip" to "auto", "fbneo-frameskip-type" to "Auto", "virtualjaguar_frameskip" to "auto", "wswan_frameskip" to "auto", "handy_frameskip" to "auto",
            "dolphin_call_back_audio_method" to "2", "citra_enable_motion" to "enabled", "melonds_mic_input" to "microphone")
        assertEquals(emptyList<String>(), dead.filter { (k, v) -> all.any { (_, _, l) -> l.any { o -> o.key == k && o.values.any { it.first == v } } } }.map { it.first })
    }
    /** Los que saben saltar imágenes solo cuando hace falta lo hacen de fábrica. Y hay que decírselo siempre, porque de los suyos vienen sin ello. */
    @Test fun saltarSoloSiHaceFalta() {
        for ((id, k) in listOf("s32x" to "picodrive_frameskip", "arcade" to "mame2003-plus_frameskip")) {
            val o = all.first { (c, _, l) -> c.id == id && l.any { it.key == k } }.third.first { it.key == k }
            assertEquals("auto", o.def); assertTrue(o.ours); assertEquals(listOf("Cuando haga falta", "Nunca"), o.values.take(2).map { it.second })
        }
    }
    @Test fun formaDelJoystick() {
        assertEquals(.3f to -.4f, shaped(.3f, -.4f, 0f, 1f)); assertEquals(0f to 0f, shaped(.1f, .1f, .2f, 1f))
        shaped(1f, 0f, .2f, 1f).let { assertEquals(1f, it.first, .001f) }; shaped(.6f, 0f, .2f, 1f).let { assertEquals(.5f, it.first, .001f) }
        shaped(.8f, 0f, 0f, 1.5f).let { assertEquals(1f, it.first, .001f) }; shaped(1f, 1f, 0f, 1.5f).let { assertEquals(1f, it.first, .001f); assertEquals(1f, it.second, .001f) }
        shaped(0f, 0f, 0f, 1.5f).let { assertEquals(0f to 0f, it) }
    }
}
