package com.example.kronika.ui.ranking.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.TextoOscuro

/** Lo que se le dice al usuario sobre su puesto: cuánto le falta para subir, o una felicitación. */
internal class AvisoProgreso(val texto: String, val esPrimero: Boolean)

internal fun avisoProgreso(filas: List<FilaRanking>): AvisoProgreso? {
    val yo = filas.firstOrNull { it.esYo } ?: return null
    if (yo.posicion == 1) return AvisoProgreso("¡Felicidades, vas en primer lugar!", esPrimero = true)

    // Si la fila de arriba no viene en la lista visible, no se puede calcular.
    // Con empates los puestos se saltean (1, 2, 3, 4, 4, 6): se toma el puesto más cercano que tenga por encima
    val siguiente = filas.filter { it.posicion < yo.posicion }.maxByOrNull { it.posicion } ?: return null
    val faltan = siguiente.puntos - yo.puntos
    val texto = when {
        faltan <= 0 -> "Un punto más y alcanzas el puesto ${siguiente.posicion}"
        faltan == 1 -> "Te falta 1 punto para alcanzar el puesto ${siguiente.posicion}"
        else -> "Te faltan $faltan puntos para alcanzar el puesto ${siguiente.posicion}"
    }
    return AvisoProgreso(texto, esPrimero = false)
}

@Composable
internal fun AvisoProgresoPill(aviso: AvisoProgreso) {
    Text(
        text = aviso.texto,
        style = MaterialTheme.typography.bodyLarge.copy(
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (aviso.esPrimero) TextoOscuro else Azul
        ),
        textAlign = TextAlign.Center,
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (aviso.esPrimero) NaranjaClaro else FondoFilaYo)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    )
}