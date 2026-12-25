package app.cartucho

import androidx.compose.foundation.*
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
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// Las pantallas de juegos del tema «Clásico»: las marcas, la estantería, la lista, los favoritos y la ficha.

/** Una lista a la izquierda (las marcas o las consolas de una marca) y, a la derecha, lo que hay dentro. */
@Composable internal fun Browse(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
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
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Brush.verticalGradient(0f to lerp(c, Color.White, .1f), .45f to c, 1f to lerp(c, Color.Black, .5f))).background(LocalLook.current.shade).padding(10.dp), content = content)

/** Con muchas consolas las fotos salen pequeñas: se leen a la mitad. */
internal fun brandCut(l: List<Int>) = if (l.size > 4) 2 else 1
/** Deja leídas las fotos de una marca, para que salgan de golpe. */
internal suspend fun warmBrand(app: App, b: Int, ctx: android.content.Context) = app.shownConsoles(b).let { l -> l.forEach { Photos.load(ctx, CONSOLES[it].id, brandCut(l)) } }

/** Las fotos de las consolas de una marca. */
@Composable private fun BrandPhotos(app: App, b: Brand) = Pane(Color(b.color)) { BoxWithConstraints(Modifier.fillMaxSize()) { val tiny = maxWidth < 190.dp; Column {
    val l = app.shownConsoles(BRANDS.indexOf(b)); val here = l.sumOf { app.hereOf(CONSOLES[it]).size }; val cloud = l.sumOf { app.cloudOf(CONSOLES[it]) }
    T(b.name, Modifier.padding(horizontal = 4.dp), 26.sp, FontWeight.Bold, Color.White, italic = true, shade = true)
    T("${l.size} ${if (l.size == 1) "consola" else "consolas"} • " + when (app.show) { 1 -> "$here ${if (here == 1) "instalado" else "instalados"}"; 2 -> "$cloud en la nube"; else -> count(here + cloud) }, Modifier.padding(horizontal = 4.dp), if (tiny) 12.sp else 14.sp, FontWeight.Medium, Color.White, shade = true, min = 11.sp)
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
        // Las columnas con las que las fotos salen más grandes.
        val n = (1..l.size).filter { it == 1 || maxWidth / it >= 50.dp }.maxByOrNull { q -> val r = (l.size + q - 1) / q; minOf(maxWidth / q, (maxHeight / r - 20.dp) * 1.35f) } ?: 1
        val cell = maxWidth / n; val size = if (cell < 66.dp) 10f else if (cell < 80.dp) 12f else 13f
        // El único nombre que no cabe en tres columnas es el de Master System.
        fun label(i: Int) = CONSOLES[i].run { if (short.length < 5) short else folder }.let { if (cell < 96.dp) it.replace("Master ", "M. ") else it }
        val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale; val letter = fitting(grown(size, LocalGrowth.current) * scale, cell.value, l.chunked(n).map { it.map(::label) }) / scale
        Column(Modifier.fillMaxSize()) { l.chunked(n).forEach { row -> Row(Modifier.weight(1f)) {
            row.forEach { i -> Column(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { app.activate("c:$i") }, horizontalAlignment = Alignment.CenterHorizontally) {
                ConsolePhoto(CONSOLES[i].id, Modifier.weight(1f).fillMaxWidth(), cut = brandCut(l))
                Steady { T(label(i), Modifier.wrapContentWidth(unbounded = true), letter.sp, FontWeight.Bold, Color.White, shade = true) }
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
        Steady(width < 260.dp) { ShelfTop(app, c, l, width, Modifier.fillMaxWidth().height((high * .27f).coerceIn(50.dp, 84.dp))) }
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
@Composable internal fun CoverPicker(app: App) = BoxWithConstraints { val wide = maxWidth > 560.dp; Column(Modifier.fillMaxSize(), Arrangement.spacedBy(2.dp)) {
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

/** Favoritos, con un filtro por consola cuando hay de varias. */
@Composable internal fun Favourites(app: App) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

@Composable internal fun GameList(app: App) {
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
        Steady(slim) { Row { Main(app, g, !slim); Pill(app, "fav", if (slim) "" else if (fav) "Quitar" else "Favorito", true, if (slim && fav) Color(0xFFC23B5A) else null, "heart") } }
    } }
}

/** El rectángulo más grande con esa proporción que cabe en el hueco. */
@Composable private fun Fit(ratio: Float, m: Modifier, content: @Composable (Modifier) -> Unit) =
    BoxWithConstraints(m.fillMaxWidth(), Alignment.Center) { val w = minOf(maxWidth, maxHeight * ratio); content(Modifier.size(w, w / ratio)) }

@Composable internal fun GameDetail(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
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
            // De un juego de la nube con varias versiones no se sabe aún cuál será.
            val from = remember(g.uri) { origin(g) }.takeIf { !g.remote || app.versionCount(g) == 1 }; val time = app.playedOf(g)?.takeIf { !g.remote }?.let { spent(it.ms) }?.let { "$it de juego" }
            T(listOfNotNull(state(app, g), time, from.takeIf { app.turn(g) < 0 }).joinToString(" • "), Modifier.padding(top = if (slim) 5.dp else 8.dp, bottom = if (slim) 4.dp else 10.dp), if (slim) 14.sp else 15.sp, lines = 3)
            if (app.turn(g) == 0) Bar(app.cloud.progress, Modifier.padding(bottom = 10.dp).fillMaxWidth(.9f))
            if (!slim) { buttons(); Row { val more = app.choosy(g); if (more) Pill(app, "cover", "Carátula", true, icon = "image"); Pill(app, "lists", "Listas", true, icon = "list"); if (drop) Pill(app, "drop", if (more) "" else "Quitar de la consola", true, icon = "trash") } }
        }
    }; if (slim) Steady { buttons() } }
}
