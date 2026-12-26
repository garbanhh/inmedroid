package app.cartucho

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

// Las pantallas del tema «Con detalle». Qué hay en cada una y qué hace cada botón lo dice [App], igual que en el tema de siempre.

// ---- Inicio ----

/** Lo último jugado, los favoritos y la memoria. Cabe entero. */
@Composable internal fun Start(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    if (!app.loaded) return@BoxWithConstraints
    val l = app.recentGames(); val look = LocalLook.current; val more = maxHeight - 334.dp
    Column(Modifier.fillMaxSize()) {
        if (l.isEmpty()) Column(Modifier.weight(1f).fillMaxWidth().card(22.dp).padding(24.dp), Arrangement.Center) {
            T("Aún no has jugado a nada", size = 30.sp, w = FontWeight.Black, italic = true)
            T("Aquí aparecerán tus últimos juegos, para seguir con un solo botón.", Modifier.weight(1f, false).padding(top = 8.dp, bottom = 18.dp), 18.sp, lines = 3)
            Row { Button(app, "consoles", "Ver consolas", "pad", true) }
        } else {
            Latest(app, l, Modifier.fillMaxWidth().height(114.dp + more * .5f))
            val h = 101.dp + more * .4f
            Row(Modifier.padding(top = 11.dp).fillMaxWidth()) {
                l.forEach { g -> key(g.uri) {
                    Stand(app, g, Modifier.weight(1f).padding(horizontal = 5.dp).height(h).spot(app, gid(g), 14.dp), h - 15.dp, 118.dp, 14.dp, 17.dp) { Toy(g.console, Modifier.align(Alignment.BottomEnd).padding(end = 3.dp, bottom = 2.dp).size(52.dp, 39.dp), 2) }
                } }
                repeat(app.homeSlots - l.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(Modifier.padding(horizontal = 5.dp).padding(top = 10.dp).fillMaxWidth(), Arrangement.spacedBy(9.dp)) {
            val down = app.cloud.queue; val new = app.release
            Row(Modifier.weight(1f).height(48.dp).spot(app, "w:favs", 16.dp).card().padding(start = 11.dp, end = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                val f = app.favourites()
                Icon("heart", HEART, 23.dp, full = true); T("Favoritos", size = 19.sp, w = FontWeight.Bold); T(number(f.size), size = 19.sp, w = FontWeight.Bold, c = look.mut)
                BoxWithConstraints(Modifier.weight(1f)) {
                    // Los que quepan, en fila, pegados a la derecha.
                    val n = (maxWidth / 35.dp).toInt().coerceAtMost(if (down.isEmpty() && new == null) 14 else 6)
                    Row(Modifier.align(Alignment.CenterEnd), Arrangement.spacedBy(6.dp)) { f.take(n).forEach { g -> key(g.uri) { Mini(app, g) } } }
                }
            }
            if (down.isNotEmpty()) Row(Modifier.height(48.dp).spot(app, "w:down", 16.dp).card().padding(start = 11.dp, end = 15.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon(if (app.cloud.paused) "pause" else "down", look.fg, 22.dp); T("${(app.cloud.progress * 100).toInt()} %" + if (down.size > 1) " de ${down.size}" else "", size = 19.sp, w = FontWeight.Bold) }
            if (new != null) Row(Modifier.height(48.dp).spot(app, "w:update", 16.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF23855A)).padding(start = 11.dp, end = 15.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) { Icon("down", Color.White, 22.dp); T("Actualizar a ${new.name}", size = 19.sp, w = FontWeight.Bold, c = Color.White) }
        }
        if (!l.isEmpty()) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(14.dp))
        Memory(app, Modifier.padding(horizontal = 5.dp))
    }
}

/** El juego marcado, en grande. */
@Composable private fun Latest(app: App, l: List<Game>, m: Modifier) {
    val g = app.gameOf(app.sel) ?: l.first(); val c = consoleOf(g); val a = art(app, g, app.coverCut)
    Shell(c.id, m, 22.dp, g.uri) {
        // La carátula, borrosa, asoma por la derecha.
        key(g.uri) { if (a != null) { val soft = hazy(g, a, 0f); Canvas(Modifier.align(Alignment.CenterEnd).width(330.dp).fillMaxHeight().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; alpha = .6f }) { soft(); drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black)), blendMode = BlendMode.DstIn) } } }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0x4D000000), .62f to Color.Transparent)))
        Entering(c.id, 22.dp, Modifier.align(Alignment.CenterEnd).padding(end = 34.dp)) {
            Canvas(Modifier.requiredSize(190.dp, 150.dp)) { light(Offset(size.width / 2, size.height / 2), size.width / 2, .5f); drawOval(Brush.radialGradient(listOf(Color(0x73000000), Color.Transparent), Offset(size.width / 2, size.height * .83f), size.width * .37f), Offset(size.width * .13f, size.height * .76f), Size(size.width * .74f, size.height * .14f)) }
            Toy(c.id, Modifier.width(174.dp).fillMaxHeight().padding(top = 4.dp, bottom = 2.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 22.dp, bottom = 11.dp, end = 212.dp)) {
            if (g == l.first()) T("Último juego", Modifier.padding(bottom = 3.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x5C000000)).padding(11.dp, 2.dp), 16.sp, FontWeight.Medium, Color.White)
            Fit(g.title, Modifier.padding(bottom = 4.dp), 32.sp, 20.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(15.dp)) { Fact("pad", c.name); app.played[g.uri]?.let { Fact("clock", since(it)) } }
        }
    }
}

/** Un foco de luz detrás de una foto. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.light(at: Offset, r: Float, a: Float) = drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = a), Color.White.copy(alpha = 0f)), at, r), r, at)

/** Algo que llega un poco desde la derecha cada vez que cambia [k]. */
@Composable private fun Entering(k: Any, by: Dp, m: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val first = remember { booleanArrayOf(true) }; val still = LocalStill.current
    val t = remember(k) { Animatable(if (first[0] || still) 1f else 0f).also { first[0] = false } }
    LaunchedEffect(t) { t.animateTo(1f, spring(1f, 900f, .006f)) }
    key(k) { Box(m.graphicsLayer { translationX = (1 - t.value) * by.toPx() }, Alignment.Center, content = content) }
}
/** Por dónde entra lo nuevo en una lista: 1 si se ha bajado, -1 si se ha subido, 0 si es otra lista ([of]). */
private class Way { private var at = 0; private var of: Any? = null; private var been = false; fun go(to: Int, list: Any?): Int { val r = if (!been || list != of) 0 else (to - at).coerceIn(-1, 1); at = to; of = list; been = true; return r } }

/** La caja de un juego de pie en una balda, con su propia carátula borrosa detrás. */
@Composable private fun Stand(app: App, g: Game, m: Modifier, h: Dp, w: Dp, r: Dp, board: Dp, extra: @Composable BoxScope.() -> Unit = {}) {
    val a = art(app, g, app.coverCut); val c = consoleOf(g); val id = gid(g); val soft = hazy(g, a, .4f)
    val on by remember(id) { derivedStateOf { app.sel == id } }; val grow = animateFloatAsState(if (on) 1.06f else 1f, GLIDE, label = "caja")
    Box(m.clip(RoundedCornerShape(r)).drawWithContent {
        drawRect(Brush.verticalGradient(listOf(Color(c.color), Color(c.dark)))); soft()
        val b = board.toPx(); val y = size.height - b; val k = 1.dp.toPx()
        drawRect(Brush.verticalGradient(0f to Color(0x57FFFFFF), .12f to Color(0x1AFFFFFF), .18f to Color(0x57000000), 1f to Color(0x8C000000), startY = y, endY = size.height), Offset(0f, y), Size(size.width, b))
        drawContent()
        drawRect(Brush.verticalGradient(0f to Color(0x1AFFFFFF), .34f to Color.Transparent)); drawRoundRect(Color(0x21FFFFFF), Offset(k / 2, k / 2), Size(size.width - k, size.height - k), CornerRadius(r.toPx()), Stroke(k))
    }) {
        Case(app, g, h, w, Modifier.align(Alignment.BottomCenter).padding(bottom = board * .47f).graphicsLayer { scaleX = grow.value; scaleY = grow.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) }, app.coverCut)
        extra()
        if (app.liked(g)) Tag(Modifier.align(Alignment.BottomStart).padding(6.dp)) { Icon("heart", HEART, 15.dp, full = true) }
        if (g.remote) Tag(Modifier.align(Alignment.TopEnd).padding(6.dp)) { Waiting(app, g, Color.White, 15.dp) }
    }
}

/** Una carátula muy pequeña. */
@Composable private fun Mini(app: App, g: Game) {
    val a = art(app, g, 4); val c = consoleOf(g)
    Canvas(Modifier.size(29.dp, 38.dp).clip(RoundedCornerShape(3.dp))) {
        if (a == null) drawRect(Brush.verticalGradient(listOf(Color(c.color), Color(c.dark)))) else {
            val q = maxOf(size.width / a.full.width, size.height / a.full.height); val s = androidx.compose.ui.unit.IntSize((a.full.width * q).roundToInt() + 1, (a.full.height * q).roundToInt() + 1)
            drawImage(a.full, dstOffset = androidx.compose.ui.unit.IntOffset(((size.width - s.width) / 2).toInt(), 0), dstSize = s)
        }
        val k = 1.dp.toPx(); drawRoundRect(Color(0x47FFFFFF), Offset(k / 2, k / 2), Size(size.width - k, size.height - k), CornerRadius(3.dp.toPx()), Stroke(k))
    }
}

/** La memoria: cuánto ocupan los juegos y las carátulas, y cuánto queda. */
@Composable private fun Memory(app: App, m: Modifier) {
    LaunchedEffect(Unit) { while (true) { app.measure(); delay(15000) } }
    val s = app.space; val l = LocalLook.current; val games = app.gameBytes; val covers = app.covers.bytes
    Column(m.fillMaxWidth().height(36.dp)) {
        if (s == null) return@Column
        Canvas(Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp))) {
            // Con tarjeta, la barra es la suya, y las carátulas están en la otra memoria.
            val all = s.total.coerceAtLeast(1).toFloat(); val g = games.coerceAtLeast(0) / all; val c = if (s.card) 0f else covers.coerceAtLeast(0) / all; val f = s.free.coerceAtLeast(0) / all
            val gap = 2.dp.toPx(); var x = 0f
            drawRect(l.line)
            fun part(v: Float, color: Color) { if (v <= 0) return; val w = maxOf(v * size.width, 5.dp.toPx()); drawRect(color, Offset(x, 0f), Size(w - gap, size.height)); drawRect(Color(0x59FFFFFF), Offset(x, 0f), Size(w - gap, 2.dp.toPx())); x += w }
            part(g, BLUE); part(c, PINK); part((1 - g - c - f).coerceAtLeast(0f), l.mut.copy(alpha = l.mut.alpha * .55f)); part(((size.width - x) / size.width).coerceAtLeast(0f), GREEN)
        }
        Row(Modifier.padding(top = 5.dp).fillMaxWidth(), Arrangement.SpaceBetween) {
            @Composable fun part(c: Color, name: String, n: Long) = Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(c)); T(name, Modifier.padding(start = 7.dp, end = 5.dp), 17.sp, c = l.mut); T(if (n < 0) "…" else size(n), size = 17.sp, w = FontWeight.Bold)
            }
            part(BLUE, "Juegos", games); part(PINK, "Carátulas", covers); part(GREEN, if (s.card) "Quedan en la tarjeta" else "Quedan", s.free)
        }
    }
}
private val BLUE = Color(0xFF4D9BF5); private val PINK = Color(0xFFF0719B); private val GREEN = Color(0xFF4CC26B)

// ---- Consolas ----

@Composable internal fun Racks(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val ctx = LocalContext.current; val side = (maxWidth * .4f).coerceIn(241.dp, 280.dp)
    LaunchedEffect(app.brand, app.inside) { if (!app.inside) { delay(150); app.shownBrands().filter { kotlin.math.abs(it - app.brand) == 1 }.forEach { warmBrand(app, it, ctx) } } }
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp)) {
        Ladder(app, Modifier.width(side).fillMaxHeight())
        val w = this@BoxWithConstraints.maxWidth - side - 14.dp; val inside = app.inside; val at = if (inside) app.ci else app.brand
        // Lo nuevo entra por el lado hacia el que se va en la lista.
        val way = remember { Way() }; val dir = remember(inside, at) { way.go(at, inside to (if (inside) app.brand else -1)) }
        val near = remember(inside, at) { (if (inside) app.shownConsoles() else app.shownBrands()).let { l -> val i = l.indexOf(at); listOf(i + 1, i - 1).mapNotNull(l::getOrNull) }.map { if (inside) CONSOLES[it].id else BRANDS[it].name } }
        Shell(if (inside) CONSOLES[at].id else BRANDS[at].name, Modifier.weight(1f).fillMaxHeight(), k = if (inside) at else -1 - at, next = near, move = { Offset(0f, dir * 12.dp.toPx()) }, away = { Offset(0f, -dir * 8.dp.toPx()) }) { if (inside) Tray(app, w) else Showcase(app, BRANDS[at], w) }
    }
}

/**
 * Mueve la cuadrícula solo cuando la fila elegida, [at], no se ve entera: así el marco va de borde a borde y no da botes.
 * Si es -1 se ha salido de ella: se queda donde iba, sin cortarla a medio camino. Caben [rows] filas de las [all] que hay, de alto [px].
 */
@Composable private fun Follow(at: Int, rows: Int, all: Int, st: LazyGridState, columns: Int, px: Int) {
    val top = remember { mutableIntStateOf(0) }; if (at >= 0) top.intValue = follow(Snapshot.withoutReadObservation { top.intValue }, at, rows, all)
    chasing({ top.intValue.toFloat() }, LEAP) { st.put(it, px, columns) }
}
internal fun follow(top: Int, at: Int, rows: Int, all: Int) = top.coerceIn((at - rows + 1).coerceAtMost(at), at).coerceIn(0, (all - rows).coerceAtLeast(0))

/** La lista de la izquierda: las marcas o las consolas de una marca. Al entrar en una, sus consolas llegan desde la derecha. */
@Composable private fun Ladder(app: App, m: Modifier) {
    // La marca solo importa dentro de ella; fuera, moverse no tiene que rehacer la lista.
    val brand by remember { derivedStateOf { if (app.inside) app.brand else -1 } }; val side = if (brand >= 0) 1 else -1
    Melt(brand, m, flat = true, move = { Offset(side * 16.dp.toPx(), 0f) }, away = { Offset(-side * 10.dp.toPx(), 0f) }) { key(brand) { Rungs(app, brand) } }
}
/** Lo marcado es una pieza que se desliza por detrás, y la lista va con ella. */
@Composable private fun Rungs(app: App, brand: Int) = Column(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val hue = LocalHue.current; val inside = brand >= 0
    val ids = if (inside && brand >= 0) app.shownConsoles(brand) else app.shownBrands()
    val cur = remember(ids, inside) { derivedStateOf { ids.indexOf(if (inside) app.ci else app.brand).coerceAtLeast(0) } }
    Row(Modifier.height(33.dp).padding(start = 13.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        val b = if (inside && brand >= 0) BRANDS[brand] else null
        Box(Modifier.weight(1f)) { if (b != null && b.name in SIGNS) Logotype(b, 80.dp, 19.dp, l.fg) else T(b?.name ?: "Marcas", size = 20.sp, w = FontWeight.Bold, italic = true) }; Place(cur, ids.size)
    }
    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val n = (maxHeight / 50.dp).toInt().coerceAtLeast(3); val h = maxHeight / n; val px = with(LocalDensity.current) { h.roundToPx() }
        fun top(i: Float) = (i - n / 2).coerceIn(0f, (ids.size - n).coerceAtLeast(0).toFloat())
        val st = rememberLazyListState(Snapshot.withoutReadObservation { top(cur.value.toFloat()).toInt() })
        val at = chasing({ cur.value.toFloat() }, LEAP) { st.put(top(it), px) }
        // De 0 a 1, cuánto de blanca está la pieza: gris si el marco está en otro sitio.
        val lit = animateFloatAsState(if (remember { derivedStateOf { app.sel.startsWith("c:") || app.sel.startsWith("b:") } }.value) 1f else 0f, GLIDE, label = "aquí")
        LazyColumn(Modifier.fillMaxSize().drawBehind { mark(l, hue.value, lit.value, at.value * px - st.firstVisibleItemIndex * px - st.firstVisibleItemScrollOffset, px.toFloat(), 13.dp.toPx()) }, st) {
            items(ids.size, key = { ids[it] }) { i ->
                // Lejos de la pieza no cambia, y la fila no se vuelve a dibujar.
                val away = remember(i) { derivedStateOf { (at.value - i).coerceIn(-1f, 1f) } }; val tone = remember { Tone() }; val x = ids[i]
                // La primera y la última se apagan un poco si hay más detrás.
                Row(Modifier.fillMaxWidth().height(h).tap(app, if (inside) "c:$x" else "b:$x").graphicsLayer { alpha = 1 - .55f * dimmed(i, st.firstVisibleItemIndex + st.firstVisibleItemScrollOffset / px.toFloat(), n, ids.size) * (1 - covered(away.value)) }
                    .toned(tone, 3.dp) { away.value }.padding(start = 10.dp, end = 10.dp), Arrangement.spacedBy(if (inside) 9.dp else 12.dp), Alignment.CenterVertically) {
                    if (inside) {
                        val c = CONSOLES[x]; val games = app.gamesOf(c).size
                        Toy(c.id, Modifier.size(42.dp, 32.dp).graphicsLayer { scaleX = 1 + .16f * covered(away.value); scaleY = scaleX }, 8)
                        Column(Modifier.weight(1f)) { Steady {
                            T(c.name, size = 17.5.sp, w = FontWeight.Bold, by = tone.ink({ if (games == 0) l.mut else l.fg }, { mix(l.fg, l.bg, flip(lit.value)) }))
                            T(if (games == 0) "Sin juegos" else count(games), size = 15.sp, by = tone.ink({ l.mut }, { mix(l.mut, mix(l.fg, l.bg, .72f), flip(lit.value)) }))
                        } }
                    } else {
                        BrandSign(BRANDS[x])
                        T(BRANDS[x].count(app.shownConsoles(x).size), Modifier.weight(1f), 16.sp, FontWeight.Medium, by = tone.ink({ l.mut }, { mix(l.fg, l.bg, flip(lit.value)) }), min = 13.sp)
                    }
                }
            }
        }
        // Con pocas marcas sobra sitio: lo último que se jugó de la marcada.
        if (!inside && h * ids.size + 100.dp <= maxHeight) Before(app, Modifier.align(Alignment.BottomStart))
    }
}
/** El logotipo de una marca, de una sola tinta, lo más grande que quepa en [w] × [h]. */
@Composable private fun Logotype(b: Brand, w: Dp, h: Dp, c: Color, m: Modifier = Modifier) {
    val s = SIGNS.getValue(b.name); val tall = minOf(h, w / s.ratio)
    Image(painterResource(s.logo), b.name, m.size(tall * s.ratio, tall), colorFilter = ColorFilter.tint(c))
}
/** El rótulo de una marca en la lista: su logotipo sobre su color. */
@Composable private fun BrandSign(b: Brand) {
    val s = SIGNS[b.name]
    Tile(s?.let { Color(it.color) } ?: vivid(b.color), 36.dp, 10.dp, width = 108.dp) {
        if (s != null) Logotype(b, 82.dp, 22.dp, Color.White)
        // Un nombre largo no deja sitio para la foto, y cortado no se lee.
        else if (b.name.length > 8) T(b.name, Modifier.padding(horizontal = 7.dp), 17.sp, FontWeight.Black, Color.White, italic = true, min = 12.sp)
        else Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Toy(CONSOLES[b.consoles[0]].id, Modifier.size(24.dp, 32.dp), 8); T(b.name, size = 18.sp, w = FontWeight.Black, c = Color.White, italic = true) }
    }
}
@Composable private fun Place(cur: State<Int>, n: Int) = T("${cur.value + 1} de $n", size = 17.sp, c = LocalLook.current.mut)

/** La pieza que marca una fila de una lista: blanca donde se está y gris donde se ha dejado. [lit] es cuánto, de 0 a 1. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.mark(l: Look, hue: Color, lit: Float, y: Float, h: Float, r: Float) {
    val x = 2.dp.toPx(); val g = 3.dp.toPx(); val s = Size(size.width - 2 * x, h - 2 * g); val q = CornerRadius(r)
    if (lit < 1) drawRoundRect(l.fg.copy(alpha = .17f * (1 - lit)), Offset(x, y + g), s, q)
    if (lit > 0) { for (i in 1..3) { val e = i * 2.5.dp.toPx(); drawRoundRect(hue.copy(alpha = .2f / i * lit), Offset(x - e, y + g - e), Size(s.width + 2 * e, s.height + 2 * e), CornerRadius(r + e)) }; drawRoundRect(Brush.verticalGradient(listOf(l.fg, mix(l.fg, l.bg, .1f)), y + g, y + g + s.height), Offset(x, y + g), s, q, lit) }
    drawRoundRect(hue, Offset(x, y + h * .26f), Size(4.dp.toPx(), h * .48f), CornerRadius(2.dp.toPx()))
}

@Composable private fun Before(app: App, m: Modifier) {
    val b = app.brand; val g = app.lastOf(b) ?: return; val l = LocalLook.current; val p = app.played[g.uri] ?: return
    Column(m.fillMaxWidth().padding(bottom = 4.dp)) {
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(l.line))
        Melt(b, flat = true) { Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 13.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.width(58.dp), Alignment.Center) { Case(app, g, 58.dp, 58.dp, cut = 4) }
            Column(Modifier.weight(1f)) { T("Lo último en ${BRANDS[b].name}", size = 15.sp, c = l.mut); T(g.title, Modifier.padding(vertical = 1.dp), 18.sp, FontWeight.Bold); T(since(p), size = 15.sp, c = l.mut) }
        } }
    }
}

/** Las consolas de una marca, puestas en baldas. */
@Composable private fun BoxScope.Showcase(app: App, b: Brand, width: Dp) {
    val l = app.shownConsoles(BRANDS.indexOf(b)); val years = l.mapNotNull { FACTS[CONSOLES[it].id]?.year }
    Column(Modifier.fillMaxSize().padding(horizontal = 15.dp, vertical = 14.dp)) {
        if (b.name in SIGNS) Box(Modifier.height(40.dp), Alignment.CenterStart) { Logotype(b, 150.dp, 36.dp, Color(0x59000000), Modifier.offset(y = 2.dp)); Logotype(b, 150.dp, 36.dp, Color.White) }
        else Fit(b.name, Modifier, 34.sp, 24.sp)
        if (years.isNotEmpty()) T(if (years.size > 1) "De ${years.min()} a ${years.max()}" else "Desde ${years[0]}", Modifier.padding(top = 3.dp), 18.sp, FontWeight.Medium, Color.White, shade = true)
    }
    BoxWithConstraints(Modifier.align(Alignment.BottomCenter).padding(top = 85.dp, bottom = 11.dp).fillMaxSize()) {
        // Las columnas con las que las fotos salen más grandes.
        val inner = width - 24.dp; val n = (1..l.size.coerceAtLeast(1)).maxByOrNull { q -> val r = (l.size + q - 1) / q; minOf(inner / q, (maxHeight / r - 28.dp) * 1.33f) } ?: 1
        fun label(c: Console) = if (n > 3 && c.short.length > 10) c.name.replace("Master ", "M. ").let { if (it.length > 11) c.folder else it } else if (c.short.length < 5) c.short else c.folder
        val letter = fitting(grown(16f, LocalGrowth.current), (inner / n).value, l.chunked(n).map { r -> r.map { label(CONSOLES[it]) } })
        Column(Modifier.fillMaxSize()) { l.chunked(n).forEach { row ->
            Row(Modifier.weight(1f).fillMaxWidth().drawBehind { shelf(size.height - 27.dp.toPx(), 27.dp.toPx()) }.padding(horizontal = 12.dp)) {
                row.forEach { i -> val c = CONSOLES[i]
                    Column(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { app.activate("c:$i") }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Toy(c.id, Modifier.weight(1f).fillMaxWidth().drawBehind { drawOval(Brush.radialGradient(listOf(Color(0x80000000), Color.Transparent), Offset(size.width / 2, size.height - 1.dp.toPx()), size.width * .36f), Offset(size.width * .14f, size.height - 5.dp.toPx()), Size(size.width * .72f, 8.dp.toPx())) }, brandCut(l), Alignment.BottomCenter, .3f)
                        Steady { T(label(c), Modifier.height(24.dp).padding(top = 3.dp).wrapContentWidth(unbounded = true), letter.sp, FontWeight.Bold, Color.White, shade = true) }
                    }
                }
                repeat(n - row.size) { Spacer(Modifier.weight(1f)) }
            }
        } }
    }
}
/** Una balda: el canto con la luz, y debajo su sombra. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.shelf(y: Float, h: Float) {
    val k = 1.dp.toPx(); drawRect(Color(0x9EFFFFFF), Offset(0f, y), Size(size.width, 1.5f * k)); drawRect(Color(0x33FFFFFF), Offset(0f, y + 1.5f * k), Size(size.width, 4.5f * k))
    drawRect(Brush.verticalGradient(listOf(Color(0x5C000000), Color(0x3D000000)), y + 6 * k, y + h), Offset(0f, y + 6 * k), Size(size.width, h - 6 * k))
}

/** Una consola: su nombre, su foto y la bandeja con las cajas de sus juegos. */
@Composable private fun Tray(app: App, width: Dp) {
    val c = app.console; val l = app.gamesOf(c); val ctx = LocalContext.current; val unit = LocalDensity.current
    // Las fotos de las consolas de al lado, para que ya estén al llegar.
    LaunchedEffect(app.ci) { delay(200); app.shownConsoles().let { s -> val i = s.indexOf(app.ci); listOf(i + 1, i - 1).mapNotNull(s::getOrNull).forEach { Photos.load(ctx, CONSOLES[it].id) } } }
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 11.dp)) {
        val g = app.gameOf(app.sel)?.takeIf { it.console == c.id }
        // Al cambiar de consola ya se funde el panel entero.
        Melt(g?.uri, Modifier.fillMaxWidth().height(if (LocalGrowth.current > 0f) 91.dp else 84.dp), flat = true) { Plate(app, c, l, g, Modifier.fillMaxSize()) }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(15.dp)).drawBehind {
            drawRect(Brush.verticalGradient(listOf(Color(0x66000000), Color(0x45000000)))); drawRect(Brush.verticalGradient(listOf(Color(0x73000000), Color.Transparent), endY = 9.dp.toPx()), size = Size(size.width, 9.dp.toPx()))
        }) {
            if (l.isEmpty()) T(app.emptiness(c), Modifier.align(Alignment.Center), 18.sp, FontWeight.Medium, Color.White, 4, TextAlign.Center, shade = true)
            else {
                // Filas enteras: las columnas salen de la forma de las cajas de esta consola.
                val rows = ((maxHeight - 2.dp) / 113.dp).roundToInt().coerceAtLeast(2); val h = (maxHeight - 2.dp) / rows; val w = width - 24.dp - 14.dp
                val n = (w / (h * c.ratio)).roundToInt().coerceIn(2, 8); app.shelfColumns = n
                // Montar las cajas es lo que más cuesta: al pasar deprisa por las consolas solo se montan las de aquella en la que uno se para.
                var kept by remember { mutableStateOf<Wares?>(null) }; val quick = app.passing
                if (!quick || kept == null) kept = remember(l, n, h) { Wares(l, n, h, cutFor(with(unit) { maxOf(w / n, h).roundToPx() })) }
                // Las primeras carátulas de las consolas de al lado se dejan leídas, para que ya estén al llegar.
                LaunchedEffect(app.ci, w, h) { delay(350); app.shownConsoles().let { s -> val i = s.indexOf(app.ci); listOf(i + 1, i - 1).mapNotNull(s::getOrNull) }.forEach { val x = CONSOLES[it]; val q = (w / (h * x.ratio)).roundToInt().coerceIn(2, 8); app.covers.warm(app.gamesOf(x).take(q * rows), cutFor(with(unit) { maxOf(w / q, h).roundToPx() })) } }
                val there = animateFloatAsState(if (quick) 0f else 1f, if (quick) snap() else tween(140), label = "bandeja")
                Box(Modifier.fillMaxSize().padding(start = 4.dp, top = 1.dp, end = 10.dp, bottom = 1.dp).graphicsLayer { alpha = there.value }) { Boxes(app, kept!!, w / n) }
            }
            Letter(app)
        }
    }
}

/** El nombre de la consola y su foto o, al elegir un juego, el suyo. */
@Composable private fun Plate(app: App, c: Console, l: List<Game>, g: Game?, m: Modifier) = Box(m) {
    if (g == null) {
        Canvas(Modifier.align(Alignment.CenterEnd).requiredSize(150.dp, 130.dp)) { light(Offset(size.width / 2, size.height / 2), size.height / 2, .42f) }
        Toy(c.id, Modifier.align(Alignment.TopEnd).offset(4.dp, (-5).dp).size(122.dp, 92.dp))
    }
    Column(Modifier.fillMaxHeight().padding(start = 4.dp, bottom = 4.dp, end = if (g == null) 122.dp else 4.dp), Arrangement.Center) {
        if (g == null) {
            Fit(c.name, Modifier.padding(bottom = 3.dp), 26.sp, 17.sp)
            FACTS[c.id]?.let { T("${it.year} • ${it.bits}", Modifier.padding(bottom = 5.dp), 16.sp, FontWeight.Medium, Color.White, shade = true) }
            val here = app.hereOf(c).size; val cloud = app.cloudOf(c)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { if (app.show == 1 || app.show == 0 && (here > 0 || cloud == 0)) Bead(null, "${number(here)} aquí"); if (app.show != 1 && cloud > 0) Bead("cloud", number(cloud)); if (app.spanish) Bead("talk", "ES") }
        } else {
            Fit(g.title, Modifier.padding(bottom = 4.dp).heightIn(max = 50.dp), 26.sp, 17.sp, lines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Bead(null, "${number(l.place(g) + 1)} de ${number(l.size)}")
                val p = app.playedOf(g); if (g.remote) Bead("cloud", cloudy(app, g)) else if (p != null) Bead("clock", since(p)) else Bead(null, "Sin jugar")
            }
        }
    }
}
/** Un dato metido en una ranura del plástico. */
@Composable private fun Bead(icon: String?, t: String) = Row(Modifier.height(25.dp).clip(RoundedCornerShape(13.dp)).background(Color(0x54000000)).padding(horizontal = 10.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) { if (icon != null) Icon(icon, Color.White, 18.dp); T(t, size = 17.sp, w = FontWeight.Bold, c = Color.White) }

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun Boxes(app: App, w: Wares, cell: Dp) {
    val l = w.games; val n = w.columns; val unit = LocalDensity.current; val px = with(unit) { w.height.roundToPx() }; val all = (l.size + n - 1) / n
    val row by remember(l, n) { derivedStateOf { l.place(app.gameOf(app.sel)).coerceAtLeast(0) / n } }
    val seen = (with(unit) { 226.dp.toPx() } / px).roundToInt().coerceAtLeast(2)
    // La fila siguiente y la anterior se dejan montadas en los ratos libres: al pulsar ya están.
    // Al entrar se ve también la fila de antes; luego solo se mueve si hace falta, como en [Follow].
    val keep = remember(l, n, seen) { intArrayOf((row - 1).coerceIn(0, (all - seen).coerceAtLeast(0))) }; keep[0] = follow(keep[0], row, seen, all)
    val top = keep[0] * n; val st = rememberLazyGridState(remember(w.height) { LazyLayoutCacheWindow(w.height, w.height) }, top)
    // Pasando deprisa por las consolas la cuadrícula es la misma, porque hacerla de nuevo cuesta más; al cambiar de lista se coloca antes de dibujar.
    DisposableEffect(l, n) { st.requestScrollToItem(top); onDispose {} }
    val row0 by rememberUpdatedState(keep[0]); key(l, n) { chasing({ row0.toFloat() }, LEAP) { st.put(it, px, n) } }
    Ahead(app, remember(l, row, n) { ((row + 2) * n until (row + 4) * n).plus((row - 2) * n until (row - 1) * n).mapNotNull(l::getOrNull) }, w.cut)
    LazyVerticalGrid(GridCells.Fixed(n), Modifier.fillMaxSize().drawWithContent {
        // Las baldas van de lado a lado, haya las cajas que haya.
        val k = 1.dp.toPx(); for (i in 0..seen) { val y = (i + 1) * px - st.firstVisibleItemScrollOffset - 8 * k; if (y < size.height) { drawRect(Color(0x4DFFFFFF), Offset(0f, y), Size(size.width, 1.5f * k)); drawRect(Brush.verticalGradient(listOf(Color(0x40000000), Color.Transparent), y + 2 * k, y + 8 * k), Offset(0f, y + 1.5f * k), Size(size.width, 6.5f * k)) } }
        drawContent()
        // Por dónde se va de la lista.
        if (all > seen) { val v = (seen / all.toFloat()).coerceAtLeast(.08f); val x = size.width + 1.dp.toPx(); val y0 = 11.dp.toPx(); val h = size.height - 2 * y0; val q = CornerRadius(3.dp.toPx())
            val y = (st.firstVisibleItemIndex / n + st.firstVisibleItemScrollOffset / px.toFloat()) / (all - seen).coerceAtLeast(1)
            drawRoundRect(Color(0x59000000), Offset(x, y0), Size(5.dp.toPx(), h), q); drawRoundRect(Color(0xCCFFFFFF), Offset(x, y0 + h * (1 - v) * y.coerceIn(0f, 1f)), Size(5.dp.toPx(), h * v), q) }
    }, st) {
        items(l, key = { it.uri }) { g ->
            // Cada hueco se pinta una vez y se guarda: al bajar por la lista solo se mueven imágenes.
            Box(Modifier.height(w.height).fillMaxWidth().tap(app, gid(g)).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }, Alignment.BottomCenter) {
                Box(Modifier.padding(bottom = 8.dp).spot(app, gid(g), 4.dp, 5.dp, true, tap = false)) {
                    Case(app, g, w.height - 17.dp, cell - 14.dp, cut = w.cut, on = { app.sel == gid(g) })
                    if (g.remote) Tag(Modifier.align(Alignment.BottomEnd).offset(3.dp, (-2).dp)) { Waiting(app, g, Color.White, 15.dp) }
                    if (app.liked(g)) Tag(Modifier.align(Alignment.BottomStart).offset((-3).dp, (-2).dp)) { Icon("heart", HEART, 15.dp, full = true) }
                }
            }
        }
    }
}

/** La letra a la que se acaba de saltar con L2 o R2. */
@Composable private fun BoxScope.Letter(app: App) {
    val x = app.letter; val t = remember { Animatable(0f) }; val was = remember { x?.n }
    LaunchedEffect(x) { if (x != null && x.n != was) { t.snapTo(.6f); t.animateTo(1f, tween(120)); delay(500); t.animateTo(0f, tween(220)) } }
    if (x != null && x.n != was) Box(Modifier.align(Alignment.Center).size(92.dp).graphicsLayer { alpha = t.value; val s = if (t.value < .6f) .6f else t.value; scaleX = s; scaleY = s }.clip(RoundedCornerShape(26.dp)).background(Color(0xE00C0C10)).border(2.dp, Color(0x59FFFFFF), RoundedCornerShape(26.dp)), Alignment.Center) { T(x.what, size = 58.sp, w = FontWeight.Black, c = Color.White, italic = true) }
}

// ---- Los juegos en lista ----

@Composable internal fun Names(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = app.libGames(); val look = LocalLook.current; val unit = LocalDensity.current
    val i = remember(l) { derivedStateOf { l.place(app.game) } }
    val n = (maxHeight / 41.dp).toInt(); val h = maxHeight / n; val px = with(unit) { h.roundToPx() }
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp)) {
        Box(Modifier.weight(1f).fillMaxHeight()) { Melt(app.console.id, Modifier.fillMaxSize(), flat = true) { key(l) {
            fun top(i: Float) = (i - 3).coerceIn(0f, (l.size - n).coerceAtLeast(0).toFloat())
            val st = rememberLazyListState(Snapshot.withoutReadObservation { top(i.value.toFloat()).toInt() }); val at = chasing({ i.value.toFloat() }, LEAP) { st.put(top(it), px) }
            val lit = animateFloatAsState(if (remember { derivedStateOf { app.gameOf(app.sel) != null } }.value) 1f else 0f, GLIDE, label = "aquí")
            LazyColumn(Modifier.fillMaxSize().drawBehind {
                // Lo marcado: una pieza por detrás, y los nombres pasan sobre ella.
                val y = Offset(0f, at.value * px - st.firstVisibleItemIndex * px - st.firstVisibleItemScrollOffset); val s = Size(size.width, px.toFloat()); val a = look.accent; val q = CornerRadius(11.dp.toPx())
                if (lit.value < 1) drawRoundRect(a, y, s, q, alpha = .6f * (1 - lit.value)); if (lit.value > 0) drawRoundRect(Brush.verticalGradient(listOf(mix(a, Color.White, .16f), a), y.y, y.y + s.height), y, s, q, lit.value)
            }, st) {
                itemsIndexed(l, key = { _, g -> g.uri }) { i, g ->
                    val away = remember(i) { derivedStateOf { (at.value - i).coerceIn(-1f, 1f) } }; val tone = remember { Tone() }
                    Row(Modifier.fillMaxWidth().height(h).tap(app, gid(g)).toned(tone, 0.dp) { away.value }.padding(horizontal = 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        T(g.title, Modifier.weight(1f), 18.sp, FontWeight.Medium, by = tone.ink({ look.mut }, { Color.White }))
                        if (app.liked(g)) Icon("heart", HEART, 16.dp, full = true)
                        if (g.remote) Waiting(app, g, mix(look.mut, look.fg, .4f), 19.dp)
                    }
                }
            } } }
            Letter(app)
        }
        val g = l.getOrNull(i.value) ?: return@Row; val cut = bigCut()
        Ahead(app, remember(l, i.value) { listOf(1, 2, -1, 3, 4).mapNotNull { l.getOrNull(i.value + it) } }, cut)
        val a = art(app, g, cut); val fav = app.liked(g)
        Shell(g.console, Modifier.weight(.93f).fillMaxHeight(), k = g.uri, under = hazy(g, a, .28f, .5f)) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 16.dp)) { val wide = maxWidth; val tall = maxHeight
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) { Case(app, g, tall - 140.dp, wide - 30.dp, cut = cut, on = { true }) }
                    // En la lista los nombres largos se cortan: aquí tiene que caber entero.
                    Fit(g.title, Modifier.padding(top = 8.dp).heightIn(max = 48.dp), 21.sp, 15.sp, lines = 3, align = TextAlign.Center)
                    Row(Modifier.padding(top = 5.dp, bottom = 10.dp)) { val p = app.playedOf(g); if (g.remote) Fact("cloud", cloudy(app, g), 16.sp) else Fact("clock", p?.let(::since) ?: "Sin jugar", 16.sp) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Go(app, g, 44.dp); Button(app, "fav", "", "heart", tint = if (fav) HEART else null, full = fav, h = 44.dp) }
                }
            }
        }
    }
}

/** De un juego de la nube, cuántas versiones hay para elegir; si solo hay una, lo que ocupa. */
private fun cloudy(app: App, g: Game) = app.versionCount(g).let { n -> if (n > 1 && app.turn(g) < 0) "$n versiones" else app.cloudSize(g)?.let(::size) ?: "En la nube" }

/** El botón principal de un juego: jugar o, si está en la nube, descargarlo. */
@Composable private fun Go(app: App, g: Game, h: Dp = 48.dp) { val on = app.turn(g) >= 0; Button(app, "play", if (!g.remote) "Jugar" else if (on) "Cancelar" else "Descargar", if (!g.remote) "play" else if (on) "stop" else "down", true, full = !g.remote || on, h = h) }

// ---- La ficha de un juego ----

@Composable internal fun Card(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val g = app.game ?: return@BoxWithConstraints; val c = consoleOf(g); val cut = bigCut(); val a = art(app, g, cut); val fav = app.liked(g); val q = app.turn(g)
    val left = maxWidth * .39f; val tall = maxHeight - 90.dp
    Shell(c.id, Modifier.fillMaxSize(), under = hazy(g, a, .28f, .5f)) {
        Toy(c.id, Modifier.align(Alignment.TopEnd).offset(34.dp, (-20).dp).size(400.dp, 300.dp).alpha(.16f), shade = 0f)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color(0x38000000), .55f to Color(0x6B000000))))
        // Al entrar, la caja se gira hacia uno.
        val t = remember { Animatable(0f) }; LaunchedEffect(Unit) { t.animateTo(1f, spring(1f, 260f, .003f)) }
        Box(Modifier.padding(start = 16.dp, top = 20.dp).size(left, tall).graphicsLayer { rotationY = (1 - t.value) * -34; translationX = (1 - t.value) * -22.dp.toPx(); cameraDistance = 12f }, Alignment.Center) {
            Case(app, g, tall - 12.dp, left - 14.dp, cut = cut, deep = true, filled = if (g.remote) ({ if (app.turn(g) == 0) app.cloud.progress else 0f }) else null)
        }
        Column(Modifier.padding(start = left + 36.dp, end = 20.dp, top = 20.dp).fillMaxWidth().height(tall), Arrangement.Center) {
            val busy = q >= 0
            Fit(g.title, Modifier.heightIn(max = if (busy) 72.dp else 100.dp), 36.sp, 19.sp, lines = 3)
            Row(Modifier.padding(top = 10.dp).height(36.dp).drawBehind { val r = CornerRadius(size.height / 2); drawRoundRect(Color(0x66000000), Offset(0f, 2.dp.toPx()), size, r); drawRoundRect(Brush.verticalGradient(listOf(mix(Color(c.color), Color.White, .2f), Color(c.color))), cornerRadius = r); val k = 1.dp.toPx(); drawRoundRect(Color(0x4DFFFFFF), Offset(k / 2, k / 2), Size(size.width - k, size.height - k), r, Stroke(k)) }.padding(start = 6.dp, end = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Toy(c.id, Modifier.size(42.dp, 32.dp), 8); T(c.name, size = 18.sp, w = FontWeight.Bold, c = Color.White)
            }
            Row(Modifier.padding(top = if (busy) 10.dp else 16.dp).fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                val p = app.playedOf(g); val n = app.versionCount(g)
                if (g.remote) { Datum("cloud", "Está en", "la nube", 1f); if (n > 1 && !busy) Datum("cards", "Para elegir", "$n versiones", 1f) else Datum("chip", "Ocupa", app.cloudSize(g)?.let(::size) ?: "—", 1f) }
                else { Datum("clock", "Jugado", p?.let(::since) ?: "nunca", 1.06f); p?.let { spent(it.ms) }?.let { Datum("play", "Tiempo", it, 1.06f, true) } ?: Datum("play", "Partidas", "${p?.times ?: 0}", 1.06f, true); weigh(app, g)?.let { Datum("chip", "Ocupa", it, .88f) } }
            }
            // De un juego de la nube con varias versiones no se sabe aún cuál será.
            if (!busy && (!g.remote || app.versionCount(g) == 1)) remember(g.uri) { origin(g) }?.let { Box(Modifier.padding(top = 12.dp)) { Fact("talk", it, 17.sp) } }
            if (q == 0) {
                Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0x73000000)).drawBehind { val v = app.cloud.progress; drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF8FF0AA), Color(0xFF3FB565))), size = Size(size.width * v, size.height), cornerRadius = CornerRadius(6.dp.toPx())) })
                Row(Modifier.padding(top = 5.dp), Arrangement.spacedBy(8.dp)) { val all = app.cloudSize(g) ?: 0; T("${(app.cloud.progress * 100).toInt()} %", Modifier.widthIn(min = 48.dp), 17.sp, FontWeight.Bold, Color.White, shade = true); T("${app.doing(g)} • ${size(all)}", size = 17.sp, c = Color.White, shade = true) }
            } else if (q > 0) Box(Modifier.padding(top = 12.dp)) { Fact("clock", "Espera su turno: es el ${q + 1}º", 17.sp) }
        }
        Row(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 17.dp), Arrangement.spacedBy(10.dp)) {
            // Con el de versiones no caben todos con su nombre: el corazón y la imagen se entienden solos.
            val more = app.choosy(g)
            Go(app, g); if (more) Button(app, "versions", "Versiones", "cards"); Button(app, "fav", if (more) "" else "Favorito", "heart", tint = if (fav) HEART else null, full = fav); Button(app, "cover", if (more) "" else "Carátula", "image"); Button(app, "lists", "", "list")
            if (app.cloud.canDrop(g.uri)) Button(app, "drop", "", "trash")
        }
    }
}
/** Lo que ocupa un juego que está en la consola. Se mira aparte, y otra vez si llega o se quita alguno de sus discos. */
@Composable private fun weigh(app: App, g: Game): String? { var n by remember(g.uri) { mutableStateOf<Long?>(null) }; LaunchedEffect(g.uri, app.copies(g)) { n = app.weightOf(g) }; return n?.takeIf { it > 0 }?.let(::size) }

@Composable private fun RowScope.Datum(icon: String, a: String, b: String, part: Float, full: Boolean = false) = Column(Modifier.weight(part).clip(RoundedCornerShape(13.dp)).background(Color(0x5C000000)).padding(start = 9.dp, end = 6.dp, top = 9.dp, bottom = 10.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, Color(0xD6FFFFFF), 16.dp, full = full); T(a, size = 15.sp, c = Color(0xD6FFFFFF)) }
    Fit(b, Modifier.padding(top = 4.dp), 18.5.sp, 13.sp, italic = false, shade = false)
}

// ---- Favoritos ----

@Composable internal fun Hearts(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val unit = LocalDensity.current; val cs = app.favTabs; val games = app.favShown(); val n = app.columns
    if (games.isEmpty()) return@BoxWithConstraints NoHearts(Modifier.align(Alignment.Center))
    Column(Modifier.fillMaxSize()) {
        if (cs.size > 1) Filters(app, cs)
        val space = this@BoxWithConstraints.maxHeight - if (cs.size > 1) 50.dp else 0.dp; val rows = (space / 142.dp).roundToInt().coerceAtLeast(2); val h = space / rows; val px = with(unit) { h.roundToPx() }
        Melt(app.favTab, Modifier.fillMaxWidth().weight(1f)) { key(app.favTab) { val st = rememberLazyGridState(); val at by remember(games, n) { derivedStateOf { games.place(app.gameOf(app.sel)).let { if (it < 0) -1 else it / n } } }
        Follow(at, rows, (games.size + n - 1) / n, st, n, px)
        val row = at.coerceAtLeast(0); Ahead(app, remember(games, row, n) { ((row + 2) * n until (row + 4) * n).plus((row - 2) * n until (row - 1) * n).mapNotNull(games::getOrNull) }, app.coverCut)
        Column { LazyVerticalGrid(GridCells.Fixed(n), Modifier.fillMaxSize(), st) {
            items(games, key = { it.uri }) { g ->
                val c = consoleOf(g)
                Column(Modifier.height(h).tap(app, gid(g)).padding(horizontal = 5.dp, vertical = 4.dp)) {
                    Stand(app, g, Modifier.fillMaxWidth().weight(1f).spot(app, gid(g), 14.dp, tap = false), h - 60.dp, 150.dp, 14.dp, 14.dp)
                    T(g.title, Modifier.padding(start = 5.dp, top = 5.dp), 17.sp, FontWeight.Bold)
                    Row(Modifier.padding(start = 5.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(vivid(c.color))); T(c.name, size = 16.sp, c = l.mut) }
                }
            }
        } } } }
    }
}

/** Los favoritos, las listas del usuario y un filtro por consola, cada uno con su foto. */
@Composable private fun Filters(app: App, cs: List<String>) {
    val l = LocalLook.current; val st = rememberScrollState(); val ends = remember { HashMap<String, Pair<Int, Int>>() }; val now = if (app.sel.startsWith("f:")) app.sel else "f:" + app.favTab
    LaunchedEffect(now) { ends[now]?.let { (x, w) -> st.animateScrollTo((x + w / 2 - st.viewportSize / 2).coerceAtLeast(0), GLIDE_PX) } }
    Row(Modifier.fillMaxWidth().height(50.dp).horizontalScroll(st).padding(start = 5.dp, end = 5.dp, top = 4.dp, bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
        cs.forEach { k ->
            val c = CONSOLES.find { it.id == k }; val on = k == app.favTab; val own = k.startsWith("#")
            val lit = key(k) { animateFloatAsState(if (on) 1f else 0f, GLIDE, label = "filtro") }
            Row(Modifier.fillMaxHeight().spot(app, "f:$k", 19.dp).onGloballyPositioned { ends["f:$k"] = it.positionInParent().x.roundToInt() to it.size.width }.card(19.dp).drawBehind { if (lit.value > 0) drawRoundRect(l.fg, cornerRadius = CornerRadius(19.dp.toPx()), alpha = lit.value) }.padding(start = if (c == null) 14.dp else 8.dp, end = 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
                if (c != null) Toy(c.id, Modifier.size(36.dp, 27.dp), 8)
                val ink = { mix(l.fg, l.bg, flip(lit.value)) }
                if (c == null) Icon(if (own) "list" else "heart", ink, 18.dp, full = !own)
                T(c?.short?.let { s -> if (s.length < 5) s else c.name } ?: if (own) k.drop(1) else "Favoritos", size = 17.sp, w = FontWeight.Bold, by = ink)
                if (c == null) T(number(if (own) app.listSize(k.drop(1)) else app.favourites().size), size = 17.sp, w = FontWeight.Bold, by = { mix(l.mut, mix(l.fg, l.bg, .7f), flip(lit.value)) })
            }
        }
    }
}
@Composable private fun NoHearts(m: Modifier) = Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
    val l = LocalLook.current
    // Cinco huecos esperando en una balda.
    Canvas(Modifier.size(360.dp, 126.dp)) {
        val u = 1.dp.toPx(); val dash = Stroke(2.5f * u, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7 * u, 5 * u)))
        for (i in 0..4) drawRoundRect(l.mut.copy(alpha = .6f), Offset((30 + i * 63) * u, 38 * u), Size(50 * u, 76 * u), CornerRadius(5 * u), dash)
        drawRect(l.top, Offset(0f, 117 * u), Size(size.width, 9 * u)); drawRect(l.mut.copy(alpha = .35f), Offset(0f, 117 * u), Size(size.width, 1.5f * u))
    }
    Icon("heart", HEART, 46.dp, Modifier.offset(y = (-74).dp), full = true)
    Column(Modifier.offset(y = (-26).dp), horizontalAlignment = Alignment.CenterHorizontally) {
        T("Aún no tienes favoritos", size = 29.sp, w = FontWeight.Black, italic = true)
        T("Pulsa Y sobre cualquier juego y aparecerá aquí.", Modifier.padding(top = 8.dp), 18.sp, c = l.mut)
        T("Con «Listas», en un juego, puedes hacer las tuyas.", Modifier.padding(top = 2.dp), 18.sp, c = l.mut)
    }
}

// ---- Apps ----

@Composable internal fun Icons(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = app.shownApps(); val look = LocalLook.current; val unit = LocalDensity.current; val n = app.appColumns
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.height(46.dp).padding(start = 9.dp, end = 5.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) {
            T(if (l.size == 1) "1 app" else "${l.size} apps", Modifier.weight(1f), 20.sp, FontWeight.Bold, italic = true)
            listOf(Triple("appsort", "list", app.option("apps") == 1), Triple("apphid", "eye", app.option("hidden") == 1)).forEach { (id, icon, on) ->
                val c = if (on) Color.White else look.fg; val a = look.accent
                Row(Modifier.height(38.dp).spot(app, id, 19.dp).then(if (on) Modifier.clip(RoundedCornerShape(19.dp)).background(Brush.verticalGradient(listOf(mix(a, Color.White, .16f), a))) else Modifier.card(19.dp)).padding(horizontal = 14.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
                    Icon(icon, c, 18.dp); T(if (id == "appsort") (if (on) "Recientes" else "A – Z") else if (on) "Todas" else "Sin ocultas", size = 17.sp, w = FontWeight.Bold, c = c)
                }
            }
        }
        val space = this@BoxWithConstraints.maxHeight - 50.dp; val rows = (space / 139.dp).roundToInt().coerceAtLeast(2); val h = space / rows; val px = with(unit) { h.roundToPx() }
        val st = rememberLazyGridState(); val i = l.indexOfFirst { it.id == app.sel }
        Follow(if (i < 0) -1 else i / n, rows, (l.size + n - 1) / n, st, n, px)
        LazyVerticalGrid(GridCells.Fixed(n), Modifier.padding(top = 4.dp).fillMaxSize(), st) {
            items(l, key = { it.id }) { a ->
                val on by remember(a.id) { derivedStateOf { app.sel == a.id } }; val lit = animateFloatAsState(if (on) 1f else 0f, GLIDE, label = "app")
                Column(Modifier.height(h).padding(4.dp).spot(app, a.id, 18.dp, 0.dp).drawBehind { if (lit.value > 0) drawRoundRect(look.fg.copy(alpha = .09f * lit.value), cornerRadius = CornerRadius(18.dp.toPx())) }.alpha(if (a.id in app.hidden) .45f else 1f), Arrangement.spacedBy(9.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                    Logo(a, 74.dp, Modifier.graphicsLayer { scaleX = 1 + .07f * lit.value; scaleY = scaleX })
                    T(a.name, Modifier.padding(horizontal = 6.dp), 17.sp, FontWeight.Medium, align = TextAlign.Center)
                }
            }
        }
    }
}

/** El icono de una app, con su sombra. */
@Composable private fun Logo(a: AppItem, size: Dp, m: Modifier = Modifier) { val dim = if (LocalLook.current.fg == Ink) .22f else .45f; Image(a.icon, null, m.size(size).drawBehind {
    val s = this.size.width; drawImage(Shade.soft, dstOffset = androidx.compose.ui.unit.IntOffset((-s * .26f).toInt(), (-s * .2f).toInt()), dstSize = androidx.compose.ui.unit.IntSize((s * 1.52f).toInt(), (s * 1.52f).toInt()), alpha = dim)
}) }

@Composable internal fun IconMenu(app: App) {
    val a = app.app ?: return; val l = LocalLook.current; val off = a.id in app.hidden
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
        Column(Modifier.width(200.dp), Arrangement.spacedBy(14.dp), Alignment.CenterHorizontally) { Logo(a, 116.dp); T(a.name, size = 26.sp, w = FontWeight.Bold, lines = 2, align = TextAlign.Center); if (off) T("No sale en Apps", size = 18.sp, c = l.mut) }
        Column(Modifier.weight(1f), Arrangement.spacedBy(7.dp)) {
            val grey = Color(0xFF6A7184)
            Strip(app, "aopen", "play", "Abrir", "", grey); Strip(app, "ahide", "eye", if (off) "Volver a mostrar" else "Ocultar", "", grey); Strip(app, "ainfo", "info", "Información de la app", "", grey)
            if (!a.system) Strip(app, "adel", "trash", "Desinstalar", "", grey)
        }
    }
}

// ---- Ajustes ----

private val HUES = listOf(0xFF3D7DE0, 0xFFD2453D, 0xFF2A9FB5, 0xFFCF4F8F, 0xFF7A55D6, 0xFFD98324, 0xFF2E9463, 0xFF6A7184).map(::Color)
private val SECTION_ICONS = listOf("pad", "games", "cloud", "image", "contrast", "list", "box", "info")

/** Los apartados a la izquierda, cada uno con su color, y sus líneas a la derecha. Todo a la vista. */
@Composable internal fun Tuning(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val unit = LocalDensity.current; val h = minOf(maxHeight / SECTIONS.size, 56.dp); val px = with(unit) { h.roundToPx() }.toFloat(); val now = app.section; val c = HUES[now % HUES.size]
    val side = if (LocalGrowth.current > 0 && maxWidth > 700.dp) 232.dp else 212.dp
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(14.dp)) {
        val lit = animateFloatAsState(if (remember { derivedStateOf { app.sel.startsWith("n:") } }.value) 1f else 0f, GLIDE, label = "aquí"); val at = chasing({ app.section.toFloat() }); val hue = animateColorAsState(c, tween(170), label = "apartado")
        val way = remember { Way() }; val dir = remember(now) { way.go(now, null) }
        Column(Modifier.width(side).drawBehind { mark(l, hue.value, lit.value, at.value * px, px, 13.dp.toPx()) }) {
            SECTIONS.forEachIndexed { n, (title, _) ->
                val away = remember { derivedStateOf { (at.value - n).coerceIn(-1f, 1f) } }; val tone = remember { Tone() }
                Row(Modifier.fillMaxWidth().height(h).tap(app, "n:$n").toned(tone, 3.dp) { away.value }.padding(start = 11.dp, end = 8.dp), Arrangement.spacedBy(11.dp), Alignment.CenterVertically) {
                    Tile(HUES[n % HUES.size], 34.dp, 10.dp) { Icon(SECTION_ICONS.getOrElse(n) { "tune" }, Color.White, 20.dp) }
                    T(title, size = 19.sp, w = FontWeight.Medium, by = tone.ink({ l.mut }, { mix(l.fg, l.bg, flip(lit.value)) }))
                }
            }
        }
        Melt(now, Modifier.weight(1f).align(Alignment.Top), move = { Offset(0f, dir * 14.dp.toPx()) }, away = { Offset(0f, -dir * 9.dp.toPx()) }) { key(now) { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(7.dp)) { SECTIONS[now].second.forEach { id -> key(id) { Row1(app, id, c) } } } } }
    }
}

/** Una línea de los ajustes. */
@Composable private fun Row1(app: App, id: String, c: Color) = when (id) {
    "sethome" -> Strip(app, id, "home", "Pantalla principal", if (app.device.isHome) "Se abre al encender" else "Abre Android al encender", c, switch = app.device.isHome)
    "quick" -> Strip(app, id, "tune", "Ajustes rápidos", "Wifi, volumen y brillo", c)
    "sys" -> Strip(app, id, "phone", "Ajustes de Android", "Cuentas, memoria…", c)
    "folder" -> Strip(app, id, "folder", "Carpeta de juegos", app.folder?.let { android.net.Uri.decode(it).substringAfterLast(':').ifEmpty { "Toda la memoria" } } ?: "Sin elegir", c)
    "rescan" -> Strip(app, id, "refresh", "Buscar juegos nuevos", if (app.scanning) "Buscando…" else count(app.titles.size), c)
    "covers" -> Strip(app, id, "refresh", "Buscar las que faltan", app.covers.trouble.ifEmpty { if (app.covers.left > 0) "Quedan ${number(app.covers.left)}" else "${number(app.covers.got)} de ${number(app.games.size)}" }, c)
    "cloud" -> Strip(app, id, "cloud", "Telegram", app.cloud.group?.name ?: "Sin conectar", c, dot = app.cloud.group != null)
    "loads" -> Strip(app, id, "down", "Descargas", if (app.loads.isEmpty()) "Ninguna en marcha" else count(app.loads.size), c, dot = app.cloud.queue.isNotEmpty() && !app.cloud.paused)
    "emus" -> Strip(app, id, "pad", "Emuladores", if (app.updates.isNotEmpty()) "Hay novedades" else app.missingCores().size.let { if (it == 0) "Todos instalados" else if (it == 1) "Falta 1 por instalar" else "Faltan $it por instalar" }, c, dot = app.updates.isEmpty() && app.missingCores().isEmpty())
    "update" -> Strip(app, id, "down", "Versión de Inmedroid", app.release?.let { "Hay una nueva: la ${it.name}" } ?: app.version, c)
    "copy" -> Strip(app, id, "box", "Copia de seguridad", "Partidas, ajustes y favoritos", c)
    "check" -> Strip(app, id, "check", "Comprobar mi consola", app.checkup.list.let { l -> if (l == null) "Dice qué falla" else l.count { it.level > 0 }.let { if (it == 0) "Todo bien" else if (it == 1) "1 aviso" else "$it avisos" } }, c, dot = app.checkup.list?.none { it.level > 0 } == true)
    "room" -> Strip(app, id, "disk", "Espacio ocupado", app.space?.let { "Quedan " + size(it.free) } ?: "Qué ocupa cada cosa", c)
    "credits" -> Strip(app, id, "info", "Créditos", "Autores y licencias", c)
    else -> SETTINGS.first { "s:" + it.id == id }.let { s ->
        val v = app.option(s.id)
        Strip(app, id, SETTING_ICONS.getValue(s.id), s.title, s.options[v], c, switch = if (s.options[0] == "Sí") v == 0 else null, of = if (s.options[0] == "Sí") 0 else s.options.size, at = v, chip = if (s.id == "accent" && v > 0) LocalLook.current.accent else null)
    }
}

/** Una tarjeta de ajustes: a la derecha lleva un interruptor, tantos puntos como opciones o una flecha. */
@Composable private fun Strip(app: App, id: String, icon: String, a: String, b: String, c: Color, switch: Boolean? = null, of: Int = 0, at: Int = 0, dot: Boolean = false, chip: Color? = null) {
    val l = LocalLook.current
    Row(Modifier.fillMaxWidth().height(60.dp).spot(app, id, 16.dp).card().padding(start = 12.dp, end = 15.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) {
        Tile(c, 38.dp, 12.dp) { Icon(icon, Color.White, 21.dp) }
        Column(Modifier.weight(1f)) {
            T(a, size = 18.sp, w = FontWeight.Bold)
            if (b.isNotEmpty()) Row(Modifier.padding(top = 2.dp), Arrangement.spacedBy(7.dp), Alignment.CenterVertically) {
                if (dot) Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(GREEN)); if (chip != null) Box(Modifier.size(15.dp).clip(RoundedCornerShape(5.dp)).background(chip))
                T(b, size = 16.sp, c = l.mut)
            }
        }
        if (switch != null) Switch(switch) else if (of > 0) Dots(of, at, mix(c, l.fg, .25f)) else Icon("next", l.mut, 18.dp)
    }
}

@Composable private fun Switch(on: Boolean) {
    val l = LocalLook.current; val way = animateFloatAsState(if (on) 1f else 0f, GLIDE, label = "interruptor")
    Canvas(Modifier.size(50.dp, 29.dp)) {
        val t = way.value; val u = 1.dp.toPx(); drawRoundRect(mix(l.mut.copy(alpha = l.mut.alpha * .42f), Color(0xFF3FAE60), t), cornerRadius = CornerRadius(15 * u))
        val x = Offset((14.5f + 21 * t) * u, 14.5f * u); drawCircle(Color(0x59000000), 11.5f * u, x + Offset(0f, 2 * u)); drawCircle(Brush.verticalGradient(listOf(Color.White, Color(0xFFD5D6DB)), 3 * u, 26 * u), 11.5f * u, x)
    }
}

/** Un punto por opción; el de la elegida es más largo, y al cambiar uno se encoge mientras el otro se estira. */
@Composable private fun Dots(n: Int, at: Int, c: Color) {
    val l = LocalLook.current; val now by rememberUpdatedState(at); val lit = List(n) { i -> key(i) { chasing({ if (now == i) 1f else 0f }) } }
    Canvas(Modifier.size((13 * n + 7).dp, 8.dp)) { val u = 1.dp.toPx(); var x = 0f; lit.forEach { val f = it.value; val w = (8 + 12 * f) * u; drawRoundRect(mix(l.mut.copy(alpha = l.mut.alpha * .45f), c, f.coerceIn(0f, 1f)), Offset(x, 0f), Size(w, 8 * u), CornerRadius(4 * u)); x += w + 5 * u } }
}

// ---- Buscar ----

@Composable internal fun Seek(app: App) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val r = app.results(); val left = maxWidth * .55f
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().height(46.dp).card(15.dp).padding(horizontal = 15.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Icon(if (app.label == null) "search" else "list", l.mut, 22.dp)
            if (app.query.isEmpty()) T(if (app.label != null) "Escribe el nombre de la lista" else if (app.naming) "Escribe el nombre, mejor en inglés" else "Escribe el nombre de un juego", size = 18.sp, c = l.mut) else Row(verticalAlignment = Alignment.CenterVertically) { T(app.query.replace(' ', '\u00A0'), size = 20.sp, w = FontWeight.Bold); Box(Modifier.padding(start = 2.dp).size(2.5.dp, 24.dp).background(l.fg)) }
        }
        Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(14.dp)) {
            Column(Modifier.width(left).fillMaxHeight(), Arrangement.spacedBy(5.dp)) {
                app.keyboard.forEach { row -> Row(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) { row.forEach { k -> Letterkey(app, "k:$k", k) }; repeat(app.keyColumns - row.size) { Spacer(Modifier.weight(1f)) } } }
                Row(Modifier.weight(1f), Arrangement.spacedBy(5.dp)) { Letterkey(app, "k: ", "Espacio"); Letterkey(app, "k:del", "Borrar") }
            }
            if (app.label != null) Box(Modifier.weight(1f)) { Button(app, "ls:save", "Guardar", "check") }
            else if (app.naming) Column(Modifier.weight(1f)) { app.found.forEachIndexed { i, c -> Column(Modifier.fillMaxWidth().spot(app, "x:$i", 10.dp, 1.dp).padding(8.dp, 5.dp)) { T(bare(c.name).replace(" _ ", " & "), size = 17.sp, w = FontWeight.Medium); T(edition(c.name), size = 15.sp, c = l.mut) } } }
            else if (r.isEmpty()) Column(Modifier.weight(1f).fillMaxHeight()) {
                T(if (app.query.isBlank()) "Busca en todas tus consolas a la vez." else if (app.sought != app.query) "" else app.missing(), Modifier.padding(8.dp), 18.sp, c = l.mut, lines = 5)
                if (app.query.isBlank()) listOf("nes", "snes", "gba", "ps1", "md", "psp").chunked(3).forEach { row -> Row(Modifier.padding(horizontal = 6.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) { row.forEach { Toy(it, Modifier.weight(1f).height(62.dp).alpha(.75f), 2) } } }
            } else {
                val st = rememberLazyListState(); val tall = if (LocalGrowth.current > 0f) 78.dp else 66.dp; val px = with(LocalDensity.current) { tall.roundToPx() }
                key(r) { val at by remember { derivedStateOf { app.gameOf(app.sel)?.let(r::indexOf) ?: -1 } }; LaunchedEffect(Unit) { st.scrollToItem((at - 1).coerceAtLeast(0)) }; chasing({ (at - 1).coerceAtLeast(0).toFloat() }, LEAP) { st.put(it, px) } }
                // El nombre, en dos líneas si hace falta: muchos solo cambian en la última palabra.
                LazyColumn(Modifier.weight(1f).fillMaxHeight(), st) { items(r, key = { it.uri }) { g -> val c = consoleOf(g)
                    Row(Modifier.fillMaxWidth().height(tall).spot(app, gid(g), 11.dp, 0.dp).padding(start = 6.dp, end = 8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        Box(Modifier.width(44.dp), Alignment.Center) { Case(app, g, 46.dp, 44.dp, cut = 4) }
                        Column(Modifier.weight(1f)) { T(g.title, size = 16.sp, w = FontWeight.Medium, lines = 2); Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(vivid(c.color))); T(c.name, Modifier.weight(1f, false), 15.sp, c = l.mut); if (g.remote) Icon("cloud", l.mut, 16.dp) } }
                    }
                } }
            }
        }
    }
}

@Composable private fun RowScope.Letterkey(app: App, id: String, t: String) {
    val l = LocalLook.current
    Box(Modifier.weight(1f).fillMaxHeight().spot(app, id, 9.dp, 1.dp).card(9.dp), Alignment.Center) { T(t, size = if (t.length > 1) 17.sp else 19.sp, w = FontWeight.Bold, c = l.fg) }
}

// ---- Panel rápido ----

@Composable internal fun Fast(app: App) {
    val open = app.screen == Screen.QUICK; val t = animateFloatAsState(if (open) 1f else 0f, spring(1f, 900f, .004f), label = "panel"); val there by remember { derivedStateOf { t.value > 0 } }; if (!open && !there) return
    val l = LocalLook.current; val d = app.device; val hue = LocalHue.current; val zone = remember { Zone() }; val look = app.option("look")
    Box(Modifier.fillMaxSize().then(if (open) Modifier.clickable(remember { MutableInteractionSource() }, null) { app.closeQuick() } else Modifier)) {
        Box(Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 12.dp).width(560.dp).onGloballyPositioned { zone.outside = it }) {
            CompositionLocalProvider(LocalZone provides zone) {
                Column(Modifier.graphicsLayer { alpha = t.value; translationY = (t.value - 1) * 24.dp.toPx() }.onGloballyPositioned { zone.inside = it }.fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) {}.drawBehind {
                    val q = CornerRadius(28.dp.toPx()); val k = 1.dp.toPx(); val top = if (look == 1) Color.White else mix(if (look == 2) Color.Black else l.top, hue.value, if (look == 2) .5f else .09f); val low = if (look == 1) Color.White else if (look == 2) mix(Color.Black, hue.value, .34f) else l.card
                    drawImage(Shade.soft, dstOffset = androidx.compose.ui.unit.IntOffset((-size.width * .3f).toInt(), (-size.height * .27f).toInt()), dstSize = androidx.compose.ui.unit.IntSize((size.width * 1.6f).toInt(), (size.height * 1.6f).toInt()), alpha = .6f)
                    drawRoundRect(Brush.verticalGradient(listOf(top, low)), cornerRadius = q); drawRoundRect(Brush.verticalGradient(0f to Color(0x40FFFFFF), .3f to l.line), Offset(k / 2, k / 2), Size(size.width - k, size.height - k), q, style = Stroke(k))
                }.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp), Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.padding(horizontal = 6.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) { T("Ajustes rápidos", Modifier.weight(1f), 21.sp, FontWeight.Bold, italic = true); Icon("chip", l.mut, 18.dp); T(d.free, size = 16.sp, w = FontWeight.Bold) }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (app.cloudy) Knob(app, "show", "Juegos", SHOWS[app.show], app.show != 0) { Icon("cloud", it, 24.dp) }
                        Knob(app, "lang", "Idioma", if (app.spanish) "Solo en español" else "Todos", app.spanish) { Icon("talk", it, 22.dp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Knob(app, "q:wifi", "Wifi", d.netText, d.net == Net.WIFI) { WifiIcon(d.net, d.bars, d.online, it, 24.dp) }
                        Knob(app, "q:bt", "Bluetooth", if (d.bluetooth) "Encendido" else "Apagado", d.bluetooth) { Icon("bt", it, 22.dp) }
                    }
                    Dial(app, "q:vol", if (d.volume > 0) "volume" else "mute", "Volumen", d.volume, d::changeVolume); Dial(app, "q:bri", "sun", "Brillo", d.brightness, app::dim)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Knob(app, "q:air", "Modo avión", if (d.airplane) "Encendido" else "Apagado", d.airplane) { Icon("plane", it, 22.dp) }
                        Knob(app, "sys", "Android", "Todos los ajustes", false) { Icon("tune", it, 22.dp) }
                    }
                }
            }
        }
    }
}

/** El fondo de una pieza del panel rápido: de color si está encendida. */
@Composable private fun Modifier.pad(on: Boolean): Modifier { val l = LocalLook.current; val a = l.accent; return clip(RoundedCornerShape(18.dp)).background(if (on) Brush.verticalGradient(listOf(mix(a, Color.White, .16f), a)) else androidx.compose.ui.graphics.SolidColor(l.mut.copy(alpha = l.mut.alpha * .17f))).drawBehind { drawRect(Color(if (on) 0x66FFFFFF else 0x1AFFFFFF), Offset(12.dp.toPx(), 0f), Size(size.width - 24.dp.toPx(), 1.dp.toPx())) } }

@Composable private fun RowScope.Knob(app: App, id: String, a: String, b: String, on: Boolean, icon: @Composable (Color) -> Unit) {
    val l = LocalLook.current
    Row(Modifier.weight(1f).height(68.dp).spot(app, id, 18.dp, quick = true).pad(on).padding(horizontal = 14.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) {
        Tile(if (on) Color.White else Color(0xFF6A7184), 42.dp, 21.dp) { icon(if (on) l.accent else Color.White) }
        Column { T(a, size = 18.sp, w = FontWeight.Bold, c = if (on) Color.White else l.fg); T(b, size = 16.sp, c = if (on) Color(0xE6FFFFFF) else l.mut) }
    }
}

@Composable private fun Dial(app: App, id: String, icon: String, name: String, v: Float, change: (Float) -> Unit) {
    val l = LocalLook.current; val much = animateFloatAsState(v, GLIDE, label = "cuánto")
    Row(Modifier.fillMaxWidth().height(58.dp).spot(app, id, 18.dp, quick = true).pad(false).padding(horizontal = 14.dp), Arrangement.spacedBy(13.dp), Alignment.CenterVertically) {
        Icon(icon, l.fg, 24.dp); T(name, Modifier.width(86.dp), 18.sp, FontWeight.Bold)
        Canvas(Modifier.weight(1f).height(26.dp).pointerInput(id) {
            awaitEachGesture { val down = awaitFirstDown(); down.consume(); app.select(id); change(down.position.x / size.width); drag(down.id) { it.consume(); change(it.position.x / size.width) } }
        }) {
            val u = 1.dp.toPx(); val y = 5 * u; val h = 16 * u; val w = (size.width * much.value.coerceIn(0f, 1f)).coerceAtLeast(h); val q = CornerRadius(8 * u)
            drawRoundRect(l.mut.copy(alpha = l.mut.alpha * .32f), Offset(0f, y), Size(size.width, h), q)
            for (i in 1..9) drawRect(l.mut.copy(alpha = l.mut.alpha * .7f), Offset(size.width * i / 10 - u, size.height / 2 - 3 * u), Size(2 * u, 6 * u))
            drawRoundRect(Brush.verticalGradient(listOf(l.fg, mix(l.fg, l.bg, .22f)), y, y + h), Offset(0f, y), Size(w, h), q)
            val c = Offset((w - 7 * u).coerceAtLeast(13 * u), size.height / 2); drawCircle(Color(0x73000000), 13 * u, c + Offset(0f, 1.5f * u)); drawCircle(Brush.verticalGradient(listOf(Color.White, Color(0xFFCFD0D6))), 12.5f * u, c)
        }
        T("${(v * 100).toInt()}", Modifier.width(34.dp), 18.sp, FontWeight.Bold, align = TextAlign.End)
    }
}

// ---- Al azar ----

/** Rueda el dado y los juegos pasan deprisa hasta pararse en uno. */
@Composable internal fun Rolling(app: App, r: Roll) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val hue = LocalHue.current; val t = remember(r) { Animatable(0f) }; val jump = remember(r) { Animatable(0f) }; var n by remember(r) { mutableIntStateOf(5) }; var done by remember(r) { mutableStateOf(false) }
    LaunchedEffect(r) { t.animateTo(1f, tween(ROLL_MS, easing = androidx.compose.animation.core.CubicBezierEasing(.12f, .75f, .15f, 1f))); done = true }
    LaunchedEffect(r) { jump.animateTo(1f, tween(900, easing = androidx.compose.animation.core.LinearEasing)) }
    LaunchedEffect(r) { repeat(7) { delay(110); n = (1..6).filter { x -> x != n }.random() } }
    val cell = 150.dp; val wide = maxWidth
    Column(Modifier.align(Alignment.Center).fillMaxWidth().height(348.dp).drawBehind { drawRect(mix(l.bg, hue.value, .07f)) }.clickable(remember { MutableInteractionSource() }, null) { app.endRoll() }, horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.padding(top = 18.dp).size(58.dp).graphicsLayer { val x = jump.value; val up = when { x < .35f -> x / .35f; x < .75f -> 1 - (x - .35f) / .4f; x < .86f -> (x - .75f) / .11f * .2f; else -> (1 - x) / .14f * .2f }; translationY = -34.dp.toPx() * up; rotationZ = 360 * (x / .75f).coerceAtMost(1f) }) { die(n) }
        Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(180.dp).clip(androidx.compose.ui.graphics.RectangleShape).drawBehind { val u = 1.dp.toPx(); val y = size.height - 12 * u; drawRect(Brush.verticalGradient(0f to l.fg.copy(alpha = .5f), .16f to l.fg.copy(alpha = .14f), 1f to Color(0x80000000), startY = y, endY = size.height), Offset(0f, y), Size(size.width, 12 * u)) }) {
            Row(Modifier.wrapContentWidth(Alignment.Start, true).graphicsLayer { translationX = (60.dp + (wide / 2 - cell * (r.stop + .5f) - 60.dp) * t.value).toPx() }.fillMaxHeight()) {
                r.games.forEachIndexed { i, g -> val won = i == r.stop; val a by animateFloatAsState(if (done && !won) .25f else 1f, tween(200), label = "resto"); val z by animateFloatAsState(if (done && won) 1.08f else 1f, tween(200), label = "elegido")
                    Box(Modifier.width(cell).fillMaxHeight().padding(bottom = 12.dp).graphicsLayer { alpha = a; scaleX = z; scaleY = z; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 1f) }, Alignment.BottomCenter) { Case(app, g, 150.dp, 136.dp, cut = app.coverCut, on = { true }) } }
            }
        }
        T(if (done) r.games[r.stop].title else "", Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp), 27.sp, FontWeight.Black, italic = true, align = TextAlign.Center)
    }
}
