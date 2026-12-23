package app.cartucho

import android.os.Looper
import android.os.SystemClock

/**
 * Solo en la versión de pruebas: apunta en el registro cada vez que el hilo que dibuja se queda parado.
 * Se leen con «adb logcat -s Atasco». Una imagen dura 16 ms; a partir de 100 ms ya se nota.
 */
internal fun watchStalls(from: Long = 32) {
    var start = 0L
    Looper.getMainLooper().setMessageLogging { l ->
        if (l.startsWith(">>>>>")) start = SystemClock.uptimeMillis()
        else (SystemClock.uptimeMillis() - start).let { if (it >= from) android.util.Log.i("Atasco", "$it ms " + l.substringAfter(" to ").take(90)) }
    }
}
