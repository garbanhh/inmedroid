package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test fun indicesVacios() {
        for (n in listOf("a.cue", "a.gdi", "a.m3u")) for (t in listOf("", "\n\n", "hola")) if (n != "a.m3u" || t != "hola") assertEquals("$n «$t»", emptyList<String>(), sheetFiles(n, t))
        assertEquals(listOf("a (Track 1).bin"), sheetFiles("a.cue", "FILE \"a (Track 1).bin\" BINARY\n  TRACK 01 MODE2/2352")); assertEquals(listOf("track01.bin"), sheetFiles("a.gdi", "1\n1 0 4 2352 track01.bin 0"))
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

    @Test fun dosArchivosIgualesYDosCasiIguales() {
        fun mark(b: ByteArray, size: Long = b.size.toLong()) = imprint(size) { at, k -> b.copyOfRange(at.toInt(), at.toInt() + k) }
        val a = ByteArray(700_000) { (it * 31 % 251).toByte() }; assertEquals(mark(a), mark(a.copyOf()))
        // Una traducción puede cambiar una sola letra, esté donde esté.
        for (at in listOf(0, 65_535, 65_536, 400_001, a.lastIndex)) assertNotEquals(mark(a), mark(a.copyOf().also { it[at]++ }))
        assertNotEquals(mark(ByteArray(3)), mark(ByteArray(4))); assertEquals(mark(byteArrayOf(1)), mark(byteArrayOf(1)))
        // Los enormes se miran a trozos: como mucho cien megas, y siempre el principio y el final.
        val seen = ArrayList<LongRange>(); val big = 8_000_000_000L; imprint(big) { at, k -> seen += at until at + k; ByteArray(k) }
        assertTrue(seen.sumOf { it.last - it.first + 1 } < 100_000_000); assertEquals(0L, seen.first().first); assertEquals(big - 1, seen.last().last); assertTrue(seen.all { it.last < big })
    }

    @Test fun unEmuladorAlQueLeFaltaUnTrozo() {
        val f = java.io.File.createTempFile("nucleo", ".so")
        fun elf(wide: Boolean, at: Int, n: Int, size: Int) = java.nio.ByteBuffer.allocate(size).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
            putInt(0, 0x464C457F); put(4, if (wide) 2 else 1)
            if (wide) { putLong(40, at.toLong()); putShort(58, 64); putShort(60, n.toShort()) } else { putInt(32, at); putShort(46, 40); putShort(48, n.toShort()) }
        }.array()
        try {
            f.writeBytes(elf(true, 1000, 10, 1640)); assertTrue(whole(f)); f.writeBytes(elf(true, 1000, 10, 1639)); assertFalse(whole(f))
            f.writeBytes(elf(false, 500, 5, 700)); assertTrue(whole(f)); f.writeBytes(elf(false, 500, 5, 699)); assertFalse(whole(f))
            f.writeBytes(ByteArray(2000)); assertFalse(whole(f)); f.writeBytes(ByteArray(10)); assertFalse(whole(f))
        } finally { f.delete() }
    }
}
