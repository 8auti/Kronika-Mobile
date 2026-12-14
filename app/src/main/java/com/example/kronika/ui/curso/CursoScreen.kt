package com.example.kronika.ui.curso

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import com.example.kronika.ui.theme.TextoOscuro
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.model.Nodo
import com.example.kronika.core.preferences.rememberReducirAnimaciones
import com.example.kronika.data.repository.NodoProgreso
import com.example.kronika.ui.nodo.TIPO_EMPAREJAR
import com.example.kronika.ui.nodo.TIPO_JEFE
import com.example.kronika.ui.nodo.TIPO_LECTURA
import com.example.kronika.ui.nodo.TIPO_ORDENAR
import com.example.kronika.ui.nodo.TIPO_TRIVIA
import kotlin.math.sin
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.elegirModo
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.TextoSecundario
import kotlinx.coroutines.flow.first


private val TAM_NODO = 74.dp      // círculo + anillo
private val TAM_CIRCULO = 64.dp   // solo el círculo (el anillo son 5 dp alrededor)
private val AmarilloPulso = Color(0xFFFFE680)   // amarillo claro del pulso del nodo jugable
private val ALTO_ITEM = 150.dp    // separación vertical entre nodos
private val ALTO_ULTIMO = 118.dp  // último nodo de una unidad (con el chip de estrellas debajo)
private val ALTO_ULTIMO_CON_TITULO = 134.dp   // último nodo de una unidad, si es el que sigue (lleva título)
private val AMPLITUD = 46.dp      // cuánto se desvía cada nodo a la izquierda o a la derecha del centro
private val ALTO_GLOBITO = 46.dp  // cuánto sobresale hacia arriba el globo "¡Empezar!"
private val ColorGlobito = Color(0xFFC77700)      // texto del globo "¡Empezar!"
private val PuntosDelCamino: Color get() = elegirModo(Color(0xFFC3C8D1), Color(0xFF495057))   // puntos grises del tramo que todavía no se recorrió

private enum class EstadoNodo { COMPLETADO, ACTUAL, BLOQUEADO }

/** Desvío horizontal de cada nodo: zigzag (los pares a la derecha, los impares a la izquierda) con una pequeña variación. */
private fun desvio(index: Int): Dp {
    val lado = if (index % 2 == 0) 1f else -1f
    return (lado * (AMPLITUD.value + 8f * sin(index * 1.7).toFloat())).dp
}

/** Ícono de cada nodo ya completado, según su tipo de lección. */
private fun iconoDeTipo(tipo: String): ImageVector = when (tipo) {
    TIPO_LECTURA -> Icons.Default.Book
    TIPO_TRIVIA -> Icons.Default.QuestionMark
    TIPO_EMPAREJAR -> Icons.Default.DragHandle
    TIPO_ORDENAR -> Icons.AutoMirrored.Filled.Notes
    TIPO_JEFE -> Icons.Default.EmojiEvents
    else -> Icons.Default.Check
}

// ---------- Armado del camino por unidades ----------

private sealed interface Fila {
    val clave: String

    data class Cabecera(
        val unidad: UnidadUi,
        val numero: Int,
        val nodoIds: List<String>,
        val nodosConEstrellas: Int      // las lecturas no dan estrellas
    ) : Fila {
        override val clave get() = "unidad_${unidad.id}"
    }

    /** Unidad que existe en el curso pero todavía no tiene nodos. */
    data class Vacia(val unidadId: String) : Fila {
        override val clave get() = "vacia_$unidadId"
    }

    /** `posicion` es el lugar global del nodo en el curso (sirve para la onda y para el desbloqueo). */
    data class ItemNodo(val nodo: Nodo, val posicion: Int, val esUltimoDeUnidad: Boolean) : Fila {
        override val clave get() = nodo.id
    }
}

private class Camino(val filas: List<Fila>, val ordenados: List<Nodo>)

/**
 * Agrupa los nodos por unidad: unidades por `orden`, y dentro de cada una los nodos por `orden`.
 * El `orden` de los nodos solo se compara dentro de su unidad (puede reiniciarse en cada una).
 * Todas las unidades del curso se muestran, tengan nodos o no.
 * Los nodos cuya unidad no existe van al final, sin cabecera.
 */
private fun construirCamino(nodos: List<Nodo>, unidades: List<UnidadUi>): Camino {
    val filas = mutableListOf<Fila>()
    val ordenados = mutableListOf<Nodo>()

    fun agregarGrupo(unidad: UnidadUi?, numero: Int, grupo: List<Nodo>) {
        val ordenado = grupo.sortedBy { it.orden }
        if (unidad != null) filas += Fila.Cabecera(unidad, numero, ordenado.map { it.id }, ordenado.count { it.tipo != TIPO_LECTURA })
        if (ordenado.isEmpty()) {
            if (unidad != null) filas += Fila.Vacia(unidad.id)
            return
        }
        ordenado.forEachIndexed { i, nodo ->
            filas += Fila.ItemNodo(nodo, ordenados.size, esUltimoDeUnidad = i == ordenado.lastIndex)
            ordenados += nodo
        }
    }

    // `unidad` acepta tanto "unidad_id" como "unidadId" de Firestore
    val porUnidad = nodos.groupBy { it.unidad }
    unidades.sortedBy { it.orden }.forEachIndexed { i, unidad ->
        agregarGrupo(unidad, i + 1, porUnidad[unidad.id].orEmpty())
    }

    val conocidas = unidades.map { it.id }.toSet()
    agregarGrupo(null, 0, nodos.filter { it.unidad !in conocidas })

    return Camino(filas, ordenados)
}

/**
 * Estado de cada nodo según el progreso guardado.
 * - Completado: marcado como completado en el progreso.
 * - Actual (desbloqueado): todos sus `requiere` completados; si no tiene `requiere`,
 *   se desbloquea al completar el nodo anterior (en el orden del camino, cruzando unidades).
 * - Bloqueado: el resto.
 */
private fun calcularEstados(
    nodos: List<Nodo>,
    progreso: Map<String, NodoProgreso>
): Map<String, EstadoNodo> {
    val ids = nodos.map { it.id }.toSet()
    fun hecho(id: String) = progreso[id]?.completado == true

    return nodos.mapIndexed { i, nodo ->
        val estado = when {
            hecho(nodo.id) -> EstadoNodo.COMPLETADO
            else -> {
                // Un prerrequisito borrado no bloquea (igual que en la function)
                val requisitos = nodo.requiere.filter { it in ids }
                val desbloqueado =
                    if (requisitos.isNotEmpty()) requisitos.all(::hecho)
                    else i == 0 || hecho(nodos[i - 1].id)
                if (desbloqueado) EstadoNodo.ACTUAL else EstadoNodo.BLOQUEADO
            }
        }
        nodo.id to estado
    }.toMap()
}

/**
 * El próximo nodo jugable de un curso: el primero que falta completar (null si ya están todos).
 * Es el mismo que la pantalla del curso marca como "actual"; lo usa la pantalla de racha.
 */
internal fun proximoNodo(
    nodos: List<Nodo>,
    unidades: List<UnidadUi>,
    progreso: Map<String, NodoProgreso>
): Nodo? {
    val camino = construirCamino(nodos, unidades)
    val estados = calcularEstados(camino.ordenados, progreso)
    return camino.ordenados.firstOrNull { estados[it.id] == EstadoNodo.ACTUAL }
}

// ---------- Pantalla ----------

@Composable
fun CursoScreen(
    onBack: () -> Unit,
    onNodoClick: (Nodo) -> Unit,
    vm: CursoViewModel = viewModel()   // mismo paquete (ui.curso): no necesita import
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val progreso by vm.progreso.collectAsStateWithLifecycle()
    val unidades by vm.unidades.collectAsStateWithLifecycle()
    val vidas by vm.vidas.collectAsStateWithLifecycle()
    val progresoListo by vm.progresoListo.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val reducirAnimaciones = rememberReducirAnimaciones()

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            BarraSuperior(titulo = vm.cursoNombre, vidas = vidas, onBack = onBack)

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (val s = estado) {
                    CursoUiState.Cargando ->
                        CircularProgressIndicator(Modifier.align(Alignment.Center))

                    is CursoUiState.Error ->
                        Column(
                            Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(s.mensaje)
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = vm::cargar) { Text("Reintentar") }
                        }

                    is CursoUiState.Exito ->
                        if (s.nodos.isEmpty() && unidades.isEmpty()) {
                            Text("Este curso todavía no tiene nodos", Modifier.align(Alignment.Center))
                        } else {
                            val camino = remember(s.nodos, unidades) { construirCamino(s.nodos, unidades) }
                            val estados = remember(camino, progreso) {
                                calcularEstados(camino.ordenados, progreso)
                            }
                            // El nodo jugable que pulsa: el primero que falta completar (ninguno si ya están todos)
                            val idJugable = remember(camino, estados) {
                                camino.ordenados.firstOrNull { estados[it.id] == EstadoNodo.ACTUAL }?.id
                            }

                            // Al entrar, la lista se acomoda para que la próxima lección ya se vea (sin que
                            // el usuario tenga que buscarla). Espera a que llegue el avance, y si después
                            // cambia la lección jugable (completó una) se desplaza con animación.
                            var yaPosicionada by remember { mutableStateOf(false) }
                            LaunchedEffect(idJugable, progresoListo) {
                                if (!progresoListo || idJugable == null) return@LaunchedEffect
                                val indice = camino.filas.indexOfFirst {
                                    it is Fila.ItemNodo && it.nodo.id == idJugable
                                }
                                if (indice < 0) return@LaunchedEffect

                                // Hay que esperar al primer armado de la lista para conocer el alto disponible
                                val alto = snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }

                                // Si ya se ve entera en pantalla, no se mueve nada
                                val info = listState.layoutInfo
                                val visible = info.visibleItemsInfo.firstOrNull { it.index == indice }
                                val yaALaVista = visible != null &&
                                        visible.offset >= 0 &&
                                        visible.offset + visible.size <= info.viewportEndOffset
                                if (!yaALaVista) {
                                    // El nodo queda a un tercio de la altura: se ve él y varias lecciones que siguen
                                    val desfase = -(alto / 3)
                                    if (yaPosicionada && !reducirAnimaciones) listState.animateScrollToItem(indice, desfase)
                                    else listState.scrollToItem(indice, desfase)
                                }
                                yaPosicionada = true
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 40.dp, bottom = 24.dp)
                            ) {
                                items(camino.filas, key = { it.clave }) { fila ->
                                    when (fila) {
                                        is Fila.Cabecera -> TarjetaUnidad(
                                            numero = fila.numero,
                                            titulo = fila.unidad.titulo,
                                            completados = fila.nodoIds.count { estados[it] == EstadoNodo.COMPLETADO },
                                            total = fila.nodoIds.size,
                                            estrellasGanadas = fila.nodoIds.sumOf {
                                                if (estados[it] == EstadoNodo.COMPLETADO) progreso[it]?.estrellas ?: 0 else 0
                                            },
                                            estrellasPosibles = fila.nodosConEstrellas * 3,
                                            reducirAnimaciones = reducirAnimaciones
                                        )
                                        is Fila.Vacia -> UnidadVacia()
                                        is Fila.ItemNodo -> ItemNodo(
                                            posicion = fila.posicion,
                                            nodo = fila.nodo,
                                            estado = estados[fila.nodo.id] ?: EstadoNodo.BLOQUEADO,
                                            esJugable = fila.nodo.id == idJugable,
                                            animar = !reducirAnimaciones,
                                            estrellas = progreso[fila.nodo.id]?.estrellas ?: 0,
                                            esUltimo = fila.esUltimoDeUnidad,
                                            onClick = { onNodoClick(fila.nodo) }
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        }
    }
}

/** Arriba: flecha para volver, nombre del curso centrado y vidas a la derecha. */
@Composable
private fun BarraSuperior(titulo: String, vidas: VidasUi?, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(start = 4.dp, end = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextoSecundario)
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, color = TextoSecundario),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        // Lugar fijo para las vidas: así el título queda centrado aunque todavía no carguen
        Row(
            modifier = Modifier.width(48.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (vidas != null) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Vidas",
                    tint = Rojo,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (vidas.infinitas) "∞" else vidas.cantidad.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = Rojo)
                )
            }
        }
    }
}

/**
 * Tarjeta azul de la unidad: "Unidad N", su nombre, las estrellas ganadas y un anillo con los nodos
 * completados. La franja clara de abajo le da relieve.
 */
@Composable
private fun TarjetaUnidad(
    numero: Int,
    titulo: String,
    completados: Int,
    total: Int,
    estrellasGanadas: Int,
    estrellasPosibles: Int,
    reducirAnimaciones: Boolean
) {
    val forma = RoundedCornerShape(20.dp)

    Box(Modifier.fillMaxWidth().padding(horizontal = 15.dp)) {
        Box(Modifier.matchParentSize().padding(top = 6.dp).background(AzulClaro, forma))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
                .clip(forma)
                .background(Azul)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Unidad $numero",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 28.sp, color = Color.White)
                )
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, color = Color.White),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (estrellasPosibles > 0) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.25f))
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$estrellasGanadas/$estrellasPosibles",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = Color.White)
                        )
                    }
                }
            }
            if (total > 0) {
                Spacer(Modifier.width(12.dp))
                AnilloDeProgreso(completados, total, reducirAnimaciones)
            }
        }
    }
    Spacer(Modifier.height(35.dp))
}

/** Anillo blanco que se va llenando con los nodos completados; el número va en el centro. */
@Composable
private fun AnilloDeProgreso(completados: Int, total: Int, reducirAnimaciones: Boolean) {
    val meta = if (total > 0) (completados / total.toFloat()).coerceIn(0f, 1f) else 0f
    val progreso by animateFloatAsState(
        targetValue = meta,
        animationSpec = if (reducirAnimaciones) snap() else tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "anilloUnidad"
    )

    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val grosor = 6.dp.toPx()
            val tamano = Size(size.width - grosor, size.height - grosor)
            val inicio = Offset(grosor / 2, grosor / 2)
            drawArc(
                color = Color.White.copy(alpha = 0.3f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = inicio,
                size = tamano,
                style = Stroke(width = grosor)
            )
            if (progreso > 0f) {
                drawArc(
                    color = Color.White,
                    startAngle = -90f,
                    sweepAngle = 360f * progreso,
                    useCenter = false,
                    topLeft = inicio,
                    size = tamano,
                    style = Stroke(width = grosor, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$completados/$total",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = Color.White)
        )
    }
}

@Composable
private fun UnidadVacia() {
    Text(
        text = "Esta unidad todavía no tiene nodos",
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, color = TextoSecundario),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
    )
}

/** Píldora blanca con tres estrellas: las ganadas en naranja, el resto en gris. */
@Composable
private fun ChipDeEstrellas(cantidad: Int) {
    Surface(shape = RoundedCornerShape(50), color = Color.White, shadowElevation = 2.dp) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            repeat(3) { i ->
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = if (i < cantidad) Naranja else Color(0xFFDEE2E6), // la píldora es blanca en ambos modos
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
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
private fun ConPulso(activo: Boolean, contenido: @Composable () -> Unit) {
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
            .size(TAM_NODO)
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
private fun ItemNodo(
    posicion: Int,
    nodo: Nodo,
    estado: EstadoNodo,
    esJugable: Boolean,   // el nodo que sigue: lleva el globo "¡Empezar!" y el halo
    animar: Boolean,      // false si el usuario pidió reducir animaciones
    estrellas: Int,       // 0 si no tiene
    esUltimo: Boolean,    // último nodo de su unidad: no dibuja la línea hacia el siguiente
    onClick: () -> Unit
) {
    val dx = desvio(posicion)
    val dxSiguiente = desvio(posicion + 1)

    // Tramo ya recorrido (este nodo está completado): línea azul continua. El que falta: puntos grises.
    val recorrido = estado == EstadoNodo.COMPLETADO

    // Solo los nodos completados que dan estrellas llevan el chip; solo el que sigue lleva el título
    val muestraEstrellas = recorrido && nodo.tipo != TIPO_LECTURA
    val muestraTitulo = estado == EstadoNodo.ACTUAL
    val alto = when {
        !esUltimo -> ALTO_ITEM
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
                    val y0 = TAM_NODO.toPx() / 2
                    val x1 = centro + dxSiguiente.toPx()
                    val y1 = ALTO_ITEM.toPx() + TAM_NODO.toPx() / 2
                    val medio = (y0 + y1) / 2
                    val curva = Path().apply {
                        moveTo(x0, y0)
                        cubicTo(x0, medio, x1, medio, x1, y1)
                    }
                    if (recorrido) {
                        drawPath(
                            path = curva,
                            color = Azul,
                            style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                        )
                    } else {
                        drawPath(
                            path = curva,
                            color = PuntosDelCamino,
                            style = Stroke(
                                width = 8.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 22.dp.toPx()))
                            )
                        )
                    }
                }
            }
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).offset(x = dx),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Completado: azul con el ícono de su tipo | Actual: naranja con play | Bloqueado: gris con candado
            val fondo = when (estado) {
                EstadoNodo.COMPLETADO -> Azul
                EstadoNodo.ACTUAL -> Naranja
                EstadoNodo.BLOQUEADO -> GrisClaro
            }
            val anillo: Color = when (estado) {
                EstadoNodo.COMPLETADO -> AzulClaro
                EstadoNodo.ACTUAL -> NaranjaClaro
                EstadoNodo.BLOQUEADO -> GrisClaro.copy(alpha = 0.55f)
            }
            val icono = when (estado) {
                EstadoNodo.COMPLETADO -> iconoDeTipo(nodo.tipo)
                EstadoNodo.ACTUAL -> Icons.Default.PlayArrow
                EstadoNodo.BLOQUEADO -> Icons.Default.Lock
            }

            Box(contentAlignment = Alignment.TopCenter) {
                ConPulso(activo = esJugable && animar) {
                    Box(
                        modifier = Modifier
                            .size(TAM_NODO)
                            .clip(CircleShape)
                            .clickable(enabled = estado != EstadoNodo.BLOQUEADO, onClick = onClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.fillMaxSize().background(anillo))
                        Box(
                            modifier = Modifier.size(TAM_CIRCULO).clip(CircleShape).background(fondo),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icono,
                                contentDescription = nodo.titulo,
                                tint = if (estado == EstadoNodo.BLOQUEADO) TextoSecundario else Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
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

            if (muestraEstrellas) {
                Spacer(Modifier.height(8.dp))
                ChipDeEstrellas(estrellas)
            }
        }
    }
}