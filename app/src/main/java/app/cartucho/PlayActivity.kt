package app.cartucho

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.hardware.input.InputManager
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
    /** Con qué nombre se guardan sus partidas y sus ajustes: el del archivo, salvo que haya dos juegos que se llamen igual ([saveKey]). */
    private val key by lazy { intent.getStringExtra("key") ?: intent.getStringExtra("file")!! }
    private val altKey get() = "alt_${console.id}_$key"
    private lateinit var root: FrameLayout
    private var game: GLRetroView? = null
    private var owner = Owner()
    private val prefs by lazy { getSharedPreferences("partida", Context.MODE_PRIVATE) }
    /** Lo elegido en Ajustes → Aspecto que también vale jugando. Cada partida estrena proceso, así que se lee siempre lo último. */
    private val menus by lazy { getSharedPreferences("cartucho", Context.MODE_PRIVATE) }
    val sharp get() = menus.getInt("opt_look", 0) == 3
    val big get() = menus.getInt("opt_text", 0) == 1

    // ---- Lo que enseña la interfaz ----
    var progress by mutableStateOf<Float?>(0f); private set
    var error by mutableStateOf(""); private set
    var menu by mutableStateOf(false); private set
    var sel by mutableIntStateOf(0); private set
    var slot by mutableIntStateOf(1); private set
    var speed by mutableIntStateOf(1); private set
    /** Los ajustes del emulador que se está usando. */
    var board by mutableStateOf<Board?>(null); private set
    /** El panel de datos: cómo se ha elegido y lo último que se ha leído. */
    var panel by mutableStateOf<PanelLook?>(null); private set
    var reading by mutableStateOf<Reading?>(null); private set
    /** Discos del juego, el que está puesto y el que se ha elegido en el menú (desde 0). */
    var discs by mutableIntStateOf(0); private set
    var inserted by mutableIntStateOf(0); private set
    var disc by mutableIntStateOf(0); private set
    /** El X68000 llevaba dos disqueteras, y cada juego quiere sus discos en una: aquí, el de la primera y el que se está eligiendo para ella. Los de arriba son los de la segunda. */
    val twin get() = core.lib == "px68k"
    var first by mutableIntStateOf(0); private set
    var disc1 by mutableIntStateOf(0); private set
    /** Qué discos hay puestos, en un solo número, para guardarlo con cada partida. */
    private val tray get() = if (twin) first * 100 + inserted else inserted
    var toast by mutableStateOf(""); private set
    /** Cambia al guardar, para volver a leer las miniaturas. */
    var saves by mutableIntStateOf(0); private set
    /** El juego no se abre porque le falta la BIOS de la consola, o puede ser por eso. */
    var lacks by mutableStateOf(false); private set
    private val files = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments(), ::biosChosen)
    val items get() = if (error.isNotEmpty()) listOfNotNull("bios".takeIf { lacks }, "exit") else listOfNotNull("resume", "save".takeIf { core.keeps }, "load".takeIf { core.keeps }, "disc1".takeIf { twin && discs > 1 }, "disc".takeIf { discs > 1 }, "keys".takeIf { typer != null }, "speed", "tune".takeIf { recipe.keys.isNotEmpty() }, "emu".takeIf { main.alt != null }, "panel", "reset", "exit")

    private var frames = 0
    /** Hasta qué imagen está entrando el disco, y si hay una partida esperando a que entre. */
    private var busy = 0
    private var waiting = false
    /** Los discos del juego, si el emulador no sabe cambiarlos y solo se le puede dar uno. */
    private var sides = emptyList<Pair<String, Uri>>()
    /** Cómo se llama cada uno, si no son discos numerados sin más: «Disco 2, cara A». */
    var pieces = emptyList<String>(); private set
    private fun pieceName(i: Int) = pieces.getOrNull(i) ?: "Disco ${i + 1}"
    private var state: ByteArray? = null
    private var shot: Bitmap? = null
    private var sram: ByteArray? = null
    @Volatile private var resumed = false
    private var toastJob: Job? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        console = CONSOLES.first { it.id == intent.getStringExtra("console") }; main = CORES.getValue(console.id)
        title = intent.getStringExtra("title")!!; val file = intent.getStringExtra("file")!!
        use(if (prefs.getBoolean(altKey, false)) main.alt ?: main else main)
        slot = lastSlot()
        testing = intent.getBooleanExtra("tune", false) && book.game == id && book.lib == core.lib; if (testing) tune = Tune.Run("", book.trials.size + 1)
        began = intent.getLongExtra("began", 0)
        // Si Android ha cerrado el juego y lo vuelve a abrir él, lo último apuntado va por delante de lo que se le dijo al abrirlo.
        clock = Clock(maxOf(intent.getLongExtra("ms", 0), Mark.read(marker(this)).let { if (began > 0 && it.began == began) it.ms else 0 }))
        mark(if (testing) "probando" else "jugando")
        root = FrameLayout(this).apply { setBackgroundColor(0xFF000000.toInt()); isFocusableInTouchMode = true; defaultFocusHighlightEnabled = false }
        root.addView(ComposeView(this).apply { setContent { PlayUi(this@PlayActivity) } }, MATCH_PARENT, MATCH_PARENT)
        setContentView(root); fullScreen()
        onBackPressedDispatcher.addCallback(this) { toggleMenu() }
        getSystemService(InputManager::class.java).registerInputDeviceListener(watcher, Handler(Looper.getMainLooper()))
        if (!available(core)) return fail(noEmulator(console))
        lifecycleScope.launch {
            try {
                val uri = Uri.parse(intent.getStringExtra("uri")); val all = intent.getStringArrayExtra("names").orEmpty() zip intent.getStringArrayExtra("discs").orEmpty().map(Uri::parse)
                val named = if (console.id !in PIECED) emptyList() else all.map { it.first }.ifEmpty { withContext(Dispatchers.IO) { runCatching { Library.listed(contentResolver, uri) }.getOrDefault(emptyList()).map { it.first } } }
                pieces = named.map { n -> Edition.read(labelOf(n, console.id), console.id) to discTag(n) }.let { l -> if (l.all { it.first.disc > 0 }) l.map { (e, t) -> e.piece + if (t.isEmpty()) "" else " «$t»" } else emptyList() }
                if (core.one) sides = all.ifEmpty { withContext(Dispatchers.IO) { Library.listed(contentResolver, uri) } }
                if (sides.size > 1) { discs = sides.size; inserted = prefs.getInt(discKey("auto"), 0).coerceIn(sides.indices) }
                val g = withContext(Dispatchers.IO) { (sides.getOrNull(inserted)?.let { (n, u) -> Loader(this@PlayActivity, console, core, u, n, called = sides[0].first) { progress = it } } ?: Loader(this@PlayActivity, console, core, uri, file, all) { progress = it }).load() }
                progress = null; loaded = g; if (!testing || prepare()) start(g); if (g.warn.isNotEmpty() && !testing) say(g.warn, 7000)
            } catch (e: Problem) { fail(e.message!!, e is NoBios) } catch (e: Exception) { android.util.Log.e("Cartucho", "carga", e); fail("No se puede leer el juego. ¿Está puesta la tarjeta?") }
        }
    }

    /** Cada núcleo guarda las partidas a su manera, así que cada uno tiene las suyas. */
    private fun use(c: Core) {
        core = c; recipe = recipeOf(c.lib); val name = key.substringBeforeLast('.')
        base = File(File(filesDir, "saves/${console.id}").apply { mkdirs() }, if (c === main) name else "$name.${c.lib}")
        // Al reabrirse por un ajuste o al cambiar de emulador, se sigue cambiando para los mismos.
        val all = if (::choices.isInitialized) !choices.alone else intent.getBooleanExtra("all", false)
        choices = Choices(Choices.dir(this), console.id, c.lib, key).apply { alone = !all }; options = optionsOf(console, c, this)
        typer = Keyboard.ALL[console.id]?.let { k -> Typer(k) { c, down -> strike(c.code, down, 0, c.stays) } }
        board = Board(choices, options, true, ::say, ::pickBios, ::changed).also { it.bios = biosFiles(system(this), console.id).isNotEmpty() }; tune()
    }

    // ---- Ajustes ----

    private lateinit var choices: Choices
    private var options = emptyList<Opt>()
    /** Los que solo se miran al abrir o al empezar el juego, con el valor que tenían entonces. */
    private var opened = emptyMap<Opt, String>()
    /** Fotograma en el que se da por bueno lo último que se ha cambiado: si el juego llega hasta ahí, no se cierra por eso. */
    private var check = 0
    /** Se sale para volver a entrar con los ajustes nuevos. */
    private var again = false
    /** Y además, desde el principio. */
    private var scratch = false
    private fun app(key: String) = options.find { it.key == "app_$key" }?.let(choices::value)

    // Los de la propia app, ya leídos: se miran con cada botón.
    private var swap = false
    private var shoulders = false
    private var turbo = 0
    private var both = false
    private var dead = 0f
    private var force = 1f
    private var aim = Right.NONE
    private var shakes = false
    /** El botón que, con Select, pone y quita el panel de datos. */
    private var peek = 0

    private fun tune() {
        strokes = if (typer == null) emptyMap() else Keyboard.BUTTONS.mapValues { (_, n) -> app("k_$n")?.toInt() ?: Keyboard.NATIVE }.filterValues { it != Keyboard.NATIVE }
        swap = app("swap") == "yes"; shoulders = app("shoulders") == "yes"; both = app("left") == "both" || app("pad") == "Saturn Pad"
        turbo = TURBO[app("turbo")] ?: 0; dead = (app("dead")?.toInt() ?: 0) / 100f; force = (app("force")?.toInt() ?: 100) / 100f
        aim = app("right")?.let(Right::valueOf) ?: core.right[0]
        shakes = app("rumble") == "yes"
        Puente.mouse(if (core.mouse) app("mouse")!!.toInt() else 0)
        panel = PanelLook.of { k -> options.find { it.key == k }?.let(choices::value) }; peek = when (app("p_keys")) { "r1" -> KeyEvent.KEYCODE_BUTTON_R1; "l1" -> KeyEvent.KEYCODE_BUTTON_L1; else -> 0 }; gauge()
    }

    /** Aplica un ajuste que se acaba de cambiar. Los que piden reabrir el juego esperan a que se cierre el menú. */
    private fun changed(o: Opt) {
        val v = game; val x = choices.value(o); if (!o.everywhere) check = frames + PROOF
        when {
            o.key == "app_filter" -> v?.shader = shaderOf(x)
            o.key == "app_size" -> stretch()
            o.key == "app_sound" -> v?.audioEnabled = x == "yes"
            o.key == "app_pad" -> { padType(); tune() }
            o.key.startsWith("app_") -> tune()
            !o.reopen && !o.fresh -> v?.updateVariables(Variable(o.key, x))
        }
    }

    /** El mando que ve la PlayStation. */
    private fun padType() {
        val v = game ?: return; if (frames == 0) return
        // Los hay que empiezan sin ningún mando enchufado, y sin decírselo solo harían caso al teclado.
        if (console.id in setOf("cpc", "c64", "msx", "amiga", "x68k")) { runCatching { repeat(2) { v.setControllerType(it, PAD) } }; return }
        val name = app("pad") ?: return
        runCatching { v.getControllers().forEachIndexed { port, l ->
            // En los ordenadores, el jugador 2 lleva otro mando distinto y los demás enchufes son del teclado.
            val want = if (typer == null || port == 0) name else if (port == 1) (if (name == SINCLAIR) "Sinclair 2" else SINCLAIR) else return@forEachIndexed
            l.find { it.description?.contains(want, true) == true }?.let { v.setControllerType(port, it.id) }
        } }
    }

    /** Cierra el menú. Si se ha cambiado algo que el emulador solo mira al abrir el juego, lo abre otra vez y sigue donde estaba. */
    private fun close() {
        val now = news()
        if (now.none { it.reopen }) { menu = false; run(); if (now.isNotEmpty() && board!!.touched) say("Para notarlo, elige «Empezar de nuevo» en el menú"); return }
        // Al abrirse otra vez los leería del archivo: si no están ahí, reabrir no serviría de nada.
        if (!choices.write()) { menu = false; run(); return say(UNSAVED, 5000) }
        if (state == null) { opened = opened.filterKeys { !it.reopen }; menu = false; run(); return say("Los cambios se notarán la próxima vez que abras el juego") }
        say("Aplicando los cambios…"); again = true; exit()
    }

    // ---- Optimizar ----

    /** Lo que se puede mover en este emulador para que el juego vaya mejor. */
    private var recipe = Recipe()
    /** La pantalla de optimizar, si está abierta. */
    var tune by mutableStateOf<Tune?>(null); private set
    /** Se están probando ajustes, así que el juego no lleva los suyos. */
    private var testing = false
    private val book by lazy { Notebook(Tuning.file(this)) }
    private val id get() = "${console.id}/$key"
    private val tuning by lazy {
        val l = options.filter { it.key in recipe.keys }; val m = android.util.DisplayMetrics().also { @Suppress("DEPRECATION") windowManager.defaultDisplay.getRealMetrics(it) }
        val wide = if (app("size") == "fill") m.widthPixels else minOf(m.widthPixels, (m.heightPixels * recipe.ratio).toInt())
        Tuning(setupOf(recipe, l.associate { it.key to it.def }, l.associate { it.key to choices.value(it) }), book, wide, getSystemService(android.os.PowerManager::class.java))
    }
    /** Ajustes de la receta con los que está abierto el juego ahora mismo. */
    private var using: Values = emptyMap()
    private fun values() = options.filter { it.key in recipe.keys }.associate { it.key to choices.value(it) }

    val tuneItems get() = when (val t = tune) { is Tune.Ask -> if (t.at > 0) listOf("Empezar", "Probar aquí", "Volver") else listOf("Empezar", "Volver"); is Tune.Done -> if (t.report.changes.isEmpty()) listOf("Seguir jugando") else listOf("Seguir jugando", "Dejarlo como estaba"); else -> emptyList() }
    fun tunePick(i: Int) { val t = tune; sel = i; when {
        t is Tune.Ask && i < tuneItems.lastIndex -> optimize(i == 0 && t.at > 0)
        t is Tune.Ask -> { tune = null; sel = items.indexOf("tune") }
        t is Tune.Done -> tuned(i == 0)
    } }
    private fun tuneKey(k: Key) { val n = tuneItems.size; when (k) {
        Key.UP, Key.LEFT -> if (n > 0) sel = (sel - 1 + n) % n
        Key.DOWN, Key.RIGHT -> if (n > 0) sel = (sel + 1) % n
        Key.A -> if (n > 0) tunePick(sel)
        Key.B -> tuneBack()
        else -> {}
    } }
    /** Atrás: en la pregunta vuelve al menú, a mitad de las pruebas las deja y en el resultado se lo queda. */
    fun tuneBack() { when (tune) { is Tune.Ask -> tunePick(tuneItems.lastIndex); is Tune.Done -> tuned(true); Tune.Leave -> {}; else -> { book.end(); leave("repetir") } } }

    /** Empieza las pruebas: con [hard], en el momento más lento que se ha visto; si no, en el punto en el que está el juego. La partida queda guardada antes de tocar nada. */
    private fun optimize(hard: Boolean) {
        val s = state ?: return say("Aquí el juego no deja guardar, y hace falta para repetir la escena. Prueba un poco más adelante", 5000)
        if (getSystemService(android.os.PowerManager::class.java).isPowerSaveMode) return say("Quita antes el ahorro de batería: con él, la consola va más despacio", 5000)
        val late = news().any { it.reopen }; tune = Tune.Run("", 1); testing = true; mark("probando")
        lifecycleScope.launch {
            // Si no se puede guardar, no se prueba nada: la partida es lo primero.
            withContext(Dispatchers.IO) { settleDisk(); runCatching { writeState(File("$base.auto"), s) }.exceptionOrNull() }?.let { e -> testing = false; tune = null; sel = items.indexOf("tune"); mark("jugando"); return@launch say(unsaved(e), 5000) }
            keepDisc("auto"); trying().delete()
            book.start(id, core.lib, values().filter { (k, v) -> options.first { it.key == k }.def != v }, hard)
            if (book.broken) { book.end(); testing = false; tune = null; sel = items.indexOf("tune"); mark("jugando"); return@launch say("No queda sitio en la consola para hacer las pruebas", 5000) }
            menu = false; if (late) return@launch leave("probar"); run(); test(s)
        }
    }

    /** Se ha abierto el juego para seguir con las pruebas: mira con qué ajustes toca abrirlo. Devuelve si hay que abrirlo. */
    private fun prepare(): Boolean { when (val n = tuning.next()) { is Try -> { using = tuning.search.full(n); show(n); book.trying(n) }; is End -> using = values() }; return true }

    private fun show(t: Try) {
        val l = options.filter { it.key in t.values }
        val what = if (t.values == tuning.setup.before) "Como está ahora" else if (l.isEmpty()) "Como viene de fábrica" else l.joinToString(if (l.size > 3) " • " else "\n") { "${it.name}: ${it.label(t.values.getValue(it.key))}" }
        tune = Tune.Run(what, book.trials.size + 1, t.real)
    }

    /** Una prueba detrás de otra, hasta que no quede nada que probar. Si hace falta, cierra el juego y lo abre con los ajustes que tocan. */
    private suspend fun test(mine: ByteArray) {
        val v = game ?: return; v.audioEnabled = false; speed = 1; v.frameSpeed = 1; Puente.fast(1); tuning.beat()
        lifecycleScope.launch { while (testing) { delay(1000); if (android.os.SystemClock.elapsedRealtime() - tuning.alive > Tuning.STUCK) android.os.Process.killProcess(android.os.Process.myPid()) } }
        val scene = scene(v, mine)
        while (testing) {
            val n = tuning.next(); if (n is End) return finished(n, mine, scene)
            n as Try; show(n); val want = tuning.search.full(n); val new = want.filter { (k, x) -> using[k] != x }.keys.map { k -> options.first { it.key == k } }
            if (new.any { it.reopen }) return leave("probar")
            book.trying(n); new.forEach { v.updateVariables(Variable(it.key, want.getValue(it.key))) }; using = want
            val t = withContext(Dispatchers.Default) { tuning.attempt(n, scene, v) }; if (!testing) return
            book.keep(t)
        }
    }

    /** Lo que se repite en cada prueba. Si el momento guardado ya no se puede abrir, el punto en el que estaba la partida, [mine]. */
    private suspend fun scene(v: GLRetroView, mine: ByteArray): ByteArray {
        if (!book.peak) return mine
        // Con pruebas ya hechas la escena vale: si ahora no se abre, es por los ajustes que se están probando, y eso lo dice la propia prueba.
        withContext(Dispatchers.IO) { runCatching { readState(peak.file!!) }.getOrNull() }?.let { s -> if (book.trials.isNotEmpty() || withContext(Dispatchers.Default) { Puente.still(true); tuning.back(v, s) }) return s }
        peak.drop(); book.here(); return mine
    }

    /** Se acabó: apunta los ajustes elegidos, solo para este juego, y deja la partida donde estaba. */
    private suspend fun finished(e: End, mine: ByteArray, scene: ByteArray) {
        val v = game ?: return; val first = values(); val best = e.values?.let { tuning.setup.factory + it } ?: first; val old = tuning.setup.before
        val was = book.trials.filter { it.values == old && it.how == How.OK }.let { l -> l.find { it.real } ?: l.firstOrNull() }?.speed?.coerceAtMost(1f) ?: 0f
        put(best, e.values != null); val hard = book.peak; book.end(); withContext(Dispatchers.Default) { sram?.let { runCatching { v.unserializeSRAM(it) } }; tuning.back(v, mine) }
        // La escena se queda con lo fluida que va ahora: la próxima vez se mide en la misma, y no se le devuelve a un trozo fácil lo que hizo falta quitar en uno difícil.
        if (e.values == null) peak.drop() else if (hard) peak.now(e.speed) else if (was < minOf(Search.FULL, peak.level)) disk.execute { runCatching { peak.keep(scene, e.speed, true) } }
        testing = false; before = first; score = was; slow = false; low = -1f; due = false; watch.clear(); mark("jugando"); sel = 0
        val wide = { x: Values -> recipe.sizes.find { it.first == x[recipe.size] }?.second ?: 0 }
        tune = Tune.Done(Report(was, if (e.values == null) was else e.speed, options.filter { it.key in recipe.keys && first[it.key] != best[it.key] }.map { it.name to it.label(best.getValue(it.key)) }, wide(best) > wide(first), e.spare, e.values == null))
    }
    private var before: Values = emptyMap()
    /** Lo fluido que iba con [before]. */
    private var score = 0f

    /** Apunta en este juego unos ajustes de la receta y le dice al emulador los que puede cambiar sin cerrarse. */
    private fun put(l: Values, done: Boolean = true) {
        for (o in options) l[o.key]?.let { x -> choices.set(o, x, true); if (!o.reopen && using[o.key] != x) { game?.updateVariables(Variable(o.key, x)); using = using + (o.key to x) } }
        opened = opened.mapValues { (o, x) -> using[o.key] ?: x }; board?.fresh()
        // Así se sabe que ya se ha optimizado, y no se vuelve a avisar de que va lento. Si no se ha podido probar, no cuenta.
        prefs.edit { if (done) putString(tunedKey, values().toSortedMap().toString()) else remove(tunedKey) }
    }
    private val tunedKey get() = "tuned_${core.lib}_$id"
    /** Este juego lleva los ajustes que dejó la última optimización. */
    val optimized get() = prefs.getString(tunedKey, null) == values().toSortedMap().toString()

    /** Cierra el resultado y sigue jugando, con los ajustes nuevos o con los de antes. */
    private fun tuned(keep: Boolean) {
        if (!keep) { put(before); disk.execute { peak.now(score) } }; tune = null; check = frames + PROOF
        if (news().any { it.reopen }) { return leave(if (choices.alone) "repetir" else "repetir todos") }
        if (app("sound") != "no") game?.audioEnabled = true; Puente.still(false); if (!keep) say("Está como estaba")
    }

    /** Cierra el juego para que el launcher lo abra otra vez. La partida ya está guardada. */
    private fun leave(to: String) {
        // Lo que no se ha podido apuntar no se puede seguir probando al abrirlo otra vez.
        val how = if (to == "probar" && book.broken) { book.end(); "repetir" } else to
        testing = false; parting = how; if (how != "probar") tune = Tune.Leave else if (tune !is Tune.Run) tune = Tune.Run("", 1); finish(); @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }
    private var parting = ""

    // Mientras se juega, por si va lento.
    private val watch = Watch()
    private var seen = 0L
    private var pulse = IntArray(7)
    /** Ya se ha avisado de que este juego va lento. */
    var slow = false; private set
    /** El momento en el que más lento ha ido este juego, y las veces que se ha cambiado hoy por otro peor. */
    private val peak get() = Peak(File(cacheDir, "lentos"), "$id ${core.lib}", tray)
    private var peaks = 0
    /** Lo fluido que iba en el momento guardado. Aparte, porque escribirlo tarda. */
    private var low = -1f
    /** Hay un momento lento con el que todavía no se ha optimizado. */
    var due = false; private set
    private fun watch() {
        val now = android.os.SystemClock.elapsedRealtime(); if (now - seen < 1000) return
        val a = pulse; pulse = Puente.pulse(); val first = seen == 0L || now - seen > 3000; seen = now
        if (first || speed > 1 || menu || tune != null || frames < 120 || slow && peaks >= PEAKS) return
        if (!watch.add(Beat(a, pulse))) return
        if (low < 0) { low = peak.level; due = peak.due }
        // Si ya se optimizó y ni así llegaba, no se repite. Si iba bien y ha aparecido un trozo más pesado, sí: hasta que se vuelva a optimizar.
        val tell = !optimized || low >= Search.FULL || due
        val here = watch.level; if (peaks < PEAKS && core.keeps && !waiting && here < low - .05f) { peaks++; low = here; due = tell; remember(peak, here, !tell) }
        if (slow || !tell) return
        slow = true; say(if (optimized) "Este trozo es más pesado y va lento. Vuelve a elegir «Optimizar» en el menú" else "Este juego va lento. Abre el menú y elige «Optimizar»", 6000)
    }
    /** Guarda este momento para repetirlo al optimizar. No se avisa si falla: solo es una ayuda. */
    private fun remember(p: Peak, level: Float, done: Boolean) {
        val s = runCatching { game?.serializeState() }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return
        disk.execute { runCatching { p.keep(s, level, done) }.onFailure { android.util.Log.w("Cartucho", "momento lento: $it") } }
    }

    /** Los que se han cambiado y el juego aún no ha visto. */
    private fun news() = opened.filter { (o, v) -> choices.value(o) != v }.keys

    private val vibrator by lazy { getSystemService(android.os.Vibrator::class.java) }
    private var shaking = 0
    /** Hace vibrar la consola con la fuerza que pide el juego, de 0 a 1. */
    private fun shake(v: Float) {
        val n = if (shakes && resumed && !menu && tune == null) (v * 255).toInt().coerceIn(0, 255) else 0; if (n == shaking) return
        shaking = n
        if (n == 0) vibrator?.cancel() else runCatching { vibrator?.vibrate(android.os.VibrationEffect.createOneShot(10_000, if (vibrator!!.hasAmplitudeControl()) n else android.os.VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    private val gauges by lazy { Gauges(applicationContext) }
    private var gauging: Job? = null
    /** Una vez por segundo, los datos del panel. Solo se leen mientras se juega con él puesto, y fuera del hilo que dibuja. */
    private fun gauge() {
        if (gaugeable == (gauging?.isActive == true)) return
        gauging?.cancel(); gauging = if (!gaugeable) null else lifecycleScope.launch {
            withContext(Dispatchers.Default) { gauges.start() }
            delay(500) // Lo primero, antes, para que se vea que se ha puesto.
            while (gaugeable) { val want = panel?.items.orEmpty().toSet(); reading = withContext(Dispatchers.Default) { gauges.read(want) }; delay(1000) }
        }
    }
    private val gaugeable get() = panel?.on == true && resumed && !menu && game != null && error.isEmpty() && !testing && tune == null
    /** Pone o quita el panel. Vale para todas las consolas. */
    private fun flip() { if (panel?.on != true) reading = null; board?.flip("app_panel") }

    /** Vuelve a abrir el juego con el otro núcleo. */
    private fun switchCore() {
        val other = if (core === main) main.alt ?: return else main
        if (!Cores(this).has(other)) return say("${other.name} no está instalado. Actualiza el emulador en Ajustes")
        // Cada emulador tiene sus partidas: la de este se queda guardada para cuando se vuelva a él.
        state?.let { store(File("$base.auto"), it); keepDisc("auto") }
        val v = game; game = null; owner.reg.currentState = Lifecycle.State.STARTED
        if (v != null) root.removeView(v); owner.reg.currentState = Lifecycle.State.DESTROYED; owner = Owner()
        discs = 0; inserted = 0; first = 0; frames = 0; busy = 0; waiting = false; state = null; shot = null; sram = null; menu = false; error = ""; speed = 1
        use(other); prefs.edit { putBoolean(altKey, other !== main) }
        slot = lastSlot(); saves++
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

    private fun fail(t: String, bios: Boolean = false) {
        // Con estos ajustes ni se abre: se apunta y se sigue con otros.
        if (testing && book.closed()) return leave("probar")
        if (testing) book.end()
        testing = false; tune = null; error = t; lacks = bios; sel = 0; mark("bien")
    }

    private fun pickBios() { runCatching { files.launch(arrayOf("*/*")) }.onFailure { say("Esta consola no tiene selector de archivos") } }
    private fun biosChosen(l: List<Uri>) {
        if (l.isEmpty()) return
        lifecycleScope.launch {
            withContext(Dispatchers.IO) { runCatching { installBios(this@PlayActivity, console, l) } }.onSuccess { t ->
                board?.bios = true; biosTurn(console.id, options)?.let { (o, v) -> board?.put(o, v) }
                // Si el juego no se había abierto por eso, se abre otra vez.
                if (error.isNotEmpty()) { again = true; exit() } else say("$t. Se nota al abrir otra vez el juego")
            }.onFailure { say(it.message.takeIf { _ -> it is Problem } ?: "No se ha podido instalar", 5000) }
        }
    }

    /** Le cuenta al launcher cómo va la partida y de qué juego es. */
    @Synchronized private fun mark(how: String) { Mark(how, id, intent.getStringExtra("uri").orEmpty(), began, clock.total).write(marker(this)) }
    /** Apunta por dónde va el tiempo jugado. Si entre tanto se ha salido, ya está apuntado, y con otra cosa que contar. */
    @Synchronized private fun jot() { if (resumed) mark("jugando") }
    private var clock = Clock()
    /** Cuándo se vio el juego por primera vez. Al reabrirse por un ajuste o para una prueba no es otra partida: sigue la misma. */
    @Volatile private var began = 0L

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
            // Solo se le dice lo que no es de fábrica: así, si un emulador mejora lo suyo, se aprovecha.
            val now = { o: Opt -> using[o.key].takeIf { testing } ?: choices.value(o) }
            val mine = options.filter { !it.key.startsWith("app_") && (it.ours || now(it) != it.def) }.associate { it.key to now(it) }
            if (!testing) using = values()
            variables = (core.options + g.options + mine + test + intent.getStringExtra("con").orEmpty().split(';').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }).map { Variable(it.key, it.value) }.toTypedArray()
            // Los de Satellaview comparten la memoria del aparato: el nombre se pone una vez y vale para todos.
            g.common?.let { File(base.parentFile, it) }?.takeIf { it.length() > 0 && !File("$base.srm").exists() }?.let { c -> runCatching { c.copyTo(File("$base.srm")) } }
            saveRAMState = File("$base.srm").takeIf { it.length() > 0 }?.let(::readState)?.also { sram = it }
            shader = shaderOf(app("filter")); rumbleEventsEnabled = core.rumble
            // Las consolas pesadas necesitan más margen para que el sonido no se corte.
            preferLowLatencyAudio = when (app("audio")) { "short" -> true; "safe" -> false; else -> !core.link }
        }
        opened = options.filter { it.reopen || it.fresh }.associateWith(choices::value); check = if (choices.untested) PROOF else 0
        if (!Puente.ready()) android.util.Log.w("Cartucho", "puente")
        Puente.rush(typer != null)
        val v = GLRetroView(this, data); game = v
        owner.reg.addObserver(v)
        lifecycleScope.launch { v.getGLRetroErrors().collect { code -> if (game === v) { android.util.Log.e("Cartucho", "error $code"); if (core !== main) prefs.edit { remove(altKey) }; if (error.isEmpty()) fail(explain(code), code != GLRetroView.ERROR_LOAD_LIBRARY && code != GLRetroView.ERROR_GL_NOT_COMPATIBLE && (console.id == "arcade" || console.id == "naomi" || noDisk() || noZone())) } } }
        if (core.rumble) lifecycleScope.launch { v.getRumbleEvents().collect { if (game === v && it.port == 0) shake(maxOf(it.strengthWeak, it.strengthStrong)) } }
        lifecycleScope.launch { v.getGLRetroEvents().collect { if (game === v && it is GLRetroView.GLRetroEvents.FrameRendered) frame() } }
        root.addView(v, 0, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT, Gravity.CENTER)); stretch()
        owner.reg.currentState = Lifecycle.State.CREATED
        // El núcleo ya está cargado, pero aún no ha abierto el juego: es el momento de tender el puente.
        if (core.link && !Puente.attach(core.lib + ".so", g.links, core.old)) return fail("${console.emulator} no puede leer el juego en esta consola. Prueba a actualizarlo en Ajustes → Emuladores.")
        run()
        if (app("sound") == "no" || testing) v.audioEnabled = false
    }

    /** Es un juego de disco de Famicom y no está el programa que los lee. */
    private fun noDisk() = inner.endsWith(".fds", true) && biosFiles(system(this), console.id).isEmpty()

    private fun explain(code: Int) = when {
        code == GLRetroView.ERROR_LOAD_LIBRARY -> "${console.emulator} no arranca en esta consola. Prueba a actualizarlo en Ajustes → Emuladores."
        code == GLRetroView.ERROR_GL_NOT_COMPATIBLE -> "La gráfica de esta consola no puede con ${console.name}."
        console.id == "arcade" -> "A este juego le falta algún archivo. Los de Arcade tienen que ser de la versión de FinalBurn Neo, y algunos necesitan en la misma carpeta el juego original del que salen. Los de Neo Geo piden una BIOS, neogeo.zip: si es lo que falta, puedes ponerla aquí."
        console.id == "naomi" -> "Flycast no reconoce este juego. Tiene que llamarse como en MAME, y algunos necesitan en la misma carpeta el original del que salen o la BIOS de la máquina: naomi.zip o awbios.zip. Si es lo que falta, puedes ponerla aquí."
        noDisk() -> "Los juegos de disco de Famicom necesitan la BIOS de la consola: el archivo disksys.rom. Elígelo y se coloca solo en su sitio. Solo hay que hacerlo una vez."
        noZone() -> "Cada juego de Mega-CD pide la BIOS de su zona, y puede que no tengas la de este. Falta ${lackingZones(system(this))}. Si es lo que pasa, puedes ponerla aquí."
        else -> "${console.emulator} no reconoce este archivo. Puede estar incompleto o dañado."
    }
    private fun noZone() = console.id == "mcd" && lackingZones(system(this)).isNotEmpty()

    /** El juego solo corre con la pantalla delante y sin el menú abierto. */
    private fun run() {
        if (game == null) return
        val on = resumed && !menu && error.isEmpty(); if (on) state = null // Puede ocupar 160 MB, y al seguir jugando ya no vale.
        owner.reg.currentState = if (on) Lifecycle.State.RESUMED else Lifecycle.State.STARTED; gauge()
    }

    /**
     * Para el ordenador donde se hace la app: los milisegundos que cuesta cada imagen de la misma escena, de media y lo normal. Dibujándola, sin llevarla a la pantalla y sin dibujarla.
     * Lo pide quien abre el juego con «medir», la imagen en la que empezar. «con» son los ajustes que hay que ponerle, y «contra», otros con los que comparar, separados por «|».
     */
    private fun measure() = lifecycleScope.launch(Dispatchers.Default) {
        val v = game!!; fun set(l: String) = l.split(';').filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }
        suspend fun race(blind: Int, count: Int = 240): String { Puente.race(count, 4f, blind); while (true) { delay(10); val t = Puente.times() ?: continue; val l = t.drop(2).map { it * 1000 }.sorted(); return "%.2f %.2f".format(l.average(), l[l.size / 2]) } }
        Puente.still(true); delay(100); race(9999, 900); val s = v.serializeState(); val fps = Puente.pulse()[2] / 1000f
        suspend fun from(blind: Int, count: Int = 240): String { v.unserializeState(s); race(blind, 20); return race(blind, count) }
        from(0); android.util.Log.i("Medir", "${console.id} ${core.lib} %.2f %d | ${from(0)} | ${from(-1)} | ${from(9999)}".format(fps, s.size))
        val now = v.getVariables().associate { it.key to it.value }
        for (l in intent.getStringExtra("contra").orEmpty().split('|').filter { it.isNotEmpty() }) {
            val m = set(l); m.forEach { (k, x) -> v.updateVariables(Variable(k, x)) }; from(-1, 60); val a = from(-1); val b = from(9999)
            m.keys.forEach { k -> v.updateVariables(Variable(k, now[k])) }; from(-1, 60); android.util.Log.i("Medir", "   $l: $a | $b, y antes: ${from(-1)}")
        }
        android.util.Log.i("Medir", "fin"); Puente.still(false)
    }

    private fun frame() {
        if (gauging?.isActive != true) gauge() // Al juego se vuelve por muchos sitios: el menú, «Optimizar», otra app…
        frames++
        val v = game ?: return
        if (frames == 5 && intent.hasExtra("ajustes")) { v.getVariables().forEach { android.util.Log.i("Ajustes", "${it.key} = ${it.value} | ${it.description}") }; v.getControllers().forEachIndexed { p, l -> android.util.Log.i("Ajustes", "mando $p: " + l.joinToString { "${it.id} ${it.description}" }) } }
        if (frames == intent.getIntExtra("medir", -1)) measure()
        if (frames == 60 && intent.hasExtra("ritmo")) lifecycleScope.launch { var a = Puente.pulse(); while (true) { delay(2000); val b = Puente.pulse(); Beat(a, b).let { android.util.Log.i("Ritmo", "velocidad %.2f, visto %.2f, %d imágenes por segundo y %.2f s de sonido".format(it.speed, it.seen, (b[3] - a[3] - b[4] + a[4]) / 2, (b[5] - a[5]) / 2f / b[6].coerceAtLeast(1))) }; a = b } }
        if (frames == 1 && console.id == "gc") board?.wii = v.getControllers().any { l -> l.any { it.description?.contains("wiimote", true) == true } }
        if (frames == 1) { plugged.clear(); plug(0) }
        if (frames == 1) padType()
        if (frames == 5) runCatching {
            val known = v.getVariables().filter { it.key != null }.associate { it.key!! to it.description.orEmpty().substringAfter("; ").split('|').toSet() }
            board?.limit(known); options.filter { !it.key.startsWith("app_") && (it.key !in known || !known.getValue(it.key).containsAll(it.values.map { v -> v.first })) }.let { if (it.isNotEmpty()) android.util.Log.i("Cartucho", "ajustes que este emulador no tiene enteros: " + it.joinToString { o -> o.key }) }
        }
        if (frames == check) choices.works()
        if (auto.isNotEmpty() && frames % 3 == 0) { autoOn = !autoOn; auto.forEach { (p, k) -> push(k, autoOn, p) } }
        if (lines.isNotEmpty()) dictate()
        if (recipe.steps.isNotEmpty() && !testing) watch()
        if (frames == WARM) {
            if (sides.isEmpty() && console.discs) { discs = runCatching { v.getAvailableDisks() }.getOrDefault(0); inserted = if (twin && discs > 1) 1 else runCatching { v.getCurrentDisk() }.getOrDefault(0) }
            if (testing) insert(prefs.getInt(discKey("auto"), tray)).also { settled { lifecycleScope.launch { runCatching { withContext(Dispatchers.IO) { readState(File("$base.auto")) } }.onSuccess { test(it) }.onFailure { tuneBack() } } } }
            else { if (began == 0L) { began = System.currentTimeMillis(); mark("jugando") }; resumeAuto(); prefs.getString("nota", null)?.let { t -> prefs.edit { remove("nota") }; say(t, 6000) } }
        }
        if (testing || tune != null) return
        if (clock.tick(android.os.SystemClock.elapsedRealtime())) disk.execute(::jot)
        if (frames == 30 && core.lib == "fbneo") checkArcade()
        if (frames == WARM + 180) trying().delete()
        if (frames % 900 == 0) keepSram()
    }

    // ---- Guardar y cargar ----

    private fun slotFile(n: Int) = File("$base.$n")
    private fun trying() = File("$base.probando")
    fun picture(n: Int): Bitmap? = File("$base.$n.png").takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    fun savedAt(n: Int) = slotFile(n).lastModified()

    /** Los huecos entre los que se elige. A partir del quinto solo los hay si se ha tenido que apartar ahí una partida, y son para cargarla: [aside]. */
    fun slots(id: String) = (1..SLOTS).toList() + if (id == "load") (SLOTS + 1..MORE).filter { slotFile(it).exists() } else emptyList()
    fun slotOf(id: String) = if (id == "load") slot else minOf(slot, SLOTS)
    private fun lastSlot() = (1..MORE).maxByOrNull { slotFile(it).lastModified() } ?: 1

    /** Las partidas se escriben por orden y fuera del hilo que dibuja: las de las consolas pesadas tardan. */
    private val disk = java.util.concurrent.Executors.newSingleThreadExecutor()
    /** Espera a que esté escrito todo lo pendiente. */
    private fun settleDisk() { disk.submit {}.get() }
    /** Escribe una partida. [then] recibe lo que ha fallado, o null si está guardada, ya en el hilo de la pantalla. */
    private fun store(f: File, b: ByteArray, then: (Throwable?) -> Unit = {}) = disk.execute {
        val e = runCatching { writeState(f, b) }.exceptionOrNull(); if (e != null) android.util.Log.w("Cartucho", "guardar ${f.name}: $e"); Handler(Looper.getMainLooper()).post { then(e) }
    }
    private fun unsaved(e: Throwable) = if (full(e)) "No se ha podido guardar: no queda sitio en la consola" else "No se ha podido guardar la partida"

    /** La memoria del cartucho no se ha podido guardar: se vuelve a intentar, y se avisa una vez. */
    private var owed = false
    private fun keepSram() {
        val b = runCatching { game?.serializeSRAM() }.getOrNull() ?: return
        if (b.isEmpty() || !owed && b.contentEquals(sram)) return
        sram = b; store(File("$base.srm"), b) { e -> if (e != null && !owed) say(unsaved(e), 5000); owed = e != null }
        loaded.common?.let { store(File(base.parentFile, it), b) }
    }

    private fun discKey(n: String) = "disc_${console.id}/${base.name}.$n"
    private fun keepDisc(n: String) { if (discs > 1) prefs.edit(commit = true) { putInt(discKey(n), tray) } }
    /** Mete el disco [i] en una de las dos disqueteras del X68000. */
    private fun load(drive: Int, i: Int) {
        if (i !in 0 until discs || i == (if (drive == 0) first else inserted)) return
        game?.updateVariables(Variable("px68k_disk_drive", "FDD$drive")); game?.changeDisk(i); if (drive == 0) first = i else inserted = i
    }
    private fun insert(i: Int) { if (twin && discs > 1) { load(0, i / 100); load(1, i % 100) } else if (discs > 1 && sides.isEmpty() && i != inserted && i in 0 until discs) { game?.changeDisk(i); inserted = i; if (console.id == "gc") busy = frames + SPIN } }
    /**
     * Pone otro disco con los emuladores que no saben cambiarlo: abre el juego otra vez con él. Con [from] sigue en esa partida.
     * Si no, empieza de nuevo, y es el juego quien encuentra lo que se guardó desde dentro de él; la partida de ahora se deja en un hueco.
     */
    private fun turn(i: Int, from: File? = null) {
        if (leaving) return
        val auto = File("$base.auto"); val s = state; leaving = true
        fun done(e: Throwable?) {
            leaving = false; if (e != null) return say(unsaved(e), 5000)
            if (from == null) {
                if (s != null) keepDisc("auto"); val free = if (auto.exists()) aside(auto) else null
                prefs.edit(commit = true) { putString("nota", "Puesto: ${pieceName(i)}. El juego empieza de nuevo" + if (free == null) "" else ", y lo de antes está en el hueco $free") }
            }
            inserted = i; again = true; kept = true; finish()
        }
        if (from != null) disk.execute { val e = runCatching { writeState(auto, readState(from)) }.exceptionOrNull(); runOnUiThread { done(e) } }
        else if (s != null) store(auto, s, ::done) else done(null)
    }
    /** Dolphin mete el disco un segundo de juego después de pedírselo. Si en ese momento se carga una partida, se queda sin ninguno. */
    private fun settled(f: () -> Unit) {
        if (frames >= busy) return f()
        val v = game; waiting = true; lifecycleScope.launch { while (game === v && frames < busy) delay(16); if (game === v) { waiting = false; f() } }
    }

    /** Pone la partida automática en un hueco libre, para que no la pise la siguiente. Devuelve cuál, o null si el disco falla. */
    private fun aside(f: File): Int? {
        // Con los cuatro llenos se abre otro, solo para ella. Si tampoco queda ninguno de esos, se cambia por la apartada hace más tiempo.
        val free = (1..MORE).firstOrNull { !slotFile(it).exists() } ?: (SLOTS + 1..MORE).minBy { slotFile(it).lastModified() }
        if (!f.renameTo(slotFile(free))) return null
        File("$base.$free.png").delete(); prefs.edit { putInt(discKey("$free"), prefs.getInt(discKey("auto"), if (twin) 1 else 0)) }; slot = free; saves++; return free
    }

    /** Sigue donde se dejó. Si la última vez el juego se cerró al hacerlo, empieza de cero. */
    private fun resumeAuto() {
        val f = File("$base.auto"); if (!f.exists()) return recite()
        // Que se cerrara la otra vez pudo ser casualidad (la batería, por ejemplo): se prueba dos veces, y la partida no se borra.
        val tries = trying().takeIf { it.exists() }?.readText()?.length ?: 0
        if (tries >= 2) {
            trying().delete(); val free = aside(f); recite()
            return say(if (free == null) "Empieza desde el principio: no se pudo recuperar la última partida" else "La última partida no se pudo abrir. Está en el hueco $free")
        }
        runCatching { trying().writeText("x".repeat(tries + 1)) }; insert(prefs.getInt(discKey("auto"), tray))
        settled {
            if (runCatching { game!!.unserializeState(readState(f)) }.getOrDefault(false)) say("Sigues donde lo dejaste") else {
                trying().delete(); val free = aside(f); recite()
                say(if (free == null) "Empieza desde el principio: no se pudo recuperar la última partida" else "Con estos ajustes no se puede seguir la partida. Está en el hueco $free")
            }
        }
    }

    private fun capture() {
        val v = game ?: return
        if (frames < WARM || waiting) return // Esperando, aún no se ha vuelto a la partida: guardar ahora la pisaría.
        state = runCatching { v.serializeState() }.getOrNull()?.takeIf { it.isNotEmpty() }; keepSram()
    }

    private fun saveSlot() {
        val s = state ?: return say("Este juego no deja guardar en este momento")
        val n = slotOf("save"); val f = slotFile(n); val had = f.exists(); slot = n; say("Guardando…")
        store(f, s) { e ->
            if (e != null) return@store say(unsaved(e) + if (had) ". Lo que había en el hueco $n sigue ahí" else "", 5000)
            keepDisc("$n"); val pic = File("$base.$n.png"); val p = shot
            // Sin foto se puede vivir: si no cabe, al menos que no se quede la de la partida anterior.
            disk.execute { if (p == null || runCatching { pic.outputStream().use { p.compress(Bitmap.CompressFormat.PNG, 90, it) } }.getOrDefault(false) != true) pic.delete(); runOnUiThread { saves++ } }
            saves++; say("Partida guardada en el hueco $n")
        }
    }

    private fun loadSlot() {
        val f = slotFile(slot); if (!f.exists()) return say("El hueco $slot está vacío")
        settleDisk(); val d = prefs.getInt(discKey("$slot"), tray)
        if (sides.size > 1 && d != inserted && d in sides.indices) return turn(d, f)
        playing {
            insert(d); settled { say(if (runCatching { game!!.unserializeState(readState(f)) }.getOrDefault(false)) "Partida cargada" else "No se ha podido cargar esta partida") }
        }
    }

    /** Cierra el menú y espera a que el juego vuelva a moverse, que es cuando se le puede cambiar algo. */
    private fun playing(f: () -> Unit) { menu = false; run(); val at = frames; lifecycleScope.launch { while (frames < at + 2) delay(16); f() } }

    // ---- Menú ----

    fun toggleMenu() { if (leaving) return; if (error.isNotEmpty()) return exit(); if (tune != null) return tuneBack(); if (typing && !menu) return type(false); if (!menu) openMenu() else if (board!!.pick >= 0) board!!.press(Key.B) else close() }

    private fun openMenu() {
        val v = game; if (v == null || frames < WARM || frames < busy || menu) { if (v == null) exit(); return }
        release(); capture()
        val w = 480; val small = Bitmap.createBitmap(w, (w * v.height / v.width).coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        shake(0f); board!!.open(); if (low < 0) due = peak.due; sel = if (slow) items.indexOf("tune") else 0; disc = inserted; disc1 = first; menu = true
        runCatching { PixelCopy.request(v, small, { r -> if (r == PixelCopy.SUCCESS) shot = small; run() }, Handler(Looper.getMainLooper())) }.onFailure { run() }
    }

    fun choose(i: Int) { if (leaving) return; sel = i; act(items[i]) }

    private fun act(id: String) { when (id) {
        "resume" -> toggleMenu()
        "bios" -> pickBios()
        "save" -> saveSlot()
        "load" -> loadSlot()
        // Un disco no puede estar en las dos: si estaba en la otra, se cambian.
        "disc1", "disc" -> if (twin) { val i = if (id == "disc1") disc1 else disc; val was = if (id == "disc1") first else inserted; val to = if (id == "disc1") i * 100 + (if (i == inserted) was else inserted) else (if (i == first) was else first) * 100 + i
            if (i == was) say("Elige otro disco con ◀ ▶") else playing { insert(to); say("Puesto: ${pieceName(i)}. Si el juego lo sigue pidiendo, prueba en la otra disquetera", 5000) } }
        else if (disc == inserted) say("Elige otro disco con ◀ ▶") else if (sides.size > 1) turn(disc) else { val i = disc; playing { insert(i); say("Puesto: ${pieceName(i)}") } }
        "reset" -> if (news().isNotEmpty()) { again = true; scratch = true; exit() } else { menu = false; run(); game?.reset(); recite(); say("Empieza desde el principio") }
        "exit" -> exit()
        "tune" -> { tune = Tune.Ask(peak.file?.lastModified() ?: 0); sel = 0 }
        "keys" -> { close(); if (!menu) type(true) }
        else -> change(id, 1)
    } }

    private fun change(id: String, d: Int) {
        when (id) {
            "save", "load" -> slots(id).let { l -> slot = l[(l.indexOf(slotOf(id)).coerceAtLeast(0) + d + l.size) % l.size] }
            "disc" -> disc = (disc + d + discs) % discs
            "disc1" -> disc1 = (disc1 + d + discs) % discs
            "speed" -> { speed = (speed - 1 + d + 3) % 3 + 1; game?.frameSpeed = speed; Puente.fast(speed) }
            "emu" -> switchCore()
            "panel" -> { flip(); if (panel?.on == true) say("Elige qué sale en la pestaña «Panel»") }
        }
    }

    // ---- Teclado ----

    /** Lo que falta por teclear para que el juego arranque, y desde qué imagen. */
    private var lines = emptyList<Int>()
    private var cue = 0
    private fun recite() { lines = loaded.typing; cue = frames + loaded.pause }
    /** Aprieta y suelta una tecla detrás de otra. */
    private fun dictate() { val n = frames - cue; if (n < 0 || n % 8 != 0) return; val c = lines.getOrNull(n / 16); if (c == null) lines = emptyList() else { if (c and SHIFTED != 0) strike(Keyboard.SHIFT, n % 16 == 0, 0); strike(c and SHIFTED.inv(), n % 16 == 0, 0) } }

    /** El teclado del ordenador, si esta consola lo es. */
    var typer: Typer? = null; private set
    /** El teclado está en la pantalla, debajo del juego. */
    var typing by mutableStateOf(false); private set
    /** Lo que ocupa, en puntos. */
    var deck by mutableIntStateOf(0); private set
    /** Las teclas que aprieta cada botón. Los que no están son del mando del ordenador. */
    private var strokes = emptyMap<Int, Int>()
    private val strikes = Presses()
    /** Aprieta o suelta una tecla. [from]: quién lo hace, porque dos botones pueden llevar la misma. */
    private fun strike(code: Int, down: Boolean, from: Int, last: Boolean = false) { if (code > 0) strikes.set(0, code, 1 shl from, down)?.let { Puente.key(code, it, last) } }
    /** El sitio de cada botón en [strike]. El 0 es del teclado en pantalla. */
    private fun from(k: Int) = Keyboard.BUTTONS.keys.indexOf(k) + 1

    /** Enseña o quita el teclado. El juego sigue, más pequeño, encima de él. */
    fun type(on: Boolean) { val t = typer ?: return; if (on && frames < WARM) return; release(); t.rest(); drift?.cancel(); typing = on; if (!on) deck = 0; fit() }
    fun deck(px: Int) { if (typing && px != deck) { deck = px; fit() } }
    private fun fit() { val v = game ?: return; root.post { v.layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, if (deck > 0) (root.height - deck).coerceAtLeast(1) else MATCH_PARENT, if (deck > 0) Gravity.TOP else Gravity.CENTER) } }

    /** Los botones con el teclado abierto. */
    private fun typeKey(code: Int, down: Boolean) {
        val t = typer ?: return; val k = MENU[code]
        if (t.giving) { if (down) give(code); return }
        if (!down) { if (k == Key.A || k == Key.L || k == Key.R) t.release(); if (k != null && k <= Key.RIGHT) drift?.cancel(); return }
        when (k) {
            Key.UP -> steer(0, -1); Key.DOWN -> steer(0, 1); Key.LEFT -> steer(-1, 0); Key.RIGHT -> steer(1, 0)
            Key.A -> t.press(); Key.B -> type(false); Key.X -> t.press(t.plan.shift); Key.Y -> t.giving = true
            Key.L -> t.press(t.plan.erase); Key.R -> t.press(t.plan.enter)
            else -> {}
        }
    }
    private var drift: Job? = null
    /** Mueve la marca y, si se deja apretado, la sigue moviendo: hay filas de catorce teclas. */
    private fun steer(dx: Int, dy: Int) { drift?.cancel(); val t = typer ?: return; if (dx == 0 && dy == 0) return; t.move(dx, dy); drift = lifecycleScope.launch { delay(330); while (typing && !menu) { t.move(dx, dy); delay(85) } } }

    /** Le da la tecla marcada al botón que se acaba de pulsar. */
    private fun give(code: Int) {
        val t = typer ?: return; val name = Keyboard.BUTTONS[through(code)] ?: return; val o = options.find { it.key == Keyboard.option(name) } ?: return
        t.giving = false; val c = t.current; board?.give(o, "${c.code}")
        say((if (name.length < 3) "El botón ${Keyboard.called(name)}" else Keyboard.called(name)) + " es ahora ${c.said.uppercase()}" + if (choices.alone) ", solo en este juego" else ", en todos los juegos")
    }

    /** Llenar la pantalla: el juego se dibuja con su forma original y Android lo estira al mostrarlo. */
    private fun stretch() { val v = game ?: return; root.post {
        if (app("size") == "fill" && root.height > 0) v.holder.setFixedSize((root.height * core.ratio).toInt(), root.height) else v.holder.setSizeFromLayout()
    } }

    /** Se está guardando para salir: hasta que acabe, los botones no hacen nada. */
    private var leaving = false
    /** La partida automática ya está guardada, y lo que haya pasado después no. */
    private var kept = false
    /** Ya se ha avisado de que no se puede guardar: a la segunda se sale igual. */
    private var warned = false
    /** Guarda y sale. Si no se puede guardar, lo dice y se queda en el juego, para no perder lo jugado. */
    private fun exit() {
        val s = state; if (leaving) return
        if (s == null || !menu || scratch || warned || error.isNotEmpty()) return finish()
        leaving = true
        store(File("$base.auto"), s) { e ->
            leaving = false; if (e == null) { kept = true; if (console.id == "amiga") disk.execute { sweepDisks(base.parentFile!!) }; return@store finish() }
            warned = true; again = false; say(unsaved(e) + ". Si sales ahora, se pierde lo que has jugado", 6000)
        }
    }

    fun say(t: String) = say(t, 2400)
    private fun say(t: String, ms: Long) { toastJob?.cancel(); toast = t; toastJob = lifecycleScope.launch { delay(ms); toast = "" } }

    // ---- Botones ----

    /** Botones apretados en cada jugador. */
    private val held = LinkedHashSet<Pair<Int, Int>>()
    private val pads by lazy { Pads(console.id in Pads.ALONE) }

    private fun key(code: Int, down: Boolean, port: Int) {
        if (down) { held += port to code; plug(port) } else held -= port to code
        val k = through(code)
        if (code == turbo) { if (down) { autoOn = true; auto += port to k } else auto -= port to k }
        push(k, down, port)
    }
    /** El botón por el que se cambia [code] en los ajustes. */
    private fun through(code: Int): Int { val k = if (swap) SWAP[code] ?: code else code; return if (shoulders) SHOULDERS[k] ?: k else k }
    /** Lleva un botón al juego: como tecla, si es un ordenador y tiene una, o como botón del mando. */
    private fun push(k: Int, down: Boolean, port: Int) {
        val t = if (port == 0) strokes[k] else null
        if (t != null) strike(t, down, from(k)) else if (typer == null || k != KeyEvent.KEYCODE_BUTTON_SELECT) send(core.map[k] ?: k, down, port, 1)
    }

    /** Botones automáticos que se están manteniendo, y si ahora les toca estar apretados. */
    private val auto = HashSet<Pair<Int, Int>>()
    private var autoOn = false

    private val presses = Presses()
    /** Aprieta o suelta un botón del emulador. [from]: 1 si es el botón de verdad y 2 si es la palanca derecha. */
    private fun send(k: Int, down: Boolean, port: Int, from: Int) { presses.set(port, k, from, down)?.let { game?.sendKeyEvent(if (it) KeyEvent.ACTION_DOWN else KeyEvent.ACTION_UP, k, port) } }

    /** La palanca derecha de cada jugador, cuando hace de botones. */
    private val sticks = Array(Pads.MAX) { Stick() }
    /** Aprieta los botones hacia los que apunta. No pasan por «Botones A/B y X/Y»: arriba es siempre el de arriba. */
    private fun aim(s: Stick, port: Int) { for ((k, on) in listOf(KeyEvent.KEYCODE_BUTTON_X to (s.y < 0), KeyEvent.KEYCODE_BUTTON_B to (s.y > 0), KeyEvent.KEYCODE_BUTTON_Y to (s.x < 0), KeyEvent.KEYCODE_BUTTON_A to (s.x > 0))) send(k, on, port, 2) }

    private val axes = HashMap<Int, Pair<Int, Int>>()
    private fun axesOf(d: InputDevice?) = if (d == null) MotionEvent.AXIS_Z to MotionEvent.AXIS_RZ else axes.getOrPut(d.id) { rightAxes { d.getMotionRange(it, InputDevice.SOURCE_JOYSTICK) != null } }

    /** El último mando que ha apretado algo, y cuándo. */
    private val hands = Hands()
    /** Un mando que se apaga o se queda sin pilas a media partida: el juego se para solo, porque ya no se le puede mandar nada. */
    private val watcher = object : InputManager.InputDeviceListener {
        override fun onInputDeviceAdded(id: Int) { if (menu && hands.away && InputDevice.getDevice(id)?.supportsSource(InputDevice.SOURCE_GAMEPAD) == true) { hands.away = false; say("Mando conectado. Puedes seguir jugando", 4000) } }
        override fun onInputDeviceChanged(id: Int) {}
        override fun onInputDeviceRemoved(id: Int) {
            axes.remove(id); if (!hands.lost(id, android.os.SystemClock.uptimeMillis()) || tune != null || error.isNotEmpty() || leaving || !resumed) return
            if (!menu) openMenu(); if (menu) say("El mando se ha desconectado. El juego está en pausa", 8000)
        }
    }

    /** Se está jugando con el mando [d]. */
    private fun hand(d: InputDevice?) { if (d != null) hands.used(d.id, android.os.SystemClock.uptimeMillis(), android.os.Build.VERSION.SDK_INT < 29 || d.isExternal) }

    /** Los teclados y botones sueltos (número 0) son siempre del jugador 1; los mandos, según [Pads]. */
    private fun port(e: android.view.InputEvent, press: Boolean) = e.device.let { d ->
        if (press) hand(d)
        if (d == null || d.controllerNumber == 0) 0 else pads.port(if (android.os.Build.VERSION.SDK_INT >= 29 && !d.isExternal) Pads.BUILT_IN else d.descriptor, press)
    }

    private val plugged = HashSet<Int>()

    /** Conecta el mando de un jugador en los emuladores que lo piden. El tipo 1 es el mando normal; el de Wii lo decide el ajuste del menú. */
    private fun plug(port: Int) { val v = game ?: return; if (core.plug && frames > 0 && plugged.add(port)) v.queueEvent { v.setControllerType(port, 1) } }

    /** Suelta todo antes de abrir el menú: lo que se suelte con él abierto ya no llega al juego. */
    private fun release() {
        held.toList().forEach { (p, k) -> key(k, false, p) }
        sticks.forEachIndexed { p, s -> s.move(0f, 0f); aim(s, p) }; cross(0, 0); typer?.rest()
        val v = game ?: return
        for (p in 0 until Pads.MAX) for (s in listOf(GLRetroView.MOTION_SOURCE_DPAD, GLRetroView.MOTION_SOURCE_ANALOG_LEFT, GLRetroView.MOTION_SOURCE_ANALOG_RIGHT)) v.sendMotionEvent(s, 0f, 0f, p)
    }

    // El aviso de Lint es el mismo que en [MainActivity].
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        val down = e.action == KeyEvent.ACTION_DOWN
        if (e.keyCode == KeyEvent.KEYCODE_ESCAPE || e.keyCode == KeyEvent.KEYCODE_BUTTON_MODE) { if (down && e.repeatCount == 0) toggleMenu(); return true }
        val k = KEYS[e.keyCode] ?: return super.dispatchKeyEvent(e)
        if (tune != null) { if (down && e.repeatCount == 0) MENU[k]?.let(::tuneKey); return true }
        if (menu || error.isNotEmpty()) { if (down) { hand(e.device); menuKey(k, e.repeatCount > 0) }; return true }
        if (e.repeatCount > 0) return true
        val p = port(e, down) ?: return true
        if (typer != null) {
            // Select solo, sin nada más, saca y quita el teclado. Se mira al soltarlo, porque con otros botones es otra cosa.
            if (k == KeyEvent.KEYCODE_BUTTON_SELECT) { if (down) lone = true else if (lone) { held -= p to k; if (typer!!.giving) typer!!.giving = false else type(!typing); return true } } else if (down) { lone = false; if (typing && p to KeyEvent.KEYCODE_BUTTON_SELECT !in held) { typeKey(k, true); return true } }
            else if (typing && p to k !in held) { typeKey(k, false); return true }
        }
        // Al soltarlo no hace falta mirar nada: para el juego no estaba apretado.
        if (down && k == peek && p to KeyEvent.KEYCODE_BUTTON_SELECT in held) { flip(); return true }
        key(k, down, p)
        // Select y Start a la vez: el menú, por si la consola no tiene botón Atrás.
        if (down && p to KeyEvent.KEYCODE_BUTTON_SELECT in held && p to KeyEvent.KEYCODE_BUTTON_START in held) openMenu()
        return true
    }

    private fun menuKey(key: Int, again: Boolean) {
        val n = items.size; val k = MENU[key] ?: return; val b = board; if (leaving) return
        if (again && k > Key.RIGHT) return
        if (error.isEmpty() && b != null && (b.tab != Tab.GAME || k == Key.L || k == Key.R)) { if (!b.press(k) && (k == Key.B || k == Key.START)) toggleMenu(); return }
        when (k) {
            Key.UP -> sel = (sel - 1 + n) % n
            Key.DOWN -> sel = (sel + 1) % n
            Key.LEFT -> if (error.isEmpty()) change(items[sel], -1) else sel = (sel - 1 + n) % n
            Key.RIGHT -> if (error.isEmpty()) change(items[sel], 1) else sel = (sel + 1) % n
            Key.A -> act(items[sel])
            Key.B, Key.START -> toggleMenu()
            else -> {}
        }
    }

    /** Select se ha apretado sin ningún otro botón. */
    private var lone = false

    /** La cruceta, cuando sus direcciones llevan teclas. Devuelve lo que queda para el mando. */
    private fun cross(dx: Int, dy: Int): Pair<Int, Int> {
        if (strokes.isEmpty()) return dx to dy
        fun taken(k: Int, on: Boolean) = strokes[k].let { t -> if (t != null) strike(t, on, from(k) + Keyboard.BUTTONS.size); t != null }
        val l = taken(KeyEvent.KEYCODE_DPAD_LEFT, dx < 0); val r = taken(KeyEvent.KEYCODE_DPAD_RIGHT, dx > 0); val u = taken(KeyEvent.KEYCODE_DPAD_UP, dy < 0); val d = taken(KeyEvent.KEYCODE_DPAD_DOWN, dy > 0)
        return (if (dx < 0 && l || dx > 0 && r) 0 else dx) to (if (dy < 0 && u || dy > 0 && d) 0 else dy)
    }

    private var stick = 0 to 0
    override fun dispatchGenericMotionEvent(e: MotionEvent): Boolean {
        if (!e.isFromSource(InputDevice.SOURCE_JOYSTICK) || e.action != MotionEvent.ACTION_MOVE) return super.dispatchGenericMotionEvent(e)
        fun ax(a: Int) = e.getAxisValue(a)
        fun step(v: Float) = if (abs(v) > .5f) sign(v).toInt() else 0
        var lx = ax(MotionEvent.AXIS_X); var ly = ax(MotionEvent.AXIS_Y)
        var dx = step(ax(MotionEvent.AXIS_HAT_X)); var dy = step(ax(MotionEvent.AXIS_HAT_Y))
        val (h, w) = axesOf(e.device); var rx = ax(h); var ry = ax(w)
        val inMenu = menu || error.isNotEmpty() || tune != null
        if (!inMenu && core.analog) { shaped(lx, ly, dead, force).let { lx = it.first; ly = it.second }; shaped(rx, ry, dead, force).let { rx = it.first; ry = it.second } }
        // En las consolas sin palanca, la palanca hace de cruceta.
        if (!core.analog || both || inMenu) { if (dx == 0) dx = step(lx); if (dy == 0) dy = step(ly) }
        if (inMenu) {
            // Lo mismo que con la cruceta: al optimizar se mueve por sus botones, y no por los del menú que hay debajo.
            if (dx to dy != stick) (if (dy < 0) KeyEvent.KEYCODE_DPAD_UP else if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else if (dx < 0) KeyEvent.KEYCODE_DPAD_LEFT else if (dx > 0) KeyEvent.KEYCODE_DPAD_RIGHT else null)?.let { k ->
                if (tune != null) tuneKey(MENU.getValue(k)) else menuKey(k, false)
            }
            stick = dx to dy; return true
        }
        if (typing) { if (dx to dy != stick) { if (typer!!.giving) { if (dx != 0 || dy != 0) give(if (dy < 0) KeyEvent.KEYCODE_DPAD_UP else if (dy > 0) KeyEvent.KEYCODE_DPAD_DOWN else if (dx < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT) } else steer(dx, dy) }; stick = dx to dy; return true }
        stick = dx to dy
        val left = maxOf(ax(MotionEvent.AXIS_LTRIGGER), ax(MotionEvent.AXIS_BRAKE)); val right = maxOf(ax(MotionEvent.AXIS_RTRIGGER), ax(MotionEvent.AXIS_GAS))
        // Una palanca que tiembla sin que nadie la toque no cuenta como apretar algo.
        val press = dx != 0 || dy != 0 || left > .5f || right > .5f || listOf(lx, ly, rx, ry).any { abs(it) > .5f }
        val v = game ?: return true; val p = port(e, press) ?: return true
        if (press) plug(p)
        val mode = aim; val s = sticks[p]; s.move(rx, ry)
        if (mode == Right.BUTTONS) aim(s, p) else if (mode == Right.CROSS) { if (dx == 0) dx = s.x; if (dy == 0) dy = s.y }
        if (p == 0) cross(dx, dy).let { dx = it.first; dy = it.second }
        v.sendMotionEvent(GLRetroView.MOTION_SOURCE_DPAD, dx.toFloat(), dy.toFloat(), p)
        if (core.analog) v.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_LEFT, lx, ly, p)
        if (mode == Right.OWN) v.sendMotionEvent(GLRetroView.MOTION_SOURCE_ANALOG_RIGHT, rx, ry, p)
        for ((k, t) in listOf(KeyEvent.KEYCODE_BUTTON_L2 to left, KeyEvent.KEYCODE_BUTTON_R2 to right))
            if ((t > .5f) != (p to k in held)) key(k, t > .5f, p)
        return true
    }

    // ---- Vida de la pantalla ----

    override fun onResume() { super.onResume(); resumed = true; kept = false; warned = false; if (error.isEmpty()) mark(if (testing) "probando" else "jugando"); run() }

    override fun onPause() {
        // Con las pruebas o su resultado delante, la partida ya está guardada y lo que hay en marcha no vale. Si se sale, se dejan las pruebas.
        if (parting.isNotEmpty() || tune != null && tune !is Tune.Ask) {
            if (parting.isEmpty()) { testing = false; book.end(); finish() }
            resumed = false; shake(0f); mark(parting.ifEmpty { "bien" }); return super.onPause()
        }
        if (error.isEmpty() && game != null) {
            // Con el menú abierto, la partida ya se capturó al abrirlo.
            if (!menu) capture()
            if (scratch) { File("$base.auto").delete(); trying().delete() }
        }
        val how = if (!again) "bien" else if (choices.alone) "repetir" else "repetir todos"; val s = state.takeIf { error.isEmpty() && game != null && !scratch && !kept }
        shake(0f); resumed = false; run()
        if (s == null) { if (kept) { keepDisc("auto"); trying().delete() }; mark(how) } else {
            // Comprimir y escribir una partida grande puede tardar segundos. El launcher ya se ve mientras tanto, y sabe que tiene que esperar.
            mark("guardando"); val f = File("$base.auto"); val t = trying(); val d = discKey("auto").takeIf { discs > 1 }; val n = tray
            disk.execute {
                val e = runCatching { writeState(f, s) }.exceptionOrNull(); if (e != null) android.util.Log.w("Cartucho", "guardar al salir: $e")
                if (e == null) { if (d != null) prefs.edit(commit = true) { putInt(d, n) }; t.delete() }
                if (!resumed) mark(if (e == null) how else if (full(e)) "sin sitio" else "sin guardar")
            }
        }
        super.onPause()
    }

    override fun onDestroy() { getSystemService(InputManager::class.java).unregisterInputDeviceListener(watcher); super.onDestroy() }

    override fun onStop() {
        super.onStop()
        // Cada partida estrena proceso: los núcleos no siempre se limpian bien al cerrarse.
        if (isFinishing) { settleDisk(); if (!core.analog) runCatching { owner.reg.currentState = Lifecycle.State.DESTROYED }; android.os.Process.killProcess(android.os.Process.myPid()) }
    }

    override fun onWindowFocusChanged(focus: Boolean) { super.onWindowFocusChanged(focus); if (focus) { root.requestFocus(); fullScreen() } }

    companion object {
        const val SLOTS = 4
        /** El mando normal, según los emuladores. */
        private const val PAD = 1
        /** El primero de los dos mandos de Sinclair. */
        private const val SINCLAIR = "Sinclair 1"
        /** Hasta qué hueco se usa para apartar partidas cuando los demás están llenos. */
        private const val MORE = 9
        /** Fotogramas que se dejan pasar antes de tocar la partida: algunos núcleos aún no están listos. */
        private const val WARM = 10
        /** Imágenes que se espera a que entre un disco: algo más de un segundo, también a 50 por segundo. */
        private const val SPIN = 80
        /** Fotogramas que tiene que aguantar un juego con unos ajustes nuevos para darlos por buenos. */
        private const val PROOF = WARM + 180
        /** Las veces que se guarda el momento más lento en una sentada: hacerlo para el juego un instante. */
        private const val PEAKS = 3
        private fun shaderOf(v: String?) = when (v) { "soft" -> ShaderConfig.Default; "edge" -> ShaderConfig.CUT2(); "crt" -> ShaderConfig.CRT; "lcd" -> ShaderConfig.LCD; else -> ShaderConfig.Sharp }
        private val TURBO = mapOf("a" to KeyEvent.KEYCODE_BUTTON_A, "b" to KeyEvent.KEYCODE_BUTTON_B, "x" to KeyEvent.KEYCODE_BUTTON_X, "y" to KeyEvent.KEYCODE_BUTTON_Y, "l1" to KeyEvent.KEYCODE_BUTTON_L1, "r1" to KeyEvent.KEYCODE_BUTTON_R1)
        private val SHOULDERS = mapOf(
            KeyEvent.KEYCODE_BUTTON_L1 to KeyEvent.KEYCODE_BUTTON_L2, KeyEvent.KEYCODE_BUTTON_L2 to KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1 to KeyEvent.KEYCODE_BUTTON_R2, KeyEvent.KEYCODE_BUTTON_R2 to KeyEvent.KEYCODE_BUTTON_R1,
        )
        /** Los botones con el menú abierto. */
        private val MENU = mapOf(
            KeyEvent.KEYCODE_DPAD_UP to Key.UP, KeyEvent.KEYCODE_DPAD_DOWN to Key.DOWN, KeyEvent.KEYCODE_DPAD_LEFT to Key.LEFT, KeyEvent.KEYCODE_DPAD_RIGHT to Key.RIGHT,
            KeyEvent.KEYCODE_BUTTON_A to Key.A, KeyEvent.KEYCODE_BUTTON_B to Key.B, KeyEvent.KEYCODE_BUTTON_X to Key.X, KeyEvent.KEYCODE_BUTTON_Y to Key.Y,
            KeyEvent.KEYCODE_BUTTON_L1 to Key.L, KeyEvent.KEYCODE_BUTTON_R1 to Key.R, KeyEvent.KEYCODE_BUTTON_START to Key.START,
        )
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
