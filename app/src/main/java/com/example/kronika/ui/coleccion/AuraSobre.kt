package com.example.kronika.ui.coleccion

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.kronika.ui.components.Rayos

/** Dorado cálido del aura (el de la referencia). */
internal val DoradoAura = Color(0xFFFFC94D)

/** Cuántas copias agrandadas del sobre forman el contorno luminoso, y cuánto crece cada una. */
private const val CAPAS_CONTORNO = 9
private const val CRECIMIENTO_CAPA = 0.03f
private const val ALFA_CAPA = 0.20f

private const val CANTIDAD_RAYOS = 10
private val ALCANCE_RAYOS = 420.dp
private const val GIRO_RAYOS_MS = 120_000

/**
 * Aura de luz detrás del sobre cerrado, como la de la referencia:
 *
 * 1) Haces de luz que salen del centro y se apagan con la distancia (`Rayos`).
 * 2) Un halo blando.
 * 3) Un contorno luminoso que sigue la silueta del sobre: copias del mismo dibujo, teñidas de `color`,
 *    cada una un poco más grande y más tenue que la anterior.
 *
 * Tiene que ocupar exactamente el mismo lugar que el sobre (mismo tamaño y proporción), por eso recibe
 * el mismo drawable. `intensidad` (0..1) se lee al dibujar, no al componer, así se puede animar cada
 * fotograma sin recomponer. Todas las capas usan `ModulateAlpha`: la transparencia no genera una capa
 * aparte recortada, y la luz puede salirse de los bordes del componente.
 */
@Composable
internal fun AuraSobre(
    @DrawableRes sobre: Int,
    color: Color,
    intensidad: () -> Float,
    reducirAnimaciones: Boolean,
    modifier: Modifier = Modifier
) {
    val painter = painterResource(sobre)

    Box(modifier) {
        // 1) Haces de luz
        Box(
            Modifier.matchParentSize().graphicsLayer {
                alpha = intensidad().coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
        ) {
            Rayos(
                modifier = Modifier.matchParentSize(),
                color = lerp(color, Color.White, 0.55f),
                cantidad = CANTIDAD_RAYOS,
                opacidad = 0.24f,
                anchoRelativo = 0.45f,
                alcanceRadial = ALCANCE_RAYOS,
                duracionGiroMs = if (reducirAnimaciones) 0 else GIRO_RAYOS_MS
            )
        }

        // 2) Halo blando
        Box(
            Modifier.matchParentSize().drawBehind {
                val i = intensidad().coerceIn(0f, 1f)
                if (i <= 0f) return@drawBehind
                val radio = size.width * 1.05f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = 0.55f * i),
                            color.copy(alpha = 0.18f * i),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radio
                    ),
                    radius = radio
                )
            }
        )

        // 3) Contorno luminoso con la forma del sobre
        repeat(CAPAS_CONTORNO) { k ->
            val resto = 1f - k / CAPAS_CONTORNO.toFloat()   // 1 en la más cercana al sobre, → 0 en la última
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = ColorFilter.tint(color),       // solo la silueta, de un color liso
                modifier = Modifier.matchParentSize().graphicsLayer {
                    val e = 1f + CRECIMIENTO_CAPA * (k + 1)
                    scaleX = e
                    scaleY = e
                    alpha = (intensidad() * ALFA_CAPA * resto * resto).coerceIn(0f, 1f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                }
            )
        }
    }
}