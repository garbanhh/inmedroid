package app.cartucho

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.PixelCopy
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import com.swordfish.libretrodroid.GLRetroView
import com.swordfish.libretrodroid.GLRetroViewData
import com.swordfish.libretrodroid.ShaderConfig
import com.swordfish.libretrodroid.Variable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.sign

/**
 * Ejecuta un juego con su núcleo. Va en un proceso aparte (":game"): si un núcleo falla, no arrastra al launcher.
 * [marker] le cuenta al launcher cómo ha acabado la partida.
 */
class PlayActivity : ComponentActivity() {
    private class Owner : LifecycleOwner { val reg = LifecycleRegistry(this); override val lifecycle: Lifecycle get() = reg }

    lateinit var console: Console; private set
    lateinit var title: String; private set
    /** Núcleo principal de la consola y el que se está usando ahora, que puede ser el de respaldo. */
    private lateinit var main: Core
    var core by mutableStateOf(Core("", 1f)); private set
    private lateinit var base: File
    private lateinit var loaded: Loaded
    private val rightKey get() = "right_${console.id}_" + intent.getStringExtra("file")
    private val altKey get() = "alt_${console.id}_" + intent.getStringExtra("file")
    private lateinit var root: FrameLayout
    private var game: GLRetroView? = null
    private var owner = Owner()
    /** Cómo se colocan las pantallas, igual en todos los juegos de la consola; o, en Wii, con qué mando se juega, que depende del juego. */
    private val screensKey get() = when (console.id) { "nds" -> "screens"; "gc" -> "pad_" + intent.getStringExtra("file"); else -> "screens_" + console.id }
    private var wii by mutableStateOf(false)
    private val prefs by lazy { getSharedPreferences("partida", Context.MODE_PRIVATE) }

    // ---- Lo que enseña la interfaz ----
    var progress by mutableStateOf<Float?>(0f); private set
    var error by mutableStateOf(""); private set
    var menu by mutableStateOf(false); private set
    var sel by mutableIntStateOf(0); private set
    var slot by mutableIntStateOf(1); private set
    var speed by mutableIntStateOf(1); private set
    var filter by mutableIntStateOf(0); private set
    var fill by mutableStateOf(false); private set
    var swap by mutableStateOf(false); private set
    /** Definición de la imagen: 0 es la original, 1 el doble y 2 el triple. */
    var sharp by mutableIntStateOf(0); private set
    /** Cómo se colocan las dos pantallas de la DS o la 3DS (posición en [Core.layout]). */
    var screens by mutableIntStateOf(0); private set
    /** Lo que hace la palanca derecha (posición en [Core.right]). En cada juego puede ser distinto. */
    var right by mutableIntStateOf(0); private set
    val aim get() = core.right[right % core.right.size]
    /** Discos del juego, el que está puesto y el que se ha elegido en el menú (desde 0). */
    var discs by mutableIntStateOf(0); private set
    var inserted by mutableIntStateOf(0); private set
    var disc by mutableIntStateOf(0); private set
    var toast by mutableStateOf(""); private set
    /** Cambia al guardar, para volver a leer las miniaturas. */
    var saves by mutableIntStateOf(0); private set
    val items get() = if (error.isNotEmpty()) listOf("exit") else listOfNotNull("resume", "save", "load", "disc".takeIf { discs > 1 }, "speed", "filter", "fill".takeIf { core.ratio > 0 }, "screens".takeIf { core.layout != null && (console.id != "gc" || wii) }, "sharp".takeIf { core.sharp != null }, "right".takeIf { core.right.size > 1 }, "emu".takeIf { main.alt != null }, "swap", "reset", "exit")

    private var frames = 0
    private var state: ByteArray? = null
    private var shot: Bitmap? = null
    private var sram: ByteArray? = null
    private var resumed = false
    private var toastJob: Job? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        console = CONSOLES.first { it.id == intent.getStringExtra("console") }; main = CORES.getValue(console.id)
        title = intent.getStringExtra("title")!!; val file = intent.getStringExtra("file")!!
        use(if (prefs.getBoolean(altKey, false)) main.alt ?: main else main)
        filter = prefs.getInt("filter_${console.id}", if (core.link || console.id == "n64" || console.id == "ps1") 1 else 0)
        fill = prefs.getBoolean("fill_${console.id}", false) && core.ratio > 0; swap = prefs.getBoolean("swap", false)
        // La PSP se ve muy borrosa con su definición original, y el doble lo mueve cualquier consola.
        sharp = prefs.getInt("sharp_${console.id}", if (console.id == "psp") 1 else 0)
        screens = prefs.getInt(screensKey, if (console.id == "gc" || resources.displayMetrics.run { widthPixels > heightPixels * 1.5f }) 0 else 1)
        right = prefs.getInt(rightKey, 0)
        slot = (1..SLOTS).maxByOrNull { slotFile(it).lastModified() } ?: 1
        marker(this).writeText("jugando")
        root = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()); isFocusableInTouchMode = true; defaultFocusHighlightEnabled = false }
        root.addView(ComposeView(this).apply { setContent { PlayUi(this@PlayActivity) } }, MATCH_PARENT, MATCH_PARENT)
        setContentView(root); fullScreen()
        onBackPressedDispatcher.addCallback(this) { toggleMenu() }
        if (!available(core)) return fail(noEmulator(console))
        lifecycleScope.launch {
            try {
                val g = withContext(Dispatchers.IO) { Loader(this@PlayActivity, console, core, Uri.parse(intent.getStringExtra("uri")), file) { progress = it }.load() }
                progress = null; loaded = g; start(g)
            } catch (e: Problem) { fail(e.message!!) } catch (e: Exception) { android.util.Log.e("Cartucho", "carga", e); fail("No se puede leer el juego. ¿Está puesta la tarjeta?") }
        }
    }

    /** Cada núcleo guarda las partidas a su manera, así que cada uno tiene las suyas. */
    private fun use(c: Core) {
        core = c; val name = intent.getStringExtra("file")!!.substringBeforeLast('.')
        base = File(File(filesDir, "saves/${console.id}").apply { mkdirs() }, if (c === main) name else "$name.${c.lib}")
    }

    /** Vuelve a abrir el juego con el otro núcleo. */
    private fun switchCore() {
        val other = if (core === main) main.alt ?: return else main
        if (!Cores(this).has(other)) return say("${other.name} no está instalado. Actualiza el emulador en Ajustes")
        val v = game; game = null; owner.reg.currentState = Lifecycle.State.STARTED
        if (v != null) root.removeView(v); owner.reg.currentState = Lifecycle.State.DESTROYED; owner = Owner()
        discs = 0; inserted = 0; frames = 0; state = null; shot = null; sram = null; menu = false; error = ""; speed = 1
        use(other); prefs.edit { putBoolean(altKey, other !== main) }
        slot = (1..SLOTS).maxByOrNull { slotFile(it).lastModified() } ?: 1; saves++
        say("Abriendo con ${other.name}…"); start(loaded)
    }

    /** FinalBurn Neo no falla cuando le faltan archivos: dibuja un aviso en inglés, gris con una barra azul. */
    private fun checkArcade() {
        val v = game ?: return; val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        runCatching { PixelCopy.request(v, b, { r ->
            val w = minOf(b.width, b.height * 4 / 3); fun near(x: Int, y: Int, c: Int) = b.getPixel(x, y).let { p -> listOf(16, 8, 0).all { abs((p shr it and 255) - (c shr it and 255)) < 20 } }
            if (r == PixelCopy.SUCCESS && game === v && near(b.width / 2, b.height / 2, 0xF0F0F0) && near(b.width / 2 - w / 3, b.height * 9 / 10, 0xF0F0F0) && near(b.width / 2 + w / 3, b.height / 100, 0x0000FF)) switchCore()
        }, Handler(Looper.getMainLooper())) }
    }

    private fun fail(t: String) { error = t; sel = 0; marker(this).writeText("bien") }

    /** Nombre del juego una vez descomprimido. */
    private var inner = ""

    private fun start(g: Loaded) {
        if (core.gl > getSystemService(android.app.ActivityManager::class.java).deviceConfigurationInfo.reqGlEsVersion)
            return fail("Los juegos de ${console.name} necesitan una gráfica con OpenGL ES ${core.gl shr 16}.${core.gl and 0xffff}, y la de esta consola es más antigua.")
        inner = g.path.orEmpty()
        val data = GLRetroViewData(this).apply {
            coreFilePath = Cores(this@PlayActivity).file(core).path
            if (g.path != null) gameFilePath = g.path else gameVirtualFiles = g.files
            systemDirectory = system(this@PlayActivity).path; savesDirectory = base.parent!!
            // Para probar ajustes de un núcleo sin recompilar; solo en versiones de desarrollo.
            val test = intent.getStringExtra("ajustes").orEmpty().takeIf { applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0 }.orEmpty().split(';').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
            variables = (core.options + test + listOfNotNull(core.layout?.let { (k, l) -> k to l[screens % l.size].second }, core.sharp?.let { (k, l) -> k to l[sharp] })).map { Variable(it.key, it.value) }.toTypedArray()
            saveRAMState = File("$base.srm").takeIf { it.length() > 0 }?.readBytes()?.also { sram = it }
            shader = shaderOf(filter); preferLowLatencyAudio = !core.link // Las consolas pesadas necesitan más margen para que el sonido no se corte.
        }
        if (!Puente.ready()) android.util.Log.w("Cartucho", "puente")
        val v = GLRetroView(this, data); game = v
        owner.reg.addObserver(v)
        lifecycleScope.launch { v.getGLRetroErrors().collect { code -> if (game === v) { android.util.Log.e("Cartucho", "error $code"); if (core !== main) prefs.edit { remove(altKey) }; if (error.isEmpty()) fail(explain(code)) } } }
        lifecycleScope.launch { v.getGLRetroEvents().collect { if (game === v && it is GLRetroView.GLRetroEvents.FrameRendered) frame() } }
        root.addView(v, 0, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER)); stretch()
        owner.reg.currentState = Lifecycle.State.CREATED
        // El núcleo ya está cargado, pero aún no ha abierto el juego: es el momento de tender el puente.
        if (core.link && !Puente.attach(core.lib + ".so", g.links)) return fail("${console.emulator} no puede leer el juego en esta consola. Prueba a actualizarlo en Ajustes → Emuladores.")
        run()
    }

    private fun explain(code: Int) = when {
        code == GLRetroView.ERROR_LOAD_LIBRARY -> "${console.emulator} no arranca en esta consola. Prueba a actualizarlo en Ajustes → Emuladores."
        code == GLRetroView.ERROR_GL_NOT_COMPATIBLE -> "La gráfica de esta consola no puede con ${console.name}."
        console.id == "arcade" -> "A este juego le falta algún archivo. Los de Arcade tienen que ser de la versión de FinalBurn Neo, y algunos necesitan también el juego original o su BIOS (por ejemplo, neogeo.zip) en la misma carpeta."
        inner.endsWith(".fds", true) -> "Los juegos de disco de Famicom necesitan el archivo disksys.rom. Crea una carpeta llamada BIOS junto a las de tus juegos y cópialo ahí."
        else -> "${console.emulator} no reconoce este archivo. Puede estar incompleto o dañado."
    }

    /** El juego solo corre con la pantalla delante y sin el menú abierto. */
    private fun run() {
        if (game == null) return
        val on = resumed && !menu && error.isEmpty(); if (on) state = null // Puede ocupar 160 MB, y al seguir jugando ya no vale.
        owner.reg.currentState = if (on) Lifecycle.State.RESUMED else Lifecycle.State.STARTED
    }

    private fun frame() {
        frames++
        val v = game ?: return
        if (frames == 5 && intent.hasExtra("ajustes")) { v.getVariables().forEach { android.util.Log.i("Ajustes", "${it.key} = ${it.value} | ${it.description}") }; v.getControllers().forEachIndexed { p, l -> android.util.Log.i("Ajustes", "mando $p: " + l.joinToString { "${it.id} ${it.description}" }) } }
        if (frames == 1 && console.id == "gc") wii = v.getControllers().any { l -> l.any { it.description?.contains("wiimote", true) == true } }
        if (frames == 1) { plugged.clear(); plug(0) }
        if (frames == 1 && core.pad.isNotEmpty()) runCatching {
            v.getControllers().forEachIndexed { port, l -> l.find { it.description?.contains(core.pad, true) == true }?.let { v.setControllerType(port, it.id) } }
        }
        if (frames == WARM) {
            discs = runCatching { v.getAvailableDisks() }.getOrDefault(0); inserted = runCatching { v.getCurrentDisk() }.getOrDefault(0)
            resumeAuto()
        }
        if (frames == 30 && core.lib == "fbneo") checkArcade()
        if (frames == WARM + 180) trying().delete()
        if (frames % 900 == 0) keepSram()
    }

    // ---- Guardar y cargar ----

    private fun slotFile(n: Int) = File("$base.$n")
    private fun trying() = File("$base.probando")
    fun picture(n: Int): Bitmap? = File("$base.$n.png").takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    fun savedAt(n: Int) = slotFile(n).lastModified()

    /** Escribe la partida sin parar la pantalla. */
    private var writer: Thread? = null

    private fun keepSram() {
        val b = runCatching { game?.serializeSRAM() }.getOrNull() ?: return
        if (b.isNotEmpty() && !b.contentEquals(sram)) { sram = b; writeState(File("$base.srm"), b) }
    }

    private fun discKey(n: String) = "disc_${console.id}/${base.name}.$n"
    private fun keepDisc(n: String) { if (discs > 1) prefs.edit { putInt(discKey(n), inserted) } }
    private fun insert(i: Int) { if (discs > 1 && i != inserted && i in 0 until discs) { game?.changeDisk(i); inserted = i } }

    /** Sigue donde se dejó. Si la última vez el juego se cerró al hacerlo, empieza de cero. */
    private fun resumeAuto() {
        val f = File("$base.auto"); if (!f.exists()) return
        // Que se cerrara la otra vez pudo ser casualidad (la batería, por ejemplo): se prueba dos veces, y la partida no se borra.
        val tries = trying().takeIf { it.exists() }?.readText()?.length ?: 0
        if (tries >= 2) {
            trying().delete(); val free = (1..SLOTS).firstOrNull { !slotFile(it).exists() }
            if (free == null || !f.renameTo(slotFile(free))) return say("Empieza desde el principio: no se pudo recuperar la última partida")
            prefs.edit { putInt(discKey("$free"), prefs.getInt(discKey("auto"), 0)) }; saves++
            return say("La última partida no se pudo abrir. Está en el hueco $free")
        }
        trying().writeText("x".repeat(tries + 1)); insert(prefs.getInt(discKey("auto"), inserted))
        if (runCatching { game!!.unserializeState(readState(f)) }.getOrDefault(false)) say("Sigues donde lo dejaste") else trying().delete()
    }

    private fun capture() {
        val v = game ?: return
        if (frames < WARM) return
        state = runCatching { v.serializeState() }.getOrNull()?.takeIf { it.isNotEmpty() }; keepSram()
    }

    private fun writePicture(n: String) = shot?.let { s -> runCatching { File("$base.$n.png").outputStream().use { s.compress(Bitmap.CompressFormat.PNG, 90, it) } } }

    private fun saveSlot() {
        val s = state ?: return say("Este juego no deja guardar en este momento")
        val n = slot; val f = slotFile(n); writer?.join(); say("Guardando…"); keepDisc("$n")
        val t = kotlin.concurrent.thread { runCatching { writeState(f, s); writePicture("$n") } }; writer = t
        lifecycleScope.launch { withContext(Dispatchers.IO) { t.join() }; saves++; say("Partida guardada en el hueco $n") }
    }

    private fun loadSlot() {
        val f = slotFile(slot); if (!f.exists()) return say("El hueco $slot está vacío")
        writer?.join(); val d = prefs.getInt(discKey("$slot"), inserted)
        playing {
            insert(d)
            say(if (runCatching { game!!.unserializeState(readState(f)) }.getOrDefault(false)) "Partida cargada" else "No se ha podido cargar esta partida")
        }
    }

    /** Cierra el menú y espera a que el juego vuelva a moverse, que es cuando se le puede cambiar algo. */
    private fun playing(f: () -> Unit) { menu = false; run(); val at = frames; lifecycleScope.launch { while (frames < at + 2) delay(16); f() } }

    // ---- Menú ----

    fun toggleMenu() { if (error.isNotEmpty()) return exit(); if (menu) { menu = false; run() } else openMenu() }

    private fun openMenu() {
        val v = game; if (v == null || frames < WARM || menu) { if (v == null) exit(); return }
        release(); capture()
        val w = 480; val small = Bitmap.createBitmap(w, (w * v.height / v.width).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        sel = 0; disc = inserted; menu = true
        runCatching { PixelCopy.request(v, small, { r -> if (r == PixelCopy.SUCCESS) shot = small; run() }, Handler(Looper.getMainLooper())) }.onFailure { run() }
    }

    fun choose(i: Int) { sel = i; act(items[i]) }

    private fun act(id: String) { when (id) {
        "resume" -> toggleMenu()
        "save" -> saveSlot()
        "load" -> loadSlot()
        "disc" -> if (disc == inserted) say("Elige otro disco con ◀ ▶") else { val i = disc; playing { insert(i); say("Disco ${i + 1} puesto") } }
        "reset" -> { menu = false; run(); game?.reset(); say("Empieza desde el principio") }
        "exit" -> exit()
        else -> change(id, 1)
    } }

    private fun change(id: String, d: Int) {
        when (id) {
            "save", "load" -> slot = (slot - 1 + d + SLOTS) % SLOTS + 1
            "disc" -> disc = (disc + d + discs) % discs
            "speed" -> { speed = (speed - 1 + d + 3) % 3 + 1; game?.frameSpeed = speed }
            "filter" -> { filter = (filter + d + FILTERS.size) % FILTERS.size; game?.shader = shaderOf(filter); prefs.edit { putInt("filter_${console.id}", filter) } }
            "fill" -> { fill = !fill; stretch(); prefs.edit { putBoolean("fill_${console.id}", fill) } }
            "screens" -> core.layout?.let { (k, l) -> screens = (screens + d + l.size) % l.size; game?.updateVariables(Variable(k, l[screens].second)); prefs.edit { putInt(screensKey, screens) } }
            "sharp" -> core.sharp?.let { (k, l) -> sharp = (sharp + d + l.size) % l.size; game?.updateVariables(Variable(k, l[sharp])); prefs.edit { putInt("sharp_${console.id}", sharp) } }
            "right" -> { right = (right + d + core.right.size) % core.right.size; prefs.edit { putInt(rightKey, right) } }
            "emu" -> switchCore()
            "swap" -> { swap = !swap; prefs.edit { putBoolean("swap", swap) } }
        }
    }

    /** Llenar la pantalla: el juego se dibuja con su forma original y Android lo estira al mostrarlo. */
    private fun stretch() { val v = game ?: return; root.post {
        if (fill && root.height > 0) v.holder.setFixedSize((root.height * core.ratio).toInt(), root.height) else v.holder.setSizeFromLayout()
    } }

    private fun exit() { finish() }

    fun say(t: String) { toastJob?.cancel(); toast = t; toastJob = lifecycleScope.launch { delay(2400); toast = "" } }

    // ---- Botones ----

    /** Botones apretados en cada jugador. */
    private val held = LinkedHashSet<Pair<Int, Int>>()
    private val pads by lazy { Pads(console.id in Pads.ALONE) }

    private fun key(code: Int, down: Boolean, port: Int) {
        if (down) { held += port to code; plug(port) } else held -= port to code
        var k = code
        if (swap) k = SWAP[k] ?: k
        send(core.map[k] ?: k, down, port, 1)
    }

    private val presses = Presses()
    /** Aprieta o suelta un botón del emulador. [from]: 1 si es el botón de verdad y 2 si es la palanca derecha. */
    private fun send(k: Int, down: Boolean, port: Int, from: Int) { presses.set(port, k, from, down)?.let { game?.sendKeyEvent(if (it) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, k, port) } }

    /** La palanca derecha de cada jugador, cuando hace de botones. */
    private val sticks = Array(Pads.MAX) { Stick() }
    /** Aprieta los botones hacia los que apunta. No pasan por «Botones A/B y X/Y»: arriba es siempre el de arriba. */
    private fun aim(s: Stick, port: Int) { for ((k, on) in listOf(KeyEvent.KEYCODE_BUTTON_X to (s.y < 0), KeyEvent.KEYCODE_BUTTON_B to (s.y > 0), KeyEvent.KEYCODE_BUTTON_Y to (s.x < 0), KeyEvent.KEYCODE_BUTTON_A to (s.x > 0))) send(k, on, port, 2) }

    private val axes = HashMap<Int, Pair<Int, Int>>()
    private fun axesOf(d: InputDevice?) = if (d == null) MotionEvent.AXIS_Z to MotionEvent.AXIS_RZ else axes.getOrPut(d.id) { rightAxes { d.getMotionRange(it, InputDevice.SOURCE_JOYSTICK) != null } }

    /** Los teclados y botones sueltos (número 0) son siempre del jugador 1; los mandos, según [Pads]. */
    private fun port(e: android.view.InputEvent, press: Boolean) = e.device.let { d ->
        if (d == null || d.controllerNumber == 0) 0 else pads.port(if (android.os.Build.VERSION.SDK_INT >= 29 && !d.isExternal) Pads.BUILT_IN else d.descriptor, press)
    }

    private val plugged = HashSet<Int>()

    /** Conecta el mando de un jugador en los emuladores que lo piden. El tipo 1 es el mando normal; el de Wii lo decide el ajuste del menú. */
    private fun plug(port: Int) { val v = game ?: return; if (core.plug && frames > 0 && plugged.add(port)) v.queueEvent { v.setControllerType(port, 1) } }

    /** Suelta todo antes de abrir el menú: lo que se suelte con él abierto ya no llega al juego. */
    private fun release() {
        held.toList().forEach { (p, k) -> key(k, false, p) }
        sticks.forEachIndexed { p, s -> s.move(0f, 0f); aim(s, p) }
        val v = game ?: return
        for (p in 0 until Pads.MAX) for (s in listOf(GLRetroView.MOTION_SOURCE_DPAD, GLRetroView.MOTION_SOURCE_ANALOG_LEFT, GLRetroView.MOTION_SOURCE_ANALOG_RIGHT)) v.sendMotionEvent(s, 0f, 0f, p)
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        if (e.keyCode == KeyEvent.KEYCODE_ESCAPE || e.keyCode == KeyEvent.KEYCODE_BUTTON_MODE) { if (down && e.repeatCount == 0) toggleMenu(); return true }
        val k = KEYS[e.keyCode] ?: return super.dispatchKeyEvent(e)
        if (menu || error.isNotEmpty()) { if (down) menuKey(k, e.repeatCount > 0); return true }
        if (e.repeatCount > 0) return true
        val p = port(e, down) ?: return true
        key(k, down, p)
        // Select y Start a la vez: el menú, por si la consola no tiene botón Atrás.
        if (down && p to KeyEvent.KEYCODE_BUTTON_SELECT in held && p to KeyEvent.KEYCODE_BUTTON_START in held) openMenu()
        return true
    }

    private fun menuKey(k: Int, again: Boolean) {
        val n = items.size
        when (k) {
            KeyEvent.KEYCODE_DPAD_UP -> sel = (sel - 1 + n) % n
            KeyEvent.KEYCODE_DPAD_DOWN -> sel = (sel + 1) % n
            KeyEvent.KEYCODE_DPAD_LEFT -> change(items[sel], -1)
            KeyEvent.KEYCODE_DPAD_RIGHT -> change(items[sel], 1)
            KeyEvent.KEYCODE_BUTTON_A -> if (!again) act(items[sel])
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_START -> if (!again) toggleMenu()
        }
    }

    private var stick = 0 to 0
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        if (!e.isFromSource(InputDevice.SOURCE_JOYSTICK) || e.action != MotionEvent.ACTION_MOVE) return super.dispatchGenericMotionEvent(e)
        fun ax(a: Int) = e.getAxisValue(a)
        fun step(v: Float) = if (abs(v) > .5f) sign(v).toInt() else 0
        val lx = ax(MotionEvent.AXIS_X); val ly = ax(MotionEvent.AXIS_Y)
        var dx = step(ax(MotionEvent.AXIS_HAT_X)); var dy = step(ax(MotionEvent.AXIS_HAT_Y))
        val (h, w) = axesOf(e.device); val rx = ax(h); val ry = ax(w)
        val inMenu = menu || error.isNotEmpty()
        // En las consolas sin palanca, la palanca hace de cruceta.
        if (!core.analog || inMenu) { if (dx == 0) dx = step(lx); if (dy == 0) dy = step(ly) }
        if (inMenu) {
            if (dx to dy != stick) { if (dy != 0) menuKey(if (dy < 0) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN, false) else if (dx != 0) menuKey(if (dx < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT, false) }
            stick = dx to dy; return true
        }
        stick = dx to dy
        val left = maxOf(ax(MotionEvent.AXIS_LTRIGGER), ax(MotionEvent.AXIS_BRAKE)); val right = maxOf(ax(MotionEvent.AXIS_RTRIGGER), ax(MotionEvent.AXIS_GAS))
        // Una palanca que tiembla sin que nadie la toque no cuenta como apretar algo.
        val press = dx != 0 || dy != 0 || left > .5f || right > .5f || listOf(lx, ly, rx, ry).any { abs(it) > .5f }
        val v = game ?: return true; val p = port(e, press) ?: return true
        if (press) plug(p)
        val mode = aim; val s = sticks[p]; s.move(rx, ry)
        if (mode == Right.BUTTONS) aim(s, p) else if (mode == Right.CROSS) { if (dx == 0) dx = s.x; if (dy == 0) dy = s.y }
        v.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, dx.toFloat(), dy.toFloat(), p)
        if (core.analog) v.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, lx, ly, p)
        if (mode == Right.OWN) v.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, rx, ry, p)
        for ((k, t) in listOf(KeyEvent.KEYCODE_BUTTON_L2 to left, KeyEvent.KEYCODE_BUTTON_R2 to right))
            if ((t > .5f) != (p to k in held)) key(k, t > .5f, p)
        return true
    }

    // ---- Vida de la pantalla ----

    override fun onResume() { super.onResume(); resumed = true; if (error.isEmpty()) marker(this).writeText("jugando"); run() }

    override fun onPause() {
        if (error.isEmpty() && game != null) {
            // Con el menú abierto, la partida ya se capturó al abrirlo.
            if (!menu) capture()
            state?.let { writeState(File("$base.auto"), it); keepDisc("auto"); trying().delete() }
        }
        resumed = false; run(); marker(this).writeText("bien")
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        // Cada partida estrena proceso: los núcleos no siempre se limpian bien al cerrarse.
        if (isFinishing) { writer?.join(); if (!core.analog) runCatching { owner.reg.currentState = Lifecycle.State.DESTROYED }; android.os.Process.killProcess(android.os.Process.myPid()) }
    }

    override fun onWindowFocusChanged(focus: Boolean) { super.onWindowFocusChanged(focus); if (focus) { root.requestFocus(); fullScreen() } }

    companion object {
        const val SLOTS = 4
        /** Fotogramas que se dejan pasar antes de tocar la partida: algunos núcleos aún no están listos. */
        private const val WARM = 10
        val FILTERS = listOf("Nítida", "Suave", "TV antigua", "Pantalla LCD")
        private fun shaderOf(i: Int) = when (i) { 1 -> ShaderConfig.Default; 2 -> ShaderConfig.CRT; 3 -> ShaderConfig.LCD; else -> ShaderConfig.Sharp }
        fun marker(c: Context) = File(c.filesDir, "partida.txt")
        fun system(c: Context) = File(c.filesDir, "system").apply { mkdirs() }
        private val SWAP = mapOf(
            KeyEvent.KEYCODE_BUTTON_A to KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_B to KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_X to KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_Y to KeyEvent.KEYCODE_BUTTON_X,
        )
        /** Botones de mando y, para probar en el ordenador, sus teclas. */
        private val KEYS = listOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT,
        ).associateWith { it } + mapOf(
            KeyEvent.KEYCODE_ENTER to KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER to KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DEL to KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_X to KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_Y to KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_Q to KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_E to KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_PAGE_UP to KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_PAGE_DOWN to KeyEvent.KEYCODE_BUTTON_R2,
            KeyEvent.KEYCODE_SPACE to KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_TAB to KeyEvent.KEYCODE_BUTTON_SELECT,
        )
    }
}
