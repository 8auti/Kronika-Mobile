package com.example.kronika.ui.lecciones

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.model.Leccion
import kotlin.math.sin

private val Verde = Color(0xFF4F8A5B)
private val Naranja = Color(0xFFF9A825)
private val NaranjaClaro = Color(0xFFFFE08A)
private val GrisNodo = Color(0xFFE6E8EC)
private val GrisIcono = Color(0xFF8A93A3)
private val TextoOscuro = Color(0xFF2B1D14)

private val NODO = 72.dp
private val ALTO_ITEM = 132.dp   // separación vertical entre nodos
private val AMPLITUD = 80.dp     // cuánto se desvía el camino a izquierda/derecha

private enum class EstadoLeccion { COMPLETADA, ACTUAL, BLOQUEADA }

/** Desvío horizontal de cada nodo: genera la onda. */
private fun desvio(index: Int): Dp = (sin(index * 1.1) * AMPLITUD.value).dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeccionesScreen(
    onBack: () -> Unit,
    onLeccionClick: (Leccion) -> Unit,
    vm: LeccionesViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val completadas by vm.completadas.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(vm.cursoNombre, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = estado) {
                LeccionesUiState.Cargando ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                is LeccionesUiState.Error ->
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.mensaje)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = vm::cargar) { Text("Reintentar") }
                    }

                is LeccionesUiState.Exito ->
                    if (s.lecciones.isEmpty()) {
                        Text("Este curso todavía no tiene lecciones", Modifier.align(Alignment.Center))
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 24.dp)
                        ) {
                            itemsIndexed(s.lecciones, key = { _, l -> l.id }) { index, leccion ->
                                val estadoLeccion = when {
                                    index < completadas -> EstadoLeccion.COMPLETADA
                                    index == completadas -> EstadoLeccion.ACTUAL
                                    else -> EstadoLeccion.BLOQUEADA
                                }
                                NodoLeccion(
                                    index = index,
                                    leccion = leccion,
                                    estado = estadoLeccion,
                                    esUltimo = index == s.lecciones.lastIndex,
                                    onClick = { onLeccionClick(leccion) }
                                )
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun NodoLeccion(
    index: Int,
    leccion: Leccion,
    estado: EstadoLeccion,
    esUltimo: Boolean,
    onClick: () -> Unit
) {
    val dx = desvio(index)
    val dxSiguiente = desvio(index + 1)
    val colorLinea = if (estado == EstadoLeccion.COMPLETADA) Naranja else Color(0xFFD5D8DE)

    Box(
        Modifier
            .fillMaxWidth()
            .height(ALTO_ITEM)
            .drawBehind {
                // Curva punteada desde este nodo hasta el siguiente
                if (!esUltimo) {
                    val centro = size.width / 2
                    val x0 = centro + dx.toPx()
                    val y0 = NODO.toPx() / 2
                    val x1 = centro + dxSiguiente.toPx()
                    val y1 = ALTO_ITEM.toPx() + NODO.toPx() / 2
                    val medio = (y0 + y1) / 2
                    val camino = Path().apply {
                        moveTo(x0, y0)
                        cubicTo(x0, medio, x1, medio, x1, y1)
                    }
                    drawPath(
                        path = camino,
                        color = colorLinea,
                        style = Stroke(
                            width = 8.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 22.dp.toPx()))
                        )
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).offset(x = dx),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val fondo = when (estado) {
                EstadoLeccion.COMPLETADA -> Verde
                EstadoLeccion.ACTUAL -> Naranja
                EstadoLeccion.BLOQUEADA -> GrisNodo
            }
            val icono = when {
                estado == EstadoLeccion.COMPLETADA -> Icons.Default.Check
                estado == EstadoLeccion.BLOQUEADA -> Icons.Default.Lock
                //leccion.esJefe -> Icons.Default.Star
                else -> Icons.Default.PlayArrow
            }

            Box(
                modifier = Modifier
                    .size(NODO)
                    .clip(CircleShape)
                    .background(fondo)
                    .then(
                        if (estado == EstadoLeccion.ACTUAL)
                            Modifier.border(5.dp, NaranjaClaro, CircleShape)
                        else Modifier
                    )
                    .clickable(enabled = estado != EstadoLeccion.BLOQUEADA, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = leccion.nombre,
                    tint = if (estado == EstadoLeccion.BLOQUEADA) GrisIcono else Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = leccion.nombre,
                color = TextoOscuro,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .widthIn(max = 150.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.9f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}