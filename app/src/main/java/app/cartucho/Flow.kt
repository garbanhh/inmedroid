package app.cartucho

/** A qué velocidad llega una descarga, para decir cuánto falta. El wifi sube y baja, así que pesa más lo de hace un momento que lo del principio. */
class Stream {
    private var at = -1L
    private var had = 0L
    private var mean = 0.0
    /** Lo que llega por segundo; 0 si aún no se sabe. */
    val speed get() = mean.toLong()

    /** En el momento [now], en milésimas, han llegado ya [bytes]. Verdadero si con eso cambia la velocidad: como mucho, cada dos segundos. */
    @Synchronized fun add(now: Long, bytes: Long): Boolean {
        val d = now - at; if (at >= 0 && bytes >= had && d < STEP) return false
        // La primera vez, si se empieza otro archivo o tras un rato sin noticias, solo se apunta desde dónde se cuenta.
        val known = at >= 0 && bytes >= had && d < LOST
        if (known) { val v = (bytes - had) * 1000.0 / d; mean = if (mean == 0.0) v else mean * .7 + v * .3 }
        at = now; had = bytes; return known
    }
    @Synchronized fun clear() { at = -1; had = 0; mean = 0.0 }

    private companion object { const val STEP = 2000L; const val LOST = 30_000L }
}

/** Un rato, dicho sin segundos: una descarga no es tan exacta. */
fun span(seconds: Long): String {
    val m = (seconds + 59) / 60
    return if (m <= 1) "menos de 1 min" else if (m < 60) "$m min" else if (m < 48 * 60) "${m / 60} h" + (if (m % 60 > 0 && m < 600) " ${m % 60} min" else "") else "${m / 1440} días"
}
