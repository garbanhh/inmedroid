package app.cartucho

/**
 * Qué jugador es cada mando. No sirve el número que les pone Android: el mando de la propia consola puede ser
 * el 2 (al reconectarse, o si hay otro mando), y los juegos de un jugador solo escuchan al primero.
 * El primer mando que aprieta algo es el jugador 1, el siguiente el 2, y así hasta cuatro.
 */
class Pads(private val alone: Boolean) {
    private val seen = ArrayList<String>()

    /** Jugador (desde 0) del mando [id], o nulo si aún no ha jugado. Con [press], entra en la partida si no estaba. */
    fun port(id: String, press: Boolean): Int? {
        if (alone) return 0
        if (id !in seen) { if (!press) return null; if (seen.size == MAX) return MAX - 1; seen += id }
        return seen.indexOf(id)
    }

    companion object {
        const val MAX = 4
        /** Consolas portátiles: solo tienen un mando, así que vale cualquiera. */
        val ALONE = setOf("gb", "gbc", "gba", "gg", "vb", "nds", "3ds", "psp")
        /** Lo que forma parte de la consola es todo el mismo mando, aunque Android lo reparta en varios. */
        const val BUILT_IN = "consola"
    }
}
