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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.model.Aula
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

/** Pestaña "Aulas" del alumno: las aulas en las que está y el botón para unirse con un código. */
@Composable
fun AulasScreen(
    onAulaClick: (aulaId: String, nombre: String) -> Unit,
    vm: AulasViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val estadoUnirse by vm.estadoUnirse.collectAsStateWithLifecycle()
    var dialogoAbierto by rememberSaveable { mutableStateOf(false) }

    // Al unirse con éxito se cierra el diálogo y se entra directo al aula
    LaunchedEffect(estadoUnirse) {
        val listo = estadoUnirse as? UnirseUiState.Listo ?: return@LaunchedEffect
        dialogoAbierto = false
        vm.reiniciarUnirse()
        onAulaClick(listo.aulaId, listo.nombre)
    }

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        when (val e = estado) {
            AulasUiState.Cargando -> CircularProgressIndicator(
                color = Naranja,
                modifier = Modifier.align(Alignment.Center)
            )

            is AulasUiState.Error -> Column(
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = e.mensaje,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                BotonPrincipal("Reintentar", onClick = vm::cargar)
            }

            is AulasUiState.Exito -> ListaDeAulas(
                aulas = e.aulas,
                onAulaClick = { onAulaClick(it.id, it.nombre) },
                onUnirseClick = { dialogoAbierto = true }
            )
        }
    }

    if (dialogoAbierto) {
        DialogoUnirse(
            estado = estadoUnirse,
            onEnviar = vm::unirse,
            onEditar = vm::reiniciarUnirse,
            onCerrar = {
                dialogoAbierto = false
                vm.reiniciarUnirse()
            }
        )
    }
}

@Composable
private fun ListaDeAulas(
    aulas: List<Aula>,
    onAulaClick: (Aula) -> Unit,
    onUnirseClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "Mis aulas",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 30.sp, color = TextoOscuro)
                )
                Text(
                    text = "Las lecciones que te asignó tu profesor",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
                )
            }
        }

        item { BotonPrincipal("Unirme con un código", onClick = onUnirseClick) }

        if (aulas.isEmpty()) {
            item { EstadoVacio() }
        } else {
            items(aulas, key = { it.id }) { aula ->
                TarjetaAula(aula = aula, onClick = { onAulaClick(aula) })
            }
        }
    }
}

@Composable
private fun EstadoVacio() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 32.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(72.dp).clip(CircleShape).background(AzulClaro),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.School, contentDescription = null, tint = Azul, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Todavía no estás en ningún aula",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, color = TextoOscuro),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Pedile a tu profesor el código de invitación y tocá \"Unirme con un código\".",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TarjetaAula(aula: Aula, onClick: () -> Unit) {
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
                modifier = Modifier.size(48.dp).clip(CircleShape).background(AzulClaro),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.School, contentDescription = null, tint = Azul)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = aula.nombre.ifBlank { "Aula sin nombre" },
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoOscuro),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Ver lecciones",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario)
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextoSecundario)
        }
    }
}

@Composable
private fun BotonPrincipal(texto: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        Text(texto, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = Color.White))
    }
}

/** Diálogo para escribir el código de invitación del aula. */
@Composable
private fun DialogoUnirse(
    estado: UnirseUiState,
    onEnviar: (String) -> Unit,
    onEditar: () -> Unit,
    onCerrar: () -> Unit
) {
    var codigo by rememberSaveable { mutableStateOf("") }
    val enviando = estado is UnirseUiState.Enviando
    val error = (estado as? UnirseUiState.Error)?.mensaje

    AlertDialog(
        onDismissRequest = { if (!enviando) onCerrar() },
        containerColor = Superficie,
        title = {
            Text(
                "Unirme a un aula",
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, color = TextoOscuro)
            )
        },
        text = {
            Column {
                Text(
                    text = "Escribí el código que te dio tu profesor.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = codigo,
                    onValueChange = {
                        codigo = it.filter { c -> !c.isWhitespace() }.take(40)
                        if (error != null) onEditar() // al volver a escribir se limpia el error
                    },
                    label = { Text("Código del aula") },
                    singleLine = true,
                    enabled = !enviando,
                    isError = error != null,
                    supportingText = if (error != null) {
                        { Text(error, color = Rojo) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { onEnviar(codigo) }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onEnviar(codigo) }, enabled = !enviando && codigo.isNotBlank()) {
                if (enviando) {
                    CircularProgressIndicator(color = Naranja, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text("Unirme", color = Naranja)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar, enabled = !enviando) {
                Text("Cancelar", color = TextoSecundario)
            }
        }
    )
}