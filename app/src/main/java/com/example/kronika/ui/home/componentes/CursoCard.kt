package com.example.kronika.ui.home.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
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
import kotlin.math.roundToInt

/** Tarjeta de curso: imagen a todo el ancho arriba; debajo, título, barra de avance y "N/M lecciones". */
@Composable
internal fun CursoCard(
    curso: Curso,
    progreso: Float,
    bloqueado: Boolean,
    onClick: () -> Unit
) {
    val porcentaje = (progreso.coerceIn(0f, 1f) * 100).toInt()
    // "6/12 lecciones" si se conoce el total; si todavía no (nodos_total vacío), cae al porcentaje
    val textoAvance = if (curso.nodosTotal > 0) {
        val hechas = (progreso.coerceIn(0f, 1f) * curso.nodosTotal).roundToInt()
        "$hechas/${curso.nodosTotal} lecciones"
    } else {
        "$porcentaje% completado"
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Column(Modifier.alpha(if (bloqueado) 0.45f else 1f)) {
                // La Card recorta el contenido, así que la imagen toma las esquinas superiores redondeadas
                AsyncImage(
                    model = curso.imagenUrl,
                    contentDescription = curso.titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(2.1f)
                        .background(AzulClaro)
                )

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = curso.titulo,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoOscuro),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                    BarraProgreso(
                        progreso = progreso,
                        colorRelleno = Azul,
                        colorPista = GrisClaro,
                        alto = 8.dp
                    )

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = textoAvance,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoSecundario),
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (bloqueado) {
                // Sobre la imagen, en una chapita blanca para que se vea sobre cualquier fondo
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Superficie),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Solo premium",
                        tint = TextoOscuro,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}