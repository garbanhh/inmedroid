package app.cartucho

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class SaturnMemoryTest {
    private val dir = kotlin.io.path.createTempDirectory().toFile().apply { deleteOnExit() }
    private val file = File(dir, "sat/yabasanshiro/backup.bin")
    private fun ByteArray.at(i: Int) = if (i < size) this[i].toInt() and 255 else 0
    /** Las cuentas que hace el emulador (GetFreeSpace y CalcSaveSize, en su bios.c). Mira el doble de lo que hay: lo de más lo lee como cero. */
    private fun free(b: ByteArray): Int {
        var used = 0
        for (n in 2 until 131072) if (b.at(n * 128 + 1) > 127) {
            var t = n * 128 + 0x45; used++
            while (b.at(t) or b.at(t + 2) != 0) { t += 4; if ((t - 1) and 127 == 0) t += 8; used++ }
        }
        return 131070 - used
    }
    /** Los bloques en los que el emulador pondría una partida nueva (GetFreeBlocks). */
    private fun open(b: ByteArray, many: Int): List<Int> {
        val busy = BooleanArray(65536)
        for (n in 2 until 65536) if (b.at(n * 128 + 1) > 127) {
            var t = n * 128 + 0x45; busy[n] = true
            while (true) { val v = b.at(t) * 256 + b.at(t + 2); if (v == 0) break; busy[v] = true; t += 4; if ((t - 1) and 127 == 0) t += 8 }
        }
        return (2 until 65536).filter { !busy[it] }.take(many)
    }
    private fun save(b: ByteArray, name: String, blocks: List<Int>) {
        val h = blocks[0] * 128; b[h + 1] = 0x80.toByte(); name.forEachIndexed { i, c -> b[h + 9 + i * 2] = c.code.toByte() }
        var t = h + 0x45; for (v in blocks.drop(1)) { b[t] = (v shr 8).toByte(); b[t + 2] = v.toByte(); t += 4; if ((t - 1) and 127 == 0) t += 8 }
        b[t] = 0; b[t + 2] = 0
    }

    @Test fun nueva() {
        SaturnMemory.ready(file); val b = file.readBytes(); assertEquals(8 shl 20, b.size); assertEquals(510, free(b))
        assertEquals("BackUpRam Format".repeat(4), (0 until 64).map { b[it * 2 + 1].toInt().toChar() }.joinToString("")); assertTrue((0 until b.size step 2).all { b[it] == (-1).toByte() })
        assertEquals((2..11).toList(), open(b, 10)); assertEquals(listOf("backup.bin"), file.parentFile!!.list()!!.toList())
    }
    @Test fun conPartidas() {
        SaturnMemory.ready(file); val b = file.readBytes(); save(b, "UNA", open(b, 12)); save(b, "OTRA", open(b, 300)); assertEquals(510 - 312, free(b)); file.writeBytes(b)
        // Al abrir el siguiente juego vuelve a haber sitio, y las partidas siguen byte a byte como estaban.
        SaturnMemory.ready(file); val c = file.readBytes(); assertEquals(510, free(c)); assertArrayEquals(b.copyOf(SaturnMemory.WALL * 128), c.copyOf(SaturnMemory.WALL * 128))
        val t = file.lastModified() - 5000; file.setLastModified(t); SaturnMemory.ready(file); assertEquals(t, file.lastModified()); assertEquals((314..316).toList(), open(c, 3))
    }
    @Test fun borrada() {
        // Desde el menú de la consola se puede borrar todo, hasta el relleno: se vuelve a poner.
        SaturnMemory.ready(file); val b = file.readBytes(); b[SaturnMemory.WALL * 128 + 1] = 0; file.writeBytes(b); assertEquals(131070, free(b)); SaturnMemory.ready(file); assertEquals(510, free(file.readBytes()))
    }
    @Test fun laQueNoEntiendeNoSeToca() {
        file.parentFile!!.mkdirs(); file.writeBytes(ByteArray(100) { 7 }); SaturnMemory.ready(file); assertArrayEquals(ByteArray(100) { 7 }, file.readBytes()); file.delete()
        SaturnMemory.ready(file); val b = file.readBytes(); save(b, "LEJOS", listOf(5, 65000)); file.writeBytes(b); SaturnMemory.ready(file); assertArrayEquals(b, file.readBytes())
    }
}
