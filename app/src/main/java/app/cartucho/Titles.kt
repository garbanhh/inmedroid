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
private val PLACE = setOf("U", "E", "J", "S", "F", "G", "I", "K", "W", "UE", "JU", "JUE", "UK", "USA", "Europe", "Japan", "World", "Asia", "Spain", "France", "Germany", "Italy", "Korea", "Brazil", "Netherlands", "Sweden", "Australia", "EU", "GER", "FR", "SPA", "ITA")
private val TAGS = setOf("PD", "ST", "BS", "NP", "Unl", "Demo", "Sample", "Hack", "NTSC", "PAL")
private val NUMBERED = setOf("Disc", "Disk", "Rev", "Side")
private val GLUED = listOf("Europe", "USA", "Japan", "World", "Asia")
private val TONGUE = listOf("Eng", "Spa", "Esp", "Fre", "Ger", "Ita", "Por", "Bra", "Rus")
private fun digit(c: Char) = c in '0'..'9'
private fun number(s: String) = s.length in 1..2 && s.all(::digit)
private fun year(s: String, i: Int = 0) = i + 4 <= s.length && (s.startsWith("19", i) || s.startsWith("20", i)) && (digit(s[i + 2]) && digit(s[i + 3]) || s.startsWith("xx", i + 2))
private fun version(s: String) = s.length == 2 && (s[0] == 'V' || s[0] == 'v') && digit(s[1])
private val LETTERS = setOf("J", "U", "E", "JU", "JE", "UE", "JUE")
/** Lo que va detrás de la letra del país: «V1», «b1», «t1f1+C», «T+Spa100%», o «T» y luego «Eng2014». */
private fun copy(x: String, next: String?) = x.length > 1 && (x[0] in "Vabfhopt" && digit(x[1]) || x[0] == 'T' && x[1] in "+-") || x == "T" && next != null && next.any(::digit)
/** Dónde está el hueco antes de una versión que acaba en [end], como «v1.001» o «v1_001»; -1 si no hay. */
private fun versionAt(s: String, end: Int): Int {
    var i = end; while (i > 0 && digit(s[i - 1])) i--; if (i == end || end - i > 3 || i < 1 || s[i - 1] !in "._") return -1
    var j = i - 1; while (j > 0 && digit(s[j - 1])) j--
    return if (j < i - 1 && j > 2 && s[j - 1] in "vV" && s[j - 2] in " _") j - 2 else -1
}
/** «!», «b1», «h1C»: el estado de la copia. */
private fun dump(s: String): Boolean {
    if (s.all { it == '!' }) return true
    if (s.length < 2 || s[0] !in "hbfotap" || !digit(s[1])) return false
    var i = 1; while (i < s.length && digit(s[i])) i++; val n = i; while (i < s.length && s[i].isLetter()) i++
    return i - n <= 2 && s.indexOf('!', i).let { it < 0 || it == i } && (i until s.length).all { s[it] == '!' }
}
private fun tag(s: String) = s in TAGS || s.startsWith("Beta") && s.drop(4).all(::digit) || s.startsWith("Proto") && s.all { it.isLetterOrDigit() } || s.length in 2..3 && s[0] == 'M' && s.drop(1).all(::digit)
/** «En,Fr,Es» a partir de [i]. */
private fun tongues(s: String, i: Int): Boolean {
    val n = s.length - i; if (n < 2 || n % 3 == 1 || n == 2 && i == 0) return false
    return (i until s.length).all { when ((it - i) % 3) { 0 -> s[it] in 'A'..'Z'; 1 -> s[it] in 'a'..'z'; else -> s[it] == ',' } }
}
/** Una traducción, «T+Eng1»: lo que va detrás es quién la hizo. */
private fun translated(s: String): Boolean { val i = if (s.startsWith("JT")) 2 else if (s.startsWith("T")) 1 else return false; return i < s.length && (s[i] == '+' || s[i] == '-') && TONGUE.any { s.startsWith(it, i + 1) } }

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
    val b = Marks.strip(base).let { if (it.length == base.length) it else bareName(it) }
    if ('_' !in b || ' ' in b || '(' in b) {
        // «Juego v1.001 (1999)(Casa)»: la versión no es del título.
        val p = b.indexOf(" ("); val v = if (p > 0 && year(b, p + 2)) versionAt(b, p) else -1
        return if (v < 0) b else b.substring(0, v) + " (${b.substring(v + 1, p)})" + b.substring(p)
    }
    // «Juego_v1_001_1990OceanDisk_1_of_2» era «Juego v1.001 (1990)(Ocean)(Disk 1 of 2)».
    for (i in 1 until b.length - 5) if (b[i] == '_' && year(b, i + 1) && b[i + 5] in 'A'..'Z') {
        val d = maxOf(b.indexOf("Disk_", i), b.indexOf("Disc_", i)) + 5; val n = if (d < 5) "" else b.substring(d).takeWhile(::digit)
        val v = versionAt(b, i)
        return b.substring(0, if (v < 0) i else v).replace('_', ' ') + (if (v < 0) "" else " (${b.substring(v + 1, i).replace('_', '.')})") + " (${b.substring(i + 1, i + 5)})" + if (n.isEmpty()) "" else " (Disk $n)"
    }
    val w = b.split('_').filter { it.isNotEmpty() }; var n = w.size; val tags = ArrayList<String>(); val marked = b.length != base.length
    // De dónde es solo se dice una vez: en «Super_Juego_World_USA», «World» es del título.
    var placed = false; var spoken = false
    w.indexOfFirst(::translated).let { if (it > 0) { tags += "[${w[it]}]"; n = it } }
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
        else if (y in PLACE && (if (x != y) placed else !placed && (if (y == "World") spoken else y.length > 1 || marked || tags.isNotEmpty()))) { tags += "($y)"; placed = true; n-- }
        else { val g = if (placed) null else GLUED.find { x.startsWith(it) && tongues(x, it.length) }; if (g == null) break; placed = true; tags += "(${x.substring(g.length).trimEnd(',')})"; tags += "($g)"; n-- }
    }
    // «Juego_J_V1_1_T+Eng1_01_Autor» era «Juego (J) (V1.1) [T+Eng1.01_Autor]»: detrás de la letra del país ya no hay título.
    val o = (1 until n - 1).firstOrNull { w[it] in LETTERS && copy(w[it + 1], w.getOrNull(it + 2)) } ?: -1
    if (o > 0) { tags += "[${w.subList(o + 1, n).joinToString(" ")}]"; tags += "(${w[o]})"; n = o }
    return w.take(n).joinToString(" ") + tags.reversed().joinToString("") { " $it" }
}
