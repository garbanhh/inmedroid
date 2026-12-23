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
)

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
        setOf("sfc", "smc"), ZIP, setOf("snes", "supernintendo", "superfamicom", "sfc")),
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
)

/** Una marca y sus consolas (posiciones en [CONSOLES]), de la más antigua a la más nueva. */
class Brand(val name: String, val color: Long, val dark: Long, vararg ids: String) {
    val consoles = ids.map { id -> CONSOLES.indexOfFirst { it.id == id } }
}

val BRANDS = listOf(
    Brand("Nintendo", 0xFFD92A32, 0xFF6B1418, "nes", "gb", "snes", "vb", "n64", "gbc", "gba", "gc", "nds", "3ds"),
    Brand("Sega", 0xFF1B6FD0, 0xFF0D3768, "sms", "md", "gg", "dc"),
    Brand("Sony", 0xFF666B7A, 0xFF2F323A, "ps1", "ps2", "psp"),
    Brand("Arcade", 0xFFD08A12, 0xFF75490A, "arcade"),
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
        if (inside?.id == "arcade" && name.substringBeforeLast('.').lowercase() in BOARDS) return null
        // El emulador de PS2 abre el disco directamente. Las pistas de música van aparte y no son juegos, y la BIOS también acaba en «.bin».
        if (inside?.id == "ps2" && ext == "bin" && (TRACK.containsMatchIn(name) || biosFor("ps2", name.lowercase()) != null)) return null
        if (inside != null && (ext in inside.own || ext in inside.shared)) return inside
        return CONSOLES.find { ext in it.own }
    }

    /** "Mi Juego (Europe) [!].gba" -> "Mi Juego" */
    fun title(file: String, console: String = ""): String {
        if (console == "arcade") Arcade.title(file)?.let { return it }
        val base = file.substringBeforeLast('.')
        val clean = unbracket(labelOf(file, console)).replace(" _ ", " & ").replace('_', ' ').trim()
        return clean.ifEmpty { base }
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
