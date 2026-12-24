package app.cartucho

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Las listas que se ofrecen de primeras, cuántas puede haber y lo largo que puede ser un nombre. */
private val SUGGESTED = listOf("Pendientes", "Terminados", "Para jugar con amigos")
private const val MOST = 12
internal const val LONGEST = 24

/** Las listas que ha hecho el usuario: el nombre de cada una y las direcciones de sus juegos. Cada cambio se guarda con [keep]. */
internal class OwnLists(text: String, private val keep: (String) -> Unit) {
    var all by mutableStateOf(read(text)); private set

    /** Las que hay y, antes, las que se ofrecen de primeras, que no existen hasta que se mete un juego. */
    val names get() = namesOf(all.keys)
    /** Cabe otra. */
    val room get() = all.size < MOST
    private fun put(l: Map<String, Set<String>>) { all = l; keep(write(l)) }

    /** Mete en una lista el juego [uri], o quita de ella todos sus archivos, que un juego puede estar con cualquiera de sus versiones. */
    fun flip(n: String, files: Set<String>, uri: String) { val s = all[n].orEmpty(); put(all + (n to if (s.any { it in files }) s - files else s + uri)) }
    fun has(n: String, files: Set<String>) = all[n].orEmpty().any { it in files }
    fun create(n: String, uri: String) = put(all + (n to setOf(uri)))
    /** Cambia un nombre sin mover la lista de su sitio. */
    fun rename(old: String, n: String) = put(all.entries.associate { (k, v) -> (if (k == old) n else k) to v })
    fun taken(n: String, but: String) = names.any { it.equals(n, true) && !it.equals(but, true) }
    fun drop(n: String) = put(all - n)
    /** Un juego ha cambiado de sitio: [to] ocupa el de [from]. Sin [to], es que ya no está. */
    fun move(from: String, to: String?) { if (all.values.any { from in it }) put(all.mapValues { (_, l) -> if (from in l) l - from + setOfNotNull(to) else l }) }
    /** Suma las de una copia de seguridad, sin quitar nada de las que hay. */
    fun add(more: Map<String, List<String>>) = put(LinkedHashMap(all).also { m -> more.forEach { (n, l) -> m[n] = m[n].orEmpty() + l } })

    companion object {
        fun namesOf(have: Set<String>) = SUGGESTED.map { s -> have.firstOrNull { it.equals(s, true) } ?: s }.let { l -> l + have.filter { it !in l } }
        fun read(t: String): Map<String, Set<String>> = LinkedHashMap<String, MutableSet<String>>().also { m -> t.lines().forEach { l -> if (l.isNotEmpty()) l.split('\t').let { m.getOrPut(it[0]) { LinkedHashSet() }.apply { if (it.size > 1) add(it[1]) } } } }
        fun write(l: Map<String, Set<String>>) = l.entries.joinToString("\n") { (n, s) -> (listOf(n) + s.map { "$n\t$it" }).joinToString("\n") }
    }
}
