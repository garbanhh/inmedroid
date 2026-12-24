package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Lo que dice «Comprobar mi consola», y lo que ofrece quitar «Espacio ocupado». */
class CheckupTest {
    private fun fault(file: String, b: ByteArray, console: String = "gba", size: Long = b.size.toLong()) = faultOf(file, console, size, b.copyOf(minOf(b.size, 1024))) { b.copyOfRange(maxOf(0, b.size - 66_000), b.size) }
    private fun zip(note: String = "") = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> z.setComment(note); z.putNextEntry(ZipEntry("a.gba")); z.write(ByteArray(40_000) { (it * it).toByte() }); z.closeEntry() } }.toByteArray()

    @Test fun archivosComprimidos() {
        val z = zip()
        assertNull(fault("Juego.zip", z)); assertNull(fault("Juego.ZIP", zip("una nota muy larga ".repeat(200))))
        assertEquals(Fault.HALF, fault("Juego.zip", z.copyOf(z.size / 2))); assertEquals(Fault.HALF, fault("Juego.zip", z.copyOf(10)))
        assertEquals(Fault.FALSE, fault("Juego.zip", "<html>No encontrado</html>".toByteArray())); assertEquals(Fault.EMPTY, fault("Juego.zip", ByteArray(0)))
        // Un .7z dice al principio dónde acaba: 32 de cabecera, más lo que hay hasta su índice, más el índice.
        val s = ByteArray(32).also { b -> intArrayOf('7'.code, 'z'.code, 0xBC, 0xAF, 0x27, 0x1C).forEachIndexed { i, v -> b[i] = v.toByte() }; b[13] = 4; b[20] = 100 }
        assertNull(fault("Juego.7z", s, size = 32 + 1024 + 100)); assertEquals(Fault.HALF, fault("Juego.7z", s, size = 32 + 1024 + 99)); assertEquals(Fault.FALSE, fault("Juego.7z", z))
        assertEquals(Fault.FALSE, fault("Juego.rar", z)); assertNull(fault("Juego.rar", "Rar!....".toByteArray())); assertEquals(Fault.FALSE, fault("Disco.chd", z, "ps1")); assertNull(fault("Disco.chd", "MComprHD....".toByteArray(), "ps1"))
    }

    @Test fun losDemasNoSeJuzgan() {
        // De un juego suelto no se sabe si está bien: no se dice nada.
        assertNull(fault("Juego.gba", byteArrayOf(1))); assertNull(fault("sin extension", byteArrayOf(1, 2))); assertEquals(Fault.EMPTY, fault("Juego.gba", ByteArray(0)))
        assertNull(fault("Juego.3ds", ByteArray(20), "3ds")); assertNull(fault("Juego.3ds", ByteArray(1024), "3ds"))
    }

    @Test fun discosQueFaltan() {
        assertEquals(listOf(2), gaps(setOf(1), emptySet())); assertEquals(listOf(1), gaps(setOf(2), emptySet())); assertEquals(emptyList<Int>(), gaps(setOf(1, 2), emptySet()))
        assertEquals(listOf(3, 4), gaps(setOf(1, 2), setOf(1, 2, 3, 4))); assertEquals(listOf(2), gaps(setOf(1, 3), emptySet())); assertEquals(emptyList<Int>(), gaps(emptySet(), setOf(1, 2)))
    }

    @Test fun unEmuladorParaVarias() {
        // El de Game Boy vale también para Game Boy Color: sale una vez, con los juegos de las dos.
        val same = CONSOLES.groupBy { CORES.getValue(it.id).lib }.values.first { it.size > 1 }; val other = CONSOLES.first { CORES.getValue(it.id).lib != CORES.getValue(same[0].id).lib }
        val l = toolsOf(same.map { it.id } + other.id, mapOf(same[0].id to 2, same[1].id to 3)) { if (it.lib == CORES.getValue(other.id).lib) 900 else 100 }
        assertEquals(listOf(CORES.getValue(other.id).lib, CORES.getValue(same[0].id).lib), l.map { it.core.lib }); assertEquals(listOf(0, 5), l.map { it.games }); assertEquals(same, l[1].consoles)
        assertEquals(emptyList<Tool>(), toolsOf(emptyList(), emptyMap()) { 1 })
    }
}
