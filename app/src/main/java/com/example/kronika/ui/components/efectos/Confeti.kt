package com.example.kronika.ui.components.efectos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Verde
import kotlin.math.sin
import kotlin.random.Random


private class Particula(
    val x: Float,          // posición horizontal, 0..1
    val duracion: Float,   // parte de la animación que tarda en caer
    val retraso: Float,    // parte de la animación que espera antes de empezar
    val ancho: Float,
    val alto: Float,
    val color: Color,
    val vueltas: Float,
    val fase: Float,
    val ondulacion: Float
)

private val COLORES_CONFETI = listOf(Naranja, Azul, Verde, Color(0xFFFFE680), Color(0xFFFF7EB6))

/** Confeti que cae una sola vez (unos 3,6 s) y desaparece. No intercepta toques. */
@Composable
internal fun Confeti(cantidad: Int) {
    val particulas = remember(cantidad) {
        List(cantidad) {
            Particula(
                x = Random.nextFloat(),
                duracion = 0.4f + Random.nextFloat() * 0.3f,
                retraso = Random.nextFloat() * 0.3f,           // retraso + duración <= 1: todas terminan de caer
                ancho = 8f + Random.nextFloat() * 8f,
                alto = 5f + Random.nextFloat() * 6f,
                color = COLORES_CONFETI.random(),
                vueltas = 1f + Random.nextFloat() * 3f,
                fase = Random.nextFloat() * 6.28f,
                ondulacion = 0.02f + Random.nextFloat() * 0.04f
            )
        }
    }
    val progreso = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progreso.animateTo(1f, tween(durationMillis = 3600, easing = LinearEasing)) }

    Canvas(Modifier.fillMaxSize()) {
        val t = progreso.value
        particulas.forEach { p ->
            val tp = (t - p.retraso) / p.duracion
            if (tp <= 0f || tp >= 1f) return@forEach
            val x = size.width * (p.x + p.ondulacion * sin(p.fase + tp * 10f))
            val y = -20f + (size.height + 40f) * tp
            val alfa = minOf(1f, (1f - tp) * 4f)     // se desvanece solo al final de la caída
            rotate(degrees = tp * 360f * p.vueltas, pivot = Offset(x, y)) {
                drawRect(
                    color = p.color.copy(alpha = alfa),
                    topLeft = Offset(x - p.ancho / 2, y - p.alto / 2),
                    size = Size(p.ancho, p.alto)
                )
            }
        }
    }
}