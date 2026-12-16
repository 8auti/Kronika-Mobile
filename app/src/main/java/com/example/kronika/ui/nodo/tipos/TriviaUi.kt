package com.example.kronika.ui.nodo.tipos

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import com.example.kronika.data.model.Reto
import com.example.kronika.ui.nodo.componentes.EfectoSobreOpcion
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
    revelada: Boolean = false,            // Visión: la correcta se ve en verde antes de responder
    reducirAnimaciones: Boolean = false   // sin los efectos de las cartas sobre cada opción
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
            val esLaRevelada = revelada && i == reto.correctaIndex
            // zIndex: el efecto se asoma por fuera de la tarjeta y tiene que verse por encima de las vecinas
            Box(Modifier.zIndex(if (i in descartadas || esLaRevelada) 1f else 0f)) {
                OpcionRespuesta(
                    letra = ('A' + i).toString(),
                    texto = texto,
                    estado = estadoOpcion,
                    habilitada = !comprobada && i !in descartadas && i !in falladas,
                    onClick = { onResponder(i) }
                )
                // Descarte / 50/50: la opción se rompe. Visión: la correcta se ilumina.
                EfectoSobreOpcion(
                    descartada = i in descartadas,
                    revelada = esLaRevelada,
                    reducirAnimaciones = reducirAnimaciones,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}