package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.ResultadoNodo
import com.example.kronika.ui.components.efectos.Chispas
import com.example.kronika.ui.nodo.FinNodo
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.nodo.TIPO_JEFE
import com.example.kronika.ui.nodo.TIPO_LECTURA
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.vidas.InfoSinVidas
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds

// Color del tilde y los aros: el de "éxito". Cambialo acá si preferís otro.
private val ColorHeroe get() = Verde

// Dorado de las chispas
private val Dorado = Color(0xFFFFD54F)

// Tiempos de la animación (ms)
private const val DURACION_HEROE_MS = 1300
private const val CICLO_REPOSO_MS = 3200
private const val INICIO_TEXTOS_MS = 500L
private const val INICIO_ESTRELLAS_MS = 800L
private const val PASO_ESTRELLA_MS = 200L

private fun fase(t: Float, desde: Float, hasta: Float) = ((t - desde) / (hasta - desde)).coerceIn(0f, 1f)
private fun salida(x: Float) = 1f - (1f - x).pow(3)

/** Entra pasándose un poco y volviendo (rebote suave). */
private fun rebote(x: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

/**
 * Resultado del nodo (completado / sin vidas) y estado del guardado del progreso.
 * Al completar: fondo del tema, un tilde dentro de aros concéntricos con destellos, el título, las estrellas
 * ganadas y la XP contando. Todo sobrio y centrado, con un solo botón abajo.
 * Con `reducirAnimaciones` todo aparece de golpe, sin movimiento.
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
        PantallaSinVidas(estado, onSalir, onReintentar, reducirAnimaciones)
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

    Column(
        modifier = Modifier.fillMaxSize().background(FondoApp).systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val compacto = maxHeight < 640.dp
            when {
                estado.guardando -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(Modifier.size(32.dp), color = Azul, strokeWidth = 3.dp)
                    Spacer(Modifier.height(12.dp))
                    Text("Guardando progreso…", color = TextoSecundario, fontSize = 16.sp)
                }

                errorGuardado != null -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Text(errorGuardado, color = Rojo, textAlign = TextAlign.Center, fontSize = 16.sp)
                    TextButton(onClick = onReintentar) {
                        Text("Reintentar guardado", color = Azul, fontWeight = FontWeight.Bold)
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

        Button(
            onClick = onSalir,
            enabled = !estado.guardando,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Naranja,
                contentColor = Color.White,
                disabledContainerColor = Naranja.copy(alpha = 0.5f),
                disabledContentColor = Color.White.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
                .height(54.dp)
        ) {
            Text("Continuar", fontSize = 18.sp, fontWeight = FontWeight.Bold)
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

    // Los textos aparecen con un fundido corto, cuando el tilde ya casi se dibujó
    val alfaTextos = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(animar) {
        if (animar) {
            delay(INICIO_TEXTOS_MS.milliseconds)
            alfaTextos.animateTo(1f, tween(300))
        }
    }

    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroeExito(animar, tam = if (compacto) 170.dp else 224.dp)
        Spacer(Modifier.height(if (compacto) 20.dp else 32.dp))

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
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                color = TextoOscuro,
                textAlign = TextAlign.Center
            )
            if (!esLectura && !esJefe && estado.retos.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Acertaste ${estado.aciertos} de ${estado.retos.size}",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                    color = Verde
                )
            }
        }

        // Estrellas (anillo radial de tres partes) y XP ganada. Si hay de las dos cosas, van lado a lado.
        val hayAnillo = estrellas != null
        val hayXp = resultado != null && xp > 0
        val tamAnillo = if (compacto) 84.dp else 100.dp
        val retrasoXp = if (hayAnillo) INICIO_ESTRELLAS_MS + 3 * PASO_ESTRELLA_MS + 100L else INICIO_ESTRELLAS_MS

        if (hayAnillo || resultado != null) Spacer(Modifier.height(if (compacto) 16.dp else 24.dp))
        when {
            hayAnillo && hayXp -> Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compacto) 16.dp else 24.dp)
            ) {
                AnilloEstrellas(estrellas!!, animar, onEstrella, tam = tamAnillo)
                DisplayXp(xp, animar, retrasoXp, tamano = 40.sp)
            }

            hayAnillo -> {
                AnilloEstrellas(estrellas!!, animar, onEstrella, tam = tamAnillo)
                // Nodo ya completado antes: no dio XP
                if (resultado != null) {
                    Spacer(Modifier.height(12.dp))
                    DisplayXp(xp, animar, retrasoXp)
                }
            }

            resultado != null -> DisplayXp(xp, animar, retrasoXp)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Dibujo
// ---------------------------------------------------------------------------------------------

/**
 * Tilde blanco dentro de un círculo verde, con aros, ondas y puntitos que orbitan.
 * Entrada (una línea de tiempo 0..1): aros -> onda de choque -> círculo con rebote fuerte -> el tilde se dibuja
 * -> el círculo da un golpecito -> listo. Después queda "vivo": ondas que salen del círculo,
 * aros que respiran, puntitos que orbitan.
 */
@Composable
private fun HeroeExito(animar: Boolean, tam: Dp) {
    val t = remember { Animatable(if (animar) 0f else 1f) }
    var chispas by remember { mutableStateOf(false) }
    // Movimiento de reposo: da una vuelta completa cada CICLO_REPOSO_MS y vuelve a empezar sin saltos
    val reposo = if (animar) {
        rememberInfiniteTransition(label = "reposo").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(CICLO_REPOSO_MS, easing = LinearEasing)),
            label = "reposoValor"
        )
    } else null

    LaunchedEffect(animar) {
        if (animar) {
            launch { t.animateTo(1f, tween(DURACION_HEROE_MS, easing = LinearEasing)) }
            delay((DURACION_HEROE_MS * 0.58f).toLong().milliseconds)   // justo cuando termina de dibujarse el tilde
            chispas = true
        }
    }

    Box(Modifier.size(tam), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(tam)) { dibujarHeroe(t.value, reposo?.value ?: 0f) }
        if (chispas) {
            Chispas(
                modifier = Modifier.requiredSize(tam * 1.25f),
                cantidad = 18,
                colores = listOf(Color.White, ColorHeroe, ColorHeroe.copy(alpha = 0.6f), Dorado),
                duracionMs = 800,
                alcance = 0.6f,
                escalaTamano = 0.8f,
                onTerminado = { chispas = false }
            )
        }
    }
}

private val DOS_PI = (2.0 * PI).toFloat()

/** Rebote más fuerte que el normal: se pasa bastante y vuelve (el círculo "salta"). */
private fun reboteFuerte(x: Float): Float {
    val c1 = 2.9f
    val c3 = c1 + 1f
    return 1f + c3 * (x - 1f).pow(3) + c1 * (x - 1f).pow(2)
}

/** `v` es la entrada (0..1) y `reposo` el ciclo continuo (0..1) que se repite una vez terminada la entrada. */
private fun DrawScope.dibujarHeroe(v: Float, reposo: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension / 2f
    val viva = fase(v, 0.85f, 1f)   // el movimiento de reposo se enciende cuando termina la entrada

    // Ondas que salen del círculo una y otra vez
    if (viva > 0f) {
        for (k in 0..1) {
            val p = (reposo + k * 0.5f) % 1f
            drawCircle(
                ColorHeroe.copy(alpha = 0.26f * (1f - p) * viva),
                radius = r * (0.50f + 0.50f * p), center = c,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }

    // Aros concéntricos: crecen al entrar y después "respiran"
    val respira = 1f + 0.025f * sin(DOS_PI * reposo) * viva
    val a1 = salida(fase(v, 0f, 0.25f))
    val a2 = salida(fase(v, 0.06f, 0.31f))
    drawCircle(ColorHeroe.copy(alpha = 0.08f * a1), radius = r * (0.55f + 0.45f * a1) * respira, center = c)
    drawCircle(ColorHeroe.copy(alpha = 0.16f * a2), radius = r * 0.72f * (0.55f + 0.45f * a2) * respira, center = c)

    // Onda de choque cuando el círculo salta
    val choque = fase(v, 0.16f, 0.55f)
    if (choque in 0.001f..0.999f) {
        drawCircle(
            ColorHeroe.copy(alpha = 0.5f * (1f - choque)),
            radius = r * (0.40f + 0.80f * salida(choque)), center = c,
            style = Stroke(width = 3.dp.toPx() * (1f - choque) + 1f)
        )
    }

    // Puntitos que orbitan despacio alrededor de los aros
    if (viva > 0f) {
        for (i in 0 until 8) {
            val ang = DOS_PI * (i / 8f + reposo * 0.25f)
            val brillo = 0.5f + 0.5f * sin(DOS_PI * (reposo * 2f + i / 8f))
            drawCircle(
                ColorHeroe.copy(alpha = 0.55f * brillo * viva),
                radius = r * 0.016f * (0.6f + 0.8f * brillo),
                center = Offset(c.x + cos(ang) * r * 0.88f, c.y + sin(ang) * r * 0.88f)
            )
        }
    }

    // Círculo central: salta con rebote fuerte, da un golpecito al terminar el tilde y late despacio
    val salto = reboteFuerte(fase(v, 0.14f, 0.46f)).coerceAtLeast(0f)
    val golpe = 1f + 0.09f * sin(PI.toFloat() * fase(v, 0.58f, 0.76f))
    val latido = 1f + 0.025f * sin(DOS_PI * reposo) * viva
    val base = r * 0.48f * golpe * latido
    drawCircle(ColorHeroe, radius = base * salto, center = c)

    // Tilde: se dibuja de a poco
    val p0 = Offset(c.x - 0.36f * base, c.y + 0.02f * base)
    val p1 = Offset(c.x - 0.08f * base, c.y + 0.30f * base)
    val p2 = Offset(c.x + 0.38f * base, c.y - 0.26f * base)
    val l1 = sqrt((p1.x - p0.x).pow(2) + (p1.y - p0.y).pow(2))
    val l2 = sqrt((p2.x - p1.x).pow(2) + (p2.y - p1.y).pow(2))
    val avance = salida(fase(v, 0.38f, 0.60f)) * (l1 + l2)
    if (avance > 0f) {
        val grosor = base * 0.22f
        val f1 = min(avance, l1) / l1
        drawLine(
            Color.White, p0, Offset(p0.x + (p1.x - p0.x) * f1, p0.y + (p1.y - p0.y) * f1),
            strokeWidth = grosor, cap = StrokeCap.Round
        )
        if (avance > l1) {
            val f2 = (avance - l1) / l2
            drawLine(
                Color.White, p1, Offset(p1.x + (p2.x - p1.x) * f2, p1.y + (p2.y - p1.y) * f2),
                strokeWidth = grosor, cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Las estrellas ganadas como un anillo radial dividido en 3 partes (una por estrella), con el mismo trazo
 * redondeado que el anillo de progreso del mapa del curso. Cada parte se llena de a una en naranja, con su sonido
 * y vibración; las no ganadas quedan en gris. En el centro, una estrella y cuántas van (por ejemplo 2/3).
 */
@Composable
private fun AnilloEstrellas(ganadas: Int, animar: Boolean, onGanada: (Int) -> Unit, tam: Dp) {
    val partes = remember { List(3) { i -> Animatable(if (!animar && i < ganadas) 1f else 0f) } }
    val pulso = remember { Animatable(1f) }
    val mostradas by remember { derivedStateOf { partes.count { it.value >= 0.99f } } }

    LaunchedEffect(animar, ganadas) {
        if (animar) {
            for (i in 0 until ganadas.coerceIn(0, 3)) {
                launch {
                    delay((INICIO_ESTRELLAS_MS + i * PASO_ESTRELLA_MS).milliseconds)
                    onGanada(i)
                    partes[i].animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                    pulso.animateTo(1.07f, tween(70))
                    pulso.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 320f))
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .size(tam)
            .graphicsLayer {
                scaleX = pulso.value
                scaleY = pulso.value
            }
            .semantics { contentDescription = "$ganadas de 3 estrellas ganadas" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 8.dp.toPx()
            val lado = Size(size.width - grosor, size.height - grosor)
            val inicio = Offset(grosor / 2f, grosor / 2f)
            val hueco = 24f                       // grados entre una parte y la siguiente (los extremos redondos achican lo visible)
            val barrido = 120f - hueco
            for (i in 0 until 3) {
                val desde = -90f + i * 120f + hueco / 2f
                drawArc(
                    color = BordeClaro, startAngle = desde, sweepAngle = barrido, useCenter = false,
                    topLeft = inicio, size = lado, style = Stroke(width = grosor, cap = StrokeCap.Round)
                )
                val p = partes[i].value
                if (p > 0f) {
                    drawArc(
                        color = Naranja, startAngle = desde, sweepAngle = barrido * p, useCenter = false,
                        topLeft = inicio, size = lado, style = Stroke(width = grosor, cap = StrokeCap.Round)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (mostradas > 0) Naranja else BordeClaro,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "$mostradas/3",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoOscuro
                )
            )
        }
    }
}

/**
 * La XP ganada, grande y en el centro: "+110 XP" sube contando de 0 al valor final, da un golpecito al llegar y
 * suelta chispas. Si el nodo ya estaba completado y no dio XP, en su lugar se avisa con una línea discreta.
 */
@Composable
private fun DisplayXp(xp: Int, animar: Boolean, retrasoMs: Long, tamano: TextUnit = 52.sp) {
    if (xp <= 0) {
        Text(
            text = "Ya habías completado este nodo",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario)
        )
        return
    }

    val valor = remember { Animatable(if (animar) 0f else xp.toFloat()) }
    val alfa = remember { Animatable(if (animar) 0f else 1f) }
    val pulso = remember { Animatable(1f) }

    LaunchedEffect(xp, animar) {
        if (animar) {
            delay(retrasoMs.milliseconds)
            launch { alfa.animateTo(1f, tween(150)) }
            val duracion = (450 + xp * 3).coerceIn(600, 1000)
            valor.animateTo(xp.toFloat(), tween(duracion, easing = FastOutSlowInEasing))
            pulso.animateTo(1.18f, tween(100))
            pulso.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 300f))
        } else {
            valor.snapTo(xp.toFloat())
            alfa.snapTo(1f)
        }
    }

    Box(contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.graphicsLayer {
                alpha = alfa.value
                scaleX = pulso.value
                scaleY = pulso.value
            }
        ) {
            Text(
                text = "+${valor.value.roundToInt()}",
                style = TextStyle(
                    color = Azul,
                    fontSize = tamano,
                    fontWeight = FontWeight.ExtraBold,
                    fontFeatureSettings = "tnum"   // dígitos del mismo ancho: no tiembla mientras cuenta
                )
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "XP",
                style = TextStyle(color = Azul, fontSize = tamano * 0.46f, fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(bottom = tamano.value.dp * 0.17f)
            )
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
    onReintentar: () -> Unit,
    reducir: Boolean
) {
    val errorGuardado = estado.errorGuardado
    val animar = !reducir

    // Los textos aparecen con un fundido corto, cuando el corazón ya casi se rompió
    val alfaTextos = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(animar) {
        if (animar) {
            delay(INICIO_TEXTOS_MS.milliseconds)
            alfaTextos.animateTo(1f, tween(300))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(FondoApp).systemBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val compacto = maxHeight < 640.dp
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HeroeSinVidas(animar, tam = if (compacto) 170.dp else 224.dp)
                Spacer(Modifier.height(if (compacto) 20.dp else 32.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { alpha = alfaTextos.value }
                ) {
                    Text(
                        text = "Te quedaste sin vidas",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                        color = TextoOscuro,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    // Cuenta regresiva hasta la próxima vida, qué hacer mientras y "Conocé Premium"
                    InfoSinVidas()
                }

                when {
                    estado.guardando -> {
                        Spacer(Modifier.height(20.dp))
                        CircularProgressIndicator(Modifier.size(24.dp), color = Azul, strokeWidth = 3.dp)
                        Spacer(Modifier.height(8.dp))
                        Text("Guardando progreso…", color = TextoSecundario, fontSize = 14.sp)
                    }

                    errorGuardado != null -> {
                        Spacer(Modifier.height(16.dp))
                        Text(errorGuardado, color = Rojo, textAlign = TextAlign.Center, fontSize = 15.sp)
                        TextButton(onClick = onReintentar) {
                            Text("Reintentar guardado", color = Azul, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Button(
            onClick = onSalir,
            enabled = !estado.guardando,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Naranja,
                contentColor = Color.White,
                disabledContainerColor = Naranja.copy(alpha = 0.5f),
                disabledContentColor = Color.White.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
                .height(54.dp)
        ) {
            Text("Salir", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Lo mismo que el héroe de "nodo completado", pero en rojo: aros, círculo que salta y, adentro, un corazón blanco
 * que aparece, se agrieta con una línea en zigzag y tiembla. Después queda "vivo": ondas lentas, aros que
 * respiran y un latido débil.
 */
@Composable
private fun HeroeSinVidas(animar: Boolean, tam: Dp) {
    val t = remember { Animatable(if (animar) 0f else 1f) }
    val reposo = if (animar) {
        rememberInfiniteTransition(label = "reposoSinVidas").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(CICLO_REPOSO_MS, easing = LinearEasing)),
            label = "reposoSinVidasValor"
        )
    } else null

    LaunchedEffect(animar) {
        if (animar) t.animateTo(1f, tween(DURACION_HEROE_MS, easing = LinearEasing))
    }

    Canvas(Modifier.size(tam)) { dibujarHeroeSinVidas(t.value, reposo?.value ?: 0f) }
}

/** Zigzag de la grieta, en coordenadas del corazón (0..1), de arriba hacia abajo. */
private val GRIETA = listOf(
    Offset(0.50f, 0.10f), Offset(0.42f, 0.30f), Offset(0.58f, 0.44f), Offset(0.44f, 0.60f), Offset(0.53f, 0.78f)
)

private fun DrawScope.dibujarHeroeSinVidas(v: Float, reposo: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val r = size.minDimension / 2f
    val viva = fase(v, 0.85f, 1f)

    // Ondas lentas que salen del círculo
    if (viva > 0f) {
        for (k in 0..1) {
            val p = (reposo + k * 0.5f) % 1f
            drawCircle(
                Rojo.copy(alpha = 0.22f * (1f - p) * viva),
                radius = r * (0.50f + 0.50f * p), center = c,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }

    // Aros concéntricos: crecen al entrar y después "respiran"
    val respira = 1f + 0.025f * sin(DOS_PI * reposo) * viva
    val a1 = salida(fase(v, 0f, 0.25f))
    val a2 = salida(fase(v, 0.06f, 0.31f))
    drawCircle(Rojo.copy(alpha = 0.08f * a1), radius = r * (0.55f + 0.45f * a1) * respira, center = c)
    drawCircle(Rojo.copy(alpha = 0.16f * a2), radius = r * 0.72f * (0.55f + 0.45f * a2) * respira, center = c)

    // Onda de choque cuando el círculo salta
    val choque = fase(v, 0.16f, 0.55f)
    if (choque in 0.001f..0.999f) {
        drawCircle(
            Rojo.copy(alpha = 0.5f * (1f - choque)),
            radius = r * (0.40f + 0.80f * salida(choque)), center = c,
            style = Stroke(width = 3.dp.toPx() * (1f - choque) + 1f)
        )
    }

    // Círculo central
    val salto = reboteFuerte(fase(v, 0.14f, 0.46f)).coerceAtLeast(0f)
    val base = r * 0.48f * (1f + 0.02f * sin(DOS_PI * reposo) * viva)
    drawCircle(Rojo, radius = base * salto, center = c)

    // Corazón blanco: aparece con rebote, tiembla al agrietarse y después late débilmente
    val aparece = rebote(fase(v, 0.40f, 0.60f)).coerceAtLeast(0f)
    if (aparece <= 0f) return
    val tiembla = fase(v, 0.74f, 0.97f)
    val giro = sin(tiembla * DOS_PI * 3f) * (1f - tiembla) * 9f
    val ancho = base * 1.0f * aparece * (1f + 0.035f * sin(DOS_PI * reposo * 2f) * viva)

    // (u, w) en coordenadas del corazón 0..1 -> píxeles
    fun pt(u: Float, w: Float) = Offset(c.x + (u - 0.5f) * ancho, c.y + (w - 0.46f) * ancho)

    val corazon = Path().apply {
        val p0 = pt(0.5f, 0.92f); moveTo(p0.x, p0.y)
        fun curva(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val a = pt(x1, y1); val b = pt(x2, y2); val d = pt(x3, y3)
            cubicTo(a.x, a.y, b.x, b.y, d.x, d.y)
        }
        curva(0.12f, 0.62f, 0.00f, 0.42f, 0.00f, 0.28f)
        curva(0.00f, 0.10f, 0.14f, 0.00f, 0.27f, 0.00f)
        curva(0.38f, 0.00f, 0.46f, 0.06f, 0.50f, 0.16f)
        curva(0.54f, 0.06f, 0.62f, 0.00f, 0.73f, 0.00f)
        curva(0.86f, 0.00f, 1.00f, 0.10f, 1.00f, 0.28f)
        curva(1.00f, 0.42f, 0.88f, 0.62f, 0.50f, 0.92f)
        close()
    }

    rotate(giro, pivot = c) {
        drawPath(corazon, Color.White)

        // Grieta: se dibuja de arriba hacia abajo, en el color del círculo (como si el corazón se partiera)
        val puntos = GRIETA.map { pt(it.x, it.y) }
        val largos = puntos.zipWithNext { a, b -> sqrt((b.x - a.x).pow(2) + (b.y - a.y).pow(2)) }
        var restante = salida(fase(v, 0.58f, 0.76f)) * largos.sum()
        val grosor = ancho * 0.075f
        for (i in largos.indices) {
            if (restante <= 0f) break
            val f = min(restante, largos[i]) / largos[i]
            val a = puntos[i]; val b = puntos[i + 1]
            drawLine(
                Rojo, a, Offset(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f),
                strokeWidth = grosor, cap = StrokeCap.Round
            )
            restante -= largos[i]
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