package com.example.kronika.ui.aulas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.model.Mensaje
import com.example.kronika.ui.components.BarraSuperior
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

/** Los mensajes que el profesor dejó en el aula. Solo lectura: el alumno no puede escribir acá. */
@Composable
fun MensajesScreen(
    onBack: () -> Unit,
    vm: MensajesViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(FondoApp).statusBarsPadding()) {
        BarraSuperior(titulo = "Mensajes", onBack = onBack)

        Box(Modifier.fillMaxSize()) {
            when (val e = estado) {
                MensajesUiState.Cargando -> CircularProgressIndicator(
                    color = Naranja,
                    modifier = Modifier.align(Alignment.Center)
                )

                is MensajesUiState.Error -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = e.mensaje,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = vm::cargar,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White)
                    ) { Text("Reintentar") }
                }

                is MensajesUiState.Exito ->
                    if (e.mensajes.isEmpty()) {
                        Text(
                            text = "Tu profesor todavía no dejó mensajes en ${vm.aulaNombre.ifBlank { "esta aula" }}.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center).padding(32.dp)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(e.mensajes, key = { it.id }) { TarjetaMensaje(it) }
                        }
                    }
            }
        }
    }
}

@Composable
private fun TarjetaMensaje(mensaje: Mensaje) {
    val nombre = mensaje.autorNombre.ifBlank { "Profesor" }
    val fecha = formatearFecha(mensaje.fecha)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(AzulClaro),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = nombre.first().uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = Azul)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = nombre,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = TextoOscuro)
                    )
                    Text(
                        text = if (fecha.isEmpty()) "Profesor" else "Profesor · $fecha",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoSecundario)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = mensaje.texto,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = TextoOscuro)
            )
        }
    }
}

/** "28 oct 2026, 16:43" en la hora del teléfono; vacío si el mensaje no trae fecha. */
private fun formatearFecha(fecha: Timestamp?): String =
    fecha?.let {
        SimpleDateFormat("d MMM yyyy, HH:mm", Locale("es", "AR")).format(it.toDate())
    }.orEmpty()