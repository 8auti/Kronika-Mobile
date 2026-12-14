package com.example.kronika.ui.nodo.tipos

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.kronika.data.model.Reto
import com.example.kronika.ui.nodo.componentes.EstadoOpcion
import com.example.kronika.ui.nodo.componentes.OpcionRespuesta

/**
 * Reto de trivia: tocar una opción es responder. Al instante se marca la correcta en verde y,
 * si la elegida estaba mal, esa en rojo; las demás quedan atenuadas.
 * La pregunta va en la cabecera azul (MarcoNodo) y el resultado en TextoAyuda / PanelInferior.
 */
@Composable
internal fun PreguntaMultipleChoice(
    reto: Reto,
    seleccion: Int?,
    comprobada: Boolean,
    onResponder: (Int) -> Unit,
    descartadas: Set<Int> = emptySet(),   // quitadas por una carta: atenuadas y sin poder tocarse
    falladas: Set<Int> = emptySet(),      // falladas con Otra chance: en rojo
    revelada: Boolean = false             // Visión: la correcta se ve en verde antes de responder
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        reto.opciones.forEachIndexed { i, texto ->
            val estadoOpcion = when {
                comprobada && i == reto.correctaIndex -> EstadoOpcion.CORRECTA
                comprobada && i == seleccion -> EstadoOpcion.INCORRECTA
                i in falladas -> EstadoOpcion.INCORRECTA
                comprobada -> EstadoOpcion.ATENUADA
                i in descartadas -> EstadoOpcion.ATENUADA
                revelada && i == reto.correctaIndex -> EstadoOpcion.CORRECTA
                else -> EstadoOpcion.NORMAL
            }
            OpcionRespuesta(
                letra = ('A' + i).toString(),
                texto = texto,
                estado = estadoOpcion,
                habilitada = !comprobada && i !in descartadas && i !in falladas,
                onClick = { onResponder(i) }
            )
        }
    }
}
