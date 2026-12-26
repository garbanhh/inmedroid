package app.cartucho

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Una tecla. [code] es el número que le da Libretro y [wide], lo ancha que es. [alt] es lo que sale de ella con la otra mayúscula.
 * [stays]: se queda apretada hasta la siguiente, porque con el mando no se pueden apretar dos a la vez. [said] es su nombre en los avisos y en los ajustes.
 */
class Cap(val label: String, val code: Int, val wide: Float = 1f, val alt: String = "", val stays: Boolean = false, val said: String = label, val color: Long = 0)

/**
 * ZX81: casi la mitad de los juegos se grabaron sin que arrancaran solos, y había que escribir RUN al terminar de cargar. Lo dice el propio juego:
 * el sitio por el que tenía que seguir es el final del programa. Son dos teclas, porque en aquel ordenador cada palabra tenía la suya.
 */
internal fun unstarted(p: ByteArray): Boolean {
    // Lo guardado empieza en la dirección 4009.
    fun word(at: Int): Int { val i = at - 0x4009; return (p[i].toInt() and 255) or ((p[i + 1].toInt() and 255) shl 8) }
    return p.size > 0x74 && word(0x4029) == word(0x400C)
}
internal val RUN = listOf('r'.code, Keyboard.ENTER)

/** El teclado de un ordenador. [shift], [enter] y [erase] son las teclas que tienen su propio botón, para no ir a buscarlas. */
class Keyboard(val rows: List<List<Cap>>, val shift: Cap, val enter: Cap, val erase: Cap, val body: Long, val key: Long, val ink: Long,
    /** Lo que hace de fábrica cada botón: una tecla o [NATIVE], lo que diga el emulador. */
    val buttons: Map<String, Int>,
    /** Cómo se llama en los ajustes lo que hace el emulador con un botón. */
    val native: Map<String, String> = emptyMap()) {
    val caps = rows.flatten()
    fun cap(code: Int) = caps.find { it.code == code }

    companion object {
        /** Lo que diga el emulador: casi siempre, el mando del ordenador. */
        const val NATIVE = 0
        const val NOTHING = -1
        const val UP = 273; const val DOWN = 274; const val RIGHT = 275; const val LEFT = 276
        const val ENTER = 13; const val SPACE = 32; const val ERASE = 8; const val SHIFT = 304
        const val F1 = 282

        /** Los botones a los que se les puede dar una tecla, con su nombre en los ajustes. */
        val BUTTONS = linkedMapOf(
            KeyEvent.KEYCODE_BUTTON_A to "a", KeyEvent.KEYCODE_BUTTON_B to "b", KeyEvent.KEYCODE_BUTTON_X to "x", KeyEvent.KEYCODE_BUTTON_Y to "y",
            KeyEvent.KEYCODE_BUTTON_L1 to "l1", KeyEvent.KEYCODE_BUTTON_R1 to "r1", KeyEvent.KEYCODE_BUTTON_L2 to "l2", KeyEvent.KEYCODE_BUTTON_R2 to "r2", KeyEvent.KEYCODE_BUTTON_START to "start",
            KeyEvent.KEYCODE_DPAD_UP to "up", KeyEvent.KEYCODE_DPAD_DOWN to "down", KeyEvent.KEYCODE_DPAD_LEFT to "left", KeyEvent.KEYCODE_DPAD_RIGHT to "right",
        )
        fun called(name: String) = when (name) { "up" -> "Arriba"; "down" -> "Abajo"; "left" -> "Izquierda"; "right" -> "Derecha"; else -> name.uppercase() }
        /** El ajuste donde se apunta la tecla de un botón. */
        fun option(name: String) = "app_k_$name"
        /** Las cuatro direcciones y el disparo con las teclas de siempre en los juegos que no miraban el mando. Son valores del ajuste «Mando». */
        val PRESETS = mapOf("qaop" to mapOf("up" to 'q'.code, "down" to 'a'.code, "left" to 'o'.code, "right" to 'p'.code, "a" to SPACE),
            "arrows" to mapOf("up" to UP, "down" to DOWN, "left" to LEFT, "right" to RIGHT, "a" to SPACE))
        internal val WAYS = setOf("up", "down", "left", "right")

        /** Una fila de letras: «QWERTY». [alt], lo que sale de cada una con la otra mayúscula, separado por espacios. */
        private fun letters(s: String, alt: String = ""): List<Cap> { val a = alt.split(' '); return s.mapIndexed { i, c -> Cap("$c", c.lowercaseChar().code, alt = a.getOrElse(i) { "" }) } }
        private fun space(wide: Float, label: String = "SPACE") = Cap(label, SPACE, wide, said = "Espacio")
        private val erase = Cap("DEL", ERASE, 1.4f, said = "Borrar")
        private val arrows = listOf(Cap("▲", UP, said = "Cursor arriba"), Cap("▼", DOWN, said = "Cursor abajo"), Cap("◀", LEFT, said = "Cursor izquierda"), Cap("▶", RIGHT, said = "Cursor derecha"))

        private val spectrum = run {
            val caps = Cap("CAPS", SHIFT, 1.3f, stays = true, said = "Caps Shift"); val enter = Cap("ENTER", ENTER, 1.3f, said = "Enter")
            Keyboard(listOf(
                letters("1234567890", "! @ # $ % & ' ( ) _"),
                letters("QWERTYUIOP", "<= <> >= < > AND OR AT ; \""),
                letters("ASDFGHJKL", "STOP NOT STEP TO THEN ↑ - + =") + enter,
                listOf(caps) + letters("ZXCVBNM", ": £ ? / * , .") + Cap("SYMBOL", 305, 1.4f, stays = true, said = "Symbol Shift", color = 0xFFD8322E) + space(1.6f),
            ), caps, enter, erase, 0xFF17181B, 0xFF565B66, 0xFFFFFFFF,
                mapOf("x" to '0'.code, "y" to SPACE, "l1" to '1'.code, "r1" to '2'.code, "l2" to '3'.code, "r2" to '4'.code, "start" to ENTER), mapOf("a" to "Disparo", "b" to "Arriba"))
        }
        private val zx81 = run {
            val caps = Cap("SHIFT", SHIFT, 1.3f, stays = true, said = "Shift", color = 0xFFC93A34); val enter = Cap("NEW LINE", ENTER, 1.5f, said = "New Line")
            Keyboard(listOf(
                letters("1234567890", "EDIT AND THEN TO ← ↓ ↑ → GRA DEL"),
                letters("QWERTYUIOP", "\"\" OR STEP <= <> >= \$ ( ) \""),
                letters("ASDFGHJKL", "STOP LPR SLOW FAST LLI ** - + =") + enter,
                listOf(caps) + letters("ZXCVBNM", ": ; ? / * < >") + Cap(".", 46, alt = ",", said = "Punto") + space(1.7f),
            ), caps, enter, erase, 0xFF101113, 0xFF2A2C30, 0xFFF2F2F2,
                mapOf("y" to SPACE, "start" to ENTER), mapOf("a" to "Automático", "b" to "Automático"))
        }
        private val cpc = run {
            val caps = Cap("SHIFT", SHIFT, 1.5f, stays = true, said = "Shift", color = 0xFF2E8B57); val enter = Cap("RETURN", ENTER, 1.9f, said = "Return", color = 0xFF2F5FB3)
            Keyboard(listOf(
                listOf(Cap("ESC", 27, 1.3f, said = "Escape", color = 0xFFC93A34)) + (1..9).map { Cap("F$it", 256 + it) } + Cap("F0", 256) + arrows,
                letters("1234567890", "! \" # $ % & ' ( ) _") + Cap("-", 45, alt = "=", said = "Menos") + Cap("^", 61, alt = "£", said = "Acento ^") + Cap("CLR", 127, 1.3f, said = "Clr") + erase,
                listOf(Cap("TAB", 9, 1.3f, said = "Tab", color = 0xFF2E8B57)) + letters("QWERTYUIOP") + Cap("@", 91, alt = "|", said = "Arroba") + Cap("[", 93, alt = "{", said = "Corchete [") + Cap("COPY", 308, 1.3f, said = "Copy", color = 0xFF2E8B57),
                listOf(Cap("CTRL", 306, 1.3f, stays = true, said = "Control", color = 0xFF2E8B57)) + letters("ASDFGHJKL") + Cap(":", 59, alt = "*", said = "Dos puntos") + Cap(";", 39, alt = "+", said = "Punto y coma") + enter,
                listOf(caps) + letters("ZXCVBNM") + Cap(",", 44, alt = "<", said = "Coma") + Cap(".", 46, alt = ">", said = "Punto") + Cap("/", 96, alt = "?", said = "Barra /") + Cap("\\", 47, alt = "`", said = "Barra \\") + space(2f),
            ), caps, enter, erase, 0xFF26282D, 0xFF4B4F58, 0xFFFFFFFF, mapOf("start" to ENTER),
                mapOf("a" to "Disparo", "b" to "Segundo disparo", "y" to "Automático (Espacio)", "l1" to "Automático (Control)", "r1" to "Automático (Enter)", "l2" to "Automático (F1)", "r2" to "Automático (F2)"))
        }
        private val c64 = run {
            val caps = Cap("SHIFT", SHIFT, 1.6f, stays = true, said = "Shift"); val enter = Cap("RETURN", ENTER, 2f, said = "Return")
            Keyboard(listOf(
                listOf(Cap("F1", F1, 1.2f, "F2", color = 0xFF8C7347), Cap("F3", F1 + 2, 1.2f, "F4", color = 0xFF8C7347), Cap("F5", F1 + 4, 1.2f, "F6", color = 0xFF8C7347), Cap("F7", F1 + 6, 1.2f, "F8", color = 0xFF8C7347),
                    Cap("▼", DOWN, alt = "▲", said = "Cursor abajo"), Cap("▶", RIGHT, alt = "◀", said = "Cursor derecha"), Cap("RUN/STOP", 27, 1.8f, said = "Run/Stop"), Cap("CTRL", 9, 1.3f, stays = true, said = "Control"), Cap("C=", 306, stays = true, said = "Commodore"), Cap("HOME", 278, 1.3f, "CLR", said = "Clr/Home")),
                listOf(Cap("←", 96, said = "Flecha ←")) + letters("1234567890", "! \" # $ % & ' ( ) ") + Cap("+", 45, said = "Más") + Cap("-", 61, said = "Menos") + Cap("£", 279, said = "Libra") + erase,
                letters("QWERTYUIOP") + Cap("@", 91, said = "Arroba") + Cap("*", 93, said = "Asterisco") + Cap("↑", 92, said = "Flecha ↑") + Cap("RESTORE", 280, 1.8f, said = "Restore"),
                letters("ASDFGHJKL") + Cap(":", 59, alt = "[", said = "Dos puntos") + Cap(";", 39, alt = "]", said = "Punto y coma") + Cap("=", 281, said = "Igual") + enter,
                listOf(caps) + letters("ZXCVBNM") + Cap(",", 44, alt = "<", said = "Coma") + Cap(".", 46, alt = ">", said = "Punto") + Cap("/", 47, alt = "?", said = "Barra") + space(2.6f),
            ), caps, enter, erase, 0xFFC9B48E, 0xFF4A3D33, 0xFFF6EEDF,
                mapOf("x" to ENTER, "y" to SPACE, "l1" to F1 + 2, "r1" to F1 + 4, "l2" to F1 + 6, "r2" to 27, "start" to F1), mapOf("a" to "Disparo", "b" to "Arriba"))
        }
        private val msx = run {
            val caps = Cap("SHIFT", SHIFT, 1.7f, stays = true, said = "Shift"); val enter = Cap("RETURN", ENTER, 1.9f, said = "Return")
            Keyboard(listOf(
                (0..4).map { Cap("F${it + 1}", F1 + it, 1.1f, "F${it + 6}", color = 0xFF7C828C) } + Cap("STOP", 279, 1.3f, said = "Stop", color = 0xFFB83A34) + Cap("CLS", 278, 1.1f, said = "Cls/Home", color = 0xFF7C828C) + Cap("SELECT", 280, 1.5f, said = "Select", color = 0xFF7C828C) + Cap("INS", 277, 1.1f, said = "Ins", color = 0xFF7C828C) + Cap("DEL", 127, 1.1f, said = "Del", color = 0xFF7C828C) + arrows,
                listOf(Cap("ESC", 27, 1.2f, said = "Escape")) + letters("1234567890", "! \" # $ % & ' ( )") + Cap("-", 45, alt = "=", said = "Menos") + Cap("^", 61, said = "Acento ^") + Cap("\\", 92, alt = "|", said = "Barra \\") + Cap("BS", ERASE, 1.2f, said = "Borrar"),
                listOf(Cap("TAB", 9, 1.3f, said = "Tab")) + letters("QWERTYUIOP") + Cap("@", 96, said = "Arroba") + Cap("[", 91, alt = "{", said = "Corchete [") + Cap("GRAPH", 308, 1.4f, stays = true, said = "Graph"),
                listOf(Cap("CTRL", 306, 1.4f, stays = true, said = "Control")) + letters("ASDFGHJKL") + Cap(";", 59, alt = "+", said = "Punto y coma") + Cap(":", 39, alt = "*", said = "Dos puntos") + enter,
                listOf(caps) + letters("ZXCVBNM") + Cap(",", 44, alt = "<", said = "Coma") + Cap(".", 46, alt = ">", said = "Punto") + Cap("/", 47, alt = "?", said = "Barra /") + Cap("CAPS", 301, 1.2f, said = "Bloq Mayús") + space(2.4f),
            ), caps, enter, Cap("BS", ERASE, said = "Borrar"), 0xFF2B2D33, 0xFF50545E, 0xFFFFFFFF,
                mapOf("x" to SPACE, "y" to ENTER, "l1" to F1, "r1" to F1 + 1, "l2" to F1 + 2, "r2" to F1 + 4, "start" to SPACE), mapOf("a" to "Disparo", "b" to "Segundo disparo"))
        }
        private val amiga = run {
            val caps = Cap("SHIFT", SHIFT, 1.8f, stays = true, said = "Shift"); val enter = Cap("RETURN", ENTER, 1.9f, said = "Return"); val back = Cap("⌫", ERASE, 1.2f, said = "Borrar"); val dark = 0xFF8C8579
            Keyboard(listOf(
                listOf(Cap("ESC", 27, 1.2f, said = "Escape", color = dark)) + (0..9).map { Cap("F${it + 1}", F1 + it, color = dark) } + Cap("HELP", 277, 1.2f, said = "Help", color = dark) + arrows,
                listOf(Cap("`", 96, alt = "~", said = "Acento `")) + letters("1234567890", "! @ # $ % ^ & * ( )") + Cap("-", 45, alt = "_", said = "Menos") + Cap("=", 61, alt = "+", said = "Igual") + Cap("\\", 92, alt = "|", said = "Barra \\") + back,
                listOf(Cap("TAB", 9, 1.4f, said = "Tab", color = dark)) + letters("QWERTYUIOP") + Cap("[", 91, alt = "{", said = "Corchete [") + Cap("]", 93, alt = "}", said = "Corchete ]") + Cap("DEL", 127, 1.2f, said = "Del", color = dark),
                listOf(Cap("CTRL", 306, 1.4f, stays = true, said = "Control", color = dark)) + letters("ASDFGHJKL") + Cap(";", 59, alt = ":", said = "Punto y coma") + Cap("'", 39, alt = "\"", said = "Comilla") + enter,
                listOf(caps) + letters("ZXCVBNM") + Cap(",", 44, alt = "<", said = "Coma") + Cap(".", 46, alt = ">", said = "Punto") + Cap("/", 47, alt = "?", said = "Barra /") + Cap("ALT", 308, stays = true, said = "Alt", color = dark) + Cap("A", 311, stays = true, said = "Amiga izquierda", color = 0xFFB83A34) + space(2f) + Cap("A", 312, stays = true, said = "Amiga derecha", color = 0xFFB83A34),
            ), caps, enter, back, 0xFFD8D0BF, 0xFFF3EEE1, 0xFF2B2722,
                mapOf("x" to SPACE, "y" to ENTER, "l1" to F1, "r1" to F1 + 1, "start" to 'p'.code), mapOf("a" to "Disparo", "b" to "Segundo disparo", "l2" to "Botón izquierdo del ratón", "r2" to "Botón derecho del ratón"))
        }
        private val x68k = run {
            val caps = Cap("SHIFT", SHIFT, 1.7f, stays = true, said = "Shift"); val enter = Cap("RETURN", ENTER, 1.9f, said = "Return"); val back = Cap("BS", ERASE, 1.2f, said = "Borrar"); val light = 0xFF6C7078
            Keyboard(listOf(
                listOf(Cap("BREAK", 318, 1.4f, said = "Break", color = light)) + (0..9).map { Cap("F${it + 1}", F1 + it, color = light) } + Cap("HELP", 292, 1.2f, said = "Help", color = light) + Cap("HOME", 278, 1.3f, said = "Home", color = light) + arrows,
                listOf(Cap("ESC", 27, 1.2f, said = "Escape")) + letters("1234567890", "! \" # $ % & ' ( )") + Cap("-", 45, alt = "=", said = "Menos") + Cap("^", 61, alt = "~", said = "Acento ^") + Cap("¥", 92, alt = "|", said = "Yen") + back,
                listOf(Cap("TAB", 9, 1.4f, said = "Tab")) + letters("QWERTYUIOP") + Cap("@", 96, alt = "`", said = "Arroba") + Cap("[", 91, alt = "{", said = "Corchete [") + Cap("DEL", 127, 1.2f, said = "Del"),
                listOf(Cap("CTRL", 306, 1.4f, stays = true, said = "Control")) + letters("ASDFGHJKL") + Cap(";", 59, alt = "+", said = "Punto y coma") + Cap(":", 39, alt = "*", said = "Dos puntos") + enter,
                listOf(caps) + letters("ZXCVBNM") + Cap(",", 44, alt = "<", said = "Coma") + Cap(".", 46, alt = ">", said = "Punto") + Cap("/", 47, alt = "?", said = "Barra /") + Cap("OPT1", 311, 1.2f, stays = true, said = "Opt 1", color = light) + Cap("OPT2", 312, 1.2f, stays = true, said = "Opt 2", color = light) + space(2f),
            ), caps, enter, back, 0xFF1C1D21, 0xFF3B3E46, 0xFFF2F2F2,
                mapOf("x" to SPACE, "y" to 27, "l1" to 311, "r1" to 312, "start" to ENTER), mapOf("a" to "Disparo", "b" to "Segundo disparo", "l2" to "Botón izquierdo del ratón", "r2" to "Botón derecho del ratón"))
        }
        /** Los ordenadores. Las demás consolas no tienen teclado, y en ellas nada de esto existe. */
        val ALL = mapOf("zx" to spectrum, "zx81" to zx81, "cpc" to cpc, "c64" to c64, "msx" to msx, "amiga" to amiga, "x68k" to x68k)
    }
}

/** Los ajustes de un ordenador: qué tecla lleva cada botón. Se cambian aquí o, más fácil, desde el propio teclado. */
internal fun Sheet.keyboard(k: Keyboard) = keys {
    for (name in Keyboard.BUTTONS.values) {
        val own = k.native[name] ?: if (name in Keyboard.WAYS) "Mando" else "Automático"; val button = Keyboard.called(name)
        pick(Keyboard.option(name), if (button.length < 3) "Botón $button" else button, "La tecla que aprieta en este juego. Más fácil: abre el teclado con SELECT, ponte sobre la tecla y pulsa Y.", "${k.buttons[name] ?: Keyboard.NATIVE}",
            listOf("${Keyboard.NATIVE}=$own", "${Keyboard.NOTHING}=Nada") + k.caps.filter { !it.stays }.map { "${it.code}=${it.said}" } + k.caps.filter { it.stays }.map { "${it.code}=${it.said}" })
    }
}

/**
 * El teclado en pantalla mientras se usa: qué tecla está marcada y cuáles están apretadas.
 * [strike] aprieta o suelta una tecla de verdad.
 */
class Typer(val plan: Keyboard, private val strike: (Cap, Boolean) -> Unit) {
    var row by mutableIntStateOf(0); private set
    var col by mutableIntStateOf(0); private set
    /** Las que se quedan apretadas, como Shift. */
    var stuck by mutableStateOf(emptySet<Cap>()); private set
    /** La que se está apretando ahora. */
    var held by mutableStateOf<Cap?>(null); private set
    /** Se espera a que se pulse el botón al que se le va a dar la tecla marcada. */
    var giving by mutableStateOf(false)
    val current get() = plan.rows[row][col]
    /** Dónde está la marca, a lo ancho, de 0 a 1. Al subir y bajar no se desvía aunque las teclas midan distinto. */
    private var at = middle(0, 0)

    private fun middle(r: Int, c: Int): Float { val l = plan.rows[r]; return (l.take(c).sumOf { it.wide.toDouble() } + l[c].wide / 2).toFloat() / l.sumOf { it.wide.toDouble() }.toFloat() }

    fun move(dx: Int, dy: Int) {
        if (dx != 0) { val n = plan.rows[row].size; col = (col + dx + n) % n; at = middle(row, col) }
        if (dy != 0) { row = (row + dy + plan.rows.size) % plan.rows.size; col = plan.rows[row].indices.minBy { kotlin.math.abs(middle(row, it) - at) } }
    }
    fun mark(c: Cap) { val r = plan.rows.indexOfFirst { c in it }; if (r >= 0) { row = r; col = plan.rows[r].indexOf(c); at = middle(row, col) } }

    fun press(c: Cap = current) {
        release()
        if (c.stays) { val on = c !in stuck; stuck = if (on) stuck + c else stuck - c; strike(c, on); return }
        held = c; strike(c, true)
    }
    /** Suelta la tecla y, con ella, las que se habían quedado apretadas para acompañarla. */
    fun release() { val c = held ?: return; held = null; strike(c, false); loose() }
    private fun loose() { stuck.forEach { strike(it, false) }; stuck = emptySet() }
    /** No deja nada apretado: se cierra el teclado o se abre el menú. */
    fun rest() { release(); loose(); giving = false }
}

/** El teclado en pantalla. Va debajo del juego, que se encoge para dejarle sitio: no se tapa nada. */
@Composable internal fun KeyboardUi(t: Typer, tall: Boolean, close: () -> Unit, m: Modifier = Modifier) {
    val l = LocalLook.current; val k = t.plan; val sharp = l.sharp; val more = LocalGrowth.current > 0
    val body = if (sharp) Color.Black else Color(k.body); val pale = !sharp && body.red > .6f
    // Con letra grande, los tamaños se eligen aquí: si creciera cada uno por su cuenta, los dos signos de una tecla se montarían.
    androidx.compose.runtime.CompositionLocalProvider(LocalGrowth provides 0f) { Column(m.fillMaxWidth().background(if (sharp) Brush.verticalGradient(listOf(body, body)) else Brush.verticalGradient(listOf(lerp(body, Color.White, .08f), lerp(body, Color.Black, .12f)))).padding(4.dp, 4.dp, 4.dp, 3.dp)) {
        k.rows.forEachIndexed { r, row -> Row(Modifier.fillMaxWidth().height(if (tall) (if (more) 42.dp else 38.dp) else if (more) 33.dp else 28.dp)) { row.forEachIndexed { c, cap ->
            val on = t.row == r && t.col == c; val down = t.held === cap || cap in t.stuck
            val face = if (on) (if (sharp) l.mark else Color.White) else if (sharp) (if (down) Color(0xFF6A6A72) else l.card) else Color(if (cap.color != 0L) cap.color else k.key)
            val ink = if (on) Color.Black else if (sharp) Color.White else Color(k.ink)
            Box(Modifier.weight(cap.wide).fillMaxHeight().padding(1.2.dp).clip(RoundedCornerShape(5.dp))
                .background(if (down && !on) lerp(face, Color.White, .45f) else face).then(if (sharp) Modifier.border(1.dp, l.line, RoundedCornerShape(5.dp)) else if (down) Modifier.border(2.dp, l.accent, RoundedCornerShape(5.dp)) else Modifier)
                .pointerInput(cap) { detectTapGestures(onPress = { t.mark(cap); if (!t.giving) { t.press(cap); tryAwaitRelease(); t.release() } }) }, Alignment.Center) {
                T(cap.label, Modifier.padding(horizontal = 1.dp).then(if (cap.alt.isEmpty()) Modifier else Modifier.padding(top = if (tall || more) 9.dp else 7.dp)), if (cap.label.length == 1) (if (tall || more && cap.alt.isEmpty()) 19.sp.takeIf { more } ?: 17.sp else if (more) 16.sp else 14.sp) else if (more) 13.5.sp else 11.sp, FontWeight.Bold, ink, align = TextAlign.Center, min = 6.sp)
                if (cap.alt.isNotEmpty()) T(cap.alt, Modifier.align(Alignment.TopCenter).padding(1.dp, 1.dp, 1.dp, 0.dp), if (more) 10.sp else 8.sp, FontWeight.Bold, ink.copy(alpha = if (more) .9f else .75f), align = TextAlign.Center, min = 5.sp)
            }
        } } }
        val paper = if (pale) Color(0xFF2A231C) else Color.White
        Row(Modifier.fillMaxWidth().padding(top = 3.dp).height(if (more) 21.dp else 17.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            @Composable fun hint(b: String, s: String, f: () -> Unit) = Row(Modifier.press(f), verticalAlignment = Alignment.CenterVertically) {
                T(b, Modifier.clip(RoundedCornerShape(8.dp)).background(paper).padding(4.dp, 0.5.dp), if (more) 12.sp else 10.sp, FontWeight.Bold, if (pale) Color.White else Color.Black)
                T(s, Modifier.padding(start = 3.dp), if (more) 13.sp else 10.5.sp, FontWeight.Bold, paper)
            }
            if (t.giving) { T("Pulsa el botón que quieras que sea ${t.current.said.uppercase()}", Modifier.weight(1f), if (more) 15.sp else 13.sp, FontWeight.Bold, paper, min = 11.sp); hint("SELECT", "DEJARLO") { t.giving = false } }
            else { if (!more) hint("A", "PULSAR") {}; hint("X", k.shift.label) { t.press(k.shift) }; hint("L1", "BORRAR") { t.press(k.erase); t.release() }; hint("R1", k.enter.label) { t.press(k.enter); t.release() }; hint("Y", if (more) "ASIGNAR" else "A UN BOTÓN") { t.giving = true }; hint("B", "CERRAR", close) }
        }
    } }
}
