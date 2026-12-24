package app.cartucho

import android.app.backup.BackupAgent
import android.app.backup.FullBackupDataOutput
import java.io.File

/**
 * Lo que entra en la copia de seguridad que hace Android en la cuenta de Google o al pasar a otra consola. Android admite 25 MB: si hay más, no guarda nada.
 * Los emuladores pesan diez veces eso y se vuelven a descargar, así que se quedan fuera. De las partidas, primero las que hacen los propios juegos y luego las más pequeñas, hasta donde quepan.
 */
class Backup : BackupAgent() {
    override fun onFullBackup(data: FullBackupDataOutput) {
        val quota = data.quota; val all = kept(filesDir, File(dataDir, "shared_prefs"), if (quota <= 0) Long.MAX_VALUE else quota / 10 * 9)
        android.util.Log.i("Cartucho", "copia de Android: ${all.size} archivos, ${all.sumOf { it.length() } / 1000} KB de ${quota / 1000}"); all.forEach { fullBackupFile(it, data) }
    }
    override fun onBackup(a: android.os.ParcelFileDescriptor?, b: android.app.backup.BackupDataOutput?, c: android.os.ParcelFileDescriptor?) {}
    override fun onRestore(a: android.app.backup.BackupDataInput?, v: Int, s: android.os.ParcelFileDescriptor?) {}
}

/** Los archivos que caben en [room], por orden de lo que duele perderlos: ajustes de la app, de cada juego, partidas de los propios juegos y, por último, los huecos y la automática. */
internal fun kept(files: File, prefs: File, room: Long): List<File> {
    fun inside(f: File) = f.walk().filter { it.isFile && !it.name.endsWith(".tmp") }.sortedBy { it.length() }.toList()
    val saves = savesIn(files).map { it.second }.sortedBy { it.length() }; val own = saves.filter { !state(it.name) }.toSet(); var left = room
    return (inside(prefs) + inside(File(files, "ajustes")) + own + (saves - own)).filter { f -> (f.length() <= left).also { if (it) left -= f.length() } }
}
/** Una partida guardada por la app (un hueco, su foto o la automática), y no por el juego. */
private fun state(n: String) = n.endsWith(".auto") || n.endsWith(".png") || Regex(""".*\.\d""").matches(n)
