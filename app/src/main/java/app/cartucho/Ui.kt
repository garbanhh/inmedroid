package app.cartucho

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Los colores. Cada uno se mira por separado: al pasar de una consola a otra solo se vuelve a dibujar lo que lleva su color, no la pantalla entera. */
internal class Look(bg: () -> Color, fg: () -> Color, card: () -> Color, mut: () -> Color, accent: () -> Color, dark: () -> Color, top: () -> Color = card, line: () -> Color = { Color.Transparent }, val rich: Boolean = false, sharp: () -> Boolean = { false }) {
    constructor(bg: Color, fg: Color, card: Color, mut: Color, accent: Color, dark: Color, line: Color, sharp: Boolean) : this({ bg }, { fg }, { card }, { mut }, { accent }, { dark }, line = { line }, sharp = { sharp })
    val bg by derivedStateOf(bg); val fg by derivedStateOf(fg); val card by derivedStateOf(card); val mut by derivedStateOf(mut); val accent by derivedStateOf(accent); val dark by derivedStateOf(dark)
    /** Con el tema «Con detalle» ([rich]): el color de arriba de las tarjetas, que se aclaran un poco, y el de su borde. */
    val top by derivedStateOf(top); val line by derivedStateOf(line)
    /** Con «Mucho contraste»: negro y blanco, un borde en cada tarjeta y lo elegido en amarillo. */
    val sharp by derivedStateOf(sharp)
    val mark get() = if (sharp) SHARP else fg
    /** Lo que se oscurecen los paneles de color, para que la letra blanca se lea sobre cualquiera. */
    val shade get() = if (sharp) Color(0xA6000000) else Color.Transparent
}
internal val LocalLook = staticCompositionLocalOf<Look> { error("sin apariencia") }
internal val Ink = Color(0xFF1D1A16)
private val SHARP = Color(0xFFFFD60A)
/** El fondo de una tarjeta. */
internal fun Modifier.plate(l: Look, r: Dp = 12.dp) = if (!l.rich) background(l.card).then(if (l.sharp) Modifier.border(1.dp, l.line, RoundedCornerShape(r)) else Modifier) else background(Brush.verticalGradient(listOf(l.top, l.card))).border(1.dp, l.line, RoundedCornerShape(r))

@Composable internal fun T(
    s: String, m: Modifier = Modifier, size: TextUnit = 15.sp, w: FontWeight = FontWeight.Normal,
    c: Color = LocalLook.current.fg, lines: Int = 1, align: TextAlign = TextAlign.Start, italic: Boolean = false, shade: Boolean = false, by: androidx.compose.ui.graphics.ColorProducer? = null,
    /** Lo menos que puede encoger para caber. Sin él no encoge: se corta con puntos. */
    min: TextUnit? = null,
) { val size = grown(size, LocalGrowth.current); BasicText(s, m, TextStyle(color = c, fontSize = size, fontWeight = w, textAlign = align, lineHeight = size * 1.2f, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, shadow = if (shade) Shadow(Color(0x99000000), Offset(0f, 2f), 8f) else null), maxLines = lines, overflow = TextOverflow.Ellipsis, color = by, autoSize = min?.let { androidx.compose.foundation.text.TextAutoSize.StepBased(it, size, 1.sp) }) }

/**
 * Marco de selección + toque + desplazamiento automático hasta el elemento elegido.
 * Lo marcado se mira al dibujar: al moverse solo se repintan el que se deja y el nuevo, sin rehacer nada.
 */
@Composable internal fun Modifier.item(app: App, id: String, r: Dp = 12.dp, scroll: Boolean = true, ring: Boolean = true, mark: Color = LocalLook.current.mark): Modifier {
    val thick = if (LocalLook.current.sharp) 4.dp else 2.5.dp
    val m = if (!scroll) this else {
        val req = remember { BringIntoViewRequester() }
        LaunchedEffect(id) { snapshotFlow { app.sel == id }.collect { if (it) req.bringIntoView() } }
        bringIntoViewRequester(req)
    }
    return m.then(if (!ring) Modifier.padding(2.dp) else Modifier.drawWithContent {
        drawContent()
        if (app.sel == id) { val w = thick.toPx(); drawRoundRect(mark, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius((r + 4.dp).toPx() - w / 2), Stroke(w)) }
    }.padding(5.dp))
        .clip(RoundedCornerShape(r))
        .clickable(null, null) { app.select(id); app.activate(id) }
}

@Composable fun Ui(app: App) {
    if (app.rich) return Detail(app)
    val look = remember(app) {
        // Mientras se eligen marcas, el color es el de la marca.
        fun tone(brand: (Brand) -> Long, console: (Console) -> Long) = Color(if (app.shown == Screen.CONSOLES && !app.inside) brand(BRANDS[app.brand]) else console(app.console))
        fun dark() = tone(Brand::dark, Console::dark)
        fun pick(light: Color, tinted: () -> Color, night: Color, sharp: Color) = { when (app.option("look")) { 1 -> light; 2 -> tinted(); 3 -> sharp; else -> night } }
        Look(pick(Color(0xFFF4F2EC), ::dark, Color(0xFF0F0F10), Color.Black), pick(Ink, { Color.White }, Color.White, Color.White), pick(Color.White, { Color(0x44000000) }, Color(0xFF232326), Color(0xFF0E0E10)), pick(Color(0xFF5F5A52), { Color(0xCCFFFFFF) }, Color(0xFFA9A9AE), Color(0xFFE6E6EA)),
            { when (app.option("accent")) { 1 -> Color(0xFF7A4BD1); 2 -> Color(0xFF2F6FD6); 3 -> Color(0xFF23855A); 4 -> Color(0xFFC2611A); 5 -> Color(0xFFC03445); else -> tone(Brand::color, Console::color) } }, ::dark, line = { Color(0x8CFFFFFF) }, sharp = { app.option("look") == 3 })
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(app.loaded) { if (app.loaded) { delay(600); warmBrand(app, app.brand, ctx) } }
    CompositionLocalProvider(LocalLook provides look, LocalGrowth provides if (app.option("text") == 1) GROWTH else 0f) {
        BoxWithConstraints(Modifier.fillMaxSize().background(look.bg).displayCutoutPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            val wide = maxWidth > 560.dp
            app.columns = if (wide) 5 else 3; app.appColumns = if (wide) 7 else 4
            app.emuColumns = if (wide) 3 else 2; app.keyColumns = if (wide) 10 else if (maxHeight < 400.dp && maxWidth >= 370.dp) 8 else 7; app.homeSlots = if (wide) 6 else 4
            app.coverCut = cutFor(constraints.maxWidth / app.columns)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Top(app, wide)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (app.shown) {
                        Screen.HOME -> Home(app)
                        Screen.CONSOLES, Screen.LIBRARY -> if (app.shown == Screen.LIBRARY && app.option("games") == 1) GameList(app) else Browse(app)
                        Screen.FAVS -> if (app.favTabs.isEmpty()) Message("Aún no tienes favoritos", "Pulsa Y sobre cualquier juego y aparecerá aquí.\n\nY con «Listas», en la pantalla de un juego, puedes hacer las tuyas: los pendientes, los terminados…") else Favourites(app)
                        Screen.APPS -> Apps(app)
                        Screen.APP -> AppMenu(app)
                        Screen.SETTINGS -> Settings(app)
                        Screen.SEARCH -> Search(app)
                        Screen.GAME -> GameDetail(app)
                        else -> Other(app)
                    }
                }
                StatusBar(app, wide)
            }
            if (app.screen == Screen.QUICK) Quick(app, Modifier.align(Alignment.TopEnd))
            // Los avisos salen sobre la barra de abajo, para no tapar ni las pestañas ni los juegos.
            Toast(app, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** Las pantallas que se usan de vez en cuando. Son las mismas en los dos temas. */
@Composable internal fun Other(app: App) {
    when (app.shown) {
        Screen.ASKHOME -> Message("¿Quieres que Inmedroid sea tu pantalla principal?", "Al encender la consola o pulsar el botón Home verás tus juegos directamente. Android te pedirá confirmarlo, y puedes volver atrás cuando quieras desde Ajustes.") {
            Pill(app, "sethome", "Sí, usar Inmedroid"); Pill(app, "later", "Ahora no", true)
        }
        Screen.EMUS -> Emulators(app)
        Screen.COVER -> CoverPicker(app)
        Screen.VERSIONS -> Versions(app)
        Screen.CLOUD -> CloudScreen(app)
        Screen.PASS -> Secret(app)
        Screen.TOPICS -> Topics(app)
        Screen.TOPIC -> TopicConsole(app)
        Screen.KITS -> Kits(app)
        Screen.EMU -> Emulator(app)
        Screen.OPTIONS -> app.board?.let { b -> Column { BoardTabs(b, Modifier.padding(bottom = 5.dp)); BoardPage(b, Modifier.weight(1f)) } }
        Screen.UPDATE -> Update(app)
        Screen.CREDITS -> Credits(app)
        Screen.COPY -> CopyScreen(app)
        Screen.LOADS -> LoadScreen(app)
        Screen.ROOM -> RoomScreen(app)
        Screen.CHECK -> CheckScreen(app)
        Screen.LISTS -> ListScreen(app)
        Screen.EMPTY -> Panel(app, "Añade juegos", if (app.folder == null) "Primero elige la carpeta donde guardas tus juegos." else "Crea la carpeta ${app.console.folder}, copia ahí tus juegos y aparecerán solos.") {
            Pill(app, "mkdir", if (app.folder == null) "Elegir carpeta" else "Crear carpeta"); Pill(app, "rescan", "Buscar otra vez", true)
        }
        Screen.WELCOME -> Message("¿Dónde están tus juegos?", "Elige la carpeta donde los guardas, por ejemplo «Juegos». Android no deja elegir la memoria entera. Reconocemos a qué consola pertenece cada juego y los ordenamos por ti.") {
            Pill(app, "folder", "Elegir carpeta"); Pill(app, "skip", "Más tarde", true)
        }
        else -> {}
    }
}

/** Lo que se lee arriba en las pantallas que no son una pestaña. */
internal fun titleOf(app: App, s: Screen, wide: Boolean) = when (s) {
    Screen.WELCOME, Screen.ASKHOME -> "Bienvenida"
    Screen.CREDITS -> "Créditos"
    Screen.COPY -> "Copia de seguridad"
    Screen.LOADS -> "Descargas"
    Screen.CHECK -> "Comprobar mi consola"
    Screen.LISTS -> if (wide) "Listas de " + app.game?.title.orEmpty() else "Listas"
    Screen.ROOM -> when (app.room.page) { "games" -> "Juegos descargados"; "cores" -> "Emuladores"; else -> "Espacio ocupado" }
    Screen.CLOUD, Screen.PASS -> "Telegram"
    Screen.TOPICS, Screen.TOPIC -> "Temas y consolas"
    Screen.KITS -> "BIOS de tu grupo"
    Screen.UPDATE -> "Actualizar"
    Screen.SEARCH -> if (app.label != null) (if (app.label == "") "Lista nueva" else "Cambiar el nombre") else if (app.naming) "Buscar carátula" else "Buscar"
    Screen.COVER -> if (wide) "Carátula de " + app.game?.title.orEmpty() else "Carátula"
    Screen.VERSIONS -> app.game?.title.orEmpty()
    Screen.EMUS -> "Emuladores"
    Screen.OPTIONS -> "Ajustes de ${app.console.emulator}"
    Screen.APP -> "Apps"
    else -> app.console.name + if (s != Screen.LIBRARY) "" else listOf("", " • Instalados", " • En la nube")[app.show] + if (app.spanish) " • En español" else ""
}

@Composable private fun Toast(app: App, m: Modifier) {
    val look = LocalLook.current
    if (app.toast.isNotEmpty()) T(app.toast, m.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(look.fg).padding(14.dp, 4.dp), 14.sp, FontWeight.Bold, look.bg, 3, TextAlign.Center)
}

@Composable private fun Top(app: App, wide: Boolean) {
    val l = LocalLook.current; val d = app.device
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Con las carátulas al lado de la lista de consolas, se sigue dentro de «Consolas».
        val s = if (app.shown == Screen.LIBRARY && app.option("games") == 0) Screen.CONSOLES else app.shown
        BoxWithConstraints(Modifier.weight(1f)) {
        // En pantallas estrechas la letra encoge lo justo para que se vean siempre todas las pestañas.
        val fit = (maxWidth.value / (415 * androidx.compose.ui.platform.LocalDensity.current.fontScale)).coerceIn(.65f, 1f)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            if (s.tab != null) Screen.tabs.forEach { t ->
                val cur = t == s; val req = remember { BringIntoViewRequester() }
                LaunchedEffect(cur) { if (cur) req.bringIntoView() }
                Box(Modifier.bringIntoViewRequester(req).item(app, "t:" + t.name, 8.dp)) { Steady { T(t.tab!!, Modifier.padding((5 * fit).dp, 1.dp), 18.sp * fit, if (cur) FontWeight.Bold else FontWeight.Normal, if (cur) l.fg else l.mut) } }
            } else T(titleOf(app, s, wide), Modifier.padding(10.dp, 6.dp), 18.sp, FontWeight.Bold)
        } }
        if (s.tab != null) Box(Modifier.item(app, "search", 8.dp).padding(4.dp, 2.dp)) { Icon("search", l.fg) }
        Row(Modifier.item(app, "quick", 8.dp).padding(4.dp, 2.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
            if (d.airplane) Icon("plane", l.fg, 17.dp)
            if (d.bluetooth && wide) Icon("bt", l.fg, 17.dp)
            WifiIcon(d.net, d.bars, d.online, l.fg)
            BatteryIcon(d.battery, d.charging, l.fg)
            if (wide) T("${d.battery}%", w = FontWeight.Bold)
        }
    }
}

internal val SHOWS = SETTINGS.first { it.id == "cloud" }.options

internal val HOUR = DateTimeFormatter.ofPattern("HH:mm")
private val DATE = DateTimeFormatter.ofPattern("EEEE • d MMM", Locale.forLanguageTag("es"))

/** Barra inferior: hora, fecha y sitio a la izquierda; botones a la derecha. Va en trozos, para que al moverse solo cambie el del medio. */
@Composable private fun StatusBar(app: App, wide: Boolean) {
    val now = remember { mutableStateOf(minute()) }
    LaunchedEffect(Unit) { while (true) { now.value = minute(); delay(5000) } }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(LocalLook.current.mut.copy(alpha = .28f)))
        Row(verticalAlignment = Alignment.CenterVertically) { Clock(now); Doing(app, wide, now); Hints(app, wide) }
    }
}
internal fun minute() = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES)
@Composable private fun Clock(now: State<LocalDateTime>) = T(now.value.format(HOUR), w = FontWeight.Bold)

/** Dónde se está y qué se está descargando. */
@Composable private fun RowScope.Doing(app: App, wide: Boolean, now: State<LocalDateTime>) {
    val l = LocalLook.current; val g = app.gameOf(app.sel); val a = app.appOf(app.sel)
    val where = when {
        a != null -> a.name
        app.screen == Screen.CONSOLES && !app.inside -> BRANDS[app.brand].name
        app.screen == Screen.CONSOLES -> app.shownConsoles().let { "${app.console.name}, ${it.indexOf(app.ci) + 1} de ${it.size}" }
        app.screen == Screen.LIBRARY && g != null -> app.libGames().let { "${app.console.name}, ${it.place(g) + 1} de ${it.size}" }
        app.screen == Screen.QUICK || app.screen == Screen.APP || app.screen == Screen.EMUS || app.screen == Screen.SEARCH || app.screen == Screen.CREDITS || app.screen == Screen.UPDATE || app.screen == Screen.COPY || app.screen == Screen.LOADS || app.screen == Screen.ROOM || app.screen == Screen.CHECK -> "Inmedroid"
        app.screen == Screen.COVER && app.pages() > 1 -> "página ${app.page + 1} de ${app.pages()}"
        app.screen == Screen.TOPICS && app.topicPages() > 1 -> "página ${app.page + 1} de ${app.topicPages()}"
        app.screen == Screen.KITS && app.kitPages() > 1 -> "página ${app.page + 1} de ${app.kitPages()}"
        app.screen == Screen.CLOUD || app.screen == Screen.KITS || app.screen == Screen.PASS || app.screen == Screen.TOPICS || app.screen == Screen.TOPIC -> "Inmedroid"
        else -> app.screen.tab ?: app.console.name
    }
    val left = app.covers.left.takeIf { app.screen != Screen.COVER } ?: 0
    val down = app.cloud.queue; val pc = "${(app.cloud.progress * 100).roundToInt()} %"
    val doing = if (down.isNotEmpty()) "${app.cloud.phase} ${app.cloud.remotes[down[0]]?.game?.title.orEmpty()}: $pc" + (if (down.size > 1) " (y ${down.size - 1} más)" else "") else if (app.scanning) "Buscando juegos…" else if (left > 0) "Carátulas: faltan $left" else ""
    // Donde no caben más palabras, solo un dibujo y el número.
    val brief = !wide || app.screen == Screen.LIBRARY || app.screen == Screen.SETTINGS
    T(if (!wide) "" else if (doing.isNotEmpty()) (if (brief) where else "$where • $doing") else now.value.format(DATE).replaceFirstChar { it.uppercase() } + " • " + where, Modifier.weight(1f).padding(horizontal = 12.dp), 14.sp, c = l.mut)
    if (brief && doing.isNotEmpty()) { val scan = app.scanning && down.isEmpty(); Icon(if (scan) "refresh" else "down", l.mut, 15.dp); T(if (scan) "" else if (down.isNotEmpty()) pc else "$left", Modifier.padding(start = 4.dp, end = 12.dp), 13.sp, c = l.mut) }
}

/** Qué hace cada botón en esta pantalla. */
@Composable internal fun hints(app: App, wide: Boolean): List<Pair<String, String>> {
    val option by remember { derivedStateOf { app.sel.startsWith("s:") } }; val emulator by remember { derivedStateOf { app.sel.startsWith("e:") } }
    return when (app.screen) {
        Screen.HOME, Screen.FAVS -> listOf("X" to "BUSCAR", "Y" to "FAVORITO", "A" to "ABRIR")
        Screen.APPS -> listOf("X" to "ORDENAR", "Y" to "OPCIONES", "A" to "ABRIR")
        Screen.QUICK -> listOf("◀ ▶" to "CAMBIAR", "A" to "ABRIR", "B" to "CERRAR")
        Screen.ASKHOME -> listOf("A" to "ACEPTAR")
        Screen.CONSOLES -> listOfNotNull("X" to if (app.inside) "AJUSTES" else "AL AZAR", ("Y" to "NUBE").takeIf { app.cloudy }, "A" to if (app.inside) "JUEGOS" else "ENTRAR")
        Screen.LIBRARY -> listOf("X" to if (app.option("games") == 0) "LISTA" else "CARÁTULAS", "Y" to "FAVORITO", "A" to "ABRIR", "B" to "VOLVER")
        Screen.SETTINGS -> listOfNotNull(if (wide) "START" to "PANEL RÁPIDO" else null, "A" to if (option) "CAMBIAR" else "ELEGIR", "B" to "VOLVER")
        Screen.EMUS -> listOfNotNull(("Y" to "AJUSTES").takeIf { emulator }, "A" to if (emulator) "VER" else "ACEPTAR", "B" to "VOLVER")
        Screen.OPTIONS -> listOfNotNull(("X" to "DE FÁBRICA").takeIf { app.board?.pick == -1 }, "A" to "ELEGIR", "B" to "VOLVER")
        Screen.SEARCH -> listOf("A" to "ELEGIR", "B" to "BORRAR")
        Screen.WELCOME -> listOf("A" to "ACEPTAR")
        Screen.TOPICS -> listOfNotNull(("L R" to "MÁS").takeIf { app.topicPages() > 1 }, "A" to if (app.cloud.topics.any { "tp:${it.id}" == app.sel && app.cloud.holdsBios(it) }) "VER" else "CAMBIAR", "B" to "VOLVER")
        Screen.KITS -> listOfNotNull(("L R" to "MÁS").takeIf { app.kitPages() > 1 }, "B" to "VOLVER")
        Screen.PASS -> listOf("L R" to "TECLAS", "A" to "ESCRIBIR", "B" to "BORRAR")
        Screen.VERSIONS -> app.versionOf(app.sel).let { v -> val busy = v?.games?.any { it.uri in app.cloud.queue } == true
            listOfNotNull(("X" to "QUITAR").takeIf { v?.games?.any { app.cloud.canDrop(it.uri) } == true }, "A" to if (busy) "CANCELAR" else if (v?.here == true) "JUGAR" else "DESCARGAR", "B" to "VOLVER") }
        Screen.LISTS -> { val on by remember { derivedStateOf { app.listAt(app.sel).let { it != null && it in app.lists } } }; val g = app.game; val n = app.listAt(app.sel); listOfNotNull(("X" to "BORRAR").takeIf { on }, ("Y" to "NOMBRE").takeIf { on }, "A" to if (n == null) "CREAR" else if (g != null && app.inList(n, g)) "QUITAR" else "PONER", ("B" to "VOLVER").takeIf { wide || !on }) }
        Screen.CHECK -> { val v by remember { derivedStateOf { app.checkup.at(app.sel)?.verb } }; listOfNotNull((v ?: "COMPROBAR").takeIf { it.isNotEmpty() }?.let { "A" to it }, "B" to "VOLVER") }
        Screen.ROOM -> { val p = app.room.page; listOfNotNull(("X" to "QUITAR").takeIf { p == "games" && !app.room.games.isNullOrEmpty() }, "A" to if (p == "cores") "QUITAR" else if (p.isEmpty() || !app.room.games.isNullOrEmpty()) "VER" else "ACEPTAR", "B" to "VOLVER") }
        Screen.LOADS -> { val i by remember { derivedStateOf { app.loads.indexOf(app.sel.removePrefix("dl:")) } }; val u = app.sel.removePrefix("dl:"); listOfNotNull(("X" to "QUITAR").takeIf { i >= 0 }, "A" to if (i < 0) "ACEPTAR" else if (u in app.cloud.failed) "REINTENTAR" else if (i > 0) "ANTES" else if (app.cloud.paused) "SEGUIR" else "PAUSAR", "B" to "VOLVER") }
        Screen.COPY -> { val on by remember { derivedStateOf { app.rescue.at(app.sel) != null } }; listOfNotNull(("X" to "BORRAR").takeIf { on }, ("A" to if (on) "RECUPERAR" else "ACEPTAR").takeIf { !on || app.rescue.at(app.sel)?.head != null }, "B" to "VOLVER") }
        Screen.COVER -> listOfNotNull(("L R" to "MÁS").takeIf { app.pages() > 1 }, "A" to "ELEGIR", "B" to "VOLVER")
        else -> listOf("A" to "ACEPTAR", "B" to "VOLVER")
    }
}
@Composable private fun Hints(app: App, wide: Boolean) {
    val l = LocalLook.current; val hints = hints(app, wide)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { (if (wide) hints else hints.takeLast(3)).forEach { (k, t) -> Row(verticalAlignment = Alignment.CenterVertically) {
        T(k, Modifier.clip(RoundedCornerShape(10.dp)).background(l.fg).padding(6.dp, 1.dp), 12.sp, FontWeight.Bold, l.bg)
        T(t, Modifier.padding(start = 5.dp), 13.sp, FontWeight.Bold)
    } } }
}

@Composable internal fun Pill(app: App, id: String, t: String, second: Boolean = false, color: Color? = null, icon: String? = null) {
    val c = if (second || color != null) Color.White else Ink
    Row(Modifier.item(app, id, 21.dp).background(color ?: if (second) Color(0xE6262B30) else Color.White).padding(15.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        if (icon != null) Icon(icon, c, 17.dp)
        if (t.isNotEmpty()) T(t, w = FontWeight.Bold, c = c, italic = !second && color == null)
    }
}

@Composable internal fun Message(title: String, text: String, more: (@Composable RowScope.() -> Unit)? = null, buttons: @Composable RowScope.() -> Unit = {}) = BoxWithConstraints(Modifier.fillMaxHeight()) {
    // Si no cabe, se junta y se encoge: aquí no se puede bajar con los botones.
    val st = rememberScrollState(); var over by remember(title, text) { mutableStateOf(false) }
    LaunchedEffect(title, text) { snapshotFlow { st.maxValue }.collect { if (it in 1 until Int.MAX_VALUE) over = true } }
    val tight = over || text.length > 240 && maxWidth < 400.dp && maxHeight < 340.dp
    Column(Modifier.fillMaxHeight().widthIn(max = 560.dp).verticalScroll(st), Arrangement.Center) {
        T(title, size = if (tight) 23.sp else 32.sp, w = FontWeight.Black, lines = 3)
        T(if (tight) text.replace("\n\n", "\n") else text, Modifier.padding(top = if (tight) 4.dp else 10.dp), if (tight) 14.sp else 16.sp, lines = 12)
        Row(Modifier.padding(top = if (tight) 6.dp else 14.dp), Arrangement.spacedBy(4.dp), content = buttons)
        if (more != null) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), content = more)
    }
}

/** El color de la consola, más vivo, para los fondos grandes. */
internal fun vivid(c: Long): Color {
    val h = FloatArray(3); android.graphics.Color.colorToHSV(c.toInt(), h)
    return Color.hsv(h[0], (h[1] * 1.05f).coerceAtMost(1f), h[2].coerceAtLeast(.8f))
}

/** Panel grande con la foto de la consola y el texto abajo a la izquierda. */
@Composable internal fun Panel(app: App, title: String, text: String, console: Console = app.console, over: String = "", small: Boolean = false, buttons: @Composable RowScope.() -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))) {
        val wide = maxWidth > 520.dp; val tight = maxHeight < 125.dp; val low = maxHeight < 76.dp
        Crossfade(console, Modifier.fillMaxSize(), tween(220)) { x ->
            val v = vivid(x.color)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(lerp(v, Color.White, .1f), v, lerp(v, Color.Black, .12f))))) {
                Box(Modifier.fillMaxSize().background(LocalLook.current.shade))
                ConsolePhoto(x.id, when {
                    small -> Modifier.align(BiasAlignment(.85f, 0f)).fillMaxHeight().fillMaxWidth(if (wide) .5f else .42f).padding(8.dp)
                    wide -> Modifier.align(BiasAlignment(.3f, -1f)).fillMaxWidth(.68f).fillMaxHeight(.86f).padding(top = 12.dp)
                    else -> Modifier.align(Alignment.TopCenter).fillMaxWidth().fillMaxHeight(.58f).padding(10.dp)
                })
            }
        }
        // Oscurece la zona del texto para que se lea sobre cualquier foto.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.5f to Color.Transparent, 1f to Color(0x8C000000))))
        val part = if (small) { if (wide) .6f else .54f } else if (wide) .7f else 1f
        Column(Modifier.align(Alignment.BottomStart).padding(start = 18.dp, end = 12.dp, bottom = if (low) 5.dp else 9.dp)) {
            if (over.isNotEmpty() && !tight) T(over, c = Color.White, w = FontWeight.Medium, shade = true)
            T(title, Modifier.fillMaxWidth(if (small) .62f else part), if (low) 23.sp else if (small) 27.sp else 32.sp, FontWeight.Bold, Color.White, if (tight) 1 else 2, italic = true, shade = true)
            Steady(low) { T(text, Modifier.padding(top = if (low) 0.dp else 2.dp, bottom = if (low) 2.dp else 5.dp).fillMaxWidth(if (small && low && !wide) .58f else part), if (low) 13.sp else if (small) 15.sp else 17.sp, FontWeight.Medium, Color.White, if (low) 1 else 3, shade = true, min = if (low) 11.sp else null) }
            Row(Modifier.horizontalScroll(rememberScrollState()), content = buttons)
        }
    }

internal fun count(n: Int) = "${number(n)} " + if (n == 1) "juego" else "juegos"

internal fun ago(p: Played?): String {
    if (p == null) return "Sin jugar todavía"
    return "Jugado ${since(p)} • ${p.times} ${if (p.times == 1) "vez" else "veces"}"
}
internal fun since(p: Played): String {
    val m = (System.currentTimeMillis() - p.last) / 60_000
    return when { m < 1 -> "ahora mismo"; m < 60 -> "hace $m min"; m < 1440 -> "hace ${m / 60} h"; m < 2880 -> "ayer"; else -> "hace ${m / 1440} días" }
}

/** El botón principal de un juego: jugar o, si está en Telegram, descargarlo. */
@Composable internal fun Main(app: App, g: Game, icon: Boolean = true) {
    val on = app.turn(g) >= 0
    Pill(app, "play", if (!g.remote) "Jugar" else if (on) "Cancelar" else "Descargar", icon = if (!icon) null else if (!g.remote) "play" else if (on) null else "down")
}
/** [snug]: van cinco seguidas en una pantalla pequeña y tienen que caber todas. */
@Composable internal fun Line(app: App, id: String, a: String, b: String, end: String, icon: String, snug: Boolean = false) = BoxWithConstraints {
    val l = LocalLook.current; val slim = maxWidth < 330.dp; val big = LocalGrowth.current > 0
    // Si no cabe a la derecha, el valor ocupa el sitio de la explicación.
    val under = if (slim && end.isNotEmpty()) end else b
    Row(Modifier.item(app, id).fillMaxWidth().plate(l).padding(14.dp, if (snug) (if (big) 0.dp else 1.dp) else if (slim) 4.dp else if (under.isEmpty()) 12.dp else 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (!slim) Icon(icon, l.fg, 21.dp)
        Steady(snug) { Column(Modifier.weight(1f)) { T(a, w = FontWeight.Bold); if (under.isNotEmpty()) T(under, size = if (snug && big) 14.5.sp else 13.sp, c = l.mut) } }
        if (end.isNotEmpty() && !slim) T(end, w = FontWeight.Bold)
    }
}

@Composable internal fun KeyCap(app: App, id: String, t: String, m: Modifier, fits: Boolean = false) =
    Box(m.item(app, id, 8.dp).plate(LocalLook.current, 8.dp).padding(vertical = if (fits) 0.dp else 7.dp), Alignment.Center) { Steady { T(t, w = FontWeight.Bold) } }
