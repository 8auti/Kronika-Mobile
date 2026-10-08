package com.example.kronika.ui.leccion

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.model.Pregunta
import com.example.kronika.data.model.TipoPregunta
import com.example.kronika.ui.components.BarraProgreso
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.VerdeClaro

@Composable
fun LeccionScreen(
    onSalir: () -> Unit,
    vm: LeccionViewModel = viewModel()
) {
    val estado = vm.estado.collectAsStateWithLifecycle().value
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }

    val enJuego = !estado.cargando && estado.error == null &&
            estado.fin == null && estado.preguntas.isNotEmpty()

    // El botón "atrás" del sistema también pide confirmación mientras se juega
    BackHandler(enabled = enJuego) { confirmarSalida = true }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when {
            estado.cargando ->
                CircularProgressIndicator(Modifier.align(Alignment.Center))

            estado.error != null ->
                Mensaje(estado.error, onReintentar = vm::cargar, onSalir = onSalir)

            estado.fin != null ->
                PantallaFin(estado, onSalir)

            estado.preguntas.isEmpty() ->
                Mensaje("Esta lección todavía no tiene preguntas disponibles", null, onSalir)

            else -> Juego(
                estado = estado,
                onCerrar = { confirmarSalida = true },
                onSeleccionar = vm::seleccionar,
                onComprobar = vm::comprobar,
                onContinuar = vm::continuar
            )
        }
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Salir de la lección?") },
            text = { Text("Si salís ahora, perdés el progreso de esta lección.") },
            confirmButton = {
                TextButton(onClick = { confirmarSalida = false; onSalir() }) {
                    Text("Salir", color = Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text("Seguir") }
            }
        )
    }
}

// ---------- Juego ----------

@Composable
private fun Juego(
    estado: LeccionUiState,
    onCerrar: () -> Unit,
    onSeleccionar: (Int) -> Unit,
    onComprobar: () -> Unit,
    onContinuar: () -> Unit
) {
    val pregunta = estado.preguntaActual ?: return

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Cabecera(estado, onCerrar)
            Spacer(Modifier.height(20.dp))

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                // Un composable por tipo de pregunta. Para sumar un tipo nuevo: agregar su rama acá.
                when (pregunta.tipo) {
                    TipoPregunta.MULTIPLE_CHOICE ->
                        PreguntaMultipleChoice(
                            pregunta = pregunta,
                            seleccion = estado.seleccion,
                            comprobada = estado.comprobada,
                            onSeleccionar = onSeleccionar
                        )
                    TipoPregunta.DESCONOCIDO ->
                        Text("Este tipo de pregunta todavía no está disponible")
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        PanelInferior(estado, pregunta, onComprobar, onContinuar)
    }
}

@Composable
private fun Cabecera(estado: LeccionUiState, onCerrar: () -> Unit) {
    val progreso by animateFloatAsState(targetValue = estado.progreso, label = "progreso")

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onCerrar) {
            Icon(Icons.Default.Close, contentDescription = "Salir de la lección", tint = TextoSecundario)
        }
        BarraProgreso(
            progreso = progreso,
            modifier = Modifier.weight(1f),
            colorRelleno = Verde,
            alto = 14.dp
        )
        Spacer(Modifier.width(12.dp))
        Icon(Icons.Default.Favorite, contentDescription = "Vidas", tint = Rojo, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (estado.vidasInfinitas) "∞" else estado.vidas.toString(),
            color = Rojo,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ---------- Pregunta: multiple choice ----------

private enum class EstadoOpcion { NORMAL, SELECCIONADA, CORRECTA, INCORRECTA, APAGADA }

@Composable
private fun PreguntaMultipleChoice(
    pregunta: Pregunta,
    seleccion: Int?,
    comprobada: Boolean,
    onSeleccionar: (Int) -> Unit
) {
    Text(
        text = pregunta.pregunta,
        style = MaterialTheme.typography.headlineSmall,
        color = TextoOscuro
    )
    Spacer(Modifier.height(24.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        pregunta.respuestas.forEachIndexed { i, texto ->
            val estadoOpcion = when {
                !comprobada ->
                    if (i == seleccion) EstadoOpcion.SELECCIONADA else EstadoOpcion.NORMAL
                i == pregunta.respuestaCorrectaIndex -> EstadoOpcion.CORRECTA
                i == seleccion -> EstadoOpcion.INCORRECTA
                else -> EstadoOpcion.APAGADA
            }
            OpcionRespuesta(
                letra = ('A' + i).toString(),
                texto = texto,
                estado = estadoOpcion,
                habilitada = !comprobada,
                onClick = { onSeleccionar(i) }
            )
        }
    }
}

@Composable
private fun OpcionRespuesta(
    letra: String,
    texto: String,
    estado: EstadoOpcion,
    habilitada: Boolean,
    onClick: () -> Unit
) {
    val (fondo, borde, acento) = when (estado) {
        EstadoOpcion.NORMAL -> Triple(Color.White, BordeClaro, TextoSecundario)
        EstadoOpcion.SELECCIONADA -> Triple(NaranjaClaro.copy(alpha = 0.4f), Naranja, Naranja)
        EstadoOpcion.CORRECTA -> Triple(VerdeClaro, Verde, Verde)
        EstadoOpcion.INCORRECTA -> Triple(RojoClaro, Rojo, Rojo)
        EstadoOpcion.APAGADA -> Triple(Color.White, BordeClaro, BordeClaro)
    }

    Card(
        onClick = onClick,
        enabled = habilitada,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = fondo, disabledContainerColor = fondo),
        border = BorderStroke(2.dp, borde),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(32.dp).border(2.dp, acento, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(letra, color = acento, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyLarge,
                color = if (estado == EstadoOpcion.APAGADA) TextoSecundario else TextoOscuro,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ---------- Panel inferior: Comprobar / feedback ----------

@Composable
private fun PanelInferior(
    estado: LeccionUiState,
    pregunta: Pregunta,
    onComprobar: () -> Unit,
    onContinuar: () -> Unit
) {
    val fondo = when {
        !estado.comprobada -> MaterialTheme.colorScheme.background
        estado.esCorrecta -> VerdeClaro
        else -> RojoClaro
    }

    Surface(color = fondo) {
        Column(Modifier.navigationBarsPadding().padding(16.dp)) {
            if (!estado.comprobada) {
                Button(
                    onClick = onComprobar,
                    enabled = estado.seleccion != null,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Comprobar", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                val acento = if (estado.esCorrecta) Verde else Rojo

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (estado.esCorrecta) Icons.Default.CheckCircle else Icons.Default.Cancel,
                        contentDescription = null,
                        tint = acento,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (estado.esCorrecta) "¡Correcto!" else "Incorrecto",
                            style = MaterialTheme.typography.titleMedium,
                            color = acento
                        )
                        if (!estado.esCorrecta) {
                            val correcta = pregunta.respuestas.getOrNull(pregunta.respuestaCorrectaIndex)
                            if (correcta != null) {
                                Text(
                                    text = "Respuesta correcta: $correcta",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = acento
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onContinuar,
                    colors = ButtonDefaults.buttonColors(containerColor = acento, contentColor = Color.White),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text(
                        text = if (estado.esUltima) "Finalizar" else "Continuar",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ---------- Fin de la lección y mensajes ----------

@Composable
private fun PantallaFin(estado: LeccionUiState, onSalir: () -> Unit) {
    val completada = estado.fin == FinLeccion.COMPLETADA

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = if (completada) Icons.Default.EmojiEvents else Icons.Default.FavoriteBorder,
            contentDescription = null,
            tint = if (completada) Naranja else Rojo,
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = if (completada) "¡Lección completada!" else "Te quedaste sin vidas",
            style = MaterialTheme.typography.headlineMedium,
            color = TextoOscuro,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (completada) {
                "Acertaste ${estado.aciertos} de ${estado.preguntas.size}"
            } else {
                "Volvé a intentarlo cuando recuperes vidas, o pasate a Premium para tener vidas infinitas."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = TextoSecundario,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onSalir,
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Text(
                text = if (completada) "Continuar" else "Salir",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun Mensaje(texto: String, onReintentar: (() -> Unit)?, onSalir: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        if (onReintentar != null) {
            Button(onClick = onReintentar) { Text("Reintentar") }
        }
        TextButton(onClick = onSalir) { Text("Volver") }
    }
}