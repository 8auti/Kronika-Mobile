package com.example.kronika.ui.coleccion

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.core.feedback.rememberVibracion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Proporción del sobre (ancho / alto): la del asset, 1024 x 1536. Si cambiás de arte, cambiá esto. */
const val PROPORCION_SOBRE = 2f / 3f

/**
 * Altura (0..1) donde se rasga el sobre, medida sobre el asset: justo debajo del sellado acanalado
 * de arriba (que termina cerca del 11 %).
 */
internal const val CORTE_SOBRE = 0.12f

/** Por dónde empieza y cuánto recorre el desgarro, como fracción del ancho. En el asset, el sobre va del 6 % al 94 %. */
private const val INICIO_TIRA = 0.06f
private const val RECORRIDO_TIRA = 0.88f

/** Qué parte de arriba del sobre (0..1) responde al arrastre. */
private const val ZONA_AGARRE = 0.4f

/** Desde cuánto avance (0..1) el desgarro se completa solo al soltar. Menos que eso, vuelve atrás. */
private const val UMBRAL_DESGARRO = 0.8f

private const val DIENTES_CORTE = 12 // par, para que haya un punto justo en el centro

/** Duración de un ciclo completo del brillo (barrido + descanso), en milisegundos. */
private const val PERIODO_BRILLO_MS = 3800

/** Parte del ciclo (0..1) que dura el barrido; el resto la franja descansa fuera del sobre. Con 1f no hay pausa. */
private const val FRACCION_BARRIDO = 0.7f

private val VioletaOscuro = Color(0xFF2A1A5E)

private enum class ParteSobre { SUPERIOR, INFERIOR }

/** Posición horizontal (0..1) del frente del desgarro. Con avance 0 no hay frente (la tira está entera). */
private fun puntaTira(avance: Float): Float =
    if (avance <= 0f) 0f else INICIO_TIRA + RECORRIDO_TIRA * avance

/** Puntos de la línea irregular por donde se rasga. La usan las formas y la luz, así coinciden. */
private fun puntosCorte(w: Float, h: Float): List<Offset> {
    val a = h * 0.012f
    return List(DIENTES_CORTE + 1) { i ->
        val variacion = 0.7f + 0.3f * ((i * 5) % 3)
        val signo = if (i % 2 == 0) -1f else 1f
        Offset(w * i / DIENTES_CORTE, h * CORTE_SOBRE + signo * a * variacion)
    }
}

private fun Path.lineas(puntos: List<Offset>) = puntos.forEach { lineTo(it.x, it.y) }

/**
 * Recorte del asset en dos: `SUPERIOR` es la tira que se rasga e `INFERIOR` el resto, separadas por la
 * línea irregular del corte. Los bordes de afuera no se tocan: ya los define la transparencia del PNG.
 * Con `desde` y `hasta` (0..1, fracción del ancho) se recorta solo un tramo: así la parte de la tira
 * que ya se rasgó puede levantarse sin mover la que sigue pegada.
 */
private class FormaSobre(
    private val parte: ParteSobre,
    private val desde: Float = 0f,
    private val hasta: Float = 1f
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val w = size.width
        val h = size.height
        if (hasta - desde < 0.002f) return Outline.Rectangle(Rect.Zero)

        val corte = puntosCorte(w, h)
        val path = Path().apply {
            when (parte) {
                ParteSobre.SUPERIOR -> {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineas(corte.asReversed())
                }
                ParteSobre.INFERIOR -> {
                    moveTo(corte[0].x, corte[0].y)
                    lineas(corte.drop(1))
                    lineTo(w, h)
                    lineTo(0f, h)
                }
            }
            close()
        }
        if (desde <= 0f && hasta >= 1f) return Outline.Generic(path)

        val recorte = Path().apply { addRect(Rect(w * desde, -1f, w * hasta, h + 1f)) }
        return Outline.Generic(Path.combine(PathOperation.Intersect, path, recorte))
    }
}

/**
 * Sobre cerrado cuya tira de arriba se rasga arrastrando el dedo de izquierda a derecha.
 * El arte sale de `sobre` (un drawable con transparencia y proporción `PROPORCION_SOBRE`).
 *
 * - A medida que se rasga, la parte ya rota se levanta y sale luz de `colorLuz` por la abertura.
 * - Si se suelta antes de llegar a `UMBRAL_DESGARRO`, la tira vuelve a su lugar.
 * - Si se pasa del umbral (o se llega al final), se completa: destello, la tira sale volando, el resto
 *   del sobre cae, y se llama a `onAbierto` (mostrar la carta) y después a `onTerminado` (sacar el sobre).
 *
 * `desgarro` (0..1) lo crea quien lo usa, para poder reaccionar al avance (por ejemplo, teñir el fondo).
 * `onTick` se llama cada 10 % de avance (sirve para un "crrrr" de sonido). `onRompiendo` se llama una
 * sola vez, al empezar la rotura final.
 */
@Composable
fun SobreCarta(
    cantidad: Int,
    desgarro: Animatable<Float, AnimationVector1D>,
    colorLuz: Color,
    onTick: () -> Unit,
    onRompiendo: () -> Unit,
    onAbierto: () -> Unit,
    onTerminado: () -> Unit,
    reducirAnimaciones: Boolean,
    modifier: Modifier = Modifier,
    @DrawableRes sobre: Int = R.drawable.sobre_reloj_arena
) {
    val scope = rememberCoroutineScope()
    val vibracion = rememberVibracion()

    var rompiendo by remember { mutableStateOf(false) }
    var ultimoPaso by remember { mutableStateOf(0) }
    var sosteniendo by remember { mutableStateOf(false) }   // el dedo está agarrando la tira

    val escala = remember { Animatable(1f) }
    val abrir = remember { Animatable(0f) }
    val destello = remember { Animatable(0f) }

    val formaInferior = remember { FormaSobre(ParteSobre.INFERIOR) }

    // Barrido de brillo: empieza y termina con la franja fuera del sobre, así el bucle no se corta.
    // Sin brillo si se pidió reducir animaciones.
    val ciclo = if (reducirAnimaciones) {
        null
    } else {
        rememberInfiniteTransition(label = "brillo").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(PERIODO_BRILLO_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "brillo"
        )
    }
    // Se lee recién al dibujar (no al componer), así el sobre no se recompone en cada fotograma
    val brillo: () -> Float = { ((ciclo?.value ?: 1f) / FRACCION_BARRIDO).coerceIn(0f, 1f) }
    // Rebote suave del agarre mientras nadie toca el sobre, para insinuar "deslizá"
    val pista = if (reducirAnimaciones) {
        null
    } else {
        rememberInfiniteTransition(label = "pista").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pista"
        )
    }

    // Reloj continuo (en segundos) para las partículas: no se reinicia nunca, así no hay saltos
    val tiempo = remember { mutableStateOf(0f) }
    val camino = remember { Path() }
    if (!reducirAnimaciones) {
        LaunchedEffect(Unit) {
            var primero = -1L
            while (true) {
                withFrameNanos { nanos ->
                    if (primero < 0L) primero = nanos
                    tiempo.value = (nanos - primero) / 1_000_000_000f
                }
            }
        }
    }

    // Soltar el dedo: completa si se pasó del umbral; si no, la tira vuelve a su lugar
    fun soltar() {
        sosteniendo = false
        if (rompiendo) return
        scope.launch {
            if (desgarro.value >= UMBRAL_DESGARRO) {
                rompiendo = true
            } else {
                if (reducirAnimaciones) {
                    desgarro.snapTo(0f)
                } else {
                    launch {
                        escala.snapTo(0.96f)
                        escala.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = 500f))
                    }
                    desgarro.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f))
                }
                ultimoPaso = 0
            }
        }
    }

    // Vibración continua mientras se sostiene la tira: más fuerte cuanto más avanzó el rasgado.
    // Sigue aunque el dedo esté quieto, y se corta al soltar o al romperse.
    LaunchedEffect(sosteniendo) {
        if (!sosteniendo) return@LaunchedEffect
        try {
            while (true) {
                val avance = desgarro.value.coerceIn(0f, 1f)
                vibracion.pulso(intensidad = 0.1f + 0.9f * avance)
                delay(45)
            }
        } finally {
            if (!rompiendo) vibracion.cancelar()   // si se rompió, no pisar la vibración de la explosión
        }
    }

    // Rotura final: se termina de rasgar, destello y todo sale volando
    LaunchedEffect(rompiendo) {
        if (!rompiendo) return@LaunchedEffect
        sosteniendo = false
        onRompiendo()
        vibracion.explosion()
        if (reducirAnimaciones) {
            desgarro.snapTo(1f)
            onAbierto()
            onTerminado()
            return@LaunchedEffect
        }
        launch { desgarro.animateTo(1f, tween(140)) }
        launch {
            escala.animateTo(1.1f, tween(120))
            escala.animateTo(1f, tween(300))
        }
        launch {
            destello.animateTo(1f, tween(120))
            destello.animateTo(0f, tween(500))
        }
        launch { abrir.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
        delay(300)
        onAbierto()
        delay(500)
        onTerminado()
    }

    Box(
        modifier = modifier
            .aspectRatio(PROPORCION_SOBRE)
            .graphicsLayer {
                val t = desgarro.value.coerceIn(0f, 1f)
                scaleX = escala.value
                scaleY = escala.value
                // Temblor leve que crece con el desgarro: da sensación de esfuerzo
                translationX = if (reducirAnimaciones) 0f else sin(t * 60f) * 2.dp.toPx() * t
            }
    ) {
        // Cuerpo del sobre: queda quieto mientras se rasga y cae al romperse
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val a = abrir.value
                shape = formaInferior
                clip = true
                translationY = 160.dp.toPx() * a
                rotationZ = 6f * a
                alpha = 1f - a
            }
        ) { CuerpoSobre(sobre, cantidad, brillo) }

        // Tira todavía pegada (a la derecha de donde va el desgarro)
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val t = desgarro.value.coerceIn(0f, 1f)
                val a = abrir.value
                shape = FormaSobre(ParteSobre.SUPERIOR, desde = puntaTira(t), hasta = 1f)
                clip = true
                translationY = -220.dp.toPx() * a
                alpha = 1f - a * a
            }
        ) { CuerpoSobre(sobre, cantidad, brillo) }

        // Tira ya rasgada (a la izquierda): se levanta girando sobre el punto donde va el desgarro
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val t = desgarro.value.coerceIn(0f, 1f)
                val a = abrir.value
                val punta = puntaTira(t)
                shape = FormaSobre(ParteSobre.SUPERIOR, desde = 0f, hasta = punta)
                clip = true
                transformOrigin = TransformOrigin(punta, CORTE_SOBRE)
                rotationZ = 26f * sqrt(t) + 25f * a
                translationY = -4.dp.toPx() * t - 220.dp.toPx() * a
                alpha = 1f - a * a
            }
        ) { CuerpoSobre(sobre, cantidad, brillo) }

        // Luz que sale por la abertura y agarre que invita a deslizar
        Box(
            Modifier.fillMaxSize().drawBehind {
                val t = desgarro.value.coerceIn(0f, 1f)
                dibujarLuz(t, colorLuz)
                if (!reducirAnimaciones) {
                    dibujarDestellos(
                        tiempo = tiempo.value,
                        avance = t,
                        x0 = size.width * INICIO_TIRA,
                        x1 = size.width * puntaTira(t),
                        yCorte = size.height * CORTE_SOBRE,
                        colorLuz = colorLuz,
                        alfaGlobal = 1f - abrir.value,   // se apagan mientras el sobre se rompe
                        camino = camino
                    )
                }
                if (!rompiendo && t < 0.97f) dibujarAgarre(t, pista?.value ?: 0f)
            }
        )

        // Destello blanco teñido que sale del sobre (se dibuja fuera de sus bordes, no se recorta)
        Box(
            Modifier.fillMaxSize().drawBehind {
                val f = destello.value
                if (f > 0f) {
                    val radio = size.width * 1.4f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = f),
                                colorLuz.copy(alpha = 0.6f * f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = radio
                        ),
                        radius = radio
                    )
                }
            }
        )

        // Zona que recibe el arrastre (la parte de arriba del sobre)
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .fillMaxHeight(ZONA_AGARRE)
                .pointerInput(rompiendo) {
                    if (rompiendo) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = {
                            sosteniendo = true
                            scope.launch { desgarro.stop() }
                        },
                        onDragEnd = { soltar() },
                        onDragCancel = { soltar() }
                    ) { cambio, arrastre ->
                        cambio.consume()
                        scope.launch {
                            val nuevo = (desgarro.value + arrastre / (size.width * RECORRIDO_TIRA))
                                .coerceIn(0f, 1f)
                            desgarro.snapTo(nuevo)

                            val paso = (nuevo * 10).toInt()
                            if (paso != ultimoPaso) {
                                ultimoPaso = paso
                                onTick()
                            }
                            if (nuevo >= 1f) rompiendo = true
                        }
                    }
                }
        )
    }
}

/**
 * El arte del sobre, entero. Las piezas (cuerpo y tiras) lo muestran recortado distinto.
 * Si se ganó más de una carta, aparece además una ficha con la cantidad.
 */
@Composable
private fun CuerpoSobre(@DrawableRes sobre: Int, cantidad: Int, brillo: () -> Float) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(sobre),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxSize()
                // Capa propia: así el brillo (SrcAtop) solo pinta donde el PNG es opaco
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    dibujarBrillo(brillo())
                }
        )
        if (cantidad > 1) {
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = maxHeight * 0.1f)) {
                EtiquetaCantidad(cantidad)
            }
        }
    }
}

/** Ficha "(3) CARTAS": un círculo dorado con el número y el texto, sobre una pastilla oscura. */
@Composable
private fun EtiquetaCantidad(cantidad: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(VioletaOscuro.copy(alpha = 0.88f))
            .border(1.5.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(24.dp).background(Color(0xFFFFD54F), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$cantidad",
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Black, color = VioletaOscuro)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = "CARTAS",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp,
                color = Color.White
            )
        )
    }
}

/**
 * Franja de brillo que cruza el sobre en diagonal, solo sobre los píxeles opacos.
 *
 * `posicion` va de 0 a 1. Con 0 la franja está entera fuera del sobre (antes de entrar) y con 1 también
 * (después de salir); por eso el bucle empalma sin corte. Se calcula con la proyección de las esquinas
 * sobre la dirección del barrido, así vale para cualquier proporción de sobre.
 */
private fun DrawScope.dibujarBrillo(posicion: Float) {
    if (posicion <= 0f || posicion >= 1f) return   // franja fuera del sobre: no hay nada que dibujar

    val direccion = Offset(0.94f, 0.34f)            // hacia dónde avanza (unos 20° hacia abajo)
    val mitad = size.width * 0.25f                  // media anchura de la franja, medida en esa dirección
    val recorrido = size.width * direccion.x + size.height * direccion.y   // largo del sobre en esa dirección
    val centro = -mitad + (recorrido + 2f * mitad) * posicion

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.28f), Color.Transparent),
            start = direccion * (centro - mitad),
            end = direccion * (centro + mitad)
        ),
        blendMode = BlendMode.SrcAtop
    )
}

/**
 * Luz de `color` que sale por la parte ya rasgada: un resplandor blando a lo largo del corte,
 * una cortina de luz que se derrama hacia arriba y una línea brillante. Todo crece con `t`
 * (0 = cerrado, 1 = rasgado entero).
 */
private fun DrawScope.dibujarLuz(t: Float, color: Color) {
    if (t <= 0.01f) return
    val y = size.height * CORTE_SOBRE
    val x0 = size.width * INICIO_TIRA
    val x1 = size.width * puntaTira(t)
    val largoCorte = x1 - x0

    // Resplandor blando: varios círculos de luz repartidos a lo largo del corte
    val pasos = 8
    val radio = size.width * (0.16f + 0.18f * t)
    for (k in 0..pasos) {
        val centro = Offset(x0 + largoCorte * k / pasos, y)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.45f * t), Color.Transparent),
                center = centro,
                radius = radio
            ),
            radius = radio,
            center = centro
        )
    }

    // Luz que se derrama hacia arriba por la abertura: varias elipses blandas y altas, repartidas a lo largo
    // del corte, que se mezclan en una sola cortina de luz. Crece con el rasgado. Se recorta a la altura del
    // corte para que no tiña el cuerpo del sobre que queda abajo.
    val luz = lerp(color, Color.White, 0.35f)
    val subida = size.height * (0.14f + 0.42f * t)    // hasta dónde sube la luz
    val ancho = size.width * (0.10f + 0.10f * t)      // cuánto se abre cada columna
    val columnas = 7
    clipRect(left = -size.width, top = -size.height, right = size.width * 2f, bottom = y + 4.dp.toPx()) {
        for (k in 0 until columnas) {
            val c = Offset(x0 + largoCorte * (k + 0.5f) / columnas, y)
            // Un círculo de luz estirado hacia arriba (el pivote está en el corte)
            scale(scaleX = 1f, scaleY = subida / ancho, pivot = c) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            luz.copy(alpha = 0.40f * t),
                            luz.copy(alpha = 0.14f * t),
                            Color.Transparent
                        ),
                        center = c,
                        radius = ancho
                    ),
                    radius = ancho,
                    center = c
                )
            }
        }
    }

    // Línea de luz sobre el corte: halo del color y núcleo blanco
    drawLine(color.copy(alpha = 0.55f * t), Offset(x0, y), Offset(x1, y), 12.dp.toPx(), StrokeCap.Round)
    drawLine(Color.White.copy(alpha = min(1f, t * 2f)), Offset(x0, y), Offset(x1, y), 3.dp.toPx(), StrokeCap.Round)
}

/** Ficha con una flecha que marca por dónde seguir rasgando. `pista` (0..1) la hace rebotar en reposo. */
private fun DrawScope.dibujarAgarre(t: Float, pista: Float) {
    val r = 13.dp.toPx()
    val rebote = if (t < 0.02f) pista * 14.dp.toPx() else 0f
    val x = size.width * (INICIO_TIRA + RECORRIDO_TIRA * t) + rebote
    val y = size.height * CORTE_SOBRE

    drawCircle(Color.Black.copy(alpha = 0.25f), r * 1.15f, Offset(x, y + 2.dp.toPx()))
    drawCircle(Color.White, r, Offset(x, y))
    val flecha = Path().apply {
        moveTo(x - r * 0.25f, y - r * 0.45f)
        lineTo(x + r * 0.30f, y)
        lineTo(x - r * 0.25f, y + r * 0.45f)
    }
    drawPath(flecha, VioletaOscuro, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}