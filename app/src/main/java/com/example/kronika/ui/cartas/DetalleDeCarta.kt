package com.example.kronika.ui.cartas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.kronika.ui.progreso.ItemColeccion
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoSecundario
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ventana con la carta grande e inspeccionable, su descripción (o la pista si todavía no se consiguió) y la fecha. */
@Composable
internal fun DetalleDeCarta(item: ItemColeccion, onCerrar: () -> Unit) {
    val carta = item.carta
    val nombre = carta.nombreVisible

    // Ventana propia (sin el ancho fijo de AlertDialog) para que la carta se vea grande
    Dialog(
        onDismissRequest = onCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Superficie,
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CartaInspeccionable(
                    nombre = nombre,
                    imagenUrl = carta.imagenUrl,
                    rareza = Rareza.desde(carta.rareza),
                    subtitulo = carta.titulo.takeIf { it != nombre }.orEmpty(),
                    bloqueada = !item.obtenida,
                    modifier = Modifier.fillMaxWidth(0.72f).widthIn(max = 280.dp)
                )

                Spacer(Modifier.height(16.dp))
                val explicacion = when {
                    item.obtenida -> carta.descripcion
                    carta.pista.isNotBlank() -> carta.pista
                    else -> "Todavía no la conseguiste."
                }
                if (explicacion.isNotBlank()) {
                    Text(
                        text = explicacion,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario),
                        textAlign = TextAlign.Center
                    )
                }
                if (item.obtenida) {
                    Spacer(Modifier.height(8.dp))
                    if (item.fecha > 0L) {
                        Text(
                            text = "Obtenida el " +
                                    SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "AR")).format(Date(item.fecha)),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoDeshabilitado)
                        )
                    }
                    Text(
                        text = "Deslizá sobre la carta para inspeccionarla",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoDeshabilitado)
                    )
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onCerrar) { Text("Cerrar", color = Naranja) }
            }
        }
    }
}