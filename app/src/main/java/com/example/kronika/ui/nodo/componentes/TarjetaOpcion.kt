package com.example.kronika.ui.nodo.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.VerdeClaro


/** Estados visuales de una opción: sin responder, la correcta, la elegida que estaba mal, o una que quedó de lado. */
internal enum class EstadoOpcion { NORMAL, CORRECTA, INCORRECTA, ATENUADA }

/**
 * Cuadradito con una letra o un número (A, B, C… / 1, 2, 3…), o con un ícono (check / X) cuando va relleno.
 * Lo usan la trivia y el ordenar.
 */
@Composable
internal fun Insignia(
    texto: String,
    color: Color,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    rellena: Boolean = false
) {
    val forma = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(forma)
            .then(if (rellena) Modifier.background(color) else Modifier.border(1.dp, color, forma)),
        contentAlignment = Alignment.Center
    ) {
        if (icono != null) {
            Icon(imageVector = icono, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        } else {
            Text(
                text = texto,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            )
        }
    }
}

/** Tarjeta de respuesta: a la izquierda la letra de la opción (o un check / X al resolver) y el texto. */
@Composable
internal fun OpcionRespuesta(
    letra: String,
    texto: String,
    estado: EstadoOpcion,
    habilitada: Boolean,
    onClick: () -> Unit
) {
    val (fondo, borde, colorTexto) = when (estado) {
        EstadoOpcion.NORMAL, EstadoOpcion.ATENUADA -> Triple(Superficie, BordeClaro, TextoSecundario)
        EstadoOpcion.CORRECTA -> Triple(VerdeClaro, Verde, Verde)
        EstadoOpcion.INCORRECTA -> Triple(RojoClaro, Rojo, Rojo)
    }

    Card(
        onClick = onClick,
        enabled = habilitada,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = fondo, disabledContainerColor = fondo),
        border = BorderStroke(1.dp, borde),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (estado == EstadoOpcion.ATENUADA) 0.5f else 1f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when (estado) {
                EstadoOpcion.CORRECTA -> Insignia(letra, Verde, icono = Icons.Default.Check, rellena = true)
                EstadoOpcion.INCORRECTA -> Insignia(letra, Rojo, icono = Icons.Default.Close, rellena = true)
                else -> Insignia(letra, TextoSecundario)
            }
            Spacer(Modifier.width(16.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 18.sp,
                    color = colorTexto,
                    fontWeight = if (estado == EstadoOpcion.CORRECTA || estado == EstadoOpcion.INCORRECTA)
                        FontWeight.Bold else FontWeight.Normal
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}
