package com.example.kronika.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.core.notifications.RecordatorioRacha
import com.example.kronika.ui.components.EncabezadoPrincipal
import com.example.kronika.ui.components.rememberControlRecordatorio
import com.example.kronika.ui.components.EncabezadoSeccion
import com.example.kronika.ui.home.componentes.CursoCard
import com.example.kronika.ui.home.componentes.TarjetaContinuar
import com.example.kronika.ui.home.componentes.TarjetaRacha
import com.example.kronika.ui.premium.TarjetaPremium
import com.example.kronika.ui.theme.FondoApp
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
    @Suppress("UNUSED_PARAMETER")
    onNotificacionesClick: () -> Unit = {},   // ya no se usa: la campanita prende/apaga el recordatorio
    onAjustesClick: () -> Unit = {},
    onVerTodosClick: () -> Unit = {},
    onVerRachaClick: () -> Unit = {}          // TODO: todavía no hay pantalla de racha
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val esPremium by vm.esPremium.collectAsStateWithLifecycle()
    val progresos by vm.progresos.collectAsStateWithLifecycle()
    val perfil by vm.perfil.collectAsStateWithLifecycle()
    val ultimaLeccion by vm.ultimaLeccion.collectAsStateWithLifecycle()

    // El recordatorio diario necesita saber cuántos días de racha lleva para ponerlos en el aviso
    val contexto = LocalContext.current
    LaunchedEffect(perfil?.racha) {
        perfil?.racha?.let { RecordatorioRacha.guardarRacha(contexto, it) }
    }
    // La campanita de la cabecera prende y apaga el recordatorio diario
    val recordatorio = rememberControlRecordatorio()
    // Para marcar el día de hoy en la tarjeta de racha; se vuelve a leer cuando cambia la racha
    val practicoHoy = remember(perfil?.racha) { RecordatorioRacha.yaPracticoHoy(contexto) }

    val s = estado
    val cursoParaContinuar =
        if (s is HomeUiState.Exito) elegirCursoParaContinuar(s.cursos, progresos, esPremium) else null
    val primerNombre = perfil?.nombre.orEmpty().trim().substringBefore(' ')

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        // La cabecera va fuera de la grilla: ocupa todo el ancho, con fondo blanco y línea inferior
        EncabezadoPrincipal(
            titulo = if (primerNombre.isBlank()) "¡Hola!" else "¡Hola, $primerNombre!",
            subtitulo = "Hoy es un gran día para aprender",
            notificacionesActivas = recordatorio.activo,
            onNotificacionesClick = recordatorio.alternar,
            onAjustesClick = onAjustesClick
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(span = AnchoCompleto) {
                TarjetaRacha(
                    dias = perfil?.racha ?: 0,
                    nombre = primerNombre,
                    practicoHoy = practicoHoy,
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

            // Invitación a Premium + título de la sección. La tarjeta se oculta sola si ya es Premium, si su aula
            // lo incluye o si la cerró hace poco; al estar en la misma columna, oculta no deja un hueco de más.
            item(span = AnchoCompleto) {
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    TarjetaPremium()
                    EncabezadoSeccion("Tus cursos", Modifier, onVerTodosClick)
                }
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