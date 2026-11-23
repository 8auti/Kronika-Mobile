package com.example.kronika.ui.progreso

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.components.insignias.InsigniaLiga
import com.example.kronika.ui.components.insignias.InsigniaRacha
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoSecundario

/** Todas las insignias: rachas (2, 7, 15, 30, 50, 100 días) y ligas (Bronce a Rubi). */
@Composable
fun MisLogrosScreen(
    onBack: () -> Unit,
    vm: ColeccionViewModel = viewModel()
) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val logros = remember(usuario) { calcularLogros(usuario) }

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        BarraAtras(titulo = "Mis logros", onBack = onBack)

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // ----- Rachas -----
            item(key = "titulo:rachas", span = { GridItemSpan(maxLineSpan) }) {
                TituloConContador("Rachas", logros.rachasObtenidas, logros.rachas.size, Modifier.padding(top = 8.dp))
            }
            items(logros.rachas, key = { "racha:${it.dias}" }) { logro ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    InsigniaRacha(dias = logro.dias, obtenida = logro.obtenido)
                }
            }

            item(key = "espacio", span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(16.dp)) }

            // ----- Ligas -----
            item(key = "titulo:ligas", span = { GridItemSpan(maxLineSpan) }) {
                TituloConContador("Ligas", logros.ligasObtenidas, logros.ligas.size)
            }
            items(logros.ligas, key = { "liga:${it.liga.name}" }) { logro ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // La medalla no sabe de "bloqueada": se apaga desde afuera, igual que las de racha
                    InsigniaLiga(
                        liga = logro.liga,
                        ancho = 72.dp,
                        modifier = Modifier.alpha(if (logro.obtenido) 1f else 0.35f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = logro.liga.nombre,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            color = if (logro.obtenido) TextoSecundario else TextoDeshabilitado.copy(alpha = 0.6f)
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
