package com.example.kronika.ui.nodo.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.kronika.ui.nodo.CartaEquipada
import com.example.kronika.ui.nodo.MAZO_MAXIMO
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoSecundario

// ============================================================
//  Durante el duelo: una fila de "chips" con las cartas elegidas
// ============================================================

/** Las cartas del duelo. `puedeUsar` es false cuando la pregunta actual no es de opción múltiple. */
@Composable
internal fun BarraMazo(
    mazo: List<CartaEquipada>,
    puedeUsar: Boolean,
    onUsar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        mazo.forEach { carta ->
            val activa = puedeUsar && !carta.usada && !carta.efecto.pasivo
            ChipDeCarta(
                carta = carta,
                activa = activa,
                modifier = Modifier.weight(1f),
                onClick = { onUsar(carta.id) }
            )
        }
        // Si hay menos de 3, las celdas vacías evitan que los chips se estiren
        repeat(MAZO_MAXIMO - mazo.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun ChipDeCarta(
    carta: CartaEquipada,
    activa: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val forma = RoundedCornerShape(12.dp)
    // Naranja = se puede tocar ahora, o una pasiva que sigue lista
    val resaltada = !carta.usada && (activa || carta.efecto.pasivo)
    Row(
        modifier = modifier
            .alpha(if (carta.usada) 0.35f else 1f)
            .clip(forma)
            .background(Superficie)
            .border(1.5.dp, if (resaltada) Naranja else BordeClaro, forma)
            .clickable(enabled = activa, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = carta.imagenUrl,
            contentDescription = carta.nombre,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(30.dp).clip(CircleShape).background(BordeClaro)
        )
        Spacer(Modifier.width(6.dp))
        Column {
            Text(
                text = carta.efecto.titulo,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, color = TextoSecundario),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = when {
                    carta.usada -> "Usada"
                    carta.efecto.pasivo -> "Automática"
                    else -> "Tocá"
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = TextoDeshabilitado),
                maxLines = 1
            )
        }
    }
}

// ============================================================
//  Antes del duelo: elegir hasta MAZO_MAXIMO cartas
// ============================================================

@Composable
internal fun SelectorDeMazo(
    disponibles: List<CartaEquipada>,
    onConfirmar: (Set<String>) -> Unit
) {
    var elegidas by remember { mutableStateOf(emptySet<String>()) }
    var enfocada by remember { mutableStateOf<CartaEquipada?>(null) }

    Dialog(
        onDismissRequest = {},   // no se cierra tocando afuera: se sale con el botón
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(shape = RoundedCornerShape(24.dp), color = Superficie, modifier = Modifier.fillMaxWidth(0.94f)) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text(
                    text = "Elegí tus cartas",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, color = TextoSecundario)
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Hasta $MAZO_MAXIMO. Cada una se usa una sola vez en este duelo.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
                )
                Spacer(Modifier.height(14.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.heightIn(max = 340.dp)
                ) {
                    items(disponibles, key = { it.id }) { carta ->
                        val marcada = carta.id in elegidas
                        CartaParaElegir(carta, marcada) {
                            enfocada = carta
                            elegidas = when {
                                marcada -> elegidas - carta.id
                                elegidas.size < MAZO_MAXIMO -> elegidas + carta.id
                                else -> elegidas    // el mazo está lleno
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    text = enfocada?.let { "${it.efecto.titulo}: ${it.efecto.descripcion}" }
                        ?: "Tocá una carta para ver qué hace.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario),
                    modifier = Modifier.heightIn(min = 36.dp)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { onConfirmar(elegidas) },
                    colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (elegidas.isEmpty()) "Pelear sin cartas" else "¡A pelear! (${elegidas.size}/$MAZO_MAXIMO)")
                }
            }
        }
    }
}

@Composable
private fun CartaParaElegir(carta: CartaEquipada, marcada: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier.clip(forma).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(forma)
                .background(BordeClaro)
                .border(if (marcada) 3.dp else 1.dp, if (marcada) Naranja else BordeClaro, forma)
        ) {
            AsyncImage(
                model = carta.imagenUrl,
                contentDescription = carta.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(9.dp))
            )
            if (marcada) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(Naranja),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Elegida", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = carta.efecto.titulo,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, color = if (marcada) Naranja else TextoSecundario),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = carta.nombre,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, color = TextoDeshabilitado),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
