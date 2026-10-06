package com.example.kronika.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kronika.app.data.model.Curso
import com.kronika.app.ui.home.HomeUiState
import com.kronika.app.ui.home.HomeViewModel

private val VerdeProgreso = Color(0xFF4F8A5B)
private val GrisPista = Color(0xFFE0E0E0)
private val TextoOscuro = Color(0xFF2B1D14)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCursoClick: (Curso) -> Unit,
    vm: HomeViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val esPremium by vm.esPremium.collectAsStateWithLifecycle()
    val progresos by vm.progresos.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("Kronika") }) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = estado) {
                HomeUiState.Cargando ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                is HomeUiState.Error ->
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.mensaje)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = vm::cargarCursos) { Text("Reintentar") }
                    }

                is HomeUiState.Exito ->
                    if (s.cursos.isEmpty()) {
                        Text("Todavía no hay cursos", Modifier.align(Alignment.Center))
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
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
}

@Composable
private fun CursoCard(
    curso: Curso,
    progreso: Float,
    bloqueado: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, GrisPista),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth().aspectRatio(1f) // cuadrada
    ) {
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .alpha(if (bloqueado) 0.45f else 1f)
            ) {
                // 1) Imagen
                AsyncImage(
                    model = curso.imagenUrl,
                    contentDescription = curso.nombre,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )

                Spacer(Modifier.height(8.dp))

                // 2) Título
                Text(
                    text = curso.nombre,
                    color = TextoOscuro,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(Modifier.height(10.dp))

                // 3) Barra de progreso
                BarraProgreso(
                    progreso = progreso,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            if (bloqueado) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = "Solo premium",
                    tint = TextoOscuro,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun BarraProgreso(progreso: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(RoundedCornerShape(50))
            .background(GrisPista)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progreso.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(VerdeProgreso)
        )
    }
}