package com.example.kronika.ui.progreso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.cartas.DetalleDeCarta
import com.example.kronika.ui.components.MensajeVacio
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja

private const val GRUPO_SIN_NOMBRE = "Otras cartas"

/** Todas las cartas, agrupadas por colección ("Mitología Griega  2/4"). Las que faltan se ven apagadas. */
@Composable
fun MisCartasScreen(
    onBack: () -> Unit,
    vm: ColeccionViewModel = viewModel()
) {
    val coleccion by vm.coleccion.collectAsStateWithLifecycle()
    var seleccionadaId by rememberSaveable { mutableStateOf<String?>(null) }

    val datos = coleccion
    // Orden alfabético; las cartas sin colección van al final
    val grupos = remember(datos) {
        datos?.items.orEmpty()
            .groupBy { it.carta.coleccion.trim().ifBlank { GRUPO_SIN_NOMBRE } }
            .toList()
            .sortedWith(compareBy({ it.first == GRUPO_SIN_NOMBRE }, { it.first.lowercase() }))
    }

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        BarraAtras(titulo = "Mis cartas", onBack = onBack)

        Box(Modifier.fillMaxSize()) {
            when {
                datos == null -> CircularProgressIndicator(color = Naranja, modifier = Modifier.align(Alignment.Center))

                datos.items.isEmpty() -> MensajeVacio("Todavía no hay cartas para coleccionar.")

                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    grupos.forEach { (nombre, cartas) ->
                        item(key = "grupo:$nombre", span = { GridItemSpan(maxLineSpan) }) {
                            TituloConContador(
                                titulo = nombre,
                                obtenidos = cartas.count(ItemColeccion::obtenida),
                                total = cartas.size,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(cartas, key = { it.carta.id }) { item ->
                            CartaMiniatura(item, onClick = { seleccionadaId = item.carta.id })
                        }
                    }
                }
            }
        }
    }

    // Detalle de la carta tocada (el mismo que ya usaba "Mi Colección")
    datos?.items?.firstOrNull { it.carta.id == seleccionadaId }?.let { seleccionada ->
        DetalleDeCarta(item = seleccionada, onCerrar = { seleccionadaId = null })
    }
}
