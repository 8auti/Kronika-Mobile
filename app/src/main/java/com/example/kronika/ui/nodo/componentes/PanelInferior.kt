package com.example.kronika.ui.nodo.componentes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.model.Reto
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.nodo.TIPO_EMPAREJAR
import com.example.kronika.ui.nodo.TIPO_JEFE
import com.example.kronika.ui.nodo.TIPO_ORDENAR
import com.example.kronika.ui.nodo.TIPO_TRIVIA
import com.example.kronika.ui.nodo.sinVidas
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde


/**
 * Botón de abajo de trivia, emparejar y ordenar. Cambia de color según el momento:
 * - Antes de resolver: en ordenar, "Comprobar" (naranja); en trivia y emparejar, "Continuar" gris deshabilitado.
 * - Al resolver: verde si acertó, rojo si no. En ordenar, si falló y quedan vidas, el botón es "Reintentar".
 * El mensaje del resultado va en el contenido (ver `TextoAyuda`), no acá.
 */
@Composable
internal fun PanelInferior(
    estado: NodoUiState,
    onComprobar: () -> Unit,
    onContinuar: () -> Unit,
    onReintentar: () -> Unit,
    // Solo en el duelo con jefe: el botón de mazo a la izquierda (null = sin botón)
    onAbrirMazo: (() -> Unit)? = null,
    cartasLibres: Int = 0,
    mazoResaltado: Boolean = false
) {
    val botonMazo: (@Composable () -> Unit)? =
        if (onAbrirMazo == null) {
            null
        } else {
            val contenido: @Composable () -> Unit = {
                BotonMazo(libres = cartasLibres, resaltado = mazoResaltado, onClick = onAbrirMazo)
            }
            contenido
        }

    if (!estado.comprobada) {
        if (estado.tipoReto == TIPO_ORDENAR) {
            BotonInferior(texto = "Comprobar", habilitado = true, onClick = onComprobar, inicio = botonMazo)
        } else {
            // En el duelo, una trivia sin responder pide elegir; en lo demás queda el "Continuar" apagado
            val texto = if (estado.tipo == TIPO_JEFE && estado.tipoReto == TIPO_TRIVIA) "Elige una respuesta" else "Continuar"
            BotonInferior(texto = texto, habilitado = false, onClick = {}, inicio = botonMazo)
        }
        return
    }

    val correcta = estado.esCorrecta
    val puedeReintentar = estado.tipoReto == TIPO_ORDENAR && !correcta &&
            !sinVidas(estado.vidas, estado.vidasInfinitas)

    BotonInferior(
        texto = if (puedeReintentar) "Reintentar" else "Continuar",
        habilitado = true,
        color = if (correcta) Verde else Rojo,
        onClick = if (puedeReintentar) onReintentar else onContinuar,
        inicio = botonMazo
    )
}

/**
 * Texto debajo del contenido: una pista mientras se juega ("Pulsa la opción correcta") y,
 * al comprobar, el resultado ("Casi. La respuesta correcta era…"). En emparejar queda la pista.
 */
@Composable
internal fun TextoAyuda(estado: NodoUiState, reto: Reto) {
    val estilo = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, color = TextoSecundario)
    val comprobada = estado.comprobada && estado.tipoReto != TIPO_EMPAREJAR

    val texto = if (!comprobada) {
        buildAnnotatedString { append(pista(estado.tipoReto)) }
    } else {
        val (prefijo, resto) = resultado(estado, reto)
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(prefijo) }
            append(resto)
        }
    }

    Spacer(Modifier.height(24.dp))
    Text(
        text = texto,
        style = estilo,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

private fun pista(tipoReto: String): String = when (tipoReto) {
    TIPO_TRIVIA -> "Pulsa la opción correcta"
    TIPO_EMPAREJAR -> "Junta cada ítem con su par"
    TIPO_ORDENAR -> "Arrastra los ítems para ordenarlos"
    else -> ""
}

private fun resultado(estado: NodoUiState, reto: Reto): Pair<String, String> {
    val prefijo = if (estado.esCorrecta) "¡Bien!" else "Casi."
    val resto = when (estado.tipoReto) {
        TIPO_TRIVIA -> reto.opciones.getOrNull(reto.correctaIndex)
            ?.let { " La respuesta correcta era $it." }.orEmpty()
        TIPO_ORDENAR ->
            if (estado.esCorrecta) " El orden es correcto." else " El orden es incorrecto."
        else -> ""
    }
    return prefijo to resto
}

/**
 * Barra de abajo: el botón ancho (píldora) y, opcionalmente, algo a su izquierda (`inicio`), como el botón de
 * mazo del duelo. Naranja por defecto; gris si está deshabilitado. También lo usa la lectura.
 */
@Composable
internal fun BotonInferior(
    texto: String,
    habilitado: Boolean,
    onClick: () -> Unit,
    color: Color = Naranja,
    inicio: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 15.dp, end = 15.dp, top = 16.dp, bottom = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        inicio?.invoke()
        BotonPildora(
            texto = texto,
            habilitado = habilitado,
            onClick = onClick,
            color = color,
            modifier = Modifier.weight(1f)
        )
    }
}

/** El botón en sí: píldora de 54dp de alto, con el texto grande y en negrita. */
@Composable
internal fun BotonPildora(
    texto: String,
    habilitado: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Naranja
) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = Color.White,
            disabledContainerColor = GrisClaro,
            disabledContentColor = TextoDeshabilitado
        ),
        modifier = modifier.fillMaxWidth().height(54.dp)
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}