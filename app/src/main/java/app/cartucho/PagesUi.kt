package app.cartucho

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// El resto de pantallas del tema «Clásico»: Inicio, el panel rápido, las apps, los emuladores, los ajustes y la búsqueda.

/** Panel rápido: se abre con Start o tocando el wifi y la batería. */
@Composable internal fun Quick(app: App, m: Modifier) {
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
        T(name, Modifier.width(if (LocalGrowth.current > 0) 80.dp else 66.dp), w = FontWeight.Bold)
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

/** Los créditos, más juntos en las pantallas bajas para que se lean enteros sin desplazar. Si ni así caben, se pasa de un párrafo a otro. */
@Composable internal fun Credits(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val low = maxHeight < 340.dp; val narrow = maxWidth < 400.dp
    val st = rememberScrollState(); var over by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { snapshotFlow { st.maxValue }.collect { if (it in 1 until Int.MAX_VALUE) { if (over && !app.longCredits) { app.longCredits = true; app.select("cr:0") }; over = true } } }
    DisposableEffect(Unit) { onDispose { app.longCredits = false } }
    Column(Modifier.fillMaxHeight().widthIn(max = 640.dp).verticalScroll(st), Arrangement.Center) {
        CREDITS.split("\n\n").forEachIndexed { i, it -> T(it, (if (app.longCredits) Modifier.item(app, "cr:$i") else Modifier).padding(horizontal = 6.dp).padding(bottom = if (low || over) 3.dp else 9.dp), if (narrow && low) (if (over) 10.sp else 10.5.sp) else if (over) 11.sp else if (low) 12.sp else 14.sp, lines = 9) }
        Row { Pill(app, "back", "Volver") }
    }
}

/** Inicio: cabe entero en la pantalla, sin desplazarse. */
@Composable internal fun Home(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    if (!app.loaded) return@BoxWithConstraints
    val l = app.recentGames(); val look = LocalLook.current
    val wide = maxWidth > 560.dp; val tall = maxHeight > 290.dp; val roomy = maxWidth > 760.dp
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(6.dp)) {
        if (l.isEmpty()) Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(look.card).padding(18.dp, if (tall) 18.dp else 12.dp), Arrangement.Center) {
            T("Aún no has jugado a nada", size = 26.sp, w = FontWeight.Bold, lines = if (tall) 2 else 1, italic = true)
            // El botón se mide primero: si falta sitio, lo que se acorta es la explicación. Con la letra grande de Android no cabe ni una línea.
            if (!tall && androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.1f) Spacer(Modifier.height(10.dp)) else T(if (tall) "Aquí aparecerán tus últimos juegos, para seguir con un solo botón." else "Aquí aparecerán tus últimos juegos.", Modifier.weight(1f, false).padding(top = 6.dp, bottom = 10.dp), 16.sp, lines = if (tall) 3 else 1)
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
        Steady(!roomy) { Storage(app, wide, roomy) }
    }
}

/** El juego marcado, en grande. */
@Composable private fun Chosen(app: App, l: List<Game>) {
    val g = app.gameOf(app.sel) ?: l.first(); val c = CONSOLES.first { it.id == g.console }
    Panel(app, g.title, "${if (c.name.length > 11) c.folder else c.name} • " + (app.playedOf(g)?.let { "Jugado " + since(it) } ?: ago(null)), c, if (g == l.first()) "Último juego" else "", true) {}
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

@Composable internal fun Chip(app: App, id: String, icon: String, t: String, bright: Boolean = false) {
    val l = LocalLook.current; val c = if (bright) Color.White else l.fg
    Row(Modifier.item(app, id, 12.dp).then(if (bright) Modifier.background(Color(0xFF23855A)) else Modifier.plate(l)).padding(12.dp, 9.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Icon(icon, c); T(t, w = FontWeight.Bold, c = c)
    }
}

/** Hay una versión nueva de Inmedroid: qué trae y el botón para ponerla. */
@Composable internal fun Update(app: App) {
    val r = app.release; val p = app.renew.progress
    if (r == null) return Message("Inmedroid ${app.version}", "Ya tienes la última versión.") { Pill(app, "back", "Volver") }
    Message("Inmedroid ${r.name}", when {
        p == null -> app.renew.note.ifEmpty { r.notes.joinToString("\n") { "• $it" }.ifEmpty { "Hay una versión nueva." } + "\n\nSe pone encima de la que tienes: no se borran tus juegos, carátulas ni partidas. Al terminar se cierra; si no vuelve sola, ábrela otra vez." }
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
        Image(a.icon, null, Modifier.size(if (LocalGrowth.current > 0) 44.dp else 50.dp)); T(a.name, size = 13.sp, w = FontWeight.Medium, align = TextAlign.Center)
    }

private fun Modifier.alphaIf(on: Boolean) = if (on) alpha(.4f) else this

@Composable internal fun Apps(app: App) = Column {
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

@Composable internal fun AppMenu(app: App) {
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

@Composable internal fun Emulator(app: App) {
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

@Composable internal fun Emulators(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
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

internal val SETTING_ICONS = mapOf("theme" to "brush", "look" to "contrast", "text" to "letter", "motion" to "bolt", "covers" to "image", "games" to "list", "empty" to "eye", "lang" to "talk", "accent" to "sun", "sound" to "volume", "apps" to "games", "hidden" to "eye", "cloud" to "cloud")

/** Secciones a la izquierda y sus ajustes a la derecha, para no tener que bajar por una lista larga. */
@Composable internal fun Settings(app: App) = BoxWithConstraints { val slim = maxWidth < 560.dp; Row(Modifier.fillMaxSize(), Arrangement.spacedBy(if (slim) 4.dp else 12.dp)) {
    val home = app.device.isHome; val l = LocalLook.current
    // Las secciones se reparten la altura: tienen que verse todas.
    val h = minOf(this@BoxWithConstraints.maxHeight / SECTIONS.size, 42.dp)
    val lines = SECTIONS[app.section].second; val each = if (LocalGrowth.current > 0) 59.dp else 52.dp; val snug = slim && each * lines.size > this@BoxWithConstraints.maxHeight
    Column(Modifier.weight(if (slim) .58f else .36f)) {
        SECTIONS.forEachIndexed { n, (title, _) ->
            val on = n == app.section; val focus = app.sel == "n:$n"
            Box(Modifier.height(h).item(app, "n:$n", 9.dp, false, false).fillMaxSize().background(if (focus) l.fg else if (on) l.accent else Color.Transparent).padding(horizontal = if (slim) 8.dp else 12.dp), Alignment.CenterStart) { T(title, size = if (slim) 15.sp else 16.sp, w = if (on) FontWeight.Bold else FontWeight.Normal, c = if (focus) l.bg else if (on) Color.White else l.mut) }
        }
    }
    // Entre una línea y otra solo está el hueco del marco: si falta sitio, lo comparten.
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(if (snug) (-4).dp else 0.dp)) {
        lines.forEach { id -> when (id) {
            "sethome" -> Line(app, id, "Pantalla principal", if (home) "Sale al encender y con el botón Home" else "Usa Inmedroid al encender y con Home", if (home) "Inmedroid" else "Activar", "home", snug)
            "quick" -> Line(app, id, "Ajustes rápidos", "Wifi, Bluetooth, volumen y brillo", "Abrir", "tune", snug)
            "sys" -> Line(app, id, "Ajustes de Android", "Cuentas, almacenamiento…", "Abrir", "phone", snug)
            "folder" -> Line(app, id, "Carpeta de juegos", app.folder?.let { android.net.Uri.decode(it).substringAfterLast(':').ifEmpty { "Toda la memoria" } } ?: "Sin elegir", "Cambiar", "folder", snug)
            "rescan" -> Line(app, id, "Buscar juegos nuevos", "También lo hacemos al abrir la app", count(app.titles.size), "refresh", snug)
            "covers" -> Line(app, id, "Buscar las que faltan", app.covers.trouble.ifEmpty { if (app.covers.left > 0) "Descargando, quedan ${app.covers.left}" else "Juegos que ya tienen carátula" }, if (app.covers.trouble.isEmpty()) "${app.covers.got} de ${app.games.size}" else "", "refresh", snug)
            "cloud" -> Line(app, id, "Telegram", app.cloud.group?.name ?: "Trae los juegos que guardas en un grupo", if (app.cloud.group == null) "Conectar" else "Ver", "cloud", snug)
            "loads" -> Line(app, id, "Descargas", if (app.loads.isEmpty()) "Lo que se está trayendo y lo que espera" else app.cloud.phase.ifEmpty { "No se han podido descargar" }, if (app.loads.isEmpty()) "Ninguna" else count(app.loads.size), "down", snug)
            "emus" -> Line(app, id, "Emuladores", "El recomendado para cada consola", "Ver", "pad", snug)
            "update" -> Line(app, id, "Versión de Inmedroid", app.release?.let { "Hay una nueva: la ${it.name}" } ?: "Pulsa para buscar una más nueva", if (app.release != null) "Actualizar" else app.version, "down", snug)
            "copy" -> Line(app, id, "Copia de seguridad", "Partidas, ajustes y favoritos en un archivo", "Abrir", "box", snug)
            "check" -> Line(app, id, "Comprobar mi consola", "Repasa todo y dice cómo arreglar lo que falle", app.checkup.list.let { l -> if (l == null) "Comprobar" else l.count { it.level > 0 }.let { if (it == 0) "Todo bien" else if (it == 1) "1 aviso" else "$it avisos" } }, "check", snug)
            "room" -> Line(app, id, "Espacio ocupado", "Qué ocupa cada cosa y qué se puede quitar", app.space?.let { "Quedan " + size(it.free) } ?: "Ver", "disk", snug)
            "credits" -> Line(app, id, "Créditos", "Autores y licencias de las imágenes", "Ver", "info", snug)
            else -> SETTINGS.first { "s:" + it.id == id }.let { Line(app, id, it.title, it.hint, it.options[app.option(it.id)], SETTING_ICONS.getValue(it.id), snug) }
        } }
    }
} }

@Composable internal fun Search(app: App) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                T(g.title, w = FontWeight.Medium, lines = 2); Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { CONSOLES.first { it.id == g.console }.let { T(it.name, Modifier.weight(1f, false).clip(RoundedCornerShape(10.dp)).background(Color(it.color)).padding(8.dp, 2.dp), 12.sp, FontWeight.Bold, Color.White) }; if (g.remote) Icon("cloud", l.mut, 16.dp) }
            } } }
        }
    }
}
