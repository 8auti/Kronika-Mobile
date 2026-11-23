package com.example.kronika.ui.aulas

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kronika.ui.components.BarraProgreso
import com.example.kronika.ui.components.BarraSuperior
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.kronika.app.data.model.Curso

@Composable
fun AulaScreen(
    onBack: () -> Unit,
    onCursoClick: (Curso) -> Unit,
    onMensajesClick: () -> Unit,
    vm: AulaViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val progresos by vm.progresos.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize().background(FondoApp).statusBarsPadding()) {
        BarraSuperior(titulo = vm.aulaNombre, onBack = onBack)

        Box(Modifier.fillMaxSize()) {
            when (val e = estado) {
                AulaUiState.Cargando -> CircularProgressIndicator(
                    color = Naranja,
                    modifier = Modifier.align(Alignment.Center)
                )

                is AulaUiState.Error -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = e.mensaje,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = vm::cargar,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White)
                    ) { Text("Reintentar") }
                }

                is AulaUiState.Exito -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item { TarjetaMensajes(onClick = onMensajesClick) }

                    if (e.cursos.isEmpty()) {
                        item {
                            Text(
                                text = "Tu profesor todavía no publicó cursos en esta aula.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 24.dp)
                            )
                        }
                    } else {
                        items(e.cursos, key = { it.id }) { curso ->
                            TarjetaCursoDeAula(
                                curso = curso,
                                progreso = progresos[curso.id] ?: 0f,
                                onClick = { onCursoClick(curso) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Acceso a los mensajes que el profesor dejó en el aula. */
@Composable
private fun TarjetaMensajes(onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(AzulClaro),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, tint = Azul)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Mensajes del profesor",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoOscuro)
                )
                Text(
                    text = "Avisos y novedades de tu aula",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario)
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextoSecundario)
        }
    }
}

@Composable
private fun TarjetaCursoDeAula(curso: Curso, progreso: Float, onClick: () -> Unit) {
    val porcentaje = (progreso * 100).toInt()

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).background(AzulClaro)
            ) {
                AsyncImage(
                    model = curso.imagenUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = curso.titulo,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoOscuro),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (curso.descripcion.isNotBlank()) {
                    Text(
                        text = curso.descripcion,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BarraProgreso(
                        progreso = progreso,
                        colorRelleno = Verde,
                        colorPista = GrisClaro,
                        alto = 10.dp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "$porcentaje%",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, color = TextoSecundario)
                    )
                }
            }
        }
    }
}