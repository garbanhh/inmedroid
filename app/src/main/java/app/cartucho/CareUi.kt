package app.cartucho

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* Las pantallas de Ajustes → Mantenimiento. Son las mismas en los dos temas. */

/** Cómo se llama una consola donde hay poco sitio. */
internal fun nick(c: Console) = if (c.name.length > 11) c.folder else c.name

/** Una lista de líneas que avanza sola con lo marcado, que siempre se ve con algo por encima. */
@Composable internal fun Lines(app: App, ids: List<String>, m: Modifier, line: @Composable (Int) -> Unit) {
    val now by rememberUpdatedState(ids)
    fun top() = (now.indexOf(app.sel) - 1).coerceAtLeast(0)
    val st = rememberLazyListState(Snapshot.withoutReadObservation { top() })
    // Si entran líneas por arriba, la lista se quedaría enseñando las de antes.
    LaunchedEffect(ids) { snapshotFlow { top() }.collect { st.scrollToItem(it) } }
    LazyColumn(m.fillMaxWidth(), st) { items(ids.size, key = { ids[it] }) { line(it) } }
}

/** Una línea: un dibujo o la carátula de [g], dos renglones y algo a la derecha. */
@Composable internal fun Entry(app: App, id: String, icon: String, a: String, b: String, end: String = "", tint: Color = LocalLook.current.fg, g: Game? = null, lines: Int = 1, more: @Composable () -> Unit = {}) {
    val l = LocalLook.current
    Row(Modifier.item(app, id, scroll = false).fillMaxWidth().plate(l).padding(12.dp, 5.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        if (g == null) Icon(icon, tint, 20.dp) else Cover(app, g, Modifier.size(38.dp), 8.sp, tiny = true, bare = true)
        Column(Modifier.weight(1f)) { T(a, size = 15.sp, w = FontWeight.Bold); if (b.isNotEmpty()) T(b, size = 13.sp, c = l.mut, lines = lines); more() }
        if (end.isNotEmpty()) T(end, size = 14.sp, w = FontWeight.Bold)
    }
}

/** La copia de seguridad: guardarla, y las que hay para recuperar. */
@Composable internal fun CopyScreen(app: App) {
    val r = app.rescue; val l = LocalLook.current; val a = r.ask
    LaunchedEffect(r.ask, r.list) { app.fixSelection() }
    if (a != null) return Message("Aquí hay algo más nuevo", (if (a.count == 1) "Has seguido jugando a 1 juego" else "Has seguido jugando a ${a.count} juegos") + " después de hacer esta copia. Lo demás se recupera igual.\n\n¿Con qué partidas te quedas? Si eliges las de la copia, antes guardo otra con lo que hay ahora.",
        { Pill(app, "cp:theirs", "Las de la copia", true) }) { Pill(app, "cp:mine", "Las de la consola, más nuevas") }
    val list = r.list
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill(app, "cp:save", "Guardar copia", icon = "box"); Pill(app, "cp:file", "Buscar otra", true, icon = "folder")
        }
        if (r.busy.isNotEmpty()) Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            T("${r.busy}: ${(r.progress * 100).toInt()} %. No apagues la consola.", size = 14.sp, w = FontWeight.Bold); Bar(r.progress, Modifier.padding(top = 6.dp).fillMaxWidth())
        }
        if (list != null && list.isEmpty()) Steady { T(if (app.folder == null) "Primero elige tu carpeta de juegos, que es donde se guarda." else "Guarda en un solo archivo tus partidas, tus ajustes, tus favoritos y tus listas. Los juegos no van dentro.\n\nSe queda en tu carpeta de juegos, en «$BACKUPS». Si cambias de consola, pon ahí la tarjeta y recupérala desde esta pantalla.", Modifier.padding(8.dp), 16.sp, lines = 12) }
        else if (list != null) Lines(app, list.indices.map { "cp:$it" }, Modifier.weight(1f)) { i ->
            val c = list.getOrNull(i) ?: return@Lines; val h = c.head
            Entry(app, "cp:$i", if (h == null) "info" else "box", h?.let { Rescue.whenWas(it.at) } ?: c.name, if (h == null) "Está dañada y no se puede usar" else Rescue.inside(h) + if (h.device != android.os.Build.MODEL) " • de una ${h.device}" else "", if (c.size > 0) size(c.size) else "", if (h == null) WRONG else l.fg)
        }
    }
}

/** Lo que se está descargando, lo que espera y lo que no se ha podido traer. */
@Composable internal fun LoadScreen(app: App) {
    val c = app.cloud; val list = app.loads; val l = LocalLook.current
    LaunchedEffect(c.queue, c.failed) { app.fixSelection() }
    if (list.isEmpty()) return Message("No hay descargas", "Aquí verás lo que se está descargando de tu nube, cuánto falta y lo que espera su turno.\n\nPara traer un juego, ábrelo y pulsa «Descargar».") { Pill(app, "back", "Volver") }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (c.queue.isNotEmpty()) Pill(app, "dl:pause", if (c.paused) "Seguir" else "Pausar", icon = if (c.paused) "play" else "pause")
            Pill(app, "dl:all", "Quitar todas", true)
        }
        if (c.queue.isNotEmpty()) T(when {
            c.paused -> "En pausa"; !app.device.online -> "Sin internet: seguirá cuando vuelva"
            else -> "Faltan ${size(c.rest)}" + (c.wait(c.rest)?.let { " • " + span(it) } ?: "")
        }, Modifier.padding(horizontal = 8.dp), 14.sp, FontWeight.Bold)
        Lines(app, list.map { "dl:$it" }, Modifier.weight(1f)) { i ->
            val u = list.getOrNull(i) ?: return@Lines; val r = c.remotes[u] ?: return@Lines; val why = c.failed[u].takeIf { u !in c.queue }
            val name = remember(u, c.remotes) { app.loadName(u) }
            val short = nick(CONSOLES.first { it.id == r.game.console })
            if (why != null) Entry(app, "dl:$u", "alert", name, why, size(r.size), WRONG, lines = 3)
            else if (i > 0) Entry(app, "dl:$u", "clock", name, if (i == 1) "$short • la siguiente" else "$short • espera, la ${i + 1}ª", size(r.size), g = r.game)
            else Entry(app, "dl:$u", "down", name, listOfNotNull(c.phase.ifEmpty { "Esperando" }.takeIf { it != "Descargando" }, "${size((r.size * c.progress).toLong())} de ${size(r.size)}", c.wait((r.size * (1 - c.progress)).toLong())?.let(::span)).joinToString(" • "), "${(c.progress * 100).toInt()} %", g = r.game) {
                Bar(c.progress, Modifier.padding(top = 4.dp, bottom = 2.dp).fillMaxWidth())
            }
        }
    }
}

private val BLUE = Color(0xFF4D9BF5); private val PINK = Color(0xFFF0719B); private val VIOLET = Color(0xFF9A7BF0); private val TEAL = Color(0xFF35B5B0)

/** El espacio: una barra con lo de cada cosa y, debajo, de qué se puede hacer sitio. */
@Composable internal fun RoomScreen(app: App) {
    val r = app.room; val l = LocalLook.current
    LaunchedEffect(Unit) { r.look() }
    LaunchedEffect(r.page, r.games, r.tools) { app.fixSelection() }
    if (r.page == "games") {
        val list = r.games ?: return T("Mirando lo que ocupa cada juego…", Modifier.padding(8.dp), 16.sp)
        if (list.isEmpty()) return Message("Nada que quitar", "Aquí salen los juegos que has descargado de tu nube, de más a menos grandes.\n\nLos que has copiado tú no se pueden quitar desde la app: nunca toca lo que no ha descargado ella.") { Pill(app, "back", "Volver") }
        return Lines(app, list.map { "rm:g:" + it.first.uri }, Modifier.fillMaxSize()) { i ->
            val (g, n) = list.getOrNull(i) ?: return@Lines
            Entry(app, "rm:g:" + g.uri, "pad", g.title, nick(CONSOLES.first { it.id == g.console }) + " • " + ago(app.playedOf(g)), size(n), g = g)
        }
    }
    if (r.page == "cores") return Column(Modifier.fillMaxSize(), Arrangement.spacedBy(4.dp)) {
        if (r.spare > 0) Row { Pill(app, "rm:idle", "Quitar los que no usas (${size(r.spare)})", icon = "trash") }
        val list = r.tools
        Lines(app, list.map { "rm:c:" + it.core.lib }, Modifier.weight(1f)) { i ->
            val t = list.getOrNull(i) ?: return@Lines
            Entry(app, "rm:c:" + t.core.lib, "pad", t.consoles[0].emulator, t.consoles.joinToString(", ", transform = ::nick) + " • " + if (t.games == 0) "ningún juego" else count(t.games), size(t.bytes), if (t.games == 0) DOUBT else l.fg)
        }
    }
    val s = r.sizes; val at = app.space
    val parts = listOf(
        Part("games", "pad", "Juegos", r.games.let { if (it == null) "Mirando…" else if (it.isEmpty()) "Los has copiado tú" else "${it.size} ${if (it.size == 1) "descargado" else "descargados"} de la nube, ${size(it.sumOf { x -> x.second })}" }, s?.games, BLUE, true),
        Part("cores", "tune", "Emuladores", if (r.spare > 0) "${size(r.spare)} son de consolas sin juegos" else "Todos se usan", s?.cores, VIOLET, false),
        Part("covers", "image", "Carátulas", "Se vuelven a descargar solas", app.covers.bytes.takeIf { it >= 0 }, PINK, false),
        Part("saves", "disk", "Partidas", "Tuyas: no se quitan", s?.saves, FINE, false),
        Part("cloud", "cloud", "Nube", "La lista de tus juegos", s?.cloud, TEAL, false))
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(4.dp)) {
        if (at != null) Column(Modifier.padding(horizontal = 8.dp)) {
            T((if (at.card) "Tarjeta" else "Consola") + (if (at.free < 0) ": no se puede leer" else ": quedan ${size(at.free)} de ${size(at.total)}") + if (at.card) " • Consola: quedan ${size(at.inner)}" else "", size = 14.sp, w = FontWeight.Bold)
            if (at.total > 0) Row(Modifier.padding(top = 6.dp, bottom = 4.dp).fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(l.mut.copy(alpha = .35f))) {
                // La barra es de donde están los juegos. Con tarjeta, lo demás está en la otra memoria.
                val shown = parts.filter { (it.bytes ?: 0) > 0 && (it.card || !at.card) }.map { it.tint to it.bytes!! }; val used = shown.sumOf { it.second }
                val other = (at.total - at.free.coerceAtLeast(0) - used).coerceAtLeast(0)
                (shown + (l.mut to other) + (Color.Transparent to at.free.coerceAtLeast(0))).forEach { (c, n) -> if (n > at.total / 400) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(c)) }
            }
        }
        Lines(app, parts.map { "rm:" + it.id }, Modifier.weight(1f)) { i -> parts[i].let { Entry(app, "rm:" + it.id, it.icon, it.name, it.text, it.bytes?.let(::size) ?: "…", it.tint) } }
    }
}

/** El resultado del repaso: arriba lo que falla, con lo que hay que hacer, y debajo lo que está bien. */
@Composable internal fun CheckScreen(app: App) {
    val k = app.checkup; val list = k.list; val going = k.progress >= 0
    LaunchedEffect(Unit) { k.run() }
    LaunchedEffect(list) { app.fixSelection() }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill(app, "ck:again", if (going) "Repasando…" else "Comprobar otra vez", true, icon = "refresh")
            val n = list?.count { it.level > 0 }
            if (going && list == null) Bar(k.progress, Modifier.padding(horizontal = 10.dp).weight(1f))
            else if (n != null) Steady { T(if (n == 0) "Todo está bien" else if (n == 1) "Hay 1 cosa que mirar" else "Hay $n cosas que mirar", Modifier.padding(start = 8.dp).weight(1f), 16.sp, FontWeight.Bold) }
        }
        if (list != null) Lines(app, list.map { "ck:" + it.id }, Modifier.weight(1f)) { i ->
            val f = list.getOrNull(i) ?: return@Lines; val tint = when (f.level) { 0 -> FINE; 1 -> DOUBT; else -> WRONG }
            Entry(app, "ck:" + f.id, if (f.level == 0) "check" else "alert", f.title, f.text, tint = tint, lines = 3)
        }
    }
}

/** En qué listas del usuario está un juego. */
@Composable internal fun ListScreen(app: App) {
    val g = app.game ?: return; val l = LocalLook.current; val names = app.listNames
    LaunchedEffect(names) { app.fixSelection() }
    val ids = names.indices.map { "ls:$it" } + if (app.canList) listOf("ls:new") else emptyList()
    Lines(app, ids, Modifier.fillMaxSize()) { i ->
        val n = names.getOrNull(i) ?: return@Lines Entry(app, "ls:new", "plus", "Lista nueva", "Con el nombre que quieras")
        val on = app.inList(n, g); val k = app.listSize(n)
        Entry(app, "ls:$i", if (on) "check" else "list", n, if (on) (if (k > 1) "Está aquí, con ${k - 1} más" else "Está aquí") else if (k == 0) "Vacía" else count(k), tint = if (on) FINE else l.mut)
    }
}

private class Part(val id: String, val icon: String, val name: String, val text: String, val bytes: Long?, val tint: Color, val card: Boolean)

internal val WRONG = Color(0xFFE0565B)
internal val DOUBT = Color(0xFFE3A23A)
internal val FINE = Color(0xFF4CC26B)
