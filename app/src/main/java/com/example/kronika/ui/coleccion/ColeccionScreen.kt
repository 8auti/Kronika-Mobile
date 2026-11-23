package com.example.kronika.ui.coleccion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kronika.ui.components.BarraProgreso
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.VerdeClaro
import com.kronika.app.data.model.Curso

/**
 * "Mi Progreso": estadísticas del usuario, avance de sus cursos y las últimas cartas que consiguió.
 * Vive en la pestaña Colección.
 */
@Composable
fun ColeccionScreen(
    onCursoClick: (Curso) -> Unit,
    onVerCursos: () -> Unit,
    onVerColeccion: () -> Unit,
    onNotificaciones: () -> Unit = {},   // TODO: todavía no existe la pantalla de notificaciones
    onAjustes: () -> Unit = {},          // TODO: todavía no existe la pantalla de ajustes
    vm: ColeccionViewModel = viewModel()
) {
    val usuario by vm.usuario.collectAsStateWithLifecycle()
    val avance by vm.avance.collectAsStateWithLifecycle()
    val coleccion by vm.coleccion.collectAsStateWithLifecycle()

    val obtenidas = coleccion?.obtenidas.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(FondoApp).statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ----- Encabezado -----
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mi Progreso",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, color = TextoOscuro),
                    modifier = Modifier.weight(1f)
                )
                BotonCircular(Icons.Default.Notifications, "Notificaciones", onNotificaciones)
                Spacer(Modifier.width(10.dp))
                BotonCircular(Icons.Default.Settings, "Ajustes", onAjustes)
            }
            Spacer(Modifier.height(12.dp))
        }

        // ----- Estadísticas -----
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TarjetaEstadistica(Icons.Default.School, "${avance.terminados}", "Cursos\nTerminados", Modifier.weight(1f))
                TarjetaEstadistica(Icons.Default.Star, "${usuario?.xp ?: 0}", "Puntos de\nXP totales", Modifier.weight(1f))
                TarjetaEstadistica(Icons.Default.EmojiEvents, "${obtenidas.size}", "Coleccionables\nObtenidos", Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
        }

        // ----- Progreso de cursos -----
        item { TituloDeSeccion("Progreso de Cursos", onVerTodos = onVerCursos) }

        if (avance.enCurso.isEmpty()) {
            item {
                MensajeVacio("Todavía no empezaste ningún curso. Elegí uno desde Inicio.")
            }
        } else {
            // Los 3 más recientes; el resto se ve en "Ver Todos"
            items(avance.enCurso.take(3), key = { it.curso.id }) { item ->
                TarjetaProgresoCurso(item = item, onClick = { onCursoClick(item.curso) })
            }
        }

        item { Spacer(Modifier.height(12.dp)) }

        // ----- Coleccionables -----
        item { TituloDeSeccion("Mis Coleccionables", onVerTodos = onVerColeccion) }

        item {
            when {
                coleccion == null -> Unit
                obtenidas.isEmpty() ->
                    MensajeVacio("Todavía no conseguiste ninguna carta. Vencé a un jefe para ganar la primera.")
                else -> {
                    val ultimas = obtenidas.take(3)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ultimas.forEach { item ->
                            TarjetaCartaChica(
                                item = item,
                                onClick = onVerColeccion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // Si hay menos de 3, se completa el ancho para que las tarjetas no se estiren
                        repeat(3 - ultimas.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BotonCircular(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).clip(CircleShape).background(GrisClaro)
    ) {
        Icon(icono, contentDescription = descripcion, tint = TextoSecundario)
    }
}

@Composable
private fun TituloDeSeccion(titulo: String, onVerTodos: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, color = TextoOscuro),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Ver Todos →",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = Naranja),
            modifier = Modifier.clickable(onClick = onVerTodos).padding(vertical = 8.dp)
        )
    }
}

@Composable
private fun MensajeVacio(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario),
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
    )
}

@Composable
private fun TarjetaEstadistica(icono: ImageVector, valor: String, etiqueta: String, modifier: Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icono, contentDescription = null, tint = Naranja, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                text = valor,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, color = TextoOscuro)
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoSecundario),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TarjetaProgresoCurso(item: CursoConAvance, onClick: () -> Unit) {
    val curso = item.curso

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = curso.imagenUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(width = 84.dp, height = 64.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = curso.titulo,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = TextoOscuro),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (curso.descripcion.isNotBlank()) {
                    Text(
                        text = curso.descripcion,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = TextoSecundario),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BarraProgreso(
                        progreso = item.progreso,
                        colorRelleno = Verde,
                        colorPista = GrisClaro,
                        alto = 10.dp,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    EtiquetaDeAvance(item)
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextoSecundario)
        }
    }
}

/** Píldora verde con el porcentaje, o con un tilde si el curso está terminado. */
@Composable
private fun EtiquetaDeAvance(item: CursoConAvance) {
    Box(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(VerdeClaro)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        if (item.completo) {
            Icon(Icons.Default.Check, contentDescription = "Curso terminado", tint = Verde, modifier = Modifier.size(16.dp))
        } else {
            Text(
                text = "${(item.progreso * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, color = Verde)
            )
        }
    }
}

@Composable
private fun TarjetaCartaChica(item: ItemColeccion, onClick: () -> Unit, modifier: Modifier) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = item.carta.imagenUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(64.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.carta.nombreVisible,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = TextoOscuro),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}