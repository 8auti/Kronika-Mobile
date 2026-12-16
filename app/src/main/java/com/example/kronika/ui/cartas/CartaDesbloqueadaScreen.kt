package com.example.kronika.ui.cartas

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.core.preferences.rememberReducirAnimaciones
import com.example.kronika.data.repository.CartaNueva
import com.example.kronika.ui.components.efectos.Explosion
import com.example.kronika.ui.components.Nubes
import com.example.kronika.ui.theme.Naranja

/** Fondo mientras el sobre está cerrado: oscuro, para que resalten el brillo y la luz. */
private val FondoSobre = listOf(Color(0xFF171A2B), Color(0xFF2B1F4A))

/** Texto secundario sobre el fondo oscuro (sobre cerrado) y sobre el fondo claro (carta revelada). */
private val TextoSobreOscuro = Color(0xFFB8BECC)
private val TextoSobreClaro = Color(0xFF8E8AA3)

/** Color de las nubes de abajo con el sobre cerrado (violeta); al abrirse toman un tono de la rareza. */
private val NubesSobre = Color(0xFF4B34A6)

/** Alto de las nubes de abajo. */
private val ALTO_NUBES = 170.dp

private const val DURACION_FONDO_MS = 700

/**
 * Pantalla que aparece al ganar una o más cartas (por ejemplo, al vencer a un jefe).
 *
 * 1) El sobre sube desde abajo y queda flotando sobre fondo oscuro, con nubes abajo y un aura dorada de
 *    haces de luz que crece mientras se rasga. Hay que arrastrar la tira de arriba de izquierda a derecha para
 *    rasgarla. Mientras se rasga sale luz del color de la rareza y el celular vibra cada vez más fuerte;
 *    si se suelta a medias, la tira vuelve a su lugar.
 * 2) Al romperse hay una gran explosión y el fondo pasa a un degradé del color de la rareza, de saturado
 *    arriba a casi blanco abajo. La carta entra con su animación y se puede inclinar con el dedo.
 *
 * Si ganó varias, un solo sobre las contiene a todas y se muestran de a una; el fondo se tiñe con la
 * rareza de cada una y el botón dice "Siguiente" hasta la última.
 *
 * `onDesgarro` se llama cada 10 % de avance del rasgado (sirve para un sonido de "crujido").
 * `onRevelada` se llama cada vez que aparece una carta, con su rareza (sirve para el sonido de revelado).
 * `onSuspenso(true)` se llama al aparecer el sobre cerrado y `onSuspenso(false)` cuando se rompe, se abre o se
 * sale de la pantalla (sirve para el loop de intriga). `onAvanceRasgado` recibe el avance del rasgado (0 a 1).
 */
@Composable
fun CartaDesbloqueadaScreen(
    cartas: List<CartaNueva>,
    onContinuar: () -> Unit,
    onRevelada: (Rareza) -> Unit = {},
    onDesgarro: () -> Unit = {},
    onSuspenso: (activo: Boolean) -> Unit = {},
    onAvanceRasgado: (Float) -> Unit = {}
) {
    if (cartas.isEmpty()) return

    var indice by rememberSaveable { mutableStateOf(0) }
    var abierto by rememberSaveable { mutableStateOf(false) }
    // El sobre sigue en pantalla un instante después de abrirse, mientras termina de romperse
    var sobreVisible by remember { mutableStateOf(!abierto) }
    var explosion by remember { mutableStateOf(false) }
    val desgarro = remember { Animatable(0f) }

    val carta = cartas[indice.coerceIn(0, cartas.lastIndex)]
    val esUltima = indice >= cartas.lastIndex
    val rareza = Rareza.desde(carta.rareza)
    val nombre = carta.nombre.ifBlank { carta.titulo }

    // La luz del sobre y la explosión toman la rareza más alta del lote (se usa `holo` como criterio)
    val rarezaLuz = remember(cartas) {
        cartas.map { Rareza.desde(it.rareza) }.maxByOrNull { it.holo } ?: Rareza.desde(cartas.first().rareza)
    }
    // Más estrellas = explosión más grande: de 0.9 (común) a 1.5 (legendaria)
    val fuerzaExplosion = 0.7f + 0.2f * rarezaLuz.estrellas

    val rasgando by remember { derivedStateOf { desgarro.value > 0.05f } }

    LaunchedEffect(carta.id, abierto) { if (abierto) onRevelada(rareza) }

    // Suspenso: suena mientras el sobre está cerrado; se apaga al abrirse y siempre al salir de la pantalla
    LaunchedEffect(abierto) { onSuspenso(!abierto) }
    DisposableEffect(Unit) { onDispose { onSuspenso(false) } }
    // Mientras se rasga, el suspenso se acelera un poco
    LaunchedEffect(Unit) {
        snapshotFlow { (desgarro.value * 10).toInt() }.collect { onAvanceRasgado(it / 10f) }
    }

    val reducir = rememberReducirAnimaciones()
    val duracionFondo = if (reducir) 0 else DURACION_FONDO_MS

    // Entrada: el sobre sube desde abajo y se pasa un poquito antes de asentarse
    val entrada = remember { Animatable(if (reducir || abierto) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (entrada.value < 1f) entrada.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 80f))
    }

    // El aura dorada se apaga al abrirse y el resplandor de la carta (color de su rareza) toma su lugar
    val auraSobre by animateFloatAsState(
        targetValue = if (abierto) 0f else 1f,
        animationSpec = tween(if (reducir) 0 else 450),
        label = "auraSobre"
    )
    val brilloCarta by animateFloatAsState(
        targetValue = if (abierto) 1f else 0f,
        animationSpec = tween(duracionFondo),
        label = "brilloCarta"
    )
    val colorNubes by animateColorAsState(
        targetValue = if (abierto) lerp(rareza.acento, Color.White, 0.8f) else NubesSobre,
        animationSpec = tween(duracionFondo),
        label = "colorNubes"
    )

    // Fondo: oscuro con el sobre cerrado; al abrirse, degradé de la rareza (saturado arriba, casi blanco abajo)
    val fondoArriba by animateColorAsState(
        targetValue = if (abierto) rareza.acento else FondoSobre[0],
        animationSpec = tween(duracionFondo),
        label = "fondoArriba"
    )
    val fondoAbajo by animateColorAsState(
        targetValue = if (abierto) lerp(rareza.acento, Color.White, 0.94f) else FondoSobre[1],
        animationSpec = tween(duracionFondo),
        label = "fondoAbajo"
    )
    val colorTexto by animateColorAsState(
        targetValue = if (abierto) TextoSobreClaro else TextoSobreOscuro,
        animationSpec = tween(duracionFondo),
        label = "colorTexto"
    )
    val alfaVolver by animateFloatAsState(
        targetValue = if (abierto) 1f else 0f,
        animationSpec = tween(duracionFondo),
        label = "alfaVolver"
    )

    val latido = if (reducir) {
        null
    } else {
        rememberInfiniteTransition(label = "resplandor").animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "resplandor"
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(Brush.verticalGradient(listOf(fondoArriba, fondoAbajo))) }
    ) {
        // Nubes de abajo: llegan hasta el borde de la pantalla (por eso van fuera del padding de las barras)
        Nubes(
            color = colorNubes,
            animar = !reducir,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(ALTO_NUBES)
        )

        Box(Modifier.fillMaxSize().systemBarsPadding()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(0.6f))
                Text(
                    text = when {
                        abierto && cartas.size == 1 -> "¡Nueva carta!"
                        abierto -> "¡Nuevas cartas!"
                        cartas.size == 1 -> "¡Ganaste un sobre!"
                        else -> "¡Ganaste un sobre con ${cartas.size} cartas!"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp, color = Color.White),
                    textAlign = TextAlign.Center
                )
                if (abierto && cartas.size > 1) {
                    Text(
                        text = "${indice + 1} de ${cartas.size}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    )
                }

                Spacer(Modifier.weight(0.8f))

                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    // Resplandor de la carta revelada, del color de su rareza
                    Box(
                        Modifier.matchParentSize().drawBehind {
                            val a = brilloCarta
                            if (a <= 0f) return@drawBehind
                            val radio = size.width * 0.95f
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        rareza.acento.copy(alpha = 0.55f * 0.6f * a * (latido?.value ?: 0.8f)),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = radio
                                ),
                                radius = radio
                            )
                        }
                    )

                    // El sobre y su aura suben juntos desde abajo al entrar
                    val arteSobre = R.drawable.sobre_reloj_arena
                    val medidaSobre = Modifier.fillMaxWidth(0.68f).widthIn(max = 300.dp)
                    val subida = Modifier.graphicsLayer {
                        translationY = (1f - entrada.value) * size.height * 2.2f
                    }

                    if (sobreVisible) {
                        AuraSobre(
                            sobre = arteSobre,
                            color = DoradoAura,
                            intensidad = {
                                val avance = desgarro.value.coerceIn(0f, 1f)
                                val pulso = 0.85f + 0.15f * (((latido?.value ?: 1f) - 0.55f) / 0.45f)
                                auraSobre * entrada.value.coerceIn(0f, 1f) * (0.3f + 0.7f * avance) * pulso
                            },
                            reducirAnimaciones = reducir,
                            modifier = medidaSobre.then(subida).aspectRatio(PROPORCION_SOBRE)
                        )
                        SobreCarta(
                            cantidad = cartas.size,
                            desgarro = desgarro,
                            colorLuz = rarezaLuz.acento,
                            onTick = onDesgarro,
                            onRompiendo = {
                                onSuspenso(false)   // el sobre se rompe: se corta el suspenso
                                if (!reducir) explosion = true
                            },
                            onAbierto = { abierto = true },
                            onTerminado = { sobreVisible = false },
                            reducirAnimaciones = reducir,
                            modifier = medidaSobre.then(subida),
                            sobre = arteSobre
                        )
                    }

                    if (abierto) {
                        // key: cada carta nueva vuelve a hacer su animación de entrada
                        key(carta.id) {
                            CartaInspeccionable(
                                nombre = nombre,
                                imagenUrl = carta.imagenUrl,
                                rareza = rareza,
                                subtitulo = carta.titulo.takeIf { it != nombre }.orEmpty(),
                                animarEntrada = !reducir,
                                modifier = Modifier.fillMaxWidth(0.68f).widthIn(max = 300.dp)
                            )
                        }
                    }

                    // La explosión va por encima de todo, saliendo del centro del sobre
                    if (explosion) {
                        Explosion(
                            color = rarezaLuz.acento,
                            modifier = Modifier.matchParentSize(),
                            fuerza = fuerzaExplosion,
                            onTerminado = { explosion = false }
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                if (abierto) {
                    if (carta.descripcion.isNotBlank()) {
                        Text(
                            text = carta.descripcion,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = colorTexto),
                            textAlign = TextAlign.Center,
                            maxLines = 3
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        text = "Deslizá la carta para inspeccionarla",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = colorTexto),
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = if (rasgando) "¡Seguí hasta el final!" else "Deslizá la tira para abrir el sobre",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 16.sp, color = colorTexto),
                        textAlign = TextAlign.Center,
                        // Aparece cuando el sobre ya casi llegó, para que no se pise con él mientras sube
                        modifier = Modifier.graphicsLayer { alpha = ((entrada.value - 0.6f) / 0.4f).coerceIn(0f, 1f) }
                    )
                }

                Spacer(Modifier.weight(1f))

                // El botón ocupa su lugar desde el principio (invisible) para que nada se mueva al abrir
                Button(
                    onClick = { if (esUltima) onContinuar() else indice += 1 },
                    enabled = abierto,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Naranja,
                        contentColor = Color.White,
                        disabledContainerColor = Naranja
                    ),
                    modifier = Modifier.fillMaxWidth().height(54.dp).alpha(if (abierto) 1f else 0f)
                ) {
                    Text(
                        text = if (esUltima) "Continuar" else "Siguiente",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = Color.White)
                    )
                }
                Spacer(Modifier.height(24.dp))
            }

            // Flecha de volver: aparece recién con la carta revelada, para no saltearse la apertura sin querer
            IconButton(
                onClick = onContinuar,
                enabled = abierto,
                modifier = Modifier.align(Alignment.TopStart).padding(4.dp).alpha(alfaVolver)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver",
                    tint = Color.White
                )
            }
        }
    }
}