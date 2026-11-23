package com.example.kronika.ui.progreso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.components.EncabezadoSeccion
import com.example.kronika.ui.components.MensajeVacio
import com.example.kronika.ui.components.insignias.InsigniaRacha
import com.example.kronika.ui.home.BotonCircular
import com.example.kronika.ui.home.componentes.CursoCard
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.kronika.app.data.model.Curso

private const val CARTAS_EN_VISTA_PREVIA = 3
private const val LOGROS_EN_VISTA_PREVIA = 3

/**
 * "Mi progreso": resumen de cursos en marcha, últimas cartas y últimos logros.
 * Cada sección tiene su "Ver Todos". Usa el mismo ViewModel que ya calcula el avance de cursos y la
 * colección (ColeccionViewModel), así no se repite esa lógica.
 */
@Composable
fun ProgresoScreen(
    onCursoClick: (Curso) -> Unit,
    onVerCursos: () -> Unit,
    onVerCartas: () -> Unit,
    onVerLogros: () -> Unit,
    onNotificacionesClick: () -> Unit = {},   // TODO: todavía no hay pantalla de notificaciones
    onAjustesClick: () -> Unit = {},          // TODO: todavía no hay pantalla de ajustes
    vm: ColeccionViewModel = viewModel()
) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val avance by vm.avance.collectAsStateWithLifecycle()
    val coleccion by vm.coleccion.collectAsStateWithLifecycle()

    val logros = remember(usuario) { calcularLogros(usuario) }
    val cartas = coleccion?.obtenidas.orEmpty().take(CARTAS_EN_VISTA_PREVIA)
    val rachasRecientes = logros.rachas.filter { it.obtenido }.takeLast(LOGROS_EN_VISTA_PREVIA)

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        Encabezado(onNotificacionesClick, onAjustesClick)

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ----- Cursos -----
            item { EncabezadoSeccion("Cursos", Modifier.padding(horizontal = 20.dp), onVerCursos) }
            item {
                if (avance.enCurso.isEmpty()) {
                    MensajeVacio("Todavía no empezaste ningún curso. Elegí uno desde Inicio.")
                } else {
                    // Sin padding horizontal en la lista: la última tarjeta asoma por el borde, como en el diseño
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(avance.enCurso, key = { it.curso.id }) { item ->
                            Box(Modifier.width(190.dp)) {
                                CursoCard(
                                    curso = item.curso,
                                    progreso = item.progreso,
                                    bloqueado = false,
                                    onClick = { onCursoClick(item.curso) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }

            // ----- Coleccionables -----
            item { EncabezadoSeccion("Coleccionables", Modifier.padding(horizontal = 20.dp), onVerCartas) }
            item {
                when {
                    coleccion == null -> Unit
                    cartas.isEmpty() ->
                        MensajeVacio("Todavía no conseguiste ninguna carta. Vencé a un jefe para ganar la primera.")
                    else -> Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        cartas.forEach { item ->
                            CartaMiniatura(item, onClick = onVerCartas, modifier = Modifier.weight(1f))
                        }
                        // Si hay menos de 3, las celdas vacías evitan que las cartas se estiren
                        repeat(CARTAS_EN_VISTA_PREVIA - cartas.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }

            // ----- Logros -----
            item { EncabezadoSeccion("Logros", Modifier.padding(horizontal = 20.dp), onVerLogros) }
            item {
                if (rachasRecientes.isEmpty()) {
                    MensajeVacio("Completá un nodo cada día para conseguir tu primera insignia de racha.")
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rachasRecientes.forEach { logro ->
                            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                InsigniaRacha(dias = logro.dias, obtenida = true)
                            }
                        }
                        repeat(LOGROS_EN_VISTA_PREVIA - rachasRecientes.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Cabecera blanca a todo el ancho con el título a la izquierda y los botones de notificaciones y ajustes. */
@Composable
private fun Encabezado(onNotificacionesClick: () -> Unit, onAjustesClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Superficie).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mi progreso",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 22.sp, color = TextoOscuro),
                modifier = Modifier.weight(1f)
            )
            BotonCircular(Icons.Default.Notifications, "Notificaciones", onNotificacionesClick)
            Spacer(Modifier.width(8.dp))
            BotonCircular(Icons.Default.Settings, "Ajustes", onAjustesClick)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}
