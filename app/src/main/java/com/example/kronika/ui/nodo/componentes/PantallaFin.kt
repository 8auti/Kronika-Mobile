package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.ResultadoNodo
import com.example.kronika.ui.components.efectos.Chispas
import com.example.kronika.ui.components.efectos.Confeti
import com.example.kronika.ui.components.efectos.Explosion
import com.example.kronika.ui.nodo.FinNodo
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.nodo.TIPO_JEFE
import com.example.kronika.ui.nodo.TIPO_LECTURA
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.time.Duration.Companion.milliseconds

// Colores de la pantalla de recompensa
private val NaranjaFondoAbajo = Color(0xFFFFE4B3)
private val Dorado = Color(0xFFFFD54F)
private val Crema = Color(0xFFFFF3B0)
private val ChispasDoradas = listOf(Color.White, Crema, Dorado)

// Tiempos de la ceremonia (ms). Todo arranca junto con el trofeo, así dura poco.
private const val INICIO_ESTRELLAS_MS = 350L
private const val PASO_ESTRELLA_MS = 230L

/**
 * Resultado del nodo (completado / sin vidas) y estado del guardado del progreso.
 * Al completar: fondo naranja con rayos, el trofeo aparece con una explosión, las estrellas saltan
 * una por una con chispas, la XP sube contando y cae confeti.
 * Con `reducirAnimaciones` todo aparece de golpe, sin explosión, chispas ni confeti.
 * `onEstrella(i)` se llama cuando aparece cada estrella ganada (sirve para sonido y vibración).
 */
@Composable
internal fun PantallaFin(
    estado: NodoUiState,
    onSalir: () -> Unit,
    onReintentar: () -> Unit,
    reducirAnimaciones: Boolean = false,
    onEstrella: (Int) -> Unit = {}
) {
    if (estado.fin == FinNodo.COMPLETADA) {
        PantallaCompletada(estado, onSalir, onReintentar, reducirAnimaciones, onEstrella)
    } else {
        PantallaSinVidas(estado, onSalir, onReintentar)
    }
}

// ---------------------------------------------------------------------------------------------
// Nodo completado
// ---------------------------------------------------------------------------------------------

@Composable
private fun PantallaCompletada(
    estado: NodoUiState,
    onSalir: () -> Unit,
    onReintentar: () -> Unit,
    reducir: Boolean,
    onEstrella: (Int) -> Unit
) {
    val resultado = estado.resultado
    val errorGuardado = estado.errorGuardado
    val hayCeremonia = !estado.guardando && errorGuardado == null && resultado != null && resultado.completado

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Naranja,
                    0.7f to Color(0xFFFCC57A),
                    1f to NaranjaFondoAbajo
                )
            )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // En pantallas bajas todo se achica para que la XP nunca quede fuera de lugar
                val compacto = maxHeight < 640.dp
                when {
                    estado.guardando -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(Modifier.size(32.dp), color = Color.White, strokeWidth = 3.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("Guardando progreso…", color = Color.White, fontSize = 16.sp)
                    }

                    errorGuardado != null -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    ) {
                        Text(errorGuardado, color = Color.White, textAlign = TextAlign.Center, fontSize = 16.sp)
                        TextButton(onClick = onReintentar) {
                            Text("Reintentar guardado", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }

                    else -> Celebracion(
                        estado, resultado,
                        animar = hayCeremonia && !reducir,
                        compacto = compacto,
                        onEstrella = onEstrella
                    )
                }
            }

            BotonRecompensa(
                texto = "Continuar",
                habilitado = !estado.guardando,
                onClick = onSalir
            )
        }

        if (hayCeremonia && !reducir) {
            Confeti(cantidad = 20 + 10 * (resultado?.estrellas ?: 1))
        }
    }
}

@Composable
private fun Celebracion(
    estado: NodoUiState,
    resultado: ResultadoNodo?,
    animar: Boolean,
    compacto: Boolean,
    onEstrella: (Int) -> Unit
) {
    val esLectura = estado.tipo == TIPO_LECTURA
    val esJefe = estado.tipo == TIPO_JEFE
    val estrellas = resultado?.estrellas
    val xp = resultado?.xpGanado ?: 0

    // Texto que aparece con un fundido corto
    val alfaTextos = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(animar) {
        if (animar) {
            delay(150.milliseconds)
            alfaTextos.animateTo(1f, tween(300))
        }
    }

    Column(
        // Sin scroll ni recortes: los rayos del trofeo se salen de la columna y llegan a todo el fondo
        modifier = Modifier.padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Estrellas (el espacio se reserva siempre para que el trofeo no se corra)
        Box(Modifier.height(if (compacto) 64.dp else 76.dp), contentAlignment = Alignment.BottomCenter) {
            if (estrellas != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(3) { i ->
                        EstrellaAnimada(i, ganada = i < estrellas, animar = animar, onGanada = onEstrella)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Trofeo(animar, tam = if (compacto) 200.dp else 290.dp)
        Spacer(Modifier.height(if (compacto) 16.dp else 24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer { alpha = alfaTextos.value }
        ) {
            Text(
                text = when {
                    esLectura -> "Lectura completada"
                    esJefe -> "¡Derrotaste a ${estado.jefe.nombre.ifBlank { "el jefe" }}!"
                    else -> "Nodo completado"
                },
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            if (!esLectura && !esJefe && estado.retos.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Acertaste ${estado.aciertos} de ${estado.retos.size}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Spacer(Modifier.height(if (compacto) 12.dp else 24.dp))

        // Alto fijo: si no hay XP, no se mueve nada
        // Alto fijo: si no hay XP (por ejemplo al repetir un nodo ya completado), no se mueve nada
        Box(Modifier.height(if (compacto) 64.dp else 80.dp), contentAlignment = Alignment.Center) {
            if (xp > 0) {
                val retraso = if (estrellas != null) INICIO_ESTRELLAS_MS + 3 * PASO_ESTRELLA_MS + 100L else 450L
                ContadorXp(xp, animar, retraso, tamano = if (compacto) 44.sp else 56.sp)
            }
        }
    }
}

/** Trofeo sobre rayos que giran despacio. Aparece rebotando, con una explosión. */
@Composable
private fun Trofeo(animar: Boolean, tam: androidx.compose.ui.unit.Dp) {
    val escala = remember { Animatable(if (animar) 0.3f else 1f) }
    val alfaRayos = remember { Animatable(if (animar) 0f else 1f) }
    var explotar by remember { mutableStateOf(animar) }

    LaunchedEffect(animar) {
        if (animar) {
            launch { alfaRayos.animateTo(1f, tween(700)) }
            escala.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 200f))
        }
    }

    Box(Modifier.size(tam), contentAlignment = Alignment.Center) {
        Rayos(
            modifier = Modifier.requiredSize(900.dp),
            girar = animar,
            alfa = alfaRayos.value
        )
        TrofeoDibujado(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            }
        )
        if (explotar) {
            Explosion(
                color = Dorado,
                modifier = Modifier.fillMaxSize(),
                fuerza = 0.9f,
                onTerminado = { explotar = false }
            )
        }
    }
}

// Trofeo de Material Symbols (trophy, relleno), en un cuadro de 24 x 24. Es el SVG que pasaste.
private const val TROFEO_SVG =
    "M7,10.8V7H5V8Q5,8.95 5.55,9.71Q6.1,10.48 7,10.8Zm10,0q0.9-0.32 1.45-1.09T19,8V7H17v3.8ZM11,19V15.9" +
            "q-1.22-0.28-2.19-1.04T7.4,12.95q-1.88-0.22-3.14-1.64T3,8V7Q3,6.18 3.59,5.59T5,5H7Q7,4.17 7.59,3.59T9,3" +
            "h6q0.83,0 1.41,0.59T17,5h2q0.83,0 1.41,0.59Q21,6.18 21,7V8q0,1.9-1.26,3.31T16.6,12.95" +
            "q-0.45,1.15-1.41,1.91Q14.23,15.63 13,15.9V19h3q0.43,0 0.71,0.29T17,20t-0.29,0.71T16,21H8" +
            "q-0.42,0-0.71-0.29Q7,20.43 7,20t0.29-0.71T8,19h3Z"

/**
 * El trofeo del diseño: la silueta del SVG con borde blanco grueso, relleno con degradé (naranja arriba,
 * crema abajo), inclinado unos grados y con una sombra suave.
 * Truco del borde: primero se traza la silueta con línea gruesa blanca y después se rellena encima,
 * así el borde queda solo por fuera y en los huecos de las asas queda ese brillito blanco.
 */
@Composable
private fun TrofeoDibujado(modifier: Modifier = Modifier) {
    val silueta = remember { PathParser().parsePathString(TROFEO_SVG).toPath() }

    Canvas(modifier) {
        val lado = size.minDimension
        val esc = lado / 24f
        val centro = Offset(size.width / 2f, size.height / 2f)
        val origen = Offset((size.width - lado) / 2f, (size.height - lado) / 2f)

        val relleno = Brush.verticalGradient(
            colors = listOf(Naranja, NaranjaFondoAbajo),
            startY = 3f,
            endY = 21f
        )
        val borde = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val colorSombra = Color(0x2EB35A00)

        withTransform({
            rotate(degrees = -7f, pivot = centro)                 // el trofeo va un poco ladeado
            translate(left = origen.x, top = origen.y)
            scale(scaleX = esc, scaleY = esc, pivot = Offset.Zero)
        }) {
            withTransform({ translate(left = 0f, top = 0.35f) }) {
                drawPath(silueta, colorSombra, style = borde)      // sombra
            }
            drawPath(silueta, Color.White, style = borde)          // contorno blanco
            drawPath(silueta, relleno)                             // relleno con degradé
        }
    }
}

/** Rayos de luz (cuñas blancas translúcidas) que salen del centro y se desvanecen hacia afuera. */
@Composable
private fun Rayos(modifier: Modifier, girar: Boolean, alfa: Float) {
    val giro = if (girar) {
        rememberInfiniteTransition(label = "giroRayos").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart),
            label = "giro"
        ).value
    } else 0f

    Canvas(modifier) {
        val centro = Offset(size.width / 2f, size.height / 2f)
        val radio = size.minDimension / 2f
        val cantidad = 14
        val paso = (2 * PI / cantidad).toFloat()
        val ancho = paso * 0.5f
        val pincel = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
            center = centro,
            radius = radio * 0.6f
        )
        rotate(giro, centro) {
            for (i in 0 until cantidad) {
                val a = i * paso
                val camino = Path().apply {
                    moveTo(centro.x, centro.y)
                    lineTo(centro.x + cos(a) * radio, centro.y + sin(a) * radio)
                    lineTo(centro.x + cos(a + ancho) * radio, centro.y + sin(a + ancho) * radio)
                    close()
                }
                drawPath(camino, pincel, alpha = alfa)
            }
        }
    }
}

/** Estrella inclinada que salta al aparecer (si fue ganada) con chispas, sonido y vibración. Las no ganadas quedan tenues. */
@Composable
private fun EstrellaAnimada(indice: Int, ganada: Boolean, animar: Boolean, onGanada: (Int) -> Unit) {
    val salta = ganada && animar
    val escala = remember { Animatable(if (salta) 0f else 1f) }
    var chispas by remember { mutableStateOf(false) }

    LaunchedEffect(salta) {
        if (salta) {
            delay((INICIO_ESTRELLAS_MS + indice * PASO_ESTRELLA_MS).milliseconds)
            onGanada(indice)
            chispas = true
            escala.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 260f))
        }
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .graphicsLayer {
                rotationZ = (indice - 1) * 14f
                translationY = if (indice == 1) -14.dp.toPx() else 0f   // la del medio, más arriba
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = if (ganada) "Estrella ganada" else "Estrella no ganada",
            tint = Color.White.copy(alpha = if (ganada) 1f else 0.35f),
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            }
        )
        if (chispas) {
            Chispas(
                modifier = Modifier.fillMaxSize(),
                cantidad = 14,
                colores = ChispasDoradas,
                duracionMs = 750,
                alcance = 0.5f,
                escalaTamano = 0.8f,
                onTerminado = { chispas = false }
            )
        }
    }
}

/** "+110XP" grande que sube contando de 0 al valor final y, al llegar, da un golpecito con chispas. */
@Composable
private fun ContadorXp(xp: Int, animar: Boolean, retrasoMs: Long, tamano: androidx.compose.ui.unit.TextUnit) {
    val valor = remember { Animatable(if (animar) 0f else xp.toFloat()) }
    val alfa = remember { Animatable(if (animar) 0f else 1f) }   // fundido de entrada
    val pulso = remember { Animatable(1f) }
    var chispas by remember { mutableStateOf(false) }

    LaunchedEffect(xp, animar) {
        if (animar) {
            delay(retrasoMs.milliseconds)
            launch { alfa.animateTo(1f, tween(150)) }
            // Más XP tarda un poco más, pero nunca pasa del segundo
            val duracion = (450 + xp * 3).coerceIn(600, 1000)
            valor.animateTo(xp.toFloat(), tween(duracion, easing = FastOutSlowInEasing))
            chispas = true
            pulso.animateTo(1.2f, tween(90))
            pulso.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 300f))
        } else {
            valor.snapTo(xp.toFloat())   // sin animación (o si se interrumpe): muestra el final
            alfa.snapTo(1f)
        }
    }

    Box(contentAlignment = Alignment.Center) {
        Text(
            text = "+${valor.value.roundToInt()}XP",
            style = TextStyle(
                color = Color.White,
                fontSize = tamano,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum",   // dígitos del mismo ancho: no tiembla
                shadow = Shadow(Color(0x40B35A00), Offset(0f, 6f), 14f)   // sombra suave: se lee sobre el crema
            ),
            modifier = Modifier.graphicsLayer {
                alpha = alfa.value
                scaleX = pulso.value
                scaleY = pulso.value
            }
        )
        if (chispas) {
            Chispas(
                modifier = Modifier.fillMaxSize(),
                cantidad = 18,
                colores = ChispasDoradas,
                duracionMs = 800,
                alcance = 0.6f,
                escalaTamano = 0.9f,
                onTerminado = { chispas = false }
            )
        }
    }
}

/** Botón píldora blanco con texto naranja (el de la pantalla de recompensa). */
@Composable
private fun BotonRecompensa(texto: String, habilitado: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
    ) {
        Button(
            onClick = onClick,
            enabled = habilitado,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = FondoApp,
                contentColor = Naranja,
                disabledContainerColor = FondoApp.copy(alpha = 0.5f),
                disabledContentColor = Naranja.copy(alpha = 0.5f)
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Text(texto, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Sin vidas
// ---------------------------------------------------------------------------------------------

@Composable
private fun PantallaSinVidas(
    estado: NodoUiState,
    onSalir: () -> Unit,
    onReintentar: () -> Unit
) {
    val errorGuardado = estado.errorGuardado

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.FavoriteBorder,
            contentDescription = null,
            tint = Rojo,
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Te quedaste sin vidas",
            style = MaterialTheme.typography.headlineMedium,
            color = TextoOscuro,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Volvé a intentarlo cuando recuperes vidas, o pasate a Premium para tener vidas infinitas.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextoSecundario,
            textAlign = TextAlign.Center
        )

        when {
            estado.guardando -> {
                Spacer(Modifier.height(16.dp))
                CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
                Spacer(Modifier.height(8.dp))
                Text("Guardando progreso…", color = TextoSecundario)
            }

            errorGuardado != null -> {
                Spacer(Modifier.height(16.dp))
                Text(errorGuardado, color = Rojo, textAlign = TextAlign.Center)
                TextButton(onClick = onReintentar) { Text("Reintentar guardado") }
            }
        }

        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onSalir,
            enabled = !estado.guardando,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(text = "Salir", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Mensaje a pantalla completa (error de carga, nodo sin contenido) con "Reintentar" opcional. */
@Composable
internal fun Mensaje(texto: String, onReintentar: (() -> Unit)?, onSalir: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        if (onReintentar != null) {
            Button(onClick = onReintentar) { Text("Reintentar") }
        }
        TextButton(onClick = onSalir) { Text("Volver") }
    }
}