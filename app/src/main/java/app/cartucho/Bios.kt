package app.cartucho

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * El programa de arranque de una consola de verdad. No viene con la app ni se busca en internet: lo pone quien la usa.
 * Aquí solo están las consolas en las que ponerlo cambia algo. [must]: sin él no se abre ningún juego. [turn]: el ajuste que hay que activar para que se note.
 * [file]: cómo es el archivo, para pedirlo al abrir un juego.
 */
class Bios(val must: Boolean, val about: String, val turn: Pair<String, String>? = null, val file: String = "")

internal val BIOS = mapOf(
    "ps2" to Bios(true, "Sin ella no se abre ningún juego. El archivo de tu consola suele llamarse «scph» y cinco números.", file = "un archivo que suele llamarse «scph» y cinco números"),
    "sat" to Bios(true, "Sin ella no se abre ningún juego. El archivo suele llamarse «saturn_bios.bin» o «sega_101.bin».", file = "un archivo que suele llamarse «saturn_bios.bin», «sega_101.bin» o «mpr-17933.bin»"),
    "mcd" to Bios(true, "Sin ella no se abre ningún juego. Cada zona tiene la suya: «bios_CD_E.bin», «bios_CD_U.bin» y «bios_CD_J.bin».", file = "el archivo «bios_CD_E.bin» para los juegos europeos, «bios_CD_U.bin» para los americanos y «bios_CD_J.bin» para los japoneses. Puedes elegir los tres a la vez"),
    "pcecd" to Bios(true, "Sin ella no se abre ningún juego. El archivo se llama «syscard3.pce».", file = "el archivo «syscard3.pce»"),
    "ngcd" to Bios(true, "Sin ella no se abre casi ningún juego. El archivo suele llamarse «neocd.zip» o «neocd.bin».", file = "un archivo que suele llamarse «neocd.zip», «neocd.bin» o «neocd_z.rom»"),
    "cv" to Bios(true, "Sin ella no se abre ningún juego. El archivo suele llamarse «coleco.rom» o «colecovision.rom».", file = "un archivo que suele llamarse «coleco.rom», «colecovision.rom» o «coleco.zip»"),
    "intv" to Bios(true, "Sin ella no se abre ningún juego. Son dos: «exec.bin» y «grom.bin». Puedes elegir los dos a la vez.", file = "dos archivos, «exec.bin» y «grom.bin». Puedes elegir los dos a la vez"),
    "o2" to Bios(true, "Sin ella no se abre ningún juego. El archivo se llama «o2rom.bin».", file = "el archivo «o2rom.bin»"),
    "x68k" to Bios(true, "Sin ella no se abre ningún juego. Son «iplrom.dat» y «cgrom.dat»: puedes elegir los dos a la vez.", file = "dos archivos, «iplrom.dat» y «cgrom.dat». Puedes elegir los dos a la vez"),
    "amiga" to Bios(false, "Fallan muchos juegos sin «kick34005.A500» y, los de AGA, CD32 y disco duro, sin «kick40068.A1200»."),
    "msx" to Bios(false, "Para discos y cintas: «MSX2P.ROM», «MSX2PEXT.ROM», «PANASONICDISK.ROM» y «MSX.ROM». Los cartuchos no la usan."),
    "nes" to Bios(false, "Solo la piden los juegos de disco de Famicom, los .fds. El archivo se llama «disksys.rom»."),
    "snes" to Bios(false, "Solo la piden los juegos de Satellaview, los .bs. El archivo se llama «BS-X.bin»."),
    "arcade" to Bios(false, "La piden los juegos de Neo Geo y de alguna placa más. Es un .zip, como «neogeo.zip»."),
    "ps1" to Bios(false, "No hace falta, pero con ella va bien algún juego más. Suele llamarse «scph» y cuatro números."),
    "dc" to Bios(false, "No hace falta. Son dos archivos, «dc_boot.bin» y «dc_flash.bin», y puedes elegir los dos a la vez."),
    "gba" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «gba_bios.bin»."),
    "gb" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «gb_bios.bin»."),
    "gbc" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «gbc_bios.bin»."),
    "md" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «bios_MD.bin».", "bios" to "enabled"),
    "sms" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo suele llamarse «bios_E.sms».", "bios" to "enabled"),
    "gg" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «bios.gg».", "bios" to "enabled"),
    "naomi" to Bios(false, "Casi todos los juegos ya la llevan dentro. Es un .zip: «naomi.zip» o, para Atomiswave, «awbios.zip»."),
    "lynx" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «lynxboot.img»."),
    "chf" to Bios(false, "No hace falta, pero algún juego va mejor con ella. Son dos archivos: «sl31253.bin» y «sl31254.bin»."),
    "mini" to Bios(false, "No hace falta: sirve para ver el logo al encender. El archivo se llama «bios.min»."),
    "a52" to Bios(false, "No hace falta, pero con ella va bien algún juego más. El archivo se llama «5200.rom»."),
)

/** El ajuste que hay que activar después de ponerla, para que se note, y su valor. */
internal fun biosTurn(console: String, l: List<Opt>): Pair<Opt, String>? = BIOS[console]?.turn?.let { (k, v) -> l.find { it.key != BIOS_KEY && it.key.endsWith("_$k") }?.let { it to v } }

/** El juego no se puede abrir porque falta la BIOS: se ofrece ponerla ahí mismo. */
class NoBios(message: String) : Problem(message)

/** Carpeta donde cada núcleo busca las suyas, dentro de la de archivos del sistema. */
private fun folderOf(console: String) = when (console) { "ps2" -> "pcsx2/bios"; "dc" -> "dc"; "arcade" -> "fbneo"; "naomi" -> "dc"; "ngcd" -> "neocd"; "x68k" -> "keropi"; "msx" -> "msx"; else -> "." }

private const val MB = 1 shl 20
/** Ninguna BIOS suelta ocupa más. */
private const val MOST = 8 * MB
/** La de NAOMI lleva dentro la de todas las zonas. */
private fun most(console: String) = if (console == "naomi") 64 * MB else MOST
/** Lo más que se copia de lo que elija el usuario: puede ser un archivo comprimido con varias. */
private const val LIMIT = 200L * MB

/** Las que vienen con los propios juegos en las colecciones de nombres cortos, y cómo se llama su archivo. */
internal val KITS = mapOf("cv" to "coleco.zip", "chf" to "channelf.zip")

/** Falta la BIOS, o una parte de ella, y sin eso no se abre ningún juego. */
internal fun lacksBios(system: File, console: String) = BIOS[console]?.must == true && lackingBios(system, console) != null
/** Las que son dos archivos y no valen de nada por separado. */
private val PAIRS = mapOf("intv" to listOf("exec.bin", "grom.bin"), "x68k" to listOf("iplrom.dat", "cgrom.dat"))
/** El primer archivo que falta, o null si no falta nada. */
private fun lackingBios(system: File, console: String): String? { val have = biosFiles(system, console).map { it.name }; return PAIRS[console]?.let { p -> p.find { it !in have } } ?: "".takeIf { have.isEmpty() } }

/** Las de Mega-CD que faltan: cada juego pide la de su zona, y sin ella el emulador no lo abre. */
internal fun lackingZones(system: File): String { val have = biosFiles(system, "mcd").map { it.name }
    return listOf("bios_CD_E.bin" to "europea", "bios_CD_U.bin" to "americana", "bios_CD_J.bin" to "japonesa").filter { it.first !in have }.joinToString(" y ") { "la ${it.second}, «${it.first}»" } }

/** Las que ya están puestas. Las de PS2 llevan al lado archivos pequeños, que solos no sirven. */
internal fun biosFiles(system: File, console: String): List<File> =
    // Una vacía no es ninguna: es lo que queda si la consola se apaga de golpe mientras se guardaba.
    File(system, folderOf(console)).listFiles().orEmpty().filter { it.length() > 0 && it.isFile && biosFor(console, it.name)?.let { to -> weighs(to, it.length()) } == true && (console != "ps2" || it.length() >= 4 * MB) }

private fun ByteArray.starts(vararg x: Int, at: Int = 0) = size >= at + x.size && x.indices.all { this[at + it].toInt() and 255 == x[it] }
/** Si [t] aparece en los primeros [until] bytes, en una posición múltiplo de [step]. */
private fun ByteArray.has(t: String, until: Int = size, step: Int = 1): Boolean {
    val x = t.toByteArray(Charsets.ISO_8859_1); var i = 0; val end = minOf(until, size) - x.size
    while (i <= end) { var k = 0; while (k < x.size && this[i + k] == x[k]) k++; if (k == x.size) return true; i += step }
    return false
}
private val ByteArray.packed get() = when { starts(0x50, 0x4B, 3, 4) -> "zip"; starts(0x37, 0x7A, 0xBC, 0xAF) -> "7z"; starts(0x52, 0x61, 0x72, 0x21) -> "rar"; else -> "" }

/** Una BIOS de PS2 lleva dentro un índice que empieza por RESET y nombra su versión. Es lo mismo que comprueba el emulador. */
private fun ps2(b: ByteArray) = b.size in 4 * MB..8 * MB && b.has("RESET\u0000", MB / 2, 16) && b.has("ROMVER\u0000", MB / 2, 16)
private fun ps1(b: ByteArray) = b.size == MB / 2 && (b.has("Sony Computer Entertainment") || b.has("Realtime Kernel"))

private fun saturn(b: ByteArray) = b.size == MB / 2 && b.has("SEGA SEGASATURN")
/** La de Mega-CD dice de qué zona es, al final de su cabecera. */
private fun megaCd(b: ByteArray) = if (b.size == MB / 8 && b.starts(0x53, 0x45, 0x47, 0x41, at = 0x100) && b.has("BOOT", 0x200)) "EUJ".find { it == b[0x1F0].toInt().toChar() } else null
/** Las de Neo Geo CD empiezan igual que sus juegos, y pueden venir con los bytes cambiados de dos en dos. */
private fun neoCd(b: ByteArray) = b.size == MB / 2 && (b.starts(0x00, 0x10, 0xF3, 0x00) || b.starts(0x10, 0x00, 0x00, 0xF3))
/** Las tarjetas de sistema de la PC Engine en su versión 3, la japonesa y la americana. No dicen lo que son: se conocen por la suma de todo lo que llevan. Delante pueden traer 512 bytes de más. */
private val CARDS = setOf(0x6D9A73EFL, 0x2B5B75FEL)
private fun card3(b: ByteArray) = b.size and 0x3FF.inv() == MB / 4 && java.util.zip.CRC32().apply { update(b, b.size - MB / 4, MB / 4) }.value in CARDS

private fun sum(b: ByteArray) = java.util.zip.CRC32().apply { update(b) }.value
/** Las que solo se conocen por la suma de lo que llevan, porque por dentro no dicen lo que son, y el nombre con el que las busca su emulador. */
private val SUMS = mapOf("cv" to mapOf(0x3AA93EF3L to "colecovision.rom"), "intv" to mapOf(0xCBCE86F7L to "exec.bin", 0x683A4158L to "grom.bin"),
    "o2" to mapOf(0x8016A315L to "o2rom.bin", 0xA318E8D6L to "c52.bin", 0xE20A9F41L to "g7400.bin", 0x11647CA5L to "jopac.bin"),
    "chf" to mapOf(0x04694ED9L to "sl31253.bin", 0x015C1E38L to "sl90025.bin", 0x9C047BA3L to "sl31254.bin"), "mini" to mapOf(0xAED3C14DL to "bios.min"),
    "x68k" to mapOf(0x72BDF532L to "keropi/iplrom.dat", 0x9F3195F1L to "keropi/cgrom.dat"),
    "amiga" to mapOf(0xA6CE1636L to "kick33180.A500", 0xC4F0F55FL to "kick34005.A500", 0xC3BDB240L to "kick37175.A500", 0x43B0DF7BL to "kick37350.A600", 0xFC24AE0DL to "kick40063.A600", 0x6C9B07D2L to "kick39106.A1200", 0x1483A091L to "kick40068.A1200",
        0x9E6AC152L to "kick39106.A4000", 0xD6BAE334L to "kick40068.A4000", 0x42BAA124L to "kick34005.CDTV", 0x1E62D4A5L to "kick40060.CD32", 0x87746BE2L to "kick40060.CD32.ext"),
    "msx" to mapOf(0x94EE12F3L to "msx/MSX.ROM", 0x6CDAF3A5L to "msx/MSX2.ROM", 0x66237ECFL to "msx/MSX2EXT.ROM", 0x00870134L to "msx/MSX2P.ROM", 0xB8BA44D3L to "msx/MSX2PEXT.ROM", 0x17FA392BL to "msx/PANASONICDISK.ROM", 0xCA3307D3L to "msx/PHILIPSDISK.ROM"))
/** Lo que ocupa cada una. Si alguna es de otra versión, vale con que se llame como debe y mida lo mismo. */
private val SIZES = mapOf("colecovision.rom" to 8192, "exec.bin" to 8192, "grom.bin" to 2048, "bios.min" to 4096, "keropi/iplrom.dat" to 131072, "keropi/cgrom.dat" to 786432,
    "msx/MSX.ROM" to 32768, "msx/MSX2.ROM" to 32768, "msx/MSX2EXT.ROM" to 16384, "msx/MSX2P.ROM" to 32768, "msx/MSX2PEXT.ROM" to 16384, "msx/PANASONICDISK.ROM" to 16384, "msx/PHILIPSDISK.ROM" to 16384) +
    KICKS.associateWith { if ("33180" in it || "34005" in it) MB / 4 else MB / 2 }
/** Mide lo que tiene que medir: en algunas colecciones hay archivos muy pequeños que se llaman igual que una Kickstart y no lo son. */
internal fun weighs(to: String, bytes: Long) = SIZES[to].let { it == null || to !in KICKS && !to.startsWith("msx/") && !to.startsWith("keropi/") || it.toLong() == bytes }

/** Un nombre corto y sin nada raro, para los archivos que no se llaman como de costumbre. */
private fun plainName(n: String) = n.substringBeforeLast('.').filter { it in 'a'..'z' || it in '0'..'9' || it == '-' }.take(20)

/**
 * Dónde hay que guardar un archivo que ha elegido el usuario; en ningún sitio si no es una BIOS de esa consola.
 * Se mira lo que lleva dentro, porque el nombre puede ser cualquiera.
 */
internal fun biosFrom(console: String, file: String, b: ByteArray): List<String> {
    val n = baseName(file).lowercase()
    // Cada zona tenía la suya, y no se sabe de cuál es por dentro: si el nombre no lo dice, vale para las tres.
    if (console == "sms") return if (b.size !in 8192..MB / 2 || b.size.countOneBits() != 1) emptyList() else biosFor(console, n)?.let(::listOf) ?: listOf("bios_E.sms", "bios_U.sms", "bios_J.sms")
    return listOfNotNull(when (console) {
        "nes" -> "disksys.rom".takeIf { b.size == 8192 && !b.starts(0x4E, 0x45, 0x53) }
        "gb", "gbc" -> if (!b.starts(0x31, 0xFE, 0xFF)) null else if (b.size == 256) "gb_bios.bin" else if (b.size == 2304) "gbc_bios.bin" else null
        "gba" -> "gba_bios.bin".takeIf { b.size == 16384 && b.starts(0x18, 0, 0, 0xEA) }
        "md" -> "bios_MD.bin".takeIf { b.size == 2048 && b.has("SEGA") }
        "gg" -> "bios.gg".takeIf { b.size == 1024 }
        "ps1" -> if (!ps1(b)) null else biosFor(console, n) ?: "scph${plainName(n)}.bin"
        "dc" -> if (b.size == 2 * MB) "dc/dc_boot.bin" else if (b.size == MB / 8) "dc/dc_flash.bin" else null
        "ps2" -> if (ps2(b)) biosFor(console, n) ?: "pcsx2/bios/ps2-${plainName(n)}.bin" else biosFor(console, n)?.takeIf { b.size < 4 * MB && n.substringAfterLast('.') !in setOf("bin", "rom") }
        "sat" -> if (saturn(b)) biosFor(console, n) ?: "saturn_bios.bin" else null
        "mcd" -> megaCd(b)?.let { "bios_CD_$it.bin" }
        "pcecd" -> "syscard3.pce".takeIf { card3(b) }
        "ngcd" -> if (neoCd(b)) biosFor(console, n)?.takeIf { !it.endsWith(".zip") } ?: "neocd/neocd-${plainName(n)}.rom" else null
        "arcade" -> if (b.packed != "zip") null else {
            // El navegador le pone un número si ya se había descargado antes: «neogeo (1).zip».
            val own = n.removeSuffix(".zip").replace(Regex("\\s*\\(\\d+\\)$"), "").takeIf { it in BOARDS }
            (own ?: inside(b).let { l -> if ("sfix.sfix" in l || "000-lo.lo" in l) "neogeo" else if (l.any { it.startsWith("pgm_") }) "pgm" else null })?.let { "fbneo/$it.zip" }
        }
        "naomi" -> if (b.packed != "zip") null else {
            val own = n.removeSuffix(".zip").replace(Regex("\\s*\\(\\d+\\)$"), "").takeIf { it in SEGA_BOARDS }
            (own ?: inside(b).let { l -> if ("bios0.ic23" in l) "awbios" else if (l.any { it.startsWith("epr-2157") }) "naomi" else null })?.let { "dc/$it.zip" }
        }
        "snes" -> "BS-X.bin".takeIf { b.size == MB && b.copyOfRange(0x7FC0, 0x7FD0).has("Satellaview BS-X") }
        "lynx" -> "lynxboot.img".takeIf { b.size == 512 }
        "a52" -> "5200.rom".takeIf { b.size == 2048 }
        in SUMS -> SUMS.getValue(console)[sum(b)] ?: biosFor(console, n)?.takeIf { b.size == (SIZES[it] ?: 1024) }
        else -> null
    })
}
private fun inside(zip: ByteArray) = runCatching { ZipInputStream(ByteArrayInputStream(zip)).use { z -> generateSequence { z.nextEntry }.map { baseName(it.name).lowercase() }.toSet() } }.getOrDefault(emptySet())

/** Lee [i] entero si no pasa de lo que ocupa una BIOS. */
private fun small(i: InputStream): ByteArray? {
    val o = java.io.ByteArrayOutputStream(); val b = ByteArray(1 shl 16)
    while (true) { val n = i.read(b); if (n < 0) return o.toByteArray(); if (o.size() + n > MOST) return null; o.write(b, 0, n) }
}

/** Deja una BIOS en su sitio. Hasta que está entera lleva otro nombre, porque un núcleo no puede encontrarse media, y no lo pierde hasta que está de verdad en el disco. */
private fun store(system: File, to: String, b: ByteArray) {
    val f = File(system, to); f.parentFile!!.mkdirs(); val part = File(f.path + ".parte")
    try { java.io.FileOutputStream(part).use { it.write(b); it.fd.sync() }; if (!part.renameTo(f)) throw java.io.IOException("renombrar") } finally { part.delete() }
}

/** De estas se acepta cualquier archivo que mida lo que la suya. Si no se sabe de qué consola es, tiene que decirlo también el nombre. */
private val LOOSE = setOf("nes", "sms", "gg", "dc", "lynx", "a52")
/** Las de Famicom Disk System: las dos de Nintendo y la de Sharp. */
private val DISKS = setOf(0x5E607DCFL, 0x1C7AE5D5L, 0x4DF24A6CL)

/** El número que pone el navegador, o Telegram, a un archivo que ya se había bajado: «neogeo (1).zip». */
private val COPY = Regex("\\s*\\(\\d+\\)(?=\\.\\w+$)")

/** Se llama como se llama siempre la de alguna consola. */
internal fun biosNamed(file: String) = baseName(file).let { n -> BIOS.keys.any { biosFor(it, n) != null } }

/** Las consolas de las que es un archivo del que no se dice cuál es, y dónde va en cada una. */
internal fun biosAny(file: String, b: ByteArray): Map<String, List<String>> {
    val n = baseName(file).lowercase()
    return BIOS.keys.filter { c -> when (c) {
        in LOOSE -> biosFor(c, n) != null || c == "nes" && b.size == 8192 && sum(b) in DISKS
        in SUMS -> b.size <= MB
        // La misma BIOS vale para las dos: cada una, en la suya.
        "gb" -> b.size == 256; "gbc" -> b.size == 2304
        // Estas también las conoce la placa de Arcade, pero son de otra consola. Y la de Neo Geo CD lleva una pieza de la de Neo Geo: sin las demás no es ella.
        "arcade" -> n !in KITS.values && (biosFor(c, n.replace(COPY, "")) != null || b.packed == "zip" && inside(b).let { l -> "sfix.sfix" in l || l.any { it.startsWith("pgm_") } })
        else -> true
    } }.associateWith { biosFrom(it, file, b) }.filterValues { it.isNotEmpty() }
}

/** En estas, con una basta: el emulador coge la que encuentra, y si ya hay una que va bien no se le pone otra al lado. */
private val ONE = setOf("ps2", "ngcd")

/** Lo que ha pasado con un archivo del tema de las BIOS. [of]: de qué consolas es; ninguna, si no se conoce. [at]: dónde están; en ningún sitio, si ya había otra distinta. [fresh]: las consolas en las que se acaba de poner. */
internal class Stocked(val of: Set<String>, val at: Set<String>, val fresh: Set<String>)

/**
 * Pone en su sitio una BIOS sin que nadie diga de qué consola es: se sabe por lo que lleva dentro. Si viene comprimida, se miran todas las que traiga.
 * Nunca cambia una que ya esté puesta.
 */
internal suspend fun stockBios(system: File, name: String, f: File): Stocked {
    val of = LinkedHashSet<String>(); val at = LinkedHashSet<String>(); val fresh = LinkedHashSet<String>()
    val had = ONE.associateWith { c -> biosFiles(system, c).map { it.nameWithoutExtension } }
    fun keep(n: String, b: ByteArray): Boolean {
        val l = biosAny(n, b)
        for ((c, to) in l) { of += c; for (x in to) {
            val t = File(system, x)
            // Las de PS2 traen al lado otros archivos pequeños, que se llaman igual que la suya.
            if (t.length() == 0L) { if (had[c].orEmpty().let { it.isNotEmpty() && t.nameWithoutExtension !in it }) continue; store(system, x, b); fresh += c; at += x }
            else if (t.length() == b.size.toLong() && t.readBytes().contentEquals(b)) at += x
        } }
        return l.isNotEmpty()
    }
    val head = f.inputStream().use { val b = ByteArray(8); it.read(b); b }.packed
    val known = f.length() <= (if (head == "zip") most("naomi") else MOST) && keep(name, f.readBytes())
    // Una de Arcade es el propio .zip, y dentro no hay nada más que buscar. Menos en la de Neo Geo CD, que además vale para esa consola.
    if (head.isNotEmpty() && (!known || baseName(name).startsWith("neocd", true))) unpacked(listOf(f), head) { n, i -> small(i())?.let { keep(n, it) } }
    return Stocked(of, at, fresh)
}

/**
 * Pone la BIOS que ha elegido el usuario donde la busca el núcleo; si viene comprimida, la saca. Los archivos elegidos no se tocan.
 * Devuelve lo que hay que contarle, y falla con un [Problem] si ninguno sirve.
 */
internal suspend fun installBios(ctx: Context, console: Console, picked: List<Uri>): String {
    val system = PlayActivity.system(ctx); val cr = ctx.contentResolver; val id = console.id; val put = LinkedHashSet<String>(); var other = false; var full = false
    fun keep(name: String, b: ByteArray) {
        if (id == "ps2" && ps1(b)) other = true
        for (to in biosFrom(id, name, b)) {
            store(system, to, b); put += to
        }
    }
    for (u in picked) {
        val name = runCatching { cr.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: u.lastPathSegment.orEmpty()
        val tmp = File(ctx.cacheDir, "bios.tmp")
        try {
            val whole = (cr.openInputStream(u) ?: throw Problem("No se puede leer ese archivo")).use { i -> tmp.outputStream().use { o ->
                val b = ByteArray(1 shl 17); var n = 0L; while (n <= LIMIT) { val r = i.read(b); if (r < 0) break; o.write(b, 0, r); n += r }; n <= LIMIT
            } }
            if (!whole) { full = true; continue }
            val head = tmp.inputStream().use { val b = ByteArray(8); it.read(b); b }; val had = put.size
            if (tmp.length() <= most(id)) keep(name, tmp.readBytes())
            // Un .zip de Arcade es la propia BIOS: solo se abre si no lo era.
            if (put.size == had && head.packed.isNotEmpty()) unpacked(listOf(tmp), head.packed) { n, i -> small(i())?.let { keep(n, it) } }
        } catch (e: Problem) { throw e } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("Cartucho", "bios", e); throw Problem("No se puede leer ese archivo. Puede estar dañado") } finally { tmp.delete() }
    }
    // De Intellivision hacen falta dos archivos: con uno solo aún no se puede jugar.
    if (id in PAIRS && put.isNotEmpty()) lackingBios(system, id)?.let { return "Falta el otro archivo: «$it»" }
    if (biosFiles(system, id).isNotEmpty() && put.isNotEmpty()) return "BIOS de ${console.name} instalada"
    throw Problem(when {
        other -> "Esa BIOS es de la primera PlayStation. Hace falta la de PlayStation 2"
        full -> "Ese archivo es demasiado grande para ser una BIOS"
        else -> "Ese archivo no es una BIOS de ${console.name}"
    })
}
