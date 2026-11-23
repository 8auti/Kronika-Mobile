package com.example.kronika.ui.components.efectos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Cuánto dura la parte "de ondas" (destello, anillos y rayos). Las chispas duran un poco más. */
private const val DURACION_ONDAS_MS = 900
private const val DURACION_CHISPAS_MS = 1500
private const val RAYOS = 20

private val Crema = Color(0xFFFFF3B0)

private fun salida(t: Float): Float = 1f - (1f - t) * (1f - t) * (1f - t)

/**
 * Explosión grande, pensada para abrir un sobre: un destello blanco teñido, dos ondas expansivas,
 * rayos que salen disparados y una lluvia de chispas. No intercepta toques y se dibuja sin recortar,
 * así que se extiende mucho más allá del componente.
 *
 * - `color`: el color de la rareza. Tiñe el destello, la segunda onda y las chispas.
 * - `fuerza`: 1f es normal; más es más grande y con más chispas (por ejemplo, según la rareza).
 * - `onTerminado` se llama al apagarse la última chispa.
 */
@Composable
internal fun Explosion(
    color: Color,
    modifier: Modifier = Modifier,
    origen: Offset = Offset(0.5f, 0.5f),
    fuerza: Float = 1f,
    onTerminado: () -> Unit = {}
) {
    val progreso = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progreso.animateTo(1f, tween(DURACION_ONDAS_MS, easing = LinearEasing))
    }

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val p = progreso.value
            if (p >= 1f) return@Canvas
            val centro = Offset(size.width * origen.x, size.height * origen.y)
            val alcance = size.width * 2.6f * fuerza

            dibujarDestello(centro, p, color, size.width * fuerza)
            dibujarOnda(centro, alcance, p, retraso = 0f, color = Color.White, grosor = 16.dp.toPx())
            dibujarOnda(centro, alcance * 0.75f, p, retraso = 0.12f, color = color, grosor = 10.dp.toPx())
            dibujarRayos(centro, alcance, p)
        }

        Chispas(
            modifier = Modifier.fillMaxSize(),
            origen = origen,
            cantidad = (46 * fuerza).toInt().coerceAtLeast(20),
            colores = listOf(Color.White, Crema, color, lerp(color, Color.White, 0.5f)),
            duracionMs = DURACION_CHISPAS_MS,
            alcance = 2.4f * fuerza,
            escalaTamano = 1.5f,
            onTerminado = onTerminado
        )
    }
}

/** Resplandor blanco que crece y se apaga en el primer 40 % de la explosión. */
private fun DrawScope.dibujarDestello(centro: Offset, p: Float, color: Color, base: Float) {
    val t = (p / 0.4f).coerceIn(0f, 1f)
    if (t >= 1f) return
    val radio = base * (0.7f + 1.3f * salida(t))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 1f - t),
                color.copy(alpha = 0.6f * (1f - t)),
                Color.Transparent
            ),
            center = centro,
            radius = radio
        ),
        radius = radio,
        center = centro
    )
}

/** Anillo que se agranda rápido, se afina y se desvanece. `retraso` (0..1) lo hace arrancar más tarde. */
private fun DrawScope.dibujarOnda(centro: Offset, alcance: Float, p: Float, retraso: Float, color: Color, grosor: Float) {
    val t = ((p - retraso) / (1f - retraso)).coerceIn(0f, 1f)
    if (t <= 0f || t >= 1f) return
    val radio = alcance * salida(t)
    val alfa = (1f - t) * (1f - t)
    drawCircle(
        color = color.copy(alpha = 0.9f * alfa),
        radius = radio,
        center = centro,
        style = Stroke(width = grosor * (1f - t) + 1f)
    )
}

/** Rayos blancos que salen disparados en todas direcciones, alternando largos y cortos. */
private fun DrawScope.dibujarRayos(centro: Offset, alcance: Float, p: Float) {
    val t = (p / 0.7f).coerceIn(0f, 1f)
    if (t >= 1f) return
    val avance = salida(t)
    for (i in 0 until RAYOS) {
        val angulo = (i / RAYOS.toFloat()) * 2f * PI.toFloat() + (i % 2) * 0.08f
        val dx = cos(angulo)
        val dy = sin(angulo)
        val inicio = alcance * 0.18f * avance
        val fin = alcance * (if (i % 2 == 0) 0.6f else 0.43f) * avance
        drawLine(
            color = Color.White.copy(alpha = 1f - t),
            start = Offset(centro.x + dx * inicio, centro.y + dy * inicio),
            end = Offset(centro.x + dx * fin, centro.y + dy * fin),
            strokeWidth = 3.dp.toPx() * (1f - t) + 1f,
            cap = StrokeCap.Round
        )
    }
}