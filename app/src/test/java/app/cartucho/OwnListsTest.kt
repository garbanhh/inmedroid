package app.cartucho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Las listas del usuario: que se guarden igual que en las versiones anteriores y que ningún juego se pierda por el camino. */
class OwnListsTest {
    @Test fun seLeenYSeEscribenIgualQueSiempre() {
        val t = "Pendientes\nPendientes\ta\nPendientes\tb\nDe carreras"
        val m = OwnLists.read(t); assertEquals(listOf("Pendientes", "De carreras"), m.keys.toList()); assertEquals(setOf("a", "b"), m["Pendientes"]); assertTrue(m.getValue("De carreras").isEmpty())
        assertEquals(t, OwnLists.write(m)); assertTrue(OwnLists.read("").isEmpty()); assertEquals("", OwnLists.write(emptyMap()))
    }

    @Test fun lasQueSeOfrecenNoSeRepiten() {
        assertEquals(listOf("Pendientes", "Terminados", "Para jugar con amigos"), OwnLists.namesOf(emptySet()))
        assertEquals(listOf("Pendientes", "terminados", "Para jugar con amigos", "Zeta"), OwnLists.namesOf(linkedSetOf("Zeta", "terminados")))
    }

    @Test fun ponerQuitarYCambiarDeSitio() {
        var kept = ""; val o = OwnLists("") { kept = it }
        o.flip("Pendientes", setOf("a", "a2"), "a"); assertEquals("Pendientes\nPendientes\ta", kept); assertTrue(o.has("Pendientes", setOf("a2", "a")))
        // Se quita con cualquiera de sus versiones.
        o.flip("Pendientes", setOf("a", "a2"), "a2"); assertEquals("Pendientes", kept)
        o.create("Mías", "x"); o.create("Otras", "y"); o.rename("Mías", "Nuestras"); assertEquals(listOf("Pendientes", "Nuestras", "Otras"), o.all.keys.toList())
        assertTrue(o.taken("OTRAS", "Nuestras")); assertTrue(!o.taken("Nuestras", "Nuestras"))
        o.move("x", "x2"); assertEquals(setOf("x2"), o.all["Nuestras"]); o.move("x2", null); assertTrue(o.all.getValue("Nuestras").isEmpty())
        val before = kept; o.move("no está", "z"); assertEquals(before, kept)
        // Una copia de seguridad suma, no sustituye.
        o.add(mapOf("Otras" to listOf("w"), "Nueva" to listOf("v"))); assertEquals(setOf("y", "w"), o.all["Otras"]); assertEquals(setOf("v"), o.all["Nueva"])
        o.drop("Otras"); assertEquals(null, o.all["Otras"]); assertEquals(OwnLists.write(o.all), kept)
    }
}
