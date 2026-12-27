package app.cartucho

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Los colores de lo que sale encima de un juego: siempre oscuro, con el de su consola. */
internal fun inGame(c: Console, sharp: Boolean = false) = if (sharp) Look(Color.Black, Color.White, Color(0xFF0E0E10), Color(0xFFE6E6EA), vivid(c.color), Color(c.dark), Color(0x8CFFFFFF), true)
    else Look(Color(0xFF0F0F10), Color.White, Color(0xFF232326), Color(0xFFB9B9BE), vivid(c.color), Color(c.dark), Color.Transparent, false)

/** Lo que se dibuja encima del juego: la espera, los avisos y el único menú, igual para todas las consolas. */
@Composable fun PlayUi(p: PlayActivity) {
    val c = p.console
    CompositionLocalProvider(LocalLook provides inGame(c, p.sharp), LocalGrowth provides if (p.big) GROWTH else 0f) {
        Box(Modifier.fillMaxSize()) {
            when {
                p.error.isNotEmpty() -> Column(Modifier.fillMaxSize().background(Color(0xFF0F0F10)).padding(40.dp, 20.dp), Arrangement.Center) {
                    T("No se puede abrir ${p.title}", size = 28.sp, w = FontWeight.Black, lines = 2)
                    T(p.error, Modifier.padding(top = 10.dp, bottom = 16.dp).widthIn(max = 560.dp), 16.sp, lines = 8)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { p.items.forEachIndexed { i, id ->
                        val on = i == p.sel
                        Box(Modifier.clip(RoundedCornerShape(21.dp)).background(if (on) Color.White else Color(0xFF232326)).clickable { p.choose(i) }.padding(18.dp, 9.dp)) { T(if (id == "bios") "Instalar BIOS" else "Volver", w = FontWeight.Bold, c = if (on) Color.Black else Color.White) }
                    } }
                }
                p.tune != null -> TuneScreen(c, p.title, p.tune!!, p.tuneItems, p.sel, p::tunePick, p::tuneBack, LocalLook.current)
                p.progress != null -> Column(Modifier.fillMaxSize().background(Color(c.dark)), Arrangement.Center, Alignment.CenterHorizontally) {
                    ConsolePhoto(c.id, Modifier.height(120.dp))
                    T(p.title, Modifier.padding(top = 16.dp, start = 24.dp, end = 24.dp), 22.sp, FontWeight.Bold)
                    Bar(p.progress!!, Modifier.padding(top = 14.dp).width(220.dp))
                }
                p.menu -> PlayMenu(p)
                else -> {
                    val k = p.panel; val r = p.reading; val t = p.typer?.takeIf { p.typing }
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) { if (k?.on == true && r != null) Panel(k, r, Modifier.align(k.align).padding(5.dp)) }
                        if (t != null) KeyboardUi(t, androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp > 400, { p.type(false) }, Modifier.onSizeChanged { p.deck(it.height) })
                    }
                }
            }
            // Con el menú abierto sale abajo, para no tapar las pestañas.
            if (p.toast.isNotEmpty()) T(p.toast, Modifier.align(if (p.menu || p.tune != null || p.error.isNotEmpty()) Alignment.BottomCenter else Alignment.TopCenter).padding(12.dp, if (p.menu) 5.dp else 12.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(14.dp, 8.dp), 14.sp, FontWeight.Bold, Color.Black, lines = 2)
        }
    }
}

@Composable internal fun Bar(v: Float, m: Modifier) = Box(m.height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x40FFFFFF))) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(v.coerceIn(0f, 1f)).background(Color.White))
}

/** El menú del juego: la partida y, con L1 y R1, los ajustes del emulador. */
@Composable private fun PlayMenu(p: PlayActivity) = BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xEB0B0B0C)).padding(horizontal = 14.dp, vertical = 9.dp)) {
    val wide = maxWidth > 560.dp; val b = p.board ?: return@BoxWithConstraints
    Column {
        BoardTabs(b, Modifier.padding(bottom = 7.dp))
        Box(Modifier.weight(1f)) { if (b.tab == Tab.GAME) Session(p, wide) else BoardPage(b, Modifier.fillMaxSize()) }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            if (b.tab == Tab.GAME) { Hint("L1 R1", "AJUSTES") { b.turn(1) }; Hint("A", "ELEGIR") {}; Hint("B", "JUGAR") { p.toggleMenu() } }
            else Steady(!wide) {
                // Dice para quién son los cambios, y con Y se pasa de lo uno a lo otro.
                if (b.pick < 0) { if (b.tab != Tab.PANEL) Hint("Y", if (b.alone) "PARA: ESTE JUEGO" else "PARA: TODOS") { b.scope() }; Hint("X", "DE FÁBRICA") { b.press(Key.X) } }
                Hint("A", "ELEGIR") {}; Hint("B", if (b.pick < 0) "JUGAR" else "VOLVER") { p.toggleMenu() }
            }
        }
    }
}

@Composable private fun Hint(k: String, t: String, f: () -> Unit) = Row(Modifier.press(f), verticalAlignment = Alignment.CenterVertically) {
    val l = LocalLook.current
    T(k, Modifier.clip(RoundedCornerShape(9.dp)).background(l.fg).padding(5.dp, 1.dp), 11.sp, FontWeight.Bold, l.bg)
    T(t, Modifier.padding(start = 4.dp), 11.5.sp, FontWeight.Bold)
}

/** Seguir, guardar, cargar y salir. */
@Composable private fun Session(p: PlayActivity, wide: Boolean) = Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
    val l = LocalLook.current; val items = p.items
    Column(Modifier.weight(1f)) {
        T(p.title, Modifier.padding(start = 12.dp, bottom = 5.dp), if (wide) 21.sp else 17.sp, FontWeight.Black)
        items.forEachIndexed { i, id ->
            val on = p.sel == i; val ink = if (on) l.bg else l.fg
            val (name, value) = when (id) {
                "resume" -> "Seguir jugando" to ""
                "save" -> "Guardar partida" to "Hueco ${p.slotOf(id)}"
                "load" -> "Cargar partida" to "Hueco ${p.slotOf(id)}"
                "disc1", "disc" -> if (p.twin) { val one = id == "disc1"; val x = if (one) p.disc1 else p.disc
                    (if (one) "Disquetera 1" else "Disquetera 2") to (if (x == (if (one) p.first else p.inserted)) "" else "Poner: ") + (p.pieces.getOrNull(x) ?: "Disco ${x + 1}") } else p.pieces.getOrNull(p.disc).let { x -> if (x == null) "Disco" to (if (p.disc == p.inserted) "${p.disc + 1} de ${p.discs}" else "Poner el ${p.disc + 1}") else (if (p.disc == p.inserted) "Puesto" else "Poner") to x }
                "keys" -> "Teclado" to "Con SELECT"
                "speed" -> "Velocidad" to if (p.speed == 1) "Normal" else "× ${p.speed}"
                "tune" -> "Optimizar" to if (p.slow || p.optimized && p.due) "Va lento" else if (p.optimized) "Hecho" else ""
                "emu" -> "Emulador" to p.core.name
                "panel" -> "Panel de datos" to if (p.panel?.on == true) "Puesto" else "Quitado"
                "reset" -> "Empezar de nuevo" to ""
                else -> (if (p.core.keeps) "Guardar y salir" else "Salir") to ""
            }
            Row(
                Modifier.fillMaxWidth().weight(1f, false).heightIn(max = 42.dp).fillMaxHeight().clip(RoundedCornerShape(11.dp)).background(if (on) l.fg else Color.Transparent).press { p.choose(i) }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                T(name, Modifier.weight(1f), 16.sp, FontWeight.Bold, ink)
                // Sin sitio para la foto, al menos se dice de cuándo es la partida.
                val slot = id == "save" || id == "load"; val n = p.slotOf(id); val at = if (slot && !wide && on) remember(n, p.saves) { p.savedAt(n) } else -1L
                if (at >= 0) T(if (at == 0L) "Vacío" else date(at), Modifier.padding(end = 10.dp), 12.sp, c = ink)
                if (value.isNotEmpty()) T(if (on && id != "tune" && id != "keys") "◀  $value  ▶" else value, size = 14.sp, c = if (on) ink else l.mut, w = if (on) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    if (wide) Column(Modifier.weight(.8f), horizontalAlignment = Alignment.CenterHorizontally) {
        val slot = items[p.sel] == "save" || items[p.sel] == "load"
        if (slot) {
            val id = items[p.sel]; val n = p.slotOf(id); val at = remember(n, p.saves) { p.savedAt(n) }; val pic = remember(n, p.saves) { p.picture(n)?.asImageBitmap() }
            Box(Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1C1C1F)), Alignment.Center) {
                if (pic != null) Image(pic, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) else T("Vacío", c = l.mut)
            }
            T(if (at == 0L) "Hueco $n" else "Hueco $n • " + date(at), Modifier.padding(top = 8.dp), 14.sp, FontWeight.Bold)
            Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(7.dp)) { for (i in remember(id, p.saves) { p.slots(id) }) Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(if (i == n) Color.White else Color(0x55FFFFFF))) }
        } else {
            ConsolePhoto(p.console.id, Modifier.fillMaxWidth().height(150.dp))
            T(p.console.name, Modifier.padding(top = 12.dp), 18.sp, FontWeight.Bold)
            T((if (p.core.keeps) "La partida se guarda sola al salir." else "Esta consola no sabe guardar a mitad de partida.") + " Abre este menú con Atrás, o con Select y Start a la vez.", Modifier.padding(top = 4.dp), 13.sp, c = l.mut, lines = 4, align = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

private fun date(at: Long) = SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es")).format(Date(at))

/**
 * Optimizar un juego: la pregunta, la espera y el resultado. La enseñan el juego y, mientras se cierra y se abre entre prueba y prueba, también el launcher.
 * No se mueve nada a propósito: lo que se dibuje aquí le quita fuerza al juego que se está midiendo.
 */
@Composable internal fun TuneScreen(c: Console, title: String, t: Tune, items: List<String>, sel: Int, pick: (Int) -> Unit, back: () -> Unit, look: Look = inGame(c)) = CompositionLocalProvider(LocalLook provides look) {
    val l = LocalLook.current
    Column(Modifier.fillMaxSize().background(l.bg).padding(28.dp, 16.dp)) {
        Column(Modifier.weight(1f).widthIn(max = 620.dp), Arrangement.Center) {
            T(when (t) { is Tune.Ask -> "Optimizar"; is Tune.Run -> "Optimizando…"; is Tune.Done -> t.report.title; Tune.Leave -> "Volviendo al juego…" }, size = 27.sp, w = FontWeight.Black)
            T(title, Modifier.padding(top = 1.dp, bottom = 9.dp), 14.sp, FontWeight.Bold, l.accent)
            when (t) {
                Tune.Leave -> {}
                is Tune.Ask -> if (t.at > 0) {
                    T("Repite con distintos ajustes el momento en el que este juego ha ido más lento, y deja los que mejor se ven sin que se note.", size = 16.sp, lines = 4)
                    T("Ese momento es del ${date(t.at)}. También puedes probar en el punto en el que estás. Tarda un par de minutos, tu partida no se toca y solo cambia este juego.", Modifier.padding(top = 9.dp), 14.sp, c = l.mut, lines = 4)
                } else {
                    T("Repite esta misma escena con distintos ajustes y deja los que mejor se ven sin que el juego vaya lento en tu consola.", size = 16.sp, lines = 4)
                    T("Hazlo en mitad de la partida, donde más le cueste: en un menú no sirve. Tarda un par de minutos y solo cambia este juego.", Modifier.padding(top = 9.dp), 14.sp, c = l.mut, lines = 4)
                }
                is Tune.Run -> {
                    T("PRUEBA ${t.step.coerceAtLeast(1)}" + if (t.real) " • A VELOCIDAD NORMAL" else "", size = 12.sp, w = FontWeight.Bold, c = l.mut)
                    // Con el alto fijo, lo de abajo no baila de una prueba a otra.
                    Box(Modifier.padding(top = 2.dp).height(84.dp)) { T(t.doing.ifEmpty { "Preparando la escena" }, size = 17.sp, w = FontWeight.Bold, lines = 4) }
                    // No se sabe cuántas harán falta: avanza siempre, cada vez un poco menos.
                    Bar(1 - Math.pow(.82, t.step.toDouble()).toFloat(), Modifier.padding(top = 6.dp).fillMaxWidth())
                    T("El juego se para, y puede que se cierre y se abra solo. Tu partida está guardada.", Modifier.padding(top = 9.dp), 13.sp, c = l.mut, lines = 2)
                }
                is Tune.Done -> {
                    val r = t.report
                    T(r.text, size = 15.sp, lines = 3)
                    if (r.numbers) Row(Modifier.padding(top = 9.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                        val now = r.changes.isNotEmpty()
                        T((if (now) "Antes " else "Va al ") + percent(r.before), size = 17.sp, w = FontWeight.Bold, c = l.mut); if (now) { T("▶", size = 12.sp, c = l.mut); T("Ahora " + percent(r.after), size = 21.sp, w = FontWeight.Black) }
                        T("de fluidez", size = 13.sp, c = l.mut)
                    }
                    Column(Modifier.padding(top = 10.dp), Arrangement.spacedBy(4.dp)) { r.changes.chunked(if (r.changes.size > 4) 2 else 1).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { row.forEach { (k, v) -> Row(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) { T(k, Modifier.weight(1f, false), 14.sp, c = l.mut); T(v, size = 14.sp, w = FontWeight.Bold) } }; if (row.size == 1 && r.changes.size > 4) Spacer(Modifier.weight(1f)) }
                    } }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            items.forEachIndexed { i, name -> val on = i == sel; Box(Modifier.clip(RoundedCornerShape(21.dp)).background(if (on) l.fg else l.card).press { pick(i) }.padding(18.dp, 9.dp)) { T(name, w = FontWeight.Bold, c = if (on) l.bg else l.fg) } }
            if (t is Tune.Run) Hint("B", "DEJARLO") { back() }
        }
    }
}
private fun percent(v: Float) = "${Math.round(v * 100).coerceAtLeast(1)} %"
