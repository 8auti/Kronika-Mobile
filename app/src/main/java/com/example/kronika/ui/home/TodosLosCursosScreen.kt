package com.example.kronika.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.ui.home.componentes.CursoCard
import com.example.kronika.ui.progreso.BarraAtras
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario
import com.kronika.app.data.model.Curso
import com.kronika.app.ui.home.HomeUiState
import com.kronika.app.ui.home.HomeViewModel
import java.text.Normalizer

private enum class FiltroCursos(val etiqueta: String) {
    TODOS("Todos"),
    EN_CURSO("En curso"),
    COMPLETADOS("Completados"),
    SIN_EMPEZAR("Sin empezar")
}

// Mismos límites que usa Inicio para decidir "ya empezado"
private fun FiltroCursos.acepta(progreso: Float): Boolean = when (this) {
    FiltroCursos.TODOS -> true
    FiltroCursos.EN_CURSO -> progreso in 0.0001f..0.9999f
    FiltroCursos.COMPLETADOS -> progreso > 0.9999f
    FiltroCursos.SIN_EMPEZAR -> progreso < 0.0001f
}

/** "Ver Todos" de los cursos: el catálogo completo, con buscador y filtros por avance. */
@Composable
fun TodosLosCursosScreen(
    onBack: () -> Unit,
    onCursoClick: (Curso) -> Unit,
    vm: HomeViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val progresos by vm.progresos.collectAsStateWithLifecycle()
    val esPremium by vm.esPremium.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        BarraAtras(titulo = "Todos los cursos", onBack = onBack)

        when (val s = estado) {
            HomeUiState.Cargando ->
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

            is HomeUiState.Error ->
                Column(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(s.mensaje, color = TextoSecundario, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = vm::cargarCursos) { Text("Reintentar") }
                }

            is HomeUiState.Exito ->
                ListaDeCursos(
                    cursos = s.cursos,
                    progresos = progresos,
                    esPremium = esPremium,
                    onCursoClick = onCursoClick,
                    modifier = Modifier.weight(1f)
                )
        }
    }
}

@Composable
private fun ListaDeCursos(
    cursos: List<Curso>,
    progresos: Map<String, Float>,
    esPremium: Boolean,
    onCursoClick: (Curso) -> Unit,
    modifier: Modifier = Modifier
) {
    var busqueda by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf(FiltroCursos.TODOS) }
    val foco = LocalFocusManager.current

    // Los números de cada chip se calculan sobre todos los cursos (la búsqueda no los cambia)
    val cantidades = remember(cursos, progresos) {
        FiltroCursos.values().associateWith { f -> cursos.count { f.acepta(progresos[it.id] ?: 0f) } }
    }
    val buscado = remember(busqueda) { normalizar(busqueda.trim()) }
    val visibles = remember(cursos, progresos, buscado, filtro) {
        cursos.filter { curso ->
            filtro.acepta(progresos[curso.id] ?: 0f) &&
                    (buscado.isEmpty() || normalizar(curso.titulo).contains(buscado))
        }
    }

    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = busqueda,
            onValueChange = { busqueda = it.replace("\n", "") },
            placeholder = { Text("Buscar curso") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextoSecundario) },
            trailingIcon = {
                if (busqueda.isNotEmpty()) {
                    IconButton(onClick = { busqueda = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Borrar búsqueda", tint = TextoSecundario)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { foco.clearFocus() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FiltroCursos.values().forEach { f ->
                ChipFiltro(
                    texto = "${f.etiqueta} (${cantidades[f] ?: 0})",
                    activo = f == filtro,
                    onClick = { filtro = f }
                )
            }
        }

        when {
            cursos.isEmpty() ->
                Mensaje("Todavía no hay cursos")

            visibles.isEmpty() ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "No encontramos cursos con esa búsqueda o filtro",
                        color = TextoSecundario,
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = { busqueda = ""; filtro = FiltroCursos.TODOS }) {
                        Text("Limpiar filtros")
                    }
                }

            else ->
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = if (visibles.size == 1) "1 curso" else "${visibles.size} cursos",
                            color = TextoSecundario,
                            fontSize = 13.sp
                        )
                    }
                    items(visibles, key = { it.id }) { curso ->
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

@Composable
private fun ChipFiltro(texto: String, activo: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (activo) Azul else Superficie,
        border = BorderStroke(1.dp, if (activo) Azul else BordeClaro),
        modifier = Modifier.semantics { selected = activo }
    ) {
        Text(
            text = texto,
            color = if (activo) Color.White else TextoSecundario,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun Mensaje(texto: String) {
    Text(
        text = texto,
        color = TextoSecundario,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp)
    )
}

/** Minúsculas y sin tildes, para que "historia" encuentre "Historía" y "ñ" no estorbe al escribir rápido. */
private fun normalizar(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase()