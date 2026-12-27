package app.cartucho

import android.os.ParcelFileDescriptor

/** Deja que un emulador lea el juego donde está, sin copiarlo, y arregla la pantalla negra de algunos. Ver cpp/puente.c. */
object Puente {
    @Volatile private var open: List<() -> ParcelFileDescriptor?> = emptyList()

    /** Hay que llamarlo antes de cargar el emulador. */
    fun ready(): Boolean { System.loadLibrary("libretrodroid"); return prepare() == 4 }

    /** [files]: archivos huecos que verá el emulador y cómo abrir los de verdad. [old]: hay que arreglarle los .chd antiguos. Hay que llamarlo con el emulador ya cargado. */
    fun attach(core: String, files: Map<String, () -> ParcelFileDescriptor?>, old: Boolean): Boolean {
        open = files.values.toList()
        return attach(core, files.keys.toTypedArray(), System.getProperty("java.io.tmpdir") ?: "", old) > 0
    }

    /** Para el juego en la imagen que tiene, o deja que siga. */
    @JvmStatic external fun still(on: Boolean)
    /** Las veces que va más deprisa de lo normal. De las que da entre una imagen de la pantalla y la siguiente, solo se dibuja la última. */
    @JvmStatic external fun fast(times: Int)
    /** Con el juego parado, corre todo lo que puede: [count] imágenes, o las que dé tiempo en [limit] segundos. De cada [blind] más una, solo se dibuja la última. */
    @JvmStatic external fun race(count: Int, limit: Float, blind: Int)
    /** El resultado de la carrera: las imágenes por segundo del juego, los segundos de sonido que ha hecho y lo que ha tardado cada imagen. Nada, si no ha terminado. */
    @JvmStatic external fun times(): FloatArray?
    /** Jugando: vueltas del juego, tiempo de verdad (décimas de milisegundo), ritmo del juego por mil, imágenes nuevas, las que no se han llegado a ver, muestras de sonido y cuántas hay en un segundo. */
    @JvmStatic external fun pulse(): IntArray

    /** El ancho y el alto de la imagen del juego y los milisegundos que se han visto las últimas [count] imágenes, como mucho 240. */
    @JvmStatic external fun view(count: Int): FloatArray

    /** Aprieta o suelta una tecla del ordenador que se imita. [code] es el número que le da Libretro, y [last] dice que acompaña a otras, como Shift, y se suelta la última. */
    @JvmStatic external fun key(code: Int, down: Boolean, last: Boolean)

    /** El ratón de los ordenadores que lo llevaban, con la palanca derecha: los puntos por imagen que se mueve a tope. Con 0, no hay ratón. */
    @JvmStatic external fun mouse(speed: Int)

    /** Si el emulador puede pedir que se corra mientras carga un disco o una cinta. Hay que decirlo antes de cargarlo. */
    @JvmStatic external fun rush(may: Boolean)

    /** Devuelve a Android la memoria que ya no se usa. Sin esto se la queda la app por si la vuelve a necesitar. */
    @JvmStatic external fun trim()
    @JvmStatic private external fun prepare(): Int
    @JvmStatic private external fun attach(core: String, paths: Array<String>, tmp: String, old: Boolean): Int
    /** Lo llama puente.c cada vez que el emulador abre uno de los archivos. */
    @JvmStatic @Suppress("unused") private fun open(i: Int): Int = runCatching { open[i]()?.detachFd() }.getOrNull() ?: -1

    init { System.loadLibrary("puente") }
}
