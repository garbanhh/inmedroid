package app.cartucho

import java.io.InputStream

/** Un archivo del grupo de Telegram. [topic] es 0 cuando el grupo no está dividido en temas. */
class Post(val topic: Int, val id: Long, val size: Long, val name: String)
class Topic(val id: Int, val name: String)

/** Un archivo del tema de las BIOS y lo que se hizo con él: de qué consolas es y dónde se puso. [by]: la versión de la app que lo miró. */
class Kit(val id: Long, val size: Long, val name: String, val of: List<String>, val at: List<String>, val by: Int) {
    fun line() = listOf(id, size, by, of.joinToString(","), at.joinToString("|"), name).joinToString("\t")
    companion object {
        fun of(x: String): Kit? { val p = x.split('\t', limit = 6); if (p.size < 6) return null; return Kit(p[0].toLongOrNull() ?: return null, p[1].toLongOrNull() ?: return null, p[5], p[3].split(',').filter(String::isNotEmpty), p[4].split('|').filter(String::isNotEmpty), p[2].toIntOrNull() ?: 0) }
    }
}
private val BIOS_TOPIC = Regex("\\bbios\\b", RegexOption.IGNORE_CASE)
/** Un tema que se llama «BIOS», y no el de una consola que lleve esa palabra. */
internal fun biosTopic(name: String) = BIOS_TOPIC.containsMatchIn(name) && Classifier.topic(name) == null
class Group(val id: Long, val name: String, val forum: Boolean)
/** Un juego que está en el grupo. Si iba partido en trozos, [posts] los lleva por orden. */
class Remote(val game: Game, val size: Long, val posts: List<Post>)

private const val CLOUD = "tg:"
/** La dirección de un juego de la nube. Lleva el grupo, porque los mensajes de dos grupos pueden tener el mismo número; sin él, la que se usaba hasta la 0.20. */
internal fun cloudUri(group: Long, topic: Int, id: Long) = if (group == 0L) "$CLOUD$topic/$id" else "$CLOUD${group.toString(36)}/$topic/$id"
/** La dirección de antes de la 0.21, puesta como las de ahora para el grupo [group]; null si ya lo está o no es de la nube. */
internal fun modern(uri: String, group: Long) = if (group == 0L || !uri.startsWith(CLOUD) || uri.count { it == '/' } != 1) null else CLOUD + group.toString(36) + "/" + uri.substring(CLOUD.length)
/** Está en Telegram, pero no en la consola. */
val Game.remote get() = uri.startsWith(CLOUD)

private val PIECE = Regex("""(.+)\.(\d{3})""")
/** Una parte de un .rar: «Juego.part1.rar». Al contrario que los trozos, no se pegan: se abren todas a la vez. */
private val VOLUME = Regex("""(.+)[._]part(\d{1,3})""", RegexOption.IGNORE_CASE)
/** El nombre sin el número de su parte, y qué parte es. Puede llevar detrás la marca de una página: «Juego (EU)_zip.part2 - Pagina.es.rar». */
internal fun volumeOf(name: String): Pair<String, Int>? {
    if (!name.endsWith(".rar", true) || !name.contains("part", true)) return null
    // La marca puede ir delante del número o detrás, y al quitarla del final se llevaría también el número.
    val b = name.dropLast(4); val m = VOLUME.matchEntire(b) ?: VOLUME.matchEntire(Marks.strip(b)) ?: return null
    return Marks.strip(m.groupValues[1]).let { if (it.endsWith("_zip", true) || it.endsWith(".zip", true)) it.dropLast(4) else it } + ".rar" to m.groupValues[2].toInt()
}
internal fun volume(name: String) = volumeOf(name) != null
/** Casi ningún nombre es de un trozo: se descarta mirando solo el final. */
private fun piece(n: String) = n.length > 4 && n[n.length - 4] == '.' && (n.length - 3 until n.length).all { n[it] in '0'..'9' }
private val ARCHIVES = setOf("zip", "7z", "rar")
internal fun ext(name: String) = name.substringAfterLast('.', "").lowercase()

/** Viene comprimido y el emulador de su consola no lo abre así: hay que sacar lo de dentro. */
internal fun packed(c: Console, name: String) = ext(name) in ARCHIVES && ext(name) !in c.shared

/** Los de Arcade no se sacan: su emulador necesita el .zip tal cual. */
private fun consoleOf(name: String, inside: Console?): Console? = Classifier.file(name, inside) ?: inside?.takeIf { packed(it, name) && it.id !in WHOLE }

/** Archivos de los temas con consola que no se pueden abrir, contados por clase. */
internal fun strangers(posts: Collection<Post>, topics: Map<Int, Console>, good: Collection<Remote>): String {
    val used = good.flatMapTo(HashSet()) { r -> r.posts.map { it.id } }
    return posts.filter { it.topic in topics && it.id !in used && ext(it.name) in STRANGE }.groupingBy { ext(it.name) }.eachCount().entries.joinToString { "${it.value} en .${it.key}" }
}
private val STRANGE = setOf("rar", "ecm", "nkit", "pkg", "xiso", "cia")

/**
 * Un juego de Nintendo 3DS que conserva la protección de fábrica: el emulador solo abre los que no la llevan.
 * [head] es el principio del archivo, donde lo dice.
 */
internal fun sealed(head: ByteArray): Boolean {
    fun word(i: Int) = (0..3).sumOf { (head[i + it].toLong() and 255) shl (8 * it) }
    fun mark(i: Int, s: String) = i >= 0 && i + 4 <= head.size && String(head, i, 4, Charsets.ISO_8859_1) == s
    // Un cartucho lleva varias partes, y la primera es el juego. Un .cxi es solo esa parte.
    val at = if (!mark(0x100, "NCSD")) 0 else if (head.size < 0x124) return false else (word(0x120) * 0x200).takeIf { it < head.size }?.toInt() ?: return false
    return mark(at + 0x100, "NCCH") && at + 0x18F < head.size && head[at + 0x18F].toInt() and 4 == 0
}
internal const val HEAD = 0x8000
internal fun java.io.InputStream.head(): ByteArray { val b = ByteArray(HEAD); var n = 0; while (n < HEAD) { val k = read(b, n, HEAD - n); if (k < 0) break; n += k }; return b.copyOf(n) }

/**
 * Los juegos que hay entre los archivos del grupo. [topics] dice de qué consola es cada tema; los demás temas no se miran.
 * Si un juego está repetido vale el último que se subió, salvo en Arcade: el emulador prefiere los de FinalBurn Neo a los de MAME.
 */
internal fun remotes(posts: Collection<Post>, topics: Map<Int, Console>, mame: Set<Int> = emptySet(), group: Long = 0): List<Remote> {
    // De un disco en varios archivos solo sale su índice; lo que ocupa es lo de todos los que empiezan igual.
    val tracks by lazy { posts.filter { ext(it.name) in TRACKS }.groupBy { it.topic }.mapValues { (_, l) -> l.sortedBy { it.id }.associateByTo(java.util.TreeMap()) { it.name } } }
    fun whole(name: String, topic: Int, n: Long) = if (ext(name) != "cue" && ext(name) != "gdi") n else name.substringBeforeLast('.').let { s -> n + tracks[topic]?.subMap(s, s + '\uffff')?.values.orEmpty().sumOf { it.size } }
    val out = LinkedHashMap<String, Remote>(); val split = LinkedHashMap<Triple<Int, String, Boolean>, MutableList<Pair<Int, Post>>>()
    fun add(name: String, topic: Int, l: List<Post>) {
        val c = consoleOf(name, topics[topic]) ?: return
        out.getOrPut(c.id + "/" + name.lowercase()) { Remote(Game(c.id, Classifier.title(name, c.id), cloudUri(group, topic, l[0].id), name), whole(name, topic, l.sumOf { it.size }), l) }
    }
    for (p in posts.sortedWith(compareBy<Post> { it.topic in mame }.thenByDescending { it.id })) {
        if (p.topic != 0 && p.topic !in topics) continue
        val v = volumeOf(p.name); val m = if (v == null && piece(p.name)) PIECE.matchEntire(p.name) else null
        if (v != null) split.getOrPut(Triple(p.topic, v.first, true)) { ArrayList() } += v.second to p
        else if (m == null) add(p.name, p.topic, listOf(p)) else split.getOrPut(Triple(p.topic, m.groupValues[1], false)) { ArrayList() } += m.groupValues[2].toInt() to p
    }
    for ((k, l) in split) {
        val s = l.distinctBy { it.first }.sortedBy { it.first }
        // Si falta un trozo por el medio no se puede montar.
        if (s.last().first - s[0].first == s.size - 1 && s[0].first <= 1) add(k.second, k.first, s.map { it.second })
    }
    return out.values.toList()
}

/** Un juego del grupo en una línea, para no tener que volver a sacarlo de la lista de archivos. */
internal fun line(r: Remote) = buildString {
    val g = r.game; append(g.console).append('\t').append(g.title).append('\t').append(g.key).append('\t').append(g.file).append('\t').append(r.size).append('\t').append(r.posts[0].topic).append('\t').append(g.bond.toString(36)).append('\t').append(g.rank)
    for (p in r.posts) append('\t').append(p.id).append('\t').append(p.size).append('\t').append(if (p.name == g.file) "" else p.name)
}
internal fun unline(s: String, group: Long = 0): Remote {
    val f = s.split('\t'); val topic = f[5].toInt(); val file = f[3]
    val posts = if (f.size == 11) listOf(Post(topic, f[8].toLong(), f[9].toLong(), f[10].ifEmpty { file })) else List((f.size - 8) / 3) { Post(topic, f[8 + it * 3].toLong(), f[9 + it * 3].toLong(), f[10 + it * 3].ifEmpty { file }) }
    return Remote(Game(f[0], f[1], cloudUri(group, topic, posts[0].id), file, f[2]).also { it.bond = f[6].toLong(36); it.rank = f[7].toInt() }, f[4].toLong(), posts)
}

private fun stem(g: Game) = g.console + "/" + g.name.substringBeforeLast('.').lowercase()

/** Junta los juegos de la consola con los del grupo que aún no están en ella. [got]: los ya descargados y dónde quedó cada uno. */
internal fun blend(local: List<Game>, cloud: Collection<Remote>, got: Map<String, String>): List<Game> {
    if (cloud.isEmpty()) return local
    val names = local.mapTo(HashSet(local.size * 2), ::stem); val uris = local.mapTo(HashSet(local.size * 2)) { it.uri }
    // Dos archivos que se llaman igual tienen también el mismo título: solo hay que comparar los nombres de esos pocos.
    val keys = local.mapTo(HashSet(local.size * 2)) { it.key }
    val all = ArrayList<Game>(local.size + cloud.size); all += local
    for (r in cloud) { val g = r.game; if ((g.key !in keys || stem(g) !in names) && got[g.uri]?.let(uris::contains) != true) all += g }
    // Las dos partes suelen venir ya ordenadas, y entonces ordenar es solo intercalarlas.
    all.sortWith(Library.ORDER); return all
}

/** Lo que hay que sacar de un archivo comprimido: el juego y las pistas de su disco. */
/**
 * Un .zip que va dentro de otro archivo comprimido, sin guardarlo antes. Con [peek] se para en cuanto da con el juego:
 * para ver lo siguiente habría que leer el juego entero.
 */
internal suspend fun nested(c: Console, i: InputStream, peek: Boolean, use: suspend (String, () -> InputStream) -> Unit) {
    // Quien lee uno de los archivos lo cierra al acabar, y eso no puede cerrar el .zip entero.
    val z = java.util.zip.ZipInputStream(i)
    while (true) { val e = z.nextEntry ?: return; if (e.isDirectory) continue; use(e.name) { object : java.io.FilterInputStream(z) { override fun close() {} } }; if (peek && Classifier.file(baseName(e.name), c) == c) return }
}

/** Recorre lo que hay dentro de un archivo comprimido; si va en varias partes, son todas las de [l]. [kind]: zip, 7z o rar. */
internal suspend fun unpacked(l: List<java.io.File>, kind: String, use: suspend (String, () -> InputStream) -> Unit) = when (kind) {
    "rar" -> Rar.each(l, use)
    // El de Android da por rotos los que llevan al final la ficha para archivos grandes sin necesitarla. Así vienen casi todos los de más de 1,8 GB.
    "zip" -> org.apache.commons.compress.archivers.zip.ZipFile.builder().setFile(l[0]).setIgnoreLocalFileHeader(true).get().use { z -> for (e in z.entries) if (!e.isDirectory) use(e.name) { z.getInputStream(e) } }
    else -> org.apache.commons.compress.archivers.sevenz.SevenZFile.builder().setFile(l[0]).get().use { z -> while (true) { val e = z.nextEntry ?: break; if (!e.isDirectory) use(e.name) { object : InputStream() { override fun read() = z.read(); override fun read(b: ByteArray, i: Int, n: Int) = z.read(b, i, n) } } } }
}

internal fun wanted(c: Console, name: String) = baseName(name).let { n -> !n.startsWith(".") && (Classifier.file(n, c) == c || c.id != "ps2" && ext(n) in TRACKS) }
private val TRACKS = setOf("bin", "img", "raw", "wav", "ogg", "iso", "sub", "ccd", "sbi", "mds", "mdf")

/** Cuántas personas puede tener como mucho un grupo que no es suyo para que salga: cabe el de los amigos, no los grandes. */
internal const val FRIENDS = 100

/**
 * Si un grupo puede salir en la lista. true: es suyo, porque lo creó o lo administra. false: solo está en él,
 * es privado y no es un canal; falta ver que no pase de [FRIENDS] personas. null: no sale.
 */
internal fun standing(status: String, member: Boolean, public: Boolean, channel: Boolean): Boolean? = when {
    status == "chatMemberStatusCreator" || status == "chatMemberStatusAdministrator" -> true
    (status == "chatMemberStatusMember" || status == "chatMemberStatusRestricted" && member) && !public && !channel -> false
    else -> null
}

/** La clave de Telegram, escrita de cualquier manera: un número (api_id) y 32 letras y cifras (api_hash). */
internal fun readKey(t: String): Pair<Int, String>? {
    val hash = Regex("(?<![0-9a-zA-Z])[0-9a-fA-F]{32}(?![0-9a-zA-Z])").find(t)?.value ?: return null
    val rest = t.replace(hash, " ")
    val id = Regex("""api_?\s?id\D{0,20}(\d{4,10})""", RegexOption.IGNORE_CASE).find(rest)?.groupValues?.get(1) ?: Regex("""(?<![\d.])\d{4,10}(?![\d.])""").find(rest)?.value
    return id?.toIntOrNull()?.let { it to hash.lowercase() }
}
