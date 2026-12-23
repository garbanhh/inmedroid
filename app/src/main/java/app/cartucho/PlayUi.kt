package app.cartucho

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Lo que se dibuja encima del juego: la espera, los avisos y el único menú, igual para todas las consolas. */
@Composable fun PlayUi(p: PlayActivity) {
    val c = p.console
    CompositionLocalProvider(LocalLook provides Look(Color(0xFF0F0F10), Color.White, Color(0xFF232326), Color(0xFFB9B9BE), vivid(c.color), Color(c.dark))) {
        Box(Modifier.fillMaxSize()) {
            when {
                p.error.isNotEmpty() -> Column(Modifier.fillMaxSize().background(Color(0xFF0F0F10)).padding(40.dp, 20.dp), Arrangement.Center) {
                    T("No se puede abrir ${p.title}", size = 28.sp, w = FontWeight.Black, lines = 2)
                    T(p.error, Modifier.padding(top = 10.dp, bottom = 16.dp).widthIn(max = 560.dp), 16.sp, lines = 8)
                    Row(Modifier.clip(RoundedCornerShape(21.dp)).background(Color.White).clickable { p.choose(0) }.padding(18.dp, 9.dp)) { T("Volver", w = FontWeight.Bold, c = Color.Black) }
                }
                p.progress != null -> Column(Modifier.fillMaxSize().background(Color(c.dark)), Arrangement.Center, Alignment.CenterHorizontally) {
                    ConsolePhoto(c.id, Modifier.height(120.dp))
                    T(p.title, Modifier.padding(top = 16.dp, start = 24.dp, end = 24.dp), 22.sp, FontWeight.Bold)
                    Bar(p.progress!!, Modifier.padding(top = 14.dp).width(220.dp))
                }
                p.menu -> PlayMenu(p)
            }
            if (p.toast.isNotEmpty()) T(p.toast, Modifier.align(Alignment.TopCenter).padding(top = 12.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(14.dp, 8.dp), 14.sp, FontWeight.Bold, Color.Black, lines = 2)
        }
    }
}

@Composable internal fun Bar(v: Float, m: Modifier) = Box(m.height(7.dp).clip(RoundedCornerShape(4.dp)).background(Color(0x40FFFFFF))) {
    Box(Modifier.fillMaxHeight().fillMaxWidth(v.coerceIn(0f, 1f)).background(Color.White))
}

@Composable private fun PlayMenu(p: PlayActivity) = BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xD90B0B0C)).padding(20.dp, 12.dp)) {
    val l = LocalLook.current; val wide = maxWidth > 560.dp; val items = p.items
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            T(p.title, Modifier.padding(start = 14.dp, bottom = 6.dp), 21.sp, FontWeight.Black)
            items.forEachIndexed { i, id ->
                val on = p.sel == i
                val (name, value) = when (id) {
                    "resume" -> "Seguir jugando" to ""
                    "save" -> "Guardar partida" to "Hueco ${p.slot}"
                    "load" -> "Cargar partida" to "Hueco ${p.slot}"
                    "disc" -> "Disco" to if (p.disc == p.inserted) "${p.disc + 1} de ${p.discs}" else "Poner el ${p.disc + 1}"
                    "speed" -> "Velocidad" to if (p.speed == 1) "Normal" else "× ${p.speed}"
                    "filter" -> "Imagen" to PlayActivity.FILTERS[p.filter]
                    "fill" -> "Tamaño" to if (p.fill) "Llenar la pantalla" else "Original"
                    "screens" -> (if (p.console.id == "gc") "Mando" else "Pantallas") to p.core.layout!!.second.let { it[p.screens % it.size].first }
                    "sharp" -> "Definición" to listOf("Original", "Doble", "Triple")[p.sharp]
                    "right" -> "Joystick derecho" to when (p.aim) { Right.BUTTONS -> if (p.console.id == "psp") "Como △ ✕ □ ○" else "Como A B X Y"; Right.CROSS -> "Como la cruceta"; else -> "Sin usar" }
                    "emu" -> "Emulador" to p.core.name
                    "swap" -> "Botones A/B y X/Y" to if (p.swap) "Cambiados" else "Normales"
                    "reset" -> "Empezar de nuevo" to ""
                    else -> "Guardar y salir" to ""
                }
                Row(
                    Modifier.fillMaxWidth().weight(1f, false).heightIn(max = 42.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(if (on) Color.White else Color.Transparent)
                        .clickable(remember { MutableInteractionSource() }, null) { p.choose(i) }.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val ink = if (on) Color.Black else l.fg
                    T(name, Modifier.weight(1f), 16.sp, FontWeight.Bold, ink)
                    if (value.isNotEmpty()) T(if (on) "◀  $value  ▶" else value, size = 14.sp, c = if (on) ink else l.mut, w = if (on) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        if (wide) Column(Modifier.weight(.8f), horizontalAlignment = Alignment.CenterHorizontally) {
            val slot = items[p.sel] == "save" || items[p.sel] == "load"
            if (slot) {
                val at = remember(p.slot, p.saves) { p.savedAt(p.slot) }; val pic = remember(p.slot, p.saves) { p.picture(p.slot)?.asImageBitmap() }
                Box(Modifier.fillMaxWidth().aspectRatio(16 / 9f).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1C1C1F)), Alignment.Center) {
                    if (pic != null) Image(pic, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) else T("Vacío", c = l.mut)
                }
                T(if (at == 0L) "Hueco ${p.slot}" else "Hueco ${p.slot} • " + SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("es")).format(Date(at)), Modifier.padding(top = 8.dp), 14.sp, FontWeight.Bold)
                Row(Modifier.padding(top = 6.dp), Arrangement.spacedBy(7.dp)) { for (n in 1..PlayActivity.SLOTS) Box(Modifier.size(9.dp).clip(RoundedCornerShape(5.dp)).background(if (n == p.slot) Color.White else Color(0x55FFFFFF))) }
            } else {
                ConsolePhoto(p.console.id, Modifier.fillMaxWidth().height(150.dp))
                T(p.console.name, Modifier.padding(top = 12.dp), 18.sp, FontWeight.Bold)
                T("La partida se guarda sola al salir. Abre este menú con Atrás, o con Select y Start a la vez.", Modifier.padding(top = 4.dp), 13.sp, c = l.mut, lines = 4, align = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
    }
}
