package app.cartucho

import android.os.ParcelFileDescriptor

/** Deja que un emulador lea el juego donde está, sin copiarlo, y arregla la pantalla negra de algunos. Ver cpp/puente.c. */
object Puente {
    @Volatile private var open: List<() -> ParcelFileDescriptor?> = emptyList()

    /** Hay que llamarlo antes de cargar el emulador. */
    fun ready(): Boolean { System.loadLibrary("libretrodroid"); return prepare() == 3 }

    /** [files]: archivos huecos que verá el emulador y cómo abrir los de verdad. Hay que llamarlo con el emulador ya cargado. */
    fun attach(core: String, files: Map<String, () -> ParcelFileDescriptor?>): Boolean {
        open = files.values.toList()
        return attach(core, files.keys.toTypedArray()) > 0
    }

    /** Devuelve a Android la memoria que ya no se usa. Sin esto se la queda la app por si la vuelve a necesitar. */
    @JvmStatic external fun trim()
    @JvmStatic private external fun prepare(): Int
    @JvmStatic private external fun attach(core: String, paths: Array<String>): Int
    /** Lo llama puente.c cada vez que el emulador abre uno de los archivos. */
    @JvmStatic @Suppress("unused") private fun open(i: Int): Int = runCatching { open[i]()?.detachFd() }.getOrNull() ?: -1

    init { System.loadLibrary("puente") }
}
