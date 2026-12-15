package com.example.kronika.ui.curso

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Size
import com.example.kronika.ui.theme.elegirModo
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kronika.ui.nodo.TIPO_LECTURA
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro

private val EstrellaGanada = Color(0xFFFFC83D)
private const val BRECHA_GRADOS = 20f   // hueco entre los tramos del borde
private val DoradoOscuro = Color(0xFFD99A00)

/**
 * Nodo del mapa: un círculo con relieve y, adentro, el ícono de su tipo.
 * Completado: azul con su ícono (y el borde en tres tramos si da estrellas) | Actual: naranja con play, flotando | Bloqueado: gris con candado.
 * Se dibuja ocupando todo el espacio que le den (cuadrado).
 */
@Composable
internal fun NodoIlustrado(
    tipo: String,
    estado: EstadoNodo,
    titulo: String,
    animar: Boolean,
    tamanoIcono: Dp,
    estrellas: Int? = null,   // si el nodo da estrellas: cuántas se ganaron (null = sin estrellas)
    modifier: Modifier = Modifier
) {
    // Color del borde y del ícono (el relleno de adentro depende del tema)
    val acento = when (estado) {
        EstadoNodo.COMPLETADO -> Azul
        EstadoNodo.ACTUAL -> Naranja
        EstadoNodo.BLOQUEADO -> GrisClaro
    }
    // Relleno de adentro: según el tema (claro u oscuro); el bloqueado, un poco más apagado
    val relleno = if (estado == EstadoNodo.BLOQUEADO) elegirModo(Color(0xFFF1F3F5), Color(0xFF252A2E))
    else elegirModo(Color.White, Color(0xFF2B3035))
    val estrellaVacia = elegirModo(Color(0xFFCED4DA), Color(0xFF495057))
    val relieve = when (estado) {
        EstadoNodo.COMPLETADO -> AzulClaro
        EstadoNodo.ACTUAL -> NaranjaClaro
        EstadoNodo.BLOQUEADO -> GrisClaro.copy(alpha = 0.55f)
    }
    val icono = when (estado) {
        EstadoNodo.COMPLETADO -> iconoDeTipo(tipo)
        EstadoNodo.ACTUAL -> Icons.Default.PlayArrow
        EstadoNodo.BLOQUEADO -> Icons.Default.Lock
    }

    // El nodo que sigue flota suavemente; se lee al dibujar, así que no recompone
    val flote = if (animar && estado == EstadoNodo.ACTUAL) {
        rememberInfiniteTransition(label = "flote").animateFloat(
            initialValue = 0f,
            targetValue = -4f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "flote"
        )
    } else {
        null
    }

    Box(
        modifier = modifier.graphicsLayer { translationY = (flote?.value ?: 0f) * density },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radio = size.minDimension / 2 - 6.dp.toPx()
            val centro = center
            // relieve: el mismo círculo, más claro, asomando por debajo
            //drawCircle(relieve, radio, centro + Offset(0f, 5.dp.toPx()))
            // borde de color y relleno blanco
            if (estrellas == null) {
                drawCircle(acento, radio, centro)
            } else {
                // El borde se parte en tres tramos, uno por estrella: dorado si se ganó, gris si no
                val grosor = 5.dp.toPx()
                val r = radio - grosor / 2
                repeat(3) { i ->
                    drawArc(
                        color = if (i < estrellas) Azul else estrellaVacia,
                        startAngle = -90f + i * 120f + BRECHA_GRADOS / 2,
                        sweepAngle = 120f - BRECHA_GRADOS,
                        useCenter = false,
                        topLeft = Offset(centro.x - r, centro.y - r),
                        size = Size(2 * r, 2 * r),
                        style = Stroke(width = grosor, cap = StrokeCap.Round)
                    )
                }
            }
            drawCircle(relleno, radio - 5.dp.toPx(), centro)
        }
        Icon(
            imageVector = icono,
            contentDescription = titulo,
            tint = acento,
            modifier = Modifier.size(tamanoIcono)
        )
        // Las lecturas no dan estrellas: ahí la medallita con el tilde es la señal de completado
        if (estado == EstadoNodo.COMPLETADO && tipo == TIPO_LECTURA) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(DoradoOscuro),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}