package app.cartucho

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** El último de todos: deja los ajustes como venían. */
private val RESET = Opt("app_reset", Tab.SYSTEM, "Volver a lo de fábrica", "Quita de una vez los cambios de este emulador. El panel de datos se queda como está.", listOf("no" to "No tocar nada", "yes" to "Sí, quitar los cambios"), "no")

/**
 * Los ajustes de un emulador, repartidos en pantallas que se pasan con L1 y R1. Aquí está lo que hace cada botón; se dibuja con [BoardTabs] y [BoardPage].
 * Lo usan el menú del juego y el launcher. La pantalla [Tab.GAME], si la hay, la lleva el juego.
 */
class Board(val choices: Choices, options: List<Opt>, private val inGame: Boolean, private val say: (String) -> Unit = {}, private val install: () -> Unit = {}, private val changed: (Opt) -> Unit = {}) {
    private var options by mutableStateOf(options + RESET)
    val tabs get() = Tab.entries.filter { t -> if (t == Tab.GAME) inGame else options.any { it.tab == t } }
    var tab by mutableStateOf(if (inGame) Tab.GAME else Tab.PICTURE); private set
    var sel by mutableIntStateOf(0); private set
    /** El valor marcado en la lista del ajuste elegido, o -1 si la lista está cerrada. */
    var pick by mutableIntStateOf(-1); private set
    /** Los juegos de Wii tienen ajustes que los de GameCube no. */
    var wii by mutableStateOf(!inGame)
    /** La BIOS de esta consola está puesta. */
    var bios by mutableStateOf(false)
    /** Cambia con cada ajuste, para volver a leer los valores. */
    private var tick by mutableIntStateOf(0)
    /** Se ha cambiado algo desde que se abrió. */
    var touched = false; private set
    /** Cuántos valores caben en cada columna de la lista. Lo dice la pantalla al dibujarse. */
    var tall = 1
    /** Cuántos valores se ven a la vez. */
    var room by mutableIntStateOf(1)
    /** Cuántos ajustes se ven a la vez. También lo dice la pantalla. */
    var fit by mutableIntStateOf(1)

    fun value(o: Opt) = tick.let { choices.value(o) }
    fun valueOf(key: String) = options.find { it.key == key }?.let(::value)
    fun here(o: Opt) = tick.let { choices.here(o) }
    fun shared(o: Opt) = tick.let { choices.shared(o) }
    val alone get() = tick.let { choices.alone }
    /** Los que se ven: sin los que dependen de otro que ahora no está puesto. */
    val rows get() = options.filter { it.tab == tab && shown(it) }
    private fun shown(o: Opt): Boolean = (!o.wii || wii) && (o.needs == null || options.find { it.key == o.needs.first }.let { p -> p != null && shown(p) && value(p) in o.needs.second })
    val current get() = rows.let { it.getOrNull(sel.coerceAtMost(it.lastIndex)) }
    /** Para saber si un botón ha hecho algo. */
    val place get() = listOf(tab, sel, pick, tick)

    /** Al abrir el menú: si la última vez se cambió algo, se sigue en el mismo sitio, para poder ir probando. */
    fun open() { if (!touched) { tab = tabs[0]; sel = 0 }; touched = false; pick = -1 }
    fun show(t: Tab) { tab = t; sel = 0; pick = -1 }
    fun turn(d: Int) = tabs.let { show(it[(it.indexOf(tab) + d + it.size) % it.size]) }

    /** Deja solo lo que el emulador instalado conoce: [known] son sus ajustes, con los valores que admite. */
    fun limit(known: Map<String, Set<String>>) {
        options = options.mapNotNull { o -> if (o.key.startsWith("app_")) o else known[o.key]?.let { k ->
            val v = o.values.filter { it.first in k }
            if (v.size < 2 || o.def !in k) null else if (v.size == o.values.size) o else Opt(o.key, o.tab, o.name, o.hint, v, o.def, o.reopen, o.fresh, o.ours, o.own, o.needs, o.wii, o.everywhere)
        } }
    }

    private fun edit(f: () -> Unit) {
        val old = options.map(choices::value); f(); tick++; touched = true
        options.forEachIndexed { i, o -> if (choices.value(o) != old[i]) changed(o) }
        if (choices.lost) say(UNSAVED)
    }
    /** Algunos mandos de los ordenadores son un puñado de teclas: al elegirlos se ponen en sus botones, y al quitarlos vuelven las de fábrica. */
    private fun write(o: Opt, v: String) {
        val old = Keyboard.PRESETS[value(o)].takeIf { o.key == "app_pad" }; val new = Keyboard.PRESETS[v].takeIf { o.key == "app_pad" }; choices.set(o, v)
        if (old != null || new != null) for (n in (old.orEmpty() + new.orEmpty()).keys) options.find { it.key == Keyboard.option(n) }?.let { k -> choices.set(k, new?.get(n)?.toString() ?: k.def) }
    }
    private fun set(o: Opt, v: String) { if (o !== RESET) edit { write(o, v) } else if (v == "yes") { edit { choices.clear(options) }; if (!choices.lost) say(if (choices.alone) "Este juego está como venía" else "Todo está como venía") } }
    private fun step(o: Opt, d: Int) { if (o !== RESET && o.key != BIOS_KEY) { val i = o.values.indexOfFirst { it.first == value(o) }; set(o, o.values[(i + d + o.values.size) % o.values.size].first) } }
    /** Con dos valores se cambia directamente; con más, se abre la lista. */
    private fun choose(o: Opt) { if (o.key == BIOS_KEY) install() else if (o.values.size == 2 && o !== RESET) step(o, 1) else pick = o.values.indexOfFirst { it.first == value(o) }.coerceAtLeast(0) }
    /** Los valores han cambiado por otro lado: se vuelven a leer. */
    fun fresh() { tick++ }
    /** Cambia un ajuste desde fuera, para toda la consola: lo pide la BIOS, que es de todos los juegos. */
    fun put(o: Opt, v: String) = edit { choices.set(o, v, false) }
    /** Cambia un ajuste desde fuera para quien esté elegido, este juego o todos. */
    fun give(o: Opt, v: String) { val t = touched; edit { choices.set(o, v) }; touched = t }
    /** Pone o quita algo de Inmedroid sin abrir el menú, que luego se abre por donde le toque. */
    fun flip(key: String) { val o = options.find { it.key == key } ?: return; val t = touched; step(o, 1); touched = t }
    fun tap(i: Int) { sel = i; rows.getOrNull(i)?.let(::choose) }
    fun tapValue(i: Int) { current?.let { set(it, it.values[i].first) }; pick = -1 }
    /** Pasa a los siguientes de la misma pantalla. */
    fun more() {
        if (pick >= 0) { val next = (pick / room + 1) * room; pick = if (next < (current?.values?.size ?: 0)) next else 0 }
        else { val next = (sel / fit + 1) * fit; sel = if (next < rows.size) next else 0 }
    }
    fun scope() {
        if (!choices.inGame) return
        if (tab == Tab.PANEL) return say("El panel es el mismo en todas las consolas")
        choices.alone = !choices.alone; tick++
        say(if (choices.alone) "Lo que cambies valdrá solo para este juego" else "Lo que cambies valdrá para todos los juegos de esta consola")
    }

    /** Devuelve si el botón servía para algo aquí. */
    fun press(k: Key): Boolean {
        val l = rows; val o = current
        if (pick >= 0 && o != null) {
            val n = o.values.size
            when (k) {
                Key.UP -> pick = (pick - 1 + n) % n; Key.DOWN -> pick = (pick + 1) % n
                Key.LEFT -> if (pick >= tall) pick -= tall
                Key.RIGHT -> if (pick / tall < (n - 1) / tall) pick = (pick + tall).coerceAtMost(n - 1)
                Key.A -> tapValue(pick)
                Key.B -> pick = -1
                Key.L -> turn(-1); Key.R -> turn(1)
                else -> {}
            }
            return true
        }
        when (k) {
            Key.L -> turn(-1); Key.R -> turn(1)
            Key.UP -> sel = (sel.coerceAtMost(l.lastIndex) - 1 + l.size) % l.size
            Key.DOWN -> sel = (sel + 1) % l.size
            Key.LEFT -> o?.let { step(it, -1) }; Key.RIGHT -> o?.let { step(it, 1) }
            Key.A -> o?.let(::choose)
            Key.X -> if (o != null && o !== RESET) edit { write(o, o.def) }
            Key.Y -> scope()
            else -> return false
        }
        return true
    }
}

/** Los nombres de las pantallas, entre los botones con los que se pasan. */
@Composable internal fun BoardTabs(b: Board, m: Modifier = Modifier) = Steady { BoxWithConstraints(m.fillMaxWidth()) {
    val l = LocalLook.current; val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    // En las pantallas estrechas la letra encoge lo justo para que quepan todas.
    // Con ocho, que son las de Amiga y X68000, van además más juntas: si no, la letra quedaría demasiado pequeña.
    val n = b.tabs.size; val gap = if (n > 7) 5 else 8
    val fit = (maxWidth.value / ((if (n > 7) 530 else if (n > 6) 505 else if (n > 5) 450 else 385) * scale)).coerceIn(.6f, 1.15f)
    Row(Modifier.fillMaxWidth(), if (maxWidth > 560.dp) Arrangement.spacedBy(6.dp) else Arrangement.SpaceBetween, Alignment.CenterVertically) {
        @Composable fun cap(t: String, d: Int) = T(t, Modifier.clip(RoundedCornerShape(8.dp)).background(l.card).press { b.turn(d) }.padding(((gap - 2) * fit).dp, 3.dp), 12.sp * fit, FontWeight.Bold, l.mut)
        cap("L1", -1)
        b.tabs.forEach { t -> val on = t == b.tab
            T(t.title, Modifier.clip(RoundedCornerShape(9.dp)).background(if (on) l.fg else Color.Transparent).press { b.show(t) }.padding((gap * fit).dp, 3.dp), 14.sp * fit, FontWeight.Bold, if (on) l.bg else l.mut)
        }
        cap("R1", 1)
    }
} }

@Composable internal fun Modifier.press(f: () -> Unit) = clickable(remember { MutableInteractionSource() }, null, onClick = f)

/** Lo más baja que puede ser una línea sin dejar de leerse ni de poder tocarse. */
private val LOW = 27.dp

/** Cuántas líneas caben y lo que mide cada una. */
private fun lines(space: Dp, n: Int): Pair<Int, Dp> { val fit = (space / LOW).toInt().coerceAtLeast(2); return fit to minOf(space / minOf(fit, n.coerceAtLeast(1)), 42.dp) }

/** Los ajustes de la pantalla elegida, o los valores del que se ha abierto; y, debajo o al lado, para qué sirve. */
@Composable internal fun BoardPage(b: Board, m: Modifier = Modifier) = BoxWithConstraints(m) {
    val wide = maxWidth > 560.dp
    val o = b.current ?: return@BoxWithConstraints
    val about = @Composable { x: Modifier, big: Boolean -> About(b, o, x, big) }
    if (wide) Row(Modifier.fillMaxSize(), Arrangement.spacedBy(28.dp)) {
        BoxWithConstraints(Modifier.weight(1.35f).fillMaxHeight()) { Inside(b, o, maxHeight, maxWidth) }
        if (b.tab == Tab.PANEL) Column(Modifier.weight(1f)) { PanelSample(b, Modifier.weight(1f).fillMaxWidth()); about(Modifier.padding(top = 8.dp), false) }
        else about(Modifier.weight(1f).padding(top = 8.dp), true)
    } else Column(Modifier.fillMaxSize()) {
        Row(Modifier.weight(1f)) {
            BoxWithConstraints(Modifier.weight(if (b.tab == Tab.PANEL) 1.5f else 1f).fillMaxHeight()) { Inside(b, o, maxHeight, maxWidth) }
            if (b.tab == Tab.PANEL) PanelSample(b, Modifier.padding(start = 8.dp).weight(1f).fillMaxHeight())
        }
        about(Modifier.fillMaxWidth().padding(start = 12.dp, top = 5.dp, end = 8.dp), false)
    }
}

@Composable private fun Inside(b: Board, o: Opt, height: Dp, width: Dp) { if (b.pick >= 0) Values(b, o, height, width) else Options(b, height) }

@Composable private fun Options(b: Board, height: Dp) {
    val l = LocalLook.current; val rows = b.rows; val sel = b.sel.coerceAtMost(rows.lastIndex)
    val (fit, size) = lines(height, rows.size); val page = sel / fit
    SideEffect { b.fit = fit }
    Column { rows.drop(page * fit).take(fit).forEachIndexed { n, o ->
        val i = page * fit + n; val on = i == sel; val v = b.value(o); val ink = if (on) l.bg else l.fg
        Row(Modifier.fillMaxWidth().height(size).clip(RoundedCornerShape(11.dp)).background(if (on) l.fg else Color.Transparent).press { b.tap(i) }.padding(horizontal = 12.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            T(o.name, size = 15.sp, w = FontWeight.Bold, c = ink)
            if (o.key == BIOS_KEY) T(if (b.bios) "Puesta" else "Sin poner", Modifier.weight(1f), 14.sp, if (on) FontWeight.Bold else FontWeight.Normal, if (on) ink else l.mut, align = androidx.compose.ui.text.style.TextAlign.End)
            else if (o !== RESET) Row(Modifier.weight(1f), Arrangement.End, Alignment.CenterVertically) {
                // Un punto marca lo que se ha cambiado.
                if (v != o.def) Box(Modifier.padding(end = 7.dp).size(6.dp).clip(RoundedCornerShape(3.dp)).background(if (on) ink else l.accent))
                T(if (on) "◀  ${o.label(v)}  ▶" else o.label(v), size = 14.sp, w = if (on) FontWeight.Bold else FontWeight.Normal, c = if (on) ink else l.mut)
            }
        }
    } }
}

/** Todos los valores de un ajuste a la vez, en columnas. */
@Composable private fun Values(b: Board, o: Opt, height: Dp, width: Dp) {
    val l = LocalLook.current; val now = b.value(o); val n = o.values.size; val top = 27.dp
    val fit = ((height - top) / LOW).toInt().coerceAtLeast(2); val long = o.values.maxOf { it.second.length }
    // Tantas columnas como dejen leer los nombres enteros; si aun así no caben todos, van en páginas.
    val most = (width.value / (long * (if (LocalGrowth.current > 0) 8.5f else 7f) + 40)).toInt().coerceIn(1, 4); val columns = ((n + fit - 1) / fit).coerceAtMost(most)
    val tall = if (columns * fit >= n) (n + columns - 1) / columns else fit
    SideEffect { b.tall = tall; b.room = tall * columns }
    val size = minOf((height - top) / tall, 38.dp); val first = b.pick / (tall * columns) * (tall * columns)
    Column {
        T(o.name, Modifier.height(top).padding(start = 12.dp), 17.sp, FontWeight.Black)
        Row { for (c in 0 until columns) Column(Modifier.weight(1f)) { for (i in first + c * tall until minOf(first + (c + 1) * tall, n)) {
            val on = i == b.pick; val ink = if (on) l.bg else l.fg; val (v, name) = o.values[i]
            Row(Modifier.fillMaxWidth().height(size).clip(RoundedCornerShape(11.dp)).background(if (on) l.fg else Color.Transparent).press { b.tapValue(i) }.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(if (v == now) (if (on) ink else l.accent) else (if (on) ink else l.mut).copy(alpha = .25f)))
                T(name, size = 14.sp, w = if (v == now || on) FontWeight.Bold else FontWeight.Normal, c = ink)
            }
        } } }
    }
}

/** Para qué sirve el ajuste marcado, cómo venía de fábrica y qué pasa al cambiarlo. */
@Composable private fun About(b: Board, o: Opt, m: Modifier, big: Boolean) = Column(m) {
    val l = LocalLook.current; val more = LocalGrowth.current > 0; val list = b.rows; val notes = if (o === RESET) emptyList() else listOfNotNull(
        "Igual en todas las consolas".takeIf { o.everywhere }, "Solo en este juego".takeIf { b.here(o) }, "Puesto en todos los juegos".takeIf { b.shared(o) }, "De fábrica: ${o.label(o.def)}".takeIf { b.value(o) != o.def }, "Reabre el juego y sigues donde estabas".takeIf { o.reopen && b.choices.inGame }, "Se nota al empezar el juego de nuevo".takeIf { o.fresh })
    // Qué número es, y una flecha si hay más por encima o por debajo de los que se ven.
    val open = b.pick >= 0; val at = if (open) b.pick else b.sel.coerceAtMost(list.lastIndex); val n = if (open) o.values.size else list.size; val fit = if (open) b.room else b.fit
    val place = listOfNotNull("▲".takeIf { at >= fit }, "▼".takeIf { (at / fit + 1) * fit < n }, "${at + 1} de $n").joinToString(" ")
    if (big) T(o.name, Modifier.padding(bottom = 6.dp), 20.sp, FontWeight.Black, lines = 2)
    T(o.hint, if (big) Modifier else Modifier.height(if (more) 43.dp else 33.dp), if (big) 15.sp else 13.sp, lines = if (big) 7 else 2)
    if (big) notes.forEach { T("• $it", Modifier.padding(top = 6.dp), 13.sp, c = l.mut, lines = 2) }
    else Row(Modifier.height(if (more) 20.dp else 17.dp), verticalAlignment = Alignment.CenterVertically) {
        T(notes.joinToString(" • "), Modifier.weight(1f), 11.5.sp, c = l.mut)
        T(place, Modifier.press(b::more), 11.5.sp, c = l.mut)
    }
    if (big) T(place, Modifier.padding(top = 10.dp).press(b::more), 13.sp, c = l.mut)
}
