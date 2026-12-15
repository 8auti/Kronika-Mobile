package com.example.kronika.ui.curso

import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.model.Nodo
import com.example.kronika.ui.nodo.TIPO_EMPAREJAR
import com.example.kronika.ui.nodo.TIPO_JEFE
import com.example.kronika.ui.nodo.TIPO_LECTURA
import com.example.kronika.ui.nodo.TIPO_ORDENAR
import com.example.kronika.ui.nodo.TIPO_TRIVIA
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.elegirModo

private val DISTANCIA_CARRIL = 70.dp        // separación entre el carril central y los de los costados
private val TAM_MAX = 96.dp                 // el nodo más grande (el jefe): todos se centran en la misma línea
private val CENTRO_Y = TAM_MAX / 2
private val AmarilloPulso = Color(0xFFFFE680)   // amarillo claro del pulso del nodo jugable
private val ALTO_ULTIMO = 124.dp              // último nodo de una unidad
private val ALTO_ULTIMO_CON_TITULO = 150.dp   // último nodo de una unidad, si es el que sigue (lleva título)
private val ALTO_GLOBITO = 46.dp  // cuánto sobresale hacia arriba el globo "¡Empezar!"
private val ColorGlobito = Color(0xFFC77700)      // texto del globo "¡Empezar!"
// Línea de metro: lo recorrido es una línea azul continua; lo que falta es una línea discontinua apagada.
private val LineaPendiente: Color get() = elegirModo(Color(0xFFC3C8D1), Color(0xFF495057))

/** Dibuja un tramo de la línea entre dos estaciones: continua y azul si ya se recorrió, discontinua y apagada si no. */
private fun DrawScope.dibujarTramo(curva: Path, recorrido: Boolean) {
    if (recorrido) {
        drawPath(curva, Azul, style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    } else {
        drawPath(
            curva, LineaPendiente,
            style = Stroke(
                width = 6.dp.toPx(),
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14.dp.toPx(), 10.dp.toPx()))
            )
        )
    }
}

/** Tamaño del nodo: todos iguales, salvo el jefe que es un hito más grande. */
private fun tamanoDeNodo(tipo: String): Dp = if (tipo == TIPO_JEFE) 96.dp else 74.dp

/** Cuánto se separa un nodo del siguiente: constante, con un poco más de aire alrededor del jefe. */
private fun altoEntreNodos(tipo: String): Dp = if (tipo == TIPO_JEFE) 170.dp else 150.dp

// Carriles de la línea: -1 izquierda, 0 centro, 1 derecha. Dos estaciones seguidas en cada lado y una en el medio.
private val CARRILES = intArrayOf(0, 1, 1, 0, -1, -1)

/**
 * Desvío horizontal de cada nodo: el del carril que le toca en la línea.
 * El jefe y el último de cada unidad van siempre en el carril central.
 */
private fun desvio(posicion: Int, tipo: String, esUltimo: Boolean): Dp {
    if (esUltimo || tipo == TIPO_JEFE) return 0.dp
    return DISTANCIA_CARRIL * CARRILES[posicion % CARRILES.size]
}

/**
 * Tramo de la línea entre dos estaciones: baja derecho, cambia de carril con una curva suave en S (si hace falta)
 * y vuelve a bajar derecho. La curva ocupa el tramo del medio, así hay un poco de recta antes y después.
 */
private fun trazoDeMetro(x0: Float, y0: Float, x1: Float, y1: Float): Path {
    if (x0 == x1) return Path().apply { moveTo(x0, y0); lineTo(x1, y1) }
    val ya = y0 + (y1 - y0) * 0.2f
    val yb = y1 - (y1 - y0) * 0.2f
    val medio = (ya + yb) / 2
    return Path().apply {
        moveTo(x0, y0)
        lineTo(x0, ya)
        cubicTo(x0, medio, x1, medio, x1, yb)
        lineTo(x1, y1)
    }
}

/** Ícono de cada nodo ya completado, según su tipo de lección. */
internal fun iconoDeTipo(tipo: String): ImageVector = when (tipo) {
    TIPO_LECTURA -> Icons.Default.Book
    TIPO_TRIVIA -> Icons.Default.QuestionMark
    TIPO_EMPAREJAR -> Icons.Default.DragHandle
    TIPO_ORDENAR -> Icons.AutoMirrored.Filled.Notes
    TIPO_JEFE -> Icons.Default.EmojiEvents
    else -> Icons.Default.Check
}


/** Globo blanco "¡Empezar!" con una flechita hacia el nodo; sube y baja suavemente si hay animaciones. */
@Composable
private fun GlobitoEmpezar(animar: Boolean, modifier: Modifier = Modifier) {
    val vaiven = if (animar) {
        rememberInfiniteTransition(label = "globito").animateFloat(
            initialValue = 0f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "globito"
        )
    } else {
        null
    }

    Column(
        modifier = modifier.graphicsLayer { translationY = (vaiven?.value ?: 0f) * density },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(shape = RoundedCornerShape(12.dp), color = Color.White, shadowElevation = 3.dp) {
            Text(
                text = "¡Empezar!",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = ColorGlobito),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
        Canvas(Modifier.size(width = 14.dp, height = 7.dp)) {
            val flecha = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2, size.height)
                close()
            }
            drawPath(flecha, Color.White)
        }
    }
}

/**
 * Halo amarillo que se agranda y se desvanece una y otra vez detrás del contenido.
 * Si `activo` es falso, no anima nada y solo deja el contenido.
 * La animación se lee al dibujar, así que no obliga a recomponer la pantalla en cada cuadro.
 */
@Composable
private fun ConPulso(activo: Boolean, tamano: Dp, contenido: @Composable () -> Unit) {
    val progreso = if (activo) {
        rememberInfiniteTransition(label = "pulso").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = LinearOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulso"
        )
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(tamano)
            .drawBehind {
                val p = progreso?.value ?: return@drawBehind
                val radioBase = size.minDimension / 2
                drawCircle(
                    color = AmarilloPulso.copy(alpha = 0.9f * (1f - p)),
                    radius = radioBase * (1f + 0.65f * p)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        contenido()
    }
}

@Composable
internal fun ItemNodo(
    posicion: Int,
    nodo: Nodo,
    estado: EstadoNodo,
    esJugable: Boolean,   // el nodo que sigue: lleva el globo "¡Empezar!" y el halo
    animar: Boolean,      // false si el usuario pidió reducir animaciones
    estrellas: Int,       // 0 si no tiene
    esUltimo: Boolean,    // último nodo de su unidad: no dibuja la línea hacia el siguiente
    tipoSiguiente: String?,
    siguienteEsUltimo: Boolean,
    onClick: () -> Unit
) {
    val tam = tamanoDeNodo(nodo.tipo)
    val dx = desvio(posicion, nodo.tipo, esUltimo)
    val dxSiguiente = desvio(posicion + 1, tipoSiguiente.orEmpty(), siguienteEsUltimo)

    // Tramo ya recorrido (este nodo está completado): línea azul continua. El que falta: puntos grises.
    val recorrido = estado == EstadoNodo.COMPLETADO

    // Solo los nodos completados que dan estrellas muestran el borde en tres tramos; solo el que sigue lleva el título
    val muestraEstrellas = recorrido && nodo.tipo != TIPO_LECTURA
    val muestraTitulo = estado == EstadoNodo.ACTUAL
    val alto = when {
        !esUltimo -> altoEntreNodos(nodo.tipo)
        muestraTitulo -> ALTO_ULTIMO_CON_TITULO
        else -> ALTO_ULTIMO
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(alto)
            .drawBehind {
                // Curva hasta el siguiente nodo (pasa por detrás de los círculos)
                if (!esUltimo) {
                    val centro = size.width / 2
                    val x0 = centro + dx.toPx()
                    val y0 = CENTRO_Y.toPx()
                    val x1 = centro + dxSiguiente.toPx()
                    val y1 = alto.toPx() + CENTRO_Y.toPx()
                    dibujarTramo(trazoDeMetro(x0, y0, x1, y1), recorrido)
                }
            }
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).offset(x = dx),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val interaccion = remember { MutableInteractionSource() }
            val presionado by interaccion.collectIsPressedAsState()
            val escala by animateFloatAsState(if (presionado) 0.92f else 1f, label = "presionNodo")

            // Todos los nodos se centran en la misma línea, sea cual sea su tamaño
            Spacer(Modifier.height(CENTRO_Y - tam / 2))

            Box(contentAlignment = Alignment.TopCenter) {
                ConPulso(activo = esJugable && animar, tamano = tam) {
                    NodoIlustrado(
                        tipo = nodo.tipo,
                        estado = estado,
                        titulo = nodo.titulo,
                        animar = animar,
                        tamanoIcono = tam * 0.49f,
                        estrellas = if (muestraEstrellas) estrellas else null,
                        modifier = Modifier
                            .size(tam)
                            .graphicsLayer { scaleX = escala; scaleY = escala }
                            .clickable(
                                interactionSource = interaccion,
                                indication = null,
                                enabled = estado != EstadoNodo.BLOQUEADO,
                                onClick = onClick
                            )
                    )
                }
                // El globo sobresale por encima del nodo (no ocupa lugar en el camino)
                if (esJugable) GlobitoEmpezar(animar, Modifier.offset(y = -ALTO_GLOBITO))
            }

            if (muestraTitulo) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = nodo.titulo,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoOscuro),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp)
                )
            }

        }
    }
}