package app.cartucho

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los movimientos del tema «Con detalle». */
class GlideTest {
    private val ms = 1_000_000L
    /** Dónde va, imagen a imagen, algo que baja una fila por pulsación, con una cada [every] milésimas. */
    private fun run(rows: Int, every: Int, spec: androidx.compose.animation.core.AnimationSpec<Float>, keep: Boolean): List<Float> {
        var at = 0f; var v = 0f; val out = mutableListOf<Float>()
        for (r in 1..rows) {
            val a = TargetBasedAnimation(spec, Float.VectorConverter, at, r.toFloat(), AnimationVector1D(if (keep) v else 0f))
            for (t in 0 until every step 10) out += a.getValueFromNanos(t * ms)
            at = a.getValueFromNanos(every * ms); v = a.getVelocityVectorFromNanos(every * ms).value
        }
        return out
    }

    @Test fun `con la cruceta apretada corre seguido, sin frenar en cada fila`() {
        fun steps(l: List<Float>) = l.zipWithNext { a, b -> b - a }.drop(20)
        val s = steps(run(12, 50, GLIDE, true)); assertTrue("${s.min()} ${s.max()}", s.min() > .6f * s.max())
        // Lo de antes: cada pulsación arrancaba de cero.
        val old = steps(run(12, 50, tween(130, easing = EASE), false)); assertTrue(old.min() < .6f * old.max())
    }

    @Test fun `llega pronto y no se pasa`() {
        val a = TargetBasedAnimation(GLIDE, Float.VectorConverter, 0f, 1f)
        assertTrue(a.getValueFromNanos(100 * ms) > .88f); assertTrue(a.durationNanos < 260 * ms)
        for (t in 0..300) assertTrue(a.getValueFromNanos(t * ms) <= 1.0001f)
    }

    @Test fun `de lejos se empieza a dos pasos, por el lado del que se viene`() {
        assertNull(near(3f, 9f, LEAP)); assertNull(near(9f, 3f, LEAP))
        assertEquals(98f, near(3f, 100f, LEAP)!!, 0f); assertEquals(5f, near(100f, 3f, LEAP)!!, 0f)
    }

    @Test fun `al cambiar una cosa por otra nunca falta todo a la vez`() {
        for (i in 0..100) { val t = i / 100f; assertTrue("$t", fading(t) + coming(t) > .5f) }
        assertEquals(1f, fading(0f), 0f); assertEquals(0f, coming(0f), 0f); assertEquals(0f, fading(1f), 0f); assertEquals(1f, coming(1f), 0f)
    }

    @Test fun `la pieza tapa del todo su fila y nada las de al lado`() {
        assertEquals(1f, covered(0f), 0f); assertEquals(.5f, covered(-.5f), 0f); assertEquals(0f, covered(1f), 0f); assertEquals(0f, covered(-3f), 0f)
    }

    @Test fun `el texto y su fondo no llegan a ser del mismo color`() {
        // El fondo va de .17 a 1 y el texto, de 1 a 0.
        for (i in 0..100) { val v = i / 100f; if (flip(v) in .01f..0.99f) continue; val back = .17f * (1 - v) + v; assertTrue("$v", kotlin.math.abs(back - (1 - flip(v))) > .3f) }
    }

    @Test fun `solo se apagan las filas de los bordes, y solo si hay mas detras`() {
        // Diez filas y caben seis. Arriba del todo: la primera, entera; la última que se ve, apagada.
        assertEquals(0f, dimmed(0, 0f, 6, 10), 0f); assertEquals(1f, dimmed(5, 0f, 6, 10), 0f); assertEquals(0f, dimmed(3, 0f, 6, 10), 0f)
        // En medio, las dos; al final, solo la de arriba.
        assertEquals(1f, dimmed(2, 2f, 6, 10), 0f); assertEquals(1f, dimmed(7, 2f, 6, 10), 0f)
        assertEquals(1f, dimmed(4, 4f, 6, 10), 0f); assertEquals(0f, dimmed(9, 4f, 6, 10), 0f)
        // Si caben todas, ninguna.
        for (i in 0..3) assertEquals(0f, dimmed(i, 0f, 6, 4), 0f)
    }
}
