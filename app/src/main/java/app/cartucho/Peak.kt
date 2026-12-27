package app.cartucho

import java.io.File

/**
 * El momento más lento de un juego: la partida de ese instante y lo fluido que iba. Con él, «Optimizar» repite la escena que de verdad le cuesta
 * a la consola, y no la que haya delante cuando se abre el menú. Ver docs/tecnica/Optimizar un juego.md.
 *
 * [game] es el juego con su emulador, porque la partida de uno no le vale a otro, y [tray], el disco que estaba puesto.
 * No es una partida de quien juega: va en la carpeta de lo que se puede borrar. Si falta, se guarda otra la próxima vez que vaya lento.
 */
internal class Peak(private val dir: File, game: String, tray: Int) {
    private val name = game.hashCode().toUInt().toString(16) + game.length.toString(16) + "-$tray-"
    private fun find() = dir.listFiles()?.filter { it.name.startsWith(name) && it.name.endsWith(END) }?.maxByOrNull { it.lastModified() }

    /** La partida, si la hay. */
    val file get() = find()
    /** Lo fluido que iba, de 0 a 1. Sin ningún momento guardado, 1. */
    val level get() = find()?.name?.removeSurrounding(name, END)?.removeSuffix(DONE)?.toIntOrNull()?.let { it / 100f } ?: 1f

    /** Hay un momento guardado con el que todavía no se ha optimizado. */
    val due get() = find()?.name?.endsWith(DONE + END) == false

    /** Se queda con este momento y olvida el de antes. [done]: no hace falta volver a avisar por él. */
    fun keep(state: ByteArray, level: Float, done: Boolean = false) {
        dir.mkdirs(); val old = find(); val f = at(level, done); writeState(f, state); if (old != null && old != f) old.delete(); trim()
    }
    /** Ya se ha optimizado con esta escena, y ahora va a otra velocidad. */
    fun now(level: Float) { find()?.let { f -> val t = f.lastModified(); val n = at(level, true); if (n != f && f.renameTo(n)) n.setLastModified(t) } }
    fun drop() { find()?.delete() }

    private fun at(level: Float, done: Boolean) = File(dir, name + Math.round(level.coerceIn(0f, 1f) * 100) + (if (done) DONE else "") + END)
    /** Las de las consolas grandes ocupan bastante: se quedan las últimas. */
    private fun trim() {
        var sum = 0L; dir.listFiles()?.sortedByDescending { it.lastModified() }?.forEachIndexed { i, f -> sum += f.length(); if (i > 0 && sum > ROOM || f.name.endsWith(".tmp")) f.delete() }
    }

    companion object {
        private const val END = ".lento"
        private const val DONE = "-hecho"
        /** Lo que pueden ocupar entre todas. */
        internal const val ROOM = 200L shl 20
    }
}
