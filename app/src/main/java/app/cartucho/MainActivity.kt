package app.cartucho

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope

fun Activity.fullScreen() {
    WindowCompat.setDecorFitsSystemWindows(window, false)
    WindowInsetsControllerCompat(window, window.decorView).run {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        hide(WindowInsetsCompat.Type.systemBars())
    }
}

class MainActivity : ComponentActivity() {
    private lateinit var app: App
    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { app.folderChosen(it) }
    private val asker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { app.device.read(); app.homeAnswered() }
    private val files = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { app.biosChosen(it) }
    private val copy = registerForActivityResult(ActivityResultContracts.OpenDocument()) { app.rescue.chosen(it) }
    private lateinit var root: Root
    private var started = false

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        // Android puede abrir otra copia al usarlo como pantalla principal: solo se queda la última.
        // Si Android ha rehecho esta misma (otro idioma, otro tamaño de letra), la de antes ya no existe: cerrarla cerraría esta.
        lastOne?.get()?.takeUnless { it.isDestroyed }?.finish(); lastOne = java.lang.ref.WeakReference(this)
        app = App(applicationContext, lifecycleScope, object : App.Host {
            override fun pickFolder() = attempt("Esta consola no tiene selector de carpetas") { picker.launch(null) }
            override fun pickBios() = attempt("Esta consola no tiene selector de archivos") { files.launch(arrayOf("*/*")) }
            override fun pickCopy() = attempt("Esta consola no tiene selector de archivos") { copy.launch(arrayOf("application/zip", "application/octet-stream")) }
            override fun open(i: Intent) = attempt("Esta consola no tiene esa pantalla") { startActivity(i) }
            override fun play(i: Intent): Boolean { var ok = false; attempt("No se puede abrir este juego") { startActivity(i); ok = true }; return ok }
            override fun askHome(i: Intent) = attempt("Esta consola no deja cambiar la pantalla principal") { asker.launch(i) }
        })
        root = Root(this).apply { isFocusableInTouchMode = true; defaultFocusHighlightEnabled = false; addView(ComposeView(context).apply { setParentCompositionContext(createLifecycleAwareWindowRecomposer(Motion(context) { app.option("motion") == 1 }, lifecycle)); setContent { androidx.compose.foundation.layout.Box {
            Ui(app)
            // Entre prueba y prueba el juego se cierra: aquí se sigue viendo la misma pantalla, con cualquier tema.
            app.tuning?.let { g -> TuneScreen(CONSOLES.first { it.id == g.console }, g.title, Tune.Run("Abriendo el juego otra vez", app.tuneStep), emptyList(), 0, {}, app::stopTuning) }
        } } }) }
        setContentView(root); root.requestFocus()
        // Desde Android 16 el botón Atrás ya no llega como tecla.
        onBackPressedDispatcher.addCallback(this) { app.press(Key.B) }
    }

    /**
     * Recoge los botones antes que Android: si no, la primera pulsación de la cruceta después de tocar
     * la pantalla se pierde, porque el sistema la gasta en salir del modo táctil.
     */
    private inner class Root(c: Context) : FrameLayout(c) {
        override fun dispatchKeyEventPreIme(e: KeyEvent) = handle(e) || super.dispatchKeyEventPreIme(e)
    }

    /** Hay consolas con un Android recortado al que le faltan pantallas: se avisa en vez de cerrarse. */
    private fun attempt(problem: String, f: () -> Unit) {
        try { f() } catch (e: android.content.ActivityNotFoundException) { app.say(problem) } catch (e: SecurityException) { app.say(problem) }
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); if (i.hasCategory(Intent.CATEGORY_HOME)) app.goHome() }
    override fun onStart() { super.onStart(); app.device.start(); app.peek() }
    override fun onStop() { super.onStop(); app.device.stop() }

    override fun onResume() {
        super.onResume()
        // Al volver (por ejemplo, tras copiar juegos) se vuelve a mirar la carpeta.
        app.device.read(); app.refreshApps()
        if (started) app.refreshIfOld(); started = true
        app.back2front()
    }

    override fun onWindowFocusChanged(focus: Boolean) {
        super.onWindowFocusChanged(focus)
        if (!focus) return
        root.requestFocus(); fullScreen()
        // Al cerrarse un diálogo del sistema, Android vuelve a enseñar las barras un instante después.
        root.postDelayed({ if (hasWindowFocus()) fullScreen() }, 500)
    }

    // Es la función de siempre de Android. Lint avisa porque androidx la marca como suya, pero no hay otra manera de recoger los botones aquí.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(e: KeyEvent) = handle(e) || super.dispatchKeyEvent(e)

    private fun handle(e: KeyEvent): Boolean {
        val k = KEYS[e.keyCode] ?: return false
        val arrow = k <= Key.RIGHT
        if (e.action == KeyEvent.ACTION_DOWN && (arrow || e.repeatCount == 0)) app.press(k)
        return true
    }

    private companion object {
        val KEYS = mapOf(
            KeyEvent.KEYCODE_DPAD_UP to Key.UP, KeyEvent.KEYCODE_DPAD_DOWN to Key.DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT to Key.LEFT, KeyEvent.KEYCODE_DPAD_RIGHT to Key.RIGHT,
            KeyEvent.KEYCODE_BUTTON_A to Key.A, KeyEvent.KEYCODE_ENTER to Key.A, KeyEvent.KEYCODE_DPAD_CENTER to Key.A, KeyEvent.KEYCODE_NUMPAD_ENTER to Key.A,
            KeyEvent.KEYCODE_BUTTON_B to Key.B, KeyEvent.KEYCODE_BACK to Key.B, KeyEvent.KEYCODE_ESCAPE to Key.B, KeyEvent.KEYCODE_DEL to Key.B,
            KeyEvent.KEYCODE_BUTTON_X to Key.X, KeyEvent.KEYCODE_X to Key.X, KeyEvent.KEYCODE_BUTTON_Y to Key.Y, KeyEvent.KEYCODE_Y to Key.Y,
            KeyEvent.KEYCODE_BUTTON_L1 to Key.L, KeyEvent.KEYCODE_Q to Key.L, KeyEvent.KEYCODE_BUTTON_R1 to Key.R, KeyEvent.KEYCODE_E to Key.R,
            KeyEvent.KEYCODE_BUTTON_L2 to Key.L2, KeyEvent.KEYCODE_PAGE_UP to Key.L2, KeyEvent.KEYCODE_BUTTON_R2 to Key.R2, KeyEvent.KEYCODE_PAGE_DOWN to Key.R2,
            KeyEvent.KEYCODE_BUTTON_START to Key.START, KeyEvent.KEYCODE_SPACE to Key.START, KeyEvent.KEYCODE_BUTTON_SELECT to Key.SELECT,
        )
    }
}

private var lastOne: java.lang.ref.WeakReference<MainActivity>? = null
