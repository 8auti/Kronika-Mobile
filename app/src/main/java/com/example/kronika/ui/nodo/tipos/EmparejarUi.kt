package com.example.kronika.ui.nodo.tipos

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.VerdeClaro

/** Cómo se ve una carta: tapada, a la vista, elegida, ya emparejada o con error. */
private enum class Aspecto { OCULTA, NORMAL, ELEGIDA, EMPAREJADA, ERROR }

/**
 * Reto de emparejar, en dos columnas:
 * - izquierda: las figuras, en el orden guardado en la base. Empiezan tapadas y se dan vuelta al tocarlas.
 * - derecha: las hazañas, siempre visibles y mezcladas.
 * Se elige una de cada columna; si son pareja quedan en verde, si no se sueltan las dos.
 * La consigna va en la cabecera azul (MarcoNodo) y el botón "Continuar" está en PanelInferior.
 */
@Composable
internal fun PreguntaEmparejar(
    estado: NodoUiState,
    onTocarIzquierda: (Int) -> Unit,
    onTocarDerecha: (Int) -> Unit
) {
    val e = estado.emparejar

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        e.izquierda.indices.forEach { fila ->
            val izquierda = e.izquierda[fila]
            val derecha = e.derecha.getOrNull(fila)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Izquierda: tapada hasta que se elige
                val aspectoIzquierda = when {
                    izquierda.parIndex in e.emparejados -> Aspecto.EMPAREJADA
                    e.izquierdaElegida == fila && e.bloqueado -> Aspecto.ERROR
                    e.izquierdaElegida == fila -> Aspecto.NORMAL
                    else -> Aspecto.OCULTA
                }
                CartaMemoria(
                    texto = izquierda.texto,
                    aspecto = aspectoIzquierda,
                    girable = true,
                    habilitada = aspectoIzquierda == Aspecto.OCULTA && !e.bloqueado,
                    onClick = { onTocarIzquierda(fila) },
                    modifier = Modifier.weight(1f)
                )

                // Derecha: siempre a la vista
                if (derecha != null) {
                    val aspectoDerecha = when {
                        derecha.parIndex in e.emparejados -> Aspecto.EMPAREJADA
                        e.derechaElegida == fila && e.bloqueado -> Aspecto.ERROR
                        e.derechaElegida == fila -> Aspecto.ELEGIDA
                        else -> Aspecto.NORMAL
                    }
                    CartaMemoria(
                        texto = derecha.texto,
                        aspecto = aspectoDerecha,
                        girable = false,
                        habilitada = aspectoDerecha != Aspecto.EMPAREJADA && !e.bloqueado,
                        onClick = { onTocarDerecha(fila) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CartaMemoria(
    texto: String,
    aspecto: Aspecto,
    girable: Boolean,        // true: se da vuelta (columna izquierda) | false: siempre a la vista (derecha)
    habilitada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Giro de 0° (tapada, "?") a 180° (descubierta, con el texto)
    val giro by animateFloatAsState(
        targetValue = if (aspecto == Aspecto.OCULTA) 0f else 180f,
        animationSpec = tween(durationMillis = 300),
        label = "giro"
    )
    val mostrarTexto = !girable || giro > 90f

    // Tapada: azul claro | a la vista: blanca | elegida: borde naranja | acertada: verde | error: rojo
    val (fondo, borde, colorTexto) = when (aspecto) {
        Aspecto.OCULTA -> Triple(AzulClaro, AzulClaro, Azul)
        Aspecto.NORMAL -> Triple(Superficie, BordeClaro, TextoSecundario)
        Aspecto.ELEGIDA -> Triple(NaranjaClaro, Naranja, TextoSecundario)
        Aspecto.EMPAREJADA -> Triple(VerdeClaro, Verde, Verde)
        Aspecto.ERROR -> Triple(RojoClaro, Rojo, Rojo)
    }

    Card(
        onClick = onClick,
        enabled = habilitada,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = fondo, disabledContainerColor = fondo),
        border = BorderStroke(1.dp, borde),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
            .height(110.dp)
            .then(
                if (girable) {
                    Modifier.graphicsLayer {
                        rotationY = giro
                        cameraDistance = 12f * density
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (mostrarTexto) {
                Text(
                    text = texto,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = colorTexto
                    ),
                    textAlign = TextAlign.Center,
                    // Pasada la mitad del giro el texto se contra-rota para que no quede espejado
                    modifier = if (girable) Modifier.graphicsLayer { rotationY = 180f } else Modifier
                )
            } else {
                Text(
                    text = "?",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 32.sp, color = Azul)
                )
            }
        }
    }
}
