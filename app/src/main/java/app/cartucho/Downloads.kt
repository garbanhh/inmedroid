package app.cartucho

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager

/** Le dice a Android que hay una descarga en marcha, para que no la pare al apagar la pantalla o abrir un juego. */
class Downloads : Service() {
    private var awake: PowerManager.WakeLock? = null
    override fun onBind(i: Intent?) = null

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel("descargas", "Descargas", NotificationManager.IMPORTANCE_LOW))
        val n = Notification.Builder(this, "descargas").setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle("Descargando juegos").setOngoing(true).build()
        try { if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC) else startForeground(1, n) } catch (e: RuntimeException) { android.util.Log.w("Cartucho", "servicio: $e") }
        one = this
        if (!busy) stopSelf()
        else if (awake == null) awake = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "inmedroid:descargas").apply { setReferenceCounted(false); acquire(6 * 3_600_000L) }
        return START_NOT_STICKY
    }
    /** Android solo deja unas horas al día: la descarga sigue mientras la app esté a la vista. */
    override fun onTimeout(id: Int, type: Int) = stopSelf()
    override fun onDestroy() { awake?.release(); awake = null; one = null }

    companion object {
        private var busy = false
        private var one: Downloads? = null
        fun start(ctx: Context) { busy = true; runCatching { ctx.startForegroundService(Intent(ctx, Downloads::class.java)) }.onFailure { android.util.Log.w("Cartucho", "servicio: $it") } }
        /** Si aún está arrancando se para él solo: Android no perdona que se pare antes de tiempo. */
        fun stop() { busy = false; one?.stopSelf() }
    }
}
