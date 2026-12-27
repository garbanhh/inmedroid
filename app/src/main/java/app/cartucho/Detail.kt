package app.cartucho

import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// El tema «Con detalle»: las mismas pantallas, en el mismo sitio y con los mismos botones, dibujadas con más cuidado.
// Aquí están el marco (fondo, pestañas, barra de abajo y avisos) y las piezas sueltas; las pantallas, en DetailScreens.kt.

/** El color de lo que se está mirando, que pasa poco a poco de uno a otro. Solo se lee al dibujar: así no se rehace nada mientras cambia. */
internal val LocalHue = staticCompositionLocalOf<State<Color>> { error("sin color") }
/** La medida de letra y tamaños que tiene puesta la consola, para las pantallas que son iguales en los dos temas. */
private val LocalReal = staticCompositionLocalOf<Density> { error("sin medida") }

private val IDS = CONSOLES.associateBy { it.id }
internal fun consoleOf(g: Game) = IDS.getValue(g.console)
private fun edge(c: Color, f: Color, t: Float) = mix(c, f, t)

/** La consola que da el color; si no es una, sino una marca, null. */
private fun App.lead(): Console? = when {
    shown == Screen.CONSOLES && !inside -> null
    shown == Screen.HOME -> (gameOf(sel) ?: recentGames().firstOrNull())?.let(::consoleOf) ?: console
    shown == Screen.GAME -> game?.let(::consoleOf) ?: console
    else -> console
}

/**
 * Todo se mide sobre una pantalla de 640 × 480, la de la RG 405M, y se amplía para llenar la que haya. Si es más alta o más ancha,
 * lo que sobra se reparte. Por eso aquí un «dp» o un «sp» es una de esas 480 partes, y no depende del tamaño de letra de Android.
 */
@Composable internal fun Detail(app: App) {
    val look = remember(app) {
        fun tone(brand: (Brand) -> Long, console: (Console) -> Long) = Color(app.lead()?.let(console) ?: brand(BRANDS[app.brand]))
        fun tint() = app.lead().let { vivid(it?.color ?: BRANDS[app.brand].color) }
        fun pick(light: Color, tinted: () -> Color, night: Color, sharp: Color) = { when (app.option("look")) { 1 -> light; 2 -> tinted(); 3 -> sharp; else -> night } }
        Look(pick(Color(0xFFF1EEE7), { mix(tint(), Color.Black, .58f) }, Color(0xFF0F0F10), Color.Black), pick(Ink, { Color.White }, Color.White, Color.White), pick(Color.White, { Color(0x47000000) }, Color(0xFF232326), Color(0xFF0E0E10)), pick(Color(0xFF5F5A52), { Color(0xCCFFFFFF) }, Color(0xFFA9A9AE), Color(0xFFE6E6EA)),
            { when (app.option("accent")) { 1 -> Color(0xFF7A4BD1); 2 -> Color(0xFF2F6FD6); 3 -> Color(0xFF23855A); 4 -> Color(0xFFC2611A); 5 -> Color(0xFFC03445); else -> tone(Brand::color, Console::color) } }, { tone(Brand::dark, Console::dark) },
            pick(Color.White, { Color(0x33000000) }, Color(0xFF2D2D31), Color(0xFF141417)), pick(Color(0x211D1A16), { Color(0x2EFFFFFF) }, Color(0x17FFFFFF), Color(0x8CFFFFFF)), true, { app.option("look") == 3 })
    }
    val tint by remember(app) { derivedStateOf { vivid(app.lead()?.color ?: BRANDS[app.brand].color) } }
    val hue = animateColorAsState(tint, tween(170), label = "color")
    val ctx = LocalContext.current; val ring = remember { Ring() }
    LaunchedEffect(app.loaded) { if (app.loaded) { delay(600); warmBrand(app, app.brand, ctx); CONSOLES.forEach { Photos.load(ctx, it.id, 8) } } }
    CompositionLocalProvider(LocalLook provides look, LocalHue provides hue, LocalRing provides ring, LocalStill provides (app.option("motion") == 1), LocalReal provides LocalDensity.current, LocalGrowth provides if (app.option("text") == 1) GROWTH_RICH else 0f) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Back(hue)
            Box(Modifier.fillMaxSize().displayCutoutPadding()) { BoxWithConstraints(Modifier.fillMaxSize()) {
                val unit = minOf(constraints.maxWidth / 640f, constraints.maxHeight / 480f)
                val high = constraints.maxHeight / unit; val wide = constraints.maxWidth / unit
                app.columns = if (wide > 800) 4 else 3; app.appColumns = ((wide - 48) / 148).toInt(); app.homeSlots = app.appColumns; app.keyColumns = 8
                // Las pantallas que comparten los dos temas van con la letra de siempre: ahí, tantas como en el otro.
                app.emuColumns = if (maxWidth > 560.dp) 3 else 2
                app.coverCut = cutFor((unit * 150).toInt())
                CompositionLocalProvider(LocalDensity provides Density(unit, 1f)) { Frame(app, high.dp) }
            } }
        }
    }
}

/** El fondo: un resplandor del color de la consola y, muy leve, un dibujo de crucetas y botones. */
@Composable private fun Back(hue: State<Color>) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val w = constraints.maxWidth; val h = constraints.maxHeight
    val glow = remember { Backdrop.glow() }; val pads = remember(w, h) { Backdrop.pads(w, h, minOf(w / 640f, h / 480f)) }
    Canvas(Modifier.fillMaxSize()) {
        drawRect(l.bg); if (l.sharp) return@Canvas
        drawImage(glow, dstSize = IntSize(w, h), colorFilter = ColorFilter.tint(hue.value), filterQuality = FilterQuality.Low)
        drawImage(pads, colorFilter = ColorFilter.tint(l.fg), alpha = if (l.fg == Ink) .05f else .035f)
    }
}

/** Qué se está enseñando: las pantallas que comparten sitio cuentan como una, y así no vuelven a entrar al pasar de una a otra. */
private fun page(app: App): Screen = when (app.shown) { Screen.LIBRARY -> if (app.option("games") == 1) Screen.LIBRARY else Screen.CONSOLES; else -> app.shown }

@Composable private fun Frame(app: App, high: Dp) = Box(Modifier.fillMaxSize()) {
    val back by animateFloatAsState(if (app.screen == Screen.QUICK) .18f else 1f, tween(160), label = "fondo")
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).graphicsLayer { alpha = back }) {
        Row(Modifier.padding(top = 14.dp, bottom = 12.dp).fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) { Head(app) }
        Page(app, Modifier.height(high - 146.dp).fillMaxWidth())
        Foot(app)
    }
    app.roll?.let { Rolling(app, it) }
    Fast(app)
    // Por encima del panel rápido, que también lo usa.
    RingLayer(app)
    Notice(app, Modifier.align(Alignment.BottomCenter))
}

/** La pantalla de turno, que entra deslizándose un poco desde el lado hacia el que se va, mientras la de antes se apaga hacia el otro. */
@Composable private fun Page(app: App, m: Modifier) {
    val p = page(app); val order = remember { Order() }
    val from = remember(p) { order.go(p) }; val zone = remember { Zone() }
    Box(m.onGloballyPositioned { zone.outside = it }) {
        Melt(p, Modifier.fillMaxSize(), move = { Offset(from * 24.dp.toPx(), 0f) }, away = { Offset(-from * 16.dp.toPx(), 0f) }, inside = Modifier.onGloballyPositioned { zone.inside = it }) { key(p) {
            CompositionLocalProvider(LocalZone provides zone) {
                when (p) {
                    Screen.HOME -> Start(app)
                    Screen.CONSOLES -> Racks(app)
                    Screen.LIBRARY -> Names(app)
                    Screen.FAVS -> Hearts(app)
                    Screen.APPS -> Icons(app)
                    Screen.APP -> IconMenu(app)
                    Screen.SETTINGS -> Tuning(app)
                    Screen.SEARCH -> Seek(app)
                    Screen.GAME -> Card(app)
                    // Las que se usan de vez en cuando son las mismas, con la letra al tamaño de siempre.
                    else -> CompositionLocalProvider(LocalDensity provides LocalReal.current) { Other(app) }
                }
            }
        } }
    }
}
private class Order { private var was: Screen? = null; fun go(p: Screen): Int { val a = was; was = p; return if (a == null || a == p) 0 else if (a.tab != null && p.tab != null) (if (p > a) 1 else -1) else if (p.tab == null) 1 else -1 } }

// ---- Arriba ----

private val TAB_ICONS = mapOf(Screen.HOME to "home", Screen.CONSOLES to "pad", Screen.FAVS to "heart", Screen.APPS to "games", Screen.SETTINGS to "tune")

@Composable private fun RowScope.Head(app: App) {
    val l = LocalLook.current; val d = app.device; val p = page(app)
    Melt(if (p.tab != null) null else p, Modifier.weight(1f), flat = true) { if (p.tab != null) Row(Modifier.fillMaxWidth().height(50.dp), verticalAlignment = Alignment.CenterVertically) {
        Modifier.weight(1f).let { Steady { Tabs(app, p, it) } }
        Box(Modifier.size(40.dp).spot(app, "search", 12.dp, 0.dp), Alignment.Center) { Icon("search", l.fg, 26.dp) }
    } else Row(Modifier.fillMaxWidth().height(50.dp).padding(start = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        when (p) {
            Screen.GAME, Screen.LIBRARY, Screen.EMPTY, Screen.EMU, Screen.OPTIONS -> Toy(app.console.id, Modifier.size(52.dp, 39.dp), 2)
            Screen.SEARCH -> Icon(if (app.label == null) "search" else "list", l.fg, 24.dp); Screen.APP -> Icon("games", l.fg, 24.dp); Screen.COVER -> Icon("image", l.fg, 24.dp); Screen.VERSIONS -> Icon("cards", l.fg, 24.dp)
            Screen.CLOUD, Screen.PASS, Screen.TOPICS, Screen.TOPIC, Screen.KITS -> Icon("cloud", l.fg, 24.dp); Screen.EMUS -> Icon("pad", l.fg, 24.dp)
            Screen.UPDATE -> Icon("down", l.fg, 24.dp); Screen.CREDITS -> Icon("info", l.fg, 24.dp); Screen.COPY -> Icon("box", l.fg, 24.dp); Screen.LOADS -> Icon("down", l.fg, 24.dp); Screen.ROOM -> Icon("disk", l.fg, 24.dp); Screen.CHECK -> Icon("check", l.fg, 24.dp); Screen.LISTS -> Icon("list", l.fg, 24.dp)
            else -> {}
        }
        T(titleOf(app, p, true), Modifier.weight(1f), 23.sp, FontWeight.Bold)
    } }
    Row(Modifier.padding(start = 8.dp).height(40.dp).spot(app, "quick", 12.dp, 0.dp).padding(horizontal = 4.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
        if (d.airplane) Icon("plane", l.fg, 22.dp)
        WifiIcon(d.net, d.bars, d.online, l.fg, 27.dp)
        Battery(d.battery, d.charging)
    }
}

/**
 * Las pestañas. Detrás de la que se ve hay una pieza que se desliza de una a otra, y su dibujo se abre sitio a la vez que se cierra el de la que se deja.
 * Cada una tiene su cuánto, de 0 a 1. Como todas siguen el mismo muelle, entre todas suman siempre 1 y la fila no cambia de ancho.
 */
@Composable private fun Tabs(app: App, p: Screen, m: Modifier) {
    val l = LocalLook.current; val hue = LocalHue.current; val unit = LocalDensity.current; val open = with(unit) { 25.dp.toPx() }
    val lit = Screen.tabs.map { t -> key(t) { chasing({ if (p == t) 1f else 0f }) } }
    // Lo que mide cada una sin su dibujo.
    val bare = remember { mutableStateListOf(*Array(Screen.tabs.size) { 0 }) }
    fun before(i: Int): Int { var x = 0; for (j in 0 until i) x += bare[j]; return x }
    Row(m.offset(x = (-4).dp).drawBehind {
        var x = 0f; var w = 0f; for (i in lit.indices) { val f = lit[i].value; x += f * before(i); w += f * (bare[i] + open) }
        slab(l, Offset(x, (size.height - 38.dp.toPx()) / 2), Size(w, 38.dp.toPx()), 13.dp.toPx())
    }) {
        Screen.tabs.forEachIndexed { i, t ->
            // El marco va directo a donde va a quedar la pestaña, sin esperar a que los dibujos terminen de abrirse.
            val rest = remember(open) { { r: Rect -> var x = r.left; for (j in 0 until i) x -= (open * lit[j].value).roundToInt(); Rect(x, r.top, x + bare[i] + open, r.bottom) } }
            // Se miden sin tope de ancho: con él, los textos se volverían a medir en cada imagen según se abre el dibujo de al lado.
            Row(Modifier.layout { x, c -> val r = x.measure(Constraints(maxHeight = c.maxHeight)); val own = r.width - (open * lit[i].value).roundToInt(); if (bare[i] != own) bare[i] = own; layout(r.width, r.height) { r.place(0, 0) } }
                .height(38.dp).spot(app, "t:" + t.name, 13.dp, 0.dp, rest = rest).padding(horizontal = 9.5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.layout { x, _ -> val r = x.measure(Constraints()); val f = lit[i].value; layout((open * f).roundToInt(), r.height) { if (f > .01f) r.placeWithLayer(0, 0) { alpha = f; scaleX = .6f + .4f * f; scaleY = scaleX } } }) { Icon(TAB_ICONS.getValue(t), { mix(hue.value, l.fg, .38f) }, 19.dp) }
                T(t.tab!!, size = 18.sp, w = FontWeight.Medium, by = { mix(l.mut, l.fg, lit[i].value) })
            }
        }
    }
}

/** Una pieza de tarjeta: un poco más clara arriba, con su borde fino. */
private fun DrawScope.slab(l: Look, o: Offset, s: Size, r: Float) {
    drawRoundRect(Color(0x38000000), Offset(o.x, o.y + 2.dp.toPx()), s, CornerRadius(r))
    drawRoundRect(Brush.verticalGradient(listOf(l.top, l.card), o.y, o.y + s.height), o, s, CornerRadius(r))
    val k = 1.dp.toPx(); drawRoundRect(l.line, Offset(o.x + k / 2, o.y + k / 2), Size(s.width - k, s.height - k), CornerRadius(r), Stroke(k))
}
/** Lo mismo, como fondo de algo. */
@Composable internal fun Modifier.card(r: Dp = 16.dp): Modifier { val l = LocalLook.current; return drawBehind { slab(l, Offset.Zero, size, r.toPx()) } }

@Composable private fun Battery(level: Int, charging: Boolean) {
    val l = LocalLook.current
    Box(Modifier.size(42.dp, 21.dp).clip(RoundedCornerShape(7.dp)).drawBehind {
        drawRect(l.fg.copy(alpha = .32f)); drawRect(if (charging) Color(0xFF3FAE60) else if (level <= 15) Color(0xFFE5484D) else l.fg, size = Size(size.width * level.coerceIn(0, 100) / 100, size.height))
    }, Alignment.Center) { T("$level", size = 15.sp, w = FontWeight.Black, c = if (charging || level <= 15) Color.White else if (l.option2) l.dark else l.bg) }
}
private val Look.option2 get() = card.alpha < 1f

// ---- Abajo ----

private val DAY = DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("es"))

@Composable private fun Foot(app: App) {
    val l = LocalLook.current; val hue = LocalHue.current
    val shy by animateFloatAsState(if (app.toast.isEmpty()) 1f else .1f, tween(160), label = "barra")
    // Arriba no hay ningún juego ni app elegidos.
    val up by remember { derivedStateOf { if (!onTop(app.sel) || app.screen.tab == null) "" else if (app.sel.startsWith("t:")) "ENTRAR" else "ABRIR" } }
    val hints = hints(app, false).let { l -> if (up.isEmpty()) l else l.filter { it.first != "Y" || app.screen == Screen.CONSOLES }.map { if (it.first == "A") "A" to up else it } }
    Row(Modifier.padding(top = 14.dp).fillMaxWidth().height(47.dp).graphicsLayer { alpha = shy }.drawBehind {
        drawRect(Brush.horizontalGradient(listOf(l.line, hue.value.copy(alpha = .75f), l.line)), Offset(0f, 3.dp.toPx()), Size(size.width, 1.5.dp.toPx()))
    }.padding(top = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Hour()
        Middle(app, hints.size > 3, Modifier.weight(1f))
        Melt(hints, end = true, flat = true) { Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { hints.forEach { (k, t) -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Cap(k); Steady(hints.size > 3) { T(t, size = 17.sp, w = FontWeight.Bold) } } } } }
    }
}

/** La hora, con un sol o una luna. */
@Composable private fun Hour() {
    val l = LocalLook.current; val now = remember { mutableStateOf(minute()) }
    LaunchedEffect(Unit) { while (true) { now.value = minute(); delay(5000) } }
    val night = now.value.hour.let { it < 7 || it >= 20 }; val light = l.fg == Ink
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(if (night) "moon" else "sun", Color(if (night) (if (light) 0xFF4A5BB8 else 0xFF9FB4FF) else if (light) 0xFFB57300 else 0xFFF3BD4E), 20.dp)
        T(now.value.format(HOUR), Modifier.padding(start = 7.dp), 21.sp, FontWeight.Bold)
    }
}

/** Entre la hora y los botones: lo que se está haciendo o, si no hay nada en marcha, qué día es. [tight]: con cuatro botones solo cabe el dibujo. */
@Composable private fun Middle(app: App, tight: Boolean, m: Modifier) {
    val l = LocalLook.current; val s = app.screen
    val left = app.covers.left.takeIf { s != Screen.COVER } ?: 0; val down = app.cloud.queue
    val pages = if (s == Screen.COVER && app.pages() > 1) "${app.page + 1} de ${app.pages()}" else if (s == Screen.TOPICS && app.topicPages() > 1) "${app.page + 1} de ${app.topicPages()}" else if (s == Screen.KITS && app.kitPages() > 1) "${app.page + 1} de ${app.kitPages()}" else ""
    Row(m, Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
        if (down.isNotEmpty()) {
            Canvas(Modifier.size(24.dp)) { val r = 9.dp.toPx(); val o = Offset(center.x - r, center.y - r); drawCircle(l.line, r, style = Stroke(3.5.dp.toPx())); drawArc(Color(0xFF4CC26B), -90f, 360 * app.cloud.progress, false, o, Size(2 * r, 2 * r), style = Stroke(3.5.dp.toPx())) }
            if (!tight) T("${(app.cloud.progress * 100).toInt()} %", size = 17.sp, w = FontWeight.Bold)
        } else if (pages.isNotEmpty()) T(pages, size = 17.sp, c = l.mut)
        else if (app.scanning) { Icon("refresh", l.mut, 18.dp); if (!tight) T("Buscando", size = 17.sp, c = l.mut) }
        else if (left > 0) { Icon("image", l.mut, 18.dp); if (!tight) T(number(left), size = 17.sp, c = l.mut) }
        else if (!tight) T(minute().format(DAY).replace(".", ""), size = 17.sp, c = l.mut)
    }
}

/** El dibujo de un botón de la consola. */
@Composable private fun Cap(k: String) {
    val l = LocalLook.current; val ink = if (l.option2) l.dark else l.bg
    Box(Modifier.defaultMinSize(27.dp, 27.dp).drawBehind {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(mix(ink, l.fg, .42f), Offset(0f, 2.dp.toPx()), size, r); drawRoundRect(Brush.verticalGradient(listOf(l.fg, mix(ink, l.fg, .78f))), Offset.Zero, size, r)
    }.padding(horizontal = if (k.length > 1) 9.dp else 5.dp), Alignment.Center) { T(k, size = if (k.length > 1) 13.sp else 16.sp, w = FontWeight.Black, c = ink) }
}

@Composable private fun Notice(app: App, m: Modifier) {
    val l = LocalLook.current; var text by remember { mutableStateOf("") }; if (app.toast.isNotEmpty()) text = app.toast
    val t = animateFloatAsState(if (app.toast.isEmpty()) 0f else 1f, GLIDE, label = "aviso"); val there by remember { derivedStateOf { t.value > 0 || app.toast.isNotEmpty() } }
    if (there) T(text, m.padding(horizontal = 24.dp).padding(bottom = 11.dp).graphicsLayer { alpha = t.value; translationY = (1 - t.value) * 16.dp.toPx() }.clip(RoundedCornerShape(22.dp)).background(l.fg).padding(22.dp, 9.dp), if (text.length > 60) 16.sp else 18.sp, FontWeight.Bold, if (l.option2) l.dark else l.bg, 2, TextAlign.Center)
}

// ---- El marco de lo elegido ----

/** Un trozo de pantalla que puede estar entrando: las posiciones se toman de dentro y se cuentan desde donde va a quedar. */
internal class Zone { var inside: LayoutCoordinates? = null; var outside: LayoutCoordinates? = null }
internal val LocalZone = staticCompositionLocalOf<Zone?> { null }

/**
 * Un solo marco para toda la pantalla, que se desliza hasta lo que se elige. Cada cosa que se puede elegir dice dónde está,
 * y al moverse solo se vuelve a dibujar el marco.
 */
internal class Ring {
    /** [rest]: si la cosa se está moviendo, dónde va a acabar. */
    class Spot(val owner: Any, val at: LayoutCoordinates, val zone: Zone?, val r: Dp, val gap: Dp, val white: Boolean, val rest: ((Rect) -> Rect)?)
    /** [box] es el marco y [r], lo redondo de sus esquinas. [where] es la pantalla en la que está. */
    class Place(val id: String, val box: Rect, val r: Dp, val white: Boolean, val where: Screen) {
        /** Se llega deslizándose desde [o]: están en la misma pantalla, o los dos arriba, que no cambia de una a otra. */
        fun near(o: Place) = where == o.where || onTop(id) && onTop(o.id) && where != Screen.QUICK && o.where != Screen.QUICK
    }
    val spots = HashMap<String, Spot>()
    var target by mutableStateOf<Place?>(null)
    /** Falso si lo que se busca no está puesto en la pantalla. */
    fun look(id: String, unit: Density, where: Screen): Boolean {
        val s = spots[id]; if (s == null || !s.at.isAttached) return false
        val z = s.zone; val inside = z?.inside; val outside = z?.outside
        val o = if (inside == null || outside == null || !inside.isAttached || !outside.isAttached) s.at.positionInRoot() else outside.positionInRoot() + inside.localPositionOf(s.at, Offset.Zero)
        // En una lista, lo elegido puede estar aún medio escondido o fuera: el marco se queda en el borde y es la lista la que se mueve.
        val all = s.at.positionInRoot().let { Rect(it, Size(s.at.size.width.toFloat(), s.at.size.height.toFloat())) }; val seen = s.at.boundsInRoot()
        if (target != null && (seen.width < 1 || seen.height < 1)) return true
        val x = o.x + push(all.left, all.right, seen.left, seen.right); val y = o.y + push(all.top, all.bottom, seen.top, seen.bottom); val g = with(unit) { s.gap.toPx() }
        val box = Rect(x, y, x + s.at.size.width, y + s.at.size.height).let { s.rest?.invoke(it) ?: it }.inflate(g)
        if (target.let { it == null || it.id != id || it.box != box || it.where != where }) target = Place(id, box, s.r + s.gap, s.white, where)
        return true
    }
}
internal val LocalRing = staticCompositionLocalOf<Ring> { error("sin marco") }
private fun App.ringed() = if (screen == Screen.QUICK) "q/$sel" else sel
private fun App.where() = if (screen == Screen.QUICK) Screen.QUICK else page(this)

/** Algo que se puede elegir: con los botones, y entonces lleva el marco, o tocándolo. [gap] es lo que se separa el marco. */
@Composable internal fun Modifier.spot(app: App, id: String, r: Dp = 12.dp, gap: Dp = 4.dp, white: Boolean = false, quick: Boolean = false, tap: Boolean = true, rest: ((Rect) -> Rect)? = null): Modifier {
    val ring = LocalRing.current; val zone = LocalZone.current; val unit = LocalDensity.current; val me = remember { Any() }; val k = if (quick) "q/$id" else id
    DisposableEffect(ring, k) { onDispose { if (ring.spots[k]?.owner === me) { ring.spots.remove(k); if (ring.target?.id == k && app.ringed() == k) ring.target = null } } }
    return onGloballyPositioned { ring.spots[k] = Ring.Spot(me, it, zone, r, gap, white, rest); if (app.ringed() == k) ring.look(k, unit, app.where()) }.then(if (tap) Modifier.tap(app, id) else Modifier)
}
@Composable internal fun Modifier.tap(app: App, id: String) = clickable(null, null) { app.select(id); app.activate(id) }

@Composable private fun RingLayer(app: App) {
    val ring = LocalRing.current; val l = LocalLook.current; val hue = LocalHue.current; val unit = LocalDensity.current
    val box = remember { Animatable(Rect.Zero, RECT) }; val r = remember { Animatable(0f) }; val seen = remember { Animatable(0f) }; var white by remember { mutableStateOf(false) }
    // El de antes, que se apaga donde estaba cuando el nuevo sale en otra pantalla.
    var old by remember { mutableStateOf(Rect.Zero) }; val going = remember { Animatable(0f) }
    val from = remember { arrayOf<Screen?>(null) }
    LaunchedEffect(app.ringed()) {
        val here = from[0] == app.screen; from[0] = app.screen
        // En la misma pantalla, lo que falta es que la lista llegue hasta ahí: mientras, el marco espera donde está.
        if (!ring.look(app.ringed(), unit, app.where())) { if (here) delay(150); if (!here || !ring.look(app.ringed(), unit, app.where())) ring.target = null }
    }
    LaunchedEffect(unit) { var last: Ring.Place? = null; snapshotFlow { ring.target }.collect { t ->
        if (t == null) { launch { seen.animateTo(0f, tween(90)) }; return@collect }
        val was = last; last = t; white = t.white; val round = with(unit) { t.r.toPx() }
        // Dentro de una pantalla se desliza. A otra, o al panel rápido, no cruza por en medio: se apaga aquí y se cierra sobre lo nuevo allí.
        if (was != null && t.near(was) && seen.value > 0) { launch { box.animateTo(t.box, GLIDE_BOX) }; launch { r.animateTo(round, GLIDE_PX) }; if (seen.targetValue < 1) launch { seen.animateTo(1f, tween(90)) } }
        else {
            if (seen.value > 0) { old = box.value; launch { going.snapTo(seen.value); going.animateTo(0f, tween(110)) } }
            seen.snapTo(0f); box.snapTo(t.box.inflate(with(unit) { 9.dp.toPx() })); r.snapTo(round)
            launch { seen.animateTo(1f, tween(130)) }; launch { box.animateTo(t.box, GLIDE_BOX) }
        }
    } }
    // Contra un borde da un golpecito.
    val hit = remember { Animatable(0f) }; val side = app.bump
    LaunchedEffect(side) { if (side != null) { hit.snapTo(0f); hit.animateTo(1f, tween(60)); hit.animateTo(0f, tween(90)) } }
    var origin by remember { mutableStateOf(Offset.Zero) }
    // La capa mide solo lo que el marco: al moverse, Android vuelve a pintar ese trozo y no la pantalla entera.
    @Composable fun hoop(at: () -> Rect, much: () -> Float) = Canvas(Modifier.layout { m, _ ->
        val b = at(); val g = 12.dp.roundToPx(); val p = m.measure(Constraints.fixed(b.width.roundToInt() + 2 * g, b.height.roundToInt() + 2 * g))
        layout(0, 0) { if (much() > 0) p.placeWithLayer(0, 0) {
            val h = hit.value * 5.dp.toPx(); compositingStrategy = CompositingStrategy.ModulateAlpha; alpha = much()
            translationX = b.left - origin.x - g + when (side?.what) { "LEFT" -> -h; "RIGHT" -> h; else -> 0f }; translationY = b.top - origin.y - g + when (side?.what) { "UP" -> -h; "DOWN" -> h; else -> 0f }
        } }
    }) {
        if (app.roll != null) return@Canvas
        val g = 12.dp.toPx(); val b = Size(size.width - 2 * g, size.height - 2 * g); val o = Offset(g, g); val c = if (l.sharp) l.mark else if (white) Color.White else l.fg; val k = (if (l.sharp) 5 else 3.5f).toFloat() * 1.dp.toPx()
        // El resplandor son unas cuantas rayas cada vez más leves: difuminar de verdad gastaría mucho.
        for (i in 1..4) { val g = i * 2.4.dp.toPx(); drawRoundRect(hue.value.copy(alpha = .3f / i), Offset(o.x - g + k / 2, o.y - g + k / 2), Size(b.width + 2 * g - k, b.height + 2 * g - k), CornerRadius(r.value + g), Stroke(2.6.dp.toPx())) }
        drawRoundRect(c, Offset(o.x + k / 2, o.y + k / 2), Size(b.width - k, b.height - k), CornerRadius(r.value - k / 2), Stroke(k))
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) { hoop({ old }, { going.value }); hoop({ box.value }, { seen.value }) }
}
private val RECT = androidx.compose.animation.core.TwoWayConverter<Rect, AnimationVector4D>({ AnimationVector4D(it.left, it.top, it.right, it.bottom) }, { Rect(it.v1, it.v2, it.v3, it.v4) })

// ---- Piezas ----

/** Texto que encoge lo justo para caber. */
@Composable internal fun Fit(s: String, m: Modifier, max: TextUnit, min: TextUnit, w: FontWeight = FontWeight.Bold, c: Color = Color.White, lines: Int = 1, italic: Boolean = true, shade: Boolean = true, align: TextAlign = TextAlign.Start) =
    BasicText(s, m, TextStyle(color = c, fontSize = max, fontWeight = w, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, textAlign = align, lineHeight = androidx.compose.ui.unit.TextUnit(1.08f, androidx.compose.ui.unit.TextUnitType.Em), shadow = if (shade) Shadow(Color(0x80000000), Offset(0f, 3f), 8f) else null),
        maxLines = lines, overflow = TextOverflow.Ellipsis, autoSize = TextAutoSize.StepBased(min, max, 1.sp))

/** La foto de una consola con su sombra debajo. */
@Composable internal fun Toy(id: String, m: Modifier, cut: Int = 1, align: Alignment = Alignment.Center, shade: Float = .4f) {
    val ctx = LocalContext.current
    var p by remember(id, cut) { mutableStateOf(Photos.cached(id, cut)) }
    val late = arriving(id to cut, p != null); LaunchedEffect(id, cut) { if (p == null) p = Photos.load(ctx, id, cut) }
    Canvas(m) {
        val x = p ?: return@Canvas; val v = late?.value ?: 1f; val q = minOf(size.width / x.width, size.height / x.height); val s = IntSize((x.width * q).roundToInt(), (x.height * q).roundToInt())
        val o = align.align(s, IntSize(size.width.toInt(), size.height.toInt()), layoutDirection)
        if (shade > 0) drawImage(x, dstOffset = IntOffset(o.x, o.y + (size.height * .03f).coerceAtLeast(1f).roundToInt()), dstSize = s, alpha = shade * v, colorFilter = ColorFilter.tint(Color.Black), filterQuality = FilterQuality.Low)
        drawImage(x, dstOffset = o, dstSize = s, alpha = v, filterQuality = FilterQuality.Medium)
    }
}

/**
 * El panel de color: una pieza del plástico de esa consola o marca, con sus relieves y los cantos a la luz.
 * Lo que lleva dentro se funde con lo siguiente cuando cambia [k]; el plástico no, que ya cambia de color poco a poco.
 * [next] son los que pueden venir después: sus relieves se dejan dibujados.
 */
@Composable internal fun Shell(id: String, m: Modifier = Modifier, r: Dp = 24.dp, k: Any = id, next: List<String> = emptyList(), move: (Density.() -> Offset)? = null, away: Density.() -> Offset = { Offset.Zero }, c: () -> Color = LocalHue.current::value, under: DrawScope.() -> Unit = {}, content: @Composable BoxScope.() -> Unit) {
    var size by remember { mutableStateOf(IntSize.Zero) }; val w = minOf(size.width, 900); val h = if (w > 0) size.height * w / size.width else 0
    var relief by remember(id, w, h) { mutableStateOf(Reliefs.cached(id, w, h)) }; val late = arriving(Triple(id, w, h), relief != null)
    var rim by remember { mutableStateOf<ImageBitmap?>(null) }; val unit = LocalDensity.current; val look = LocalLook.current
    LaunchedEffect(id, w, h) { if (w > 0 && relief == null) relief = Reliefs.load(id, w, h) }
    LaunchedEffect(next, w, h) { if (w > 0) { delay(260); next.forEach { Reliefs.load(it, w, h) } } }
    LaunchedEffect(size) { if (size.width > 0) rim = with(unit) { Reliefs.rim(size.width, size.height, r.toPx(), 1.dp.toPx()) } }
    Box(m.onSizeChanged { size = it }.clip(RoundedCornerShape(r)).drawBehind {
        val x = c(); drawRect(Brush.verticalGradient(0f to edge(x, Color.White, .1f), .42f to x, 1f to edge(x, Color.Black, .48f)))
    }.drawWithContent { drawContent(); rim?.let { drawImage(it) } }, propagateMinConstraints = true) {
        Melt(k, move = move, away = away) { Box(Modifier.drawBehind {
            under(); relief?.let { drawImage(it, dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()), alpha = late?.value ?: 1f, filterQuality = FilterQuality.Low) }
            if (look.sharp) drawRect(look.shade)
        }, content = content) }
    }
}

/** La carátula borrosa de un juego, para el fondo de un panel. Si se está leyendo, sale poco a poco. */
@Composable internal fun hazy(g: Game, a: Art?, dim: Float, much: Float = 1f): DrawScope.() -> Unit { val late = arriving(g.uri, a != null); return { if (a != null) haze(a, dim, much * (late?.value ?: 1f)) } }

/** Una carátula muy borrosa que llena el fondo. */
internal fun DrawScope.haze(a: Art, dim: Float, alpha: Float = 1f) {
    val e = (size.minDimension * .12f).toInt()
    drawImage(a.tiny, dstOffset = IntOffset(-e, -e), dstSize = IntSize(size.width.toInt() + 2 * e, size.height.toInt() + 2 * e), alpha = alpha, colorFilter = ColorFilter.tint(Color.Black.copy(alpha = dim), androidx.compose.ui.graphics.BlendMode.SrcAtop), filterQuality = FilterQuality.Low)
}

private fun tone(grey: Float, light: Float) = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(grey) }.also { m -> for (i in 0..2) for (j in 0..2) m[i, j] *= light })
/** Los que están en la nube salen algo apagados; el elegido, menos. En la ficha, sin color hasta que se descargan. */
private val FAR = tone(.62f, .8f)
private val NEAR = tone(.9f, .97f)
private val GREY = tone(.12f, .55f)
private val BLACK = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); textAlign = android.graphics.Paint.Align.CENTER }

/**
 * La caja de un juego, con volumen: canto, brillo y sombra. Tiene la forma de su carátula y, mientras no la tenga, la de las cajas
 * de su consola, con su franja de color y el título. Las carátulas de verdad ya traen su franja, así que no se les pone otra.
 * [filled] es cuánto se ha descargado: la carátula va cogiendo color de abajo arriba.
 */
@Composable internal fun Case(app: App, g: Game, h: Dp, w: Dp, m: Modifier = Modifier, cut: Int = 2, deep: Boolean = false, on: () -> Boolean = { false }, filled: (() -> Float)? = null) {
    val c = consoleOf(g); val a = art(app, g, cut); val band = FACTS[c.id]?.band; val late = arriving(g.uri, a != null)
    // Si la carátula está en la consola y solo falta leerla, no da tiempo a leer el título: ponerlo sería un parpadeo.
    val soon = a == null && app.covers.version(app.covers.key(g)) != null
    // Las de disco llevan a la izquierda la bisagra de plástico.
    val hinge = if (a != null && (c.id == "ps1" || c.id == "dc")) .06f else 0f
    val ratio = (a?.ratio?.coerceIn(.5f, 1.9f) ?: c.ratio) + hinge; val ch = minOf(h, w / ratio); val shape = if (deep) RoundedCornerShape(4.dp, 7.dp, 7.dp, 4.dp) else RoundedCornerShape(3.dp, 5.dp, 5.dp, 3.dp)
    val remote = g.remote
    Box(m.size(ch * ratio, ch).drawBehind {
        val x = size.width / 40; val y = size.height / 40; val d = if (deep) 9.dp.toPx() else 3.dp.toPx()
        drawImage(Shade.soft, dstOffset = IntOffset((-12 * x).toInt(), (-12 * y + d).toInt()), dstSize = IntSize((64 * x).toInt(), (64 * y).toInt()), alpha = .62f, filterQuality = FilterQuality.Low)
        drawRoundRect(Color(0xFF0A0A0D), Offset(0f, 0f), Size(size.width + (if (deep) 4.dp else 1.5.dp).toPx(), size.height + (if (deep) 3.dp else 2.dp).toPx()), CornerRadius((if (deep) 7.dp else 5.dp).toPx()))
    }.clip(shape).drawWithCache {
        val s = size; val k = 1.dp.toPx(); val left = if (a == null) 0f else s.width * hinge / ratio
        // El brillo cruza en diagonal.
        val dx = .951f; val dy = .309f; val n = (abs(s.width * dx) + abs(s.height * dy)) / 2; val mid = Offset(s.width / 2, s.height / 2)
        val shine = Brush.linearGradient(0f to Color(0x4DFFFFFF), .22f to Color(0x12FFFFFF), .4f to Color(0x00FFFFFF), .82f to Color(0x00000000), 1f to Color(0x33000000), start = mid - Offset(dx * n, dy * n), end = mid + Offset(dx * n, dy * n))
        val base = Brush.linearGradient(listOf(Color(c.color), Color(c.dark)))
        onDrawWithContent {
            val much = late?.value ?: 1f; if (a == null || much < 1) { drawRect(base); if (band != null && !soon && a == null) strip(band, c.short) }
            if (a != null) {
                if (left > 0) drawRect(Color(if (c.id == "dc") 0xFFC65A1C else 0xFF15161A), size = Size(left, s.height))
                fun cover(f: ColorFilter?) = drawImage(a.full, dstOffset = IntOffset(left.toInt(), 0), dstSize = IntSize((s.width - left.toInt()).roundToInt() + 1, s.height.roundToInt() + 1), alpha = much, colorFilter = f, filterQuality = FilterQuality.Medium)
                if (filled == null) cover(if (!remote) null else if (on()) NEAR else FAR) else {
                    val v = filled(); if (v < 1) cover(GREY)
                    if (v >= 1) cover(null) else if (v > 0) { val y = s.height * (1 - v); clipRect(top = y) { cover(null) }; drawRect(Color(0xFF6FE08E), Offset(0f, y - 1.5f * k), Size(s.width, 3 * k)) }
                }
            }
            drawContent()
            drawRect(shine); if (left > 0) drawRect(Color(0x66000000), Offset(left - k, 0f), Size(k, s.height))
            val rim = Color(0x59FFFFFF); drawRect(rim, size = Size(s.width, k)); drawRect(rim, size = Size(k, s.height)); drawRect(Color(0x59000000), Offset(0f, s.height - k), Size(s.width, k)); drawRect(Color(0x59000000), Offset(s.width - k, 0f), Size(k, s.height))
        }
    }) {
        if (a == null && !soon && ch > 50.dp) {
            Wall(CONSOLES.indexOf(c), Modifier.fillMaxSize())
            val b = if (band == null) 0.dp else ch * band.size
            T(g.title, Modifier.align(Alignment.Center).padding(start = if (band?.side == 'l') b else 0.dp, end = if (band?.side == 'r') b else 0.dp, top = if (band?.side == 't') b else 0.dp).padding(4.dp), (ch.value * .125f).coerceIn(10f, 26f).sp, FontWeight.Black, Color.White, if (remote && ch < 120.dp) 3 else 4, TextAlign.Center)
        }
    }
}

private fun DrawScope.strip(b: Band, name: String) {
    val n = size.height * b.size; val o = if (b.side == 'r') Offset(size.width - n, 0f) else Offset.Zero; val s = if (b.side == 't') Size(size.width, n) else Size(n, size.height)
    val stops = Array(b.colors.size) { b.colors[it].first to Color(b.colors[it].second) }
    drawRect(if (b.down) Brush.verticalGradient(*stops, startY = 0f, endY = s.height) else Brush.horizontalGradient(*stops, startX = o.x, endX = o.x + s.width), o, s)
    drawContext.canvas.nativeCanvas.run {
        BLACK.color = Color(b.ink).toArgb(); BLACK.textSize = size.height * if (b.side == 't') .06f else .072f
        val x = o.x + s.width / 2; val y = s.height / 2; val m = (BLACK.ascent() + BLACK.descent()) / 2
        if (b.side == 't') drawText(name, x, y - m, BLACK) else { save(); rotate(-90f, x, y); drawText(name, x, y - m, BLACK); restore() }
    }
}

/** Lo que lleva encima la caja de un juego: la nube, o cuánto lleva descargado, y el corazón. */
@Composable internal fun Tag(m: Modifier, content: @Composable () -> Unit) = Box(m.height(24.dp).widthIn(min = 26.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xD60C0C10)).drawBehind { val k = 1.dp.toPx(); drawRoundRect(Color(0x33FFFFFF), Offset(k / 2, k / 2), Size(size.width - k, size.height - k), CornerRadius(12.dp.toPx()), Stroke(k)) }.padding(horizontal = 5.dp), Alignment.Center) { content() }
internal val HEART = Color(0xFFFF5C78)

/** Un icono sobre una pieza de color. */
@Composable internal fun Tile(c: Color, size: Dp, r: Dp, m: Modifier = Modifier, width: Dp = size, content: @Composable () -> Unit) = Box(m.size(width, size).drawBehind {
    val q = CornerRadius(r.toPx()); val k = 1.dp.toPx()
    drawRoundRect(Color(0x40000000), Offset(0f, 2 * k), this.size, q); drawRoundRect(Brush.verticalGradient(0f to edge(c, Color.White, .18f), .55f to c, 1f to edge(c, Color.Black, .22f)), Offset.Zero, this.size, q)
    drawRoundRect(Brush.verticalGradient(0f to Color(0x73FFFFFF), .4f to Color(0x00FFFFFF)), Offset(k / 2, k / 2), Size(this.size.width - k, this.size.height - k), q, style = Stroke(k))
}, Alignment.Center) { content() }

/** Un botón grande. */
@Composable internal fun Button(app: App, id: String, t: String, icon: String, first: Boolean = false, tint: Color? = null, full: Boolean = false, h: Dp = 48.dp) {
    val c = if (first) Ink else Color.White
    Row(Modifier.height(h).spot(app, id, 24.dp, 4.dp, true).drawBehind {
        val q = CornerRadius(size.height / 2); drawRoundRect(Color(0x73000000), Offset(0f, 3.dp.toPx()), size, q)
        drawRoundRect(Brush.verticalGradient(if (first) listOf(Color.White, Color(0xFFD9DADE)) else listOf(Color(0xFF3A4047), Color(0xFF262B30))), Offset.Zero, size, q)
        val k = 1.dp.toPx(); drawRoundRect(Brush.verticalGradient(0f to Color(0x40FFFFFF), .5f to Color(0x00FFFFFF)), Offset(k / 2, k / 2), Size(size.width - k, size.height - k), q, style = Stroke(k))
    }.padding(start = if (t.isEmpty()) 14.dp else 15.dp, end = if (t.isEmpty()) 14.dp else 19.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(icon, tint ?: c, 21.dp, full = full); if (t.isNotEmpty()) T(t, size = 19.sp, w = FontWeight.Bold, c = c, italic = first)
    }
}

/** Un dato con su dibujo delante, sobre el panel de color. */
@Composable internal fun Fact(icon: String?, t: String, size: TextUnit = 18.sp, full: Boolean = false) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { if (icon != null) Icon(icon, Color.White, 18.dp, full = full); T(t, size = size, w = FontWeight.Medium, c = Color.White, shade = true) }
