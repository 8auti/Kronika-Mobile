package com.example.kronika.ui.perfil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kronika.data.model.Coleccionable
import com.example.kronika.ui.auth.CampoAuth
import com.example.kronika.ui.auth.MensajeError
import com.example.kronika.ui.components.AvatarUsuario
import com.example.kronika.ui.components.EncabezadoSeccion
import com.example.kronika.ui.progreso.BarraAtras
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoDeshabilitado
import com.example.kronika.ui.theme.TextoSecundario

private const val COLUMNAS_ICONOS = 4

/**
 * El usuario se edita a sí mismo: el ícono (una de las cartas que ya consiguió), el nombre y la contraseña.
 * Cada sección se guarda por separado.
 */
@Composable
fun EditarPerfilScreen(onBack: () -> Unit, vm: EditarPerfilViewModel = viewModel()) {
    val ui by vm.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val foco = LocalFocusManager.current

    // Nombre: se llena una vez con el actual y después manda lo que escribe el usuario
    var nombre by rememberSaveable { mutableStateOf("") }
    var nombreCargado by rememberSaveable { mutableStateOf(false) }
    val usuario = ui.usuario
    // El alumno de un aula usa el ícono de la app: no puede elegir uno propio
    val esAlumno = usuario?.rol?.lowercase() == "alumno"
    LaunchedEffect(usuario?.id) {
        if (usuario != null && !nombreCargado) {
            nombre = usuario.nombre
            nombreCargado = true
        }
    }

    // Contraseña
    var actual by rememberSaveable { mutableStateOf("") }
    var nueva by rememberSaveable { mutableStateOf("") }
    var repetida by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        vm.eventos.collect { evento ->
            when (evento) {
                is EventoEdicion.Mensaje -> {
                    snackbar.currentSnackbarData?.dismiss()
                    snackbar.showSnackbar(evento.texto)
                }
                EventoEdicion.ClaveCambiada -> {
                    actual = ""
                    nueva = ""
                    repetida = ""
                    foco.clearFocus()
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        Column(Modifier.fillMaxSize()) {
            BarraAtras(titulo = "Editar perfil", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // ---------------- Ícono (no para alumnos) ----------------
                if (!esAlumno) {
                    EncabezadoSeccion("Tu ícono")
                    TarjetaSeccion {
                        if (usuario != null) {
                            Avatar(usuario, Modifier.size(104.dp).align(Alignment.CenterHorizontally))
                        }
                        Text(
                            text = "Elige una de las cartas que ya conseguiste",
                            color = TextoSecundario,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        CuadriculaIconos(
                            cartas = ui.cartas,
                            cargando = ui.cargando,
                            fotoActual = usuario?.fotoUrl.orEmpty(),
                            inicial = usuario?.nombre?.trim()?.firstOrNull()?.uppercase() ?: "?",
                            bloqueada = ui.guardandoIcono || usuario == null,
                            onElegir = vm::elegirIcono
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }

                // ---------------- Nombre ----------------
                EncabezadoSeccion("Nombre")
                TarjetaSeccion {
                    val limpio = nombre.trim().replace(Regex("\\s+"), " ")
                    val puedeGuardar = usuario != null &&
                            limpio.length >= LARGO_MINIMO_NOMBRE &&
                            limpio != usuario.nombre &&
                            !ui.guardandoNombre
                    val guardar = {
                        foco.clearFocus()
                        vm.guardarNombre(nombre)
                    }

                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it.take(LARGO_MAXIMO_NOMBRE).replace("\n", "") },
                        label = { Text("Nombre") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { if (puedeGuardar) guardar() }),
                        supportingText = {
                            Text(
                                if (usuario != null) "Tu correo: ${usuario.email} (no se puede cambiar)"
                                else "${nombre.length}/$LARGO_MAXIMO_NOMBRE"
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    BotonGuardar(
                        texto = "Guardar nombre",
                        habilitado = puedeGuardar,
                        cargando = ui.guardandoNombre,
                        onClick = guardar
                    )
                }

                // ---------------- Contraseña ----------------
                Spacer(Modifier.height(4.dp))
                EncabezadoSeccion("Contraseña")
                TarjetaSeccion {
                    CampoAuth(
                        valor = actual,
                        onCambio = { actual = it },
                        etiqueta = "Contraseña actual",
                        esPassword = true,
                        habilitado = !ui.guardandoClave
                    )
                    CampoAuth(
                        valor = nueva,
                        onCambio = { nueva = it },
                        etiqueta = "Contraseña nueva",
                        esPassword = true,
                        habilitado = !ui.guardandoClave
                    )
                    CampoAuth(
                        valor = repetida,
                        onCambio = { repetida = it },
                        etiqueta = "Repite la contraseña nueva",
                        esPassword = true,
                        accion = ImeAction.Done,
                        habilitado = !ui.guardandoClave
                    )

                    val problema = when {
                        nueva.isNotEmpty() && nueva.length < LARGO_MINIMO_CLAVE ->
                            "La contraseña debe tener al menos $LARGO_MINIMO_CLAVE caracteres"
                        nueva.isNotEmpty() && nueva == actual ->
                            "La contraseña nueva debe ser distinta de la actual"
                        repetida.isNotEmpty() && repetida != nueva ->
                            "Las contraseñas nuevas no coinciden"
                        else -> null
                    }
                    MensajeError(problema)

                    BotonGuardar(
                        texto = "Cambiar contraseña",
                        habilitado = actual.isNotBlank() && nueva.length >= LARGO_MINIMO_CLAVE &&
                                nueva == repetida && nueva != actual && !ui.guardandoClave,
                        cargando = ui.guardandoClave,
                        onClick = {
                            foco.clearFocus()
                            vm.cambiarContrasena(actual, nueva, repetida)
                        }
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(16.dp)
        )
    }
}

@Composable
private fun TarjetaSeccion(contenido: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = contenido
        )
    }
}

@Composable
private fun BotonGuardar(texto: String, habilitado: Boolean, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = habilitado,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Naranja,
            contentColor = Color.White,
            disabledContainerColor = GrisClaro,
            disabledContentColor = TextoDeshabilitado
        ),
        modifier = Modifier.fillMaxWidth().height(48.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * Las cartas del usuario en una cuadrícula, con la opción de arriba a la izquierda para volver a usar la
 * inicial del nombre. Se arma con filas comunes (y no con LazyVerticalGrid) porque va dentro de una
 * pantalla que ya se desplaza.
 */
@Composable
private fun CuadriculaIconos(
    cartas: List<Coleccionable>,
    cargando: Boolean,
    fotoActual: String,
    inicial: String,
    bloqueada: Boolean,
    onElegir: (Coleccionable?) -> Unit
) {
    // null = la inicial del nombre
    val opciones: List<Coleccionable?> = listOf(null) + cartas

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        opciones.chunked(COLUMNAS_ICONOS).forEach { fila ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                fila.forEach { carta ->
                    val seleccionado = if (carta == null) fotoActual.isBlank() else carta.imagenUrl == fotoActual
                    Box(Modifier.weight(1f).aspectRatio(1f)) {
                        OpcionIcono(
                            carta = carta,
                            inicial = inicial,
                            seleccionado = seleccionado,
                            onClick = { if (!bloqueada && !seleccionado) onElegir(carta) }
                        )
                    }
                }
                // Completa la última fila para que las columnas queden alineadas
                repeat(COLUMNAS_ICONOS - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }

    if (cargando) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    } else if (cartas.isEmpty()) {
        Text(
            text = "Todavía no tienes cartas. Completa nodos para ganar cartas coleccionables y usarlas como ícono.",
            color = TextoSecundario,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun OpcionIcono(carta: Coleccionable?, inicial: String, seleccionado: Boolean, onClick: () -> Unit) {
    val descripcion = carta?.nombreVisible ?: "Usar la inicial de mi nombre"
    Box(
        modifier = Modifier
            .fillMaxSize()
            .selectable(selected = seleccionado, role = Role.RadioButton, onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.dp)
                .clip(CircleShape)
                .background(AzulClaro)
                .border(
                    width = if (seleccionado) 3.dp else 1.dp,
                    color = if (seleccionado) Naranja else BordeClaro,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (carta == null) {
                // La inicial del nombre: el mismo avatar común de la app, sin foto
                AvatarUsuario(fotoUrl = "", nombre = inicial, modifier = Modifier.fillMaxSize())
            } else {
                AsyncImage(
                    model = carta.imagenUrl,
                    contentDescription = descripcion,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
        }
        if (seleccionado) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Naranja)
                    .border(2.dp, Superficie, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}