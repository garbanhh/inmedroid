package app.cartucho

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.database.ContentObserver
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.provider.DocumentsContract
import android.system.Os
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class Net { OFF, IDLE, WIFI, OTHER }

class AppItem(val id: String, val name: String, val pkg: String, val system: Boolean, val icon: ImageBitmap)

/** Espacio libre y total donde están los juegos ([card] si es una tarjeta) y lo que queda en la consola. */
/** Si la tarjeta no se puede leer, lo que queda es -1. */
class Space(val card: Boolean, val free: Long, val total: Long, val inner: Long)

/** Lo que el launcher enseña y cambia de la propia consola: red, batería, volumen, brillo y apps. */
class Device(private val ctx: Context) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val wifi = ctx.getSystemService(WifiManager::class.java)
    private val conn = ctx.getSystemService(ConnectivityManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private val pm = ctx.packageManager

    var net by mutableStateOf(Net.IDLE); private set
    var online by mutableStateOf(false); private set
    /** Rayas del wifi, de 0 a 3. */
    var bars by mutableIntStateOf(0); private set
    var battery by mutableIntStateOf(0); private set
    var charging by mutableStateOf(false); private set
    var bluetooth by mutableStateOf(false); private set
    var airplane by mutableStateOf(false); private set
    var volume by mutableFloatStateOf(0f); private set
    var brightness by mutableFloatStateOf(0f); private set
    var isHome by mutableStateOf(false); private set
    var free by mutableStateOf(""); private set

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action == Intent.ACTION_BATTERY_CHANGED) {
                battery = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            } else if (net == Net.OFF || net == Net.IDLE) net = idle()
        }
    }
    private val network = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) {
            main.post {
                net = if (c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) Net.WIFI else Net.OTHER
                online = c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                bars = signal(c)
            }
        }
        override fun onLost(n: Network) { main.post { net = idle(); online = false } }
    }
    private val settings = object : ContentObserver(main) { override fun onChange(self: Boolean) = read() }

    private fun idle() = if (wifi.isWifiEnabled) Net.IDLE else Net.OFF

    @Suppress("DEPRECATION") private fun signal(c: NetworkCapabilities): Int {
        val rssi = if (Build.VERSION.SDK_INT >= 29) c.signalStrength else wifi.connectionInfo.rssi
        return if (rssi == Int.MIN_VALUE) 3 else WifiManager.calculateSignalLevel(rssi, 4)
    }

    fun start() {
        ctx.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply { addAction(WifiManager.WIFI_STATE_CHANGED_ACTION) })
        net = idle(); online = false
        conn.registerDefaultNetworkCallback(network)
        ctx.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, settings)
        ctx.contentResolver.registerContentObserver(Settings.Global.CONTENT_URI, true, settings)
        read()
    }

    fun stop() {
        ctx.unregisterReceiver(receiver); conn.unregisterNetworkCallback(network); ctx.contentResolver.unregisterContentObserver(settings)
    }

    fun read() {
        val r = ctx.contentResolver
        bluetooth = Settings.Global.getInt(r, Settings.Global.BLUETOOTH_ON, 0) != 0
        airplane = Settings.Global.getInt(r, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC) / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1).toFloat()
        brightness = sqrt(Settings.System.getInt(r, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f).coerceIn(0f, 1f)
        isHome = if (Build.VERSION.SDK_INT >= 29) ctx.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
            else pm.resolveActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0)?.activityInfo?.packageName == ctx.packageName
        free = runCatching { StatFs(Environment.getDataDirectory().path).availableBytes / 1e9 }.getOrNull()?.let { "%.1f GB libres".format(java.util.Locale.forLanguageTag("es"), it) } ?: ""
    }

    /** Lo que queda donde están los juegos y, si es una tarjeta, también en la memoria de la consola. */
    fun space(tree: String?): Space? {
        fun at(p: String) = runCatching { StatFs(p) }.getOrNull()?.takeIf { it.totalBytes > 0 }
        val inner = at(Environment.getDataDirectory().path) ?: return null
        val uri = tree?.let { Uri.parse(it) }
        val doc = uri?.let { runCatching { DocumentsContract.getTreeDocumentId(it) }.getOrNull() }
        if (uri?.authority != "com.android.externalstorage.documents" || doc == null || doc.startsWith("primary:") || doc.startsWith("home:"))
            return Space(false, inner.availableBytes, inner.totalBytes, inner.availableBytes)
        // Android no deja mirar la tarjeta por su ruta: solo a través de la carpeta que se eligió.
        val card = runCatching {
            ctx.contentResolver.openFileDescriptor(DocumentsContract.buildDocumentUriUsingTree(uri, doc), "r")!!.use { Os.fstatvfs(it.fileDescriptor) }
        }.getOrNull()?.takeIf { it.f_blocks > 0 }
        return Space(true, card?.let { it.f_bavail * it.f_frsize } ?: -1, card?.let { it.f_blocks * it.f_frsize } ?: 0, inner.availableBytes)
    }

    fun changeVolume(v: Float) {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        // En "No molestar" Android puede negarse a cambiarlo.
        runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, (v.coerceIn(0f, 1f) * max).roundToInt(), 0) }; read()
    }
    fun stepVolume(d: Int) = changeVolume(volume + d * maxOf(.1f, 1f / audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)))

    val canDim get() = Settings.System.canWrite(ctx)
    fun changeBrightness(v: Float) {
        // Nunca del todo a cero, para no dejar la pantalla negra. El ojo no percibe el brillo de forma lineal: de ahí el cuadrado.
        val x = v.coerceIn(.1f, 1f)
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, (x * x * 255).roundToInt().coerceIn(1, 255)); read()
    }

    fun click() = audio.playSoundEffect(AudioManager.FX_KEY_CLICK, .35f)

    val netText get() = when (net) {
        Net.OFF -> "Apagado"
        Net.IDLE -> "Sin conectar"
        Net.WIFI -> if (online) "Conectado" else "Sin internet"
        Net.OTHER -> "Conectado sin wifi"
    }

    // ---- Apps ----

    /** Apps que se pueden abrir. Aprovecha los iconos de [old] para no volver a cargarlos. */
    fun loadApps(old: List<AppItem>): List<AppItem> {
        val known = old.associateBy { it.id }
        return pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .filter { it.activityInfo.packageName != ctx.packageName }
            .mapNotNull { r ->
                val a = r.activityInfo; val id = "a:" + ComponentName(a.packageName, a.name).flattenToString()
                known[id] ?: runCatching {
                    AppItem(id, r.loadLabel(pm).toString(), a.packageName, a.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0, r.loadIcon(pm).toBitmap(144, 144).asImageBitmap())
                }.getOrNull()
            }.distinctBy { it.id }
    }

    fun openIntent(a: AppItem): Intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName.unflattenFromString(a.id.drop(2))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    fun infoIntent(pkg: String) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
    fun removeIntent(pkg: String) = Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
    fun dimPermission() = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName))
    fun wifiIntent() = Intent(if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS)
    /** Pregunta de Android para ser la pantalla principal; si ya lo es, abre la lista para cambiarla. */
    fun homeIntent() = if (Build.VERSION.SDK_INT >= 29 && !isHome) ctx.getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_HOME)
        else Intent(Settings.ACTION_HOME_SETTINGS)
}
