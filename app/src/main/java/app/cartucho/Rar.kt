package app.cartucho

import me.zhanghai.android.libarchive.Archive
import me.zhanghai.android.libarchive.ArchiveEntry
import me.zhanghai.android.libarchive.ArchiveException
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer

/** Los archivos de un .rar. Si viene en varias partes, [parts] las lleva por orden. */
internal object Rar {
    /** Pasa por todo lo que hay dentro. Lo que da a [use] solo se puede leer en ese momento. */
    suspend fun each(parts: List<File>, use: suspend (String, () -> InputStream) -> Unit) {
        val a = Archive.readNew()
        try {
            Archive.readSupportFormatRar(a); Archive.readSupportFormatRar5(a)
            Archive.readOpenFileNames(a, Array(parts.size) { parts[it].path.toByteArray() }, 1L shl 16)
            while (true) {
                val e = Archive.readNextHeader(a); if (e == 0L) return
                if (ArchiveEntry.isEncrypted(e)) throw Problem("Está protegido con contraseña.")
                if (ArchiveEntry.filetype(e) and ArchiveEntry.AE_IFMT in setOf(ArchiveEntry.AE_IFDIR, ArchiveEntry.AE_IFLNK)) continue
                val n = ArchiveEntry.pathnameUtf8(e) ?: ArchiveEntry.pathname(e)?.let { String(it) } ?: continue
                use(n) { Inside(a, if (ArchiveEntry.sizeIsSet(e)) ArchiveEntry.size(e) else 0) }
            }
        } catch (e: ArchiveException) {
            android.util.Log.w("Cartucho", "rar: $e")
            throw Problem(if (e.message.orEmpty().contains("ncrypt")) "Está protegido con contraseña." else "No se puede abrir este .rar. Puede estar incompleto o dañado.")
        } finally { Archive.free(a) }
    }

    /** Si falta la última parte, los datos se acaban antes de tiempo sin que nadie avise: por eso se cuentan. */
    private class Inside(private val a: Long, private var left: Long) : InputStream() {
        private val b = ByteBuffer.allocateDirect(1 shl 17).apply { limit(0) }
        private fun more(): Boolean { if (b.hasRemaining()) return true; b.clear(); Archive.readData(a, b); b.flip(); left -= b.remaining(); if (!b.hasRemaining() && left > 0) throw Problem("Este .rar está incompleto: le falta una parte o está dañado."); return b.hasRemaining() }
        override fun read() = if (more()) b.get().toInt() and 255 else -1
        override fun read(to: ByteArray, at: Int, n: Int): Int { if (n == 0) return 0; if (!more()) return -1; return minOf(n, b.remaining()).also { b.get(to, at, it) } }
    }
}
