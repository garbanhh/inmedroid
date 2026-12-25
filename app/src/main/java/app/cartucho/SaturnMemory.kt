package app.cartucho

import java.io.File
import java.io.RandomAccessFile

/**
 * La memoria donde los juegos de Saturn guardan sus partidas. Es una sola para todos, como en la consola, y el emulador la hace de 8 MB.
 * Pero la de verdad tenía 512 bloques y esta dice tener 131.070 libres: un número tan grande que algunos juegos lo leen mal, creen que no queda
 * sitio y no dejan ni empezar. Aquí se pone al final un archivo de relleno que hace como que ocupa lo que sobra. Se ajusta al abrir cada juego,
 * así que siempre encuentra la memoria como la de una consola recién comprada, por muchas partidas que haya.
 */
internal object SaturnMemory {
    /** Cada bloque son 64 datos, que en el archivo van uno sí y uno no. */
    private const val BLOCK = 128
    const val BLOCKS = 65536
    /** Lo que el emulador dice que hay en total, quitando los dos primeros bloques: cuenta el doble de los que caben. */
    const val SAID = 131070
    /** Lo libre en una Saturn sin nada guardado. */
    const val FREE = 510
    /** Desde aquí hasta el final, el relleno. Antes caben todas las partidas que llenarían 120 consolas. */
    const val WALL = 61120
    private const val NAME = "INMEDROID"; private const val NOTE = "NO BORRAR"

    fun ready(f: File) {
        val new = !f.exists(); if (!new && f.length() != BLOCKS.toLong() * BLOCK) return
        val b = if (new) blank() else f.readBytes(); val used = used(b) ?: return
        val from = WALL * BLOCK; val old = b.copyOfRange(from, b.size); fill(b, SAID - FREE - used)
        if (new) {
            f.parentFile!!.mkdirs(); val t = File(f.path + ".tmp"); t.writeBytes(b); if (!t.renameTo(f)) t.delete()
        } else if (!old.contentEquals(b.copyOfRange(from, b.size))) RandomAccessFile(f, "rw").use { it.seek(from.toLong()); it.write(b, from, b.size - from) }
    }

    /** Una memoria recién preparada, tal como la hace el emulador. */
    private fun blank() = ByteArray(BLOCKS * BLOCK) { i -> if (i % 2 == 0) -1 else if (i < BLOCK) "BackUpRam Format"[i / 2 % 16].code.toByte() else 0 }

    /** Los bloques que ocupan las partidas de verdad, o null si alguna llega a donde va el relleno: entonces no se toca nada. */
    private fun used(b: ByteArray): Int? {
        var sum = 0
        for (n in 2 until BLOCKS) {
            if (b[n * BLOCK + 1] >= 0 || n == WALL) continue
            if (n > WALL) return null
            // Detrás de su ficha, cada partida lleva la lista de sus demás bloques, que acaba en cero.
            var t = n * BLOCK + 0x45; sum++
            while (t + 2 < b.size) {
                val v = (b[t].toInt() and 255 shl 8) or (b[t + 2].toInt() and 255); if (v == 0) break
                if (v >= WALL) return null
                sum++; t = next(t)
            }
        }
        return sum
    }
    /** El sitio siguiente de una lista: al acabar un bloque se salta el principio del otro. */
    private fun next(t: Int) = (t + 4).let { if ((it - 1) % BLOCK == 0) it + 8 else it }

    /** El relleno: una partida que dice ocupar [count] bloques. Solo guarda la lista, que ya llega casi hasta el final. */
    private fun fill(b: ByteArray, count: Int) {
        val at = WALL * BLOCK
        fun text(from: Int, s: String, size: Int) { for (i in 0 until size) b[at + from + i * 2] = s.getOrElse(i) { '\u0000' }.code.toByte() }
        b[at + 1] = 0x80.toByte(); text(0x09, NAME, 11); text(0x1F, "", 1); text(0x21, NOTE, 10); text(0x35, "", 8)
        var t = at + 0x45
        for (i in 1 until count) { val v = minOf(WALL + i, BLOCKS - 1); b[t] = (v shr 8).toByte(); b[t + 2] = v.toByte(); t = next(t) }
        b[t] = 0; b[t + 2] = 0
    }
}
