package app.cartucho

/**
 * Todos los juegos ya repartidos por consolas. Con 41.000 juegos, recorrerlos en cada pulsación se nota, así que se prepara
 * entero fuera del hilo que dibuja y se cambia de golpe por el siguiente: nunca se modifica.
 * [here] son los que están en la consola y [all], esos y los que solo están en la nube. Las dos van por orden ([Library.ORDER]).
 */
class Index(val here: List<Game> = emptyList(), val all: List<Game> = here) {
    private val byUri = HashMap<String, Game>(all.size * 4 / 3 + 1)
    /** De cada consola: todos, los instalados y los de la nube, como en el ajuste «Mostrar juegos». */
    private class Lists { val all = ArrayList<Game>(); val here = ArrayList<Game>(); val cloud = ArrayList<Game>() }
    private val lists = HashMap<String, Lists>()
    /** Hay juegos en la nube sin descargar. */
    val cloudy: Boolean

    init {
        for (g in all) { byUri[g.uri] = g; val l = lists.getOrPut(g.console) { Lists() }; l.all += g; (if (g.remote) l.cloud else l.here) += g }
        cloudy = lists.values.any { it.cloud.isNotEmpty() }
    }

    operator fun get(uri: String): Game? = byUri[uri]
    fun of(console: String, show: Int): List<Game> = lists[console]?.let { if (show == 0) it.all else if (show == 1) it.here else it.cloud }.orEmpty()

    /** Los que tienen [q] en el nombre: primero los que empiezan así. [q] va en mayúsculas y sin acentos, como [Game.key]. */
    fun search(q: String, max: Int, ok: (Game) -> Boolean = { true }): List<Game> {
        val out = ArrayList<Game>(max); if (q.isEmpty()) return out
        // Por orden, los que empiezan igual están juntos.
        var i = all.binarySearch { if (it.key < q) -1 else 1 }.let { -it - 1 }
        while (i < all.size && out.size < max && all[i].key.startsWith(q)) { if (ok(all[i])) out += all[i]; i++ }
        for (g in all) { if (out.size >= max) break; if (q in g.key && !g.key.startsWith(q) && ok(g)) out += g }
        return out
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
