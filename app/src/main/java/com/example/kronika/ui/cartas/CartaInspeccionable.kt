package com.example.kronika.ui.cartas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.min

/** Cuántos grados se puede inclinar la carta, como máximo, hacia cada lado. */
private const val MAX_GIRO = 30f

/** Cuántos grados gira la carta por cada píxel que el dedo se desplaza. */
private const val GRADOS_POR_PIXEL = 0.3f

/** Proporción de una carta coleccionable (ancho / alto): la misma de las cartas TCG, 63 x 88 mm. */
private const val PROPORCION = 63f / 88f

private val FormaCarta = RoundedCornerShape(18.dp)

/**
 * Cuántas estrellas lleva la carta según su rareza: 1 común, 2 rara, 3 épica, 4 legendaria.
 * Se calcula con la posición en el enum `Rareza`, así que depende de que esté declarado en ese orden
 * (de menos a más rara). Si no, reemplazalo por un `when` o por un campo en el enum.
 */
internal val Rareza.estrellas: Int
    get() = (ordinal + 1).coerceIn(1, 4)

/**
 * Colores del borde: el degradé de la rareza con un extremo más claro (arriba a la izquierda) y otro
 * más oscuro (abajo a la derecha), para que se note como un borde con volumen.
 */
private fun Rareza.degradeBorde(): List<Color> {
    val primero = marco.first()
    val ultimo = marco.last()
    return listOf(
        lerp(primero, Color.White, 0.5f),
        primero,
        ultimo,
        lerp(ultimo, Color.Black, 0.25f)
    )
}

/**
 * Carta coleccionable que se puede inspeccionar: al arrastrar el dedo se inclina en perspectiva
 * y, al soltarla, vuelve a su lugar con un rebote. Las cartas raras y
 * legendarias tienen un brillo holográfico que se mueve según la inclinación.
 *
 * Es un componente: el ancho lo define quien la usa (`modifier`) y el alto sale de la proporción.
 * - `bloqueada`: se ve apagada, con un candado, y no se puede inclinar.
 * - `animarEntrada`: aparece girando desde un costado y con un pequeño rebote (pantalla de desbloqueo).
 */
// La cara de la carta es crema en los dos modos, así que su texto no cambia con el tema
private val TextoCartaOscuro = Color(0xFF212529)
private val TextoCartaSecundario = Color(0xFF6C757D)

@Composable
fun CartaInspeccionable(
    nombre: String,
    imagenUrl: String,
    rareza: Rareza,
    modifier: Modifier = Modifier,
    subtitulo: String = "",
    bloqueada: Boolean = false,
    animarEntrada: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val giroX = remember { Animatable(0f) }   // inclinación hacia adelante / atrás, en grados
    val giroY = remember { Animatable(0f) }   // inclinación hacia los costados, en grados
    val entrada = remember { Animatable(if (animarEntrada) 0f else 1f) }

    LaunchedEffect(animarEntrada) {
        if (animarEntrada) entrada.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 90f))
    }

    // Al soltar vuelve a 0 con un rebote suave
    fun soltar() {
        scope.launch { giroX.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 80f)) }
        scope.launch { giroY.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 80f)) }
    }

    Box(
        modifier = modifier
            .aspectRatio(PROPORCION)
            // El gesto va ANTES de graphicsLayer: así mide el dedo sobre la carta sin girar y no tiembla
            .pointerInput(bloqueada) {
                if (bloqueada) return@pointerInput
                detectDragGestures(
                    onDragStart = { scope.launch { giroX.stop(); giroY.stop() } },
                    onDragEnd = { soltar() },
                    onDragCancel = { soltar() }
                ) { cambio, arrastre ->
                    cambio.consume()
                    scope.launch {
                        giroY.snapTo((giroY.value + arrastre.x * GRADOS_POR_PIXEL).coerceIn(-MAX_GIRO, MAX_GIRO))
                        giroX.snapTo((giroX.value - arrastre.y * GRADOS_POR_PIXEL).coerceIn(-MAX_GIRO, MAX_GIRO))
                    }
                }
            }
            .graphicsLayer {
                val e = entrada.value
                rotationY = giroY.value + (1f - e) * -75f
                rotationX = giroX.value
                cameraDistance = 14f * density          // más grande = menos deformación
                scaleX = 0.55f + 0.45f * e
                scaleY = scaleX
                alpha = e.coerceIn(0f, 1f)
                shadowElevation = 18.dp.toPx()
                shape = FormaCarta
                clip = true
            }
            .drawWithContent {
                drawContent()
                if (!bloqueada) dibujarBrillo(giroX.value, giroY.value, rareza)
            }
    ) {
        CaraDeCarta(nombre, imagenUrl, rareza, subtitulo, bloqueada)
    }
}

/** El frente de la carta: marco con degradé del color de la rareza, nombre, ilustración y estrellas. */
@Composable
private fun CaraDeCarta(
    nombre: String,
    imagenUrl: String,
    rareza: Rareza,
    subtitulo: String,
    bloqueada: Boolean
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(rareza.degradeBorde()))
            .padding(7.dp)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFFFBF2))
        ) {
            Text(
                text = nombre,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoCartaOscuro
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(rareza.arte)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = imagenUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,   // llena todo el recuadro, recortando lo que sobre
                    alpha = if (bloqueada) 0.35f else 1f,
                    colorFilter = if (bloqueada) {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxSize()
                )
                if (bloqueada) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Bloqueada",
                        tint = TextoCartaSecundario,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (subtitulo.isNotBlank()) {
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.sp,
                            fontStyle = FontStyle.Italic,
                            color = TextoCartaSecundario
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Una estrella por nivel de rareza (1 común ... 4 legendaria), del color de la rareza
                Row(
                    modifier = Modifier.semantics { contentDescription = "Rareza: ${rareza.etiqueta}" },
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    repeat(rareza.estrellas) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = if (bloqueada) TextoCartaSecundario else rareza.acento,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Brillo que se dibuja sobre la carta y se mueve con la inclinación:
 * 1) un reflejo de luz blanca (todas las cartas) y
 * 2) una banda de colores tipo holograma (raras y legendarias).
 * Reposo = brillo apenas visible; inclinación máxima = brillo intenso.
 */
private fun DrawScope.dibujarBrillo(giroX: Float, giroY: Float, rareza: Rareza) {
    val ancho = size.width
    val alto = size.height
    val nx = (giroY / MAX_GIRO).coerceIn(-1f, 1f)
    val ny = (giroX / MAX_GIRO).coerceIn(-1f, 1f)
    val inclinacion = min(1f, hypot(nx, ny))

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.08f + 0.32f * inclinacion), Color.Transparent),
            center = Offset(ancho * (0.5f + 0.5f * nx), alto * (0.5f - 0.5f * ny)),
            radius = ancho * 0.9f
        )
    )

    if (rareza.holo > 0f) {
        val intensidad = rareza.holo * (0.22f + 0.43f * inclinacion)
        val corrimiento = (nx + ny) * 0.5f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFFF5FD2).copy(alpha = intensidad),
                    Color(0xFF5FE8FF).copy(alpha = intensidad),
                    Color(0xFFFFF35F).copy(alpha = intensidad),
                    Color(0xFF7CFF8E).copy(alpha = intensidad),
                    Color.Transparent
                ),
                start = Offset(ancho * (corrimiento - 0.1f), 0f),
                end = Offset(ancho * (corrimiento + 0.9f), alto)
            ),
            blendMode = BlendMode.Overlay
        )
    }
}