package app.cartucho

import android.net.Uri
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.provider.DocumentsContract as DC
import kotlinx.coroutines.ensureActive
import java.io.InputStream
import java.io.OutputStream
import kotlin.coroutines.coroutineContext

// Escribir en la carpeta de juegos del usuario, y deshacerlo: solo se borra lo que creó la app.

internal const val NO_ROOM = "No queda sitio para este juego."

/** Qué es un archivo de la carpeta de juegos, o null si no está. */
internal fun kind(cr: android.content.ContentResolver, u: Uri): String? = runCatching { cr.query(u, arrayOf(DC.Document.COLUMN_MIME_TYPE), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull()

/** Lo que ocupa un archivo; 0 si ya no está o es una carpeta. */
internal fun heft(cr: android.content.ContentResolver, u: Uri): Long = runCatching { cr.query(u, arrayOf(DC.Document.COLUMN_SIZE, DC.Document.COLUMN_MIME_TYPE), null, null, null)?.use { if (it.moveToFirst() && it.getString(1) != DC.Document.MIME_TYPE_DIR) it.getLong(0) else 0L } }.getOrNull() ?: 0L

/**
 * Borra lo que creó la app, archivo por archivo y del último al primero. Android borra las carpetas con todo lo que tengan, así que una solo se quita si se ha quedado
 * vacía: lo que haya puesto ahí el usuario es suyo. Devuelve lo que no se ha podido borrar y si ha quedado alguna carpeta con algo.
 */
internal fun erase(cr: android.content.ContentResolver, made: List<Uri>): Pair<List<Uri>, Boolean> {
    val left = ArrayList<Uri>(); var others = false
    for (u in made.reversed()) {
        val dir = (kind(cr, u) ?: continue) == DC.Document.MIME_TYPE_DIR
        // Si dentro sigue algo del propio juego, la carpeta se queda para la próxima vez.
        if (dir) { if (left.isNotEmpty()) { left.add(0, u); continue }; if (!Library.empty(cr, u)) { others = true; continue } }
        if (!runCatching { DC.deleteDocument(cr, u) }.getOrDefault(false) && kind(cr, u) != null) left.add(0, u)
    }
    return left to others
}

/** Se ha acabado el sitio mientras se escribía. */
internal fun full(e: Throwable): Boolean = generateSequence(e) { it.cause }.take(8).any { (it as? ErrnoException)?.errno == OsConstants.ENOSPC || "ENOSPC" in it.message.orEmpty() }

/** Una carpeta donde se dejan archivos. Apunta los que crea, para poder deshacerlo. */
internal class Out(private val cr: android.content.ContentResolver, private val dir: Uri, private val lib: Library, private val drafts: Drafts, val made: MutableList<Uri> = ArrayList(), private val room: () -> Boolean) {
    val had = HashMap(lib.inside(dir))

    fun folder(name: String): Out {
        had[name.lowercase()]?.let { return Out(cr, it, lib, drafts, made, room) }
        val d = DC.createDocument(cr, dir, DC.Document.MIME_TYPE_DIR, name) ?: throw Problem("No se puede escribir en tu carpeta de juegos.")
        made += d; return Out(cr, d, lib, drafts, made, room)
    }

    /** Mientras se escribe lleva otro nombre, para que nadie lo tome por un juego entero. Lo que ya estaba no se toca. */
    suspend fun put(name: String, write: suspend (OutputStream) -> Unit): Uri {
        had[name.lowercase()]?.let { if (!it.toString().endsWith(PARTE)) return it }
        // Solo si lo empezó la app. Si es de otro, Android le pone otro nombre a este.
        had[(name + PARTE).lowercase()]?.let { u -> val id = DC.getDocumentId(u); if (id in drafts && runCatching { DC.deleteDocument(cr, u) }.getOrDefault(false)) { drafts.done(id); had.remove((name + PARTE).lowercase()) } }
        val t = DC.createDocument(cr, dir, "application/octet-stream", name + PARTE) ?: throw Problem("No se puede escribir en tu carpeta de juegos."); val id = DC.getDocumentId(t); drafts.add(id)
        try {
            (cr.openFileDescriptor(t, "w") ?: throw Problem("No se puede escribir en tu carpeta de juegos.")).use { p ->
                write(Watched(java.io.FileOutputStream(p.fileDescriptor), room))
                // Con la memoria llena, Android dice que sí a todo y tira lo que no cabe. La verdad solo se sabe obligándole a guardarlo.
                try { Os.fsync(p.fileDescriptor) } catch (e: ErrnoException) {
                    if (e.errno == OsConstants.ENOSPC || e.errno == OsConstants.EDQUOT) throw Problem(NO_ROOM)
                    if (e.errno == OsConstants.EIO) throw Problem("No se ha podido guardar en tu carpeta de juegos. Prueba otra vez.")
                }
            }
            val u = DC.renameDocument(cr, t, name) ?: t; drafts.done(id); made += u; had[name.lowercase()] = u; return u
        } catch (e: Throwable) { if (runCatching { DC.deleteDocument(cr, t) }.getOrDefault(false)) drafts.done(id); throw e }
    }
    fun text(u: Uri) = cr.openInputStream(u)!!.bufferedReader().use { it.readText() }
    fun head(u: Uri) = cr.openInputStream(u)!!.use { it.head() }
    fun undo() { erase(cr, made) }
    private companion object { const val PARTE = COMING }
}

/** Mira cada poco si queda sitio, para no llenar la consola del todo: entonces fallaría cualquier otra cosa. */
private class Watched(private val o: OutputStream, private val room: () -> Boolean) : OutputStream() {
    private var next = 0L
    private fun count(n: Int) { next -= n; if (next < 0) { next = 32L shl 20; if (!room()) throw Problem(NO_ROOM) } }
    override fun write(b: ByteArray, off: Int, len: Int) { count(len); o.write(b, off, len) }
    override fun write(b: Int) { count(1); o.write(b) }
}

/** Copia sin acaparar: se puede parar a mitad. */
internal suspend fun flow(i: InputStream, o: OutputStream) { val b = ByteArray(1 shl 17); while (true) { coroutineContext.ensureActive(); val n = i.read(b); if (n < 0) break; o.write(b, 0, n) } }
