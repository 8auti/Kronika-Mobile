package com.example.kronika.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Rayos de sol: franjas translúcidas que salen de un punto y cubren todo el componente.
 * Pensados como fondo de pantallas de celebración (ascenso de liga, logros, etc.). No interceptan toques.
 *
 * - `origen`: de dónde salen, como fracción del tamaño del componente (0.5, 0.5 = centro).
 * - `cantidad`: cuántos rayos hay. Cada rayo ocupa `anchoRelativo` de su sector; el resto es hueco.
 * - `opacidad`: alfa de `color` en los rayos (0.16 = sutil).
 * - `desvanecer`: tramo de la altura (fracciones de 0 a 1, de arriba hacia abajo) en el que los rayos
 *   pasan de `opacidad` a transparentes. null = no se desvanecen.
 * - `alcanceRadial`: si se indica, los rayos son más intensos cerca del origen y se apagan por completo a
 *   esa distancia (como un haz de luz). Tiene prioridad sobre `desvanecer`.
 * - `duracionGiroMs`: lo que tarda en dar una vuelta completa. 0 = quietos.
 *
 * Con el giro en marcha, el ángulo se suma a mano en vez de rotar el canvas: si se rotara, el
 * degradado de desvanecido también giraría.
 */
@Composable
internal fun Rayos(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    origen: Offset = Offset(0.5f, 0.5f),
    cantidad: Int = 8,
    opacidad: Float = 0.16f,
    anchoRelativo: Float = 0.5f,
    desvanecer: ClosedFloatingPointRange<Float>? = 0.45f..0.8f,
    alcanceRadial: Dp? = null,
    duracionGiroMs: Int = 90_000
) {
    val girar = duracionGiroMs > 0
    val transicion = rememberInfiniteTransition(label = "giroRayos")
    val giro = transicion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (girar) duracionGiroMs else 1, easing = LinearEasing)),
        label = "anguloRayos"
    )

    Canvas(modifier) {
        // El estado se lee aquí dentro: el giro redibuja sin recomponer, y si no gira no hay lectura.
        val angulo = if (girar) giro.value else 0f

        val centro = Offset(size.width * origen.x, size.height * origen.y)
        val radio = hypot(size.width, size.height) * 1.2f   // de sobra para salirse del componente
        val sector = 360f / cantidad
        val ancho = sector * anchoRelativo.coerceIn(0f, 1f)

        val colorRayo = color.copy(alpha = opacidad)
        val pincel = if (alcanceRadial != null) {
            Brush.radialGradient(
                0f to colorRayo,
                0.5f to colorRayo.copy(alpha = opacidad * 0.55f),
                1f to Color.Transparent,
                center = centro,
                radius = alcanceRadial.toPx()
            )
        } else if (desvanecer != null) {
            Brush.verticalGradient(
                0f to colorRayo,
                desvanecer.start to colorRayo,
                desvanecer.endInclusive to Color.Transparent,
                startY = 0f,
                endY = size.height
            )
        } else {
            Brush.linearGradient(listOf(colorRayo, colorRayo))
        }

        for (i in 0 until cantidad) {
            // Con angulo = 0, un rayo queda centrado hacia arriba (-90°)
            val desde = Math.toRadians((angulo - 90f - ancho / 2f + i * sector).toDouble())
            val hasta = Math.toRadians((angulo - 90f + ancho / 2f + i * sector).toDouble())
            val rayo = Path().apply {
                moveTo(centro.x, centro.y)
                lineTo(centro.x + radio * cos(desde).toFloat(), centro.y + radio * sin(desde).toFloat())
                lineTo(centro.x + radio * cos(hasta).toFloat(), centro.y + radio * sin(hasta).toFloat())
                close()
            }
            drawPath(rayo, pincel)
        }
    }
}