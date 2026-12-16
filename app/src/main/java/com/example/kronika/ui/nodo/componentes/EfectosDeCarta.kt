package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.components.efectos.Chispas
import com.example.kronika.ui.nodo.EfectoCarta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

private const val DURACION_MS = 950
private const val DURACION_REDUCIDA_MS = 700

private fun fase(t: Float, desde: Float, hasta: Float) = ((t - desde) / (hasta - desde)).coerceIn(0f, 1f)
private fun salida(x: Float) = 1f - (1f - x).pow(3)
private fun rad(grados: Float) = grados * PI.toFloat() / 180f

/**
 * Animación que acompaña a cada carta del duelo (menos Otra chance, que tiene su propio escudo):
 * Descarte = explosión, 50/50 = corte en diagonal, Visión = ojo que se abre con rayos de luz.
 * Va por encima del juego, no bloquea los toques y dura menos de un segundo.
 * Con `reducirAnimaciones` solo se ve el texto, sin movimiento.
 */
@Composable
internal fun EfectoDeCarta(
    efecto: EfectoCarta,
    reducirAnimaciones: Boolean,
    onTerminado: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (efecto) {
        EfectoCarta.DESCARTE -> MarcoEfecto(
            titulo = "¡Descarte!", subtitulo = "Una opción menos",
            colorSombra = Color(0xCC4A1A0B), reducirAnimaciones = reducirAnimaciones,
            onTerminado = onTerminado, modifier = modifier,
            dibujo = { v -> dibujarExplosion(v) }
        )

        EfectoCarta.CINCUENTA -> MarcoEfecto(
            titulo = "¡50/50!", subtitulo = "Dos opciones menos",
            colorSombra = Color(0xCC2A0B4A), reducirAnimaciones = reducirAnimaciones,
            onTerminado = onTerminado, modifier = modifier,
            dibujo = { v -> dibujarCorte(v) },
            extra = { v -> MitadesCincuenta(v) }
        )

        EfectoCarta.VISION -> MarcoEfecto(
            titulo = "¡Visión!", subtitulo = "La respuesta está marcada",
            colorSombra = Color(0xCC3A2A05), reducirAnimaciones = reducirAnimaciones,
            onTerminado = onTerminado, modifier = modifier,
            dibujo = { v -> dibujarVision(v) }
        )

        // Otra chance tiene su propia animación (EscudoOtraChance)
        EfectoCarta.OTRA_CHANCE -> LaunchedEffect(Unit) { onTerminado() }
    }
}

/** Estructura común: progreso 0..1, dibujo en el centro y el título + subtítulo debajo. */
@Composable
private fun MarcoEfecto(
    titulo: String,
    subtitulo: String,
    colorSombra: Color,
    reducirAnimaciones: Boolean,
    onTerminado: () -> Unit,
    modifier: Modifier = Modifier,
    tamano: Dp = 210.dp,
    dibujo: DrawScope.(Float) -> Unit,
    extra: @Composable BoxScope.(Float) -> Unit = {}
) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(if (reducirAnimaciones) DURACION_REDUCIDA_MS else DURACION_MS, easing = LinearEasing))
        onTerminado()
    }
    val v = t.value
    val alfaTexto = fase(v, 0.10f, 0.25f) * (1f - fase(v, 0.80f, 1f))

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(tamano), contentAlignment = Alignment.Center) {
                if (!reducirAnimaciones) {
                    Canvas(Modifier.size(tamano)) { dibujo(v) }
                    extra(v)
                }
            }
            Text(
                titulo,
                style = TextStyle(
                    color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                    shadow = Shadow(colorSombra, Offset(0f, 4f), 12f)
                ),
                modifier = Modifier.alpha(alfaTexto).offset(y = (-6).dp)
            )
            Text(
                subtitulo,
                style = TextStyle(
                    color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                    shadow = Shadow(colorSombra, Offset(0f, 3f), 10f)
                ),
                modifier = Modifier.alpha(alfaTexto)
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// DESCARTE: explosión (destello, bola de fuego, onda, humo y escombros que caen)
// ---------------------------------------------------------------------------------------------

private val COLORES_ESCOMBROS = listOf(Color(0xFFFF9F1C), Color(0xFFE63946), Color(0xFF6B7280), Color(0xFFFFD166))

private fun DrawScope.dibujarExplosion(v: Float) {
    val s = size.minDimension
    val c = Offset(size.width / 2f, size.height / 2f)

    // Sacudón al principio
    val temblor = sin(v * 70f) * s * 0.012f * (1f - fase(v, 0f, 0.3f))
    withTransform({ translate(left = temblor, top = -temblor * 0.6f) }) {
        // Destello blanco
        val flash = 1f - fase(v, 0f, 0.22f)
        if (flash > 0f) {
            drawCircle(
                Brush.radialGradient(listOf(Color.White.copy(alpha = flash), Color.Transparent), center = c, radius = s * 0.55f),
                radius = s * 0.55f, center = c
            )
        }
        // Bola de fuego
        val fuego = fase(v, 0f, 0.28f)
        val alfaFuego = 1f - fase(v, 0.18f, 0.55f)
        if (alfaFuego > 0f) {
            val r = s * (0.08f + 0.26f * salida(fuego))
            drawCircle(
                Brush.radialGradient(
                    listOf(Color(0xFFFFF3B0).copy(alpha = alfaFuego), Color(0xFFFF9F1C).copy(alpha = alfaFuego),
                        Color(0xFFE63946).copy(alpha = 0.0f)),
                    center = c, radius = r
                ),
                radius = r, center = c
            )
        }
        // Onda expansiva
        val onda = fase(v, 0.02f, 0.5f)
        if (onda in 0.001f..0.999f) {
            drawCircle(
                Color.White.copy(alpha = 0.8f * (1f - onda)), radius = s * (0.1f + 0.55f * salida(onda)), center = c,
                style = Stroke(width = s * 0.04f * (1f - onda) + 1f)
            )
        }
        // Humo
        for (i in 0 until 6) {
            val p = fase(v, 0.10f, 0.95f)
            val ang = rad(i * 60f + 20f)
            val dist = s * (0.10f + 0.30f * salida(p)) * (0.8f + 0.1f * (i % 3))
            drawCircle(
                Color(0xFF9CA3AF).copy(alpha = 0.5f * (1f - p)),
                radius = s * (0.06f + 0.09f * p), center = Offset(c.x + cos(ang) * dist, c.y + sin(ang) * dist - s * 0.08f * p)
            )
        }
        // Escombros: salen disparados, giran y caen por la gravedad
        val p = fase(v, 0.03f, 1f)
        for (i in 0 until 14) {
            val ang = rad(i * (360f / 14f) + (i % 3) * 8f)
            val vel = s * (0.42f + 0.09f * (i % 4))
            val x = c.x + cos(ang) * vel * salida(p)
            val y = c.y + sin(ang) * vel * salida(p) + s * 0.55f * p.pow(2)
            val lado = s * (0.04f + 0.014f * (i % 3))
            val alfa = 1f - fase(p, 0.6f, 1f)
            withTransform({ translate(x, y); rotate((i * 47f + 360f * p * (if (i % 2 == 0) 1 else -1)), Offset.Zero) }) {
                drawRoundRect(
                    COLORES_ESCOMBROS[i % COLORES_ESCOMBROS.size].copy(alpha = alfa),
                    topLeft = Offset(-lado / 2f, -lado / 2f), size = Size(lado, lado * 0.7f),
                    cornerRadius = CornerRadius(lado * 0.2f)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 50/50: una carta que se corta en diagonal y se separa en dos mitades
// ---------------------------------------------------------------------------------------------

private val FONDO_CINCUENTA = Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF2563EB)))

/** Mitad de la carta: la diagonal va de arriba a la derecha hacia abajo a la izquierda. */
private fun mitad(arribaIzquierda: Boolean) = GenericShape { tam, _ ->
    if (arribaIzquierda) {
        moveTo(0f, 0f); lineTo(tam.width, 0f); lineTo(0f, tam.height)
    } else {
        moveTo(tam.width, 0f); lineTo(tam.width, tam.height); lineTo(0f, tam.height)
    }
    close()
}

@Composable
private fun CartaCincuenta() {
    Box(
        Modifier
            .fillMaxSize()
            .background(FONDO_CINCUENTA, RoundedCornerShape(20.dp))
            .border(3.dp, Color.White, RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text("50/50", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun BoxScope.MitadesCincuenta(v: Float) {
    val entrada = fase(v, 0f, 0.22f)
    val separacion = salida(fase(v, 0.40f, 0.95f))
    val alfa = (entrada * (1f - fase(v, 0.62f, 0.95f))).coerceIn(0f, 1f)
    val escala = 0.4f + 0.6f * salida(entrada)
    val lado = 128.dp
    val mover = 70f   // dp que se separa cada mitad en la diagonal

    for (arriba in listOf(true, false)) {
        val signo = if (arriba) -1f else 1f
        Box(
            Modifier
                .size(lado)
                .graphicsLayer {
                    val px = mover * density * separacion * 0.707f
                    translationX = signo * px
                    translationY = signo * px
                    rotationZ = signo * 10f * separacion
                    scaleX = escala; scaleY = escala
                    this.alpha = alfa
                    shape = mitad(arriba)
                    clip = true
                }
        ) { CartaCincuenta() }
    }
    // Chispas a lo largo del corte
    if (v >= 0.40f) {
        Chispas(
            modifier = Modifier.requiredSize(190.dp),
            cantidad = 14,
            colores = listOf(Color.White, Color(0xFFC590FF), Color(0xFF7CC0FF)),
            duracionMs = 600,
            alcance = 0.5f,
            escalaTamano = 0.8f
        )
    }
}

/** El tajo blanco que atraviesa la carta (de arriba a la derecha hacia abajo a la izquierda). */
private fun DrawScope.dibujarCorte(v: Float) {
    val s = size.minDimension
    val c = Offset(size.width / 2f, size.height / 2f)
    val largo = s * 0.62f
    val crece = salida(fase(v, 0.24f, 0.42f))
    val alfa = 1f - fase(v, 0.46f, 0.7f)
    if (crece <= 0f || alfa <= 0f) return
    val dir = Offset(-0.707f, 0.707f)
    val ini = Offset(c.x - dir.x * largo, c.y - dir.y * largo)           // arriba a la derecha
    val fin = Offset(ini.x + dir.x * 2f * largo * crece, ini.y + dir.y * 2f * largo * crece)
    drawLine(Color(0xFFC590FF).copy(alpha = 0.55f * alfa), ini, fin, strokeWidth = s * 0.07f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = alfa), ini, fin, strokeWidth = s * 0.025f, cap = StrokeCap.Round)
}

// ---------------------------------------------------------------------------------------------
// VISIÓN: un ojo que se abre, con rayos de luz y destellos (clarividencia)
// ---------------------------------------------------------------------------------------------

private val DORADO = Color(0xFFFFE680)

private fun ojo(c: Offset, ancho: Float, alto: Float) = Path().apply {
    moveTo(c.x - ancho / 2f, c.y)
    quadraticBezierTo(c.x, c.y - alto * 2f, c.x + ancho / 2f, c.y)
    quadraticBezierTo(c.x, c.y + alto * 2f, c.x - ancho / 2f, c.y)
    close()
}

private fun estrella4(c: Offset, r: Float) = Path().apply {
    for (i in 0 until 8) {
        val ang = rad(i * 45f - 90f)
        val rr = if (i % 2 == 0) r else r * 0.28f
        val p = Offset(c.x + cos(ang) * rr, c.y + sin(ang) * rr)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

private fun DrawScope.dibujarVision(v: Float) {
    val s = size.minDimension
    val c = Offset(size.width / 2f, size.height / 2f)
    val abre = salida(fase(v, 0.04f, 0.34f))
    val sale = 1f - fase(v, 0.80f, 1f)
    val brillo = fase(v, 0.28f, 0.5f) * sale

    // Resplandor dorado detrás
    if (brillo > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(DORADO.copy(alpha = 0.55f * brillo), Color.Transparent), center = c, radius = s * 0.7f),
            radius = s * 0.7f, center = c
        )
    }
    // Rayos de luz que giran y se alargan al abrirse el ojo
    if (brillo > 0f) {
        val largo = s * (0.28f + 0.30f * salida(fase(v, 0.30f, 0.75f)))
        rotate(v * 40f, pivot = c) {
            for (i in 0 until 12) {
                val ang = rad(i * 30f)
                val grosor = if (i % 2 == 0) s * 0.03f else s * 0.017f
                val l = if (i % 2 == 0) largo else largo * 0.75f
                drawLine(
                    DORADO.copy(alpha = 0.85f * brillo),
                    Offset(c.x + cos(ang) * s * 0.20f, c.y + sin(ang) * s * 0.20f),
                    Offset(c.x + cos(ang) * (s * 0.20f + l), c.y + sin(ang) * (s * 0.20f + l)),
                    strokeWidth = grosor, cap = StrokeCap.Round
                )
            }
        }
    }
    // El ojo (se abre de una línea a un almendrado)
    if (abre > 0.02f) {
        val forma = ojo(c, s * 0.62f, s * 0.20f * abre)
        drawPath(forma, Brush.verticalGradient(listOf(Color.White, Color(0xFFE8F1FF)), startY = c.y - s * 0.2f, endY = c.y + s * 0.2f), alpha = sale)
        clipPath(forma) {
            val mirada = sin(v * 9f) * s * 0.015f * (1f - fase(v, 0.5f, 0.8f))   // mira un poquito a los lados
            val ci = Offset(c.x + mirada, c.y)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF7CC0FF), Color(0xFF2563EB), Color(0xFF1E3A8A)), center = ci, radius = s * 0.15f),
                radius = s * 0.15f, center = ci, alpha = sale
            )
            drawCircle(Color(0xFF0B1445), radius = s * 0.07f, center = ci, alpha = sale)
            drawCircle(Color.White, radius = s * 0.032f, center = Offset(ci.x - s * 0.04f, ci.y - s * 0.045f), alpha = sale)
        }
        drawPath(forma, Color.White.copy(alpha = sale), style = Stroke(width = s * 0.03f, cap = StrokeCap.Round))
    }
    // Destellos que suben y se apagan
    val p = fase(v, 0.34f, 1f)
    if (p > 0f) {
        for (i in 0 until 8) {
            val ang = rad(i * 45f + 22f)
            val dist = s * (0.30f + 0.22f * salida(p)) * (0.85f + 0.15f * (i % 2))
            val pos = Offset(c.x + cos(ang) * dist, c.y + sin(ang) * dist - s * 0.06f * p)
            val tam = s * (0.045f + 0.02f * (i % 3)) * sin((p * PI).toFloat()).coerceAtLeast(0f)
            drawPath(estrella4(pos, tam), Color.White.copy(alpha = 0.95f * sale))
        }
    }
}