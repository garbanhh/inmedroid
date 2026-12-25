package app.cartucho

import android.os.ParcelFileDescriptor

/** Deja que un emulador lea el juego donde está, sin copiarlo, y arregla la pantalla negra de algunos. Ver cpp/puente.c. */
object Puente {
    @Volatile private var open: List<() -> ParcelFileDescriptor?> = emptyList()

    /** Hay que llamarlo antes de cargar el emulador. */
    fun ready(): Boolean { System.loadLibrary("libretrodroid"); return prepare() == 3 }

    /** [files]: archivos huecos que verá el emulador y cómo abrir los de verdad. [old]: hay que arreglarle los .chd antiguos. Hay que llamarlo con el emulador ya cargado. */
    fun attach(core: String, files: Map<String, () -> ParcelFileDescriptor?>, old: Boolean): Boolean {
        open = files.values.toList()
        return attach(core, files.keys.toTypedArray(), System.getProperty("java.io.tmpdir") ?: "", old) > 0
    }

    /** Para el juego en la imagen que tiene, o deja que siga. */
    @JvmStatic external fun still(on: Boolean)
    /** Con el juego parado, corre todo lo que puede: [count] imágenes, o las que dé tiempo en [limit] segundos. */
    @JvmStatic external fun race(count: Int, limit: Float)
    /** El resultado de la carrera: las imágenes por segundo del juego, los segundos de sonido que ha hecho y lo que ha tardado cada imagen. Nada, si no ha terminado. */
    @JvmStatic external fun times(): FloatArray?
    /** Jugando: vueltas del juego, tiempo de verdad (décimas de milisegundo), ritmo del juego por mil, imágenes nuevas, las que no se han llegado a ver, muestras de sonido y cuántas hay en un segundo. */
    @JvmStatic external fun pulse(): IntArray

    /** El ancho y el alto de la imagen del juego y los milisegundos que se han visto las últimas [count] imágenes, como mucho 240. */
    @JvmStatic external fun view(count: Int): FloatArray

    /** Devuelve a Android la memoria que ya no se usa. Sin esto se la queda la app por si la vuelve a necesitar. */
    @JvmStatic external fun trim()
    @JvmStatic private external fun prepare(): Int
    @JvmStatic private external fun attach(core: String, paths: Array<String>, tmp: String, old: Boolean): Int
    /** Lo llama puente.c cada vez que el emulador abre uno de los archivos. */
    @JvmStatic @Suppress("unused") private fun open(i: Int): Int = runCatching { open[i]()?.detachFd() }.getOrNull() ?: -1

    init { System.loadLibrary("puente") }
}
