package com.example.kronika.ui.coleccion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kronika.ui.components.BarraSuperior
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** El catálogo completo de cartas: las que el usuario tiene a color y las que le faltan bloqueadas. */
@Composable
fun TodosLosColeccionablesScreen(
    onBack: () -> Unit,
    vm: ColeccionViewModel = viewModel()
) {
    val coleccion by vm.coleccion.collectAsStateWithLifecycle()
    var seleccionadaId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(FondoApp).statusBarsPadding()) {
        BarraSuperior(titulo = "Mi Colección", onBack = onBack)

        val datos = coleccion
        Box(Modifier.fillMaxSize()) {
            when {
                datos == null -> CircularProgressIndicator(color = Naranja, modifier = Modifier.align(Alignment.Center))

                datos.items.isEmpty() -> Text(
                    text = "Todavía no hay cartas para coleccionar.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(32.dp)
                )

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = "${datos.obtenidas.size} de ${datos.total} obtenidos",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(datos.items, key = { it.carta.id }) { item ->
                        TarjetaCarta(item = item, onClick = { seleccionadaId = item.carta.id })
                    }
                }
            }
        }

        // Detalle de la carta tocada
        val seleccionada = datos?.items?.firstOrNull { it.carta.id == seleccionadaId }
        if (seleccionada != null) {
            DetalleDeCarta(item = seleccionada, onCerrar = { seleccionadaId = null })
        }
    }
}

@Composable
private fun TarjetaCarta(item: ItemColeccion, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ImagenDeCarta(item = item, tamanio = 64)
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.carta.nombreVisible,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    color = if (item.obtenida) TextoOscuro else TextoDeshabilitado
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** La imagen de la carta; si todavía no se consiguió se ve apagada y con un candado. */
@Composable
private fun ImagenDeCarta(item: ItemColeccion, tamanio: Int) {
    Box(contentAlignment = Alignment.Center) {
        AsyncImage(
            model = item.carta.imagenUrl,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(tamanio.dp).alpha(if (item.obtenida) 1f else 0.2f)
        )
        if (!item.obtenida) {
            Icon(
                Icons.Default.Lock,
                contentDescription = "Bloqueada",
                tint = TextoSecundario,
                modifier = Modifier.size((tamanio / 2).dp)
            )
        }
    }
}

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