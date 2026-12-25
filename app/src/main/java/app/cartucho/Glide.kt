package app.cartucho

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.CompositingStrategy as LayerStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

// Cómo se mueven las cosas en el tema «Con detalle». Hay dos reglas, y todo sale de aquí:
// - Lo que va de un sitio a otro persigue su sitio con un muelle. Si a medio camino cambia de sitio, sigue con la velocidad que lleva: con la cruceta apretada corre seguido.
// - Lo que cambia no desaparece de golpe: lo de antes se queda dibujado y se apaga mientras lo nuevo aparece encima. Nunca hay un hueco.

internal val EASE = CubicBezierEasing(.2f, .8f, .3f, 1f)

/** Lo firme que es el muelle. Con esto, a los 90 milisegundos ha hecho nueve décimas partes del camino. No rebota. */
internal const val FIRM = 2000f
/** Para lo que se cuenta en filas o va de 0 a 1, y para lo que se cuenta en puntos de la pantalla. La última cifra es a qué distancia se da por llegado: sin ella seguiría dibujando sin que se vea. */
internal val GLIDE: SpringSpec<Float> = spring(1f, FIRM, .006f)
internal val GLIDE_PX: SpringSpec<Float> = spring(1f, FIRM, .7f)
internal val GLIDE_BOX: SpringSpec<Rect> = spring(1f, FIRM, Rect(.7f, .7f, .7f, .7f))

/** Cierto si se han quitado las animaciones: entonces los cambios son de golpe, sin una imagen de más. */
internal val LocalStill = staticCompositionLocalOf { false }

/**
 * Un número que persigue a [goal]. Cada cambio se lanza sin parar antes el anterior: si se parase, perdería la velocidad y arrancaría de cero en cada pulsación.
 * Si hay que ir a más de [far], el principio del camino se salta. [step] se llama en cada imagen, antes de dibujarla: así lo que depende de este número va justo a la vez.
 */
@Composable internal fun chasing(goal: () -> Float, far: Float = Float.MAX_VALUE, spec: SpringSpec<Float> = GLIDE, step: (Float) -> Unit = {}): Animatable<Float, AnimationVector1D> {
    val at = remember { Animatable(Snapshot.withoutReadObservation(goal)) }; val to by rememberUpdatedState(goal); val then by rememberUpdatedState(step)
    LaunchedEffect(at) { snapshotFlow { to() }.collect { x -> launch { near(at.value, x, far)?.let { at.snapTo(it) }; at.animateTo(x, spec) { then(value) } } } }
    return at
}
/** Desde dónde se empieza a deslizar si [to] queda demasiado lejos: a dos pasos, por el lado del que se viene. Si no, null. */
internal fun near(from: Float, to: Float, far: Float): Float? = if (abs(to - from) > far) to - 2 * sign(to - from) else null

/** Más filas que estas no se recorren: se salta casi hasta el sitio. */
internal const val LEAP = 7f
/** Lo apagada que se ve la fila [i] de una lista cuando es la primera o la última y hay más detrás: de 0 a 1, poco a poco según se mueve. Caben [n] de las [all] y arriba está la [top]. */
internal fun dimmed(i: Int, top: Float, n: Int, all: Int): Float {
    val y = i - top; val rest = all - n - top
    return maxOf((1 - y).coerceIn(0f, 1f) * top.coerceIn(0f, 1f), (y - (n - 2)).coerceIn(0f, 1f) * rest.coerceIn(0f, 1f))
}

/** Pone la lista con la fila [row] arriba; puede ser una fila y pico. Las filas miden [px]. */
internal fun LazyListState.put(row: Float, px: Int) = shift(row, px, firstVisibleItemIndex * px + firstVisibleItemScrollOffset) { i, o -> requestScrollToItem(i, o) }
internal fun LazyGridState.put(row: Float, px: Int, columns: Int) = shift(row, px, firstVisibleItemIndex / columns * px + firstVisibleItemScrollOffset) { i, o -> requestScrollToItem(i * columns, o) }
/** De cerca solo se empuja, que es mucho más barato que volver a colocarla. */
private inline fun ScrollableState.shift(row: Float, px: Int, now: Int, jump: (Int, Int) -> Unit) {
    val to = (row * px).coerceAtLeast(0f).roundToInt()
    if (abs(to - now) > 3 * px) jump(to / px, to % px) else if (to != now) dispatchRawDelta((to - now).toFloat())
}

/** Cuánto ha cambiado ya el color de un texto cuando su fondo va por [v]. Los dos pasan de claro a oscuro, y si fuesen a la par habría un momento en el que serían iguales: el texto cambia de una vez, a la mitad. */
internal fun flip(v: Float) = ((v - .42f) / .16f).coerceIn(0f, 1f)
/** Lo que tapa una pieza de alto [px], que está a [away] filas de aquí: de 0 a 1. */
internal fun covered(away: Float) = (1 - abs(away)).coerceIn(0f, 1f)

/**
 * Los textos de una fila por la que pasa una pieza de otro color. Cambian de color justo por donde los tapa, y no antes:
 * la fila se dibuja en dos trozos, uno con cada color.
 */
internal class Tone { var over = false
    fun ink(plain: () -> Color, over: () -> Color) = ColorProducer { if (this.over) over() else plain() }
}
/** [away] es a cuántas filas de esta va la pieza, que deja [gap] arriba y abajo. */
internal fun Modifier.toned(t: Tone, space: Dp, away: () -> Float) = drawWithContent {
    val gap = space.toPx(); val y = away() * size.height; val a = (y + gap).coerceIn(0f, size.height); val b = (y + size.height - gap).coerceIn(0f, size.height)
    if (b <= a) { t.over = false; drawContent(); return@drawWithContent }
    if (a > gap) { t.over = false; clipRect(-size.width, -size.height, 2 * size.width, a) { this@drawWithContent.drawContent() } }
    t.over = true; if (a <= gap && b >= size.height - gap) drawContent() else clipRect(-size.width, if (a > gap) a else -size.height, 2 * size.width, if (b < size.height - gap) b else 2 * size.height) { this@drawWithContent.drawContent() }
    if (b < size.height - gap) { t.over = false; clipRect(-size.width, b, 2 * size.width, 2 * size.height) { this@drawWithContent.drawContent() } }
}

// ---- Lo que cambia ----

/** Cuánto tarda en cambiar una cosa por otra. */
private const val MELT_MS = 170
/** En este punto ya no cambia lo que se ve, solo termina de colocarse. Si no se mueve nada, se acaba aquí: seguir sería dibujar para nada. */
internal const val SHOWN = .78f
/** Si los cambios llegan más seguidos que esto, cada uno se enseña entero y de golpe: fundiéndolos no se llegaría a ver ninguno. */
private const val RUSH_MS = 110L

/** Cuánto se ve lo de antes y lo nuevo cuando va por [t]. Lo de antes se va enseguida: si durasen los dos, los textos se verían dobles. Pero nunca faltan los dos a la vez. */
internal fun fading(t: Float) = (1 - t / .48f).coerceIn(0f, 1f)
internal fun coming(t: Float) = ((t - .12f) / (SHOWN - .12f)).coerceIn(0f, 1f).let { 1 - (1 - it) * (1 - it) }

/** Guarda lo último que se dibujó, para seguir enseñándolo cuando ya no exista. */
internal class Melting(private val a: GraphicsLayer, private val b: GraphicsLayer) {
    /** Una vuelta: [n] cambia solo si hay fundido, y [t] va de 0 a 1. [from] es lo que se veía de lo que se va, si aún no había terminado de aparecer. */
    class Turn(val n: Int, val t: Animatable<Float, AnimationVector1D>, val from: Float, val now: GraphicsLayer, val was: GraphicsLayer)
    private var last = 0L; private var turn: Turn? = null
    fun next(still: Boolean): Turn {
        val o = turn; val at = SystemClock.uptimeMillis(); val rush = at - last < RUSH_MS; last = at
        return (if (o == null) Turn(0, Animatable(1f), 1f, a, b) else if (rush || still) Turn(o.n, Animatable(1f), 1f, o.now, o.was)
            else Turn(o.n + 1, Animatable(0f), coming(Snapshot.withoutReadObservation { o.t.value }), o.was, o.now)).also { turn = it }
    }
}

/**
 * Un sitio en el que unas cosas sustituyen a otras. Cuando cambia [k], lo que había se funde con lo nuevo.
 * [move] es cuánto se corre lo nuevo según aparece (1 al empezar, 0 al acabar) y [away], lo viejo según se va.
 * [end]: si lo viejo y lo nuevo no miden igual, se juntan por la derecha. [flat]: es casi todo texto, sin cosas unas encima de otras, y se puede apagar pieza a pieza; así no hace falta pintarlo antes aparte.
 * Lo nuevo se monta con piezas nuevas. Si se aprovechasen las de antes, lo guardado cambiaría con ellas.
 */
@Composable internal fun Melt(k: Any?, m: Modifier = Modifier, end: Boolean = false, flat: Boolean = false, move: (Density.() -> Offset)? = null, away: Density.() -> Offset = { Offset.Zero }, inside: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val a = rememberGraphicsLayer(); val b = rememberGraphicsLayer(); val s = remember { Melting(a, b) }; val still = LocalStill.current
    val x = remember(k) { s.next(still) }; val t = x.t; val unit = LocalDensity.current; val way = LocalLayoutDirection.current
    LaunchedEffect(x) {
        val to = if (move == null) SHOWN else 1f; if (t.value < to) t.animateTo(to, tween((MELT_MS * to).toInt(), easing = LinearEasing))
        // Lo que se fue ya no hace falta: se suelta, con las imágenes que llevaba dentro.
        x.was.record(unit, way, IntSize(1, 1)) {}
    }
    Box(m, propagateMinConstraints = true) {
        Spacer(Modifier.matchParentSize().drawBehind {
            val v = t.value; val seen = fading(v) * x.from; if (seen <= 0) return@drawBehind
            val go = away(); val far = EASE.transform(v); val old = x.was
            old.compositingStrategy = if (flat) LayerStrategy.ModulateAlpha else LayerStrategy.Auto; old.alpha = seen; old.translationX = go.x * far + if (end) size.width - old.size.width else 0f; old.translationY = go.y * far; drawLayer(old)
        })
        key(x.n) { Box(Modifier.graphicsLayer { val v = t.value; val left = 1 - EASE.transform(v); val go = move?.invoke(this) ?: Offset.Zero; if (flat) compositingStrategy = CompositingStrategy.ModulateAlpha; alpha = coming(v); translationX = go.x * left; translationY = go.y * left }.then(inside).drawWithContent {
            val l = x.now; l.compositingStrategy = LayerStrategy.Auto; l.alpha = 1f; l.translationX = 0f; l.translationY = 0f; l.record { this@drawWithContent.drawContent() }; drawLayer(l)
        }, content = content) }
    }
}

/** Una carátula que llega cuando la caja ya estaba puesta: va apareciendo sobre ella. Si ya estaba al empezar, null. */
@Composable internal fun arriving(k: Any, here: Boolean): State<Float>? {
    val late = remember(k) { !here }; if (!late) return null
    val t = remember(k) { Animatable(0f) }; LaunchedEffect(k, here) { if (here) t.animateTo(1f, tween(150, easing = LinearEasing)) }
    return t.asState()
}
