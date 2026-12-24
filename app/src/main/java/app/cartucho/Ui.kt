package app.cartucho

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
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
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Los colores. Cada uno se mira por separado: al pasar de una consola a otra solo se vuelve a dibujar lo que lleva su color, no la pantalla entera. */
internal class Look(bg: () -> Color, fg: () -> Color, card: () -> Color, mut: () -> Color, accent: () -> Color, dark: () -> Color, top: () -> Color = card, line: () -> Color = { Color.Transparent }, val rich: Boolean = false) {
    constructor(bg: Color, fg: Color, card: Color, mut: Color, accent: Color, dark: Color) : this({ bg }, { fg }, { card }, { mut }, { accent }, { dark })
    val bg by derivedStateOf(bg); val fg by derivedStateOf(fg); val card by derivedStateOf(card); val mut by derivedStateOf(mut); val accent by derivedStateOf(accent); val dark by derivedStateOf(dark)
    /** Con el tema «Con detalle» ([rich]): el color de arriba de las tarjetas, que se aclaran un poco, y el de su borde. */
    val top by derivedStateOf(top); val line by derivedStateOf(line)
}
internal val LocalLook = staticCompositionLocalOf<Look> { error("sin apariencia") }
internal val Ink = Color(0xFF1D1A16)
/** El fondo de una tarjeta. */
internal fun Modifier.plate(l: Look, r: Dp = 12.dp) = if (!l.rich) background(l.card) else background(Brush.verticalGradient(listOf(l.top, l.card))).border(1.dp, l.line, RoundedCornerShape(r))

@Composable internal fun T(
    s: String, m: Modifier = Modifier, size: TextUnit = 15.sp, w: FontWeight = FontWeight.Normal,
    c: Color = LocalLook.current.fg, lines: Int = 1, align: TextAlign = TextAlign.Start, italic: Boolean = false, shade: Boolean = false,
) = BasicText(s, m, TextStyle(color = c, fontSize = size, fontWeight = w, textAlign = align, lineHeight = size * 1.2f, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, shadow = if (shade) Shadow(Color(0x99000000), Offset(0f, 2f), 8f) else null), maxLines = lines, overflow = TextOverflow.Ellipsis)

/**
 * Marco de selección + toque + desplazamiento automático hasta el elemento elegido.
 * Lo marcado se mira al dibujar: al moverse solo se repintan el que se deja y el nuevo, sin rehacer nada.
 */
@Composable internal fun Modifier.item(app: App, id: String, r: Dp = 12.dp, scroll: Boolean = true, ring: Boolean = true, mark: Color = LocalLook.current.fg): Modifier {
    val m = if (!scroll) this else {
        val req = remember { BringIntoViewRequester() }
        LaunchedEffect(id) { snapshotFlow { app.sel == id }.collect { if (it) req.bringIntoView() } }
        bringIntoViewRequester(req)
    }
    return m.then(if (!ring) Modifier.padding(2.dp) else Modifier.drawWithContent {
        drawContent()
        if (app.sel == id) { val w = 2.5.dp.toPx(); drawRoundRect(mark, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius((r + 4.dp).toPx() - w / 2), Stroke(w)) }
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
        fun pick(light: Color, tinted: () -> Color, night: Color) = { when (app.option("look")) { 1 -> light; 2 -> tinted(); else -> night } }
        Look(pick(Color(0xFFF4F2EC), ::dark, Color(0xFF0F0F10)), pick(Ink, { Color.White }, Color.White), pick(Color.White, { Color(0x44000000) }, Color(0xFF232326)), pick(Color(0xFF5F5A52), { Color(0xCCFFFFFF) }, Color(0xFFA9A9AE)),
            { when (app.option("accent")) { 1 -> Color(0xFF7A4BD1); 2 -> Color(0xFF2F6FD6); 3 -> Color(0xFF23855A); 4 -> Color(0xFFC2611A); 5 -> Color(0xFFC03445); else -> tone(Brand::color, Console::color) } }, ::dark)
    }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(app.loaded) { if (app.loaded) { delay(600); warmBrand(app, app.brand, ctx) } }
    CompositionLocalProvider(LocalLook provides look) {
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
                Box(Modifier.bringIntoViewRequester(req).item(app, "t:" + t.name, 8.dp)) { T(t.tab!!, Modifier.padding((5 * fit).dp, 1.dp), 18.sp * fit, if (cur) FontWeight.Bold else FontWeight.Normal, if (cur) l.fg else l.mut) }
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

/** Panel rápido: se abre con Start o tocando el wifi y la batería. */
@Composable private fun Quick(app: App, m: Modifier) {
    val l = LocalLook.current; val d = app.device
    // En las pantallas bajas, el título y el espacio libre dejan sitio a los botones: todo tiene que verse sin desplazarse.
    val tight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp < 380; val pad = if (tight) 6.dp else 10.dp
    Box(Modifier.fillMaxSize().background(l.bg.copy(alpha = .72f)).clickable(remember { MutableInteractionSource() }, null) { app.closeQuick() })
    Column(m.widthIn(max = 380.dp).clip(RoundedCornerShape(20.dp)).background(l.bg).background(l.card).border(1.dp, l.mut.copy(alpha = .3f), RoundedCornerShape(20.dp))
        .clickable(remember { MutableInteractionSource() }, null) {}.verticalScroll(rememberScrollState()).padding(12.dp, if (tight) 8.dp else 12.dp)) {
        if (!tight) Row(Modifier.padding(8.dp, 2.dp, 8.dp, 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            T("Ajustes rápidos", Modifier.weight(1f), 18.sp, FontWeight.Bold)
            BatteryIcon(d.battery, d.charging, l.fg); T("${d.battery}%" + if (d.charging) " • cargando" else "", size = 14.sp)
        }
        // Qué juegos se ven: así se puede cambiar desde cualquier lista.
        Row {
            if (app.cloudy) Tile(app, "show", "Juegos", SHOWS[app.show], app.show != 0, Modifier.weight(1f), pad) { Icon("cloud", it, 22.dp) }
            Tile(app, "lang", "Idioma", if (app.spanish) "Solo en español" else "Todos", app.spanish, Modifier.weight(1f), pad) { Icon("talk", it, 22.dp) }
        }
        Row {
            Tile(app, "q:wifi", "Wifi", d.netText, d.net == Net.WIFI, Modifier.weight(1f), pad) { WifiIcon(d.net, d.bars, d.online, it, 22.dp) }
            Tile(app, "q:bt", "Bluetooth", if (d.bluetooth) "Encendido" else "Apagado", d.bluetooth, Modifier.weight(1f), pad) { Icon("bt", it, 22.dp) }
        }
        Slider(app, "q:vol", if (d.volume > 0) "volume" else "mute", "Volumen", d.volume, pad, d::changeVolume)
        Slider(app, "q:bri", "sun", "Brillo", d.brightness, pad, app::dim)
        Row {
            Tile(app, "q:air", "Modo avión", if (d.airplane) "Encendido" else "Apagado", d.airplane, Modifier.weight(1f), pad) { Icon("plane", it, 22.dp) }
            Tile(app, "sys", "Android", "Todos los ajustes", false, Modifier.weight(1f), pad) { Icon("tune", it, 22.dp) }
        }
        if (!tight) T(d.free, Modifier.padding(8.dp, 6.dp, 8.dp, 0.dp), 13.sp, c = l.mut)
    }
}

@Composable private fun Tile(app: App, id: String, a: String, b: String, on: Boolean, m: Modifier, pad: Dp, icon: @Composable (Color) -> Unit) {
    val l = LocalLook.current; val c = if (on) Color.White else l.fg
    Row(m.item(app, id, 14.dp).fillMaxWidth().background(if (on) l.accent else l.mut.copy(alpha = .16f)).padding(12.dp, pad), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        icon(c); Column { T(a, w = FontWeight.Bold, c = c); T(b, size = 13.sp, c = c.copy(alpha = .82f)) }
    }
}

@Composable private fun Slider(app: App, id: String, icon: String, name: String, v: Float, pad: Dp, change: (Float) -> Unit) {
    val l = LocalLook.current
    Row(Modifier.item(app, id, 14.dp).fillMaxWidth().background(l.mut.copy(alpha = .16f)).padding(12.dp, pad), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Icon(icon, l.fg, 22.dp)
        T(name, Modifier.width(66.dp), w = FontWeight.Bold)
        Box(Modifier.weight(1f).height(24.dp).pointerInput(id) {
            awaitEachGesture {
                val down = awaitFirstDown(); down.consume(); app.select(id); change(down.position.x / size.width)
                drag(down.id) { it.consume(); change(it.position.x / size.width) }
            }
        }, Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(l.mut.copy(alpha = .3f)))
            Box(Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(l.fg))
        }
        T("${(v * 100).toInt()}", Modifier.width(30.dp), 14.sp, align = TextAlign.End)
    }
}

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
        app.screen == Screen.CONSOLES -> app.shownConsoles().let { "${app.console.short}, ${it.indexOf(app.ci) + 1} de ${it.size}" }
        app.screen == Screen.LIBRARY && g != null -> app.libGames().let { "${app.console.short}, ${it.place(g) + 1} de ${it.size}" }
        app.screen == Screen.QUICK || app.screen == Screen.APP || app.screen == Screen.EMUS || app.screen == Screen.SEARCH || app.screen == Screen.CREDITS || app.screen == Screen.UPDATE || app.screen == Screen.COPY || app.screen == Screen.LOADS || app.screen == Screen.ROOM || app.screen == Screen.CHECK -> "Inmedroid"
        app.screen == Screen.COVER && app.pages() > 1 -> "página ${app.page + 1} de ${app.pages()}"
        app.screen == Screen.TOPICS && app.topicPages() > 1 -> "página ${app.page + 1} de ${app.topicPages()}"
        app.screen == Screen.CLOUD || app.screen == Screen.PASS || app.screen == Screen.TOPICS || app.screen == Screen.TOPIC -> "Inmedroid"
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
        Screen.TOPICS -> listOfNotNull(("L R" to "MÁS").takeIf { app.topicPages() > 1 }, "A" to "CAMBIAR", "B" to "VOLVER")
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

/** Los créditos, más juntos en las pantallas bajas para que se lean enteros sin desplazar. */
@Composable private fun Credits(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val low = maxHeight < 340.dp; val narrow = maxWidth < 400.dp
    val st = rememberScrollState(); var over by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { snapshotFlow { st.maxValue }.collect { if (it in 1 until Int.MAX_VALUE) over = true } }
    Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).verticalScroll(st), Arrangement.Center) {
        CREDITS.split("\n\n").forEach { T(it, Modifier.padding(horizontal = 6.dp).padding(bottom = if (low || over) 3.dp else 9.dp), if (narrow && low) (if (over) 10.sp else 10.5.sp) else if (over) 11.sp else if (low) 12.sp else 14.sp, lines = 9) }
        Row { Pill(app, "back", "Volver") }
    }
}

/** El color de la consola, más vivo, para los fondos grandes. */
internal fun vivid(c: Long): Color {
    val h = FloatArray(3); android.graphics.Color.colorToHSV(c.toInt(), h)
    return Color.hsv(h[0], (h[1] * 1.05f).coerceAtMost(1f), h[2].coerceAtLeast(.8f))
}

/** Panel grande con la foto de la consola y el texto abajo a la izquierda. */
@Composable private fun Panel(app: App, title: String, text: String, console: Console = app.console, over: String = "", small: Boolean = false, buttons: @Composable RowScope.() -> Unit) =
    BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp))) {
        val wide = maxWidth > 520.dp; val tight = maxHeight < 125.dp; val low = maxHeight < 76.dp
        Crossfade(console, Modifier.fillMaxSize(), tween(220)) { x ->
            val v = vivid(x.color)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(lerp(v, Color.White, .1f), v, lerp(v, Color.Black, .12f))))) {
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
            T(text, Modifier.padding(top = if (low) 0.dp else 2.dp, bottom = if (low) 2.dp else 5.dp).fillMaxWidth(part), if (low) 13.sp else if (small) 15.sp else 17.sp, FontWeight.Medium, Color.White, if (low) 1 else 3, shade = true)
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

/** Una lista a la izquierda (las marcas o las consolas de una marca) y, a la derecha, lo que hay dentro. */
@Composable private fun Browse(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(app.brand, app.inside) { if (!app.inside) { delay(150); app.shownBrands().filter { kotlin.math.abs(it - app.brand) == 1 }.forEach { warmBrand(app, it, ctx) } } }
    val side = maxWidth * if (maxWidth < 440.dp) .4f else if (maxWidth < 560.dp) .36f else .3f
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
        Side(app, Modifier.width(side).fillMaxHeight())
        Box(Modifier.weight(1f).fillMaxHeight()) { if (app.inside) Shelf(app) else BrandPhotos(app, BRANDS[app.brand]) }
    }
}

@Composable private fun Side(app: App, m: Modifier) = Column(m) {
    val l = LocalLook.current; val inside = app.inside
    // La marca solo importa dentro de ella; fuera, moverse no tiene que rehacer la lista.
    val brand by remember { derivedStateOf { if (app.inside) app.brand else -1 } }
    val ids = if (inside && brand >= 0) app.shownConsoles(brand) else app.shownBrands()
    val cur = remember(ids, inside) { derivedStateOf { ids.indexOf(if (inside) app.ci else app.brand) } }
    Row(Modifier.padding(start = 10.dp, end = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        T(if (inside && brand >= 0) BRANDS[brand].name else "Marcas", Modifier.weight(1f), 16.sp, FontWeight.Bold, italic = true)
        Which(cur, ids.size)
    }
    BoxWithConstraints(Modifier.weight(1f)) {
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
        // Las filas llenan justo la altura, y la letra encoge lo necesario para que quepa «Game Boy Advance».
        val n = (maxHeight / 32.dp).toInt().coerceIn(3, 10); val h = minOf(maxHeight / n, 42.dp); val icons = inside && maxWidth > 140.dp
        val font = ((maxWidth.value - if (icons) 50 else 24) / 8.7f / scale).coerceIn(11f, 17f).sp
        key(inside, brand) {
            fun top(i: Int) = (i - n / 2).coerceAtLeast(0)
            val st = rememberLazyListState(Snapshot.withoutReadObservation { top(cur.value) })
            LaunchedEffect(cur, n) { snapshotFlow { top(cur.value) }.collect { st.scrollToItem(it) } }
            val first by remember(ids, n) { derivedStateOf { if (st.canScrollForward) st.firstVisibleItemIndex else (ids.size - n).coerceAtLeast(0) } }
            LazyColumn(Modifier.fillMaxSize(), st) {
                items(ids.size, key = { ids[it] }) { i ->
                    val x = ids[i]; val id = if (inside) "c:$x" else "b:$x"
                    // Solo se rehacen la fila que se deja y la nueva.
                    val on by remember(i, cur) { derivedStateOf { cur.value == i } }; val focus by remember(id) { derivedStateOf { app.sel == id } }
                    val c = if (on && focus) l.bg else if (on || !inside || app.ready(CONSOLES[x])) l.fg else l.mut
                    // La primera y la última se apagan un poco si hay más detrás.
                    val more by remember(i, cur, n) { derivedStateOf { cur.value != i && (i == first && first > 0 || i == first + n - 1 && i < ids.lastIndex) } }
                    Row(Modifier.height(h).alpha(if (more) .5f else 1f).item(app, id, 9.dp, false, false).fillMaxSize().background(if (!on) Color.Transparent else if (focus) l.fg else l.mut.copy(alpha = .3f)).padding(horizontal = 8.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        if (!inside) Box(Modifier.size(10.dp).clip(RoundedCornerShape(5.dp)).background(Color(BRANDS[x].color)))
                        else if (icons) ConsolePhoto(CONSOLES[x].id, Modifier.size(24.dp), cut = 8)
                        T(if (inside) CONSOLES[x].name else BRANDS[x].name, Modifier.weight(1f), if (inside) font else 16.sp, if (on) FontWeight.Bold else FontWeight.Medium, c)
                        if (!inside) T("${app.shownConsoles(x).size}", size = 14.sp, c = c.copy(alpha = .7f))
                    }
                }
            }
        }
    }
}
@Composable private fun Which(cur: State<Int>, n: Int) = T("${cur.value + 1} de $n", size = 13.sp, c = LocalLook.current.mut)

/** El fondo de color de la parte derecha. */
@Composable private fun Pane(c: Color, content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(0f to lerp(c, Color.White, .1f), .45f to c, 1f to lerp(c, Color.Black, .5f))).padding(10.dp), content = content)

/** Con muchas consolas las fotos salen pequeñas: se leen a la mitad. */
internal fun brandCut(l: List<Int>) = if (l.size > 4) 2 else 1
/** Deja leídas las fotos de una marca, para que salgan de golpe. */
internal suspend fun warmBrand(app: App, b: Int, ctx: android.content.Context) = app.shownConsoles(b).let { l -> l.forEach { Photos.load(ctx, CONSOLES[it].id, brandCut(l)) } }

/** Las fotos de las consolas de una marca. */
@Composable private fun BrandPhotos(app: App, b: Brand) = Pane(Color(b.color)) { BoxWithConstraints(Modifier.fillMaxSize()) { val tiny = maxWidth < 190.dp; Column {
    val l = app.shownConsoles(BRANDS.indexOf(b)); val here = l.sumOf { app.hereOf(CONSOLES[it]).size }; val cloud = l.sumOf { app.cloudOf(CONSOLES[it]) }
    T(b.name, Modifier.padding(horizontal = 4.dp), 26.sp, FontWeight.Bold, Color.White, italic = true, shade = true)
    T("${l.size} ${if (l.size == 1) "consola" else "consolas"} • " + when (app.show) { 1 -> "$here ${if (here == 1) "instalado" else "instalados"}"; 2 -> "$cloud en la nube"; else -> count(here + cloud) }, Modifier.padding(horizontal = 4.dp), if (tiny) 12.sp else 14.sp, FontWeight.Medium, Color.White, shade = true)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
        // Las columnas con las que las fotos salen más grandes.
        val n = (1..l.size).filter { it == 1 || maxWidth / it >= 50.dp }.maxByOrNull { q -> val r = (l.size + q - 1) / q; minOf(maxWidth / q, (maxHeight / r - 20.dp) * 1.35f) } ?: 1
        val cell = maxWidth / n; val label = if (cell < 66.dp) 10.sp else if (cell < 80.dp) 12.sp else 13.sp
        Column(Modifier.fillMaxSize()) { l.chunked(n).forEach { row -> Row(Modifier.weight(1f)) {
            row.forEach { i -> Column(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { app.activate("c:$i") }, horizontalAlignment = Alignment.CenterHorizontally) {
                ConsolePhoto(CONSOLES[i].id, Modifier.weight(1f).fillMaxWidth(), cut = brandCut(l))
                // El único nombre que no cabe en tres columnas es el de Master System.
                T(CONSOLES[i].run { if (short.length < 5) short else folder }.let { if (cell < 96.dp) it.replace("Master ", "M. ") else it }, Modifier.wrapContentWidth(unbounded = true), label, FontWeight.Bold, Color.White, shade = true)
            } }
            repeat(n - row.size) { Box(Modifier.weight(1f)) }
        } } }
    }
} } }

/** Las carátulas que se enseñan de una consola, y cómo. */
internal class Wares(val games: List<Game>, val columns: Int, val height: Dp, val cut: Int)

/** Una consola: su foto, cuántos juegos tiene y las carátulas. */
@Composable private fun Shelf(app: App) {
    val c = app.console; val l = app.gamesOf(c); val ctx = androidx.compose.ui.platform.LocalContext.current
    // Las fotos de las consolas de al lado, para que ya estén al llegar.
    LaunchedEffect(app.ci) { delay(200); app.shownConsoles().let { s -> val i = s.indexOf(app.ci); listOf(i + 1, i - 1).mapNotNull(s::getOrNull).forEach { Photos.load(ctx, CONSOLES[it].id) } } }
    Pane(vivid(c.color)) { BoxWithConstraints { val high = maxHeight; val width = maxWidth
        Column(Modifier.fillMaxSize()) {
        ShelfTop(app, c, l, width, Modifier.fillMaxWidth().height((high * .27f).coerceIn(50.dp, 84.dp)))
        val here = app.hereOf(c).size; val cloud = app.cloudOf(c)
        if (l.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            T(app.emptiness(c), w = FontWeight.Medium, c = Color.White, lines = 4, align = TextAlign.Center, shade = true)
        } else BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 4.dp)) {
            // Filas enteras: las columnas salen de la forma de las carátulas de esta consola.
            val rows = (maxHeight / 92.dp).roundToInt().coerceIn(1, 8); val h = maxHeight / rows
            val n = (maxWidth / (h * c.ratio)).roundToInt().coerceIn(2, 8); app.shelfColumns = n
            // Montar las carátulas es lo que más cuesta: al pasar deprisa por las consolas solo se montan las de aquella en la que uno se para.
            var kept by remember { mutableStateOf<Wares?>(null) }; val quick = app.passing
            if (!quick || kept == null) kept = remember(l, n, h) { Wares(l, n, h, cutFor(maxOf(constraints.maxWidth / n, constraints.maxHeight / rows))) }
            Box(Modifier.alpha(if (quick) 0f else 1f)) { Covers(app, kept!!) }
        }
    } } }
}

/** El nombre de la consola y su foto o, al elegir un juego, el suyo. */
@Composable private fun ShelfTop(app: App, c: Console, l: List<Game>, width: Dp, m: Modifier) {
    val narrow = width < 260.dp; val photo = if (!narrow) 96.dp else if (width < 190.dp) 52.dp else 64.dp
    // El nombre de la consola encoge lo justo para caber en una línea.
    val name = ((width - photo).value / (c.name.length * .56f) / androidx.compose.ui.platform.LocalDensity.current.fontScale).coerceIn(12f, if (narrow) 18f else 24f).sp
    val here = app.hereOf(c).size; val cloud = app.cloudOf(c); val g = app.gameOf(app.sel)?.takeIf { it.console == c.id }
    Row(m, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            if (g == null) T(c.name, size = name, w = FontWeight.Bold, c = Color.White, italic = true, shade = true)
            else T(g.title, size = if (narrow) 16.sp else 19.sp, w = FontWeight.Bold, c = Color.White, lines = 2, italic = true, shade = true)
            T(if (g != null) "${number(l.place(g) + 1)} de ${number(l.size)} • ${state(app, g, true)}" else when {
                // Que se note que el filtro está puesto: si no, parece que faltan juegos.
                app.spanish -> "En español: " + if (app.show == 1 || cloud == 0) "${number(here)}" + (if (app.show == 1) " aquí" else "") else if (app.show == 2) "${number(cloud)} en la nube" else "${number(here)} aquí y ${number(cloud)} en la nube"
                here + cloud == 0 -> "Sin juegos todavía"
                app.show == 1 -> "Solo instalados: ${number(here)}"
                app.show == 2 -> "Solo la nube: ${number(cloud)}"
                cloud == 0 -> count(here)
                else -> "${number(here)} ${if (here == 1) "instalado" else "instalados"} y ${number(cloud)} en la nube"
            }, Modifier.padding(top = 1.dp), 13.sp, FontWeight.Medium, Color.White, if (g == null) 2 else 1, shade = true)
        }
        if (g == null || !narrow) ConsolePhoto(c.id, Modifier.fillMaxHeight().width(photo))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun Covers(app: App, w: Wares) {
    val l = w.games; val n = w.columns
    val row by remember(l, n) { derivedStateOf { l.place(app.gameOf(app.sel)).coerceAtLeast(0) / n } }
    // La fila siguiente y la anterior se dejan montadas en los ratos libres: al pulsar ya están.
    val top = (row - 1).coerceAtLeast(0) * n; val st = rememberLazyGridState(remember(w.height) { LazyLayoutCacheWindow(w.height, w.height) }, top)
    // La cuadrícula es la misma para todas las consolas, porque hacerla de nuevo cuesta más; al cambiar de lista se coloca antes de dibujar.
    DisposableEffect(l, n) { st.requestScrollToItem(top); onDispose {} }
    LaunchedEffect(top, n) { st.scrollToItem(top) }
    Ahead(app, remember(l, row, n) { ((row + 2) * n until (row + 4) * n).plus((row - 2) * n until (row - 1) * n).mapNotNull(l::getOrNull) }, w.cut)
    LazyVerticalGrid(GridCells.Fixed(n), Modifier.fillMaxSize(), st) {
        items(l, key = { it.uri }) { g -> Box(Modifier.height(w.height).item(app, "g:" + g.uri, 6.dp, false, mark = Color.White)) { Cover(app, g, Modifier.fillMaxSize(), 11.sp, art(app, g, w.cut), true) } }
    }
}

/** Cuánto se puede encoger una carátula al leerla para una casilla de [px] puntos: se guardan con 600 de lado, y leerlas enteras para verlas pequeñas tarda más y ocupa hasta dieciséis veces más memoria. */
internal fun cutFor(px: Int) = if (px <= 160) 4 else if (px <= 340) 2 else 1

/** Mientras no se cancele, las carátulas de estos juegos se descargan antes que las demás. */
private suspend fun asking(app: App, l: List<Game>): Nothing = try { l.forEach(app.covers::want); awaitCancellation() } finally { l.forEach(app.covers::leave) }

/** Prepara las carátulas de los juegos de al lado, para que al llegar a ellos ya estén. */
@Composable internal fun Ahead(app: App, l: List<Game>, cut: Int) = LaunchedEffect(l) { delay(400); app.covers.warm(l, cut); asking(app, l) }

/** La carátula de un juego. Si aún no la tiene, pide que se descargue antes que las demás. */
@Composable internal fun art(app: App, g: Game, cut: Int): Art? {
    val k = remember(g.console, g.name) { app.covers.key(g) }
    val v by remember(k) { derivedStateOf { app.covers.version(k) } }
    var a by remember(k, v) { mutableStateOf(v?.let { app.covers.cached(k, it, cut) }) }
    LaunchedEffect(k, v) { val n = v; if (n == null) { delay(120); asking(app, listOf(g)) } else if (a == null) a = app.covers.load(k, n, cut) }
    return a
}

/** Una nube si el juego solo está en Telegram, o cuánto lleva descargado. */
@Composable internal fun Waiting(app: App, g: Game, c: Color, size: Dp) {
    val i = if (g.remote) app.turn(g) else -1
    if (i == 0) T("${(app.cloud.progress * 100).toInt()} %", size = 12.sp, w = FontWeight.Bold, c = c) else Icon(if (i > 0) "clock" else "cloud", c, size)
}

/** El botón principal de un juego: jugar o, si está en Telegram, descargarlo. */
@Composable private fun Main(app: App, g: Game, icon: Boolean = true) {
    val on = app.turn(g) >= 0
    Pill(app, "play", if (!g.remote) "Jugar" else if (on) "Cancelar" else "Descargar", icon = if (!icon) null else if (!g.remote) "play" else if (on) null else "down")
}
/** [short]: en poco sitio, donde la carátula ya lleva la nube. */
private fun state(app: App, g: Game, short: Boolean = false): String {
    val r = app.cloudSize(g)?.let(::size) ?: ""; val i = app.turn(g); val n = app.versionCount(g)
    return when { i == 0 -> "${app.doing(g)}: ${(app.cloud.progress * 100).toInt()} % de $r"; i > 0 -> "En la cola, el ${i + 1}º • $r"; !g.remote -> ago(app.playedOf(g)); n > 1 -> if (short) "$n versiones" else "En tu Telegram • $n versiones"; short -> r; else -> "En tu Telegram • $r" }
}

/** Carátula de un juego; mientras no la tenga, una de color con el título. */
@Composable internal fun Cover(app: App, g: Game, m: Modifier, size: TextUnit = 14.sp, a: Art? = art(app, g, app.coverCut), tiny: Boolean = false, bare: Boolean = false) {
    val c = CONSOLES.first { it.id == g.console }
    Box(m.clip(RoundedCornerShape(10.dp)).background(Brush.linearGradient(listOf(Color(c.color), Color(c.dark))))) {
        if (a != null) Picture(a, Modifier.fillMaxSize()) else {
            Wall(CONSOLES.indexOf(c), Modifier.fillMaxSize())
            T(g.title, Modifier.align(Alignment.Center).padding(if (tiny) 3.dp else 8.dp), size, FontWeight.Black, Color.White, 4, TextAlign.Center)
        }
        if (bare) return@Box
        if (g.remote) Box(Modifier.align(Alignment.TopEnd).padding(if (tiny) 3.dp else 6.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xB0000000)).padding(if (tiny) 4.dp else 5.dp, if (tiny) 2.dp else 3.dp)) { Waiting(app, g, Color.White, if (tiny) 12.dp else 16.dp) }
        if (app.liked(g)) T("♥", Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(RoundedCornerShape(9.dp)).background(if (a != null) Color(0xB3000000) else Color.Transparent).padding(6.dp, 1.dp), 16.sp, c = Color(0xFFFF6B84))
    }
}

/** La carátula grande ocupa como mucho dos tercios de la altura. */
@Composable internal fun bigCut() = androidx.compose.ui.platform.LocalResources.current.displayMetrics.run { cutFor(minOf(widthPixels, heightPixels) * 2 / 3) }

/** La carátula en grande, con la forma de la imagen. */
@Composable private fun BigCover(app: App, g: Game, m: Modifier, size: TextUnit) {
    val a = art(app, g, bigCut()); Fit(a?.ratio?.coerceIn(.5f, 1.9f) ?: CONSOLES.first { it.id == g.console }.ratio, m) { Cover(app, g, it, size, a) }
}

/** Para cambiar la carátula: las que más se parecen, en dos filas. */
@Composable private fun CoverPicker(app: App) = BoxWithConstraints { val wide = maxWidth > 560.dp; Column(Modifier.fillMaxSize(), Arrangement.spacedBy(2.dp)) {
    val l = LocalLook.current; val list = app.shownChoices()
    Row { Chip(app, "x:find", "search", "Buscar por nombre"); if (app.hasCover()) Chip(app, "x:none", "trash", if (wide) "Quitar carátula" else "Quitar") }
    if (list.isEmpty()) T(if (app.looking) "Buscando carátulas…" else if (!app.device.online) "Sin internet no se pueden ver otras carátulas." else "No hemos encontrado ninguna parecida. Prueba a buscarla por nombre.", Modifier.padding(10.dp), 16.sp, lines = 3)
    else list.chunked(app.columns).let { rows -> repeat(2) { y -> Row(Modifier.weight(1f)) {
        val row = rows.getOrElse(y) { emptyList() }
        row.forEachIndexed { x, c ->
            var a by remember(c) { mutableStateOf(app.covers.cached(c)) }
            LaunchedEffect(c) { if (a == null) a = app.covers.preview(c) }
            Column(Modifier.weight(1f).fillMaxHeight().item(app, "x:${y * app.columns + x}")) {
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(l.card)) { a?.let { Picture(it, Modifier.fillMaxSize()) } }
                T(bare(c.name).replace(" _ ", " & "), Modifier.padding(4.dp, 3.dp, 4.dp, 0.dp), 13.sp, FontWeight.Medium)
                T(if (c.box) edition(c.name) else "Pantalla de título", Modifier.padding(horizontal = 4.dp), 12.sp, c = l.mut)
            }
        }
        repeat(app.columns - row.size) { Spacer(Modifier.weight(1f)) }
    } } }
} }

/** Inicio: cabe entero en la pantalla, sin desplazarse. */
@Composable private fun Home(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    if (!app.loaded) return@BoxWithConstraints
    val l = app.recentGames(); val look = LocalLook.current
    val wide = maxWidth > 560.dp; val tall = maxHeight > 290.dp; val roomy = maxWidth > 760.dp
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp)) {
        if (l.isEmpty()) Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(look.card).padding(18.dp), Arrangement.Center) {
            T("Aún no has jugado a nada", size = 26.sp, w = FontWeight.Bold, lines = 2, italic = true)
            T("Aquí aparecerán tus últimos juegos, para seguir con un solo botón.", Modifier.padding(top = 6.dp, bottom = 10.dp), 16.sp, lines = 3)
            Pill(app, "consoles", "Ver consolas")
        } else {
            Box(Modifier.weight(1f)) { Chosen(app, l) }
            if (tall) T("Últimos juegos jugados", Modifier.padding(start = 6.dp), 14.sp, FontWeight.Bold)
            Row {
                l.forEach { x -> Box(Modifier.weight(1f).item(app, "g:" + x.uri)) { Cover(app, x, Modifier.fillMaxWidth().height(if (tall) 78.dp else 62.dp), 12.sp) } }
                repeat(app.homeSlots - l.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Chip(app, "w:random", "dice", "Al azar"); Chip(app, "w:favs", "heart", "Favoritos  ${app.favourites().size}")
            if (app.cloud.queue.isNotEmpty()) Chip(app, "w:down", if (app.cloud.paused) "pause" else "down", "${(app.cloud.progress * 100).toInt()} %" + if (app.cloud.queue.size > 1) " de ${app.cloud.queue.size}" else "")
            app.release?.let { Chip(app, "w:update", "down", "Actualizar a ${it.name}", true) }
            if (wide) Activity(app, Modifier.weight(1f))
        }
        Storage(app, wide, roomy)
    }
}

/** El juego marcado, en grande. */
@Composable private fun Chosen(app: App, l: List<Game>) {
    val g = app.gameOf(app.sel) ?: l.first(); val c = CONSOLES.first { it.id == g.console }
    Panel(app, g.title, "${if (c.name.length > 11) c.folder else c.name} • ${ago(app.played[g.uri])}", c, if (g == l.first()) "Último juego" else "", true) {}
}

/** El espacio: lo que queda y lo que ocupan los juegos y las carátulas. */
@Composable private fun Storage(app: App, wide: Boolean, roomy: Boolean) {
    LaunchedEffect(Unit) { while (true) { app.measure(); delay(15000) } }
    val s = app.space; val l = LocalLook.current; val games = app.gameBytes; val covers = app.covers.bytes
    val green = Color(0xFF4CC26B); val blue = Color(0xFF4D9BF5); val pink = Color(0xFFF0719B)
    Row(Modifier.fillMaxWidth().height(20.dp).padding(horizontal = 7.dp), Arrangement.spacedBy(if (wide) 16.dp else 10.dp), Alignment.CenterVertically) {
        if (s == null) return@Row
        val size = if (wide) 13.sp else 12.sp
        @Composable fun part(c: Color, name: String, n: Long) = Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(RoundedCornerShape(3.dp)).background(c))
            T(name, Modifier.padding(start = 6.dp, end = 4.dp), size, c = l.mut); T(if (n < 0) "…" else size(n), size = size, w = FontWeight.Bold)
        }
        part(green, if (s.card && wide) "Quedan en la tarjeta" else "Quedan", s.free)
        if (s.card && wide) part(green.copy(alpha = .5f), "en la consola", s.inner)
        part(blue, "Juegos", games)
        part(pink, "Carátulas", covers)
        // La barra es de la memoria donde están los juegos; con tarjeta, las carátulas están en la otra.
        if (wide && (roomy || !s.card) && s.total > 0) Row(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(l.mut.copy(alpha = .5f))) {
            val all = s.total.toFloat(); val g = (games.coerceAtLeast(0) / all).coerceIn(0f, 1f); val c = if (s.card) 0f else (covers.coerceAtLeast(0) / all).coerceIn(0f, 1f); val f = (s.free / all).coerceIn(0f, 1f)
            val other = (1 - g - c - f).coerceAtLeast(0f)
            if (g > 0) Box(Modifier.weight(g).fillMaxHeight().background(blue))
            if (c > 0) Box(Modifier.weight(c).fillMaxHeight().background(pink))
            if (other > 0) Box(Modifier.weight(other).fillMaxHeight())
            if (f > 0) Box(Modifier.weight(f).fillMaxHeight().background(green))
        }
    }
}

@Composable private fun Chip(app: App, id: String, icon: String, t: String, bright: Boolean = false) {
    val l = LocalLook.current; val c = if (bright) Color.White else l.fg
    Row(Modifier.item(app, id, 12.dp).then(if (bright) Modifier.background(Color(0xFF23855A)) else Modifier.plate(l)).padding(12.dp, 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(icon, c); T(t, w = FontWeight.Bold, c = c)
    }
}

/** Hay una versión nueva de Inmedroid: qué trae y el botón para ponerla. */
@Composable private fun Update(app: App) {
    val r = app.release; val p = app.updating
    if (r == null) return Message("Inmedroid ${app.version}", "Ya tienes la última versión.") { Pill(app, "back", "Volver") }
    Message("Inmedroid ${r.name}", when {
        p == null -> app.updateNote.ifEmpty { r.notes.joinToString("\n") { "• $it" }.ifEmpty { "Hay una versión nueva." } + "\n\nSe pone encima de la que tienes: no se borran tus juegos, carátulas ni partidas. Al terminar se cierra; si no vuelve sola, ábrela otra vez." }
        p < 1f -> "Descargando… ${(p * 100).toInt()} %"
        else -> "Instalando. Inmedroid se cerrará un momento."
    }) {
        if (p != null) Bar(p, Modifier.padding(5.dp, 14.dp).width(260.dp)) else { Pill(app, "doupdate", "Actualizar"); Pill(app, "back", "Ahora no", true) }
    }
}

/** Partidas de las últimas dos semanas: un cuadro por día, más vivo cuanto más se jugó. */
@Composable private fun Activity(app: App, m: Modifier) {
    val l = LocalLook.current; val today = java.time.LocalDate.now().toEpochDay()
    Row(m.padding(end = 6.dp), Arrangement.spacedBy(3.dp, Alignment.End), Alignment.CenterVertically) {
        val n = (0..6).sumOf { app.days[today - it] ?: 0 }
        BoxWithConstraints(Modifier.weight(1f)) { if (maxWidth > 130.dp) T(if (n == 1) "1 partida en 7 días" else "$n partidas en 7 días", Modifier.fillMaxWidth().padding(end = 6.dp), 13.sp, c = l.mut, align = TextAlign.End) }
        for (d in 13 downTo 0) {
            val x = app.days[today - d] ?: 0
            Box(Modifier.size(9.dp, 20.dp).clip(RoundedCornerShape(3.dp)).background(if (x == 0) l.mut.copy(alpha = .25f) else Color(0xFF4CC26B).copy(alpha = (.4f + x * .15f).coerceAtMost(1f))))
        }
    }
}

@Composable private fun AppIcon(app: App, a: AppItem, m: Modifier) =
    Column(m.item(app, a.id).fillMaxWidth().padding(4.dp, 6.dp).alphaIf(a.id in app.hidden), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
        Image(a.icon, null, Modifier.size(50.dp)); T(a.name, size = 13.sp, w = FontWeight.Medium, align = TextAlign.Center)
    }

private fun Modifier.alphaIf(on: Boolean) = if (on) alpha(.4f) else this

@Composable private fun Apps(app: App) = Column {
    val l = app.shownApps(); val look = LocalLook.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        T(if (l.size == 1) "1 app" else "${l.size} apps", Modifier.weight(1f).padding(start = 8.dp), 16.sp, FontWeight.Bold)
        listOf("apps" to "appsort", "hidden" to "apphid").forEach { (o, id) ->
            val on = app.option(o) == 1
            val t = if (o == "apps") (if (on) "RECIENTES" else "A – Z") else if (on) "TODAS" else "SIN OCULTAS"
            Row(Modifier.item(app, id, 14.dp).background(if (on) look.accent else look.card).padding(12.dp, 5.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
                val c = if (on) Color.White else look.fg
                Icon(if (o == "apps") "list" else "eye", c, 16.dp); T(t, size = 13.sp, w = FontWeight.Bold, c = c)
            }
        }
    }
    val st = rememberLazyGridState(); val i = l.indexOfFirst { it.id == app.sel }
    val top = if (i < 0) -1 else (i - app.appColumns).coerceAtLeast(0) / app.appColumns * app.appColumns
    LaunchedEffect(top) { if (top >= 0) st.scrollToItem(top) }
    LazyVerticalGrid(GridCells.Fixed(app.appColumns), Modifier.fillMaxSize(), st, PaddingValues(bottom = 6.dp)) {
        items(l, key = { it.id }) { AppIcon(app, it, Modifier) }
    }
}

@Composable private fun AppMenu(app: App) {
    val a = app.app ?: return
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(.5f), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) { Image(a.icon, null, Modifier.size(96.dp)); T(a.name, size = 22.sp, w = FontWeight.Bold, lines = 2, align = TextAlign.Center) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Line(app, "aopen", "Abrir", "", "", "play")
            Line(app, "ahide", if (a.id in app.hidden) "Volver a mostrar" else "Ocultar", "", "", "eye")
            Line(app, "ainfo", "Información de la app", "", "", "info")
            if (!a.system) Line(app, "adel", "Desinstalar", "", "", "trash")
        }
    }
}

/** Favoritos, con un filtro por consola cuando hay de varias. */
@Composable private fun Favourites(app: App) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    val cs = app.favTabs; val l = LocalLook.current
    if (cs.size > 1) Row(Modifier.horizontalScroll(rememberScrollState())) {
        cs.map { k -> k to if (k == "all") "FAVORITOS" else if (k.startsWith("#")) k.drop(1).uppercase() else CONSOLES.first { it.id == k }.short }.forEach { (id, t) ->
            val on = id == app.favTab
            Box(Modifier.item(app, "f:$id", 16.dp).background(if (on) l.fg else l.card).padding(14.dp, 5.dp)) { T(t, size = 14.sp, w = FontWeight.Bold, c = if (on) l.bg else l.fg, italic = true) }
        }
    }
    Grid(app, app.favShown())
}

@Composable private fun Grid(app: App, l: List<Game>) {
    // La fila del que está marcado; -1 si no lo está ninguno.
    val st = rememberLazyGridState(); val at by remember(l, app.columns) { derivedStateOf { l.place(app.gameOf(app.sel)).let { if (it < 0) -1 else it / app.columns } } }
    val top = if (at < 0) -1 else (at - 1).coerceAtLeast(0) * app.columns
    LaunchedEffect(top) { if (top >= 0) st.scrollToItem(top) }
    // Las dos filas siguientes a las que se ven y la anterior.
    val row = at.coerceAtLeast(0)
    Ahead(app, remember(l, row, app.columns) { ((row + 2) * app.columns until (row + 4) * app.columns).plus((row - 2) * app.columns until (row - 1) * app.columns).mapNotNull(l::getOrNull) }, app.coverCut)
    LazyVerticalGrid(GridCells.Fixed(app.columns), Modifier.fillMaxSize(), st, PaddingValues(bottom = 6.dp)) {
        items(l, key = { it.uri }) { g ->
            val c = CONSOLES.first { it.id == g.console }
            Column(Modifier.item(app, "g:" + g.uri)) {
                Cover(app, g, Modifier.fillMaxWidth().aspectRatio(1.12f))
                T(g.title, Modifier.padding(4.dp, 5.dp), 14.sp, FontWeight.Medium)
                T(c.name, Modifier.padding(horizontal = 4.dp), 13.sp, c = LocalLook.current.mut)
            }
        }
    }
}

@Composable private fun GameList(app: App) {
    val l = app.libGames(); val look = LocalLook.current
    val i = remember(l) { derivedStateOf { l.place(app.game) } }; val inList by remember { derivedStateOf { app.gameOf(app.sel) != null } }
    fun top() = (i.value - 3).coerceAtLeast(0)
    val st = rememberLazyListState(Snapshot.withoutReadObservation { top() })
    LaunchedEffect(l) { snapshotFlow { top() }.collect { st.scrollToItem(it) } }
    val slim = app.emuColumns < 3
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
        LazyColumn(Modifier.weight(1f).fillMaxHeight(), st) {
            items(l, key = { it.uri }) { g ->
                val on by remember(g.uri) { derivedStateOf { app.game?.uri == g.uri } }
                Row(Modifier.item(app, "g:" + g.uri, 7.dp, false, false).fillMaxWidth().background(if (on) look.accent.copy(alpha = if (inList) 1f else .45f) else Color.Transparent).padding(if (slim) 9.dp else 12.dp, 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    T(g.title, Modifier.weight(1f), if (slim) 15.sp else 17.sp, if (on) FontWeight.Bold else FontWeight.Normal, c = if (on) Color.White else look.mut)
                    if (app.liked(g)) T("♥", c = Color(0xFFFF6B84))
                    if (g.remote) Box(Modifier.padding(start = 6.dp)) { Waiting(app, g, if (on) Color.White else look.mut, 18.dp) }
                }
            }
        }
        Beside(app, l, i, Modifier.weight(1f))
    }
}

/** Al lado de la lista, el juego marcado. */
@Composable private fun Beside(app: App, l: List<Game>, at: State<Int>, m: Modifier) {
    val i = at.value; val look = LocalLook.current; val g = l.getOrNull(i) ?: return
    Ahead(app, remember(l, i) { listOf(i + 1, i + 2, i - 1, i + 3, i + 4).mapNotNull(l::getOrNull) }, bigCut())
    BoxWithConstraints(m.fillMaxHeight()) { val slim = maxWidth < 260.dp; val fav = app.liked(g); Column(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(listOf(look.dark, look.card))).padding(14.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
        BigCover(app, g, Modifier.weight(1f), 22.sp)
        // En la lista los nombres largos se cortan: aquí tiene que caber entero.
        T(g.title, Modifier.padding(top = 4.dp), if (slim || g.title.length > 28) 16.sp else 19.sp, FontWeight.Bold, lines = 3, italic = true, align = TextAlign.Center)
        T(state(app, g, slim), size = 14.sp, c = look.mut)
        Row { Main(app, g, !slim); Pill(app, "fav", if (slim) "" else if (fav) "Quitar" else "Favorito", true, if (slim && fav) Color(0xFFC23B5A) else null, "heart") }
    } }
}

/** El rectángulo más grande con esa proporción que cabe en el hueco. */
@Composable private fun Fit(ratio: Float, m: Modifier, content: @Composable (Modifier) -> Unit) =
    BoxWithConstraints(m.fillMaxWidth(), Alignment.Center) { val w = minOf(maxWidth, maxHeight * ratio); content(Modifier.size(w, w / ratio)) }

@Composable private fun GameDetail(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val slim = app.emuColumns < 3; val tight = maxWidth < 680.dp; val narrow = maxWidth < 380.dp
    val g = app.game ?: return@BoxWithConstraints; val c = app.console; val fav = app.liked(g)
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(LocalLook.current.accent.copy(alpha = .45f), Color.Transparent)))) { ConsolePhoto(c.id, Modifier.fillMaxSize().alpha(.13f), Alignment.CenterEnd) }
    // En pantallas estrechas los botones van abajo, a todo el ancho.
    val drop = app.cloud.canDrop(g.uri)
    val buttons = @Composable { Row {
        // Con el botón de versiones, en pantallas estrechas los de favoritos y carátula se quedan en el dibujo.
        val more = app.choosy(g); val bare = more && slim
        Main(app, g, !slim); if (more) Pill(app, "versions", if (narrow) "" else "Versiones", true, icon = if (tight && !narrow) null else "cards"); if (bare) Pill(app, "fav", "", true, if (fav) Color(0xFFC23B5A) else null, "heart") else Pill(app, "fav", if (fav) "Quitar" else "Favorito", true, icon = if (tight) null else "heart"); if (slim || !more) Pill(app, "cover", if (bare) "" else "Carátula", true, icon = if (tight && !bare) null else "image")
        if (slim) Pill(app, "lists", "", true, icon = "list")
        if (drop && slim) Pill(app, "drop", "", true, icon = "trash")
    } }
    Column(Modifier.fillMaxSize().padding(14.dp), Arrangement.spacedBy(6.dp)) { Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(if (slim) 14.dp else 28.dp), Alignment.CenterVertically) {
        BigCover(app, g, Modifier.weight(.7f).fillMaxHeight(), 24.sp)
        Column(Modifier.weight(1f)) {
            // En pantallas pequeñas, cuanto más largo el nombre, más pequeño: debajo tiene que caber lo demás.
            T(g.title, size = if (!slim) 32.sp else if (g.title.length > 36) 18.sp else if (g.title.length > 18) 21.sp else 24.sp, w = FontWeight.Bold, lines = 3, italic = true)
            T(c.name, Modifier.padding(top = if (slim) 5.dp else 8.dp).clip(RoundedCornerShape(12.dp)).background(LocalLook.current.accent).padding(10.dp, 3.dp), 14.sp, FontWeight.Bold, Color.White)
            T(state(app, g), Modifier.padding(top = if (slim) 5.dp else 8.dp, bottom = if (slim) 4.dp else 10.dp), if (slim) 14.sp else 15.sp, lines = 2)
            if (app.turn(g) == 0) Bar(app.cloud.progress, Modifier.padding(bottom = 10.dp).fillMaxWidth(.9f))
            if (!slim) { buttons(); Row { val more = app.choosy(g); if (more) Pill(app, "cover", "Carátula", true, icon = "image"); Pill(app, "lists", "Listas", true, icon = "list"); if (drop) Pill(app, "drop", if (more) "" else "Quitar de la consola", true, icon = "trash") } }
        }
    }; if (slim) buttons() }
}

@Composable internal fun Line(app: App, id: String, a: String, b: String, end: String, icon: String) = BoxWithConstraints {
    val l = LocalLook.current; val slim = maxWidth < 330.dp
    // Si no cabe a la derecha, el valor ocupa el sitio de la explicación.
    val under = if (slim && end.isNotEmpty()) end else b
    Row(Modifier.item(app, id).fillMaxWidth().plate(l).padding(14.dp, if (slim) 4.dp else if (under.isEmpty()) 12.dp else 8.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        if (!slim) Icon(icon, l.fg, 21.dp)
        Column(Modifier.weight(1f)) { T(a, w = FontWeight.Bold); if (under.isNotEmpty()) T(under, size = 13.sp, c = l.mut) }
        if (end.isNotEmpty() && !slim) T(end, w = FontWeight.Bold)
    }
}

@Composable private fun Emulator(app: App) {
    val c = app.console; val on = c.id in app.installed; val w = app.work?.takeIf { it.console == c.id }
    Message(c.emulator, "Es el que recomendamos para ${c.name}. ${c.why}\n\n" + when {
        w != null -> w.text
        app.failed.isNotEmpty() -> app.failed.trimEnd('.') + "."
        on -> "Instalado" + app.versionOf(c)?.let { ", versión $it" }.orEmpty() + if (c.id in app.lacking) ", pero falta la BIOS de tu consola: sin ella no se abre ningún juego." else if (c.id in app.updates) ". Hay una más nueva." else "."
        else -> "Va dentro de Inmedroid y se descarga del servidor oficial de Libretro. No aparecerá entre las apps de Android."
    }, app.spareOf(c)?.takeIf { on && w == null }?.let { { Pill(app, "oldcore", "Poner la del $it", true); if (c.id !in BIOS) Pill(app, "back", "Volver", true) } }) {
        if (w != null) Bar(w.progress, Modifier.padding(5.dp, 8.dp).width(260.dp))
        else { if (on) Pill(app, "options", "Ajustes"); if (on && c.id in BIOS) Pill(app, "bios", "Instalar BIOS"); Pill(app, "install", if (!on) "Instalar" else if (c.id in app.updates) "Actualizar" else "Buscar novedades", on); if ("back" in app.rows()[0]) Pill(app, "back", "Volver", true) }
    }
}

@Composable private fun Emulators(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val fits = maxWidth > 560.dp && maxHeight > 270.dp
    Column(if (fits) Modifier.fillMaxSize() else Modifier.verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val left = app.missingCores().size
            Chip(app, "allcores", "down", if (left > 0) "Instalar todos ($left)" else "Todos instalados")
            Chip(app, "updall", "refresh", if (app.updates.isEmpty()) "Buscar novedades" else "Actualizar todo (${app.updates.size})")
            app.work?.let { T(it.text, Modifier.padding(horizontal = 10.dp).weight(1f, false), 13.sp, c = l.mut); if (fits) Bar(it.progress, Modifier.padding(end = 8.dp).width(90.dp)) }
        }
        CONSOLES.indices.chunked(app.emuColumns).forEach { row -> Row(if (fits) Modifier.weight(1f) else Modifier) {
            row.forEach { i ->
                val c = CONSOLES[i]; val on = c.id in app.installed
                Row(Modifier.weight(1f).item(app, "e:$i").then(if (fits) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).plate(l).padding(12.dp, if (fits) 0.dp else 7.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                    ConsolePhoto(c.id, Modifier.size(34.dp), cut = 8)
                    Column(Modifier.weight(1f)) { T(c.emulator, size = 14.sp, w = FontWeight.Bold); T(if (!available(CORES.getValue(c.id))) "No es compatible" else if (c.id in app.lacking) "Falta la BIOS" else c.name + if (c.id in app.updates) " • hay novedades" else "", size = 12.sp, c = l.mut) }
                    Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(if (on) Color(0xFF4CC26B) else l.mut.copy(alpha = .35f)))
                }
            }
            repeat(app.emuColumns - row.size) { Spacer(Modifier.weight(1f)) }
        } }
    }
}

internal val SETTING_ICONS = mapOf("theme" to "brush", "look" to "contrast", "covers" to "image", "games" to "list", "empty" to "eye", "lang" to "talk", "accent" to "sun", "sound" to "volume", "apps" to "games", "hidden" to "eye", "cloud" to "cloud")

/** Secciones a la izquierda y sus ajustes a la derecha, para no tener que bajar por una lista larga. */
@Composable private fun Settings(app: App) = BoxWithConstraints { val slim = maxWidth < 560.dp; Row(Modifier.fillMaxSize(), Arrangement.spacedBy(if (slim) 4.dp else 12.dp)) {
    val home = app.device.isHome; val l = LocalLook.current
    // Las secciones se reparten la altura: tienen que verse todas.
    val h = minOf(this@BoxWithConstraints.maxHeight / SECTIONS.size, 42.dp)
    Column(Modifier.weight(if (slim) .58f else .36f)) {
        SECTIONS.forEachIndexed { n, (title, _) ->
            val on = n == app.section; val focus = app.sel == "n:$n"
            Box(Modifier.height(h).item(app, "n:$n", 9.dp, false, false).fillMaxSize().background(if (focus) l.fg else if (on) l.accent else Color.Transparent).padding(horizontal = if (slim) 8.dp else 12.dp), Alignment.CenterStart) { T(title, size = if (slim) 15.sp else 16.sp, w = if (on) FontWeight.Bold else FontWeight.Normal, c = if (focus) l.bg else if (on) Color.White else l.mut) }
        }
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        SECTIONS[app.section].second.forEach { id -> when (id) {
            "sethome" -> Line(app, id, "Pantalla principal", if (home) "Sale al encender y con el botón Home" else "Usa Inmedroid al encender y con Home", if (home) "Inmedroid" else "Activar", "home")
            "quick" -> Line(app, id, "Ajustes rápidos", "Wifi, Bluetooth, volumen y brillo", "Abrir", "tune")
            "sys" -> Line(app, id, "Ajustes de Android", "Cuentas, almacenamiento…", "Abrir", "phone")
            "folder" -> Line(app, id, "Carpeta de juegos", app.folder?.let { android.net.Uri.decode(it).substringAfterLast(':').ifEmpty { "Toda la memoria" } } ?: "Sin elegir", "Cambiar", "folder")
            "rescan" -> Line(app, id, "Buscar juegos nuevos", "También lo hacemos al abrir la app", count(app.titles.size), "refresh")
            "covers" -> Line(app, id, "Buscar las que faltan", app.covers.trouble.ifEmpty { if (app.covers.left > 0) "Descargando, quedan ${app.covers.left}" else "Juegos que ya tienen carátula" }, if (app.covers.trouble.isEmpty()) "${app.covers.got} de ${app.games.size}" else "", "refresh")
            "cloud" -> Line(app, id, "Telegram", app.cloud.group?.name ?: "Trae los juegos que guardas en un grupo", if (app.cloud.group == null) "Conectar" else "Ver", "cloud")
            "loads" -> Line(app, id, "Descargas", if (app.loads.isEmpty()) "Lo que se está trayendo y lo que espera" else app.cloud.phase.ifEmpty { "No se han podido descargar" }, if (app.loads.isEmpty()) "Ninguna" else count(app.loads.size), "down")
            "emus" -> Line(app, id, "Emuladores", "El recomendado para cada consola", "Ver", "pad")
            "update" -> Line(app, id, "Versión de Inmedroid", app.release?.let { "Hay una nueva: la ${it.name}" } ?: "Pulsa para buscar una más nueva", if (app.release != null) "Actualizar" else app.version, "down")
            "copy" -> Line(app, id, "Copia de seguridad", "Partidas, ajustes y favoritos en un archivo", "Abrir", "box")
            "check" -> Line(app, id, "Comprobar mi consola", "Repasa todo y dice cómo arreglar lo que falle", app.checkup.list.let { l -> if (l == null) "Comprobar" else l.count { it.level > 0 }.let { if (it == 0) "Todo bien" else if (it == 1) "1 aviso" else "$it avisos" } }, "check")
            "room" -> Line(app, id, "Espacio ocupado", "Qué ocupa cada cosa y qué se puede quitar", app.space?.let { "Quedan " + size(it.free) } ?: "Ver", "disk")
            "credits" -> Line(app, id, "Créditos", "Autores y licencias de las imágenes", "Ver", "info")
            else -> SETTINGS.first { "s:" + it.id == id }.let { Line(app, id, it.title, it.hint, it.options[app.option(it.id)], SETTING_ICONS.getValue(it.id)) }
        } }
    }
} }

@Composable private fun Search(app: App) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val l = LocalLook.current; val r = app.results()
    T(app.query.ifEmpty { if (app.label != null) "Escribe el nombre de la lista" else if (app.naming) "Escribe el nombre del juego, mejor en inglés" else "Escribe el nombre de un juego" }, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(l.card).padding(14.dp, 9.dp), w = FontWeight.Bold)
    Row(Modifier.weight(1f), Arrangement.spacedBy(12.dp)) {
        BoxWithConstraints(Modifier.weight(if (app.keyColumns < 8) 1.25f else 1f)) {
            // Las filas se reparten la altura: tiene que verse el teclado entero. Con letra muy grande no cabe, y entonces se desplaza.
            val keys = app.keyboard; val each = minOf(maxHeight / (keys.size + 1), 42.dp); val fits = each > 20.dp * androidx.compose.ui.platform.LocalDensity.current.fontScale + 6.dp
            val line = if (fits) Modifier.height(each) else Modifier; val cap = if (fits) Modifier.fillMaxHeight() else Modifier
            Column(if (fits) Modifier else Modifier.verticalScroll(rememberScrollState())) {
                keys.forEach { row -> Row(line) { row.forEach { k -> KeyCap(app, "k:$k", k, cap.weight(1f), fits) }; repeat(app.keyColumns - row.size) { Spacer(Modifier.weight(1f)) } } }
                Row(line) { KeyCap(app, "k: ", "Espacio", cap.weight(1f), fits); KeyCap(app, "k:del", "Borrar", cap.weight(1f), fits) }
            }
        }
        if (app.label != null) Box(Modifier.weight(1f)) { Pill(app, "ls:save", "Guardar", icon = "check") }
        else if (app.naming || r.isEmpty()) Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (app.naming) app.found.forEachIndexed { i, c -> Column(Modifier.item(app, "x:$i", 9.dp).fillMaxWidth().padding(10.dp, 4.dp)) {
                T(bare(c.name).replace(" _ ", " & "), w = FontWeight.Medium); T(edition(c.name), size = 12.sp, c = l.mut)
            } }
            else T(if (app.query.isBlank()) "Busca en todas tus consolas a la vez." else if (app.sought != app.query) "" else app.missing(), Modifier.padding(8.dp), lines = 5, c = l.mut)
        } else {
            val at by remember(r) { derivedStateOf { app.gameOf(app.sel)?.let(r::indexOf) ?: -1 } }; val st = rememberLazyListState()
            LaunchedEffect(r, at) { st.scrollToItem((at - 1).coerceAtLeast(0)) }
            // El nombre, entero: muchos solo cambian en la última palabra. La consola va debajo para dejarle todo el ancho.
            LazyColumn(Modifier.weight(1f).fillMaxHeight(), st) { items(r, key = { it.uri }) { g -> Column(Modifier.item(app, "g:" + g.uri, 9.dp, false).fillMaxWidth().padding(10.dp, 5.dp), Arrangement.spacedBy(3.dp)) {
                T(g.title, w = FontWeight.Medium, lines = 2); Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { CONSOLES.first { it.id == g.console }.let { T(it.short, Modifier.clip(RoundedCornerShape(10.dp)).background(Color(it.color)).padding(8.dp, 2.dp), 12.sp, FontWeight.Bold, Color.White) }; if (g.remote) Icon("cloud", l.mut, 16.dp) }
            } } }
        }
    }
}

@Composable internal fun KeyCap(app: App, id: String, t: String, m: Modifier, fits: Boolean = false) =
    Box(m.item(app, id, 8.dp).plate(LocalLook.current, 8.dp).padding(vertical = if (fits) 0.dp else 7.dp), Alignment.Center) { T(t, w = FontWeight.Bold) }
