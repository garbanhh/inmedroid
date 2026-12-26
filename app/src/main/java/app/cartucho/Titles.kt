package app.cartucho

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Marcas de páginas web que algunas colecciones ponen al final de cada nombre: «Juego (USA) - Pagina.es.zip».
 * No salen en los títulos ni estorban al buscar la carátula. El archivo se queda como está.
 * No hay una lista: se aprenden al ver la misma repetida en muchos nombres.
 */
object Marks {
    @Volatile var known: Set<String> = emptySet()
    private val ENDS = listOf(".es", ".com", ".net", ".org", ".info", ".eu")
    private const val MANY = 20
    private const val BETWEEN = " _-"
    /** Lo más largo que puede ir detrás de la marca: «_info.nes». */
    private const val AFTER = 9

    fun load(p: SharedPreferences) { p.getStringSet("marcas", null)?.let { known = it.toSet() } }
    fun save(p: SharedPreferences) = p.edit { putStringSet("marcas", known) }

    /** Añade las que se repiten. Dice si hay alguna nueva: entonces hay que rehacer los títulos. */
    fun learn(files: Iterable<String>): Boolean {
        val n = HashMap<String, Int>()
        for (f in files) word(f)?.let { n[it] = (n[it] ?: 0) + 1 }
        val new = n.filterValues { it >= MANY }.keys - known
        if (new.isNotEmpty()) known = known + new
        return new.isNotEmpty()
    }

    /** La página con la que acaba un nombre. Solo con su punto: en «Juego_es», «es» es el idioma. */
    private fun word(f: String): String? {
        val b = f.lastIndexOf('.').let { if (it < 0) f.length else it }
        val end = ENDS.firstOrNull { f.regionMatches(b - it.length, it, 0, it.length, true) } ?: return null
        val to = b - end.length; var i = to
        while (i > 0 && f[i - 1].isLetterOrDigit()) i--
        return if (to - i >= 4 && i >= 2 && f[i - 1] in BETWEEN) f.substring(i, to).lowercase() else null
    }

    /** El nombre sin la marca, también si va como «_Pagina_es», con otra extensión detrás o dos veces. */
    fun strip(b: String): String { var s = b; repeat(3) { val n = once(s); if (n.length == s.length) return s; s = n }; return s }
    private fun once(b: String): String {
        for (m in known) {
            var i = b.length - m.length; val last = maxOf(1, i - AFTER)
            while (i >= last) {
                if (b[i - 1] in BETWEEN && b.regionMatches(i, m, 0, m.length, true) && (i + m.length == b.length || !b[i + m.length].isLetterOrDigit()))
                    return b.substring(0, i).trimEnd(' ', '_', '-').ifEmpty { b }
                i--
            }
        }
        return b
    }
}

// Lo que sigue se mira en cada palabra de miles de nombres. Va letra a letra porque en Android las expresiones regulares son lentas.
private val PLACE = setOf("U", "E", "J", "S", "F", "G", "I", "K", "W", "UE", "JU", "JE", "JUE", "ES", "GE", "JP", "Usa", "UK", "USA", "Europe", "Japan", "World", "Asia", "Spain", "France", "Germany", "Italy", "Korea", "Brazil", "Belgium", "Netherlands", "Sweden", "Australia", "EU", "GER", "FR", "SPA", "ITA")
private val TAGS = setOf("PD", "ST", "BS", "NP", "Unl", "Demo", "Sample", "Hack", "NTSC", "PAL")
private val NUMBERED = setOf("Disc", "Disk", "Rev", "Side")
private val GLUED = listOf("Europe", "USA", "Japan", "World", "Asia")
private val TONGUE = listOf("Eng", "Spa", "Esp", "Fre", "Ger", "Ita", "Por", "Bra", "Rus")
private fun digit(c: Char) = c in '0'..'9'
private fun number(s: String) = s.length in 1..2 && s.all(::digit)
private fun year(s: String, i: Int = 0) = i + 4 <= s.length && (s.startsWith("19", i) || s.startsWith("20", i)) && (digit(s[i + 2]) && digit(s[i + 3]) || s.startsWith("xx", i + 2) || digit(s[i + 2]) && s[i + 3] == 'x')
/** «v02», «v1.1». */
private fun numbered(s: String) = s.length in 3..5 && (s[0] == 'v' || s[0] == 'V') && digit(s[1]) && s.drop(1).all { digit(it) || it == '.' }
private fun version(s: String) = s.length == 2 && (s[0] == 'V' || s[0] == 'v') && digit(s[1])
private val LETTERS = setOf("J", "U", "E", "JU", "JE", "UE", "JUE", "G", "F", "S", "I", "BS", "ST")
/** Los nombres de país que una colección pone detrás del título. «World» puede ser del propio título: hace falta algo más. */
private val LANDS = listOf("Europe", "USA", "Japan", "Germany", "France", "Spain", "Italy", "Netherlands", "Belgium", "Sweden", "Australia", "Korea", "Brazil", "China", "Taiwan", "Asia", "Russia", "Denmark", "Finland", "Norway", "Portugal", "Poland", "Canada", "Greece", "Scandinavia", "World", "EUR", "JPN")
private val TWO = setOf("United Kingdom", "Hong Kong", "Latin America")
private val AFTER = setOf("Rev", "Disc", "Disk", "Beta", "Proto", "Demo", "Kiosk", "Sample", "Unl", "Alt", "b", "SGB", "SGB,", "GB", "NP", "NP,", "BS", "ST", "Virtual", "Switch", "Wii", "GameCube", "Rumble", "Debug", "SegaNet", "Sega", "Promo", "EDC", "Collector's", "Limited", "NDSi", "Wi", "Possible", "Pirate", "Aftermarket", "zip", "En", "Fr", "De", "Es", "It", "Ja", "SPANISH")
private val BEFORE = setOf("of", "in", "the", "to", "from", "vs", "over", "La", "Le", "The", "Cup")
/** Lo de antes dice que el país es del título: «Tour_de_France». En «Sims_3,_The_Europe» no: ese «The» es del principio. */
private fun titled(w: List<String>, i: Int) = i > 0 && (w[i - 1] in BEFORE && !(i > 1 && w[i - 2].endsWith(',')) || w[i - 1] == "de" && w[i].startsWith("France"))
/** Lo que va detrás de la letra del país: «V1», «b1», «t1f1+C», «T+Spa100%», o «T» y luego «Eng2014». */
private fun copy(x: String, next: String?) = x.length > 1 && (x[0] in "Vabfhopt" && digit(x[1]) || x[0] == 'T' && x[1] in "+-") || x == "T" && next != null && (next.any(::digit) || TONGUE.any(next::startsWith)) || x in COPIES || x.startsWith("Hack") && x.length > 4 && digit(x[4]) || x == "V" && next == "ROM" || x.length == 2 && x[0] == 'M' && digit(x[1])
private val COPIES = setOf("VC", "hI", "hIR", "Sample", "Hack", "NP", "PD", "Unl", "Beta", "Proto", "Prototype")
/** Dónde está el hueco antes de una versión que acaba en [end], como «v1.001» o «v1_001»; -1 si no hay. */
private fun versionAt(s: String, end: Int): Int {
    var i = end; while (i > 0 && digit(s[i - 1])) i--; if (i == end || end - i > 3 || i < 1 || s[i - 1] !in "._") return -1
    var j = i - 1; while (j > 0 && digit(s[j - 1])) j--
    return if (j < i - 1 && j > 2 && s[j - 1] in "vV" && s[j - 2] in " _") j - 2 else -1
}
private val SMALL = setOf("of", "the", "to", "no", "in", "on", "and", "vs", "de", "del", "la", "el", "y", "a", "for", "with", "at", "ni")
private val FIGURE = setOf("ii", "iii", "iv", "vi", "vii", "viii", "ix", "xi", "xii")
/** Un nombre escrito todo en minúsculas, con sus mayúsculas: «king of fighters '94, the» → «King of Fighters '94, The». Si ya lleva alguna, se queda como está. */
internal fun raised(s: String): String {
    if (s.any { it.isUpperCase() }) return s
    val w = s.split(' '); val last = w.lastIndex
    return w.mapIndexed { i, x ->
        if (x in FIGURE) x.uppercase() else if (x in SMALL && i > 0 && i < last) x
        else x.split('-').joinToString("-") { p -> p.replaceFirstChar { it.uppercaseChar() } }
    }.joinToString(" ")
}
/** «!», «b1», «h1C»: el estado de la copia. */
private fun dump(s: String): Boolean {
    if (s.all { it == '!' }) return true
    if (s.startsWith("hI") && (s.length == 2 || s == "hIR" || dump(s.substring(2))) || s.startsWith("hM") && s.length in 3..5 && s.drop(2).all(::digit)) return true
    if (s.length < 2 || s[0] !in "hbfotap" || !digit(s[1])) return false
    var i = 0
    // Varias seguidas: «b1t1».
    while (i + 1 < s.length && s[i] in "hbfotap" && digit(s[i + 1])) { i++; while (i < s.length && digit(s[i])) i++ }
    if (i < s.length && s[i] == '+') { i++; while (i < s.length && digit(s[i])) i++ }
    val n = i; while (i < s.length && s[i].isLetter()) i++
    return i - n <= 2 && (i until s.length).all { s[it] == '!' }
}
/** «2M»: de qué tirada de fábrica es un disco de Saturn. */
private fun pressed(s: String) = s.trimEnd(',').let { it.length in 2..3 && it.last() == 'M' && it.dropLast(1).all(::digit) }
private fun tag(s: String) = s in TAGS || s.startsWith("Beta") && s.drop(4).all(::digit) || s.startsWith("Proto") && s.all { it.isLetterOrDigit() } || s.length in 2..3 && s[0] == 'M' && s.drop(1).all(::digit)
/** «En,Fr,Es» a partir de [i]. */
private fun tongues(s: String, i: Int): Boolean {
    val n = s.length - i; if (n < 2 || n % 3 == 1 || n == 2 && i == 0) return false
    return (i until s.length).all { when ((it - i) % 3) { 0 -> s[it] in 'A'..'Z'; 1 -> s[it] in 'a'..'z'; else -> s[it] == ',' } }
}
/** Una traducción, «T+Eng1»: lo que va detrás es quién la hizo. */
private fun translated(s: String): Boolean { val i = if (s.startsWith("JT")) 2 else if (s.startsWith("T")) 1 else return false; return i < s.length && (s[i] == '+' || s[i] == '-') && TONGUE.any { s.startsWith(it, i + 1) } }

/** Un país pegado a otra cosa: «v01Europe», «LegacyEuropeEn,Fr», «EuropeM5». Da lo de antes, el país y lo de después. */
private fun glued(x: String): Triple<String, String, String>? {
    for (l in BIG) {
        val i = x.lastIndexOf(l); if (i < 0) continue
        val a = x.substring(0, i); val b = x.substring(i + l.length)
        if (a.isEmpty() && b.isEmpty() || a.isNotEmpty() && !a.last().isLowerCase() && !digit(a.last()) && a.last() != '!') continue
        if (b.isEmpty() || b[0] == 'M' && b.length in 2..3 && b.drop(1).all(::digit) || b.length > 1 && b[0] in 'A'..'Z' && b[1] in 'a'..'z' && (b.length == 2 || ',' in b || b == "French")) return Triple(a, l, b)
    }
    return null
}
private val BIG = listOf("Europe", "europe", "USA", "Japan", "Germany", "France", "Spain", "Italy")

/**
 * El último país que hay entre las palabras, si detrás ya no puede haber título: «Juego_Europe_Disc_2_Soviet» era «Juego (Europe) (Disc 2 Soviet)».
 * Da el título y las señas, o null si no está claro.
 */
private fun landed(w: List<String>, marked: Boolean, bs: Boolean): Pair<String, String>? {
    for (r in w.lastIndex downTo 1) {
        val x = w[r].trimEnd(','); val two = r > 1 && "${w[r - 1]} $x" in TWO
        val g = if (two || LANDS.any { it.equals(x, true) }) null else glued(x) ?: continue
        val next = w.getOrNull(r + 1); var from = if (two) r - 1 else r
        val sure = next != null && (next in AFTER || dump(next) || tag(next) || version(next) || pressed(next) || tongues(next.trimEnd(','), 0) || ',' in next && next.length > 4 && next[2] == ',' || year(next) && next.length == 4 && x != "World")
        if (g == null && !two && !sure) {
            // «Tour_de_France», «World_Cup_USA_94», «Super_Mario_World».
            if (x.equals("World", true) || bs || titled(w, r) || next != null && (digit(next[0]) && next.length < 4 || w.drop(r + 1).any { it in LETTERS }) || !marked && next != null) continue
        }
        while (from > 1 && w[from - 1].endsWith(',') && LANDS.any { it.equals(w[from - 1].trimEnd(','), true) }) from--
        val rest = w.drop(r + 1); val said = rest.takeWhile { tongues(it.trimEnd(','), 0) }.size.coerceAtMost(1)
        // «Juego_v02USA», «Juego_v1_1_Germany»: la versión no es del título.
        var to = from; var v = g?.first.orEmpty()
        if (v.isEmpty() && to > 2 && number(w[to - 1]) && version(w[to - 2])) { v = "${w[to - 2]}.${w[to - 1]}"; to -= 2 } else if (v.isEmpty() && to > 1 && numbered(w[to - 1])) v = w[--to]
        else if (v.length == 1 && digit(v[0]) && to > 1 && w[to - 1] == "Rev") { v = "Rev $v"; to-- }
        val aside = numbered(v) || v.startsWith("Rev ")
        val title = (w.take(to) + listOfNotNull(v.takeIf { it.isNotEmpty() && !aside })).joinToString(" ")
        val lands = if (g != null) g.second else w.subList(from, r + 1).joinToString(" ").trimEnd(',')
        return title to (if (aside) " ($v)" else "") + " ($lands)" + (if (g == null || g.third.isEmpty()) "" else " (${g.third.trimEnd(',')})") + (if (said == 0) "" else " (${rest[0].trimEnd(',')})") + rest.drop(said).joinToString(" ").trimEnd(',').let { if (it.isEmpty()) "" else " ($it)" }
    }
    return null
}
/** Una traducción sin su signo: «Juego_J_T_Eng_98_Autor». Dice en qué palabra empieza; -1 si no hay. */
private fun retold(w: List<String>): Int { for (i in 2 until w.size - 1) if (w[i] == "T" && TONGUE.any(w[i + 1]::startsWith)) return i; return -1 }

private val INSIDE by lazy { CONSOLES.flatMap { it.own + it.shared }.toSet() }
/** Al quitar la marca puede quedar al final la extensión de verdad: «Juego (USA).3ds», «Juego_USA_3ds». */
private fun bareName(b: String): String {
    val i = b.indexOfLast { it == '.' || it == '_' }; if (i < 1) return b
    val x = b.substring(i + 1); return if ((b[i] == '.' || x.length > 2) && x == x.lowercase() && x in INSIDE) b.substring(0, i) else b
}

/**
 * El nombre sin marcas y con sus señas entre paréntesis. Al subir un archivo, Telegram cambia a veces los signos por guiones bajos:
 * «Juego_USA_Rev_1» era «Juego (USA) (Rev 1)», y sin los paréntesis no se sabe qué es título y qué no.
 */
internal fun tidy(base: String): String {
    val b = Marks.strip(base).let { if (it.length == base.length && ('_' !in it || ' ' in it)) it else bareName(it) }.let { if (UNSURE.containsMatchIn(it)) return tidy(it.replace(UNSURE, "")) + " (Unk)" else it }
    // «Juego_Disk3», «Juego (AGA)_DiskB»: así van los discos de Amiga. Lo de delante se mira como si no estuviera.
    TAIL.find(b)?.let { t -> return settle(b.substring(0, t.range.first), base) + " (Disk ${t.groupValues[1]})" }
    return settle(b, base)
}
/** Cómo se llama un disco por dentro, que es como lo pide el juego: del «(Disk 3 of 4)(Disk 2)» dirá «ponga el Disk 2». Nada, si el archivo no lo dice. */
internal fun discTag(file: String) = TAGGED.find(file)?.groupValues?.get(1) ?: TAGGED_GLUED.find(file)?.groupValues?.get(1)?.replace('_', ' ') ?: ""
private val TAGGED = Regex("""\(Disk \d+ of \d+\)\(([^)]{1,20})\)""")
private val TAGGED_GLUED = Regex("""Disk_\d+_of_\d+_?(Disk_[A-Z0-9]|System|Program|Opening|Game|Scenario_?\d|Data(?:_?[A-Z0-9](?![a-z]))?)""")
/** «ZZZ-UNK-Juego»: quien hizo la colección no sabía qué juego era. */
private val UNSURE = Regex("^ZZZ[-_ ]UNK[-_ ]+")
private val TAIL = Regex("""_Disk(\d{1,2}|[A-H])$""")
/** Lo que va detrás de «Disk_1_of_2» en los nombres sin paréntesis: cómo se llama ese disco y, pegado, si es otra copia. «Disk_Aa2», «Dataa», «System». */
private val MARKED = Regex("""^(?:_?Disk_[A-Z0-9]|[A-Z][A-Za-z_]*?(?:_?\d+|_[A-Z])?)(a\d*)$""")

/** WHDLoad: los juegos de Amiga preparados para disco duro se llaman todos igual, «AlienBreed2_v1.4_AGA_0044». */
internal fun whdload(b: String): String? {
    // Las palabras van juntas, cada una con su mayúscula.
    fun apart(s: String) = s.replace(Regex("(?<=[a-z!'])(?=[A-Z0-9&])|(?<=[A-Z0-9&])(?=[A-Z][a-z])|(?<=[0-9])(?=[A-Z])"), " ")
    // Los hay sin versión: con el modelo pegado, «AlfredChickenAGA», o sin nada, «CruiseForACorpse». Los de dos palabras se dejan: «SimCity» se llama así.
    if (ONEWORD.matches(b) && !b.endsWith("AGA") && !b.endsWith("CD32")) apart(b).let { return if (it.count { c -> c == ' ' } > 1) it else null }
    MODEL.matchEntire(b)?.let { return "${apart(it.groupValues[1])} (${it.groupValues[2]})" }
    val m = WHD.matchEntire(b) ?: return null; val (name, v, more) = m.destructured
    return "${apart(name)} (v$v)" + more.split('_').filter { it.isNotEmpty() && !(it.length == 4 && it.all(::digit)) }.joinToString("") { " ($it)" }
}
private val ONEWORD = Regex("""[A-Z0-9][A-Za-z0-9&'!+-]*""")
private val MODEL = Regex("""([A-Z0-9][A-Za-z0-9&'!+-]*[a-z0-9])(AGA|CD32|CDTV)""")
private val WHD = Regex("""([A-Z0-9][A-Za-z0-9&'!+-]*)_[vV](\d[\d.]*[a-z]?)((?:_[A-Za-z0-9&]+)*)""")

private fun settle(b: String, base: String): String {
    if ('_' !in b || ' ' in b || '(' in b) {
        // «Juego v1.001 (1999)(Casa)»: la versión no es del título.
        val p = b.indexOf(" ("); val v = if (p <= 0) -1 else if (year(b, p + 2)) versionAt(b, p) else b.lastIndexOf(' ', p - 1).let { if (it > 0 && numbered(b.substring(it + 1, p))) it else -1 }
        return if (v < 0) b else b.substring(0, v) + " (${b.substring(v + 1, p)})" + b.substring(p)
    }
    // «Aero_fighters_2_1994snkjp_us!sonic_wings_2» era «Aero fighters 2 (1994)(SNK)(JP-US)[!]» y, detrás, su otro nombre. Así van los de Neo Geo CD.
    val bang = b.indexOf('!')
    for (i in 1 until bang - 5) if (b[i] == '_' && year(b, i + 1) && b[i + 5] in 'a'..'z') {
        val who = b.substring(i + 5, bang); val land = if (who.endsWith("jp_us")) "Japan, USA" else if (who.endsWith("jp")) "Japan" else continue
        return b.substring(0, i).replace('_', ' ') + " (${b.substring(i + 1, i + 5)}) ($land)"
    }
    // «Juego_v1_001_1990OceanDisk_1_of_2» era «Juego v1.001 (1990)(Ocean)(Disk 1 of 2)».
    for (i in 1 until b.length - 5) if (b[i] == '_' && year(b, i + 1) && (b[i + 5] in 'A'..'Z' || b[i + 5] in 'a'..'z' && b.indexOf("Disk_", i) > 0)) {
        val d = maxOf(b.indexOf("Disk_", i), b.indexOf("Disc_", i)) + 5; val n = if (d < 5) "" else b.substring(d).takeWhile(::digit)
        val v = versionAt(b, i)
        val again = if (n.isEmpty()) null else b.substring(d + n.length).let { t -> if (t.startsWith("_of_")) t.substring(4).trimStart { digit(it) } else "" }.let { MARKED.find(it)?.groupValues?.get(1) }
        return b.substring(0, if (v < 0) i else v).replace('_', ' ') + (if (v < 0) "" else " (${b.substring(v + 1, i).replace('_', '.')})") + " (${b.substring(i + 1, i + 5)})" + (if (n.isEmpty()) "" else " (Disk $n)") + if (again == null) "" else " [$again]"
    }
    val w = b.split('_').filter { it.isNotEmpty() }; var n = w.size; val tags = ArrayList<String>(); val marked = b.length != base.length
    // De dónde es solo se dice una vez: en «Super_Juego_World_USA», «World» es del título.
    var placed = false; var spoken = false
    // Telegram recorta los nombres largos: si está cortado, lo último también son señas.
    val cut = base.length > 57
    // De una traducción, lo de detrás es su autor, y al final puede ir el estado de la copia: «Juego_J_T+Eng1_00_Autor_b1».
    (w.indexOfFirst(::translated).takeIf { it > 0 } ?: retold(w)).let { if (it > 0) { var e = w.size; while (e > it + 1 && dump(w[e - 1])) tags += "[${w[--e]}]"; tags += "[${w.subList(it, e).joinToString(" ")}]"; n = it } }
    while (n > 1) {
        val x = w[n - 1]; val y = x.trimEnd(',')
        if (n > 4 && w[n - 2] == "of" && w[n - 4] in NUMBERED) { tags += "(${w[n - 4]} ${w[n - 3]})"; n -= 4 }
        else if (n > 2 && x.length <= 2 && w[n - 2] in NUMBERED) { tags += "(${w[n - 2]} $x)"; n -= 2 }
        else if (n > 3 && number(x) && number(w[n - 2]) && year(w[n - 3]) && w[n - 3].length == 4) { tags += "(${w[n - 3]}-${w[n - 2]}-$x)"; n -= 3 }
        else if (n > 2 && number(x) && version(w[n - 2])) { tags += "(${w[n - 2]}.$x)"; n -= 2 }
        else if (n > 2 && x == "Enhanced" && w[n - 2].uppercase() == w[n - 2].replace('i', 'I')) { tags += "(${w[n - 2]} $x)"; n -= 2 }
        else if (n > 2 && !placed && marked && x.length == 4 && year(x) && w[n - 2] in PLACE && w[n - 2] != "World") { tags += "($x)"; n-- }
        else if (dump(x)) { tags += "[$x]"; n-- }
        else if (tag(x)) { tags += "($x)"; n-- }
        else if (!placed && tongues(x, 0)) { tags += "($x)"; spoken = true; n-- }
        // Una letra o «World» sueltos pueden ser del título: hace falta algo más que diga que son señas.
        else if (y in PLACE && (if (x != y) placed else !placed && (if (y == "World") spoken || marked && tags.any { it.startsWith("(Rev") || it == "(Unl)" } else (y.length > 1 || marked || cut || tags.isNotEmpty()) && !titled(w, n - 1)))) { tags += "($y)"; placed = true; n-- }
        else { val g = if (placed) null else GLUED.find { x.startsWith(it) && tongues(x, it.length) }; if (g == null) break; placed = true; tags += "(${x.substring(g.length).trimEnd(',')})"; tags += "($g)"; n-- }
    }
    if (!placed) landed(w.take(n), marked || cut, "(BS)" in tags)?.let { (t, more) -> return t + more + tags.reversed().joinToString("") { " $it" } }
    // «Juego_J_V1_1_T+Eng1_01_Autor» era «Juego (J) (V1.1) [T+Eng1.01_Autor]»: detrás de la letra del país ya no hay título.
    val o = (1 until n - 1).firstOrNull { w[it] in LETTERS && copy(w[it + 1], w.getOrNull(it + 2)) } ?: -1
    if (o > 0) { tags += "[${w.subList(o + 1, n).joinToString(" ")}]"; tags += "(${w[o]})"; n = o }
    return w.take(n).joinToString(" ") + tags.reversed().joinToString("") { " $it" }
}
