package com.example.kronika.ui.components.insignias

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kronika.R
import kotlin.math.cos
import kotlin.math.sin

/**
 * Medalla de una liga: heptágono redondeado con marco intermedio, centro oscuro, relieve
 * oscuro abajo y la estrella `kid_star` (R.drawable.ic_kid_star) en el centro.
 *
 * Los 3 tonos salen del color de la liga (`liga.fondo`), así que una liga nueva funciona
 * sin tocar nada aquí. Si alguna se ve rara, se pueden fijar colores propios en LigaUi.
 *
 * @param ancho ancho total de la medalla; el alto se calcula solo (incluye el relieve).
 * @param conBrillo si es true, un destello diagonal cruza la medalla cada unos segundos.
 */
@Composable
fun InsigniaLiga(
    liga: LigaUi,
    modifier: Modifier = Modifier,
    ancho: Dp = 180.dp,
    conBrillo: Boolean = false
) {
    val marco = liga.fondo                                // tono intermedio
    val oscuro = lerp(liga.fondo, Color.Black, 0.28f)     // tono más oscuro (centro y relieve)
    val estrella = lerp(liga.fondo, Color.White, 0.65f)   // tono claro

    // El heptágono mide 0.975 * radio de semiancho; el resto del alto es el relieve.
    val radio = ancho / 2f / 0.975f
    val tamanoEstrella = ancho * 0.42f

    Box(modifier.size(width = ancho, height = ancho * 1.04f)) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.width / 2f / 0.975f
            val c = Offset(size.width / 2f, r)
            val profundidad = r * 0.12f
            val esquina = 0.18f

            val exterior = puntosPoligono(c, r, 7)
            // 1) relieve: la misma forma desplazada hacia abajo, en el tono más oscuro
            drawPath(
                caminoRedondeado(exterior.map { it + Offset(0f, profundidad) }, esquina),
                oscuro
            )
            // 2) marco en el tono intermedio
            drawPath(caminoRedondeado(exterior, esquina), marco)
            // 3) centro en el tono más oscuro
            drawPath(caminoRedondeado(puntosPoligono(c, r * 0.82f, 7), esquina), oscuro)
        }
        // 4) estrella centrada en el heptágono (no en el alto total, que incluye el relieve)
        Icon(
            painter = painterResource(R.drawable.ic_kid_star),
            contentDescription = "Liga ${liga.nombre}",
            tint = estrella,
            modifier = Modifier
                .size(tamanoEstrella)
                .offset(x = (ancho - tamanoEstrella) / 2f, y = radio - tamanoEstrella / 2f)
        )
        // 5) brillo: un destello que cruza la medalla (encima de la estrella, recortado a su forma)
        if (conBrillo) Brillo()
    }
}

/**
 * Destello diagonal de arriba-izquierda a abajo-derecha, recortado al heptágono.
 * Dura ~1.1 s y descansa ~2 s antes de repetirse.
 */
@Composable
private fun Brillo() {
    val transicion = rememberInfiniteTransition(label = "brillo")
    val progreso by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 3200
                0f at 0 using FastOutSlowInEasing
                1f at 1100
                1f at 3200
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "progresoBrillo"
    )

    Canvas(Modifier.fillMaxSize()) {
        val r = size.width / 2f / 0.975f
        val forma = caminoRedondeado(puntosPoligono(Offset(size.width / 2f, r), r, 7), 0.18f)

        // El destello es una franja (gradiente transparente → blanco → transparente) que avanza
        // por la diagonal; se lee `progreso` aquí dentro para animar sin recomponer.
        val banda = size.width * 0.45f
        val centro = -banda + (size.width + size.height + 2f * banda) * progreso
        val t = (centro - banda) / 2f
        val pincel = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
            start = Offset(t, t),
            end = Offset(t + banda, t + banda)
        )
        clipPath(forma) { drawRect(pincel) }
    }
}

/** Vértices de un polígono regular con una punta hacia arriba. */
private fun puntosPoligono(c: Offset, radio: Float, lados: Int): List<Offset> =
    List(lados) { i ->
        val a = Math.toRadians(360.0 / lados * i - 90.0)
        Offset(c.x + radio * cos(a).toFloat(), c.y + radio * sin(a).toFloat())
    }

/** Une los puntos redondeando cada esquina; `redondeo` es la fracción de arista que se come (0..0.5). */
private fun caminoRedondeado(p: List<Offset>, redondeo: Float): Path {
    val camino = Path()
    val n = p.size
    for (i in 0 until n) {
        val anterior = p[(i + n - 1) % n]
        val v = p[i]
        val siguiente = p[(i + 1) % n]
        val a = v + (anterior - v) * redondeo
        val b = v + (siguiente - v) * redondeo
        if (i == 0) camino.moveTo(a.x, a.y) else camino.lineTo(a.x, a.y)
        camino.quadraticBezierTo(v.x, v.y, b.x, b.y)
    }
    camino.close()
    return camino
}