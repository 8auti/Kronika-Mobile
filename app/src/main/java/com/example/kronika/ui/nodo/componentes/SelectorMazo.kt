package com.example.kronika.ui.nodo.componentes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kronika.ui.cartas.Rareza
import com.example.kronika.ui.nodo.CartaEquipada
import com.example.kronika.ui.nodo.EfectoCarta
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import kotlinx.coroutines.launch

/** Color de cada efecto: el mismo de la rareza de la que sale. */
private fun EfectoCarta.color(): Color = when (this) {
    EfectoCarta.DESCARTE -> Rareza.COMUN.acento
    EfectoCarta.OTRA_CHANCE -> Rareza.RARA.acento
    EfectoCarta.CINCUENTA -> Rareza.EPICA.acento
    EfectoCarta.VISION -> Rareza.LEGENDARIA.acento
}

/**
 * Elegir las cartas antes del duelo, en una hoja que sube desde abajo. Se puede llevar hasta `maximo`
 * (según la cantidad de preguntas). No se cierra arrastrando ni tocando afuera: se sale con el botón.
 * Arriba hay una ranura por cada carta que se puede llevar, que se va llenando al elegir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectorDeMazo(
    disponibles: List<CartaEquipada>,
    maximo: Int,
    preguntas: Int,
    onConfirmar: (Set<String>) -> Unit
) {
    var elegidas by remember { mutableStateOf(emptyList<String>()) }   // en el orden en que se eligieron
    var enfocada by remember { mutableStateOf<CartaEquipada?>(null) }
    var permitirCierre by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val estadoHoja = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { nuevo -> nuevo != SheetValue.Hidden || permitirCierre }
    )

    ModalBottomSheet(
        onDismissRequest = {},
        sheetState = estadoHoja,
        containerColor = Superficie
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)
        ) {
            Text(
                "Elegí tus cartas",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, color = TextoOscuro)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (maximo == 1) "Podés llevar 1 carta. Se usa una sola vez en este duelo."
                else "Este duelo tiene $preguntas preguntas: podés llevar hasta $maximo cartas. Cada una se usa una sola vez.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
            )
            Spacer(Modifier.height(14.dp))

            // Ranuras del mazo
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
                repeat(maximo) { i ->
                    val carta = elegidas.getOrNull(i)?.let { id -> disponibles.firstOrNull { it.id == id } }
                    RanuraDeMazo(carta)
                }
            }
            Spacer(Modifier.height(14.dp))

            if (disponibles.isEmpty()) {
                Text(
                    "Todavía no tenés cartas. Ganalas completando nodos y volvé para usarlas en los jefes.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.heightIn(max = 300.dp)
                ) {
                    items(disponibles, key = { it.id }) { carta ->
                        val marcada = carta.id in elegidas
                        CartaElegible(carta, marcada) {
                            enfocada = carta
                            elegidas = when {
                                marcada -> elegidas - carta.id
                                maximo == 1 -> listOf(carta.id)               // un solo lugar: la nueva reemplaza a la anterior
                                elegidas.size < maximo -> elegidas + carta.id
                                else -> elegidas                              // el mazo está lleno
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = enfocada?.let { "${it.efecto.titulo}: ${it.efecto.descripcion}" }
                    ?: if (disponibles.isEmpty()) "" else "Tocá una carta para ver qué hace.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario),
                modifier = Modifier.heightIn(min = 36.dp)
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        permitirCierre = true
                        estadoHoja.hide()
                        onConfirmar(elegidas.toSet())
                    }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text(
                    if (elegidas.isEmpty()) "Pelear sin cartas" else "¡A pelear! (${elegidas.size}/$maximo)",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Un hueco del mazo: vacío con borde punteado-suave, o con la carta elegida. */
@Composable
private fun RanuraDeMazo(carta: CartaEquipada?) {
    val forma = RoundedCornerShape(12.dp)
    val escala by animateFloatAsState(
        targetValue = if (carta != null) 1f else 0.94f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "ranura"
    )
    Box(
        Modifier
            .width(64.dp)
            .aspectRatio(0.72f)
            .scale(escala)
            .clip(forma)
            .background(if (carta == null) Color.Transparent else BordeClaro)
            .border(2.dp, carta?.efecto?.color() ?: BordeClaro, forma),
        contentAlignment = Alignment.Center
    ) {
        if (carta != null) {
            AsyncImage(
                model = carta.imagenUrl,
                contentDescription = carta.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(9.dp))
            )
        }
    }
}

@Composable
private fun CartaElegible(carta: CartaEquipada, marcada: Boolean, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    val color = carta.efecto.color()
    val escala by animateFloatAsState(
        targetValue = if (marcada) 1.04f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "elegida"
    )
    Column(
        modifier = Modifier.scale(escala).clip(forma).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(forma)
                .background(BordeClaro)
                .border(if (marcada) 3.dp else 1.dp, if (marcada) color else BordeClaro, forma)
        ) {
            AsyncImage(
                model = carta.imagenUrl,
                contentDescription = carta.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(9.dp))
            )
            if (marcada) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp).clip(CircleShape).background(color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Check, contentDescription = "Elegida", tint = Color.White, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = carta.efecto.titulo,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, color = if (marcada) color else TextoSecundario),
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