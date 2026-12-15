package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.cartas.CartaInspeccionable
import com.example.kronika.ui.cartas.Rareza
import com.example.kronika.ui.cartas.estrellas
import com.example.kronika.ui.components.efectos.Explosion
import com.example.kronika.ui.nodo.CartaEquipada
import kotlinx.coroutines.delay

/** Lo que tarda en bajar la hoja "Mis cartas" antes de que la carta empiece a entrar. */
private const val ESPERA_HOJA_MS = 280L

/** Cuántos grados da la carta mientras entra: una vuelta y media (llega mostrando el frente). */
private const val GIRO_TOTAL = 540f

/** Misma proporción que `CartaInspeccionable` (63 x 88 mm). */
private const val PROPORCION_CARTA = 63f / 88f

/**
 * La animación de "usar una carta" en el duelo, a pantalla completa y por encima del juego:
 *
 *  1. La carta entra desde la esquina inferior derecha girando (empieza boca abajo, da vuelta y media) y
 *     frena con un pequeño rebote en el centro, mientras la pantalla se oscurece.
 *  2. Se presenta un momento: flota, y debajo aparecen su nombre y lo que hace.
 *  3. Uso: crece, se desvanece y estalla en chispas del color de su rareza. En ese instante (`onImpacto`)
 *     se aplica el efecto, así que las opciones cambian justo cuando la carta se va.
 *
 * Mientras dura (hasta que se va la carta) bloquea los toques, para no responder a mitad de la animación.
 * Con `reducirAnimaciones` no gira, no vuela ni explota: la carta aparece y se desvanece en el centro.
 *
 * `onTerminar` se llama cuando ya no queda nada en pantalla: ahí se saca del árbol.
 */
@Composable
internal fun AnimacionUsoCarta(
    carta: CartaEquipada,
    reducirAnimaciones: Boolean,
    onPresentada: () -> Unit,
    onImpacto: () -> Unit,
    onTerminar: () -> Unit
) {
    val rareza = remember(carta.id) { Rareza.desde(carta.rareza) }

    val entrada = remember { Animatable(0f) }   // 0 = fuera de la pantalla, 1 = presentada (el rebote la pasa un poco)
    val salida = remember { Animatable(0f) }    // 0 = en pantalla, 1 = ya se fue
    var bloqueando by remember { mutableStateOf(true) }
    var explotando by remember { mutableStateOf(false) }
    var secuenciaLista by remember { mutableStateOf(false) }
    var explosionLista by remember { mutableStateOf(reducirAnimaciones) }   // sin explosión no hay nada que esperar

    val presentada by rememberUpdatedState(onPresentada)
    val impacto by rememberUpdatedState(onImpacto)
    val terminar by rememberUpdatedState(onTerminar)

    LaunchedEffect(Unit) {
        delay(ESPERA_HOJA_MS)
        presentada()
        if (reducirAnimaciones) {
            entrada.animateTo(1f, tween(250))
        } else {
            entrada.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 90f))
        }
        delay(if (reducirAnimaciones) 700L else 500L)

        explotando = !reducirAnimaciones
        impacto()
        salida.animateTo(1f, tween(if (reducirAnimaciones) 250 else 500, easing = FastOutSlowInEasing))

        bloqueando = false      // la carta ya se fue: se puede volver a tocar mientras se apagan las chispas
        secuenciaLista = true
    }

    // Se va todo cuando terminó la carta y también las chispas
    LaunchedEffect(secuenciaLista, explosionLista) {
        if (secuenciaLista && explosionLista) terminar()
    }

    // La carta flota suavemente mientras está presentada
    val flote by rememberInfiniteTransition(label = "flote").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "flote"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Mientras la animación manda, se tragan los toques para que no lleguen al juego
            .then(if (bloqueando) Modifier.pointerInput(Unit) { detectTapGestures { } } else Modifier)
    ) {
        val anchoPx = constraints.maxWidth.toFloat()
        val altoPx = constraints.maxHeight.toFloat()
        // Dónde quedó la carta (fracción de la pantalla): de ahí salen las chispas
        var centro by remember { mutableStateOf(Offset(0.5f, 0.45f)) }

        // Fondo oscuro
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.78f * entrada.value.coerceIn(0f, 1f) * (1f - salida.value) }
                .background(Color.Black)
        )

        // Resplandor del color de la rareza detrás de la carta
        Canvas(Modifier.fillMaxSize()) {
            val a = 0.55f * entrada.value.coerceIn(0f, 1f) * (1f - salida.value)
            if (a > 0.01f) {
                val c = Offset(size.width * centro.x, size.height * centro.y)
                val radio = size.width * 0.75f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(rareza.acento.copy(alpha = a), Color.Transparent),
                        center = c,
                        radius = radio
                    ),
                    radius = radio,
                    center = c
                )
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Este Box no se transforma: sirve para medir dónde está la carta en reposo
            Box(
                Modifier
                    .fillMaxWidth(0.62f)
                    .onGloballyPositioned { coords ->
                        val r = coords.boundsInRoot()
                        if (anchoPx > 0f && altoPx > 0f) {
                            centro = Offset(r.center.x / anchoPx, r.center.y / altoPx)
                        }
                    }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val p = entrada.value
                            val pc = p.coerceIn(0f, 1f)
                            val q = salida.value
                            cameraDistance = 14f * density

                            if (reducirAnimaciones) {
                                alpha = pc * (1f - q)
                                scaleX = 0.94f + 0.06f * pc
                                scaleY = scaleX
                            } else {
                                // Viene de la esquina inferior derecha: en el eje Y se adelanta al X, así
                                // hace una curva (sube primero y después barre hacia el centro)
                                translationX = (1f - p) * 0.65f * anchoPx
                                translationY = (1f - p) * (1f - 0.6f * pc) * 0.7f * altoPx - q * 0.04f * altoPx
                                scaleX = (0.3f + 0.7f * p) * (1f + 0.2f * q)   // el rebote de p la agranda un poquito de más
                                scaleY = scaleX
                                rotationZ = (1f - p) * 28f - q * 6f
                                rotationY = (1f - p) * GIRO_TOTAL + flote * 8f * pc
                                rotationX = flote * -3f * pc
                                alpha = 1f - q
                            }
                        }
                ) {
                    // Frente y dorso: se muestra uno u otro según hacia dónde mire en cada momento del giro
                    CartaInspeccionable(
                        nombre = carta.nombre,
                        imagenUrl = carta.imagenUrl,
                        rareza = rareza,
                        subtitulo = carta.efecto.titulo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = if (reducirAnimaciones || miraAlFrente(entrada.value)) 1f else 0f
                            }
                    )
                    DorsoDeCarta(
                        rareza = rareza,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = -1f   // al estar de espaldas se vería espejado: se da vuelta de nuevo
                                alpha = if (reducirAnimaciones || miraAlFrente(entrada.value)) 0f else 1f
                            }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            // Nombre de la carta y qué hace
            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .graphicsLayer {
                        val pc = entrada.value.coerceIn(0f, 1f)
                        alpha = pc * (1f - salida.value)
                        translationY = (1f - pc) * 24.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = carta.nombre,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(50), color = rareza.acento) {
                    Text(
                        text = carta.efecto.titulo,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        ),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = carta.efecto.resumen,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }

        // El estallido del uso: sale del centro de la carta y se apaga solo
        if (explotando) {
            Explosion(
                color = rareza.acento,
                modifier = Modifier.fillMaxSize(),
                origen = centro,
                fuerza = 0.45f + 0.1f * rareza.estrellas,
                onTerminado = { explosionLista = true }
            )
        }
    }
}

/**
 * `p` = avance de la entrada (1 = llegó). Con el giro de la entrada la carta pasa por el dorso y el frente:
 * mira al frente cuando está a menos de 90° de estar de cara (en cualquier vuelta).
 */
private fun miraAlFrente(p: Float): Boolean {
    val giro = (1f - p) * GIRO_TOTAL
    val normalizado = ((giro % 360f) + 360f) % 360f
    return normalizado <= 90f || normalizado >= 270f
}

/** El dorso: marco del color de la rareza y el ícono de las cartas en el centro. */
@Composable
private fun DorsoDeCarta(rareza: Rareza, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(PROPORCION_CARTA)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(rareza.marco))
            .padding(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E2A44)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Style,
                contentDescription = null,
                tint = rareza.acento,
                modifier = Modifier.fillMaxSize(0.35f)
            )
        }
    }
}