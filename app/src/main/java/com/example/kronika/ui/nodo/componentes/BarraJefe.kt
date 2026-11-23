package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kronika.ui.nodo.JefeState
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.TextoOscuro

/** Arriba de cada reto del duelo: imagen y nombre del jefe, con su barra de vida que se vacía al acertar. */
@Composable
internal fun BarraJefe(jefe: JefeState) {
    val fraccion by animateFloatAsState(
        targetValue = if (jefe.vidaTotal > 0) jefe.vidaActual / jefe.vidaTotal.toFloat() else 0f,
        label = "vidaJefe"
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(
            model = jefe.imagen,
            contentDescription = jefe.nombre,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(RojoClaro)
        )

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = jefe.nombre,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = TextoOscuro),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${jefe.vidaActual}/${jefe.vidaTotal}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = Rojo)
                )
            }

            Spacer(Modifier.height(6.dp))

            // Barra roja que se vacía de derecha a izquierda
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(RojoClaro)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraccion.coerceIn(0f, 1f))
                        .clip(CircleShape)
                        .background(Rojo)
                )
            }
        }
    }
}
