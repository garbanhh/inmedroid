package app.cartucho

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cómo se ha elegido el panel de datos. Se lee de los ajustes con [of]. */
data class PanelLook(val on: Boolean, val items: List<Datum>, val top: Boolean, val left: Boolean, val line: Boolean, val scale: Float, val back: Float, val tone: String) {
    val align get() = if (top) { if (left) Alignment.TopStart else Alignment.TopEnd } else if (left) Alignment.BottomStart else Alignment.BottomEnd

    companion object {
        /** [value]: lo elegido en un ajuste, o nulo si en esta consola no se ofrece. */
        fun of(value: (String) -> String?): PanelLook {
            val place = value("app_p_place") ?: "tl"
            return PanelLook(value("app_panel") == "yes", Datum.entries.filter { value(it.key) == "yes" }, place[0] == 't', place[1] == 'l', value("app_p_form") == "line",
                when (value("app_p_scale")) { "small" -> .82f; "big" -> 1.3f; else -> 1f }, when (value("app_p_back")) { "none" -> 0f; "dark" -> .85f; else -> .5f }, value("app_p_tone") ?: "auto")
        }
    }
}

private val GOOD = Color(0xFF7BE58A)
private val LOOK = Color(0xFFFFCF5C)
private val BAD = Color(0xFFFF7A70)

/** Con muchos datos y letra grande podría no caber: entonces se encoge lo justo. [line]: a lo ancho no hace falta, porque sigue en la fila de abajo. */
private fun Modifier.shrink(line: Boolean) = layout { m, c ->
    val p = m.measure(Constraints(maxWidth = if (line) c.maxWidth else Constraints.Infinity)); val f = minOf(1f, c.maxHeight.toFloat() / p.height, c.maxWidth.toFloat() / p.width)
    layout((p.width * f).toInt(), (p.height * f).toInt()) { p.placeWithLayer(0, 0) { scaleX = f; scaleY = f; transformOrigin = TransformOrigin(0f, 0f) } }
}

/** El panel de datos: cifras, una debajo de otra o seguidas, y la gráfica de lo que dura cada imagen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable internal fun Panel(k: PanelLook, r: Reading, m: Modifier = Modifier) {
    val l = LocalLook.current; val s = k.scale; val items = k.items.filter { it in r.text }; val graph = Datum.GRAPH in k.items && r.graph.size > 1
    if (items.isEmpty() && !graph) return
    // Sin fondo, una sombra: en un juego claro no se leería.
    val shadow = if (k.back < .3f) Shadow(Color.Black, Offset(0f, 1f), 4f) else null
    @Composable fun word(t: String, c: Color, w: FontWeight, x: Modifier = Modifier) = BasicText(t, x, TextStyle(color = c, fontSize = (12 * s).sp, lineHeight = (15 * s).sp, fontWeight = w, shadow = shadow, fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
    fun tone(d: Datum) = when (k.tone) { "white" -> Color.White; "console" -> l.accent; else -> when (r.level[d]) { 0 -> GOOD; 1 -> LOOK; 2 -> BAD; else -> Color.White } }
    val label = Color.White.copy(alpha = .72f); val box = m.shrink(k.line).clip(RoundedCornerShape((7 * s).dp)).background(Color.Black.copy(alpha = k.back)).padding((7 * s).dp, (4 * s).dp)
    if (k.line) FlowRow(box, Arrangement.spacedBy((11 * s).dp), Arrangement.Center) {
        items.forEach { d -> Row(Modifier.align(Alignment.CenterVertically)) { word(d.short + " ", label, FontWeight.Medium); word(r.text.getValue(d), tone(d), FontWeight.Bold) } }
        if (graph) Curve(r, tone(Datum.FPS), Modifier.align(Alignment.CenterVertically).size((66 * s).dp, (15 * s).dp))
    } else Column(box.width(IntrinsicSize.Max)) {
        items.forEach { d -> Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { word(d.short, label, FontWeight.Medium, Modifier.padding(end = (12 * s).dp)); word(r.text.getValue(d), tone(d), FontWeight.Bold) } }
        if (graph) Curve(r, tone(Datum.FPS), Modifier.padding(top = (3 * s).dp, bottom = (2 * s).dp).widthIn(min = (92 * s).dp).fillMaxWidth().height((26 * s).dp))
    }
}

/** Lo que dura cada imagen, de la más vieja a la más nueva. Abajo del todo es nada, y la raya fina, lo que tendría que durar. */
@Composable private fun Curve(r: Reading, c: Color, m: Modifier) = Canvas(m) {
    val high = maxOf(r.target * 2.5f, 50f); val step = size.width / (Gauges.VIEW - 1)
    fun y(v: Float) = size.height * (1 - (v / high).coerceIn(0f, 1f))
    drawLine(Color.White.copy(alpha = .3f), Offset(0f, y(r.target)), Offset(size.width, y(r.target)), 1f)
    val p = Path(); val g = r.graph.takeLast(Gauges.VIEW)
    g.forEachIndexed { i, v -> val x = size.width - (g.size - 1 - i) * step; if (i == 0) p.moveTo(x, y(v)) else p.lineTo(x, y(v)) }
    drawPath(p, c, style = Stroke(1.3f * density))
}

/** Cómo queda el panel, a su tamaño de verdad y en su esquina, sobre un trozo de pantalla de mentira. */
@Composable internal fun PanelSample(b: Board, m: Modifier) {
    val l = LocalLook.current; val k = PanelLook.of(b::valueOf)
    Box(m.clip(RoundedCornerShape(12.dp)).background(Brush.verticalGradient(listOf(Color(0xFF3C6FA8), Color(0xFF6E9E6A), Color(0xFF4B6B3C)))).padding(6.dp), if (k.on) k.align else Alignment.Center) {
        if (k.on) Panel(k, Reading.SAMPLE) else T("Quitado", c = l.fg, w = FontWeight.Bold, shade = true)
    }
}
