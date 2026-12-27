package app.cartucho

/** Las pantallas del menú de un juego, que se pasan con L1 y R1. La primera, la de la partida, no sale fuera del juego. */
enum class Tab(val title: String) { GAME("Partida"), PICTURE("Imagen"), SPEED("Velocidad"), SOUND("Sonido"), PAD("Mando"), KEYS("Teclas"), SYSTEM("Consola"), PANEL("Panel") }

/**
 * Un ajuste. Los que empiezan por "app_" los aplica Inmedroid; los demás son del emulador, con sus nombres y valores exactos.
 * [values] son sus valores y cómo se llaman en pantalla; [def], el de fábrica.
 */
class Opt(
    val key: String, val tab: Tab, val name: String, val hint: String, val values: List<Pair<String, String>>, val def: String,
    /** El emulador solo lo mira al abrir el juego: para aplicarlo hay que abrirlo otra vez. */
    val reopen: Boolean = false,
    /** Lo lee el propio juego al arrancar, como el idioma: hasta que no se empieza de nuevo, no se nota. */
    val fresh: Boolean = false,
    /** Lo que traemos de fábrica no es lo que trae el emulador, así que hay que decírselo siempre. */
    val ours: Boolean = false,
    /** Depende del juego y no de la consola: se guarda siempre para cada uno. */
    val own: Boolean = false,
    /** Solo sirve si otro ajuste tiene uno de estos valores. */
    val needs: Pair<String, List<String>>? = null,
    /** Solo sale en los juegos de Wii. */
    val wii: Boolean = false,
    /** Es de Inmedroid y no de una consola: lo que se elige vale en todas. */
    val everywhere: Boolean = false,
) {
    fun label(v: String) = values.firstOrNull { it.first == v }?.second ?: v
}

/** Aquí se escriben los ajustes de un emulador, pantalla a pantalla. Los valores van como "valor=Nombre", o solo "valor" si se llaman igual. */
class Sheet(private val prefix: String = "") {
    val all = ArrayList<Opt>()
    private var tab = Tab.PICTURE
    fun picture(f: Sheet.() -> Unit) = on(Tab.PICTURE, f)
    fun speed(f: Sheet.() -> Unit) = on(Tab.SPEED, f)
    fun sound(f: Sheet.() -> Unit) = on(Tab.SOUND, f)
    fun pad(f: Sheet.() -> Unit) = on(Tab.PAD, f)
    fun keys(f: Sheet.() -> Unit) = on(Tab.KEYS, f)
    fun system(f: Sheet.() -> Unit) = on(Tab.SYSTEM, f)
    fun panel(f: Sheet.() -> Unit) = on(Tab.PANEL, f)
    private fun on(t: Tab, f: Sheet.() -> Unit) { tab = t; f() }

    fun pick(key: String, name: String, hint: String, def: String, values: List<String>, reopen: Boolean = false, fresh: Boolean = false, ours: Boolean = false, own: Boolean = false, needs: Pair<String, List<String>>? = null, wii: Boolean = false) {
        all += Opt(full(key), tab, name, hint, values.map { it.substringBefore('=') to it.substringAfter('=').replace(PERCENT, "$1 %") }, def, reopen, fresh, ours, own, needs?.let { full(it.first) to it.second }, wii, tab == Tab.PANEL)
    }
    fun pick(key: String, name: String, hint: String, def: String, vararg values: String, reopen: Boolean = false, fresh: Boolean = false, ours: Boolean = false, own: Boolean = false, needs: Pair<String, List<String>>? = null, wii: Boolean = false) =
        pick(key, name, hint, def, values.toList(), reopen, fresh, ours, own, needs, wii)

    /** Sí o no. */
    fun flag(key: String, name: String, hint: String, on: Boolean, reopen: Boolean = false, fresh: Boolean = false, ours: Boolean = false, yes: String = "enabled", no: String = "disabled", needs: Pair<String, List<String>>? = null, wii: Boolean = false) =
        pick(key, name, hint, if (on) yes else no, listOf("$no=No", "$yes=Sí"), reopen, fresh, ours, false, needs, wii)

    /** Saltar imágenes solo si la consola no llega. El emulador se entera por el Puente de cuáles no se van a ver, así que no quita ninguna que hiciera falta. */
    fun spare(key: String, auto: String, never: String, vararg more: String) =
        pick(key, "Saltar imágenes", "Si la consola no llega, dibuja menos imágenes para que el juego no vaya lento.", auto, listOf("$auto=Cuando haga falta", "$never=Nunca") + more, ours = true)

    private fun full(k: String) = if (k.startsWith("app_")) k else prefix + k
}

/** Números seguidos, con [end] detrás al enseñarlos: 0=No, 5=5 %, 10=10 %… */
private fun steps(r: IntProgression, end: String = "", zero: String? = null) = r.map { n -> "$n=" + if (n == 0 && zero != null) zero else "$n$end" }

private val PERCENT = Regex("(\\d)%")
private const val REGIONS = "Región"
private const val COST = "Pide más a la consola"

/** Los ajustes que tienen todas las consolas, porque los aplica la propia app. [shakes]: la consola puede vibrar. */
private fun Sheet.common(c: Console, k: Core, shakes: Boolean) {
    picture {
        // Las consolas en 3D y las de pantalla grande se ven mejor suavizadas; las de píxeles, nítidas.
        pick("app_filter", "Filtro", "Cómo se amplía el juego. «Realzada» repasa los bordes y «TV antigua» añade las líneas de las teles de tubo.",
            if (k.link || c.id == "n64" || c.id == "ps1") "soft" else "sharp", "sharp=Nítida", "soft=Suave", "edge=Realzada", "crt=TV antigua", "lcd=Pantalla LCD")
        if (k.ratio > 0) pick("app_size", "Tamaño", "«Original» respeta la forma de la imagen. «Llenar la pantalla» la estira para que no queden franjas negras.", "keep", "keep=Original", "fill=Llenar la pantalla")
    }
    sound {
        flag("app_sound", "Sonido del juego", "Apágalo para jugar en silencio sin tocar el volumen de la consola.", true, yes = "yes", no = "no")
        pick("app_audio", "Retraso del sonido", "«Corto» hace que suene antes; si oyes cortes, elige «Seguro».", "auto", "auto=Automático", "short=Corto", "safe=Seguro", reopen = true)
    }
    pad {
        pick("app_swap", "Botones A/B y X/Y", "Cámbialos si en tu mando están al revés que en la consola original.", "no", "no=Normales", "yes=Cambiados")
        pick("app_shoulders", "L1/R1 y L2/R2", "Cambia los botones de arriba por los de detrás. Va bien si los gatillos te resultan incómodos.", "no", "no=Normales", "yes=Cambiados")
        pick("app_turbo", "Botón automático", "Mientras lo mantienes pulsado, se aprieta solo muchas veces por segundo. Va bien en juegos de disparos.", "none", "none=Ninguno", "a=A", "b=B", "x=X", "y=Y", "l1=L1", "r1=R1", own = true)
        if (k.analog) {
            pick("app_left", "Joystick izquierdo", "«También cruceta» sirve para los juegos que no hacían caso al joystick.",
                if (c.id == "a26") "both" else "stick", // En Atari 2600 solo lo miran los juegos de rueda.
                "stick=Normal", "both=También cruceta")
            pick("app_dead", "Zona muerta", "Cuánto hay que mover el joystick para que cuente. Súbelo si el personaje se mueve solo.", "0", steps(0..30 step 5, " %", "Ninguna"))
            pick("app_force", "Fuerza del joystick", "Súbela si, con el joystick a tope, el personaje no llega a correr.", "100", steps(80..150 step 10, " %"))
        }
        if (k.right.size > 1) pick("app_right", "Joystick derecho", "Esta consola no lo tenía. Puede apretar por ti los botones con los que muchos juegos mueven la cámara.",
            k.right[0].name, k.right.map { it.name + "=" + when (it) { Right.BUTTONS -> if (c.id == "psp") "Como △ ✕ □ ○" else "Como A B X Y"; Right.CROSS -> "Como la cruceta"; else -> "Sin usar" } }, own = true)
        if (k.mouse) pick("app_mouse", "Velocidad del ratón", "Lo mueve el joystick derecho, y sus dos botones son L2 y R2.", "8", "4=Lenta", "8=Normal", "12=Rápida", "18=Muy rápida")
        if (k.rumble && shakes) flag("app_rumble", "Vibración", "La consola vibra cuando lo pide el juego." + when (c.id) { "n64" -> " Elige también «Vibración» en el accesorio del mando."; "nds" -> " Pon también la vibración en el hueco de Game Boy."; else -> "" }, true, yes = "yes", no = "no")
    }
}

/** El panel de datos: qué sale y cómo. [gone]: lo que esta consola no deja leer. */
private fun Sheet.data(gone: Set<Datum>) = panel {
    val on = "app_panel" to listOf("yes")
    flag("app_panel", "Panel de datos", "Enseña encima del juego cómo va la consola: fluidez, temperatura, procesador…", false, yes = "yes", no = "no")
    pick("app_p_keys", "Atajo", "Para ponerlo y quitarlo jugando, sin abrir el menú: mantén Select y pulsa el otro.", "r1", "r1=Select y R1", "l1=Select y L1", "none=Ninguno")
    pick("app_p_place", "Sitio", "La esquina en la que sale.", "tl", "tl=Arriba, izquierda", "tr=Arriba, derecha", "bl=Abajo, izquierda", "br=Abajo, derecha", needs = on)
    pick("app_p_form", "Forma", "«En línea» tapa menos el juego si pones pocos datos.", "column", "column=En columna", "line=En línea", needs = on)
    pick("app_p_scale", "Tamaño", "El de las letras.", "medium", "small=Pequeño", "medium=Mediano", "big=Grande", needs = on)
    pick("app_p_back", "Fondo", "Lo oscuro que es por detrás de las letras.", "soft", "none=Sin fondo", "soft=Suave", "dark=Oscuro", needs = on)
    pick("app_p_tone", "Colores", "«Según cómo vaya»: verde si va bien, amarillo si va justo y rojo si va mal.", "auto", "auto=Según cómo vaya", "white=Blanco", "console=De la consola", needs = on)
    // Si no se puede saber la del procesador, sale la de la batería, que es la que se puede leer siempre.
    Datum.entries.filter { it !in gone }.forEach { d -> flag(d.key, d.title, d.hint, d.on || d == Datum.WARM && Datum.HEAT in gone, yes = "yes", no = "no", needs = on) }
}

/**
 * Todos los ajustes de una consola con uno de sus emuladores. [wide]: la pantalla es apaisada y caben dos imágenes, una al lado de otra.
 * Solo se prepara el que se va a usar.
 */
fun optionsOf(c: Console, k: Core, wide: Boolean, shakes: Boolean, gone: Set<Datum> = emptySet()): List<Opt> = Sheet(PREFIXES[k.lib].orEmpty()).apply {
    BIOS[c.id]?.let { system { pick(BIOS_KEY, "Instalar BIOS", it.about, "", "=") } }
    when (k.lib) {
        "nestopia" -> nes(); "gambatte" -> gameBoy(c.id == "gbc"); "mgba" -> advance(); "snes9x" -> superNintendo(); "genesis_plus_gx" -> sega(c.id); "picodrive" -> mega32()
        "mednafen_pce" -> pcEngine(c.id == "pcecd"); "neocd" -> neoGeoCd(); "yabasanshiro" -> saturn(); "opera" -> threeDo(); "mednafen_ngp" -> neoGeoPocket(); "mednafen_wswan" -> wonderSwan(); "stella" -> atari2600(); "a5200" -> atari5200(); "prosystem" -> atari7800(); "handy" -> lynx()
        "virtualjaguar" -> jaguar(); "pokemini" -> pokemonMini(); "potator" -> supervision(); "vecx" -> vectrex(); "o2em" -> odyssey2(); "freeintv" -> intellivision(); "freechaf" -> channelF(); "gearcoleco" -> colecoVision() // Los de Game & Watch y Uzebox no tienen ninguno.
        "fbneo" -> fbneo(); "mame2003_plus" -> mame(); "mednafen_vb" -> virtualBoy(); "mupen64plus_next_gles3" -> nintendo64(); "pcsx_rearmed" -> playStation()
        "ppsspp" -> psp(); "flycast" -> dreamcast(c.id == "naomi"); "dolphin" -> gameCube(); "armsx2" -> playStation2(); "fuse" -> spectrum(); "81" -> zx81(); "cap32" -> amstrad(); "vice_x64" -> commodore64(); "bluemsx" -> msx(); "puae" -> amiga(); "px68k" -> x68000(); "azahar" -> nintendo3ds(wide); "citra" -> citra(wide); "melondsds" -> nintendoDs(wide)
    }
    Keyboard.ALL[c.id]?.let(::keyboard); common(c, k, shakes); data(gone)
}.all.sortedBy { it.tab } // Las propias del emulador quedan delante de las de la app, que son las mismas en todas.

fun optionsOf(c: Console, k: Core, ctx: android.content.Context) = optionsOf(c, k, ctx.resources.displayMetrics.run { widthPixels > heightPixels * 1.5f }, ctx.getSystemService(android.os.Vibrator::class.java)?.hasVibrator() == true, Gauges.gone(ctx))

/** No es un ajuste, sino un botón: abre el selector de archivos. */
internal const val BIOS_KEY = "app_bios"

/** Cómo empiezan los ajustes de cada emulador. */
internal val PREFIXES = mapOf("nestopia" to "nestopia_", "gambatte" to "gambatte_", "mgba" to "mgba_", "snes9x" to "snes9x_", "genesis_plus_gx" to "genesis_plus_gx_", "fbneo" to "fbneo-",
    "mame2003_plus" to "mame2003-plus_", "mednafen_vb" to "vb_", "mupen64plus_next_gles3" to "mupen64plus-", "pcsx_rearmed" to "pcsx_rearmed_", "ppsspp" to "ppsspp_", "flycast" to "reicast_",
    "dolphin" to "dolphin_", "armsx2" to "armsx2_", "azahar" to "citra_", "citra" to "citra_", "melondsds" to "melonds_", "picodrive" to "picodrive_", "mednafen_pce" to "pce_", "mednafen_ngp" to "ngp_", "mednafen_wswan" to "wswan_",
    "stella" to "stella_", "a5200" to "a5200_", "prosystem" to "prosystem_", "handy" to "handy_", "neocd" to "neocd_", "yabasanshiro" to "yabasanshiro_", "opera" to "opera_",
    "virtualjaguar" to "virtualjaguar_", "pokemini" to "pokemini_", "potator" to "potator_", "vecx" to "vecx_", "o2em" to "o2em_", "freechaf" to "freechaf_", "gearcoleco" to "gearcoleco_",
    "fuse" to "fuse_", "81" to "81_", "cap32" to "cap32_", "vice_x64" to "vice_", "bluemsx" to "bluemsx_", "puae" to "puae_", "px68k" to "px68k_")

// ---- Consolas clásicas ----

private fun Sheet.nes() {
    picture {
        pick("palette", "Colores", "La NES no tenía unos colores fijos: dependían del televisor. Aquí eliges los que más te gusten.", "royaltea", "royaltea=Equilibrados", "smoothv2-fbx=Suaves", "consumer=TV de casa", "canonical=Clásicos", "alternative=Alternativos",
            "rgb=Vivos (RGB)", "pal=TV europea", "pvm-style-d93-fbx=Monitor de estudio", "nes-classic-fbx-fs=NES Mini", "wii-vc=Consola virtual de Wii", "digital-prime-fbx=Digitales", "composite-direct-fbx=Cable compuesto", "raw=Sin tratar")
        pick("blargg_ntsc_filter", "Cable de la tele", "Imita cómo se veía según el cable. «Ninguno» deja los píxeles limpios.", "composite", "disabled=Ninguno", "composite=Compuesto", "svideo=S-Video", "rgb=RGB", "monochrome=Blanco y negro")
        flag("nospritelimit", "Quitar parpadeos", "La NES solo podía dibujar 8 figuras por línea, y las demás parpadeaban. Así se ven todas.", false)
        pick("overscan_v_top", "Recortar por arriba", "Quita líneas del borde de arriba, donde algunos juegos enseñan basura.", "8", steps(0..24 step 4, " líneas", "Nada"))
        pick("overscan_v_bottom", "Recortar por abajo", "Quita líneas del borde de abajo.", "8", steps(0..24 step 4, " líneas", "Nada"))
        pick("overscan_h_left", "Recortar izquierda", "Quita la franja de color que algunos juegos dejan a la izquierda.", "0", steps(0..16 step 4, " puntos", "Nada"))
        pick("overscan_h_right", "Recortar derecha", "Quita la franja de color que algunos juegos dejan a la derecha.", "0", steps(0..16 step 4, " puntos", "Nada"))
        pick("aspect", "Forma de la imagen", "En la NES los píxeles no eran cuadrados: «Automática» lo tiene en cuenta.", "auto", "auto=Automática", "4:3=4:3", "ntsc=TV americana", "pal=TV europea", "uncorrected=Píxeles cuadrados", reopen = true)
    }
    sound {
        flag("audio_filter", "Sonido más suave", "Quita los agudos que molestan, como hacía el altavoz de la tele.", false)
        flag("dmc_pop_reducer", "Quitar chasquidos", "Reduce los golpes que se oyen en algunos juegos al sonar voces o tambores.", false)
    }
    pad {
        flag("button_shift", "Girar los botones", "B y A pasan a estar donde están A y X. Va mejor en algunos mandos.", false)
        pick("select_adapter", "Más de 2 jugadores", "El adaptador para cuatro mandos. «Automático» lo pone en los juegos que lo usan.", "auto", "auto=Automático", "ntsc=Americano", "famicom=Japonés")
    }
    system {
        pick("force_system", REGIONS, "Cámbiala solo si el juego va demasiado deprisa o despacio.", "auto", "auto=Automática", "ntsc=América", "pal=Europa", "famicom=Japón", "dendy=Rusia (Dendy)", reopen = true)
        flag("fds_auto_insert", "Disco automático", "En los juegos de disco de Famicom, pone solo la primera cara.", true)
        pick("ram_power_state", "Memoria al encender", "Algún juego raro solo arranca con otro valor. Déjalo si todo va bien.", "0x00", "0x00=Vacía", "0xFF=Llena", "random=Al azar", fresh = true)
    }
}

private fun Sheet.gameBoy(color: Boolean) {
    val tint = listOf("GB - DMG=Verde original", "GB - Pocket=Game Boy Pocket", "GB - Light=Game Boy Light", "GBC - Grayscale=Grises", "GBC - Blue=Azul", "GBC - Dark Blue=Azul oscuro", "GBC - Red=Rojo", "GBC - Orange=Naranja", "GBC - Yellow=Amarillo",
        "GBC - Green=Verde", "GBC - Dark Green=Verde oscuro", "GBC - Brown=Marrón", "GBC - Dark Brown=Marrón oscuro", "GBC - Pastel Mix=Pastel", "GBC - Inverted=Invertidos", "SGB - 1A=Super Game Boy 1", "SGB - 2A=Super Game Boy 2", "SGB - 3A=Super Game Boy 3", "SGB - 4A=Super Game Boy 4")
    picture {
        if (!color) {
            pick("gb_colorization", "Poner color", "Da color a los juegos en blanco y negro. «Automático» usa el que Nintendo pensó para cada juego.", "disabled", "disabled=No", "auto=Automático", "GBC=Game Boy Color", "SGB=Super Game Boy", "internal=El que yo elija")
            pick("gb_internal_palette", "Qué color", "El color de toda la imagen.", "GB - DMG", tint, needs = "gb_colorization" to listOf("internal"))
        }
        pick("mix_frames", "Mezclar imágenes", "La pantalla de la Game Boy era lenta, y los juegos la usaban para hacer transparencias. Quita parpadeos.", "disabled", "disabled=No", "mix=Sencillo", "lcd_ghosting_fast=Estela rápida", "lcd_ghosting=Estela fiel")
        pick("gbc_color_correction", "Colores de la época", "Los apaga un poco, como se veían en la pantalla original.", "GBC only", "disabled=No", "GBC only=Solo en Color", "always=Siempre")
        pick("gbc_color_correction_mode", "Cómo corregirlos", "«Rápido» gasta menos y se ve casi igual.", "accurate", "accurate=Fiel", "fast=Rápido", needs = "gbc_color_correction" to listOf("GBC only", "always"))
        pick("gbc_frontlight_position", "Luz de la pantalla", "La Game Boy Color no tenía luz: dependía de dónde le daba.", "central", "central=De frente", "above screen=Desde arriba", "below screen=Desde abajo", needs = "gbc_color_correction_mode" to listOf("accurate"))
        pick("dark_filter_level", "Oscurecer", "Baja el brillo de los blancos, para jugar a oscuras.", "0", steps(0..50 step 10, " %", "No"))
    }
    sound { pick("audio_resampler", "Calidad del sonido", "«Rápida» gasta menos batería.", "sinc", "sinc=Alta", "cc=Rápida") }
    pad { pick("rumble_level", "Fuerza al vibrar", "Solo en los juegos que vibraban, como Pokémon Pinball.", "10", steps(0..10 step 2, "", "Nada")) }
    system {
        pick("gb_hwmode", "Qué consola imitar", "Algunos juegos cambian según la consola: en una Advance desbloquean cosas.", "Auto", "Auto=Automática", "GB=Game Boy", "GBC=Game Boy Color", "GBA=Game Boy Advance", fresh = true)
        flag("gb_bootloader", "Animación de inicio", "Enseña el logo de Nintendo al encender, si tienes el archivo de la consola.", true, fresh = true)
    }
}

private fun Sheet.advance() {
    picture {
        pick("color_correction", "Colores de la época", "Los apaga un poco, como se veían en la pantalla original.", "OFF", "OFF=No", "GBA=Game Boy Advance", "GBC=Game Boy Color", "Auto=Automático")
        pick("interframe_blending", "Mezclar imágenes", "Quita el parpadeo de los juegos que lo usaban para hacer transparencias.", "OFF", "OFF=No", "mix=Sencillo", "mix_smart=Solo si parpadea", "lcd_ghosting_fast=Estela rápida", "lcd_ghosting=Estela fiel")
    }
    speed {
        pick("frameskip", "Saltar imágenes", "Dibuja menos imágenes para ir más ligero.", "disabled", "disabled=No", "fixed_interval=Sí")
        pick("frameskip_interval", "Cuántas saltar", "Imágenes que se saltan por cada una que se ve.", "1", steps(1..5), ours = true, needs = "frameskip" to listOf("fixed_interval"))
        pick("idle_optimization", "Ahorrar esfuerzo", "Se salta los ratos en que el juego solo espera.", "Remove Known", "Remove Known=En los conocidos", "Detect and Remove=En todos", "Don't Remove=Nunca")
    }
    sound {
        flag("audio_low_pass_filter", "Sonido más suave", "Quita el siseo típico de la Advance.", false)
        pick("audio_low_pass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..95 step 5, " %").filterIndexed { i, _ -> i % 2 == 0 }, needs = "audio_low_pass_filter" to listOf("enabled"))
    }
    pad {
        pick("solar_sensor_level", "Sol", "Para los juegos de Boktai, que medían la luz del sol.", "0", steps(0..10 step 1, "", "De noche"))
        flag("force_gbp", "Vibrar siempre", "Activa la vibración que algunos juegos tenían con el Game Boy Player.", false, yes = "ON", no = "OFF", reopen = true)
    }
    system {
        flag("use_bios", "Usar la BIOS", "Si la has instalado, los juegos se comportan igual que en la consola.", true, yes = "ON", no = "OFF", fresh = true)
        flag("skip_bios", "Saltar el logo", "Entra directo al juego.", false, yes = "ON", no = "OFF", fresh = true)
    }
}

private fun Sheet.superNintendo() {
    picture {
        pick("mode7_hires", "Suelo en alta definición", "Afina los suelos que giran, como en Super Mario Kart o F-Zero. $COST.", "disabled", "disabled=No", "2x=Doble", "4x=Cuádruple", "2x_hv=Doble completo", "4x_hv=Cuádruple completo")
        pick("mode7_hires_bilinear", "Suavizar ese suelo", "Quita el efecto de escalera.", "disabled", "disabled=No", "stable=Estable", "smooth=Suave", needs = "mode7_hires" to listOf("2x", "4x", "2x_hv", "4x_hv"))
        pick("blargg", "Cable de la tele", "Imita cómo se veía según el cable.", "disabled", "disabled=Ninguno", "rf=Antena", "composite=Compuesto", "s-video=S-Video", "rgb=RGB", "monochrome=Blanco y negro")
        pick("hires_blend", "Transparencias", "Arregla el agua y los cristales de juegos como Kirby o Jurassic Park.", "disabled", "disabled=Sin tocar", "merge=Mezclar", "blur=Difuminar")
        pick("overscan", "Recortar bordes", "Quita las franjas negras de arriba y abajo.", "enabled", "disabled=No", "enabled=8 líneas", "12_pixels=12 líneas", "16_pixels=16 líneas", "auto=Automático")
        pick("aspect", "Forma de la imagen", "En la Super Nintendo los píxeles no eran cuadrados.", "4:3", "4:3=4:3", "uncorrected=Píxeles cuadrados", "auto=Según la región", "ntsc=TV americana", "pal=TV europea")
        flag("reduce_sprite_flicker", "Quitar parpadeos", "Dibuja más figuras a la vez. En algún juego puede dar fallos.", false)
    }
    speed {
        pick("overclock_cycles", "Quitar lentitud", "Hace más rápida la consola para que no se frene con muchos enemigos. «Máximo» puede colgar algún juego.", "disabled", "disabled=No", "light=Un poco", "compatible=Bastante", "max=Máximo")
        pick("overclock_superfx", "Chip Super FX", "Lo usan Star Fox y Yoshi's Island. Con más, van más fluidos.", "100%", "50%", "80%", "100%=Normal", "150%", "200%", "250%", "300%", "400%", "500%")
    }
    sound {
        pick("audio_interpolation", "Calidad del sonido", "Cómo se rellenan los sonidos. «Original» es la de la consola.", "gaussian", "gaussian=Original", "cubic=Más clara", "sinc=La más clara", "linear=Sencilla", "none=Ninguna")
        flag("msu1_enhanced_audio", "Música MSU-1", "La música con calidad de CD de los juegos modificados que la llevan.", true)
    }
    system { pick("region", REGIONS, "Cámbiala si el juego dice que no es de tu zona.", "auto", "auto=Automática", "ntsc=América y Japón", "pal=Europa", reopen = true) }
}

private fun Sheet.sega(id: String) {
    val cd = id == "mcd"; val mega = cd || id == "md"
    picture {
        if (id == "gg") {
            flag("lcd_filter", "Estela de la pantalla", "Imita la pantalla lenta de la Game Gear. Quita parpadeos.", false)
            flag("gg_extra", "Imagen ampliada", "Enseña más zona del juego. Los bordes pueden tener basura.", false)
        } else pick("blargg_ntsc_filter", "Cable de la tele", "Imita cómo se veía según el cable." + if (id == "md") " En Sonic hace transparentes las cascadas." else "", "disabled", "disabled=Ninguno", "composite=Compuesto", "svideo=S-Video", "rgb=RGB", "monochrome=Blanco y negro")
        if (id != "sg") flag("no_sprite_limit", "Quitar parpadeos", "La consola solo podía dibujar unas pocas figuras por línea. Así se ven todas.", false)
        if (id == "sms") pick("left_border", "Quitar borde lateral", "Muchos juegos de Master System dejan una franja a la izquierda.", "disabled", "disabled=No", "left border=El izquierdo", "left & right borders=Los dos")
        if (mega) pick("render", "Partidas a dobles", "Cómo se ve el modo de dos jugadores de juegos como Sonic 2.", "single field", "single field=Sin parpadeo", "double field=Más definida")
        if (id != "gg") pick("overscan", "Bordes", "Enseña el marco de color que la tele tapaba.", "disabled", "disabled=Sin bordes", "top/bottom=Arriba y abajo", "left/right=A los lados", "full=Todos")
        pick("aspect_ratio", "Forma de la imagen", "En estas consolas los píxeles no eran cuadrados.", "auto", "auto=Automática", "NTSC PAR=TV americana", "PAL PAR=TV europea", "4:3=4:3", "Uncorrected=Píxeles cuadrados")
    }
    if (cd) speed { pick("cd_latency", "Tiempos de carga", "Los de la consola son los más seguros: algún vídeo se corta con los cortos.", "enabled", "enabled=Los de la consola", "disabled=Más cortos") }
    sound {
        if (cd) {
            pick("cdda_volume", "Volumen del disco", "Sube o baja la música que va grabada en el CD.", "100", steps(0..100 step 10, " %", "Nada"))
            pick("pcm_volume", "Volumen de las voces", "Sube o baja los sonidos del chip que llevaba el Mega-CD: voces, explosiones…", "100", steps(0..100 step 10, " %", "Nada"))
        }
        if (mega) {
            pick("ym2612", "Chip de sonido", "Cada Mega Drive sonaba distinta. Los «exactos» gastan más.", "mame (ym2612)", "mame (ym2612)=Primera Mega Drive", "mame (asic ym3438)=Mega Drive 2", "mame (enhanced ym3438)=Mejorado", "nuked (ym2612)=Primera, exacto", "nuked (ym3438)=Segunda, exacto")
            pick("fm_preamp", "Volumen de la música", "Sube o baja la música respecto a los efectos.", "100", steps(0..200 step 20, " %", "Nada"))
        }
        if (id == "sms") pick("ym2413", "Música mejorada", "El sonido FM de la Master System japonesa. Mucho mejor en los juegos que lo usan.", "auto", "auto=Automática", "enabled=Siempre", "disabled=Nunca", reopen = true)
        pick("psg_preamp", if (mega) "Volumen de los efectos" else "Volumen del chip", "Sube o baja los sonidos agudos.", "150", steps(0..200 step 25, " %", "Nada"))
        pick("audio_filter", "Tono", "«Suave» suena como la consola en la tele. Con «A medida» eliges graves y agudos.", "disabled", "disabled=Original", "low-pass=Suave", "EQ=A medida")
        pick("lowpass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..90 step 10, " %"), needs = "audio_filter" to listOf("low-pass"))
        pick("audio_eq_low", "Graves", "Cuánto suenan los graves.", "100", steps(0..100 step 10, " %", "Nada"), needs = "audio_filter" to listOf("EQ"))
        pick("audio_eq_mid", "Medios", "Cuánto suenan los medios.", "100", steps(0..100 step 10, " %", "Nada"), needs = "audio_filter" to listOf("EQ"))
        pick("audio_eq_high", "Agudos", "Cuánto suenan los agudos.", "100", steps(0..100 step 10, " %", "Nada"), needs = "audio_filter" to listOf("EQ"))
        pick("sound_output", "Altavoces", "Con un solo altavoz, «Mono» hace que se oiga todo.", "stereo", "stereo=Estéreo", "mono=Mono")
    }
    system {
        pick("region_detect", REGIONS, "Cámbiala si el juego dice que no es de tu zona. A veces también cambia el idioma.", "auto", "auto=Automática", "ntsc-u=América", "pal=Europa", "ntsc-j=Japón", fresh = true)
        pick("vdp_mode", "Velocidad de la tele", "Los juegos europeos iban más lentos. Con 60 Hz van como en América.", "auto", "auto=Automática", "60hz=60 Hz", "50hz=50 Hz", reopen = true)
        if (id == "sg") pick("system_hw", "Qué consola imitar", "Algún juego de Taiwán necesita la que tiene más memoria.", "auto", "auto=Automática", "sg-1000=SG-1000", "sg-1000 II=SG-1000 II", "sg-1000 II + ram ext.=Con más memoria", fresh = true)
        else if (!cd) flag("bios", "Logo al encender", "Enseña el arranque de la consola, si has instalado su BIOS.", false, fresh = true)
        if (id == "md") pick("lock_on", "Cartucho encima", "Pone otro cartucho debajo del juego. Hace falta su archivo.", "disabled", "disabled=Ninguno", "sonic & knuckles=Sonic & Knuckles", "game genie=Game Genie", "action replay (pro)=Action Replay", fresh = true)
    }
}

private fun Sheet.mega32() {
    picture {
        pick("aspect", "Forma de la imagen", "En la Mega Drive los píxeles no eran cuadrados.", "PAR", "PAR=La de la consola", "4/3=4:3", "CRT=TV de tubo")
        flag("sprlim", "Quitar parpadeos", "La consola solo podía dibujar unas pocas figuras por línea. Así se ven todas.", false)
    }
    speed {
        spare("frameskip", "auto", "disabled")
        pick("renderer", "Fidelidad", "Con menos va más ligero, pero en algún juego salen mal los colores.", "accurate", "accurate=Exacta", "good=Buena", "fast=Rápida")
        pick("overclk68k", "Potencia", "Con más, se frena menos con muchos enemigos. Alguno puede fallar.", "disabled", "disabled=Normal", "+25%", "+50%", "+100%", "+200%")
    }
    sound {
        pick("sound_rate", "Calidad del sonido", "Con menos, va algo más ligero.", "44100", "22050=Baja", "32000=Media", "44100=Alta", "native=La de la consola", reopen = true)
        flag("fm_filter", "Música más limpia", "Suena mejor a cambio de gastar bastante más.", false, yes = "on", no = "off")
        pick("audio_filter", "Tono", "«Suave» suena como la primera Mega Drive.", "disabled", "disabled=Original", "low-pass=Suave")
        pick("lowpass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..90 step 10, " %"), needs = "audio_filter" to listOf("low-pass"))
    }
    pad { pick("input1", "Mando", "El de seis botones va mejor en los juegos de lucha.", "3 button pad", "3 button pad=De tres botones", "6 button pad=De seis botones", fresh = true) }
    system { pick("region", REGIONS, "Cámbiala si el juego dice que no es de tu zona.", "Auto", "Auto=Automática", "US=América", "Europe=Europa", "Japan NTSC=Japón", fresh = true) }
}

private fun Sheet.pcEngine(cd: Boolean) {
    picture {
        pick("palette", "Colores", "«De tele» los deja como salían por el cable, y en algún juego se ve más detalle.", "RGB", "RGB=Vivos", "Composite=De tele")
        flag("nospritelimit", "Quitar parpadeos", "La consola solo podía dibujar unas pocas figuras por línea. Así se ven todas.", false)
        pick("aspect_ratio", "Forma de la imagen", "En esta consola los píxeles no eran cuadrados.", "auto", "auto=Automática", "4:3=4:3", "6:5=6:5", "uncorrected=Píxeles cuadrados")
        pick("scaling", "Definición", "Muchos juegos la cambian a media partida. «Alta» la deja siempre al máximo.", "auto", "auto=La del juego", "lores=Baja", "hires=Alta")
        pick("hires_blend", "Suavizar la alta", "Mezcla los puntos cuando el juego usa la definición alta.", "disabled", "disabled=No", "2=Un poco", "4=Bastante", "8=Mucho")
        pick("h_overscan", "Bordes a los lados", "«Automáticos» quita los que están vacíos.", "auto", "auto=Automáticos", "enabled=Siempre", "disabled=Nunca")
        pick("initial_scanline", "Recortar por arriba", "Quita líneas del borde de arriba, donde algunos juegos enseñan basura.", "3", (0..18 step 3).map { "$it=" + if (it == 0) "Nada" else "$it líneas" })
        pick("last_scanline", "Recortar por abajo", "Quita líneas del borde de abajo.", "242", (242 downTo 222 step 4).map { "$it=" + if (it == 242) "Nada" else "${242 - it} líneas" })
    }
    speed {
        pick("ocmultiplier", "Potencia", "Con más, se frena menos con muchos enemigos. Alguno puede fallar.", "1", "1=Normal", "2=El doble", "3=El triple", "4=Cuatro veces", "6=Seis veces", "8=Ocho veces")
        if (cd) pick("cdspeed", "Lector de discos", "Con más, las cargas son más cortas. En algún juego, los vídeos pueden ir mal.", "1", "1=Normal", "2=El doble", "4=Cuatro veces", "8=Ocho veces")
    }
    sound {
        if (cd) {
            pick("cddavolume", "Volumen del disco", "Sube o baja la música que va grabada en el CD.", "100", steps(0..200 step 20, " %", "Nada"))
            pick("adpcmvolume", "Volumen de las voces", "Sube o baja las voces y los sonidos grabados.", "100", steps(0..200 step 20, " %", "Nada"))
            pick("cdpsgvolume", "Volumen del chip", "Sube o baja los sonidos que hace la propia consola.", "100", steps(0..200 step 20, " %", "Nada"))
        }
        pick("psgrevision", "Chip de sonido", "La PC Engine y la SuperGrafx no sonaban igual del todo.", "HuC6280A", "HuC6280=PC Engine", "HuC6280A=SuperGrafx", "auto=Según el juego", reopen = true)
        pick("resamp_quality", "Calidad del sonido", "Con más, suena más limpio y gasta algo más.", "0", "0=Normal", "2=Buena", "4=Alta", "6=Máxima")
    }
    pad {
        pick("default_joypad_type_p1", "Mando", "El de seis botones es para Street Fighter II. En los demás juegos puede dar problemas.", "2 Buttons", "2 Buttons=De dos botones", "6 Buttons=De seis botones", reopen = true)
        pick("disable_softreset", "START y SELECT a la vez", "En la consola, el juego empezaba de nuevo.", "disabled", "disabled=Empieza de nuevo", "enabled=No hace nada")
        flag("multitap", "Hasta cinco mandos", "Quítalo si un juego no hace caso a los botones, como Cho Aniki.", true)
    }
}

private fun Sheet.neoGeoPocket() {
    system { pick("language", "Idioma", "El de la consola. Muchos juegos lo usan para elegir el suyo.", "english", "english=Inglés", "japanese=Japonés", fresh = true) }
}

private val MONTHS = listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre").mapIndexed { i, m -> "${i + 1}=$m" }

private fun Sheet.wonderSwan() {
    picture {
        pick("rotate_display", "Girar la pantalla", "Muchos juegos se jugaban con la consola de pie. Si el tuyo cambia a mitad, se gira con SELECT.", "manual", "manual=Según el juego", "landscape=Tumbada", "portrait=De pie")
        pick("mono_palette", "Color de los antiguos", "Da color a los juegos en blanco y negro.", "default", "default=Grises", "wonderswan=WonderSwan", "swancrystal=SwanCrystal", "gb_dmg=Game Boy", "gb_pocket=Game Boy Pocket", "bubbles_blue=Azul", "buttercup_green=Verde",
            "blossom_pink=Rosa", "golden_wild=Dorado", "hokage_orange=Naranja", "travel_wood=Madera", "virtual_boy=Rojo")
    }
    sound {
        flag("sound_low_pass", "Sonido más suave", "Quita los agudos que molestan.", false)
        pick("sound_sample_rate", "Calidad del sonido", "Con menos, va algo más ligero.", "44100", "22050=Baja", "44100=Alta", "48000=Máxima", reopen = true)
    }
    pad { pick("rotate_keymap", "Girar los botones", "Con la pantalla de pie, la cruceta mueve y los botones de arriba hacen de A y B.", "auto", "auto=Con la pantalla", "disabled=Nunca", "enabled=Siempre") }
    system {
        pick("language", "Idioma", "El de la consola. Casi ningún juego lo mira.", "english", "english=Inglés", "japanese=Japonés", fresh = true)
        pick("birth_month", "Mes de tu cumpleaños", "La consola lo guardaba, y algún juego te felicita.", "6", MONTHS, fresh = true)
        pick("birth_day", "Día de tu cumpleaños", "Con el mes, para los juegos que lo miran.", "23", steps(1..31), fresh = true)
    }
}

private fun Sheet.neoGeoCd() {
    picture {
        pick("aspect_ratio", "Forma de la imagen", "En esta consola los píxeles no eran cuadrados del todo.", "4:3 DAR", "4:3 DAR=4:3", "45:44 PAR=La de la consola", "1:1 PAR=Píxeles cuadrados", ours = true)
        pick("overscan_h", "Recortar a los lados", "Quita los bordes laterales, donde algunos juegos enseñan basura.", "8", steps(0..16 step 4, " puntos", "Nada"))
    }
    speed {
        pick("loadskip", "Saltar las cargas", "Las pasa a toda velocidad. En la consola de verdad podían durar un minuto.", "On", "On=Sí", "Off=No")
        pick("cpu_overclock", "Potencia", "Con más, se frena menos con muchos enemigos. Alguno puede fallar.", "100%", "100%=Normal", "110%", "125%", "150%", "200%")
        pick("cdspeedhack", "Cargas más ligeras", "La consola descansa mientras lee el disco. Gasta menos batería.", "On", "On=Sí", "Off=No", fresh = true)
    }
    system { pick("region", REGIONS, "La de la consola. En muchos juegos cambia el idioma, y en alguno, la sangre.", "Europe", "Europe=Europa", "USA=América", "Japan=Japón", fresh = true, ours = true) }
}

private fun Sheet.atari2600() {
    picture {
        pick("filter", "Cable de la tele", "Imita cómo se veía según el cable.", "disabled", "disabled=Ninguno", "composite=Compuesto", "s-video=S-Video", "rgb=RGB", "badly adjusted=Mal sintonizada")
        pick("palette", "Colores", "La consola no tenía unos fijos: dependían de la tele. Elige los que más te gusten.", "standard", "standard=Los de siempre", "z26=Otros", "josho=Otros más")
        pick("phosphor", "Quitar parpadeos", "Muchos juegos dibujaban cada cosa en una imagen distinta. Las teles de tubo lo disimulaban.", "auto", "auto=Donde hace falta", "on=Siempre", "off=Nunca")
        pick("phosphor_blend", "Cuánto dura la estela", "Con más, parpadea menos y se emborrona más.", "60", steps(20..90 step 10, " %"), needs = "phosphor" to listOf("auto", "on"))
        flag("crop_hoverscan", "Recortar izquierda", "Quita la franja negra que muchos juegos dejan a la izquierda.", false)
        pick("crop_voverscan", "Recortar arriba y abajo", "Quita líneas de los dos bordes.", "0", steps(0..24 step 4, " líneas", "Nada"))
    }
    sound { pick("stereo", "Dos altavoces", "Reparte los dos canales de sonido, uno a cada lado.", "auto", "auto=Según el juego", "on=Siempre", "off=Nunca") }
    pad {
        pick("paddle_analog_sensitivity", "Rueda con el joystick", "En los juegos de rueda, como Breakout. Con más, se mueve más deprisa.", "20", steps(5..30 step 5))
        pick("paddle_joypad_sensitivity", "Rueda con la cruceta", "Lo mismo, si juegas con la cruceta.", "3", "1", "2", "3", "5", "8", "12", "20")
        pick("paddle_analog_deadzone", "Zona muerta propia", "La que ya pone el emulador en los juegos de rueda.", "15", steps(0..30 step 5, " %", "Ninguna"))
        flag("paddle_analog_absolute", "La rueda sigue al joystick", "Donde pongas el joystick, ahí va la pala. Al soltarlo, vuelve al centro.", false)
    }
    system { pick("console", REGIONS, "Cámbiala si los colores no son los que tocan o la imagen salta.", "auto", "auto=Automática", "ntsc=América", "pal=Europa", "secam=Francia", "pal60=Europa a 60 Hz", fresh = true) }
}

private fun Sheet.atari5200() {
    picture {
        pick("mix_frames", "Mezclar imágenes", "Quita el parpadeo, como hacían las teles de tubo.", "disabled", "disabled=No", "mix=Sencillo", "ghost_65=Estela corta", "ghost_85=Estela larga")
        pick("artifacting_mode", "Colores de los finos", "Los juegos de líneas muy finas sacaban color de la propia tele. Elige el que mejor quede.", "none", "none=No", "blue/brown 1=Azul y marrón", "blue/brown 2=Marrón y azul", "GTIA", "CTIA")
    }
    sound {
        flag("enable_new_pokey", "Sonido de alta calidad", "Quítalo si en un juego con voces, como Berzerk, no se oyen bien.", true, reopen = true)
        flag("low_pass_filter", "Sonido más suave", "Quita los agudos que molestan.", false)
        pick("low_pass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..90 step 10, " %"), needs = "low_pass_filter" to listOf("enabled"))
    }
    pad {
        pick("digital_sensitivity", "Velocidad de la cruceta", "La consola tenía un joystick. Aquí dices cuánto lo mueve la cruceta.", "auto", listOf("auto=Automática") + steps(20..100 step 10, " %"))
        pick("analog_sensitivity", "Velocidad del joystick", "Con menos, se apunta mejor.", "auto", listOf("auto=Automática") + steps(20..100 step 10, " %"))
        pick("analog_response", "Respuesta del joystick", "«Fina» deja hacer movimientos pequeños.", "linear", "linear=Normal", "quadratic=Fina")
        pick("analog_deadzone", "Zona muerta propia", "La que ya pone el emulador.", "15", "0=Ninguna", "5=5 %", "10=10 %", "15=15 %", "20=20 %", "30=30 %")
        pick("input_hack", "Dos joysticks", "Para Robotron y Space Dungeon: uno mueve y el otro dispara. Algún juego usa el segundo mando.", "disabled", "disabled=No", "dual_stick=Uno para cada mano", "swap_ports=Usar el segundo mando")
        flag("pause_is_reset", "START reinicia", "Kangaroo o Pole Position lo necesitan para cambiar de dificultad.", false)
    }
}

private fun Sheet.atari7800() {
    sound {
        flag("low_pass_filter", "Sonido más suave", "Quita los agudos que molestan.", false)
        pick("low_pass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..90 step 10, " %"), needs = "low_pass_filter" to listOf("enabled"))
    }
    pad { flag("gamepad_dual_stick_hack", "Dos joysticks", "Para Robotron y otros parecidos: el izquierdo mueve y el derecho dispara.", false) }
}

private fun Sheet.lynx() {
    picture {
        pick("rot", "Girar la pantalla", "Algunos juegos se jugaban con la consola de pie.", "Auto", "Auto=Según el juego", "None=Sin girar", "90=De pie", "270=De pie, al otro lado", "180=Del revés")
        pick("lcd_ghosting", "Estela de la pantalla", "Imita la pantalla lenta de la Lynx, y suaviza los juegos que van a pocas imágenes.", "disabled", "disabled=No", "2frames=Corta", "3frames=Media", "4frames=Larga")
    }
    speed { pick("overclock", "Potencia", "Con más, los juegos se frenan menos. Alguno puede fallar.", "1", "1=Normal", "2=El doble", "3=El triple", "4=Cuatro veces", "6=Seis veces", "10=Diez veces") }
}

private fun Sheet.jaguar() {
    picture {
        pick("internal_resolution", "Definición", "La cantidad de puntos con la que dibuja. Pide más a la consola.", "1x", "1x=Original", "2x=El doble", reopen = true)
        flag("true_color", "Colores finos", "Quita las bandas de color en los juegos en 3D.", false)
    }
    speed {
        flag("usefastblitter", "Dibujo rápido", "Puede dar más velocidad si va lento, pero en algún juego faltan dibujos o salen mal.", false)
        pick("risc_clock_scale", "Potencia de los gráficos", "Con más, algún juego en 3D va más suelto. Pide más a tu consola.", "1x", "0.5x=La mitad", "1x=Normal", "1.5x=Vez y media", "2x=El doble")
        pick("m68k_clock_scale", "Potencia del procesador", "Con más, algún juego se frena menos. Pide más a tu consola.", "1x", "0.5x=La mitad", "1x=Normal", "1.5x=Vez y media", "2x=El doble", "3x=El triple")
        // De fábrica, el emulador le sube la definición por su cuenta a los juegos que conoce, y en una portátil eso los deja lentos.
        pick("enhancement_profile", "Mejoras automáticas", "El emulador sabe qué juegos quedan mejor con más definición. «Sí» las pone aunque vaya más lento.", "performance", "performance=No", "auto=Si puede", "quality=Sí", reopen = true, ours = true)
    }
    system {
        flag("pal", "Consola europea", "Va a 50 imágenes por segundo, como en Europa. Casi todos los juegos van mejor sin esto.", false, fresh = true)
        flag("bios", "Logo al encender", "Enseña el cubo que gira, como la consola de verdad. Algún juego raro lo necesita.", false, fresh = true)
    }
}

private fun Sheet.pokemonMini() {
    picture {
        pick("lcdfilter", "Pantalla", "«Con cuadrícula» imita los puntos de la pantalla de verdad.", "dotmatrix", "dotmatrix=Con cuadrícula", "scanline=Con líneas", "none=Lisa")
        pick("lcdmode", "Tonos", "La consola sacaba los grises encendiendo y apagando muy deprisa. Con dos tonos se nota el parpadeo.", "analog", "analog=Como la de verdad", "3shades=Tres", "2shades=Dos")
        pick("palette", "Color", "El de la pantalla.", "Default", "Default=El suyo", "Old=Antiguo", "Monochrome=Blanco y negro", "Green=Verde", "Red=Rojo", "Blue=Azul", "Blue LCD=Azul claro", "LEDBacklight=Con luz", "Girl Power=Rosa", "Sepia")
        pick("lcdcontrast", "Contraste", "Con más, el dibujo se separa mejor del fondo.", "64", "16=Muy bajo", "32=Bajo", "48=Algo bajo", "64=Normal", "80=Alto", "96=Muy alto")
        pick("lcdbright", "Brillo", "Aclara u oscurece la pantalla.", "0", "-40=Muy oscuro", "-20=Oscuro", "0=Normal", "20=Claro", "40=Muy claro")
        pick("video_scale", "Definición de la pantalla", "Con más, los puntos de la cuadrícula se ven más finos.", "4x", "2x=Poca", "4x=Normal", "6x=Mucha", reopen = true)
    }
    sound {
        flag("piezofilter", "Altavoz de la consola", "Imita su altavoz, muy pequeño. Sin él, los pitidos suenan más secos.", true)
        flag("lowpass_filter", "Sonido más suave", "Quita los agudos que molestan.", false)
        pick("lowpass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..90 step 10, " %"), needs = "lowpass_filter" to listOf("enabled"))
    }
    pad {
        pick("rumble_lv", "Fuerza de la vibración", "Cuánto vibra la consola cuando lo pide el juego.", "10", "0=Ninguna", "3=Floja", "6=Media", "10=Toda")
        pick("screen_shake_lv", "Sacudir la imagen", "Mueve la imagen cuando el juego hace vibrar la consola.", "3", "0=No", "1=Poco", "2=Normal", "3=Mucho")
    }
}

private fun Sheet.supervision() = picture {
    pick("palette", "Color", "La consola tenía cuatro grises. Aquí eliges otros tonos.", "default", "default=Grises", "potator_amber=Ámbar", "potator_green=Verde", "potator_blue=Azul", "gb_dmg=Game Boy", "gb_pocket=Game Boy Pocket", "gb_light=Game Boy Light",
        "blossom_pink=Rosa", "hokage_orange=Naranja", "golden_wild=Dorado", "slime_blue=Celeste", "ti_83=Calculadora", "travel_wood=Madera", "virtual_boy=Rojo", "tvlink=En la tele")
    pick("lcd_ghosting", "Estela de la pantalla", "La pantalla de verdad era muy lenta, y algún juego contaba con ello para no parpadear.", "0", "0=No", "1=Muy corta", "2=Corta", "4=Media", "6=Larga", "8=Muy larga")
}

private fun Sheet.vectrex() = picture {
    pick("line_width", "Grosor de las líneas", "Lo gruesos que son los trazos de luz.", "4", "2=Muy finas", "3=Finas", "4=Normales", "6=Gruesas", "8=Muy gruesas")
    pick("line_brightness", "Brillo de las líneas", "Con más, los trazos se ven más blancos.", "4", "2=Poco", "4=Normal", "7=Bastante", "10=Mucho", "15=Muchísimo")
    pick("line_color", "Color", "La pantalla era blanca. Algunos juegos traían un plástico de color para ponerlo delante.", "White", "White=Blanco", "Green=Verde", "Cyan=Celeste", "Yellow=Amarillo", "Magenta", "Red=Rojo", "Blue=Azul")
    pick("bloom_brightness", "Resplandor", "La luz que sale alrededor de los trazos.", "4", "0=Ninguno", "2=Poco", "4=Normal", "6=Bastante", "9=Mucho")
    pick("bloom_width", "Tamaño del resplandor", "Hasta dónde llega esa luz.", "8x", "3x=Pequeño", "6x=Mediano", "8x=Normal", "12x=Grande", "16x=Enorme")
    pick("res_hw", "Definición", "Con más, las líneas en diagonal se ven más limpias.", "824x1024", "434x540=Baja", "580x720=Media", "824x1024=Alta", "1159x1440=Muy alta", reopen = true)
}

private fun Sheet.odyssey2() {
    picture {
        pick("mix_frames", "Mezclar imágenes", "Quita el parpadeo, como hacían las teles de tubo.", "disabled", "disabled=No", "mix=Sencillo", "ghost_65=Estela corta", "ghost_85=Estela larga")
        flag("crop_overscan", "Quitar los bordes", "Deja fuera la franja que no se veía en la tele, y el juego sale más grande.", false)
        pick("vkbd_transparency", "Teclado en pantalla", "La consola tenía un teclado: sale con Select. Aquí dices cuánto deja ver el juego por detrás.", "0", "0=Sin transparencia", "25=Un poco", "50=La mitad", "75=Casi todo")
    }
    sound {
        pick("audio_volume", "Volumen del juego", "El de los efectos y la música.", "50", steps(0..100 step 10, " %", "Ninguno"))
        pick("voice_volume", "Volumen de la voz", "El de «The Voice», un aparato con el que algunos juegos hablaban.", "70", steps(0..100 step 10, " %", "Ninguno"))
        flag("low_pass_filter", "Sonido más suave", "Quita los agudos que molestan.", false)
        pick("low_pass_range", "Cuánto suavizar", "Con más, suena más apagado.", "60", steps(20..90 step 10, " %"), needs = "low_pass_filter" to listOf("enabled"))
    }
    pad { flag("swap_gamepads", "Usar el otro mando", "Algunos juegos de un jugador solo hacían caso al segundo mando. Cámbialo si el tuyo no se mueve.", false) }
    system { pick("region", "Velocidad de la consola", "Los juegos europeos, de Videopac, iban a 50 imágenes por segundo.", "auto", "auto=Automática", "NTSC=Americana", "PAL=Europea", reopen = true) }
}

private fun Sheet.intellivision() = pad {
    pick("default_p1_controller", "Qué mando eres", "La consola tenía dos. Cámbialo si el juego no te hace caso. También puedes hacerlo jugando, con Select.", "right", "right=El derecho", "left=El izquierdo", reopen = true)
    flag("freeintv_dual_controllers", "Joystick para el otro mando", "El joystick derecho marca los números del otro mando. Así se mueve y se dispara a la vez en Night Stalker.", false)
}

private fun Sheet.channelF() = picture { flag("fast_scrclr", "Borrar de golpe", "La consola borraba la pantalla poco a poco, y se veía pasar. Así desaparece al momento.", false) }

private fun Sheet.colecoVision() {
    picture {
        flag("no_sprite_limit", "Quitar el parpadeo", "La consola solo podía con cuatro muñecos en fila. En algún juego salen cosas que no debían verse.", false, yes = "Enabled", no = "Disabled")
        pick("overscan", "Bordes", "La franja de color que había alrededor del juego.", "Disabled", "Disabled=Sin bordes", "Top+Bottom=Arriba y abajo", "Full (284 width)=Alrededor", "Full (320 width)=Alrededor, anchos")
    }
    pad { flag("up_down_allowed", "Direcciones contrarias", "Deja apretar arriba y abajo a la vez. Con el mando de verdad no se podía, y algún juego falla.", false, yes = "Enabled", no = "Disabled") }
    system {
        pick("timing", REGIONS, "La velocidad de la consola. Casi todos los juegos son americanos.", "Auto", "Auto=Automática", "NTSC (60 Hz)=Americana", "PAL (50 Hz)=Europea", reopen = true)
        pick("mapper", "Tipo de cartucho", "Los juegos caseros grandes llevan un cartucho especial. Cámbialo solo si uno no se abre.", "Auto", "Auto=Automático", "Standard=Normal", "MegaCart", "Activision", "OCM", reopen = true)
        pick("video_chip", "Chip de imagen", "Unos pocos juegos caseros piden uno más moderno, el F18A.", "Auto", "Auto=Automático", "TMS9918A=El suyo", "F18A", reopen = true)
    }
}

// ---- Ordenadores ----

private val VOLUME = steps(100 downTo 0 step 10, " %", "Nada")

private fun Sheet.spectrum() {
    picture {
        pick("size_border", "Borde", "El marco de color que rodeaba el juego. Cuanto más pequeño, más grande se ve lo demás.", "full", "full=Entero", "medium=Mediano", "small=Pequeño", "minimum=Muy pequeño", "none=Sin borde")
        pick("palette", "Colores", "Los del Spectrum, o los de una tele o un monitor de un solo color.", "Fuse Standard", "Fuse Standard=Normales", "ZX Standard=Más suaves", "B&W TV=Tele en blanco y negro", "Green Monochrome=Monitor verde", "Ambar Monochrome=Monitor ámbar", "Inverted colours=Al revés")
    }
    sound {
        pick("volume_beeper", "Volumen de los efectos", "El altavoz del ordenador, que es todo lo que suena en los juegos de 48K.", "100", VOLUME)
        pick("volume_ay", "Volumen de la música", "El chip de música de los juegos de 128K.", "100", VOLUME)
        pick("ay_stereo_separation", "Música en estéreo", "Reparte las tres voces entre los dos lados, como hacían algunos cacharros. Solo en juegos de 128K.", "none", "none=No", "abc=Como en España", "acb=Como en el este")
        pick("speaker_type", "Altavoz", "Cómo suenan los efectos: por la tele, por el altavoz del ordenador o tal como salen.", "tv speaker", "tv speaker=La tele", "beeper=El del ordenador", "unfiltered=Sin filtrar")
        flag("load_sound", "Ruido de la cinta", "El chirrido que hacían las cintas mientras cargaban.", true)
    }
    pad {
        pick("app_pad", "Mando", "Elige el mismo que en el menú del juego. Si no tiene ninguno, «Teclas Q A O P» o las que tú pongas.", "Kempston", "Kempston", "Cursor", "Sinclair 1", "Sinclair 2", "qaop=Teclas Q A O P", own = true)
    }
    system {
        pick("machine", "Modelo", "Casi todo va en el de 48K. Los que piden 128K cambian solos.", "Spectrum 48K", "Spectrum 16K=16K", "Spectrum 48K=48K", "Spectrum 128K=128K", "Spectrum +2=+2", "Spectrum +2A=+2A", "Spectrum +3=+3 (con disco)", "Pentagon 128K=Pentagon (ruso)", "Scorpion 256K=Scorpion (ruso)", "Timex TC2048=Timex 2048", "Timex TS2068=Timex 2068", reopen = true)
        flag("auto_machine", "Cambiar a 128K solo", "Cuando la cinta o su nombre dicen que el juego es de 128K, lo abre en ese modelo.", true, reopen = true, ours = true)
        flag("fast_load", "Cintas al momento", "Si un juego se queda a medias al cargar, quítalo: tardará lo que tardaba entonces.", true)
        flag("auto_load", "Poner la cinta sola", "Escribe por ti la orden de cargar y le da al botón de la cinta.", true, fresh = true)
        pick("emulation_speed", "Velocidad del ordenador", "Más despacio, para los juegos que no hay quien los pase.", "100", "50=La mitad", "100=Normal", "150=Vez y media", "200=El doble", reopen = true)
        flag("issue2", "Teclado de los primeros", "Algún juego de 1982 o 1983 no hace caso a las teclas si no se pone.", false)
        flag("melodik", "Música en el de 48K", "Le enchufa el chip de música del 128K. Unos pocos juegos de 48K lo aprovechan.", false, fresh = true)
        flag("uspeech", "Aparato de voz", "El Currah µSpeech, que hacía hablar a algunos juegos.", false, fresh = true)
    }
}

private fun Sheet.zx81() {
    picture {
        pick("border_size", "Borde", "El marco blanco que rodeaba el juego. Cuanto más pequeño, más grande se ve lo demás.", "normal", "normal=Entero", "small=Pequeño", "none=Sin borde")
        pick("video_presets", "Tele", "«Antigua» y «Con nieve» imitan una tele de las de entonces.", "clean", "clean=Limpia", "tv=Antigua", "noisy=Con nieve")
        pick("chroma_81", "Color", "Un aparato moderno que da color a los juegos hechos para él.", "auto", "auto=Automático", "disabled=No", "enabled=Sí", reopen = true)
        pick("highres", "Dibujos finos", "Unos pocos juegos hacían dibujos con más detalle del que daba el ordenador.", "auto", "auto=Automáticos", "none=No", "WRX=Sí (WRX)", reopen = true)
    }
    sound { pick("sound", "Aparato de sonido", "El ZX81 era mudo. Algunos juegos sonaban con un aparato que se le enchufaba.", "auto", "none=Ninguno", "auto=Automático", "Zon X-81", reopen = true, ours = true) }
    system {
        flag("fast_load", "Cargar al momento", "Si un juego se queda a medias al cargar, quítalo: tardará lo que tardaba entonces.", true, fresh = true)
        pick("8_16_contents", "Memoria de más", "Lo que hay en un hueco que casi ningún juego usa. Cámbialo solo si uno no va.", "auto", "auto=Automática", "ROM shadow=Copia de la ROM", "RAM", "dK'tronics 4K Graphics ROM + 4K RAM=Gráficos dK'tronics", reopen = true)
    }
}

private fun Sheet.amstrad() {
    picture {
        pick("scr_tube", "Monitor", "Se vendía con uno en color o con otro, más barato, en verde.", "color", "color=En color", "green=Verde", "white=Blanco y negro")
        pick("advanced_green_phosphor", "Tono del verde", "Cuánto tira a azul.", "15", listOf("5=Muy poco", "10=Poco", "15=Normal", "20=Bastante", "30=Mucho"), needs = "scr_tube" to listOf("green"))
        pick("scr_intensity", "Brillo", "Súbelo si los juegos se ven oscuros.", "8", steps(5..15))
        flag("scr_crop", "Quitar el borde", "Recorta el marco que rodeaba el juego, que así se ve más grande.", false, reopen = true)
        pick("statusbar", "Barra de abajo", "Dice el modelo y enciende una luz cuando lee el disco.", "onloading", "onloading=Al cargar", "enabled=Siempre", "disabled=Nunca")
    }
    sound { flag("floppy_sound", "Ruido del disco", "El de la disquetera al leer.", true) }
    pad {
        pick("app_pad", "Mando", "Los juegos que no miraban el mando suelen ir con «Teclas Q A O P» o con las de cursor.", "auto", "auto=El del Amstrad", "qaop=Teclas Q A O P", "arrows=Teclas de cursor", own = true)
        flag("db_mapkeys", "Botones según el juego", "Reconoce algunos juegos y pone sus teclas en los botones que tengas en automático.", true, reopen = true)
    }
    system {
        pick("model", "Modelo", "Los cartuchos de la GX4000 eligen solos el 6128+.", "6128", "464=CPC 464", "464DDI=CPC 464 con disco", "664=CPC 664", "6128=CPC 6128", "6128+=CPC 6128+ y GX4000", reopen = true)
        pick("lang_layout", "Idioma del teclado", "Cambia de sitio alguna tecla y pone las letras de ese idioma, como la Ñ.", "english", "english=Inglés", "french=Francés", "spanish=Español", reopen = true)
        pick("ram", "Memoria", "Algunas demos y juegos modernos piden más de la que traía.", "128", "64=64 K", "128=128 K", "192=192 K", "576=576 K", reopen = true)
        flag("autorun", "Arrancar solo", "Escribe por ti la orden que abre el juego. Sin él, la escribes tú con el teclado.", true, fresh = true)
        pick("tape_fastload", "Cintas al momento", "Si una cinta se queda a medias, ponlo más despacio.", "maximum", "disabled=No", "4=4 veces más", "8=8 veces más", "maximum=Lo más rápido")
    }
}

private fun Sheet.commodore64() {
    picture {
        pick("external_palette", "Colores", "Nunca se vieron igual en dos teles. Cada uno es la idea que alguien tiene de los de verdad.", "default", "default=Los del emulador", "colodore=Colodore", "pepto-pal=Pepto", "community-colors=De los aficionados", "c64hq=Vivos", "deekay=Suaves", "palette_C64_green=Monitor verde", "palette_C64_amber=Monitor ámbar")
        pick("crop", "Borde", "El marco de color que rodeaba el juego. Cuanto más pequeño, más grande se ve lo demás.", "disabled", "disabled=Entero", "small=Mediano", "medium=Pequeño", "maximum=Sin borde", "auto=Automático")
        pick("vicii_filter", "Mezclar colores", "Imita el cable de la tele, que mezclaba los puntos vecinos.", "disabled", "disabled=No", "enabled_noblur=Sin emborronar", "enabled_lowblur=Un poco borrosa", "enabled_medblur=Borrosa")
        pick("vicii_color_saturation", "Color", "Cuánto color tiene la imagen.", "1000", TONES)
        pick("vicii_color_brightness", "Brillo", "Súbelo si los juegos se ven oscuros.", "1000", TONES)
        pick("vicii_color_contrast", "Contraste", "La diferencia entre lo claro y lo oscuro.", "1000", TONES)
    }
    sound {
        pick("sid_engine", "Chip de sonido", "Cómo se imita el SID. El sencillo gasta menos, pero la música pierde.", "ReSID", "FastSID=Sencillo", "ReSID=Bueno")
        pick("sid_model", "Versión del chip", "El de los primeros sonaba más sucio y con voces más altas; el de los últimos, más limpio.", "default", "default=La del modelo", "6581=De los primeros", "8580=De los últimos")
        pick("drive_sound_emulation", "Ruido del disco", "El de la disquetera al leer.", "20%", "disabled=Nada", "10%=Bajo", "20%=Normal", "50%=Alto")
        pick("datasette_sound", "Ruido de la cinta", "El chirrido que hacían las cintas mientras cargaban.", "disabled", "disabled=Nada", "10%=Bajo", "30%=Normal", "60%=Alto")
    }
    pad {
        pick("joyport", "Enchufe del mando", "El ordenador tenía dos. Si el juego no hace caso al mando, prueba con el otro.", "2", "1=El 1", "2=El 2", own = true)
        pick("retropad_options", "Botón B", "Solo había un botón, y se saltaba empujando el mando hacia arriba.", "jump", "disabled=Segundo botón", "jump=Arriba, para saltar", ours = true)
        pick("userport_joytype", "Más de 2 jugadores", "Unos pocos juegos modernos usan un aparato para enchufar cuatro mandos.", "disabled", "disabled=No", "CGA=El de Protovision")
    }
    system {
        pick("c64_model", "Modelo", "Casi todo va en el europeo. Si un juego americano va mal, prueba con el suyo.", "C64 PAL auto", "C64 PAL auto=Europeo", "C64 NTSC auto=Americano", "C64C PAL auto=Europeo de los últimos", "C64C NTSC auto=Americano de los últimos", "C64 GS PAL=C64 GS", reopen = true)
        pick("autoloadwarp", "Cargar deprisa", "El disco tardaba minutos. Así va a toda velocidad mientras el juego está cargando.", "mute", "disabled=No", "enabled=Sí, con sonido", "mute=Sí, en silencio", ours = true)
        flag("drive_true_emulation", "Imitar la disquetera", "Quítalo solo si un juego se queda cargando: sin ella, muchos no pasan de ahí.", true, reopen = true)
        pick("ram_expansion_unit", "Memoria de más", "Solo la usan algunas demos y juegos modernos.", "none", "none=Ninguna", "512kB=512 KB", "2048kB=2 MB", "16384kB=16 MB", reopen = true)
    }
}

private fun Sheet.msx() {
    picture {
        pick("overscan", "Borde", "El marco de color que rodeaba el juego. Sin él, lo demás se ve más grande.", "disabled", "disabled=Entero", "enabled=Sin borde", "MSX2=Sin él en los de MSX2")
        flag("nospritelimits", "Quitar parpadeos", "Los dibujos parpadeaban cuando había más de cuatro en la misma línea.", false, yes = "ON", no = "OFF")
    }
    sound {
        flag("ym2413_enable", "MSX-MUSIC", "Un chip de música que llevaban algunos ordenadores. Con él, muchos juegos de MSX2 suenan mejor.", true, reopen = true)
        pick("additional_cart", "Cartucho de sonido", "Algunos juegos de disco de Konami suenan mucho mejor con él. Los dos Snatcher se lo ponen solos.", "disabled", "disabled=Ninguno", "scc=SCC", "sccplus=SCC+", "snatcher=El de Snatcher", "sdsnatcher=El de SD Snatcher", reopen = true, own = true)
    }
    pad { pick("app_pad", "Mando", "Los juegos que no miraban el mando suelen ir con las teclas de cursor y la barra espaciadora.", "auto", "auto=El del MSX", "arrows=Teclas de cursor", "qaop=Teclas Q A O P", own = true) }
    system {
        pick("msxtype", "Modelo", "En automático se elige el que mejor va con cada juego. Si uno antiguo falla, prueba con «MSX».", "Auto", "Auto=Automático", "MSX", "MSX2", "MSX2+", reopen = true, own = true)
        pick("cartmapper", "Tipo de cartucho", "Se reconoce solo. Si un juego se queda en negro, prueba con otros.", "Auto", "Auto=Automático", "Normal", "mirrored=Repetido", "ascii8=ASCII 8", "ascii16=ASCII 16", "konami4=Konami", "konami5=Konami con SCC", reopen = true, own = true)
        pick("vdp_synctype", "Velocidad", "Los europeos iban a 50 imágenes por segundo, y los japoneses a 60.", "Auto", "Auto=La del modelo", "50Hz=Europea", "60Hz=Japonesa", reopen = true, own = true)
        flag("auto_rewind_cas", "Rebobinar la cinta", "La deja en el principio cada vez que se abre el juego.", true, yes = "ON", no = "OFF", reopen = true)
    }
}

private fun Sheet.amiga() {
    picture {
        pick("crop", "Borde", "El marco que rodeaba el juego. En automático se quita lo que cada uno deja vacío.", "auto", "disabled=Entero", "small=Mediano", "large=Pequeño", "maximum=Sin borde", "auto=Automático", ours = true)
        pick("video_aspect", "Forma", "Los puntos eran más altos en las teles europeas que en las americanas.", "auto", "auto=La del modelo", "PAL=Europea", "NTSC=Americana", "1:1=Puntos cuadrados")
        pick("gfx_gamma", "Brillo", "Súbelo si los juegos se ven oscuros.", "0", "-300=Muy bajo", "-100=Bajo", "0=Normal", "100=Alto", "300=Muy alto")
        flag("gfx_flickerfixer", "Quitar el temblor", "Algunas pantallas con mucho detalle temblaban. Así se ven quietas.", false)
    }
    speed {
        pick("cpu_compatibility", "Fidelidad", "Si un juego se ve o va mal, prueba con «Exacta». Gasta bastante más.", "normal", "normal=Normal", "compatible=Buena", "memory=Muy buena", "exact=Exacta", reopen = true)
        pick("cpu_throttle", "Procesador", "Más rápido da fluidez a los juegos en 3D. Los demás pueden ir mal.", "0.0", "0.0=Normal", "1000.0=El doble", "3000.0=4 veces más", "9000.0=10 veces más")
        pick("immediate_blits", "Dibujar", "El chip que movía los gráficos. «Al momento» gasta menos, pero algún juego falla.", "waiting", "waiting=Como el de verdad", "immediate=Al momento")
        pick("gfx_framerate", "Saltar imágenes", "Gasta menos, pero se mueve a saltos.", "disabled", "disabled=No", "1=Una de cada dos", "2=Dos de cada tres")
    }
    sound {
        pick("sound_filter", "Filtro", "El ordenador suavizaba los agudos, y cada juego podía quitarlo.", "emulated", "emulated=Lo que diga el juego", "on=Siempre", "off=Nunca")
        pick("sound_interpol", "Suavizado", "Cómo se limpia el sonido. «Ninguno» es el más áspero y el que menos gasta.", "anti", "none=Ninguno", "anti=Normal", "sinc=El mejor", "rh=Suave", "crux=Más suave")
        pick("sound_stereo_separation", "Estéreo", "Dos voces sonaban solo por la izquierda y dos por la derecha. Con cascos cansa: aquí se mezclan.", "100%", "0%=Todo junto", "30%=Un poco separado", "60%=Bastante separado", "100%=Como el de verdad")
        pick("floppy_sound", "Ruido del disco", "El de la disquetera al leer.", "80", "100=Nada", "90=Bajo", "80=Normal", "50=Alto")
    }
    pad {
        pick("retropad_options", "Botón B", "Muchos juegos usan un solo botón, y se salta empujando el mando hacia arriba.", "disabled", "disabled=Segundo disparo", "jump=Arriba, para saltar", own = true)
        pick("joyport", "Cruceta", "Para los juegos de ratón, también puede moverlo ella.", "joystick", "joystick=Mueve el mando", "mouse=Mueve el ratón", own = true)
        pick("joyport_order", "Enchufe del mando", "El ordenador tenía dos. Si el juego no hace caso al mando, prueba con el otro.", "1234", "1234=El normal", "2143=El otro", own = true)
        pick("analogmouse_speed_right", "Velocidad del ratón", "Lo mueve el joystick derecho, y sus dos botones son L2 y R2.", "1.0", "0.5=Lenta", "1.0=Normal", "1.5=Rápida", "2.0=Muy rápida")
    }
    system {
        pick("model", "Modelo", "En automático se elige según el juego. Si uno falla, prueba con otro.", "auto", "auto=Automático", "A500", "A500PLUS=A500+", "A600", "A1200", "A4030=A4000", reopen = true, own = true)
        pick("video_standard", "Velocidad", "Casi todo se hizo para el europeo. Los juegos americanos van un poco más deprisa.", "PAL auto", "PAL auto=Europea", "NTSC auto=Americana", reopen = true, own = true)
        flag("autoloadfastforward", "Cargar deprisa", "Corre todo lo que puede mientras el juego lee el disco sin sonar.", true, ours = true)
        pick("floppy_speed", "Velocidad del disco", "Con más, carga antes, pero algún juego se queda a medias.", "100", "100=La de verdad", "200=El doble", "400=4 veces más", "800=8 veces más", "0=Al momento", own = true)
        flag("floppy_multidrive", "Varias disqueteras", "Pone hasta cuatro discos a la vez, cada uno en la suya. Si un juego se lía, quítalo y cámbialos tú.", true, reopen = true)
        pick("fastmem_size", "Memoria de más", "La usan los programas y algún juego.", "auto", "auto=Automática", "0=Ninguna", "4=4 MB", "8=8 MB", reopen = true)
    }
}

private fun Sheet.x68000() {
    picture {
        pick("aspect_ratio", "Forma", "La mayoría se hizo para una pantalla normal. Prueba otra si los círculos salen aplastados.", "4:3", "4:3=Normal", "x68000=La del monitor", "1:1=Puntos cuadrados")
        flag("adjust_frame_rates", "Ritmo de verdad", "Cada juego iba a su número de imágenes. Si oyes cortes, prueba a quitarlo.", true)
    }
    speed {
        pick("cpuspeed", "Procesador", "Los últimos modelos eran más rápidos. Da fluidez a algunos juegos y a otros los acelera demasiado.", "10Mhz", "10Mhz=El del primero", "16Mhz=Modelo XVI", "25Mhz=X68030", "33Mhz (OC)=3 veces más", "66Mhz (OC)=6 veces más", own = true)
        pick("cpu_emulation", "Fidelidad", "La buena arregla algún juego, pero gasta más.", "C68K (Fast)", "C68K (Fast)=Normal", "Musashi (Slower)=Buena", reopen = true)
        pick("frameskip", "Saltar imágenes", "Gasta menos, pero se mueve a saltos.", "Full Frame", "Full Frame=No", "Auto Frame Skip=Las que hagan falta", "1/2 Frame=Una de cada dos", "1/3 Frame=Dos de cada tres")
    }
    sound {
        pick("opm_volume", "Música", "El volumen del chip de música.", "100", steps(0..200 step 20, "%"))
        pick("adpcm_volume", "Voces y golpes", "El volumen de los sonidos grabados.", "100", steps(0..200 step 20, "%"))
        flag("adpcm_lpf", "Suavizar las voces", "Les quita el ruido de fondo, como hacía el ordenador.", true)
        pick("opm_lpf", "Suavizar la música", "Cuanto más, más apagada suena.", "disabled", "disabled=Nada", "16000=Un poco", "12000=Bastante", "8000=Mucho")
    }
    system {
        pick("ramsize", "Memoria", "Algunos juegos piden más de 2 MB para abrirse o para que haya música.", "4MB", "1MB=1 MB", "2MB=2 MB", "4MB=4 MB", "8MB=8 MB", "12MB=12 MB", reopen = true, ours = true)
        pick("floppy_speed", "Velocidad del disco", "La de verdad tardaba mucho. Si un juego se queda a medias, ponla más despacio.", "8x", "1x (Real)=La de verdad", "2x=El doble", "4x=4 veces más", "8x=8 veces más", "Instant=Al momento", ours = true)
    }
}
private val TONES = listOf("600=Muy poco", "800=Poco", "1000=Normal", "1200=Bastante", "1400=Mucho")

private fun Sheet.virtualBoy() {
    picture {
        pick("color_mode", "Color", "La consola solo tenía rojo. Aquí eliges otro.", "black & red", "black & red=Rojo", "black & white=Blanco", "black & blue=Azul", "black & cyan=Celeste", "black & green=Verde", "black & magenta=Magenta", "black & yellow=Amarillo")
        pick("anaglyph_preset", "3D con gafas", "Con unas gafas de cristales de colores se ve en 3D. Elige los tuyos.", "disabled", "disabled=No", "red & cyan=Rojo y celeste", "red & blue=Rojo y azul", "green & magenta=Verde y magenta", "yellow & blue=Amarillo y azul")
        pick("3dmode", "Tipo de 3D", "«Una junto a otra» sirve para visores de móvil.", "anaglyph", "anaglyph=Por colores", "side-by-side=Una junto a otra", "cyberscope=CyberScope", "vli=Líneas verticales", "hli=Líneas horizontales", reopen = true)
        pick("sidebyside_separation", "Separación", "El hueco entre las dos imágenes.", "0", steps(0..64 step 8, " puntos", "Ninguna"), needs = "3dmode" to listOf("side-by-side"))
    }
    speed { pick("cpu_emulation", "Fidelidad", "«Exacta» arregla algún juego, pero gasta más.", "fast", "fast=Rápida", "accurate=Exacta", reopen = true) }
    pad { pick("right_analog_to_digital", "Segunda cruceta", "La consola tenía dos crucetas: la segunda es el joystick derecho.", "enabled", "enabled=Normal", "invert x=Izquierda al revés", "invert y=Arriba al revés", "invert both=Todo al revés", "disabled=Sin usar", ours = true) }
}

private fun Sheet.fbneo() {
    picture {
        pick("vertical-mode", "Juegos en vertical", "Gira los juegos de pantalla alta para jugar con la consola de lado.", "disabled", "disabled=Sin girar", "enabled=Girar", "alternate=Girar al otro lado", reopen = true)
        pick("resolution", "Juegos de líneas", "La definición de los juegos vectoriales, como Asteroids.", "640x480", "640x480=Normal", "1280x960=Doble", "1920x1440=Triple", reopen = true)
    }
    speed {
        pick("cpu-speed-adjust", "Potencia de la máquina", "Con más, quita la lentitud del juego original. Con menos, ayuda a los que van a tirones.", "100%", "50%", "60%", "70%", "80%", "90%", "100%=Normal", "110%", "120%", "150%", "200%")
        pick("fixed-frameskip", "Saltar imágenes", "Dibuja menos imágenes para ir más ligero. Es cuántas se saltan por cada una que se ve.", "0", steps(0..5, "", "No"))
        flag("force-60hz", "Forzar 60 Hz", "Algunas máquinas iban a otra velocidad y se ven con pequeños tirones.", false, reopen = true)
    }
    sound {
        pick("sample-interpolation", "Calidad de los efectos", "Con menos, suena más áspero y gasta menos.", "4-point 3rd order", "disabled=Original", "2-point 1st order=Media", "4-point 3rd order=Alta", reopen = true)
        pick("fm-interpolation", "Calidad de la música", "Con menos, suena más áspera y gasta menos.", "4-point 3rd order", "disabled=Original", "4-point 3rd order=Alta", reopen = true)
        flag("lowpass-filter", "Sonido más suave", "Quita los agudos que molestan.", false, reopen = true)
    }
    pad { pick("analog-speed", "Rapidez de volantes", "En los juegos de conducir y de bola, cuánto se mueven con el joystick.", "100%", "25%", "50%", "75%", "100%=Normal", "150%", "200%", "300%") }
    system {
        pick("neogeo-mode", "Neo Geo", "Qué Neo Geo imitar. La de casa tiene más opciones y la europea va en inglés.", "DIPSWITCH", "DIPSWITCH=La del juego", "MVS_EUR=Recreativa europea", "MVS_USA=Recreativa americana", "MVS_JAP=Recreativa japonesa", "AES_EUR=De casa, europea", "AES_JAP=De casa, japonesa", "UNIBIOS=Universe BIOS", fresh = true)
        pick("memcard-mode", "Tarjeta de memoria", "La de la Neo Geo, para guardar en los juegos que lo permitían.", "disabled", "disabled=No", "shared=Una para todos", "per-game=Una por juego", reopen = true)
        flag("hiscores", "Guardar récords", "Recuerda las mejores puntuaciones al apagar.", true, reopen = true)
        pick("diagnostic-input", "Menú de la máquina", "Los botones que abren la configuración de la recreativa.", "Hold Start", "None=Ninguno", "Hold Start=Dejar pulsado Start", "Hold Select=Dejar pulsado Select", "Start + L + R=Start + L + R", "Select + L + R=Select + L + R")
    }
}

private fun Sheet.mame() {
    picture {
        pick("brightness", "Brillo", "Muchas recreativas se ven oscuras.", "1.0", listOf("0.6", "0.8", "1.0", "1.2", "1.4", "1.6", "2.0").map { "$it=" + if (it == "1.0") "Normal" else "${(it.toFloat() * 100).toInt()} %" }, reopen = true)
        pick("gamma", "Luz en lo oscuro", "Aclara las sombras sin quemar lo claro.", "1.0", listOf("0.6", "0.8", "1.0", "1.2", "1.4", "1.6", "2.0").map { "$it=" + if (it == "1.0") "Normal" else "${(it.toFloat() * 100).toInt()} %" }, reopen = true)
        flag("display_artwork", "Dibujos del mueble", "Enseña los marcos y fondos de la máquina, si los tienes.", true, reopen = true)
        flag("tate_mode", "Juegos en vertical", "Gira los juegos de pantalla alta para jugar con la consola de lado.", false, reopen = true)
        pick("vector_resolution", "Juegos de líneas", "La definición de los juegos vectoriales, como Asteroids.", "1024x768", "640x480=Normal", "1024x768=Alta", "1280x960=Doble", "original=Original", reopen = true)
        pick("vector_intensity", "Brillo de las líneas", "En los juegos vectoriales.", "1.5", "0.5=Muy poco", "1=Poco", "1.5=Normal", "2=Bastante", "3=Mucho", reopen = true)
    }
    speed {
        // Los números son de MAME: cuántas se salta de cada doce.
        spare("frameskip", "auto", "disabled", "4=Una de cada tres", "6=Una de cada dos", "8=Dos de cada tres")
    }
    sound {
        pick("sample_rate", "Calidad del sonido", "Con menos, gasta menos.", "48000", "22050=Baja", "44100=Media", "48000=Alta", reopen = true)
        flag("use_samples", "Sonidos grabados", "Usa los efectos que algunos juegos necesitan aparte, si los tienes.", true, reopen = true)
        flag("use_alt_sound", "Música de CD", "Cambia la música por la de la versión en CD, si la tienes.", false, reopen = true)
    }
    pad { flag("four_way_emulation", "Palanca de 4 lados", "Evita las diagonales en juegos como Pac-Man.", false) }
    system {
        pick("neogeo_bios", "Neo Geo", "Qué Neo Geo imitar.", "default", "default=La del juego", "euro=Europea", "us=Americana", "japan=Japonesa", "unibios40=Universe BIOS 4", "asia-aes=De casa", fresh = true)
        pick("autosave_hiscore", "Guardar récords", "Recuerda las mejores puntuaciones.", "default", "default=Al salir", "recursively=Todo el rato", "disabled=No")
    }
}

// ---- Consolas en 3D ----

private fun Sheet.nintendo64() {
    picture {
        pick("43screensize", "Definición", "Con más se ve más limpio. «Doble» es la que va bien con una pantalla de 640×480. $COST.", "640x480", "320x240=Original", "640x480=Doble", "960x720=Triple", "1280x960=Cuádruple", reopen = true)
        pick("aspect", "Forma de la imagen", "«Panorámica» enseña más zona a los lados. En algunos juegos falla.", "4:3", "4:3=4:3", "16:9 adjusted=Panorámica", "16:9=Estirada", reopen = true)
        pick("BilinearMode", "Texturas", "«Como en la consola» deja el grano típico de la Nintendo 64.", "standard", "standard=Suaves", "3point=Como en la consola", reopen = true)
        pick("txEnhancementMode", "Mejorar texturas", "Redibuja las texturas con más detalle. $COST.", "None", "None=No", "As Is=Sin cambiar tamaño", "X2=Doble", "X2SAI=2xSaI", "HQ2X=HQ2x", "HQ4X=HQ4x", "2xBRZ=xBRZ doble", "4xBRZ=xBRZ cuádruple", reopen = true)
        pick("MultiSampling", "Bordes suaves", "Quita los dientes de sierra. $COST.", "0", "0=No", "2=Un poco", "4=Bastante", "8=Mucho", reopen = true)
        flag("FXAA", "Bordes suaves rápidos", "Otra forma de quitarlos, que gasta menos y difumina un poco.", false, yes = "1", no = "0", reopen = true)
        pick("EnableNativeResTexrects", "Dibujos en 2D", "Arregla los retratos y letreros que salen con rayas.", "Disabled", "Disabled=Sin tocar", "Optimized=Arreglar", "Unoptimized=Arreglar del todo", reopen = true)
        flag("EnableHWLighting", "Luces mejoradas", "Calcula la luz punto a punto. $COST.", false, yes = "True", no = "False", reopen = true)
        pick("CorrectTexrectCoords", "Quitar líneas", "Quita las rayitas que salen entre las piezas de los dibujos.", "Off", "Off=No", "Auto=Automático", "Force=Siempre", reopen = true)
        flag("EnableOverscan", "Recortar bordes", "Quita las franjas negras de los lados.", true, yes = "Enabled", no = "Disabled", reopen = true)
    }
    speed {
        pick("EnableCopyColorToRDRAM", "Efectos de pantalla", "Los usan pocos juegos. Quitarlos da más velocidad.", "Async", "Off=Quitar (más rápido)", "Async=Normales", "Sync=Exactos (más lento)", reopen = true)
        pick("EnableCopyDepthToRDRAM", "Efectos de distancia", "Halos y reflejos que tapa el escenario. Quitarlos da más velocidad.", "Software", "Off=Quitar (más rápido)", "Software=Normales", "FromMem=Exactos (más lento)", reopen = true)
        flag("EnableLegacyBlending", "Transparencias rápidas", "Más velocidad a cambio de algún fallo en el agua o el humo.", true, yes = "True", no = "False", reopen = true)
        flag("EnableLODEmulation", "Texturas según distancia", "Quitarlo da algo más de velocidad.", true, yes = "True", no = "False", reopen = true)
        flag("HybridFilter", "Filtro fino", "Quítalo si el juego va justo.", true, yes = "True", no = "False", reopen = true)
        flag("ThreadedRenderer", "Dibujar aparte", "Reparte el trabajo entre dos núcleos. Más velocidad, y los botones tardan un poco más.", false, yes = "True", no = "False", reopen = true)
        flag("FrameDuping", "Repetir imágenes", "Cuando la consola no llega, repite la última en vez de frenarse.", false, yes = "True", no = "False")
        pick("CountPerOp", "Potencia", "Con un número más bajo el juego va más fluido, pero alguno se rompe.", "0", "0=Automática", "1=Mucha", "2=Normal", "3=Poca", reopen = true)
        pick("Framerate", "Imágenes por segundo", "«A tope» intenta ir siempre a 60. Rompe algunos juegos.", "Original", "Original", "Fullspeed=A tope", reopen = true)
    }
    sound { pick("rsp-plugin", "Procesar el sonido", "«Rápido» es el normal. «Exacto» arregla el sonido de algún juego, pero va mucho más lento.", "hle", "hle=Rápido", "parallel=Exacto", reopen = true) }
    pad {
        pick("pak1", "Accesorio del mando", "Lo que se enchufaba al mando: la tarjeta para guardar o el que vibraba.", "memory", "memory=Tarjeta de memoria", "rumble=Vibración", "transfer=Transfer Pak", "none=Ninguno")
        pick("astick-deadzone", "Zona muerta propia", "La que ya pone el emulador. Bájala si el joystick responde tarde.", "15", steps(0..30 step 5, " %", "Ninguna"))
        pick("astick-sensitivity", "Sensibilidad propia", "La que pone el emulador.", "100", steps(50..150 step 10, " %"))
    }
    system { flag("ForceDisableExtraMem", "Quitar el Expansion Pak", "Era una ampliación de memoria. Algún juego antiguo va mejor sin ella.", false, yes = "True", no = "False", fresh = true) }
}

private fun Sheet.playStation() {
    picture {
        pick("neon_enhancement_enable", "Definición", "«Doble» afina las figuras en 3D. Va bien en casi todos los juegos.", "disabled", "disabled=Original", "enabled=Doble", "width=Doble a lo ancho", "height=Doble a lo alto")
        flag("neon_enhancement_no_main", "Doble más rápida", "Gasta menos, pero en algunos juegos salen fallos.", false, needs = "neon_enhancement_enable" to listOf("enabled", "width", "height"))
        pick("dithering", "Punteado", "La consola mezclaba colores con puntitos. Quitarlos deja la imagen más lisa.", "enabled", "enabled=Original", "disabled=Quitar", "force=Siempre")
        pick("neon_interlace_enable_v2", "Líneas alternas", "Déjalo en automático salvo que un juego tiemble.", "auto", "auto=Automático", "disabled=No", "enabled=Sí")
        pick("show_overscan", "Bordes", "Enseña la zona que la tele tapaba.", "disabled", "disabled=Sin bordes", "auto=Automáticos", "hack=Sin huecos")
        pick("screen_centering", "Centrar la imagen", "Si el juego sale movido hacia un lado.", "auto", "auto=Automático", "game=Como lo pone el juego", "borderless=Sin bordes", "manual=A mano")
        pick("screen_centering_x", "Mover a los lados", "Hacia la izquierda o la derecha.", "0", steps(-16..16 step 4, "", "Centro"), needs = "screen_centering" to listOf("manual"))
        pick("screen_centering_y", "Mover arriba o abajo", "Hacia arriba o hacia abajo.", "0", steps(-16..16 step 4, "", "Centro"), needs = "screen_centering" to listOf("manual"))
    }
    speed {
        pick("psxclock", "Potencia", "La velocidad del procesador. Con más, algunos juegos van más fluidos; con menos, gasta menos batería.", "auto", listOf("auto=Automática") + steps(40..100 step 5, " %"))
        pick("frameskip_type", "Saltar imágenes", "Dibuja menos imágenes para ir más ligero.", "disabled", "disabled=No", "fixed_interval=Sí")
        pick("frameskip_interval", "Cuántas saltar", "Imágenes que se saltan por cada una que se ve.", "1", steps(1..5), ours = true, needs = "frameskip_type" to listOf("fixed_interval"))
        flag("cd_turbo", "Cargas rápidas", "El disco gira más deprisa. Algún juego puede fallar.", false)
        pick("gpu_thread_rendering", "Dibujar aparte", "Reparte el trabajo entre dos núcleos.", "auto", "auto=Automático", "enabled=Sí", "disabled=No", reopen = true)
        flag("spu_thread", "Sonido aparte", "Pasa el sonido a otro núcleo. Más velocidad, con algún fallo de sonido.", false, reopen = true)
    }
    sound {
        flag("spu_reverb", "Eco", "El eco de cuevas y pasillos. Quitarlo gasta menos.", true)
        pick("spu_interpolation", "Calidad del sonido", "«Original» suena como la consola. Las mejores gastan más.", "simple", "off=Ninguna", "simple=Sencilla", "gaussian=Original", "cubic=La más clara")
        flag("nocdaudio", "Música del disco", "La que iba grabada como en un CD de música.", true)
        flag("noxadecoding", "Voces y vídeos", "El sonido de los vídeos y muchas voces.", true)
    }
    pad {
        pick("app_pad", "Tipo de mando", "Los juegos más antiguos no entienden el mando con joysticks: si no responden, elige «Sin joysticks».", "dualshock", "dualshock=DualShock", "standard=Sin joysticks", own = true)
        pick("multitap", "Más de 2 jugadores", "El adaptador para conectar más mandos.", "disabled", "disabled=No", "port 1=En el puerto 1", "port 2=En el puerto 2", "ports 1 and 2=En los dos", reopen = true)
    }
    system {
        pick("region", REGIONS, "Cámbiala solo si el juego va demasiado deprisa o despacio.", "auto", "auto=Automática", "NTSC=América y Japón", "PAL=Europa", reopen = true)
        flag("show_bios_bootlogo", "Logo de PlayStation", "Enseña el arranque de la consola, si tienes su BIOS.", false, fresh = true)
        pick("bios", "BIOS", "«Sin BIOS» arregla algún juego, aunque la tengas.", "auto", "auto=La que tengas", "HLE=Sin BIOS", fresh = true)
        pick("memcard2", "Tarjeta de memoria 2", "La primera tarjeta siempre es solo de cada juego.", "shared", "shared=Una para todos", "serial=Una por juego", "none=Ninguna", reopen = true)
    }
}

private fun Sheet.psp() {
    picture {
        pick("internal_resolution", "Definición", "La original se ve borrosa. «Doble» va bien en casi todos los juegos; si uno va lento, bájala.", "960x544", "480x272=Original", "960x544=Doble", "1440x816=Triple", "1920x1088=Cuádruple", ours = true)
        pick("texture_filtering", "Texturas", "«Nítidas» deja ver los píxeles y va bien en juegos de dibujos.", "Auto", "Auto=Automáticas", "Nearest=Nítidas", "Linear=Suaves", "Auto max quality=Máxima calidad")
        pick("texture_anisotropic_filtering", "Texturas a lo lejos", "Afina los suelos y carreteras. Si va justo, quítalo.", "16x", "disabled=Sin afinar", "2x=Un poco", "4x=Bastante", "8x=Mucho", "16x=Al máximo")
        pick("texture_scaling_level", "Mejorar texturas", "Las redibuja con más detalle. Puede dar tirones al aparecer cosas nuevas. $COST.", "disabled", "disabled=No", "2x=Doble", "3x=Triple", "4x=Cuádruple", "5x=Quíntuple")
        pick("texture_scaling_type", "Cómo mejorarlas", "Cada forma tiene su estilo.", "xbrz", "xbrz=xBRZ", "hybrid=Mixta", "bicubic=Suave", "hybrid_bicubic=Mixta y suave", needs = "texture_scaling_level" to listOf("2x", "3x", "4x", "5x"))
        flag("texture_deposterize", "Suavizar degradados", "Quita las franjas de color al mejorar texturas.", false, needs = "texture_scaling_level" to listOf("2x", "3x", "4x", "5x"))
        flag("smart_2d_texture_filtering", "Dibujos más limpios", "Quita las rayas que salen en algunos juegos en 2D.", false)
        pick("depth_raster", "Destellos del sol", "Esconde los destellos cuando algo tapa el sol. «No» gasta menos.", "default", "default=Automáticos", "auto=Según el juego", "low=Sencillos", "off=No", "always_on=Siempre")
    }
    speed {
        pick("frameskip", "Saltar imágenes", "Dibuja menos imágenes para ir más ligero. Con 1 suele bastar.", "disabled", "disabled=No", "1", "2", "3", "4")
        flag("auto_frameskip", "Solo si hace falta", "Salta imágenes solo cuando el juego va lento.", false, needs = "frameskip" to listOf("1", "2", "3", "4"))
        flag("skip_buffer_effects", "Quitar efectos pesados", "Mucho más rápido, pero en algunos juegos no se ve nada o faltan cosas.", false)
        flag("skip_gpu_readbacks", "No releer la imagen", "Más rápido. Algún juego lo necesita y saldrá mal.", false)
        pick("lower_resolution_for_effects", "Efectos sencillos", "Dibuja los brillos y difuminados con menos detalle.", "disabled", "disabled=No", "Safe=Un poco", "Balanced=Bastante", "Aggressive=Mucho")
        pick("locked_cpu_speed", "Potencia de la PSP", "Con más, algunos juegos van más fluidos, si la consola puede. Con menos, gasta menos.", "disabled", "disabled=La del juego", "222MHz=222 MHz", "266MHz=266 MHz", "333MHz=333 MHz", "444MHz=444 MHz", "555MHz=555 MHz", "666MHz=666 MHz")
        flag("frame_duplication", "Repetir imágenes", "Hace más regular el movimiento de los juegos que van a 30.", true)
        pick("inflight_frames", "Imágenes en cola", "Con menos, los botones responden antes, pero va más justo.", "Up to 1", "No buffer=Ninguna", "Up to 1=Una", "Up to 2=Dos", reopen = true)
        pick("io_timing_method", "Lectura del juego", "«Como el disco» arregla algún juego que se cuelga al cargar.", "Fast", "Fast=Rápida", "Host=Normal", "Simulate UMD delays=Como el disco", reopen = true)
    }
    pad {
        pick("button_preference", "Botón de aceptar", "En los menús de la consola y de muchos juegos. En Japón era el círculo.", "Cross", "Cross=✕", "Circle=○", fresh = true)
        flag("analog_is_circular", "Joystick redondo", "Actívalo si en diagonal el personaje va más lento.", false)
    }
    system {
        pick("language", "Idioma", "El de la consola. Muchos juegos lo usan para elegir el suyo.", "Automatic", "Automatic=Automático", "Spanish=Español", "English=Inglés", "French=Francés", "German=Alemán", "Italian=Italiano", "Portuguese=Portugués", "Dutch=Holandés", "Russian=Ruso", "Japanese=Japonés", "Korean=Coreano", fresh = true)
        pick("psp_model", "Modelo de PSP", "La 1000 tenía menos memoria. Algún juego antiguo la prefiere.", "psp_2000_3000", "psp_1000=PSP-1000", "psp_2000_3000=PSP-2000 y 3000", fresh = true)
        flag("fast_memory", "Memoria rápida", "Quítalo solo si un juego se cierra: va más seguro, pero más lento.", true, reopen = true)
        flag("ignore_bad_memory_access", "Seguir tras un fallo", "Si el juego hace algo raro, sigue en vez de pararse.", true, reopen = true)
        flag("memstick_inserted", "Tarjeta puesta", "Sin la tarjeta de memoria, los juegos no pueden guardar.", true)
    }
}

/** [arcade]: NAOMI y Atomiswave, que son una Dreamcast metida en una máquina recreativa. */
private fun Sheet.dreamcast(arcade: Boolean) {
    picture {
        pick("internal_resolution", "Definición", "«Original» ya llena una pantalla de 640×480. $COST.", "640x480", "320x240=La mitad", "640x480=Original", "960x720=Una vez y media", "1280x960=Doble", "1920x1440=Triple")
        flag("widescreen_hack", "Pantalla ancha", "Enseña más zona a los lados. Algunos juegos dejan huecos.", false)
        pick("alpha_sorting", "Transparencias", "«Rápidas» da más velocidad, con fallos en el humo o el agua.", "per-triangle (normal)", "per-strip (fast, least accurate)=Rápidas", "per-triangle (normal)=Normales")
        pick("texture_filtering", "Texturas", "«Nítidas» deja ver los píxeles y va bien en juegos de lucha en 2D.", "0", "0=Del juego", "1=Nítidas", "2=Suaves", reopen = true)
        pick("anisotropic_filtering", "Texturas a lo lejos", "Afina los suelos y carreteras.", "4", "off=Sin afinar", "2=Un poco", "4=Bastante", "8=Mucho", "16=Al máximo", reopen = true)
        flag("mipmapping", "Texturas según distancia", "Quitarlo deja lo lejano más definido, pero parpadea.", true)
        flag("fog", "Niebla", "Quitarla da algo más de velocidad.", true)
        flag("volume_modifier_enable", "Sombras y luces", "Las sombras de los personajes. Quitarlas da más velocidad.", true)
        flag("pvr2_filtering", "Imagen de la época", "Añade el suavizado que hacía la propia consola.", false)
        flag("fix_upscale_bleeding_edge", "Arreglar bordes", "Quita rayas al subir la definición. Quítalo si los dibujos en 2D salen deformados.", true)
        if (!arcade) pick("cable_type", "Cable", "Con «VGA» muchos juegos se ven más nítidos, y alguno no arranca.", "TV (Composite)", "TV (Composite)=Tele normal", "TV (RGB)=Euroconector", "VGA", fresh = true)
    }
    speed {
        pick("auto_skip_frame", "Saltar si hace falta", "Salta imágenes solo cuando el juego va lento.", "disabled", "disabled=No", "some=Algunas", "more=Las que sean")
        pick("frame_skipping", "Saltar siempre", "Imágenes que se saltan por cada una que se ve.", "disabled", "disabled=No", "1", "2", "3")
        pick("sh4clock", "Potencia", "La de la consola es 200. Con menos, los juegos que van a tirones pueden ir mejor.", "200", steps(100..200 step 20, " MHz").map { if (it.startsWith("200")) "200=Normal" else it } + listOf("250=250 MHz", "300=300 MHz"))
        if (!arcade) flag("gdrom_fast_loading", "Cargas rápidas", "El disco se lee más deprisa. Algún juego puede fallar.", false)
        flag("delay_frame_swapping", "Esperar a la imagen", "Evita parpadeos en los vídeos. Quitarlo da más velocidad.", true)
        flag("threaded_rendering", "Dibujar aparte", "Reparte el trabajo entre dos núcleos.", true, reopen = true)
    }
    sound {
        flag("enable_dsp", "Efectos de sonido", "El eco y otros efectos. Quitarlos da más velocidad.", true, reopen = true)
        if (!arcade) flag("vmu_sound", "Pitidos de la VMU", "Los que hacía la tarjeta de memoria del mando.", false)
    }
    pad {
        if (!arcade) pick("device_port1_slot2", "Accesorio del mando", "Lo que va en el segundo hueco del mando.", "Purupuru", "Purupuru=Vibración", "VMU=Otra tarjeta", "None=Ninguno", reopen = true)
        flag("digital_triggers", "Gatillos sin recorrido", "Actívalo si tus gatillos solo se notan pulsados o sueltos.", false)
        pick("analog_stick_deadzone", "Zona muerta propia", "La que ya pone el emulador.", "15%", "0%=Ninguna", "5%=5 %", "10%=10 %", "15%=15 %", "20%=20 %", "25%=25 %", "30%=30 %")
        if (arcade) flag("allow_service_buttons", "Botones de servicio", "Apretando el joystick izquierdo entras en el menú de la máquina, donde está la dificultad.", false)
    }
    system {
        if (arcade) {
            pick("region", REGIONS, "La de la máquina. En muchos juegos cambia el idioma, y alguno solo arranca con la suya.", "USA", "USA=América", "Europe=Europa", "Japan=Japón", fresh = true)
            pick("force_freeplay", "Monedas", "En NAOMI puedes jugar gratis y empezar con START. En Atomiswave se echan siempre con SELECT.", "enabled", "enabled=Gratis", "disabled=Con SELECT", fresh = true)
            return@system
        }
        pick("language", "Idioma", "El de la consola. Muchos juegos lo usan para elegir el suyo.", "English", "Default=El de la consola", "Spanish=Español", "English=Inglés", "French=Francés", "German=Alemán", "Italian=Italiano", "Japanese=Japonés", fresh = true)
        pick("region", REGIONS, "Cámbiala si el juego dice que no es de tu zona.", "USA", "Default=La de la consola", "Europe=Europa", "USA=América", "Japan=Japón", fresh = true)
        pick("broadcast", "Tipo de tele", "Los juegos europeos van más finos con la americana.", "NTSC", "NTSC=Americana", "PAL=Europea", "Default=La de la consola", fresh = true)
        flag("hle_bios", "Sin BIOS", "Arranca sin el archivo de la consola, aunque lo tengas.", false, fresh = true)
        flag("vmu1_screen_display", "Ver la VMU", "Enseña la pantallita de la tarjeta de memoria encima del juego.", false)
        pick("vmu1_screen_position", "Dónde ponerla", "En qué esquina.", "Upper Left", "Upper Left=Arriba izquierda", "Upper Right=Arriba derecha", "Lower Left=Abajo izquierda", "Lower Right=Abajo derecha", needs = "vmu1_screen_display" to listOf("enabled"))
        pick("vmu1_screen_size_mult", "Tamaño", "Lo grande que se ve.", "1x", "1x=Pequeña", "2x=Mediana", "3x=Grande", "4x=Muy grande", needs = "vmu1_screen_display" to listOf("enabled"))
    }
}

private fun Sheet.gameCube() {
    picture {
        pick("efb_scale", "Definición", "«Original» ya llena una pantalla de 640×480. $COST.", "1", "1=Original", "2=Doble", "3=Triple", "4=Cuádruple")
        pick("widescreen", "Forma en Wii", "La Wii deja elegir la forma de la tele. Con 4:3 no salen franjas en tu pantalla.", "enabled", "disabled=4:3", "enabled=Panorámica", fresh = true, wii = true)
        pick("aspect_ratio", "Forma de la imagen", "Cómo se coloca en la pantalla.", "3", "3=Llenar el hueco", "0=Automática", "2=Siempre 4:3", "1=Siempre panorámica")
        flag("widescreen_hack", "Más zona a los lados", "Para juegos de GameCube que no eran panorámicos. En algunos faltan cosas en los bordes.", false)
        pick("anti_aliasing", "Bordes suaves", "Quita los dientes de sierra. $COST.", "0", "0=No", "1=Un poco", "2=Bastante", "3=Mucho", reopen = true)
        pick("max_anisotropy", "Texturas a lo lejos", "Afina los suelos y carreteras.", "0", "0=Sin afinar", "1=Un poco", "2=Bastante", "3=Mucho", "4=Al máximo")
        pick("force_texture_filtering_mode", "Texturas", "«Nítidas» deja ver los píxeles.", "0", "0=Del juego", "1=Nítidas", "2=Suaves")
        flag("disable_copy_filter", "Imagen más nítida", "Quita el difuminado que la consola ponía para las teles antiguas.", true)
        flag("pixel_lighting", "Luces mejoradas", "Calcula la luz punto a punto. $COST.", false)
        flag("disable_fog", "Quitar la niebla", "Se ve más lejos. Algún juego queda raro.", false)
    }
    speed {
        pick("cpu_clock_rate", "Potencia", "Con menos, muchos juegos pesados dejan de ir a tirones. Con más, algunos van más fluidos.", "1.00", "0.50=50 %", "0.60=60 %", "0.70=70 %", "0.80=80 %", "0.90=90 %", "1.00=Normal", "1.50=150 %", "2.00=200 %")
        pick("shader_compilation_mode", "Tirones al salir algo", "Al salir algo nuevo hay un tirón. «Sin esperar» lo quita, pero tarda un instante en verse.", "0", "0=Normales", "3=Sin esperar", "2=Mixto (gráfica potente)", "1=Ninguno (muy potente)", reopen = true)
        flag("wait_for_shaders", "Preparar al empezar", "Tarda más en abrir, y luego hay menos tirones.", false, reopen = true)
        flag("main_cpu_thread", "Usar dos núcleos", "Mucho más rápido. Quítalo solo si un juego se cuelga.", true, reopen = true)
        flag("fast_disc_speed", "Cargas rápidas", "El disco se lee más deprisa. Algún juego puede fallar.", false, reopen = true)
        flag("vi_skip", "Saltar imágenes", "Cuando la consola no llega, se salta alguna para que el juego no se frene.", false)
        flag("efb_access_enable", "Leer la imagen", "Lo necesitan algunos juegos, como Super Mario Galaxy para apuntar. Va más lento.", false)
        flag("efb_to_texture", "Efectos rápidos", "Quítalo si faltan efectos o salen mal. Sin él va más lento.", true)
        pick("texture_cache_accuracy", "Texturas que cambian", "Sube a «Seguras» si salen letras o dibujos equivocados.", "128", "128=Rápidas", "512=Intermedias", "0=Seguras")
        flag("bbox_enabled", "Efectos de papel", "Lo necesita Paper Mario. En los demás, déjalo quitado.", false)
    }
    sound { pick("call_back_audio_method", "Cómo suena", "Si oyes cortes, prueba otra.", "1", "0=Directo", "1=Imagen a imagen", reopen = true) }
    pad {
        pick("wiimote_default_device", "Mando de Wii", "Cada juego de Wii pide el suyo. Mira cuál dibuja al empezar.", "nunchuk", "nunchuk=Wiimote y Nunchuk", "sideways=Wiimote de lado", "upright=Wiimote", "classic_pro=Mando clásico", "gamecube=Mando de GameCube", "motionplus_nunchuk=MotionPlus y Nunchuk", own = true, ours = true, wii = true)
        pick("ir_mode", "Puntero", "Se mueve con el joystick derecho. «Vuelve al centro» lo centra al soltarlo.", "1", "1=Vuelve al centro", "0=Se queda donde está", wii = true)
        pick("ir_yaw", "Puntero a los lados", "Hasta dónde llega de izquierda a derecha.", "25", "10=Muy corto", "15=Corto", "20=Algo corto", "25=Normal", "30=Algo largo", "40=Largo", "50=Muy largo", wii = true)
        pick("ir_pitch", "Puntero arriba y abajo", "Hasta dónde llega de arriba abajo.", "25", "10=Muy corto", "15=Corto", "20=Algo corto", "25=Normal", "30=Algo largo", "40=Largo", "50=Muy largo", wii = true)
        pick("swing_modifier", "Agitar el mando", "Mientras aprietas ese botón, el joystick derecho agita el Wiimote.", "Disabled", "Disabled=No", "L2", "R2", "L1", "R1", "R3", wii = true)
    }
    system {
        pick("language", "Idioma", "El de la consola. Muchos juegos europeos lo usan.", "1", "4=Español", "1=Inglés", "3=Francés", "2=Alemán", "5=Italiano", "6=Holandés", "0=Japonés", fresh = true)
        flag("pal60", "Juegos europeos a 60", "Si no, van a 50 imágenes por segundo.", true, fresh = true)
        flag("progressive_scan", "Imagen progresiva", "Más nítida en los juegos que la tenían.", true, fresh = true)
        flag("skip_gc_bios", "Saltar el logo", "Entra directo al juego, sin el cubo de GameCube.", true, fresh = true)
    }
}

private fun Sheet.playStation2() {
    picture {
        pick("upscale", "Definición", "«Original» es la más rápida, y suficiente para una pantalla de 640×480. $COST.", "1x", "1x=Original", "2x=Doble", "3x=Triple", "4x=Cuádruple")
        pick("aspect_ratio", "Forma de la imagen", "Cómo se coloca en la pantalla.", "Auto 4:3/3:2", "Auto 4:3/3:2=Automática", "4:3=4:3", "16:9=Panorámica", "Stretch=Estirada")
        flag("widescreen_patches", "Panorámica de verdad", "Enseña más zona a los lados, en los juegos que lo permiten.", false, reopen = true)
        pick("texture_filtering", "Texturas", "«Nítidas» deja ver los píxeles.", "Bilinear (PS2)", "Bilinear (PS2)=Del juego", "Nearest=Nítidas", "Bilinear (Forced)=Suaves", "Bilinear (Forced excluding sprites)=Suaves menos dibujos", reopen = true)
        pick("anisotropic_filtering", "Texturas a lo lejos", "Afina los suelos y carreteras.", "0", "0=Sin afinar", "2=Un poco", "4=Bastante", "8=Mucho", "16=Al máximo", reopen = true)
        flag("fxaa", "Bordes suaves", "Quita los dientes de sierra y difumina un poco.", false, reopen = true)
        pick("deinterlacing", "Quitar temblores", "Muchos juegos dibujan media imagen cada vez y tiemblan. Prueba otra si lo notas.", "Automatic", "Automatic=Automático", "Off=No", "Weave TFF=Juntar líneas", "Bob TFF=Alternar líneas", "Blend TFF=Mezclar líneas", "Adaptive TFF=Según el movimiento", reopen = true)
        flag("no_interlacing_patches", "Imagen completa", "Dibuja siempre la imagen entera, en los juegos que lo permiten. La más nítida.", false, reopen = true)
        flag("pcrtc_antiblur", "Imagen más nítida", "Quita el difuminado que algunos juegos ponían para las teles antiguas.", true, reopen = true)
        pick("dithering", "Punteado", "La consola mezclaba colores con puntitos.", "Unscaled", "Unscaled=Original", "Scaled=Más fino", "Off=Quitar", reopen = true)
    }
    speed {
        pick("ee_cycle_rate", "Potencia", "Con menos, los juegos que van lentos pueden mejorar mucho. Alguno va a tirones o se rompe.", "100%", "50%=50 %", "60%=60 %", "75%=75 %", "100%=Normal", "130%=130 %", "180%=180 %", reopen = true)
        pick("ee_cycle_skip", "Saltar trabajo", "Da velocidad en los juegos más pesados. Con mucho, falla el movimiento.", "disabled", "disabled=No", "mild=Un poco", "moderate=Bastante", "maximum=Mucho", reopen = true)
        pick("blending_accuracy", "Transparencias", "«Rápidas» da más velocidad, con fallos en luces y humo.", "Basic", "Minimum=Rápidas", "Basic=Normales", "Medium=Mejores", "High=Muy buenas", "Full=Casi exactas", reopen = true)
        pick("hw_download_mode", "Releer la imagen", "Cuesta mucho en una portátil. Con menos va más rápido, y pueden faltar efectos.", "Accurate", "Accurate=Exacto", "Disable Readbacks=Sin copiar", "Unsynchronized=Sin esperar", "Disabled=No releer", reopen = true)
        pick("vu1_thread", "Usar otro núcleo", "Reparte el trabajo de las figuras en 3D.", "auto", "auto=Automático", "on=Sí", "off=No", reopen = true)
        flag("instant_vu1", "Figuras al momento", "Rápido y seguro en casi todos los juegos.", true, reopen = true)
        flag("mipmapping", "Texturas según distancia", "Quitarlo da algo de velocidad. A lo lejos pueden salir mal.", true, reopen = true)
    }
    pad { pick("multitap", "Más de 2 jugadores", "El adaptador para conectar más mandos.", "disabled", "disabled=No", "port1=En el puerto 1", "port2=En el puerto 2", "both=En los dos", reopen = true) }
    system { flag("fast_boot", "Saltar el logo", "Entra directo al juego, sin el arranque de la consola.", true, fresh = true) }
}

private fun Sheet.saturn() {
    picture {
        pick("resolution_mode", "Definición", "Con más, las figuras en 3D se ven más limpias. $COST.", "original", "original=La de la consola", "2x=Doble", "4x=Cuádruple", reopen = true)
        pick("polygon_mode", "Dibujos de las figuras", "La Saturn las hacía con cuatro lados. Si salen torcidos, prueba los fieles, que gastan más.", "perspective_correction", "perspective_correction=Rápidos", "cpu_tesselation=Fieles", reopen = true)
        pick("rbg_resolution_mode", "Definición de los suelos", "Los suelos que giran, como el ring de los juegos de lucha.", "original", "original=La de la consola", "2x=Doble", "Fit_to_emulation=Como las figuras")
    }
    speed {
        pick("frameskip", "Saltar imágenes", "Si la consola no llega, dibuja menos imágenes para que el juego no vaya lento.", "enabled", "enabled=Cuando haga falta", "disabled=Nunca")
        flag("rbg_use_compute_shader", "Suelos con la gráfica", "Los que giran los calcula la tarjeta gráfica. Con algunas va más rápido y con otras, peor.", false, reopen = true)
    }
    pad {
        pick("app_pad", "Tipo de mando", "El de joystick solo lo entienden algunos juegos, como NiGHTS. Con los demás puede no responder.", "Saturn Pad", "Saturn Pad=Normal", "3D Pad=Con joystick", own = true)
        flag("multitap_port1", "Más de 2 jugadores", "El adaptador para seis mandos. Actívalo solo en los juegos que lo usan.", false)
    }
    system {
        pick("system_language", "Idioma", "El de la consola. Algunos juegos europeos lo usan para elegir el suyo.", "english", "spanish=Español", "english=Inglés", "french=Francés", "deutsch=Alemán", "italian=Italiano", "japanese=Japonés", fresh = true)
        pick("addon_cart", "Cartucho de memoria", "Lo piden algunos juegos de lucha. Casi todos quieren el de 4 MB.", "4M_extended_ram", "4M_extended_ram=De 4 MB", "1M_extended_ram=De 1 MB", fresh = true)
    }
}

private fun Sheet.threeDo() {
    picture {
        flag("high_resolution", "Doble definición", "Las figuras se ven más limpias. $COST, y en algún juego deja rayas.", false)
        flag("vdlp_bypass_clut", "Colores sencillos", "Va más ligero, pero en algunos juegos los colores salen mal.", false)
    }
    speed {
        pick("cpu_overclock", "Potencia", "Con más, muchos juegos van más fluidos que en la consola. Alguno puede ir demasiado deprisa.", "1.0x (12.50Mhz)", "1.0x (12.50Mhz)=Normal", "1.2x (15.00Mhz)=Un poco más", "1.5x (18.75Mhz)=La mitad más", "2.0x (25.00Mhz)=El doble", "3.0x (37.50Mhz)=El triple", "4.0x (50.00Mhz)=Cuatro veces", fresh = true)
        pick("cel_speed", "Potencia al dibujar", "Lo mismo, pero solo para dibujar las figuras.", "1x", "1x=Normal", "1.5x=La mitad más", "2x=El doble", "4x=Cuatro veces", "unlimited=Sin límite")
        pick("cd_speed", "Lector de discos", "Con más, las cargas son más cortas. En algún juego, los vídeos pueden ir mal.", "2x", "2x=Normal", "4x=El doble", "8x=Cuatro veces", "16x=Ocho veces")
        flag("dsp_threaded", "Repartir el trabajo", "Hace el sonido en otra parte del procesador. Va más ligero, pero alguno puede fallar.", false)
    }
    system { pick("region", "Tele", "Las europeas enseñaban más líneas, a 50 imágenes por segundo. Casi todos los juegos son para las americanas.", "ntsc", "ntsc=Americana y japonesa", "pal1=Europea", "pal2=Europea ancha", fresh = true) }
}

// ---- Dos pantallas ----

private fun Sheet.nintendo3ds(wide: Boolean) {
    picture {
        pick("resolution_factor", "Definición", "«Original» ya se ve bien en una pantalla de 640×480. $COST.", "1", "1=Original", "2=Doble", "3=Triple", "4=Cuádruple")
        pick("layout_option", "Pantallas", "Cómo se colocan las dos.", if (wide) "side_by_side" else "default", "side_by_side=Una al lado de otra", "default=Una sobre otra", "large_screen=Una grande", "single_screen=Solo una", ours = true)
        pick("swap_screen", "Pantalla principal", "La que se ve grande, o la única que se ve.", "Top", "Top=La de arriba", "Bottom=La de abajo", needs = "layout_option" to listOf("large_screen", "single_screen"))
        pick("large_screen_proportion", "Tamaño de la grande", "Cuántas veces es más grande que la otra.", "4.00", "1.50=1,5 veces", "2.00=2 veces", "2.50=2,5 veces", "3.00=3 veces", "4.00=4 veces", "5.00=5 veces", needs = "layout_option" to listOf("large_screen"))
        pick("texture_filter", "Mejorar texturas", "Las redibuja con más detalle. $COST.", "none", "none=No", "Bicubic=Suave", "xBRZ", "MMPX", "ScaleForce", "Anime4K", reopen = true)
        pick("texture_sampling", "Texturas", "«Nítidas» deja ver los píxeles.", "GameControlled", "GameControlled=Del juego", "NearestNeighbor=Nítidas", "Linear=Suaves", reopen = true)
        pick("render_3d", "Efecto 3D", "Con gafas de colores rojo y celeste, o en un visor.", "off", "off=No", "anaglyph=Gafas de colores", "side-by-side=Una junto a otra", "cardboard=Visor de cartón", reopen = true)
        pick("factor_3d", "Cuánto 3D", "La rueda que tenía la consola.", "0", steps(0..100 step 20, " %", "Nada"), needs = "render_3d" to listOf("anaglyph", "side-by-side", "cardboard"))
    }
    speed {
        pick("cpu_clock_percentage", "Potencia", "Con menos, los juegos que van lentos pueden mejorar. Con más, algunos van más fluidos.", "100", "25=25 %", "50=50 %", "75=75 %", "100=Normal", "125=125 %", "150=150 %", "200=200 %", reopen = true)
        flag("shaders_accurate_mul", "Cálculo exacto", "Quitarlo da más velocidad. En algún juego salen figuras mal.", true, reopen = true)
        flag("use_hw_shader", "Usar la gráfica", "Mucho más rápido. Quítalo solo si el juego sale mal.", true, reopen = true)
        flag("use_disk_shader_cache", "Recordar efectos", "La segunda vez que juegas hay menos tirones.", true, reopen = true)
    }
    sound {
        pick("audio_emulation", "Sonido", "«Exacto» necesita archivos de la consola y va más lento.", "hle", "hle=Rápido", "lle=Exacto", "lle_multithread=Exacto, en dos núcleos", reopen = true)
        pick("input_type", "Micrófono", "Lo que oye el juego.", "auto", "auto=Nada", "static_noise=Ruido, como soplar", reopen = true)
    }
    pad {
        pick("analog_function", "Joystick derecho", "Puede mover la cámara, el puntero de la pantalla táctil, o las dos cosas.", "c_stick_and_touchscreen", "c_stick_and_touchscreen=Cámara y puntero", "c_stick=Solo cámara", "touchscreen_pointer=Solo puntero", reopen = true)
        pick("analog_deadzone", "Zona muerta propia", "La que ya pone el emulador.", "15", steps(0..30 step 5, " %", "Ninguna"), reopen = true)
    }
    system {
        pick("language_value", "Idioma", "El de la consola. Casi todos los juegos lo usan para elegir el suyo.", "English", "Spanish=Español", "English=Inglés", "French=Francés", "German=Alemán", "Italian=Italiano", "Portuguese=Portugués", "Dutch=Holandés", "Russian=Ruso", "Japanese=Japonés", fresh = true)
        pick("region_value", REGIONS, "Cámbiala si el juego dice que no es de tu zona.", "Auto", "Auto=Automática", "Europe=Europa", "USA=América", "Japan=Japón", fresh = true)
        pick("is_new_3ds", "Modelo", "La New 3DS era más potente. Con la original, algunos juegos gastan menos.", "New 3DS", "New 3DS", "Old 3DS=3DS original", fresh = true)
    }
}

/** El de repuesto para los procesadores que no son ARM. Mismos ajustes que Azahar, pero llama distinto a los valores. */
private fun Sheet.citra(wide: Boolean) = picture {
    pick("resolution_factor", "Definición", "«Original» ya se ve bien en una pantalla de 640×480. $COST.", "1x (Native)", "1x (Native)=Original", "2x=Doble", "3x=Triple", ours = true)
    pick("layout_option", "Pantallas", "Cómo se colocan las dos.", if (wide) "Side by Side" else "Default Top-Bottom Screen", "Side by Side=Una al lado de otra", "Default Top-Bottom Screen=Una sobre otra", "Large Screen, Small Screen=Grande la de arriba", "Single Screen Only=Solo la de arriba", ours = true)
}

private fun Sheet.nintendoDs(wide: Boolean) {
    val big = listOf("hybrid-top", "hybrid-bottom", "largescreen-top", "largescreen-bottom", "flipped-hybrid-top")
    picture {
        pick("screen_layout1", "Pantallas", "Cómo se colocan las dos.", if (wide) "left-right" else "top-bottom", "left-right=Una al lado de otra", "right-left=Al lado, al revés", "top-bottom=Una sobre otra", "bottom-top=Encima, al revés", "largescreen-top=Grande la de arriba", "largescreen-bottom=Grande la de abajo",
            "hybrid-top=Grande arriba y las dos", "hybrid-bottom=Grande abajo y las dos", "flipped-hybrid-top=Lo mismo, a la derecha", "top=Solo la de arriba", "bottom=Solo la de abajo", "rotate-left=Como un libro", "rotate-right=Libro, al otro lado", ours = true)
        pick("hybrid_ratio", "Tamaño de la grande", "Cuántas veces es más grande que las otras.", "2", "2=2 veces", "3=3 veces", needs = "screen_layout1" to big)
        pick("hybrid_small_screen", "Pantallas pequeñas", "Lo que se ve al lado de la grande.", "both", "both=Las dos", "one=Solo la otra", needs = "screen_layout1" to big.filter { "hybrid" in it })
        pick("screen_gap", "Hueco entre pantallas", "Algunos juegos cuentan con la separación que había en la consola.", "0", steps(0..90 step 15, " puntos", "Ninguno"), needs = "screen_layout1" to listOf("top-bottom", "bottom-top", "rotate-left", "rotate-right"))
        pick("show_cursor", "Puntero", "El dedo que mueves con el joystick derecho por la pantalla táctil.", "disabled", "disabled=Oculto", "touching=Al tocar", "timeout=Al moverlo", "always=Siempre")
    }
    speed {
        flag("jit_enable", "Motor rápido", "Quítalo solo si un juego se cuelga: va mucho más lento.", true, reopen = true)
        flag("threaded_renderer", "Dibujar aparte", "Reparte el trabajo entre dos núcleos.", true)
        flag("jit_fast_memory", "Memoria rápida", "Suele dar algo más de velocidad. Si un juego se ve en negro o se cierra, quítala.", false, reopen = true, ours = true)
    }
    sound {
        pick("audio_interpolation", "Calidad del sonido", "Rellena los sonidos para que raspen menos.", "disabled", "disabled=Original", "linear=Sencilla", "cosine=Buena", "cubic=Muy buena", "gaussian=La más suave")
        pick("mic_input", "Micrófono", "Lo que oye el juego al apretar el botón del micrófono (L2). «Soplar» sirve para casi todos.", "blow", "blow=Soplar", "noise=Ruido", "silence=Nada", ours = true)
        pick("mic_input_active", "Botón del micrófono", "Cuándo escucha.", "hold", "hold=Mientras se pulsa", "toggle=Encender y apagar", "always=Siempre")
    }
    pad {
        pick("joystick_cursor_maxspeed", "Rapidez del puntero", "Cuánto corre por la pantalla táctil.", "3", steps(1..9))
        pick("joystick_cursor_response", "Precisión del puntero", "«Fina» va despacio al mover poco el joystick.", "200", "200=Fina", "100=Directa")
        pick("joystick_cursor_deadzone", "Zona muerta puntero", "Súbela si el puntero se mueve solo.", "5", steps(0..30 step 5, " %", "Ninguna"))
        pick("slot2_device", "Hueco de Game Boy", "Lo que se ponía en la ranura de abajo.", "auto", "auto=Automático", "rumble-pak=Vibración", "expansion-pak=Más memoria", fresh = true)
    }
    system {
        pick("firmware_language", "Idioma", "El de la consola. Muchos juegos lo usan para elegir el suyo.", "auto", "auto=Automático", "es=Español", "en=Inglés", "fr=Francés", "de=Alemán", "it=Italiano", "ja=Japonés", fresh = true)
        pick("firmware_favorite_color", "Color favorito", "El que se ponía al estrenar la consola. Algunos juegos lo usan.", "0", "0=Gris", "2=Rojo", "3=Rosa", "4=Naranja", "5=Amarillo", "7=Verde claro", "8=Verde", "10=Celeste", "11=Azul", "13=Morado", fresh = true)
        pick("firmware_birth_month", "Mes de tu cumpleaños", "Algunos juegos te felicitan.", "default", listOf("default=Sin decir") + listOf("Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre").mapIndexed { i, m -> "${i + 1}=$m" }, fresh = true)
        pick("firmware_birth_day", "Día de tu cumpleaños", "El día del mes.", "default", listOf("default=Sin decir") + steps(1..31), fresh = true)
        pick("boot_mode", "Menú de la DS", "«Pasar por él» enseña el arranque, si tienes los archivos de la consola.", "direct", "direct=Directo al juego", "native=Pasar por él", fresh = true)
    }
}
