package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.cartas.Rareza
import com.example.kronika.ui.components.efectos.Chispas
import com.example.kronika.ui.components.efectos.Explosion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val DURACION_MS = 1700
private const val DURACION_REDUCIDA_MS = 900
private const val INICIO_RUPTURA = 0.6f
private const val FRAGMENTOS = 6

private val AZUL_ESCUDO = Rareza.RARA.marco              // 7CC0FF -> 2797FF
private val AZUL_INTERIOR = Rareza.RARA.arte            // EAF5FF -> B3DAFF
private val BRILLO_HOLO = listOf(                         // reflejo tipo carta holográfica
    Color(0xFFFF7AC8), Color(0xFFFFE680), Color(0xFF7CFFB2), Color(0xFF7CC0FF), Color(0xFFC590FF), Color(0xFFFF7AC8)
)

private fun fase(t: Float, desde: Float, hasta: Float) = ((t - desde) / (hasta - desde)).coerceIn(0f, 1f)

/** Entra con un rebote suave (se pasa un poco y vuelve). */
private fun salidaConRebote(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

/**
 * "Otra chance": un escudo de la carta aparece con brillo holográfico, recibe el golpe del error (tiembla, se
 * agrieta) y estalla en fragmentos con una onda de luz. El error no cuenta. Dura menos de 2 segundos y no
 * bloquea los toques. Con `reducirAnimaciones` solo aparece y se desvanece.
 */
@Composable
internal fun EscudoOtraChance(
    reducirAnimaciones: Boolean,
    onTerminado: () -> Unit,
    modifier: Modifier = Modifier,
    tamano: Dp = 210.dp
) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(if (reducirAnimaciones) DURACION_REDUCIDA_MS else DURACION_MS, easing = LinearEasing))
        onTerminado()
    }
    val v = t.value

    // Textos: aparecen con el escudo y se van antes del final
    val alfaTexto = fase(v, 0.12f, 0.3f) * (1f - fase(v, 0.82f, 1f))
    val brillo = if (reducirAnimaciones) 0f else sin(fase(v, 0f, INICIO_RUPTURA) * PI.toFloat()) // pulso del halo

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Halo azul detrás del escudo
        Canvas(Modifier.fillMaxSize()) {
            val radio = size.minDimension * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(AZUL_ESCUDO.last().copy(alpha = 0.35f * brillo), Color.Transparent),
                    center = center, radius = radio
                ),
                radius = radio, center = center
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(tamano), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(tamano)) {
                    if (reducirAnimaciones) {
                        val a = fase(v, 0f, 0.3f) * (1f - fase(v, 0.7f, 1f))
                        dibujarEscudo(a, anguloHolo = 0f)
                    } else {
                        dibujarSecuencia(v)
                    }
                }
                if (!reducirAnimaciones && v >= INICIO_RUPTURA) {
                    // Onda de luz y chispas en el momento en que se rompe
                    Explosion(color = AZUL_ESCUDO.last(), modifier = Modifier.requiredSize(tamano * 1.7f), fuerza = 0.8f)
                    Chispas(
                        modifier = Modifier.requiredSize(tamano * 1.5f),
                        cantidad = 18,
                        colores = listOf(Color.White, AZUL_ESCUDO.first(), AZUL_ESCUDO.last()),
                        duracionMs = 800,
                        alcance = 0.6f,
                        escalaTamano = 0.9f
                    )
                }
            }
            Text(
                "¡Otra chance!",
                style = TextStyle(
                    color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(Color(0xCC0B2A4A), Offset(0f, 4f), 12f)
                ),
                modifier = Modifier.alpha(alfaTexto).offset(y = (-6).dp)
            )
            Text(
                "Este error no cuenta",
                style = TextStyle(
                    color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    shadow = Shadow(Color(0xCC0B2A4A), Offset(0f, 3f), 10f)
                ),
                modifier = Modifier.alpha(alfaTexto)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Dibujo
// ---------------------------------------------------------------------------------------------

/** Silueta del escudo en un cuadro de lado `s`: borde superior con una punta suave y base en punta. */
private fun siluetaEscudo(s: Float): Path = Path().apply {
    fun x(u: Float) = u * s
    moveTo(x(0.50f), x(0.02f))
    cubicTo(x(0.64f), x(0.10f), x(0.82f), x(0.14f), x(0.94f), x(0.14f))
    lineTo(x(0.94f), x(0.46f))
    cubicTo(x(0.94f), x(0.72f), x(0.76f), x(0.90f), x(0.50f), x(0.99f))
    cubicTo(x(0.24f), x(0.90f), x(0.06f), x(0.72f), x(0.06f), x(0.46f))
    lineTo(x(0.06f), x(0.14f))
    cubicTo(x(0.18f), x(0.14f), x(0.36f), x(0.10f), x(0.50f), x(0.02f))
    close()
}

/** Estrella de 4 puntas (destello) en el centro del escudo. */
private fun destello(centro: Offset, radio: Float): Path = Path().apply {
    val interior = radio * 0.28f
    for (i in 0 until 8) {
        val ang = (i * 45f - 90f) * PI.toFloat() / 180f
        val r = if (i % 2 == 0) radio else interior
        val p = Offset(centro.x + cos(ang) * r, centro.y + sin(ang) * r)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/** El escudo entero con todos sus detalles. `alfa` lo hace más o menos visible (para desvanecerlo). */
private fun DrawScope.dibujarEscudo(alfa: Float, anguloHolo: Float) {
    if (alfa <= 0f) return
    val s = size.minDimension
    val borde = siluetaEscudo(s)
    val interior = Path().apply {
        addPath(siluetaEscudo(s), Offset.Zero)
    }
    // Cuerpo: degradé azul
    drawPath(borde, Brush.verticalGradient(AZUL_ESCUDO, startY = 0f, endY = s), alpha = alfa)

    // Panel interior más claro (el escudo achicado hacia el centro)
    withTransform({
        scale(0.78f, 0.78f, pivot = Offset(s / 2f, s * 0.5f))
    }) {
        drawPath(interior, Brush.verticalGradient(AZUL_INTERIOR, startY = 0f, endY = s), alpha = alfa)
    }

    // Reflejo holográfico que gira dentro del escudo
    clipPath(borde) {
        rotate(anguloHolo, pivot = Offset(s / 2f, s / 2f)) {
            drawRect(
                brush = Brush.sweepGradient(BRILLO_HOLO.map { it.copy(alpha = 0.38f) }, center = Offset(s / 2f, s / 2f)),
                alpha = alfa
            )
        }
        // Franja de luz diagonal
        drawRect(
            brush = Brush.linearGradient(
                0.30f to Color.Transparent, 0.45f to Color.White.copy(alpha = 0.35f), 0.60f to Color.Transparent,
                start = Offset(0f, 0f), end = Offset(s, s)
            ),
            alpha = alfa
        )
    }

    // Destello central y contorno blanco
    drawPath(destello(Offset(s / 2f, s * 0.47f), s * 0.2f), Color.White, alpha = alfa)
    drawPath(
        borde, Color.White,
        style = Stroke(width = s * 0.035f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        alpha = alfa
    )
}

/** Toda la secuencia según el progreso `v` (0..1): entrada, golpe, grietas y estallido en fragmentos. */
private fun DrawScope.dibujarSecuencia(v: Float) {
    val s = size.minDimension
    val centroImpacto = Offset(s * 0.5f, s * 0.46f)
    val angHolo = v * 540f

    val entrada = fase(v, 0f, 0.22f)
    val golpe = fase(v, 0.40f, 0.52f)
    val grietas = fase(v, 0.46f, INICIO_RUPTURA)
    val ruptura = fase(v, INICIO_RUPTURA, 1f)

    if (ruptura <= 0f) {
        // Entra con rebote; al recibir el golpe tiembla de costado y se hunde un poco
        val escala = 0.3f + 0.7f * salidaConRebote(entrada)
        val temblor = sin(golpe * PI.toFloat() * 7f) * (1f - golpe) * s * 0.035f
        val hundido = 1f - 0.04f * sin(golpe * PI.toFloat())
        withTransform({
            translate(left = temblor, top = 0f)
            scale(escala * hundido, escala * hundido, pivot = Offset(s / 2f, s / 2f))
        }) {
            dibujarEscudo(alfa = entrada.coerceIn(0f, 1f), anguloHolo = angHolo)
            if (grietas > 0f) dibujarGrietas(centroImpacto, grietas)
        }
        return
    }

    // Estallido: cada fragmento sale hacia afuera, gira, cae un poco y se desvanece
    val ease = 1f - (1f - ruptura).pow(3)
    val alfa = (1f - ruptura.pow(1.6f)).coerceIn(0f, 1f)
    val angulos = angulosDeCorte()
    for (i in 0 until FRAGMENTOS) {
        val a0 = angulos[i]
        val a1 = angulos[i + 1]
        val medio = (a0 + a1) / 2f
        val fuerza = s * (0.50f + 0.12f * (i % 3))
        val dx = cos(medio) * fuerza * ease
        val dy = sin(medio) * fuerza * ease + s * 0.35f * ruptura.pow(2)
        val giro = (if (i % 2 == 0) 1f else -1f) * (14f + 7f * i) * ease
        withTransform({
            translate(dx, dy)
            rotate(giro, pivot = centroImpacto)
        }) {
            clipPath(cuña(centroImpacto, a0, a1, s * 2f)) {
                dibujarEscudo(alfa = alfa, anguloHolo = angHolo)
            }
        }
    }
}

/** Ángulos (en radianes) de las líneas de corte desde el punto de impacto; el último repite el primero + 360°. */
private fun angulosDeCorte(): List<Float> {
    // Cortes algo irregulares para que los pedazos no sean todos iguales
    val grados = listOf(-80f, -22f, 38f, 100f, 160f, 218f)
    val lista = grados.map { it * PI.toFloat() / 180f }
    return lista + (lista.first() + 2f * PI.toFloat())
}

private fun cuña(centro: Offset, a0: Float, a1: Float, radio: Float): Path = Path().apply {
    fillType = PathFillType.NonZero
    moveTo(centro.x, centro.y)
    // Puntos intermedios para que el borde de la cuña siga siendo recto aunque el ángulo sea grande
    val pasos = 4
    for (k in 0..pasos) {
        val a = a0 + (a1 - a0) * k / pasos
        lineTo(centro.x + cos(a) * radio, centro.y + sin(a) * radio)
    }
    close()
}

/** Grietas en zigzag que salen del punto de impacto y crecen con `progreso` (0..1). */
private fun DrawScope.dibujarGrietas(centro: Offset, progreso: Float) {
    val s = size.minDimension
    val angulos = angulosDeCorte().take(FRAGMENTOS)
    for ((i, a) in angulos.withIndex()) {
        val largo = s * 0.62f * progreso
        val dirX = cos(a)
        val dirY = sin(a)
        val perpX = -dirY
        val perpY = dirX
        val camino = Path().apply {
            moveTo(centro.x, centro.y)
            val pasos = 4
            for (k in 1..pasos) {
                val d = largo * k / pasos
                val desvio = (if ((k + i) % 2 == 0) 1f else -1f) * s * 0.02f
                lineTo(centro.x + dirX * d + perpX * desvio, centro.y + dirY * d + perpY * desvio)
            }
        }
        drawPath(camino, Color(0xFF0B2A4A).copy(alpha = 0.55f), style = Stroke(width = s * 0.022f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(camino, Color.White, style = Stroke(width = s * 0.008f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}