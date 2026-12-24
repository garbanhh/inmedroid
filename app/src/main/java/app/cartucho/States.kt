package app.cartucho

import java.io.DataInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import java.io.RandomAccessFile
import java.util.zip.Deflater
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Las partidas de las consolas pesadas son una copia de toda su memoria (hasta 160 MB) y casi todo se repite: esas se guardan comprimidas. */
private const val BIG = 4 shl 20

private class Fast(o: OutputStream) : GZIPOutputStream(o, 1 shl 16) { init { def.setLevel(Deflater.BEST_SPEED) } }

/** Guarda la partida sin tocar la que había hasta tener la nueva entera y en el disco. Si no puede, falla: nunca hay que dar por guardado lo que no lo está. */
internal fun writeState(f: File, state: ByteArray) {
    val t = File(f.path + ".tmp")
    try {
        FileOutputStream(t).use { o ->
            if (state.size < BIG) o.write(state) else Fast(o).run { write(state); finish(); flush() }
            // Con la memoria llena, Android puede decir que sí y tirar lo que no cabe. La verdad solo se sabe obligándole a guardarlo.
            o.fd.sync()
        }
        if ((if (state.size < BIG) t.length().toInt() else packedSize(t)) != state.size) throw IOException("partida a medias")
        if (!t.renameTo(f)) throw IOException("no se puede cambiar por la anterior")
    } finally { t.delete() }
}

/** Lo que ocupa una partida comprimida al abrirla, o null si no lo está. Los .gz acaban con ese tamaño. */
private fun packedSize(f: File): Int? = RandomAccessFile(f, "r").use { r ->
    if (r.length() < 18 || r.read() != 0x1f || r.read() != 0x8b) null else { r.seek(r.length() - 4); Integer.reverseBytes(r.readInt()) }
}

/** Lee una partida, comprimida o no. */
internal fun readState(f: File): ByteArray {
    val size = packedSize(f) ?: return f.readBytes()
    return runCatching { ByteArray(size).also { b -> DataInputStream(GZIPInputStream(f.inputStream(), 1 shl 16)).use { it.readFully(b) } } }.getOrElse { f.readBytes() }
}

/**
 * Lo que el juego le cuenta al launcher en «partida.txt», porque son dos procesos: cómo va ([how]), con qué nombre se guarda ([id], «consola/archivo»),
 * dónde está ([uri]) y cuándo se empezó a ver ([began]; 0 si aún no se ha visto nada).
 */
/** [began] es cuándo se vio el juego por primera vez, y [ms], lo que se lleva jugado desde entonces. */
internal class Mark(val how: String, val id: String = "", val uri: String = "", val began: Long = 0, val ms: Long = 0) {
    /** Se escribe encima, sin vaciarlo antes: así cabe también con la memoria llena, y quien lo lea a la vez no lo encuentra en blanco. */
    fun write(f: File) = runCatching {
        val b = "$how\n$id\n$uri\n$began\n$ms\n".toByteArray(); RandomAccessFile(f, "rw").use { it.write(b); it.setLength(b.size.toLong()) }
    }.isSuccess

    companion object {
        fun read(f: File): Mark = runCatching { f.readLines() }.getOrDefault(emptyList()).let { l -> Mark(l.getOrElse(0) { "" }, l.getOrElse(1) { "" }, l.getOrElse(2) { "" }, l.getOrNull(3)?.toLongOrNull() ?: 0, l.getOrNull(4)?.toLongOrNull() ?: 0) }
    }
}

/** La carpeta en la que está un juego, y cómo se llama. */
private fun homeOf(g: Game) = java.net.URLDecoder.decode(g.uri.replace("+", "%2B"), "UTF-8").substringBeforeLast('/', "")
private fun stem(g: Game) = g.file.substringBeforeLast('.')

/**
 * Con qué nombre se guardan las partidas y los ajustes de [g]: el de su archivo, para que al descargarlo otra vez siga donde estaba.
 * Pero dos juegos distintos se pueden llamar igual en carpetas distintas («disc.gdi»), y entonces compartirían la partida: el segundo al que se juega lleva
 * además el nombre de su carpeta. [apart] son los que ya lo llevan, [last] cuándo se jugó a cada uno y [same] si dos archivos son una copia del mismo juego.
 */
internal fun saveKey(g: Game, all: List<Game>, apart: Map<String, String>, last: (Game) -> Long, same: (Game, Game) -> Boolean): String {
    apart[g.uri]?.let { return it }
    val home = homeOf(g)
    val twins = all.filter { it.console == g.console && it.uri != g.uri && it.uri !in apart && stem(it).equals(stem(g), true) && last(it) > last(g) && homeOf(it) != home }
    if (twins.none { !same(it, g) }) return g.file
    val used = apart.values.toHashSet(); val e = g.file.substringAfterLast('.', "").let { if (it.isEmpty()) "" else ".$it" }
    return generateSequence(1) { it + 1 }.map { n -> "${stem(g)} [${home.substringAfterLast('/')}${if (n > 1) " $n" else ""}]$e" }.first { it !in used }
}
