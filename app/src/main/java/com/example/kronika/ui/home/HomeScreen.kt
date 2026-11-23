package com.example.kronika.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.components.EncabezadoSeccion
import com.example.kronika.ui.home.componentes.CursoCard
import com.example.kronika.ui.home.componentes.TarjetaContinuar
import com.example.kronika.ui.home.componentes.TarjetaRacha
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.kronika.app.data.model.Curso
import com.kronika.app.ui.home.HomeUiState
import com.kronika.app.ui.home.HomeViewModel

/** Los ítems de la grilla que ocupan todo el ancho (todo lo que no es una tarjeta de curso). */
private val AnchoCompleto: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@Composable
fun HomeScreen(
    onCursoClick: (Curso) -> Unit,
    vm: HomeViewModel = viewModel(),
    onNotificacionesClick: () -> Unit = {},   // TODO: todavía no hay pantalla de notificaciones
    onAjustesClick: () -> Unit = {},          // TODO: todavía no hay pantalla de ajustes
    onVerTodosClick: () -> Unit = {},         // TODO: todavía no hay lista completa de cursos
    onVerRachaClick: () -> Unit = {}          // TODO: todavía no hay pantalla de racha
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val esPremium by vm.esPremium.collectAsStateWithLifecycle()
    val progresos by vm.progresos.collectAsStateWithLifecycle()
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val ultimaLeccion by vm.ultimaLeccion.collectAsStateWithLifecycle()

    val s = estado
    val cursoParaContinuar =
        if (s is HomeUiState.Exito) elegirCursoParaContinuar(s.cursos, progresos, esPremium) else null
    val primerNombre = perfil?.nombre.orEmpty().trim().substringBefore(' ')

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        // La cabecera va fuera de la grilla: ocupa todo el ancho, con fondo blanco y línea inferior
        Encabezado(
            primerNombre = primerNombre,
            onNotificacionesClick = onNotificacionesClick,
            onAjustesClick = onAjustesClick
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(span = AnchoCompleto) {
                TarjetaRacha(
                    dias = perfil?.racha ?: 0,
                    nombre = primerNombre,
                    onVerRachaClick = onVerRachaClick
                )
            }

            // La tarjeta "Lecciones de hoy" (TarjetaLeccionesDeHoy) está oculta hasta que haya un dato
            // real de lecciones hechas hoy (por ejemplo un campo lecciones_hoy escrito por la function).

            // "Continuar Aprendiendo": va arriba, justo después de la racha
            if (cursoParaContinuar != null) {
                item(span = AnchoCompleto) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        EncabezadoSeccion("Continuar Aprendiendo")
                        TarjetaContinuar(
                            curso = cursoParaContinuar,
                            progreso = progresos[cursoParaContinuar.id] ?: 0f,
                            ultimaLeccion = ultimaLeccion[cursoParaContinuar.id],
                            onClick = { onCursoClick(cursoParaContinuar) }
                        )
                    }
                }
            }

            item(span = AnchoCompleto) { EncabezadoSeccion("Tus cursos", Modifier, onVerTodosClick)
            }

            when (s) {
                HomeUiState.Cargando -> item(span = AnchoCompleto) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                is HomeUiState.Error -> item(span = AnchoCompleto) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.mensaje, color = TextoSecundario)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = vm::cargarCursos) { Text("Reintentar") }
                    }
                }

                is HomeUiState.Exito ->
                    if (s.cursos.isEmpty()) {
                        item(span = AnchoCompleto) {
                            Text(
                                text = "Todavía no hay cursos",
                                color = TextoSecundario,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(s.cursos, key = { it.id }) { curso ->
                            val bloqueado = curso.accesoAnticipado && !esPremium
                            CursoCard(
                                curso = curso,
                                progreso = progresos[curso.id] ?: 0f,
                                bloqueado = bloqueado
                            ) {
                                if (!bloqueado) onCursoClick(curso)
                            }
                        }
                    }
            }

        }
    }
}

/** El curso de la tarjeta "Continuar": uno ya empezado y desbloqueado, o si no el primero disponible. */
private fun elegirCursoParaContinuar(
    cursos: List<Curso>,
    progresos: Map<String, Float>,
    esPremium: Boolean
): Curso? {
    val disponibles = cursos.filter { !(it.accesoAnticipado && !esPremium) }
    return disponibles.firstOrNull { (progresos[it.id] ?: 0f) in 0.0001f..0.9999f }
        ?: disponibles.firstOrNull()
}

// ---------- Secciones ----------

/**
 * Cabecera blanca a todo el ancho (incluida la zona de la barra de estado), con una línea abajo:
 * saludo a la izquierda y los botones de notificaciones y ajustes a la derecha.
 */
@Composable
private fun Encabezado(
    primerNombre: String,
    onNotificacionesClick: () -> Unit,
    onAjustesClick: () -> Unit
) {
    val saludo = if (primerNombre.isBlank()) "¡Hola!" else "¡Hola, $primerNombre!"

    Column(Modifier.fillMaxWidth().background(Superficie).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = saludo,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp, color = TextoOscuro),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Hoy es un gran día para aprender",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
                )
            }
            Spacer(Modifier.width(12.dp))
            BotonCircular(Icons.Default.Notifications, "Notificaciones", onNotificacionesClick)
            Spacer(Modifier.width(8.dp))
            BotonCircular(Icons.Default.Settings, "Ajustes", onAjustesClick)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}

@Composable
internal fun BotonCircular(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(GrisClaro)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = descripcion, tint = TextoSecundario, modifier = Modifier.size(22.dp))
    }
}