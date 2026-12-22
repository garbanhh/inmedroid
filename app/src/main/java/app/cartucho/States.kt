package app.cartucho

import java.io.DataInputStream
import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Las partidas de las consolas pesadas son una copia de toda su memoria (hasta 160 MB) y casi todo se repite: esas se guardan comprimidas. */
private const val BIG = 4 shl 20

private class Fast(o: OutputStream) : GZIPOutputStream(o, 1 shl 16) { init { def.setLevel(Deflater.BEST_SPEED) } }

/** Guarda la partida sin tocar la que había hasta tener la nueva entera. */
internal fun writeState(f: File, state: ByteArray) {
    val t = File(f.path + ".tmp")
    if (state.size < BIG) t.writeBytes(state) else t.outputStream().use { o -> Fast(o).use { it.write(state) } }
    t.renameTo(f)
}

/** Lee una partida, comprimida o no. */
internal fun readState(f: File): ByteArray {
    val size = RandomAccessFile(f, "r").use { r ->
        if (r.length() < 18 || r.read() != 0x1f || r.read() != 0x8b) return f.readBytes()
        r.seek(r.length() - 4); Integer.reverseBytes(r.readInt()) // Los .gz acaban con el tamaño original.
    }
    return runCatching { ByteArray(size).also { b -> DataInputStream(GZIPInputStream(f.inputStream(), 1 shl 16)).use { it.readFully(b) } } }.getOrElse { f.readBytes() }
}
