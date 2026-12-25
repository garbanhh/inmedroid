package app.cartucho

import android.view.MotionEvent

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
        val ALONE = setOf("gb", "gbc", "gba", "gg", "vb", "nds", "3ds", "psp", "ngp", "ws", "lynx", "sv", "gw", "mini")
        /** Lo que forma parte de la consola es todo el mismo mando, aunque Android lo reparta en varios. */
        const val BUILT_IN = "consola"
    }
}

/** Qué mandos de fuera se están usando, para saber si el que se desconecta deja a alguien sin jugar. */
class Hands {
    private val last = HashMap<Int, Long>()
    private var now = -1
    /** Se ha parado el juego porque uno se fue. */
    var away = false
    /** El mando [id] ha apretado algo en el momento [at] (en milésimas). Los de la propia consola no se pueden desconectar, pero cuentan como que se juega con ellos. */
    fun used(id: Int, at: Long, outside: Boolean) { now = id; if (outside) last[id] = at else last.remove(id) }
    /** Se ha desconectado [id]: verdadero si se estaba jugando con él. Uno que se apaga solo por llevar un rato sin tocarse, mientras se juega con otro, no molesta. */
    fun lost(id: Int, at: Long): Boolean { val t = last.remove(id) ?: return false; return (id == now || at - t < RECENT).also { if (it) away = true } }
    private companion object { const val RECENT = 60_000L }
}

/** Qué hace la palanca derecha en una consola. */
enum class Right {
    /** Lo que hacía en la consola de verdad: otra palanca, los botones C o el puntero. */
    OWN,
    /** De los cuatro botones, según dónde están: arriba el de arriba. Así movían la cámara muchos juegos de consolas con una sola palanca. */
    BUTTONS,
    /** De la cruceta. */
    CROSS,
    /** Nada: esa consola no la tenía. */
    NONE,
}

/** Los ejes de la palanca derecha de un mando: casi siempre son Z y RZ; en algunos, RX y RY. [has] dice si el mando tiene un eje. */
internal fun rightAxes(has: (Int) -> Boolean): Pair<Int, Int> =
    if (!(has(MotionEvent.AXIS_Z) && has(MotionEvent.AXIS_RZ)) && has(MotionEvent.AXIS_RX) && has(MotionEvent.AXIS_RY)) MotionEvent.AXIS_RX to MotionEvent.AXIS_RY else MotionEvent.AXIS_Z to MotionEvent.AXIS_RZ

/** Una palanca que hace de botones: -1, 0 o 1 en cada dirección. Para soltar hay que volver más atrás que para apretar; si no, temblaría justo en el borde. */
class Stick {
    var x = 0; private set
    var y = 0; private set
    fun move(h: Float, v: Float) { x = step(x, h); y = step(y, v) }
    private fun step(now: Int, v: Float) = if (v > PRESS || now == 1 && v > FREE) 1 else if (v < -PRESS || now == -1 && v < -FREE) -1 else 0
    private companion object { const val PRESS = .5f; const val FREE = .35f }
}

/** Botones apretados desde varios sitios a la vez (el botón de verdad y la palanca): el juego solo ve que se suelta cuando lo sueltan todos. */
class Presses {
    private val from = HashMap<Pair<Int, Int>, Int>()
    /** [source] es quién lo aprieta: 1, 2, 4… Devuelve si hay que apretarlo o soltarlo, o nulo si para el juego no cambia nada. */
    fun set(port: Int, key: Int, source: Int, down: Boolean): Boolean? {
        val k = port to key; val old = from[k] ?: 0; val new = if (down) old or source else old and source.inv()
        if (new == 0) from -= k else from[k] = new
        return if ((old == 0) == (new == 0)) null else new != 0
    }
}

/**
 * Lo que llega al juego de una palanca. Por debajo de [dead] no cuenta, y a partir de ahí crece desde cero, para que no haya un salto.
 * [force] la hace llegar antes al tope.
 */
internal fun shaped(x: Float, y: Float, dead: Float, force: Float): Pair<Float, Float> {
    if (dead == 0f && force == 1f) return x to y
    val d = kotlin.math.hypot(x, y); if (d <= dead) return 0f to 0f
    val k = ((d - dead) / (1 - dead) * force).coerceAtMost(maxOf(1f, d)) / d
    return (x * k).coerceIn(-1f, 1f) to (y * k).coerceIn(-1f, 1f)
}
