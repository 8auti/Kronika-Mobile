package com.example.kronika.ui.progreso

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kronika.ui.theme.elegirModo
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoSecundario

/** Título de sección de las pantallas "Mis cartas" / "Mis logros": nombre, contador (2/4) y línea punteada. */
@Composable
internal fun TituloConContador(titulo: String, obtenidos: Int, total: Int, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, color = TextoSecundario),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$obtenidos/$total",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = Naranja)
            )
        }
        Spacer(Modifier.height(4.dp))
        LineaPunteada()
    }
}

@Composable
private fun LineaPunteada() {
    Canvas(Modifier.fillMaxWidth().height(2.dp)) {
        drawLine(
            color = BordeClaro,
            start = androidx.compose.ui.geometry.Offset(0f, size.height / 2),
            end = androidx.compose.ui.geometry.Offset(size.width, size.height / 2),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))
        )
    }
}

/** Barra superior de las pantallas internas: flecha y título alineado a la izquierda. */
@Composable
internal fun BarraAtras(titulo: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(start = 4.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = TextoSecundario)
        }
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, color = TextoSecundario),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------- Carta ----------

private val MarcoCarta: Color get() = elegirModo(Color(0xFFE3E6EA), Color(0xFF373D43))
private const val ALFA_CARTA_BLOQUEADA = 0.3f

/**
 * Carta con su marco gris (más grueso abajo, como en el diseño) y el nombre debajo.
 * Si todavía no se consiguió se ve apagada y con el nombre en gris claro.
 */
@Composable
internal fun CartaMiniatura(item: ItemColeccion, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .alpha(if (item.obtenida) 1f else ALFA_CARTA_BLOQUEADA)
                .clip(RoundedCornerShape(14.dp))
                .background(MarcoCarta)
        ) {
            AsyncImage(
                model = item.carta.imagenUrl,
                contentDescription = item.carta.nombreVisible,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 3.dp, top = 3.dp, end = 3.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = item.carta.nombreVisible,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.sp,
                color = if (item.obtenida) TextoSecundario else TextoDeshabilitado.copy(alpha = 0.6f)
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
