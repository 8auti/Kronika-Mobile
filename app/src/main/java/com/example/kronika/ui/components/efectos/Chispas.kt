package com.example.kronika.ui.components.efectos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.kronika.ui.theme.Naranja
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private class Chispa(
    val angulo: Float,     // dirección de salida, en radianes
    val velocidad: Float,  // distancia máxima que recorre, en dp
    val tamano: Float,     // radio inicial, en dp
    val vida: Float,       // parte de la animación que dura (0..1); las cortas se apagan antes
    val color: Color,
    val giro: Float        // cuánto rota mientras vuela (-1..1)
)

private val COLORES_CHISPAS = listOf(
    Color.White, Color(0xFFFFF3B0), Color(0xFFFFD54F), Naranja, Color(0xFFFF7EB6), Color(0xFF5FE8FF)
)

/** Cuánto caen las chispas (en dp) hasta el final, por efecto de la gravedad. */
private const val GRAVEDAD_DP = 90f

/**
 * Explosión de chispas que sale de un punto y se apaga sola. No intercepta toques.
 *
 * - `origen`: de dónde salen, como fracción del tamaño del componente (0.5, 0.5 = centro).
 * - `alcance` y `escalaTamano` multiplican cuánto se alejan y qué tan grandes son (1f = normal).
 * - Se dibuja sin recortar, así que pueden volar más allá de los bordes del componente.
 * - `onTerminado` se llama al apagarse la última (sirve para sacarla de la composición).
 */
@Composable
internal fun Chispas(
    modifier: Modifier = Modifier,
    origen: Offset = Offset(0.5f, 0.5f),
    cantidad: Int = 36,
    colores: List<Color> = COLORES_CHISPAS,
    duracionMs: Int = 1100,
    alcance: Float = 1f,
    escalaTamano: Float = 1f,
    onTerminado: () -> Unit = {}
) {
    val chispas = remember(cantidad) {
        List(cantidad) {
            Chispa(
                angulo = Random.nextFloat() * 6.2832f,
                velocidad = 90f + Random.nextFloat() * 200f,
                tamano = 3f + Random.nextFloat() * 5f,
                vida = 0.55f + Random.nextFloat() * 0.45f,
                color = colores.random(),
                giro = Random.nextFloat() * 2f - 1f
            )
        }
    }
    val progreso = remember { Animatable(0f) }
    val terminado by rememberUpdatedState(onTerminado)

    LaunchedEffect(Unit) {
        progreso.animateTo(1f, tween(durationMillis = duracionMs, easing = LinearEasing))
        terminado()
    }

    Canvas(modifier.fillMaxSize()) {
        val t = progreso.value
        val punto = Offset(size.width * origen.x, size.height * origen.y)

        chispas.forEach { c ->
            val tp = (t / c.vida).coerceIn(0f, 1f)
            if (tp >= 1f) return@forEach

            val avance = 1f - (1f - tp) * (1f - tp)           // sale rápido y frena (ease-out)
            val distancia = c.velocidad.dp.toPx() * avance * alcance
            val x = punto.x + cos(c.angulo) * distancia
            val y = punto.y + sin(c.angulo) * distancia + GRAVEDAD_DP.dp.toPx() * tp * tp
            val alfa = min(1f, (1f - tp) * 2.5f)              // se apaga recién al final
            val radio = c.tamano.dp.toPx() * escalaTamano * (1f - 0.6f * tp)
            val centro = Offset(x, y)
            val color = c.color.copy(alpha = alfa)

            // Destello en cruz que va girando, con un núcleo blanco
            rotate(degrees = c.giro * tp * 180f, pivot = centro) {
                val grosor = radio * 0.35f
                drawLine(color, Offset(x - radio, y), Offset(x + radio, y), grosor, StrokeCap.Round)
                drawLine(color, Offset(x, y - radio), Offset(x, y + radio), grosor, StrokeCap.Round)
            }
            drawCircle(Color.White.copy(alpha = alfa), radius = radio * 0.35f, center = centro)
        }
    }
}