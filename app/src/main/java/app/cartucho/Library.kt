package app.cartucho

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract as DC
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** Lee la carpeta de juegos que ha elegido el usuario mediante el selector de Android. */
class Library(private val cr: ContentResolver, private val tree: Uri) {
    private fun children(id: String) = children(cr, tree, id)

    /** Lo que ocupan los juegos vistos en el último [scan], con todos sus discos y archivos. */
    var bytes = 0L; private set

    /** [known]: los juegos que ya se conocían, por su dirección, para no volver a prepararlos. */
    suspend fun scan(known: Map<String, Game> = emptyMap()): List<Game> = coroutineScope {
        bytes = 0; val halves = ArrayList<Half>(); val games = ArrayList<Game>(maxOf(known.size, 16)); val lists = ArrayList<Pair<String, Uri>>() // Cada .m3u: su identificador y su dirección.
        // Todas las direcciones empiezan igual; construirlas una a una con Android es mucho más lento.
        val start = DC.buildDocumentUriUsingTree(tree, "x").toString().dropLast(1)
        val root = DC.getTreeDocumentId(tree)
        // Si elige directamente la carpeta de una consola, también vale.
        var level = listOf(root to Classifier.folder(root.substringAfterLast('/').substringAfterLast(':')))
        for (depth in 0..5) {
            val next = ArrayList<Pair<String, Console?>>()
            // Varias carpetas a la vez: casi todo el tiempo se va en esperar a Android.
            val found = level.map { (id, _) -> async(READERS) { children(id) } }.awaitAll()
            level.forEachIndexed { i, (_, inside) -> for (d in found[i]) {
                if (d.dir) { if (depth < 5 && !d.name.startsWith(".") && !d.name.equals("BIOS", true) && d.name != BACKUPS) next += d.id to (Classifier.folder(d.name) ?: inside); continue }
                if (d.name.substringAfterLast('.').lowercase() !in EXTRAS) bytes += d.size
                if (d.name.endsWith(COMING)) halves += Half(d.id, DC.buildDocumentUriUsingTree(tree, d.id), d.name.removeSuffix(COMING), d.size)
                val c = Classifier.file(d.name, inside) ?: continue; val u = start + Uri.encode(d.id)
                games += known[u]?.takeIf { it.console == c.id && it.file == d.name } ?: Game(c.id, Classifier.title(d.name, c.id), u, d.name)
                if (d.name.endsWith(".m3u", true)) lists += d.id to Uri.parse(u)
            } }
            if (next.isEmpty()) break
            level = next
        }
        this@Library.halves = halves
        // Un juego de varios discos sale una sola vez: se esconden los discos que nombra su lista.
        val parts = lists.flatMap { (id, u) -> runCatching { sheetFiles("a.m3u", cr.openInputStream(u)!!.bufferedReader().use { it.readText() }) }.getOrDefault(emptyList()).flatMap { pathsOf(id, it) } }.toHashSet()
        (if (parts.isEmpty()) games else games.filter { Uri.decode(it.uri.removePrefix(start)).lowercase() !in parts }).sortedWith(ORDER)
    }

    /** Una descarga que parece a medias. Si la empezó la app o no, lo sabe [Drafts]. */
    class Half(val id: String, val uri: Uri, val name: String, val size: Long)
    var halves: List<Half> = emptyList(); private set

    /** Busca archivos a partir de la carpeta de un juego, siguiendo rutas como «../discos/juego.chd». */
    class Near(private val cr: ContentResolver, private val game: Uri) {
        private val seen = HashMap<String, List<Companion.Doc>>()
        /** Los archivos que se han encontrado y no tienen nada dentro. */
        val hollow = HashSet<Uri>()
        private fun list(id: String) = seen.getOrPut(id) { runCatching { children(cr, game, id) }.getOrDefault(emptyList()) }
        /** Carpetas desde la de juegos hasta la que contiene el juego. */
        val start: List<String> = runCatching { DC.findDocumentPath(cr, game)!!.path.dropLast(1) }.getOrNull()?.takeIf { it.isNotEmpty() } ?: listOf(DC.getDocumentId(game).substringBeforeLast('/'))

        fun find(from: List<String>, path: String): Pair<Uri, List<String>>? = walk(from, path) ?: walk(from, baseName(path))

        private fun walk(from: List<String>, path: String): Pair<Uri, List<String>>? {
            var at = from; val parts = path.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != "." }
            for (p in parts.dropLast(1)) at = if (p == "..") at.dropLast(1).ifEmpty { return null } else at + (list(at.last()).find { it.dir && it.name.equals(p, true) } ?: return null).id
            val f = list(at.last()).find { !it.dir && it.name.equals(parts.lastOrNull(), true) } ?: return null
            return DC.buildDocumentUriUsingTree(game, f.id).also { if (f.size == 0L) hollow += it } to at
        }
    }

    /** Crea la carpeta de la consola si no hay ya una con un nombre reconocible. Devuelve su nombre. */
    fun ensureFolder(c: Console): String { place(c); return children(DC.getTreeDocumentId(tree)).find { it.dir && Classifier.folder(it.name) == c }?.name ?: c.folder }

    /** La carpeta de una consola, que se crea si no la hay. */
    fun place(c: Console): Uri {
        val root = DC.getTreeDocumentId(tree)
        // Puede que se haya elegido directamente la carpeta de esa consola.
        if (Classifier.folder(root.substringAfterLast('/').substringAfterLast(':')) == c) return DC.buildDocumentUriUsingTree(tree, root)
        children(root).find { it.dir && Classifier.folder(it.name) == c }?.let { return DC.buildDocumentUriUsingTree(tree, it.id) }
        return DC.createDocument(cr, DC.buildDocumentUriUsingTree(tree, root), DC.Document.MIME_TYPE_DIR, c.folder) ?: error("No se pudo crear la carpeta")
    }

    /** Una carpeta de la app, junto a las de los juegos; null si no está y no se ha pedido crearla con [make]. */
    fun box(name: String, make: Boolean): Uri? {
        val root = DC.getTreeDocumentId(tree)
        children(root).find { it.dir && it.name == name }?.let { return DC.buildDocumentUriUsingTree(tree, it.id) }
        return if (make) DC.createDocument(cr, DC.buildDocumentUriUsingTree(tree, root), DC.Document.MIME_TYPE_DIR, name) else null
    }
    /** Los archivos de una carpeta, con su dirección. */
    fun docs(dir: Uri): List<Pair<Uri, Doc>> = children(DC.getDocumentId(dir)).filter { !it.dir }.map { DC.buildDocumentUriUsingTree(tree, it.id) to it }

    /** Los archivos que hay en una carpeta, por su nombre en minúsculas. */
    fun inside(dir: Uri): Map<String, Uri> = children(DC.getDocumentId(dir)).associate { it.name.lowercase() to DC.buildDocumentUriUsingTree(tree, it.id) }

    /** El texto de un archivo pequeño que está junto a las carpetas de los juegos. */
    fun note(name: String): String? = children(DC.getTreeDocumentId(tree)).find { d -> !d.dir && d.size < 100_000 && d.name.lowercase().let { it == name || it == "$name.txt" } }
        ?.let { d -> cr.openInputStream(DC.buildDocumentUriUsingTree(tree, d.id))?.use { it.readBytes().decodeToString() } }

    companion object {
        /** El orden no depende de cómo se recorran las carpetas. */
        internal val ORDER = Comparator<Game> { a, b -> a.key.compareTo(b.key).let { if (it != 0) it else a.uri.compareTo(b.uri) } }
        private val READERS = Dispatchers.IO.limitedParallelism(4)
        /** Lo que dejan otros programas junto a los juegos: imágenes, vídeos y fichas. */
        private val EXTRAS = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "mp4", "mkv", "avi", "webm", "mp3", "txt", "xml", "nfo", "pdf", "html", "db")

        class Doc(val id: String, val name: String, val dir: Boolean, val size: Long)

        private fun children(cr: ContentResolver, tree: Uri, id: String): List<Doc> {
            val out = ArrayList<Doc>()
            val cols = arrayOf(DC.Document.COLUMN_DOCUMENT_ID, DC.Document.COLUMN_DISPLAY_NAME, DC.Document.COLUMN_MIME_TYPE, DC.Document.COLUMN_SIZE)
            cr.query(DC.buildChildDocumentsUriUsingTree(tree, id), cols, null, null, null)?.use { c ->
                while (c.moveToNext()) out += Doc(c.getString(0), c.getString(1) ?: continue, c.getString(2) == DC.Document.MIME_TYPE_DIR, c.getLong(3))
            }
            return out
        }

        /** Una carpeta sin nada dentro. Si no se puede mirar, se da por ocupada. */
        fun empty(cr: ContentResolver, dir: Uri) = runCatching { children(cr, dir, DC.getDocumentId(dir)).isEmpty() }.getOrDefault(false)

        /** Archivos que están en la misma carpeta que un juego. */
        fun siblings(cr: ContentResolver, game: Uri): Map<String, Uri> {
            val id = DC.getDocumentId(game)
            val parent = runCatching { DC.findDocumentPath(cr, game)!!.path.let { it[it.size - 2] } }.getOrElse { id.substringBeforeLast('/') }
            return children(cr, game, parent).filter { !it.dir }.associate { it.name to DC.buildDocumentUriUsingTree(game, it.id) }
        }

        /** Archivos que nombra un índice de disco. */
        fun parts(cr: ContentResolver, game: Uri): List<Uri> {
            val n = DC.getDocumentId(game).substringAfterLast('/'); if (n.substringAfterLast('.').lowercase() !in SHEETS) return emptyList()
            val near = Near(cr, game); return sheetFiles(n, cr.openInputStream(game)!!.bufferedReader().use { it.readText() }).mapNotNull { near.find(near.start, it)?.first }
        }

        /** Los discos que nombra una lista .m3u, con su nombre; ninguno si el juego no es una lista. */
        fun listed(cr: ContentResolver, game: Uri): List<Pair<String, Uri>> {
            val n = DC.getDocumentId(game).substringAfterLast('/'); if (!n.endsWith(".m3u", true)) return emptyList()
            val near = Near(cr, game); return sheetFiles(n, cr.openInputStream(game)!!.bufferedReader().use { it.readText() }).mapNotNull { x -> near.find(near.start, x)?.let { baseName(x) to it.first } }
        }

        /** Lo que falla en un juego de varios archivos: los que nombra y no están ([gone]), y los que están pero no llevan nada ([hollow]), también si es el que nombra a los demás. */
        class Lost(val gone: List<String>, val hollow: List<String>)
        /** Lo mira todo, también los discos de una lista. */
        fun lost(cr: ContentResolver, game: Uri): Lost {
            val near = Near(cr, game); val out = LinkedHashSet<String>(); val hollow = LinkedHashSet<String>()
            fun look(u: Uri, name: String, from: List<String>, deep: Int) {
                val l = sheetFiles(name, cr.openInputStream(u)!!.bufferedReader().use { it.readText() }); if (l.isEmpty()) hollow += baseName(name)
                for (x in l) {
                    val (v, at) = near.find(from, x) ?: run { out += baseName(x); null } ?: continue; if (v in near.hollow) { hollow += baseName(x); continue }
                    if (deep < 2 && x.substringAfterLast('.').lowercase() in SHEETS) look(v, baseName(x), at, deep + 1)
                }
            }
            look(game, DC.getDocumentId(game).substringAfterLast('/'), near.start, 0); return Lost(out.toList(), hollow.toList())
        }

        /** Contenido de la carpeta BIOS, si existe junto a las de los juegos. */
        fun bios(cr: ContentResolver, game: Uri, want: (String) -> Boolean): List<Triple<String, Uri, Long>> {
            val dir = children(cr, game, DC.getTreeDocumentId(game)).find { it.dir && it.name.equals("BIOS", true) } ?: return emptyList()
            val all = children(cr, game, dir.id)
            // Algunas colecciones guardan las de Arcade, Dreamcast, PS2 o Neo Geo CD en una subcarpeta.
            val more = all.filter { it.dir && it.name.lowercase() in setOf("fbneo", "dc", "naomi", "ps2", "pcsx2", "neocd", "keropi", "amiga", "msx") }.flatMap { children(cr, game, it.id) }
            return (all + more).filter { !it.dir && want(it.name) }.map { Triple(it.name, DC.buildDocumentUriUsingTree(game, it.id), it.size) }
        }
    }
}
