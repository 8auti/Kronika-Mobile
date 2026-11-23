package com.example.kronika.ui.nodo.tipos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.kronika.data.model.Reto
import com.example.kronika.ui.nodo.ItemOrdenar
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.nodo.componentes.Insignia
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.VerdeClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario


/**
 * Reto de ordenar: los elementos se arrastran hacia arriba o abajo hasta dejarlos en orden.
 * El botón "Comprobar" y el resultado están en PanelInferior.
 */
@Composable
internal fun PreguntaOrdenar(
    reto: Reto,
    estado: NodoUiState,
    onReordenar: (List<ItemOrdenar>) -> Unit
) {
    // Copia local del orden: se actualiza al instante mientras se arrastra,
    // y cada cambio se le avisa al ViewModel. Se rearma al pasar a otro reto
    // (no al reintentar, así se conserva el orden que armó el usuario).
    val lista = remember(estado.turno) {
        mutableStateListOf<ItemOrdenar>().apply { addAll(estado.ordenar.items) }
    }
    val alturas = remember(estado.turno) { mutableMapOf<Int, Int>() }
    var arrastrandoId by remember(estado.turno) { mutableStateOf<Int?>(null) }
    var desplazamiento by remember(estado.turno) { mutableFloatStateOf(0f) }
    val espacioPx = with(LocalDensity.current) { 20.dp.toPx() } // separación entre elementos
    val comprobada = estado.comprobada

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        lista.forEachIndexed { pos, item ->
            key(item.id) {
                val esArrastrado = arrastrandoId == item.id

                // El gesto va ANTES del graphicsLayer (dentro de ItemArrastrable) para que
                // las posiciones del dedo no se muevan junto con la tarjeta.
                val gesto = if (comprobada) {
                    Modifier
                } else {
                    Modifier.pointerInput(item.id) {
                        detectDragGestures(
                            onDragStart = {
                                arrastrandoId = item.id
                                desplazamiento = 0f
                            },
                            onDragEnd = {
                                arrastrandoId = null
                                desplazamiento = 0f
                            },
                            onDragCancel = {
                                arrastrandoId = null
                                desplazamiento = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                desplazamiento += dragAmount.y

                                val p = lista.indexOfFirst { it.id == item.id }
                                if (p >= 0) {
                                    if (desplazamiento > 0 && p < lista.lastIndex) {
                                        // Hacia abajo: se intercambia al pasar la mitad del siguiente
                                        val h = (alturas[lista[p + 1].id] ?: 0) + espacioPx
                                        if (h > espacioPx && desplazamiento > h / 2f) {
                                            lista.add(p + 1, lista.removeAt(p))
                                            desplazamiento -= h
                                            onReordenar(lista.toList())
                                        }
                                    } else if (desplazamiento < 0 && p > 0) {
                                        // Hacia arriba
                                        val h = (alturas[lista[p - 1].id] ?: 0) + espacioPx
                                        if (h > espacioPx && desplazamiento < -h / 2f) {
                                            lista.add(p - 1, lista.removeAt(p))
                                            desplazamiento += h
                                            onReordenar(lista.toList())
                                        }
                                    }
                                }
                            }
                        )
                    }
                }

                ItemArrastrable(
                    numero = pos + 1,
                    texto = item.texto,
                    arrastrando = esArrastrado,
                    desplazamiento = if (esArrastrado) desplazamiento else 0f,
                    // null = sin comprobar | true = orden correcto (todo verde) | false = incorrecto (todo rojo)
                    acierto = if (comprobada) estado.esCorrecta else null,
                    modifier = Modifier
                        .onSizeChanged { alturas[item.id] = it.height }
                        .then(gesto)
                )
            }
        }
    }
}

/** Tarjeta: número en un cuadradito a la izquierda, texto, y el asa de arrastre a la derecha. */
@Composable
private fun ItemArrastrable(
    numero: Int,
    texto: String,
    arrastrando: Boolean,
    desplazamiento: Float,
    acierto: Boolean?,
    modifier: Modifier = Modifier
) {
    val (fondo, borde, colorTexto) = when (acierto) {
        true -> Triple(VerdeClaro, Verde, Verde)
        false -> Triple(RojoClaro, Rojo, Rojo)
        null -> Triple(Superficie, if (arrastrando) Naranja else BordeClaro, TextoSecundario)
    }
    val estiloTexto = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, color = colorTexto)

    Card(
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = fondo),
        border = BorderStroke(1.dp, borde),
        elevation = CardDefaults.cardElevation(if (arrastrando) 8.dp else 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (arrastrando) 1f else 0f)
            .graphicsLayer { translationY = desplazamiento }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Insignia(texto = numero.toString(), color = colorTexto)
            Spacer(Modifier.width(16.dp))
            Text(text = texto, style = estiloTexto, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "Arrastrar",
                tint = colorTexto
            )
        }
    }
}
