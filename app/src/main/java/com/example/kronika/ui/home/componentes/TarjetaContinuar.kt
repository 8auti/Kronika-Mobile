package com.example.kronika.ui.home.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kronika.ui.components.BarraProgreso
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.kronika.app.data.model.Curso

/**
 * Tarjeta para seguir donde quedó: imagen del curso arriba; debajo, nombre, última lección,
 * barra de avance con el porcentaje y el botón "Continuar curso". Toda la tarjeta es tocable.
 */
@Composable
internal fun TarjetaContinuar(
    curso: Curso,
    progreso: Float,
    ultimaLeccion: String?,
    onClick: () -> Unit
) {
    val porcentaje = (progreso.coerceIn(0f, 1f) * 100).toInt()

    // Última lección completada; si todavía no empezó, una invitación; si no se pudo leer, la descripción
    val detalle = when {
        ultimaLeccion != null -> ultimaLeccion
        progreso <= 0f -> "¡Empezá tu primera lección!"
        else -> curso.descripcion
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth()) {
            // La Card recorta el contenido, así que la imagen toma las esquinas superiores redondeadas
            AsyncImage(
                model = curso.imagenUrl,
                contentDescription = curso.titulo,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(AzulClaro)
            )

            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(
                    text = curso.titulo,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoOscuro),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (detalle.isNotBlank()) {
                    Text(
                        text = detalle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoSecundario),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        BarraProgreso(
                            progreso = progreso,
                            colorRelleno = Azul,
                            colorPista = GrisClaro,
                            alto = 8.dp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "$porcentaje%",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoSecundario)
                    )
                }

                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Azul, contentColor = Color.White),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                ) {
                    Text(
                        text = "Continuar curso",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp)
                    )
                }
            }
        }
    }
}