package app.cartucho

import android.content.Context
import java.io.File

/**
 * Los archivos que la app ha empezado a escribir en la carpeta de juegos y aún no ha acabado, por su identificador.
 * Que un archivo termine en «[COMING]» no dice de quién es: al limpiar solo se borra lo que está apuntado aquí. Ver D12.
 */
internal class Drafts(private val file: File) {
    private val ids = LinkedHashSet(runCatching { file.readLines() }.getOrDefault(emptyList()).filter { it.isNotEmpty() })
    @Synchronized fun add(id: String) { if (ids.add(id)) save() }
    /** Ya está acabado, o ya no está. */
    @Synchronized fun done(id: String) { if (ids.remove(id)) save() }
    @Synchronized operator fun contains(id: String) = id in ids
    /** Si no se puede apuntar, lo peor que pasa es que un resto se quede ahí. */
    private fun save() { runCatching { val t = File(file.path + ".tmp"); t.writeText(ids.joinToString("") { "$it\n" }); t.renameTo(file) } }

    companion object {
        @Volatile private var one: Drafts? = null
        fun of(ctx: Context) = one ?: synchronized(this) { one ?: Drafts(File(ctx.filesDir, "a-medias.txt")).also { one = it } }
    }
}
