package app.cartucho

import org.junit.Assert.*
import org.junit.Test

class UpdateTest {
    private val sha = "0123456789abcdef".repeat(4)
    private val good = "codigo=9\nnombre=0.9\narchivo=Inmedroid-0.9.apk\nsha256=$sha\n- Va más rápida\n- Otra cosa\n"

    @Test fun readsAPublishedVersion() {
        val r = release(good)!!
        assertEquals(9L, r.code); assertEquals("0.9", r.name); assertEquals(sha, r.sha256)
        assertEquals(listOf("Va más rápida", "Otra cosa"), r.notes)
        assertEquals("https://github.com/garbanhh/inmedroid/releases/download/v0.9/Inmedroid-0.9.apk", r.url)
    }

    /** La lista de lo que hay que preparar es un extra: si falta o viene mal, la versión se lee igual y sin ella. */
    @Test fun theListIsOptional() {
        assertNull(release(good)!!.ready); val more = good + "\nlista=Inmedroid-0.9.dm\nlista_sha256=$sha\n"
        val r = release(more)!!; assertEquals("Inmedroid-0.9.dm" to sha, r.ready); assertEquals("https://github.com/garbanhh/inmedroid/releases/download/v0.9/Inmedroid-0.9.dm", r.at(r.ready!!.first))
        for (bad in listOf(more.replace("-0.9.dm", "/../x.dm"), more.replace("0.9.dm", "0.9.so"), more.replace("lista_sha256=$sha", "lista_sha256=abc"))) { val b = release(bad)!!; assertNull(b.ready); assertEquals(sha, b.sha256) }
    }

    @Test fun readsWindowsLineEndings() = assertEquals(sha, release(good.replace("\n", "\r\n"))!!.sha256)

    /** Nada de lo que se lea puede llevar la descarga a otro sitio ni saltarse la comprobación. */
    @Test fun rejectsWhatIsNotAVersion() {
        listOf("", "<html>404</html>", good.replace("codigo=9", "codigo=-1"), good.replace("codigo=9", ""), good.replace("nombre=0.9", "nombre=../../otro"),
            good.replace("Inmedroid-0.9.apk", "../x.apk"), good.replace("Inmedroid-0.9.apk", "x.exe"), good.replace(sha, "abc"), good.replace("sha256=$sha\n", "")).forEach { assertNull(it, release(it)) }
    }

    /** El atajo de los nombres sin acentos tiene que dar lo mismo que el camino largo. */
    @Test fun plainNames() {
        assertEquals("POKEMON EDICION ORO", plain("Pokémon Edición Oro")); assertEquals("TITLE 1942", plain("Title 1942"))
        assertEquals("NINO", plain("niño")); assertEquals("", plain(""))
        assertEquals("I", plain("i"))
    }

    @Test fun titlesWithoutBrackets() = assertEquals("Sonic", Classifier.title("Sonic (Europe) [!].md", "md"))
}
