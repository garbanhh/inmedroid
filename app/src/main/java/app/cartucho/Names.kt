package app.cartucho

import kotlin.math.ln

/** Nombre de verdad de los juegos cuyos archivos van en corto: «sf2» o «kof96». Sale de las listas de FinalBurn Neo y MAME. */
open class ShortNames {
    class Entry(val parent: String, val name: String, val disc: String = "")
    @Volatile private var all: Map<String, Entry> = emptyMap()
    val ready get() = all.isNotEmpty()

    /** Líneas «archivo, original del que deriva, nombre», separadas por tabuladores. Si el juego iba en disco, al final va cómo se llama. */
    fun load(lines: Sequence<String>) { all = lines.mapNotNull { l -> l.split('\t').takeIf { it.size in 3..4 }?.let { it[0] to Entry(it[1], it[2], it.getOrElse(3) { "" }) } }.toMap(HashMap(16000)) }
    /** La lista es larga y casi nunca hace falta: se lee la primera vez que se pregunta por un juego. */
    @Volatile var source: (() -> Unit)? = null
    protected fun entry(file: String): Entry? {
        // Solo se quita cuando ya está leída: si no, otro que pregunte a la vez no espera, y se queda sin nombre.
        if (source != null) synchronized(this) { source?.let { runCatching(it); source = null } }
        return all[file.substringBeforeLast('.').lowercase()]
    }
    fun title(file: String) = entry(file)?.let { bare(it.name).substringBefore(" / ") }
    /** No sale de ningún otro: es la variante principal. */
    fun first(file: String) = entry(file)?.parent?.isEmpty() == true
    /** El juego del que sale, que puede hacer falta para abrirlo. */
    fun parent(file: String) = entry(file)?.parent?.ifEmpty { null }
    /** El disco (GD-ROM) que necesita además del .zip, que solo lleva la llave; null si el .zip es el juego entero. */
    fun disc(file: String) = entry(file)?.disc?.ifEmpty { null }
    /** Su nombre y el del juego original, por si solo hay carátula de ese. */
    fun names(file: String) = entry(file)?.let { listOfNotNull(it.name, all[it.parent]?.name) }.orEmpty()
}

/** Los de Arcade, todos: también los de NAOMI y Atomiswave. */
object Arcade : ShortNames()
/** Algunas colecciones llaman igual a los de Game Gear, NES, SG-1000 y SuperGrafx: «aliensynj». Aquí van con su consola delante: «gg/aliensynj». */
object Pocket : ShortNames() {
    private val HAS = setOf("gg", "nes", "sg", "pce", "cv", "chf", "msx")
    /** El nombre entero, con sus señas; null si no es uno de estos. Los prototipos van numerados y no están en la lista: «tazmarsp12». */
    fun full(base: String, console: String): String? {
        if (console !in HAS || base.length < 2 || !base.all { it in 'a'..'z' || it in '0'..'9' }) return null
        entry("$console/$base.")?.let { return it.name }
        val n = base.trimEnd { it in '0'..'9' }; if (!n.endsWith('p')) return null
        val e = entry("$console/$n.") ?: entry("$console/${n.dropLast(1)}.") ?: return null
        return bare(e.name) + (e.name.substringAfter('(', "").substringBefore(')').split(", ").filter { it != "Prototype" }.joinToString(", ").let { if (it.isEmpty()) "" else " ($it)" }) + " (Proto ${base.drop(n.length).trimStart('0')})"
    }
}
/** El nombre de un archivo con sus señas entre paréntesis, sea cual sea la forma en que venga escrito. «.lossy» solo dice que el disco se comprimió perdiendo algo de sonido. */
internal fun labelOf(file: String, console: String): String = file.substringBeforeLast('.').let { if (it.endsWith(".lossy", true)) it.dropLast(6) else it }.let { b -> Pocket.full(Marks.strip(b), console) ?: (if (console == "amiga") whdload(Marks.strip(b).removeSuffix(".hdf")) else null) ?: tidy(b) }

private val TAGS = Regex("""\s*[(\[][^)\]]*[)\]]""")
private val DROP = Regex("""['’.]""")
private val DOT = Regex("""(?<=\p{L}{2})\.""")
private val DISC = Regex("""\b(?:dis[ck]o? ?\d|cd ?\d|v\d+)\b""")
private val ARTICLE = Regex(""", (?:los|las|el|la|les|le|der|die|das)\b|^(?:los|las|el|la|les|le) (?=.)""")
private val SPLIT = Regex("""[^\p{L}\p{N}]+""")
private val DIGITS = Regex("""\d+""")
private val SUBTITLE = Regex(""" - |: |_ """)
private val OTHER = Regex(""" [~/] """)
private val OTHER_OR_AND = Regex(""" [~_] """)
private val SKIP = setOf("the", "a", "an", "and", "version", "versus", "vs")
private val ROMAN = listOf("ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x", "xi", "xii", "xiii").withIndex().associate { (i, r) -> r to "${i + 2}" }
private val REGIONS = listOf("Spain", "Europe", "World", "USA", "Australia", "France", "Germany", "Italy", "Brazil", "Korea", "Asia", "Japan")
private val CODES = mapOf("S" to "Spain", "E" to "Europe", "UK" to "Europe", "U" to "USA", "UE" to "USA", "JU" to "USA", "J" to "Japan", "W" to "World", "JUE" to "World", "F" to "France", "G" to "Germany")
private val PAREN = Regex("""\(([^)]*)\)""")
private val ODD = Regex("""\((?:Proto|Beta|Demo|Sample|Pirate|Unl|Aftermarket|Virtual Console|Alt|Hack|Kiosk)|\[""", RegexOption.IGNORE_CASE)
/** Letras que el archivo de carátulas no admite en sus nombres. */
private val BANNED = Regex("""[&*/:`<>?\\|"]""")

/** El nombre sin lo que va entre paréntesis. */
internal fun bare(s: String) = s.replace(TAGS, " ").trim().ifEmpty { s }
private val SPANISH = listOf("España", "Europa", "Mundial", "Estados Unidos", "Australia", "Francia", "Alemania", "Italia", "Brasil", "Corea", "Asia", "Japón")
/** Dónde salió esa edición, en español. */
internal fun edition(n: String) = regions(n).joinToString(", ") { SPANISH[REGIONS.indexOf(it)] }

/** Las palabras que cuentan: sin acentos, artículos ni signos, y con los números romanos en cifras. */
internal fun words(s: String) = plain(s).lowercase().replace(DOT, " ").replace(DROP, "").replace(DISC, " ").replace(ARTICLE, " ").split(SPLIT).filter { it.isNotEmpty() && it !in SKIP }.map { ROMAN[it] ?: it }
private fun key(s: String) = words(s).joinToString("")
private fun numbers(k: String) = DIGITS.findAll(k).joinToString(",") { it.value }
private fun regions(s: String) = PAREN.findAll(s).flatMap { it.groupValues[1].split(',') }.map { it.trim() }.mapNotNull { CODES[it] ?: it.takeIf { r -> r in REGIONS } }.toSet()
private fun pairs(k: String): IntArray = IntArray((k.length - 1).coerceAtLeast(0)) { k[it].code shl 16 or k[it + 1].code }.distinct().sorted().toIntArray()

/** Palabras que mucha gente no escribe, o escribe sin que estén en el nombre. */
private val OPTIONAL = setOf("THE", "OF", "AND", "A", "AN", "Y", "E", "DE", "DEL", "EL", "LA", "LOS", "LAS", "EDICION", "EDITION", "VERSION")
/** Con lo que empiezan muchos nombres sin que nadie lo tenga en cuenta: «Los Simpsons» va con los demás de los Simpson. */
private val ARTICLES = listOf("LOS ", "LAS ", "EL ", "LA ", "THE ", "A ", "AN ", "UN ", "UNA ")
/** El nombre, que va como [Game.key], sin el artículo de delante. */
internal fun unarticled(k: String): String { for (a in ARTICLES) if (k.length > a.length && k.startsWith(a)) return k.substring(a.length); return k }
/** «Simpsons PSP» es buscar «Simpsons» solo en PSP: la consola y lo demás. El nombre más largo gana: «Game Boy Advance» antes que «Game Boy». */
private val NAMED by lazy { CONSOLES.flatMap { c -> (listOf(c.short, c.name, c.folder, c.id) + c.aliases).map { plain(it) to c.id } }.filter { it.first.length > 1 }.distinct().sortedByDescending { it.first.length } }
internal fun consoleIn(q: String): Pair<String, String>? = NAMED.firstNotNullOfOrNull { (n, id) -> if (q.length < n.length + 2) null else if (q.endsWith(" $n")) id to q.dropLast(n.length).trim() else if (q.startsWith("$n ")) id to q.drop(n.length).trim() else null }?.takeIf { it.second.isNotEmpty() }

private val TWINS = ROMAN.entries.flatMap { (r, n) -> listOf(r.uppercase() to n, n to r.uppercase()) }.toMap()

/**
 * Lo que se ha escrito para buscar. No hace falta que esté seguido en el nombre: «Pokemon Esmeralda» encuentra «Pokemon - Edicion Esmeralda».
 * Vale el principio de cada palabra, en cualquier orden, y da igual «Megaman» que «Mega Man» o «7» que «VII».
 */
internal class Sought(q: String) {
    private val whole = plain(q.trim())
    private val short = unarticled(whole)
    /** Se ha escrito con artículo: entonces van delante los que también lo llevan. */
    fun exact(k: String) = short.length == whole.length || k.startsWith(whole)
    /** La última se puede estar escribiendo todavía, así que cuenta siempre. */
    private val typed = whole.split(SPLIT).filter { it.isNotEmpty() }.let { l -> l.filterIndexed { i, w -> i == l.lastIndex || w !in OPTIONAL } }.distinct()
    /** Las largas van delante, que son las que antes descartan un nombre. */
    private val parts = typed.sortedByDescending { it.length }

    /** Cuánto se parece [k], que va como [Game.key]: 0, empieza igual, con o sin artículo; 1, empieza por la primera palabra y lleva las demás; 2, lo lleva seguido; 3, lleva las palabras; 4, las lleva por el medio de otras; -1, no es. */
    fun rank(k: String): Int {
        if (whole.isEmpty()) return -1
        if (k.startsWith(whole) || k.startsWith(short) || unarticled(k).startsWith(short)) return 0
        var worst = if (parts.isEmpty()) -1 else 3
        for (w in parts) { val f = find(k, w); if (f < 0) { worst = -1; break }; if (f > worst) worst = f }
        if (worst == 3 && after(k, 0, typed[0]) >= 0) return 1
        var i = k.indexOf(whole); val inside = i >= 0
        while (i >= 0) { if (starts(k, i)) return 2; i = k.indexOf(whole, i + 1) }
        return if (worst < 0 && inside) 4 else worst
    }
    private fun find(k: String, w: String): Int {
        var best = -1; val inner = w.length > 2 && !w[0].isDigit()
        for (i in k.indices) if (k[i] == w[0]) { val s = starts(k, i); if ((s || inner && best < 0) && after(k, i, w) >= 0) { if (s) return 3; best = 4 } }
        TWINS[w]?.let { t -> for (i in k.indices) if (k[i] == t[0] && starts(k, i)) { val e = after(k, i, t); if (e == k.length || e > 0 && !k[e].isLetterOrDigit()) return 3 } }
        return best
    }
    /** Dónde acaba [w] si está en [i]; -1 si no está. Una palabra larga puede ir partida: «Megaman» en «Mega Man» o en «Mega-Man». */
    private fun after(k: String, i: Int, w: String): Int {
        var j = i
        for (c in w) { if (w.length > 3) while (j < k.length && !k[j].isLetterOrDigit()) j++; if (j >= k.length || k[j] != c) return -1; j++ }
        return j
    }
    /** Ahí empieza una palabra, o un número pegado a ella: «FIFA98». */
    private fun starts(k: String, i: Int) = i == 0 || !k[i - 1].isLetterOrDigit() || k[i].isDigit() != k[i - 1].isDigit()
}

/** Los nombres de todas las carátulas que hay para una consola, preparados para encontrar la de un juego. */
class Catalog(val names: List<String>) {
    private val exact = names.toHashSet()
    /** Ordenar los nombres por palabras cuesta segundos en una consola portátil, y si el archivo se llama igual que la carátula no hace falta. */
    private val index by lazy { Index(names) }
    private val byKey get() = index.byKey
    private val bySet get() = index.bySet
    private val byPart get() = index.byPart
    private val wordsOf get() = index.wordsOf
    private val withWord get() = index.withWord
    private class Shape(val key: String, val pairs: IntArray, val numbers: String)
    private val shapes by lazy { byKey.keys.filter { it.length >= 6 }.map { Shape(it, pairs(it), numbers(it)) } }

    private class Index(names: List<String>) {
        val byKey = LinkedHashMap<String, MutableList<String>>()
        val bySet = HashMap<String, MutableList<String>>()
        val byPart = HashMap<String, MutableList<String>>()
        val wordsOf = HashMap<String, Set<String>>()
        val withWord = HashMap<String, MutableList<String>>()

        init {
            fun put(m: MutableMap<String, MutableList<String>>, k: String, n: String) { if (k.isNotEmpty()) m.getOrPut(k) { ArrayList(2) } += n }
            for (n in names) {
                val b = bare(n); val w = words(b); val k = w.joinToString("")
                put(byKey, k, n); put(bySet, w.distinct().sorted().joinToString(" "), n)
                if (OTHER_OR_AND.containsMatchIn(b)) b.split(OTHER_OR_AND).forEach { put(byPart, key(it), n) }
                if (k !in wordsOf) { wordsOf[k] = w.toSet(); w.toSet().forEach { withWord.getOrPut(it) { ArrayList(2) } += k } }
            }
        }
    }
    /** Lo deja todo preparado para buscar nombres parecidos. */
    fun prepare() { index }

    /** Las palabras raras pesan más: «Spinball» distingue un juego mejor que «Sonic». */
    private fun weight(w: String) = ln(1 + wordsOf.size / (withWord[w]?.size?.toDouble() ?: .5))

    /** De varias ediciones, la de la misma región que el juego; si no, la española, la europea… */
    private fun best(l: List<String>, mine: Set<String>) = l.minBy { n ->
        val r = regions(n); (if (r.any { it in mine }) 0 else 100) + (r.minOfOrNull { REGIONS.indexOf(it) } ?: 20) + (if (ODD.containsMatchIn(n)) 50 else 0) + n.length / 1000.0
    }

    /** El mismo nombre, aunque cambien la región, los signos o el orden de las palabras. */
    fun same(n: String): String? {
        n.replace(BANNED, "_").let { if (it in exact) return it }
        val b = bare(n); val parts = b.split(OTHER).takeIf { it.size > 1 }.orEmpty()
        val l = (listOf(b) + parts).firstNotNullOfOrNull { byKey[key(it)] } ?: bySet[words(b).distinct().sorted().joinToString(" ")] ?: (listOf(b) + parts).firstNotNullOfOrNull { byPart[key(it)] }
        return l?.let { best(it, regions(n)) }
    }

    /** Un nombre casi igual: con un subtítulo de más o de menos, o con alguna errata. Nunca cambia de número. */
    fun near(n: String): String? {
        val b = bare(n); val mine = regions(n); val w = words(b); val k = w.joinToString(""); if (k.length < 4) return null
        fun pick(q: String) = best(byKey.getValue(q), mine)
        val cut = b.split(SUBTITLE)
        for (i in cut.size - 1 downTo 1) { val q = key(cut.take(i).joinToString(" - ")); if ((i > 1 || q.any { it.isDigit() }) && q in byKey) return pick(q) }
        if (k.length >= 6) byKey.keys.filter { it.length > k.length && it.startsWith(k) && key(bare(byKey.getValue(it)[0]).split(SUBTITLE)[0]) == k }.singleOrNull()?.let { return pick(it) }
        val nums = numbers(k)
        score(w.toSet()).filter { numbers(it.key) == nums }.maxByOrNull { it.value }?.let { if (it.value >= .8) return pick(it.key) }
        if (k.length < 6) return null
        return closest(k).firstOrNull { it.first.numbers == nums }?.takeIf { it.second >= .87 }?.let { pick(it.first.key) }
    }

    /** Parecido de 0 a 1 según las palabras que comparten. */
    private fun score(w: Set<String>): Map<String, Double> {
        val sum = HashMap<String, Double>(); val total = w.sumOf(::weight)
        for (x in w) withWord[x]?.forEach { sum[it] = (sum[it] ?: .0) + weight(x) }
        return sum.mapValues { (q, v) -> 2 * v / (total + wordsOf.getValue(q).sumOf(::weight)) }
    }

    private fun closest(k: String): List<Pair<Shape, Double>> {
        val g = pairs(k)
        return shapes.filter { kotlin.math.abs(it.key.length - k.length) <= 4 }.map { s ->
            var i = 0; var j = 0; var same = 0
            while (i < g.size && j < s.pairs.size) if (g[i] == s.pairs[j]) { same++; i++; j++ } else if (g[i] < s.pairs[j]) i++ else j++
            s to 2.0 * same / (g.size + s.pairs.size)
        }.sortedByDescending { it.second }
    }

    /** Una por título y región: las demás suelen ser la misma imagen repetida. */
    private fun Sequence<String>.once() = distinctBy { key(bare(it)) to regions(it) }

    /** Las que más se parecen, para que elija el usuario. */
    fun similar(n: String, max: Int): List<String> {
        val w = words(bare(n)); val k = w.joinToString(""); val mine = regions(n)
        val points = HashMap(score(w.toSet())); closest(k).take(max).forEach { (s, v) -> if (v > .5) points.merge(s.key, v, ::maxOf) }
        byKey.keys.forEach { if (k.length > 3 && it.startsWith(k)) points.merge(it, .75, ::maxOf) }
        if (k in byKey) points[k] = 2.0
        return points.entries.filter { it.value > .3 }.sortedByDescending { it.value }.take(max).flatMap { e -> byKey.getValue(e.key).let { l -> val b = best(l, mine); listOf(b) + (l - b).sortedBy { if (ODD.containsMatchIn(it)) 1 else 0 } } }.asSequence().once().take(max).toList()
    }

    /** Las que contienen todo lo escrito. */
    fun containing(q: String, max: Int): List<String> { val s = Sought(q); return names.asSequence().map { it to s.rank(plain(bare(it))) }.filter { it.second >= 0 }.sortedWith(compareBy({ it.second }, { it.first.length })).map { it.first }.once().take(max).toList() }
}
