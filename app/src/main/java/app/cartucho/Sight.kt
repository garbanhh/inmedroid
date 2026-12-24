package app.cartucho

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

// Lo que ayuda a quien ve peor: la letra grande, los colores con mucho contraste y quitar las animaciones.

/** Hasta qué tamaño crece la letra con «Grande»; 0 si está puesta la normal. */
internal val LocalGrowth = staticCompositionLocalOf { 0f }
/** El tema «Con detalle» mide sobre 480 partes, y ahí la misma letra lleva un número más alto. */
internal const val GROWTH = 24f
internal const val GROWTH_RICH = 30f

/**
 * Cuanto más pequeña es una letra, más crece: la que cuesta leer sube una cuarta parte, y un título, nada.
 * Si creciera todo igual, los títulos echarían de la pantalla lo demás, y aquí tiene que caber todo.
 */
internal fun grown(size: Float, upTo: Float) = if (size >= upTo) size else size + (upTo - size) * .3f
internal fun grown(size: TextUnit, upTo: Float) = if (upTo == 0f || !size.isSp) size else grown(size.value, upTo).sp

/** Cuánto duran las animaciones: nada si se han quitado, y si no, lo que diga Android. Compose lo pregunta al empezar cada una. */
internal class Motion(ctx: Context, private val off: () -> Boolean) : MotionDurationScale {
    private val system = runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f)
    override val scaleFactor get() = if (off()) 0f else system
}

/** Lo que va justo de sitio y se queda con la letra normal: las pestañas, el teclado, los botones que comparten una fila… */
@Composable internal fun Steady(on: Boolean = true, content: @Composable () -> Unit) = if (on) CompositionLocalProvider(LocalGrowth provides 0f, content = content) else content()
