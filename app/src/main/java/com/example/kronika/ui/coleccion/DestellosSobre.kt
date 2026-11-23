package com.example.kronika.ui.coleccion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import kotlin.math.floor
import kotlin.math.sin

/** Cuántos destellos flotan alrededor del sobre (no todos a la vez: ver `densidad`). */
private const val DESTELLOS_AMBIENTE = 22

/** Cuántos destellos salen por la abertura mientras se rasga. */
private const val DESTELLOS_RASGADO = 14

private const val PI_F = 3.1415927f

private val Crema = Color(0xFFFFF3B0)

/**
 * Número "al azar" repetible entre 0 y 1: la misma semilla da siempre el mismo valor. Sirve para que
 * cada partícula, en cada vuelta de su ciclo, tenga su propia posición sin guardar estado ni crear objetos.
 */
private fun azar(semilla: Int): Float {
    var x = semilla * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    x = x xor (x ushr 16)
    return (x and 0x7FFFFFFF) / 2147483647f
}

/**
 * Destellos chiquitos que se desprenden del sobre:
 *
 * 1) Ambiente: brillan, suben despacito y se apagan alrededor del sobre. Cada uno vive su propio ciclo con
 *    su propia fase, y en cada vuelta reaparece en otro lugar. Nacen y mueren con tamaño y brillo en cero,
 *    así que no hay saltos. Con `avance` (0..1) del rasgado salen más.
 * 2) Rasgado: saltan hacia arriba desde la parte ya abierta, teñidos con `colorLuz`.
 *
 * `tiempo` es un reloj en segundos que no se reinicia; `alfaGlobal` los apaga a todos de a poco (0..1).
 * `camino` es un `Path` que se reutiliza en cada destello para no crear uno nuevo por cuadro.
 */
internal fun DrawScope.dibujarDestellos(
    tiempo: Float,
    avance: Float,
    x0: Float,
    x1: Float,
    yCorte: Float,
    colorLuz: Color,
    alfaGlobal: Float,
    camino: Path
) {
    if (alfaGlobal <= 0f) return
    val w = size.width
    val h = size.height

    // 1) Ambiente
    val densidad = 0.55f + 0.45f * avance
    for (i in 0 until DESTELLOS_AMBIENTE) {
        // Cada partícula entra y sale gradualmente según su "umbral", sin aparecer de golpe
        val presente = ((densidad - azar(i * 11 + 3)) * 6f).coerceIn(0f, 1f)
        if (presente <= 0f) continue

        val periodo = 2.4f + 2.2f * azar(i * 11 + 1)
        val ciclo = tiempo / periodo + azar(i * 11 + 2)
        val vuelta = floor(ciclo).toInt()
        val p = ciclo - vuelta                                   // 0..1 dentro de su vuelta
        val semilla = i * 7919 + vuelta * 104729

        val vida = sin(p * PI_F)                                 // 0 → 1 → 0
        val x = w * (0.04f + 0.92f * azar(semilla + 1)) +
                sin(p * 2f * PI_F + azar(semilla + 4) * 2f * PI_F) * w * 0.012f
        val y = h * (0.06f + 0.88f * azar(semilla + 2)) - p * h * (0.05f + 0.07f * azar(semilla + 5))
        val radio = w * (0.014f + 0.026f * azar(semilla + 3)) * (0.35f + 0.65f * vida)
        val color = if (azar(semilla + 6) < 0.7f) Color.White else Crema

        dibujarDestello(Offset(x, y), radio, color, alfaGlobal * presente * vida, camino)
    }

    // 2) Saltan por la abertura mientras se rasga
    val actividad = ((avance - 0.03f) * 5f).coerceIn(0f, 1f)
    if (actividad > 0f && x1 > x0) {
        val colorChispa = lerp(colorLuz, Color.White, 0.55f)
        for (i in 0 until DESTELLOS_RASGADO) {
            val periodo = 0.9f + 0.9f * azar(i * 13 + 101)
            val ciclo = tiempo / periodo + azar(i * 13 + 102)
            val vuelta = floor(ciclo).toInt()
            val p = ciclo - vuelta
            val semilla = i * 6007 + vuelta * 92821 + 500

            val vida = sin(p * PI_F)
            val x = x0 + (x1 - x0) * azar(semilla + 1) + (azar(semilla + 2) - 0.5f) * w * 0.25f * p
            val y = yCorte - p * h * (0.08f + 0.16f * azar(semilla + 3))
            val radio = w * (0.010f + 0.018f * azar(semilla + 4)) * (0.4f + 0.6f * vida)

            dibujarDestello(Offset(x, y), radio, colorChispa, alfaGlobal * actividad * vida, camino)
        }
    }
}

/**
 * Un destello: estrella de cuatro puntas con los lados curvados hacia adentro, un núcleo blanco y un
 * halo blando alrededor.
 */
private fun DrawScope.dibujarDestello(c: Offset, r: Float, color: Color, alfa: Float, camino: Path) {
    if (alfa <= 0.01f || r <= 0.5f) return

    // Halo
    val radioHalo = r * 2f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.45f * alfa), Color.Transparent),
            center = c,
            radius = radioHalo
        ),
        radius = radioHalo,
        center = c
    )

    // Estrella: de punta a punta pasando por un punto de control cerca del centro
    val k = r * 0.17f
    camino.reset()
    camino.moveTo(c.x, c.y - r)
    camino.quadraticBezierTo(c.x + k, c.y - k, c.x + r, c.y)
    camino.quadraticBezierTo(c.x + k, c.y + k, c.x, c.y + r)
    camino.quadraticBezierTo(c.x - k, c.y + k, c.x - r, c.y)
    camino.quadraticBezierTo(c.x - k, c.y - k, c.x, c.y - r)
    camino.close()
    drawPath(camino, color.copy(alpha = alfa))

    // Núcleo
    drawCircle(Color.White.copy(alpha = alfa), radius = r * 0.22f, center = c)
}