package app.cartucho

import java.io.File

/** Una tecla que va con Mayúsculas, en lo que se teclea solo. */
internal const val SHIFTED = 1 shl 20

/**
 * MSX. El emulador no trae el ordenador hecho: lee en un archivo qué piezas lleva y de qué BIOS las saca. Ese archivo se escribe aquí cada vez,
 * con las de los fabricantes si quien usa la app las ha puesto y, si no, con C-BIOS, que es libre pero solo sabe abrir cartuchos.
 */
internal object Msx {
    /** Lo que se descarga con el emulador: sus listas de juegos y C-BIOS. La primera es la imprescindible: dice qué clase de cartucho es cada uno. */
    val FILES = listOf("Databases/msxromdb.xml", "Databases/msxcaswavdb.xml", "Databases/msxsysromdb.xml") +
        listOf("MSX - C-BIOS" to listOf("cbios_main_msx1.rom", "cbios_logo_msx1.rom"), "MSX2 - C-BIOS" to listOf("cbios_main_msx2.rom", "cbios_logo_msx2.rom", "cbios_sub.rom"),
            "MSX2+ - C-BIOS" to listOf("cbios_main_msx2+.rom", "cbios_logo_msx2+.rom", "cbios_sub.rom", "cbios_music.rom")).flatMap { (d, l) -> (l + "cbios.txt").map { "Machines/$d/$it" } }

    /** Las de los fabricantes, con los nombres de costumbre. */
    val ROMS = listOf("MSX.ROM", "MSX2.ROM", "MSX2EXT.ROM", "MSX2P.ROM", "MSX2PEXT.ROM", "PANASONICDISK.ROM", "PHILIPSDISK.ROM")
    /** Las de la disquetera y su clase. Hay otra muy corriente, «DISK.ROM», pero es de otro emulador y con ella este se queda en negro. */
    private val DRIVES = linkedMapOf("PANASONICDISK.ROM" to 57, "PHILIPSDISK.ROM" to 65)
    /** Los modelos, del mejor al más sencillo, y lo que necesita cada uno. */
    private val KINDS = linkedMapOf("MSX2+" to listOf("MSX2P.ROM", "MSX2PEXT.ROM"), "MSX2" to listOf("MSX2.ROM", "MSX2EXT.ROM"), "MSX" to listOf("MSX.ROM"))

    /** El modelo en el que se abre un disco: el mejor de los que se pueden montar. Null, si faltan archivos. */
    fun forDisk(have: Set<String>) = if (DRIVES.keys.none { it in have }) null else KINDS.keys.find { have.containsAll(KINDS.getValue(it)) }
    /** Las cintas eran del primer modelo, y muchas no caben en la memoria que deja libre una disquetera. */
    fun forTape(have: Set<String>) = KINDS.keys.reversed().find { have.containsAll(KINDS.getValue(it)) }

    /** El archivo que describe el modelo [kind]. Cada línea de «Slots» es una pieza: dónde va, cuánto ocupa, de qué clase es y de dónde se saca. */
    fun machine(kind: String, have: Set<String>, disk: Boolean): String {
        val own = have.containsAll(KINDS.getValue(kind)); val c = "Machines/$kind - C-BIOS/cbios_"
        // La carpeta del emulador se borra con él; las de quien juega están aparte.
        fun rom(place: String, n: String) = "$place \"Machines/../msx/$n\" \"\""
        fun free(place: String, n: String) = "$place \"$c$n.rom\" \"\""
        val drive = DRIVES.keys.find { it in have && disk && own }?.let { listOf(rom((if (kind == "MSX") "2 0" else "3 3") + " 2 4 ${DRIVES[it]}", it)) }.orEmpty()
        val slots = when (kind) {
            "MSX" -> listOf("0 0 0 0 84 \"\" \"\"") + (if (own) listOf(rom("0 0 0 4 66", "MSX.ROM")) else listOf(free("0 0 0 4 20", "main_msx1"), free("0 0 4 2 20", "logo_msx1"))) + drive + "3 0 0 8 23 \"\" \"\""
            "MSX2" -> listOf("0 0 0 0 84 \"\" \"\"", "0 0 0 0 32 \"\" \"\"") + (if (own) listOf(rom("0 0 0 4 66", "MSX2.ROM"), rom("3 0 0 2 20", "MSX2EXT.ROM")) else listOf(free("0 0 0 4 20", "main_msx2"), free("0 0 4 2 20", "logo_msx2"), free("3 0 0 2 20", "sub"))) + drive + "3 2 0 64 22 \"\" \"\""
            else -> listOf("0 0 0 0 34 \"\" \"\"", "0 0 0 0 84 \"\" \"\"") + (if (own) listOf(rom("0 0 0 4 66", "MSX2P.ROM"), rom("3 0 0 2 20", "MSX2PEXT.ROM")) else listOf(free("0 0 0 4 20", "main_msx2+"), free("0 0 4 2 20", "logo_msx2+"), free("3 0 0 2 20", "sub"))) + free("3 1 2 2 78", "music") + drive + "3 2 0 64 22 \"\" \"\""
        }
        val clock = if (kind == "MSX") 0 else 1
        return listOf("[CMOS]", "Enable CMOS=$clock", "Battery Backed=$clock", "", "[Video]", "version=" + when (kind) { "MSX" -> "TMS9929A"; "MSX2" -> "V9938"; else -> "V9958" }, "vram size=" + (if (kind == "MSX") "16kB" else "128kB"), "",
            "[Subslotted Slots]", "slot 0=0", "slot 1=0", "slot 2=0", "slot 3=$clock", "", "[External Slots]", "slot A=1 0", "slot B=2 0", "", "[FDC]", "Count=2", "[CPU]", "Z80 Frequency=3579545Hz",
            "[Board]", "type=" + when (kind) { "MSX" -> "MSX"; "MSX2" -> "MSX-S1985"; else -> "MSX-T9769B" }, "[Slots]").plus(slots).joinToString("\r\n", postfix = "\r\n")
    }

    /** Lo que había que escribir para que arrancara una cinta. Lo dice cómo está grabado su primer archivo. */
    fun order(cas: ByteArray): List<String> {
        var i = 0
        while (i + 18 <= cas.size) {
            if (HEAD.indices.all { cas[i + it] == HEAD[it] }) { val k = cas[i + 8]; if ((9..17).all { cas[i + it] == k }) return when (k.toInt() and 255) { 0xD0 -> listOf("bload\"cas:\",r"); 0xD3 -> listOf("cload", "run"); else -> listOf("run\"cas:\"") } }
            i += 8
        }
        return emptyList()
    }
    private val HEAD = intArrayOf(0x1F, 0xA6, 0xDE, 0xBA, 0xCC, 0x13, 0x7D, 0x74).map { it.toByte() }

    /** Las teclas de esas órdenes. Las comillas y los dos puntos no están en el mismo sitio en el teclado japonés, y de cuál es lo dice la BIOS. */
    fun keys(orders: List<String>, japanese: Boolean): List<Int> = orders.flatMapIndexed { i, o ->
        // Entre una orden y la siguiente, el rato que tarda en cargar.
        (if (i == 0) emptyList() else List(12) { 0 }) + o.map { c -> when (c) { '"' -> SHIFTED or if (japanese) '2'.code else 39; ':' -> if (japanese) 39 else SHIFTED or 59; else -> c.code } } + Keyboard.ENTER
    }

    /** Los dos «Snatcher» venían con un cartucho que solo ponía el sonido: se les pone el suyo. */
    fun sound(name: String): Map<String, String> = plain(name).filter(Char::isLetterOrDigit).let { n -> if ("SNATCHER" !in n) emptyMap() else mapOf("bluemsx_additional_cart" to if (n.startsWith("SD") || n.startsWith("SUPERDEFORM")) "sdsnatcher" else "snatcher") }

    /** Prepara el ordenador para el juego [g]. */
    fun load(g: File, name: String, system: File): Loaded {
        val dir = File(system, "msx"); val have = biosFiles(system, "msx").map { it.name }.toSet(); val x = g.extension.lowercase()
        val tape = x == "cas"; val disk = x == "dsk" || x == "m3u"
        val kind = if (tape) forTape(have) else if (disk) forDisk(have) else null
        if (kind == null && (tape || disk)) throw NoBios("Los juegos de ${if (tape) "cinta" else "disco"} de MSX necesitan la BIOS del ordenador: ${if (tape) "el archivo «MSX.ROM»" else "los archivos «MSX2P.ROM», «MSX2PEXT.ROM» y «PANASONICDISK.ROM»"}. ${if (tape) "Se coloca sola" else "Puedes elegir los tres a la vez. Se colocan solos"} en su sitio, y solo hay que hacerlo una vez. Los de cartucho se abren sin ella.")
        for (k in KINDS.keys) File(system, "Machines/$k/config.ini").run { parentFile!!.mkdirs(); writeText(machine(k, have, disk)) }
        // El último número de la cabecera de la BIOS es la clase de teclado; el 0 es el japonés.
        val typing = if (!tape) emptyList() else keys(order(g.readBytes()), File(dir, KINDS.getValue(kind!!)[0]).inputStream().use { it.skip(0x2C); it.read() } and 15 == 0)
        return Loaded(g.path, options = (if (kind == null) emptyMap() else mapOf("bluemsx_msxtype" to kind)) + (if (disk) sound(name) else emptyMap()), typing = typing, pause = 420)
    }
}
