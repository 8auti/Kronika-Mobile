package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private fun fase(t: Float, desde: Float, hasta: Float) = ((t - desde) / (hasta - desde)).coerceIn(0f, 1f)
private fun salida(x: Float) = 1f - (1f - x).pow(3)
private fun rad(grados: Float) = grados * PI.toFloat() / 180f

/**
 * Efectos que se ven SOBRE una opción de la trivia cuando una carta actúa en ella:
 *  - `descartada`: la opción se rompe en pedazos con humo (Descarte y 50/50);
 *  - `revelada`: la opción correcta recibe un barrido de luz, ondas doradas y destellos (Visión).
 * Solo se disparan cuando el valor CAMBIA a true mientras se ve la pantalla (no al volver a una pregunta que ya
 * lo tenía). Se dibujan sin recortar, así que se asoman un poco por fuera de la tarjeta. No tocan nada.
 * Poné este componente dentro de un Box con `Modifier.matchParentSize()` encima de la tarjeta.
 */
@Composable
internal fun EfectoSobreOpcion(
    descartada: Boolean,
    revelada: Boolean,
    reducirAnimaciones: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier) {
        Disparador(descartada, reducirAnimaciones) { fin -> RafagaRotura(fin) }
        Disparador(revelada, reducirAnimaciones) { fin -> RafagaLuz(fin) }
    }
}

/** Muestra `contenido` una vez cada vez que `activo` pasa de false a true (la primera composición no cuenta). */
@Composable
private fun Disparador(
    activo: Boolean,
    reducirAnimaciones: Boolean,
    contenido: @Composable (onTerminado: () -> Unit) -> Unit
) {
    var antes by remember { mutableStateOf(activo) }
    var cuenta by remember { mutableIntStateOf(0) }
    var mostrando by remember { mutableStateOf(false) }
    LaunchedEffect(activo) {
        if (activo && !antes && !reducirAnimaciones) {
            cuenta++
            mostrando = true
        }
        antes = activo
    }
    if (mostrando) key(cuenta) { contenido { mostrando = false } }
}

@Composable
private fun Rafaga(duracionMs: Int, onTerminado: () -> Unit, dibujo: DrawScope.(Float) -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(duracionMs, easing = LinearEasing))
        onTerminado()
    }
    Canvas(Modifier.fillMaxSize()) { dibujo(t.value) }
}

// ---------------------------------------------------------------------------------------------
// ROTURA: la tarjeta estalla en pedacitos y humo
// ---------------------------------------------------------------------------------------------

private val PEDAZOS = listOf(Color(0xFF9CA3AF), Color(0xFFFF9F1C), Color(0xFFE63946), Color(0xFFFFD166))

@Composable
private fun RafagaRotura(onTerminado: () -> Unit) = Rafaga(750, onTerminado) { v ->
    val w = size.width
    val h = size.height
    val radio = 8.dp.toPx()

    // Destello blanco rápido sobre la tarjeta
    val flash = 1f - fase(v, 0f, 0.25f)
    if (flash > 0f) {
        drawRoundRect(Color.White.copy(alpha = 0.65f * flash), size = size, cornerRadius = CornerRadius(radio))
    }
    // Onda: el contorno se expande y se apaga
    val onda = fase(v, 0f, 0.5f)
    if (onda in 0.001f..0.999f) {
        val e = 26.dp.toPx() * salida(onda)
        drawRoundRect(
            Color(0xFFFFD166).copy(alpha = 0.8f * (1f - onda)),
            topLeft = Offset(-e, -e), size = Size(w + 2 * e, h + 2 * e),
            cornerRadius = CornerRadius(radio + e), style = Stroke(width = 3.dp.toPx() * (1f - onda) + 1f)
        )
    }
    // Humo
    val pHumo = fase(v, 0.08f, 1f)
    for (i in 0 until 5) {
        val x = w * (0.12f + 0.19f * i)
        val y = h * 0.5f - h * 0.35f * salida(pHumo) * (0.8f + 0.1f * (i % 3))
        drawCircle(
            Color(0xFF9CA3AF).copy(alpha = 0.45f * (1f - pHumo)),
            radius = h * (0.16f + 0.22f * pHumo), center = Offset(x, y)
        )
    }
    // Pedazos: salen desde la tarjeta hacia afuera, giran y caen
    val p = fase(v, 0.02f, 1f)
    for (i in 0 until 26) {
        val x0 = w * (0.06f + 0.88f * ((i * 0.618f) % 1f))
        val y0 = h * (0.2f + 0.6f * ((i * 0.377f) % 1f))
        var dx = x0 - w / 2f
        var dy = y0 - h / 2f
        val largo = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
        dx /= largo; dy /= largo
        val vel = h * (0.7f + 0.7f * ((i * 0.29f) % 1f))
        val x = x0 + dx * vel * salida(p) * 0.8f
        val y = y0 + dy * vel * salida(p) * 0.5f - h * 0.25f * salida(p) + h * 1.7f * p.pow(2)
        val lado = (4f + 5f * ((i * 0.53f) % 1f)).dp.toPx()
        val alfa = 1f - fase(p, 0.55f, 1f)
        withTransform({ translate(x, y); rotate(i * 53f + 420f * p * (if (i % 2 == 0) 1f else -1f), Offset.Zero) }) {
            drawRoundRect(
                PEDAZOS[i % PEDAZOS.size].copy(alpha = alfa),
                topLeft = Offset(-lado / 2f, -lado / 2f), size = Size(lado, lado * 0.7f),
                cornerRadius = CornerRadius(lado * 0.2f)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// LUZ: la opción correcta se ilumina (clarividencia)
// ---------------------------------------------------------------------------------------------

private val DORADO = Color(0xFFFFE680)

private fun estrella4(c: Offset, r: Float) = Path().apply {
    for (i in 0 until 8) {
        val ang = rad(i * 45f - 90f)
        val rr = if (i % 2 == 0) r else r * 0.28f
        val p = Offset(c.x + cos(ang) * rr, c.y + sin(ang) * rr)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

@Composable
private fun RafagaLuz(onTerminado: () -> Unit) = Rafaga(950, onTerminado) { v ->
    val w = size.width
    val h = size.height
    val radio = 8.dp.toPx()
    val forma = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, w, h, CornerRadius(radio)))
    }

    // Resplandor interior que sube y baja
    val brillo = sin(PI.toFloat() * fase(v, 0f, 0.85f))
    drawRoundRect(DORADO.copy(alpha = 0.22f * brillo), size = size, cornerRadius = CornerRadius(radio))

    // Barrido de luz de izquierda a derecha
    val p = salida(fase(v, 0.04f, 0.62f))
    val xc = -0.25f * w + 1.5f * w * p
    clipPath(forma) {
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.75f), DORADO.copy(alpha = 0.55f), Color.Transparent),
                startX = xc - 0.22f * w, endX = xc + 0.22f * w
            )
        )
    }
    // Dos ondas doradas que salen del contorno
    for (k in 0..1) {
        val o = fase(v, 0.12f + 0.22f * k, 0.72f + 0.22f * k)
        if (o in 0.001f..0.999f) {
            val e = 14.dp.toPx() * salida(o)
            drawRoundRect(
                DORADO.copy(alpha = 0.85f * (1f - o)),
                topLeft = Offset(-e, -e), size = Size(w + 2 * e, h + 2 * e),
                cornerRadius = CornerRadius(radio + e), style = Stroke(width = 2.5.dp.toPx())
            )
        }
    }
    // Destellos que suben por los bordes
    val q = fase(v, 0.25f, 1f)
    if (q > 0f) {
        for (i in 0 until 8) {
            val x = w * (0.08f + 0.84f * (i / 7f))
            val y = (if (i % 2 == 0) 0f else h) - h * (0.25f + 0.1f * (i % 3)) * q
            val tam = (5f + 3f * (i % 3)).dp.toPx() * sin(PI.toFloat() * q)
            if (tam > 0f) drawPath(estrella4(Offset(x, y), tam), Color.White.copy(alpha = 0.95f))
        }
    }
}
