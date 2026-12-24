package app.cartucho

/**
 * Un juego apuntado en algún sitio (favorito, jugado, en una lista…), dicho de manera que se pueda encontrar aunque cambie de carpeta o de consola:
 * de qué consola es, por qué carpetas se llega a él y con qué nombre se conoce, que en uno de la nube puede ser otro que el de su archivo.
 */
internal data class Ref(val console: String, val path: String, val name: String = path.substringAfterLast('/')) {
    val file get() = path.substringAfterLast('/')
    /** Con qué se apunta mientras no esté: no es la dirección de nada, así que no sale en ninguna lista. */
    val uri get() = GONE + listOf(console, name, path).joinToString("|") { s -> s.map { if (it == '|' || it < ' ') '_' else it }.joinToString("") }

    companion object {
        private const val GONE = "falta:"
        fun of(g: Game) = Ref(g.console, if (g.remote) g.file else pathOf(g.uri) ?: g.file, g.name)

        /** De quién era una dirección en la que ya no hay nada; null si no se puede saber. Los de la nube tienen su propia manera de seguirlos: [Telegram.renewed]. */
        fun of(uri: String): Ref? {
            if (uri.startsWith(GONE)) return uri.substring(GONE.length).split('|').takeIf { it.size == 3 }?.let { Ref(it[0], it[2], it[1]) }
            val p = pathOf(uri) ?: return null; val parts = p.split('/')
            // Lo mismo que hace [Library.scan]: manda la carpeta reconocible más cercana.
            return Classifier.file(parts.last(), parts.dropLast(1).asReversed().firstNotNullOfOrNull(Classifier::folder))?.let { Ref(it.id, p) }
        }

        /** «Juegos/gba/juego.gba», de una dirección de la carpeta de juegos. */
        private fun pathOf(uri: String) = if (!uri.startsWith("content:")) null else runCatching { java.net.URLDecoder.decode(uri.replace("+", "%2B"), "UTF-8").substringAfterLast(':') }.getOrNull()?.takeIf { it.isNotEmpty() }
    }
}

private fun stem(s: String) = s.substringBeforeLast('.').lowercase()

/**
 * Dónde está ahora cada uno de los juegos de [lost], que ya no están donde estaban: los que se encuentran, con su nombre de siempre, entre los de [now].
 * [came] son los que acaban de aparecer: si hay varios con ese nombre, es uno de esos, porque los demás ya estaban antes de que este desapareciera.
 * De los que queden, el que está en una carpeta más parecida.
 */
internal fun follow(lost: Map<String, Ref>, now: List<Game>, came: Set<String> = emptySet()): Map<String, Game> {
    if (lost.isEmpty() || now.isEmpty()) return emptyMap()
    val consoles = lost.values.map { it.console }.toSet(); val want = lost.values.flatMap { listOf(stem(it.file), stem(it.name)) }.toSet()
    val by = HashMap<String, ArrayList<Game>>()
    for (g in now) {
        if (g.console !in consoles) continue
        val a = stem(g.file); if (a in want) by.getOrPut(a) { ArrayList(1) } += g
        if (g.name != g.file) stem(g.name).let { if (it != a && it in want) by.getOrPut(it) { ArrayList(1) } += g }
    }
    if (by.isEmpty()) return emptyMap()
    val out = HashMap<String, Game>()
    for ((uri, r) in lost) {
        val l = (by[stem(r.file)].orEmpty() + by[stem(r.name)].orEmpty()).distinct().filter { it.console == r.console }; if (l.isEmpty()) continue
        val from = r.path.lowercase().split('/')
        // Cuántas carpetas seguidas coinciden, empezando por la del propio juego.
        fun near(g: Game) = Ref.of(g).path.lowercase().split('/').let { p -> var n = 0; while (n + 1 < p.size && n + 1 < from.size && p[p.size - 2 - n] == from[from.size - 2 - n]) n++; n }
        // Con los «disc.gdi» la carpeta dice más que haber aparecido ahora: puede ser otro juego recién copiado.
        val kin = if (ext(r.file) in SHEETS) l.filter { it.remote || near(it) > 0 }.ifEmpty { l } else l
        val best = kin.filter { it.uri in came }.ifEmpty { kin }.minWith(compareBy({ !it.file.equals(r.file, true) }, { -near(it) }, { it.uri }))
        // Hay muchos «disc.gdi», cada uno en su carpeta: de esos, el nombre no basta. Vale si la carpeta es la misma, o si ha desaparecido uno y ha aparecido otro.
        val vague = ext(r.file) in SHEETS && !best.remote && near(best) == 0
        if (!vague || best.uri in came && l.count { it.uri in came } == 1 && lost.values.count { stem(it.file) == stem(r.file) && it.console == r.console } == 1) out[uri] = best
    }
    return out
}
