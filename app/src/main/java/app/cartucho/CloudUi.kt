package app.cartucho

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

internal fun number(n: Int) = "%,d".format(java.util.Locale.forLanguageTag("es"), n)

/** Conectar con Telegram y, una vez conectado, lo que hay en el grupo. */
@Composable internal fun CloudScreen(app: App) {
    val t = app.cloud
    // Con el grupo ya elegido la conexión va y viene sola, y eso no cambia lo que se ve.
    LaunchedEffect(if (t.group == null || t.asking) t.link else null, t.groups, t.group, t.hasKey) { app.cloudMoved() }
    LaunchedEffect(t.topics.isEmpty()) { app.fixSelection() }
    val note = if (t.note.isEmpty()) "" else "\n\n" + t.note
    val g = t.group
    when {
        app.folder == null -> Message("Juegos de Telegram", "Primero elige la carpeta donde se guardarán tus juegos.") { Pill(app, "folder", "Elegir carpeta"); Pill(app, "back", "Volver", true) }
        !t.hasKey -> Message("Juegos de Telegram", "Inmedroid puede traer los juegos que guardas en un grupo de Telegram. Hace falta una clave, que es gratis:\n\n1. En el ordenador entra en my.telegram.org con tu número y abre «API development tools».\n2. Rellena el nombre con Inmedroid y elige Android.\n3. Copia api_id y api_hash en un archivo llamado telegram.txt, dentro de tu carpeta de juegos.$note") {
            Pill(app, "tg:key", "Ya está"); Pill(app, "back", "Volver", true)
        }
        // Si la sesión se cerró desde el móvil, se vuelve a entrar sin perder el grupo ni su lista.
        g != null && !t.asking -> Connected(app, g)
        t.link == Telegram.Link.QR -> Code(app, t.qr)
        t.link == Telegram.Link.PASSWORD -> Message("Falta tu contraseña", "Tu cuenta tiene la verificación en dos pasos. Escribe la contraseña que pusiste en Telegram: va directa a Telegram y no se guarda." + (if (t.hint.isEmpty()) "" else "\n\nTu pista: ${t.hint}") + note) {
            Pill(app, "tg:pass", "Escribirla"); Pill(app, "back", "Volver", true)
        }
        t.link == Telegram.Link.LOST -> Message("No se ha podido conectar", t.note.ifEmpty { "Prueba otra vez." }) { Pill(app, "tg:retry", "Probar otra vez"); Pill(app, "back", "Volver", true) }
        t.groups == null -> Message("Telegram", if (t.link == Telegram.Link.READY) "Buscando tus grupos…" else t.fetching?.let { "Descargando lo que hace falta para hablar con Telegram: ${(it * 100).toInt()} %.\nSolo es la primera vez." } ?: "Conectando…") { Pill(app, "back", "Volver", true) }
        t.groups!!.isEmpty() -> Message("No veo ningún grupo", "Salen los grupos que has creado o administras, y los privados de hasta $FRIENDS personas en los que estás. No salen los públicos, los grandes ni los canales de otros.") { Pill(app, "tg:group", "Buscar otra vez"); Pill(app, "back", "Volver", true) }
        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            T("¿En qué grupo están tus juegos?", Modifier.padding(start = 6.dp, bottom = 4.dp), 24.sp, FontWeight.Black, lines = 2)
            t.groups!!.forEachIndexed { i, x -> Line(app, "tg:g$i", x.name, if (x.forum) "Grupo con temas" else "Sin temas", "Elegir", "cloud") }
            Row { Pill(app, "back", "Volver", true) }
        }
    }
}

@Composable private fun Connected(app: App, g: Group) {
    val t = app.cloud; val with = t.topics.count { t.consoleOf(it) != null }
    Column(Modifier.fillMaxHeight().widthIn(max = 600.dp).verticalScroll(rememberScrollState()), Arrangement.Center) {
        T(g.name, size = 30.sp, w = FontWeight.Black, lines = 1)
        val lines = listOfNotNull(
            if (t.sifted >= 0) "Revisando el grupo entero: ${number(t.sifted)} archivos mirados. Puedes salir de aquí." else if (t.reading) "Leyendo la lista: ${number(t.seen)} archivos vistos. Puedes salir de aquí." else null,
            "${number(t.remotes.size)} ${if (t.remotes.size == 1) "juego" else "juegos"}, ${size(t.bytes)}.",
            // Si no se dice por qué, parece que faltan juegos.
            if (t.topics.isEmpty() || t.reading) null else if (t.apart == 0) "$with temas con consola." else "Hay ${number(t.seen)} archivos. No salen ${number(t.apart)}, de ${t.topics.count { t.consoleOf(it) == null && !t.holdsBios(it) }} temas sin consola, ni los que se llaman igual que otro.",
            if (t.strange.isEmpty()) null else "En un formato que no se puede abrir: ${t.strange}.",
            if (t.stocking > 0) "Trayendo tus BIOS: quedan ${t.stocking}." else null,
            t.note.ifEmpty { null },
        )
        T(lines.joinToString("\n"), Modifier.padding(top = 10.dp), 16.sp, lines = 10)
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(4.dp)) { Pill(app, "tg:read", "Buscar nuevos"); if (t.topics.isNotEmpty()) Pill(app, "topics", "Temas", true); if (app.biosTopics) Pill(app, "kits", "BIOS", true) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Pill(app, "tg:sift", "Quitar borrados", true); Pill(app, "tg:group", "Cambiar de grupo", true) }
        Row { Pill(app, "tg:out", "Desconectar", true) }
    }
}

/** El código que se lee con el móvil para entrar sin escribir nada. */
@Composable private fun Code(app: App, link: String) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val side = minOf(maxHeight, maxWidth * .46f)
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(20.dp), Alignment.CenterVertically) {
        val m = remember(link) { QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0)) }
        Canvas(Modifier.size(side).clip(RoundedCornerShape(14.dp)).background(Color.White).padding(side * .07f)) {
            // Cada cuadro ocupa puntos enteros: así no quedan rayas entre ellos.
            val u = (size.width / m.width).toInt().coerceAtLeast(1).toFloat(); val o = ((size.width - u * m.width) / 2).toInt()
            for (y in 0 until m.height) for (x in 0 until m.width) if (m[x, y]) drawRect(Color.Black, Offset(o + x * u, o + y * u), Size(u, u))
        }
        Column(Modifier.weight(1f)) {
            T("Conecta con tu móvil", size = 26.sp, w = FontWeight.Black, lines = 2)
            T("1. Abre Telegram en el móvil.\n2. Ajustes → Dispositivos.\n3. «Vincular un dispositivo» y apunta a este código.", Modifier.padding(top = 8.dp, bottom = 10.dp), 16.sp, lines = 9)
            Row { Pill(app, "back", "Volver", true) }
        }
    }
}

/** Escribir la contraseña con los botones. */
@Composable internal fun Secret(app: App) = Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
    val l = LocalLook.current; val s = app.secret
    T(if (s.isEmpty()) "Tu contraseña de Telegram" else "•".repeat(s.length - 1) + s.last(), Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(l.card).padding(14.dp, 9.dp), 17.sp, FontWeight.Bold)
    app.secretKeys.forEach { row -> Row { row.forEach { k -> KeyCap(app, "p:$k", k, Modifier.weight(1f)) }; repeat(11 - row.size) { Spacer(Modifier.weight(1f)) } } }
    Row { KeyCap(app, "p:case", listOf("ABC", ".,#", "abc")[app.letters], Modifier.weight(1f)); KeyCap(app, "p: ", "Espacio", Modifier.weight(1f)); KeyCap(app, "p:del", "Borrar", Modifier.weight(1f)); KeyCap(app, "p:ok", "Entrar", Modifier.weight(1f)) }
}

@Composable private fun Cells(app: App, ids: List<String>, lines: Int, cols: Int = app.emuColumns, content: @Composable RowScope.(Int) -> Unit) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val l = LocalLook.current; val fits = maxHeight / lines > 36.dp
    Column(if (fits) Modifier.fillMaxSize() else Modifier.verticalScroll(rememberScrollState())) {
        ids.indices.chunked(cols).forEach { row -> Row(if (fits) Modifier.weight(1f) else Modifier) {
            row.forEach { i -> Row(Modifier.weight(1f).item(app, ids[i], 9.dp).then(if (fits) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).plate(l, 9.dp).padding(10.dp, if (fits) 0.dp else 7.dp), Arrangement.spacedBy(9.dp), Alignment.CenterVertically) { content(i) } }
            repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
        } }
        if (fits) repeat(lines - (ids.size + cols - 1) / cols) { Spacer(Modifier.weight(1f)) }
    }
}

/** Los temas del grupo y la consola de cada uno. */
@Composable internal fun Topics(app: App) = BoxWithConstraints {
    val l = LocalLook.current; app.topicLines = (maxHeight / 44.dp).toInt().coerceIn(3, 8)
    val shown = app.shownTopics()
    Cells(app, shown.map { "tp:${it.id}" }, app.topicLines) { i ->
        val c = app.cloud.consoleOf(shown[i])
        if (c != null) ConsolePhoto(c.id, Modifier.size(26.dp), cut = 8)
        Column(Modifier.weight(1f)) { T(shown[i].name, size = 14.sp, w = FontWeight.Bold, c = if (c == null && !app.cloud.holdsBios(shown[i])) l.mut else l.fg); T(c?.name ?: if (app.cloud.holdsBios(shown[i])) "Se ponen solas" else "Sin consola", size = 12.sp, c = l.mut) }
    }
}

/** Las BIOS que hay en su tema del grupo, y en qué consola se ha puesto cada una. */
@Composable internal fun Kits(app: App) = BoxWithConstraints {
    val l = LocalLook.current; app.topicLines = (maxHeight / 44.dp).toInt().coerceIn(3, 8)
    val shown = app.shownKits()
    if (shown.isEmpty()) Message("Aún no hay ninguna", if (app.cloud.reading) "Estoy leyendo el tema. Espera un momento." else "Sube tus BIOS como archivo a ese tema de Telegram y pulsa «Buscar nuevos».") { Pill(app, "back", "Volver", true) }
    else Cells(app, shown.map { "kit:${it.id}" }, app.topicLines) { i ->
        val k = shown[i]; val c = k.of.mapNotNull { id -> CONSOLES.find { it.id == id } }
        if (c.isNotEmpty()) ConsolePhoto(c[0].id, Modifier.size(26.dp), cut = 8)
        Column(Modifier.weight(1f)) {
            T(k.name.substringBeforeLast('.').let { b -> Marks.strip(b).takeIf { it != b } } ?: k.name, size = 14.sp, w = FontWeight.Bold, c = if (c.isEmpty()) l.mut else l.fg)
            T(if (c.isEmpty()) "No la reconozco" else if (k.at.isEmpty()) "Ya hay otra puesta" else c.joinToString(" y ") { it.name }, size = 12.sp, c = l.mut)
        }
    }
}

@Composable internal fun TopicConsole(app: App) = Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    val l = LocalLook.current; val now = app.topic?.let(app.cloud::consoleOf)
    T("¿De qué consola es «${app.topic?.name}»?", Modifier.padding(start = 6.dp), 17.sp, FontWeight.Bold)
    val ids = CONSOLES.indices.map { "tc:$it" } + "tc:none"
    Cells(app, ids, (ids.size + 2) / 3, 3) { i ->
        val c = CONSOLES.getOrNull(i); if (c != null) ConsolePhoto(c.id, Modifier.size(26.dp), cut = 8)
        T(if (c == null) "Ninguna" else if (app.emuColumns < 3) c.short else c.name, Modifier.weight(1f), 14.sp, FontWeight.Bold)
        if (c == now) Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(l.accent))
    }
}
