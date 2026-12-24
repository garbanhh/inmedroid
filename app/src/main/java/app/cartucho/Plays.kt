package app.cartucho

/** Lo jugado a un juego: cuántas partidas, cuándo fue la última y cuánto tiempo en total, en milésimas. El tiempo se apunta desde la 0.25: de antes no se sabe. */
class Played(val times: Int, val last: Long, val ms: Long = 0) {
    /** Lo de dos versiones del mismo juego, o lo de antes y lo de ahora. */
    operator fun plus(o: Played) = Played(times + o.times, maxOf(last, o.last), ms + o.ms)
    /** Lo que se sabe por dos sitios de lo mismo, como una copia de seguridad: no se suma, manda lo más alto. */
    fun or(o: Played) = Played(maxOf(times, o.times), maxOf(last, o.last), maxOf(ms, o.ms))
}

/** Las primeras versiones no apuntaban el tiempo: sus líneas acaban en la dirección. */
internal fun readPlays(s: String): Map<String, Played> = s.lines().mapNotNull { l ->
    val x = l.split('\t'); if (x.size !in 3..4) null else runCatching { x[2] to Played(x[0].toInt(), x[1].toLong(), x.getOrNull(3)?.toLong() ?: 0) }.getOrNull()
}.toMap()
internal fun writePlays(m: Map<String, Played>) = m.entries.joinToString("\n") { (u, p) -> "${p.times}\t${p.last}\t$u\t${p.ms}" }

/** Cuenta lo que se juega de verdad: suma lo que pasa de una imagen a la siguiente. Con el menú abierto o la consola dormida no hay imágenes, y ese hueco no cuenta. */
internal class Clock(@Volatile var total: Long = 0) {
    private var last = Long.MIN_VALUE
    private var noted = total
    /** [now] en milésimas. Dice si ya toca apuntarlo, por si la consola se apaga de golpe. */
    fun tick(now: Long): Boolean {
        if (last != Long.MIN_VALUE) (now - last).let { if (it in 1..GAP) total += it }
        last = now; if (total - noted < EACH) return false
        noted = total; return true
    }
    private companion object { const val GAP = 1000L; const val EACH = 60_000L }
}

/** Lo que hay que sumar por la partida que cuenta [k], si ya se había contado hasta [counted] y de ella [ms]; null si no hay nada nuevo. */
internal fun fresh(k: Mark, counted: Long, ms: Long): Played? = when {
    k.began <= 0 || k.began < counted -> null
    k.began > counted -> Played(1, k.began, k.ms)
    k.ms > ms -> Played(0, k.began, k.ms - ms)
    else -> null
}

/** Un tiempo de juego, dicho como se dice; null si no llega a un minuto. De las partidas de antes de la 0.25 no se sabe, así que nunca se dice que sea el total. */
internal fun spent(ms: Long): String? {
    val m = ms / 60_000; val h = m / 60
    return if (m < 1) null else if (h < 1) "$m min" else if (h >= 100 || m % 60 == 0L) "${number(h.toInt())} h" else "$h h ${m % 60} min"
}
