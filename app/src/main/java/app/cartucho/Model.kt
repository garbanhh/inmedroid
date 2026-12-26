package app.cartucho

class Console(
    val id: String, val name: String, val short: String, val folder: String,
    val color: Long, val dark: Long, val ratio: Float,
    val emulator: String, val why: String,
    /** Extensiones que solo usa esta consola: bastan para reconocer el juego en cualquier carpeta. */
    val own: Set<String>,
    /** Extensiones compartidas con otras consolas: solo valen dentro de la carpeta de la consola. */
    val shared: Set<String>,
    val aliases: Set<String>,
) {
    /** Si sus juegos pueden venir en varios discos. A las demás no se les pregunta: el emulador de ColecoVision se cierra al contestar. */
    val discs get() = "m3u" in shared || "fds" in own
    /** Un juego puede ir en varios archivos, que se abren a la vez o uno detrás de otro. */
    val parts get() = "m3u" in shared || id in PIECED
}

/** [key] es el título en mayúsculas y sin acentos: sirve para ordenar y buscar rápido entre miles de juegos. */
data class Game(val console: String, val title: String, val uri: String, val file: String, val key: String = plain(title),
    /** Con qué nombre se conoce: de él salen el título, la carátula y la versión. Suele ser el del archivo; uno sacado de un .zip de la nube conserva el que tenía allí. */
    val name: String = file) {
    fun named(n: String) = if (n == name) this else Game(console, Classifier.title(n, console), uri, file, name = n)
    /** De qué juego es una versión: ver [bond]. Se calcula la primera vez que hace falta, o viene de la lista preparada. */
    @Volatile var bond = 0L
        get() { if (field == 0L) field = bond(console, key); return field }
    /** Lo que interesa esta versión, menos cuanto más: ver [Edition.rank]. */
    @Volatile var rank = -1
        get() { if (field < 0) field = Edition.of(this).rank; return field }
}

private val MARKS = Regex("\\p{M}")
fun plain(s: String): String {
    // Casi todos los nombres van sin acentos, y quitarlos es lo que más tarda.
    val up = s.uppercase(java.util.Locale.ROOT)
    return if (up.all { it.code < 128 }) up else java.text.Normalizer.normalize(up, java.text.Normalizer.Form.NFD).replace(MARKS, "")
}
/** Quita lo que va entre paréntesis o corchetes, con los espacios de delante. A mano, porque se hace con decenas de miles de nombres y así tarda mucho menos que con una expresión regular. */
internal fun unbracket(s: String): String {
    if (s.none { it == '(' || it == '[' }) return s
    val out = StringBuilder(s.length); var i = 0
    while (i < s.length) {
        val c = s[i]
        if (c == '(' || c == '[') {
            var j = i + 1; while (j < s.length && s[j] != ')' && s[j] != ']') j++
            // Si no se cierra, se queda como está.
            if (j == s.length) return out.append(s, i, j).toString()
            while (out.isNotEmpty() && out.last().let { it == ' ' || it in '\t'..'\r' }) out.setLength(out.length - 1)
            i = j + 1
        } else { out.append(c); i++ }
    }
    return out.toString()
}

private val ZIP = setOf("zip", "7z")

/** En lo que puede venir un juego de CD. */
private val DISC = setOf("cue", "chd", "m3u")
val CONSOLES = listOf(
    Console("nes", "Nintendo NES", "NES", "NES", 0xFFB23A3A, 0xFF641B1B, .72f, "Nestopia",
        "Muy fiel al original, y también abre los juegos de Famicom Disk System.",
        setOf("nes", "fds", "unf"), ZIP, setOf("nes", "famicom", "fc", "fds", "famicomdisksystem", "nintendoentertainmentsystem", "nintendones")),
    Console("gb", "Game Boy", "GB", "GB", 0xFF6F8F2A, 0xFF3C5010, 1f, "Gambatte",
        "Preciso y muy ligero.",
        setOf("gb"), ZIP, setOf("gb", "gameboy", "nintendogameboy")),
    Console("gbc", "Game Boy Color", "GBC", "GBC", 0xFF1F8FA8, 0xFF0D4C5B, 1f, "Gambatte",
        "Preciso y muy ligero.",
        setOf("gbc"), ZIP, setOf("gbc", "gameboycolor", "nintendogameboycolor")),
    Console("psp", "PSP", "PSP", "PSP", 0xFF2F6FC4, 0xFF173B75, .62f, "PPSSPP",
        "Es el de referencia para PSP y sigue muy activo.",
        setOf("cso"), setOf("iso", "pbp", "chd"), setOf("psp", "playstationportable", "sonypsp", "pspminis")),
    Console("gba", "Game Boy Advance", "GBA", "GBA", 0xFF6A45B0, 0xFF40266F, 1f, "mGBA",
        "Muy preciso y ligero, incluso en consolas modestas.",
        setOf("gba", "agb"), ZIP, setOf("gba", "gameboyadvance", "nintendogameboyadvance")),
    Console("snes", "Super Nintendo", "SNES", "SNES", 0xFFA8324A, 0xFF6C1A2D, 1.38f, "Snes9x",
        "Funciona con casi todo y gasta poca batería.",
        // Los .bs son de Satellaview, que se los bajaba por satélite.
        setOf("sfc", "smc", "bs"), ZIP, setOf("snes", "supernintendo", "superfamicom", "sfc", "satellaview", "sufami", "sufamiturbo")),
    Console("md", "Mega Drive", "MEGA DRIVE", "Mega Drive", 0xFFC2491D, 0xFF7C2A0C, .72f, "Genesis Plus GX",
        "Muy preciso con casi todo el catálogo.",
        setOf("md", "gen", "smd"), ZIP + "bin", setOf("md", "megadrive", "genesis", "segagenesis", "segamegadrive")),
    Console("sms", "Master System", "MASTER SYSTEM", "Master System", 0xFF2C6FB0, 0xFF143C66, .72f, "Genesis Plus GX",
        "El mismo que Mega Drive: muy preciso.",
        setOf("sms"), ZIP, setOf("sms", "mastersystem", "segamastersystem")),
    Console("gg", "Game Gear", "GAME GEAR", "Game Gear", 0xFF3C8C6E, 0xFF1C4A39, .72f, "Genesis Plus GX",
        "El mismo que Mega Drive: muy preciso.",
        setOf("gg"), ZIP, setOf("gg", "gamegear", "segagamegear")),
    Console("arcade", "Arcade", "ARCADE", "Arcade", 0xFFD08A12, 0xFF75490A, .75f, "FinalBurn Neo",
        "Cubre la mayoría de recreativas clásicas, incluida Neo Geo. Si un juego no se abre, se prueba solo con MAME.",
        emptySet(), ZIP, setOf("arcade", "fbneo", "fba", "mame", "neogeo", "cps1", "cps2", "cps3")),
    Console("vb", "Virtual Boy", "VIRTUAL BOY", "Virtual Boy", 0xFF5A5F68, 0xFF2C2F35, .72f, "Beetle VB",
        "El más completo para esta consola.",
        setOf("vb", "vboy"), ZIP, setOf("vb", "virtualboy", "nintendovirtualboy")),
    Console("n64", "Nintendo 64", "N64", "N64", 0xFF217A4B, 0xFF0F452A, 1.38f, "Mupen64Plus-Next",
        "Se actualiza más que la versión independiente.",
        setOf("z64", "n64", "v64"), ZIP, setOf("n64", "nintendo64")),
    Console("ps1", "PlayStation", "PS1", "PS1", 0xFF55657E, 0xFF2D3645, 1f, "PCSX ReARMed",
        "Muy rápido, y no te obliga a buscar la BIOS de la consola.",
        emptySet(), setOf("cue", "chd", "pbp", "m3u", "iso"), setOf("ps1", "psx", "ps", "psone", "playstation", "sonyplaystation", "playstation1")),
    Console("dc", "Dreamcast", "DREAMCAST", "Dreamcast", 0xFFC65A1C, 0xFF6F2F0A, 1f, "Flycast",
        "Activo, abierto y con muy buena compatibilidad.",
        setOf("gdi", "cdi"), setOf("chd", "cue", "m3u"), setOf("dc", "dreamcast", "segadreamcast")),
    Console("gc", "GameCube y Wii", "GAMECUBE", "GameCube", 0xFF5148AD, 0xFF2B2568, .71f, "Dolphin",
        "No tiene rival. Necesita una consola potente.",
        setOf("rvz", "gcm", "wbfs", "wia", "dol"), setOf("iso", "ciso", "m3u"), setOf("gc", "gamecube", "ngc", "wii", "nintendogamecube", "nintendowii")),
    Console("ps2", "PlayStation 2", "PS2", "PS2", 0xFF2B4A9B, 0xFF14265A, .71f, "ARMSX2",
        "Es el que sigue en desarrollo. Necesita una consola potente y la BIOS de tu PS2.",
        emptySet(), setOf("iso", "chd", "m3u", "bin", "cso", "zso", "img", "mdf", "nrg"), setOf("ps2", "playstation2", "sonyplaystation2")),
    Console("nds", "Nintendo DS", "DS", "Nintendo DS", 0xFF187F80, 0xFF0C4E50, 1.12f, "melonDS DS",
        "Abierto y mantenido. DraStic ya no se desarrolla.",
        setOf("nds"), ZIP, setOf("nds", "ds", "nintendods")),
    Console("3ds", "Nintendo 3DS", "3DS", "Nintendo 3DS", 0xFFB3303A, 0xFF661820, 1.12f, "Azahar",
        "Es el heredero de Citra. Su equipo no da soporte a las Anbernic.",
        setOf("3ds", "cci", "cxi", "3dsx", "zcci", "zcxi", "z3dsx"), emptySet(), setOf("3ds", "n3ds", "nintendo3ds")),
    Console("sg", "SG-1000", "SG-1000", "SG-1000", 0xFF2E6CB5, 0xFF173A66, .72f, "Genesis Plus GX",
        "El mismo que Mega Drive: muy preciso.",
        setOf("sg", "sc"), ZIP + "bin", setOf("sg1000", "segasg1000", "sc3000", "segasc3000")),
    Console("s32x", "Mega Drive 32X", "32X", "32X", 0xFF8C6A1F, 0xFF4A370D, .73f, "PicoDrive",
        "El único que abre los juegos de 32X y va ligero.",
        setOf("32x"), ZIP, setOf("32x", "sega32x", "megadrive32x", "segamegadrive32x", "genesis32x")),
    Console("pce", "PC Engine", "PC ENGINE", "PC Engine", 0xFFC2552B, 0xFF6E2C12, 1f, "Beetle PCE",
        "Muy preciso, y también abre los de SuperGrafx.",
        setOf("pce", "sgx"), ZIP, setOf("pce", "pcengine", "tg16", "turbografx", "turbografx16", "sgx", "supergrafx", "pcenginesupergrafx", "necpcengine")),
    Console("ngp", "Neo Geo Pocket", "NEO GEO POCKET", "Neo Geo Pocket", 0xFF4677A8, 0xFF24415F, .88f, "Beetle NeoPop",
        "Abre tanto los de color como los de blanco y negro.",
        setOf("ngp", "ngc", "ngpc", "npc"), ZIP, setOf("ngp", "ngpc", "neogeopocket", "neogeopocketcolor", "snkneogeopocket", "snkneogeopocketcolor")),
    Console("ws", "WonderSwan", "WONDERSWAN", "WonderSwan", 0xFF2A86B8, 0xFF13465F, .73f, "Beetle Cygne",
        "Muy ligero, y gira solo los juegos que se jugaban con la consola de pie.",
        setOf("ws", "wsc"), ZIP, setOf("ws", "wsc", "wswan", "wswanc", "wonderswan", "wonderswancolor", "bandaiwonderswan", "bandaiwonderswancolor")),
    Console("a26", "Atari 2600", "ATARI 2600", "Atari 2600", 0xFFA8642C, 0xFF5B3414, .73f, "Stella",
        "El de siempre para esta consola, y sigue muy activo.",
        setOf("a26"), ZIP + "bin", setOf("atari2600", "2600", "a2600", "vcs", "atarivcs")),
    Console("a52", "Atari 5200", "ATARI 5200", "Atari 5200", 0xFF6C7684, 0xFF383F49, .73f, "a5200",
        "Ligero, y no te obliga a buscar la BIOS de la consola.",
        setOf("a52"), ZIP + "bin", setOf("atari5200", "5200", "a5200")),
    Console("a78", "Atari 7800", "ATARI 7800", "Atari 7800", 0xFFB0453F, 0xFF62211D, .73f, "ProSystem",
        "Sencillo, y funciona con casi todo su catálogo.",
        setOf("a78"), ZIP + "bin", setOf("atari7800", "7800", "a7800")),
    Console("lynx", "Atari Lynx", "LYNX", "Atari Lynx", 0xFFC98A1B, 0xFF6C480A, .82f, "Handy",
        "Muy ligero, y gira solo los juegos que se jugaban con la consola de pie.",
        setOf("lnx", "lyx"), ZIP, setOf("lynx", "atarilynx")),
    Console("naomi", "NAOMI y Atomiswave", "NAOMI", "NAOMI", 0xFF3F5FB5, 0xFF1F3166, .72f, "Flycast",
        "El mismo que Dreamcast: estas recreativas eran casi iguales por dentro.",
        emptySet(), ZIP, setOf("naomi", "seganaomi", "naomi2", "seganaomi2", "atomiswave", "sammyatomiswave", "naomiatomiswave")),
    Console("mcd", "Mega-CD", "MEGA-CD", "Mega-CD", 0xFF7A4BA6, 0xFF3D2358, .72f, "Genesis Plus GX",
        "El mismo que Mega Drive: muy preciso. Necesita la BIOS de tu consola.",
        emptySet(), DISC + "iso", setOf("megacd", "segacd", "mcd", "segamegacd", "megadrivecd", "genesiscd")),
    Console("sat", "Saturn", "SATURN", "Saturn", 0xFF4F6A92, 0xFF25354E, 1f, "YabaSanshiro",
        "El más rápido en consolas portátiles. Necesita la BIOS de tu consola.",
        emptySet(), DISC + "iso", setOf("saturn", "segasaturn", "sat")),
    Console("pcecd", "PC Engine CD", "PC ENGINE CD", "PC Engine CD", 0xFFA8405F, 0xFF571E30, 1f, "Beetle PCE",
        "El mismo que PC Engine: muy preciso. Necesita la BIOS de tu consola.",
        emptySet(), DISC, setOf("pcenginecd", "pcecd", "turbografxcd", "turbografx16cd", "tgcd", "tg16cd", "turboduo", "pcengineduo", "pcenginecdrom", "pcenginecdrom2", "necpcenginecd")),
    Console("ngcd", "Neo Geo CD", "NEO GEO CD", "Neo Geo CD", 0xFFB98B24, 0xFF604609, 1f, "NeoCD",
        "El único que se dedica a esta consola, y sigue activo.",
        emptySet(), DISC - "m3u", setOf("neogeocd", "ngcd", "neocd", "neogeocdz", "snkneogeocd")),
    Console("3do", "3DO", "3DO", "3DO", 0xFFB2472F, 0xFF5E2112, .6f, "Opera",
        "El heredero de FreeDO y el único que sigue en desarrollo.",
        emptySet(), DISC + "iso", setOf("3do", "3dointeractivemultiplayer", "panasonic3do", "goldstar3do")),
    Console("jag", "Atari Jaguar", "JAGUAR", "Atari Jaguar", 0xFFB02A2A, 0xFF4E0F0F, .73f, "Virtual Jaguar",
        "El único para esta consola, y ha vuelto a mejorar mucho. Pide una consola potente.",
        setOf("jag", "j64"), ZIP + setOf("rom", "abs", "cof"), setOf("jaguar", "atarijaguar", "jag")),
    Console("gw", "Game & Watch", "GAME & WATCH", "Game & Watch", 0xFFB08A2E, 0xFF5A430F, .73f, "GW",
        "Cada maquinita está dibujada entera, con su pantalla y su carcasa.",
        setOf("mgw"), ZIP, setOf("gw", "gameandwatch", "gamewatch", "nintendogameandwatch", "nintendogamewatch", "handheldelectronicgame")),
    Console("mini", "Pokémon Mini", "POKÉMON MINI", "Pokémon Mini", 0xFF4C9A8A, 0xFF215048, .73f, "PokeMini",
        "El de siempre para esta consola: ligero, y también vibra.",
        setOf("min"), ZIP, setOf("pokemini", "pokemonmini", "pokémonmini", "nintendopokemonmini", "nintendopokémonmini")),
    Console("chf", "Channel F", "CHANNEL F", "Channel F", 0xFF9A7B3A, 0xFF4D3B16, .73f, "FreeChaF",
        "El único que hay para la primera consola con cartuchos.",
        setOf("chf"), ZIP + setOf("bin", "rom"), setOf("channelf", "fairchildchannelf", "fairchild", "chf")),
    Console("o2", "Odyssey 2", "ODYSSEY 2", "Odyssey 2", 0xFF2F7F9A, 0xFF153F4E, .73f, "O2EM",
        "Abre los juegos de Odyssey 2 y los de su versión europea, la Videopac.",
        setOf("o2"), ZIP + "bin", setOf("odyssey2", "odyssey", "o2em", "o2", "magnavoxodyssey2", "videopac", "philipsvideopac", "videopacplus")),
    Console("intv", "Intellivision", "INTELLIVISION", "Intellivision", 0xFF8A5A2A, 0xFF452A0F, .73f, "FreeIntv",
        "Ligero, y enseña en pantalla los números de su mando.",
        setOf("int"), ZIP + setOf("bin", "rom"), setOf("intellivision", "mattelintellivision", "intv")),
    Console("cv", "ColecoVision", "COLECOVISION", "ColecoVision", 0xFF3E6FB0, 0xFF1C3860, .73f, "Gearcoleco",
        "Muy preciso y al día, también con los juegos caseros más grandes.",
        setOf("col"), ZIP + setOf("rom", "bin", "cv"), setOf("colecovision", "coleco", "cbscolecovision")),
    Console("vec", "Vectrex", "VECTREX", "Vectrex", 0xFF4A5A78, 0xFF1E2738, .8f, "vecx",
        "Dibuja las líneas de luz como las hacía su propia pantalla.",
        setOf("vec"), ZIP + "bin", setOf("vectrex", "gcevectrex", "mbvectrex")),
    Console("sv", "Supervision", "SUPERVISION", "Supervision", 0xFF7A8438, 0xFF3B4116, 1f, "Potator",
        "El único que se dedica a esta portátil.",
        setOf("sv"), ZIP, setOf("supervision", "watarasupervision", "watara")),
    Console("uze", "Uzebox", "UZEBOX", "Uzebox", 0xFF6A4FA8, 0xFF332453, .73f, "Uzem",
        "El de los propios creadores de esta consola casera y libre.",
        setOf("uze"), ZIP, setOf("uzebox", "belogicuzebox")),
    // Los ordenadores. Llevan teclado: ver [Keyboard].
    Console("zx", "ZX Spectrum", "SPECTRUM", "ZX Spectrum", 0xFFB3262B, 0xFF470E11, .73f, "Fuse",
        "Imita todos los modelos, carga las cintas al momento y elige solo el que pide cada juego.",
        setOf("tzx", "z80", "szx", "trd", "scl"), ZIP + setOf("tap", "dsk", "sna"), setOf("zxspectrum", "spectrum", "sinclairzxspectrum", "sinclairspectrum", "z80spectrum", "zxspectrum48k", "zxspectrum128k", "speccy", "zx")),
    Console("zx81", "ZX81", "ZX81", "ZX81", 0xFF4A505C, 0xFF1C1F25, .73f, "EightyOne",
        "Reconoce muchos juegos y pone solo sus teclas en los botones.",
        setOf("p81", "t81"), ZIP + setOf("p", "tzx"), setOf("zx81", "sinclairzx81", "timexsinclair1000", "ts1000", "eightyone")),
    Console("cpc", "Amstrad CPC", "AMSTRAD CPC", "Amstrad CPC", 0xFF2F8F4E, 0xFF123B20, .73f, "Caprice32",
        "Arranca los discos solo, sin escribir nada, y también abre los cartuchos de la GX4000.",
        setOf("cdt", "cpr"), ZIP + setOf("dsk", "sna", "tap", "m3u"), setOf("amstradcpc", "amstrad", "cpc", "cpc464", "cpc6128", "amstradcpcplus", "gx4000", "amstradgx4000", "amstradplus", "caprice32")),
    Console("c64", "Commodore 64", "COMMODORE 64", "Commodore 64", 0xFF5C54C4, 0xFF262257, .73f, "VICE",
        "El más fiel, y el que abre más clases de archivo: disco, cinta y cartucho.",
        setOf("d64", "t64", "g64", "d71", "d81", "x64"), ZIP + setOf("prg", "crt", "tap", "p00", "nib", "m3u"), setOf("c64", "commodore64", "commodorec64", "c64commodore64", "commodore", "vicex64")),
    Console("msx", "MSX", "MSX", "MSX", 0xFF2F6FC4, 0xFF12304F, .73f, "blueMSX",
        "Abre los juegos de los tres modelos, en cartucho, en disco y en cinta, y los de cartucho sin poner nada más.",
        setOf("mx1", "mx2"), ZIP + setOf("rom", "ri", "dsk", "cas", "m3u"), setOf("msx", "msx1", "msx2", "msx2+", "msxturbor", "microsoftmsx", "microsoftmsx2", "microsoftmsx2+", "bluemsx")),
    Console("amiga", "Amiga", "AMIGA", "Amiga", 0xFFC4453A, 0xFF4E1713, .73f, "PUAE",
        "Elige solo el modelo que pide cada juego, y también abre los de Amiga CD32 preparados para disco duro.",
        setOf("adf", "adz", "dms", "ipf", "hdz", "lha"), ZIP + setOf("fdi", "hdf", "m3u"), setOf("amiga", "commodoreamiga", "amiga500", "amiga600", "amiga1200", "amigaaga", "amigaocs", "amigaecs", "commodoreamiga500", "commodoreamiga1200", "amigacd32", "commodoreamigacd32", "commodorecd32", "cd32", "puae")),
    Console("x68k", "Sharp X68000", "X68000", "Sharp X68000", 0xFF7A8290, 0xFF2C3038, .73f, "PX68k",
        "El único que hay para este ordenador en Android, y abre los juegos de varios discos sin preguntar.",
        setOf("dim", "xdf", "2hd", "hdm", "88d"), ZIP + setOf("d88", "dup", "img", "hdf", "m3u"), setOf("x68000", "x68k", "sharpx68000", "sharpx68k", "px68k")),
)

/** Consolas en las que el .zip es el propio juego: ni se abre ni se le cambia el nombre, que además es una clave corta como «sf2». */
internal val WHOLE = setOf("arcade", "naomi")

/** Una marca y sus consolas (posiciones en [CONSOLES]), de la más antigua a la más nueva. */
class Brand(val name: String, val color: Long, val dark: Long, vararg ids: String) {
    val consoles = ids.map { id -> CONSOLES.indexOfFirst { it.id == id } }
    /** «1 consola», «4 ordenadores». */
    fun count(n: Int) = "$n " + (if (name == "Ordenadores") "ordenador" else "consola") + (if (n == 1) "" else if (name == "Ordenadores") "es" else "s")
}

val BRANDS = listOf(
    Brand("Nintendo", 0xFFD92A32, 0xFF6B1418, "gw", "nes", "gb", "snes", "vb", "n64", "gbc", "gba", "gc", "mini", "nds", "3ds"),
    Brand("Sega", 0xFF1B6FD0, 0xFF0D3768, "sg", "sms", "md", "gg", "mcd", "s32x", "sat", "dc"),
    Brand("Sony", 0xFF666B7A, 0xFF2F323A, "ps1", "ps2", "psp"),
    Brand("Atari", 0xFFC8362E, 0xFF651813, "a26", "a52", "a78", "lynx", "jag"),
    Brand("NEC", 0xFF3438B8, 0xFF191B5E, "pce", "pcecd"),
    Brand("SNK", 0xFF1492CC, 0xFF0A4A68, "ngcd", "ngp"),
    Brand("3DO", 0xFFB2472F, 0xFF5E2112, "3do"),
    Brand("Bandai", 0xFFD0552A, 0xFF6B2911, "ws"),
    Brand("Arcade", 0xFFD08A12, 0xFF75490A, "arcade", "naomi"),
    // Por lo que son y no por quién los hizo: el que busca un ordenador antiguo no piensa en su marca, y casi todas harían un solo aparato.
    Brand("Ordenadores", 0xFF2C8C84, 0xFF123E3A, "zx81", "zx", "c64", "msx", "cpc", "amiga", "x68k"),
    // Fabricantes que solo hicieron una consola: juntos, la lista de marcas no se alarga con siete de un solo elemento.
    Brand("Otras", 0xFF5F6B7A, 0xFF2A313B, "chf", "o2", "intv", "cv", "vec", "sv", "uze"),
)

object Classifier {
    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    /** Consola a la que corresponde el nombre de una carpeta, si se reconoce. */
    fun folder(name: String): Console? = norm(name).let { n -> CONSOLES.find { n in it.aliases } }

    private val TRACK = Regex("""\(track 0*([2-9]|[1-9]\d)\)""", RegexOption.IGNORE_CASE)
    private val SPLIT = Regex("""\s+[-–—]\s+|\s*[|:]\s*""")
    /** Consola de un tema de Telegram: «SNES - Super Nintendo Entertainment System». */
    fun topic(name: String): Console? = folder(name) ?: name.split(SPLIT).firstNotNullOfOrNull(::folder)

    /** Consola de un archivo. [inside] es la consola de la carpeta donde está, si la hay. */
    fun file(name: String, inside: Console?): Console? {
        if (name.startsWith(".")) return null
        val ext = name.substringAfterLast('.', "").lowercase()
        // Las BIOS de las placas de Arcade van entre los juegos, pero no se juegan.
        if (inside != null && inside.id in WHOLE && name.substringBeforeLast('.').lowercase().let { it in BOARDS || it in SEGA_BOARDS }) return null
        // Lo mismo con las que venían con los juegos de ColecoVision y Channel F.
        if (inside != null && KITS[inside.id]?.equals(name, true) == true) return null
        // El emulador de PS2 abre el disco directamente. Las pistas de música van aparte y no son juegos, y la BIOS también acaba en «.bin».
        if (inside?.id == "ps2" && ext == "bin" && (TRACK.containsMatchIn(name) || biosFor("ps2", name.lowercase()) != null)) return null
        if (inside != null && (ext in inside.own || ext in inside.shared)) return inside
        return CONSOLES.find { ext in it.own }
    }

    /** "Mi Juego (Europe) [!].gba" -> "Mi Juego" */
    fun title(file: String, console: String = ""): String {
        if (console in WHOLE) Arcade.title(file)?.let { return it }
        val base = file.substringBeforeLast('.')
        // En las maquinitas, lo que va entre paréntesis es quién la hizo y de qué tipo era: hay varios «Donkey Kong», y son máquinas distintas.
        val clean = labelOf(file, console).let { if (console == "gw") it else unbracket(it) }.replace(" _ ", " & ").replace('_', ' ').trim()
        // Casi todos los de esa consola vienen en minúsculas. En las demás, si alguien ha escrito así un nombre, es que lo quiere así.
        return (if (console == "ngcd") raised(clean) else clean).ifEmpty { base }
    }
}

/** Lo de arriba del todo: pestañas, buscar y panel rápido. */
internal fun onTop(id: String) = id.startsWith("t:") || id == "search" || id == "quick"

/**
 * Dónde se pone la marca al entrar en una pantalla: donde se dejó o, si no, en lo primero que haya.
 * Si la pantalla está vacía queda en su propia pestaña, nunca en la de otra.
 */
internal fun startAt(rows: List<List<String>>, saved: String?, tab: String, there: (String) -> Boolean = { s -> rows.any { s in it } }): String =
    saved?.takeIf { s -> !onTop(s) && there(s) }
        ?: rows.firstOrNull { !onTop(it[0]) && it[0] != "appsort" && !it[0].startsWith("f:") }?.get(0)
        ?: tab.takeIf { t -> rows.any { t in it } } ?: rows[0][0]

/** Cuánto hay que mover algo que va de [a] a [b] para que quepa entero por el lado en que solo se ve de [c] a [d]. */
internal fun push(a: Float, b: Float, c: Float, d: Float): Float { val start = c - a > .5f; val end = b - d > .5f; return if (start == end) 0f else if (start) c - a else d - b }

/** Un tamaño como lo diría una persona: «1,2 GB», «117 GB», «512 MB». */
internal fun size(b: Long): String {
    val es = java.util.Locale.forLanguageTag("es")
    return when {
        b >= 999_500_000_000 -> "%.1f TB".format(es, b / 1e12)
        b >= 99_950_000_000 -> "%.0f GB".format(es, b / 1e9)
        b >= 999_500_000 -> "%.1f GB".format(es, b / 1e9)
        b in 1 until 1_000_000 -> "1 MB"
        else -> "%.0f MB".format(es, b / 1e6)
    }
}

/** Posición del siguiente (o anterior) nombre que empieza por otra letra; para saltar rápido en listas largas. */
fun jumpLetter(names: List<String>, i: Int, d: Int): Int {
    if (i !in names.indices) return i
    fun first(n: Int) = names[n].firstOrNull()?.let { if (it.isLetter()) it.uppercaseChar() else '#' }
    if (d > 0) return (i + 1..names.lastIndex).firstOrNull { first(it) != first(i) } ?: names.lastIndex
    var j = i; while (j > 0 && first(j - 1) == first(i)) j--
    if (j < i || j == 0) return j
    j--; while (j > 0 && first(j - 1) == first(j)) j--
    return j
}
