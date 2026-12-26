package app.cartucho

/**
 * Todos los juegos ya repartidos por consolas. Con 56.000 archivos, recorrerlos en cada pulsación se nota, así que se prepara
 * entero fuera del hilo que dibuja y se cambia de golpe por el siguiente: nunca se modifica.
 * [here] son los archivos que están en la consola y [all], esos y los que solo están en la nube. Las dos van por orden ([Library.ORDER]).
 *
 * Un juego puede tener muchos archivos, uno por versión. En las listas sale una vez, con el que mejor lo representa: ver [head].
 * [origins] dice, de cada juego descargado, qué archivo de la nube era. [picks] son los que el usuario ha preferido entre los suyos.
 */
class Index(val here: List<Game> = emptyList(), val all: List<Game> = here, private val origins: Map<String, Game> = emptyMap(), picks: Set<String> = emptySet()) {
    private val byUri = HashMap<String, Game>(all.size * 4 / 3 + 1)
    /** De cada consola: todos, los instalados y los de la nube, como en el ajuste «Mostrar juegos». */
    private inner class Lists {
        val all = ArrayList<Game>(); val here = ArrayList<Game>(); val cloud = ArrayList<Game>()
        fun of(show: Int): List<Game> = if (show == 0) all else if (show == 1) here else cloud
        /** Lo mismo, pero solo los que están en español. Se separan la primera vez que se piden. */
        private val spoken = arrayOfNulls<List<Game>>(3)
        fun spanish(show: Int) = spoken[show] ?: of(show).filter(::spanish).also { spoken[show] = it }
    }
    private val lists = HashMap<String, Lists>()
    /** Los juegos con más de un archivo, por su número ([Game.bond]) de menor a mayor, y los archivos de cada uno: el primero lo representa. */
    private val shared: LongArray
    private val families: Array<Array<Game>>
    /** Los juegos que hay en la consola, sin contar aparte sus versiones. */
    val own: List<Game>
    /** Hay juegos en la nube sin descargar. */
    val cloudy: Boolean

    init {
        val bonds = LongArray(all.size) { bondOf(all[it]) }.also { it.sort() }
        var n = 0; val twice = LongArray(bonds.size / 2)
        for (i in 1 until bonds.size) if (bonds[i] == bonds[i - 1] && (n == 0 || twice[n - 1] != bonds[i])) twice[n++] = bonds[i]
        shared = twice.copyOf(n)
        val sets = arrayOfNulls<ArrayList<Game>>(n)
        for (g in all) { byUri[g.uri] = g; val i = shared.binarySearch(bondOf(g)); if (i >= 0) (sets[i] ?: ArrayList<Game>(4).also { sets[i] = it }) += g }
        // Primero los que ya están en la consola; de ellos, el que el usuario prefiere, y si no, el que más interesa.
        val order = compareBy<Game>({ it.remote }, { it.uri !in picks }, { (origins[it.uri] ?: it).rank }).then(Library.ORDER)
        families = Array(n) { i -> sets[i]!!.let { l -> val h = l.minWith(order); Array(l.size) { k -> if (k == 0) h else l[k] }.also { a -> var k = 1; for (g in l) if (g !== h) a[k++] = g } } }
        val mine = ArrayList<Game>()
        for (g in all) {
            if (head(g) !== g) continue
            val l = lists.getOrPut(g.console) { Lists() }; l.all += g; (if (g.remote) l.cloud else l.here) += g; if (!g.remote) mine += g
        }
        own = mine; cloudy = lists.values.any { it.cloud.isNotEmpty() }
    }

    /** El de uno descargado es el que tenía en la nube: al sacarlo de su .zip puede haber cambiado de nombre. */
    private fun bondOf(g: Game) = (if (g.remote) g else origins[g.uri] ?: g).bond
    private fun family(g: Game): Array<Game>? = shared.binarySearch(bondOf(g)).let { if (it < 0) null else families[it] }

    operator fun get(uri: String): Game? = byUri[uri]
    /** El que sale en las listas por [g] y por las demás versiones de su juego. */
    fun head(g: Game): Game = family(g)?.get(0) ?: g
    fun head(uri: String): Game? = byUri[uri]?.let(::head)
    /** Todos los archivos del juego de [g], también él. */
    fun files(g: Game): List<Game> = family(g)?.asList() ?: listOf(g)
    /** Qué número de disco es; 0 si va en uno solo. */
    fun disc(g: Game) = Edition.of(origins[g.uri] ?: g).disc
    /** Cómo se llama ese disco, o la cara o la parte, en un juego que va en varios: «Disco 2», «Cara B». */
    fun piece(g: Game) = Edition.of(origins[g.uri] ?: g).piece
    fun versions(g: Game): List<Version> = versionsOf(files(g)) { origins[it.uri] ?: it }
    /** Alguna versión del juego de [g] dice en su nombre que está en español. */
    fun spanish(g: Game): Boolean = family(g)?.any { (origins[it.uri] ?: it).rank < IN_SPANISH } ?: ((origins[g.uri] ?: g).rank < IN_SPANISH)
    fun of(console: String, show: Int, spanish: Boolean = false): List<Game> = lists[console]?.let { if (spanish) it.spanish(show) else it.of(show) }.orEmpty()

    /**
     * Los que se llaman como [q]: primero los que empiezan así, y luego los que más se parecen, según [Sought.rank]. [q] va en mayúsculas y sin acentos, como [Game.key].
     * Si dice una consola, «Mario NES», van delante los de esa consola, menos si hay un juego que empieza justo así, como «Mario Kart DS».
     * Los que no son de [first] no se esconden: van detrás. Quien busca un juego por su nombre quiere encontrarlo.
     */
    fun search(q: String, max: Int, first: (Game) -> Boolean = { true }): List<Game> {
        if (q.isEmpty()) return emptyList()
        // Se mira el nombre de todas las versiones, que a veces cambia un poco, pero cada juego sale una vez.
        val out = LinkedHashSet<Game>(); val rest = ArrayList<Game>(); val c = consoleIn(q); like(q, null) { r, g -> if (c == null || r == 0) out += head(g) else rest += g }
        if (c != null) { like(c.second, c.first) { _, g -> out += head(g) }; rest.forEach { out += head(it) } }
        val (a, b) = out.partition(first); return (a + b).take(max)
    }
    private inline fun like(q: String, console: String?, add: (Int, Game) -> Unit) {
        val s = Sought(q); val near = Array(5) { ArrayList<Game>() }
        for (g in all) if (console == null || g.console == console) { val r = s.rank(g.key); if (r >= 0) near[r] += g }
        // Por orden alfabético, sin contar el artículo. Los que solo están en alemán, italiano o japonés, al final.
        near[0] = near[0].map { g -> Triple(head(g).let { it.remote && foreign(it.rank) }, !s.exact(g.key), unarticled(g.key)) to g }.sortedWith(compareBy({ it.first.first }, { it.first.second }, { it.first.third })).mapTo(ArrayList()) { it.second }
        // Con las palabras sueltas, el nombre más corto es el que menos cosas de más lleva.
        near[1].sortBy { it.key.length }; near[3].sortBy { it.key.length }
        near.forEachIndexed { r, l -> l.forEach { add(r, it) } }
    }
}

/** En qué puesto está un juego de una lista ordenada con [Library.ORDER]; -1 si no está. Mira unos pocos en vez de todos. */
internal fun List<Game>.place(g: Game?): Int = if (g == null) -1 else binarySearch(g, Library.ORDER).coerceAtLeast(-1)

/** La misma lista vista de otra manera: cada elemento se calcula al pedirlo. */
internal fun <A, B> List<A>.view(f: (A) -> B): List<B> = object : AbstractList<B>() { override val size get() = this@view.size; override fun get(index: Int) = f(this@view[index]) }

internal fun gid(g: Game) = "g:" + g.uri

/** Las filas de una pantalla con muchos juegos, de [n] en [n]: las de los juegos se hacen al pedirlas, y se sabe en cuál está cada uno sin recorrerlas. */
internal class Rows(private val head: List<List<String>>, private val games: List<Game>, private val n: Int, private val tail: List<List<String>> = emptyList()) : AbstractList<List<String>>() {
    private val lines = (games.size + n - 1) / n
    override val size get() = head.size + lines + tail.size
    override fun get(index: Int): List<String> {
        val i = index - head.size
        return if (i < 0) head[index] else if (i >= lines) tail[i - lines] else games.subList(i * n, minOf(i * n + n, games.size)).map(::gid)
    }
    /** La fila donde está [id]; [g] es su juego, si lo es. */
    fun find(id: String, g: Game?): Int {
        if (g != null) games.place(g).let { if (it >= 0) return head.size + it / n }
        head.indexOfFirst { id in it }.let { if (it >= 0) return it }
        return tail.indexOfFirst { id in it }.let { if (it < 0) -1 else head.size + lines + it }
    }
}
