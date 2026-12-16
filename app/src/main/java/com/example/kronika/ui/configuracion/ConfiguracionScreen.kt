package com.example.kronika.ui.configuracion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.foundation.layout.height
import com.example.kronika.core.feedback.Sonido
import com.example.kronika.core.feedback.rememberEfectosDeSonido
import com.example.kronika.core.feedback.rememberVibracion
import com.example.kronika.core.preferences.ModoTema
import com.example.kronika.core.preferences.TamanoFuente
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.NaranjaClaro
import com.example.kronika.ui.theme.Verde
import com.example.kronika.ui.theme.VerdeClaro
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.text.style.TextOverflow
import com.example.kronika.ui.components.AvatarUsuario
import com.example.kronika.ui.perfil.PerfilUiState
import com.example.kronika.ui.perfil.PerfilViewModel
import com.example.kronika.core.preferences.rememberPreferencias
import com.example.kronika.ui.components.EncabezadoSeccion
import com.example.kronika.ui.progreso.BarraAtras
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.RojoClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.Violeta
import com.example.kronika.ui.theme.VioletaClaro

/**
 * Pestaña de configuración. Se abre desde la tuerca de Inicio y de Progreso y desde la opción
 * "Configuración" del Perfil. Cada ajuste escribe directo en [PreferenciasDeJuego], y todo
 * el juego ya lee esos valores, así que el cambio se aplica al instante.
 */
@Composable
fun ConfiguracionScreen(
    onBack: () -> Unit,
    onAcercaDe: () -> Unit,
    onPremium: () -> Unit,
    onCuentaEliminada: () -> Unit,
    perfilVm: PerfilViewModel = viewModel()
) {
    val perfilEstado by perfilVm.estado.collectAsStateWithLifecycle()
    val preferencias = rememberPreferencias()
    val modoTema by preferencias.modoTema.collectAsStateWithLifecycle()
    val sonido by preferencias.sonidoActivo.collectAsStateWithLifecycle()
    val vibracion by preferencias.vibracionActiva.collectAsStateWithLifecycle()
    val reducirAnimaciones by preferencias.reducirAnimaciones.collectAsStateWithLifecycle()
    val tamanoFuente by preferencias.tamanoFuente.collectAsStateWithLifecycle()

    var mostrarEliminar by remember { mutableStateOf(false) }
    // El alumno de un aula no compra nada: no se le ofrece Premium
    val esAlumno = (perfilEstado as? PerfilUiState.Exito)?.usuario?.rol?.lowercase() == "alumno"

    // Para que al activar sonido o vibración se note enseguida cómo se siente
    val efectos = rememberEfectosDeSonido()
    val vibrador = rememberVibracion()

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        BarraAtras(titulo = "Configuración", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ----- Mi cuenta (quién está con la sesión iniciada) -----
            (perfilEstado as? PerfilUiState.Exito)?.usuario?.let { usuario ->
                TarjetaAjustes {
                    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AvatarUsuario(fotoUrl = usuario.fotoUrl, nombre = usuario.nombre, tamano = 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                usuario.nombre.ifBlank { "Sin nombre" },
                                color = TextoOscuro, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                usuario.email,
                                color = TextoSecundario, fontSize = 13.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // ----- Apariencia -----
            EncabezadoSeccion("Apariencia")
            TarjetaAjustes {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoAjuste(Icons.Default.DarkMode, AzulClaro, Azul)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tema", color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Elige cómo se ve la app",
                                color = TextoSecundario,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SelectorTema(modoTema, preferencias::setModoTema)
                }
                Divisor()
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconoAjuste(Icons.Default.FormatSize, VioletaClaro, Violeta)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tamaño del texto", color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Se aplica a toda la app",
                                color = TextoSecundario,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    SelectorTamanoFuente(tamanoFuente, preferencias::setTamanoFuente)
                    Spacer(Modifier.height(12.dp))
                    // Vista previa: usa el tamaño ya aplicado, así se ve al instante
                    Text(
                        "Así se va a leer el texto en Kronika.",
                        color = TextoSecundario,
                        fontSize = 15.sp
                    )
                }
            }

            // ----- Experiencia de juego -----
            Spacer(Modifier.height(4.dp))
            EncabezadoSeccion("Accesibilidad")
            TarjetaAjustes {
                FilaInterruptor(
                    titulo = "Sonido",
                    descripcion = "Efectos al acertar, errar, completar un nodo o ganar una carta",
                    icono = Icons.AutoMirrored.Filled.VolumeUp,
                    colorFondo = NaranjaClaro,
                    colorIcono = Naranja,
                    activo = sonido,
                    onCambio = {
                        preferencias.setSonidoActivo(it)
                        if (it) efectos.reproducir(Sonido.ACIERTO)
                    }
                )
                Divisor()
                FilaInterruptor(
                    titulo = "Vibración",
                    descripcion = "El teléfono vibra al acertar, errar o completar un nodo",
                    icono = Icons.Default.Vibration,
                    colorFondo = AzulClaro,
                    colorIcono = Azul,
                    activo = vibracion,
                    onCambio = {
                        preferencias.setVibracionActiva(it)
                        if (it) vibrador.vibrar(Sonido.ACIERTO)
                    }
                )
                Divisor()
                FilaInterruptor(
                    titulo = "Reducir animaciones",
                    descripcion = "Evita el confeti, los pulsos y los rebotes decorativos",
                    icono = Icons.Default.Animation,
                    colorFondo = VioletaClaro,
                    colorIcono = Violeta,
                    activo = reducirAnimaciones,
                    onCambio = preferencias::setReducirAnimaciones
                )
            }

            Text(
                text = "Por defecto, las animaciones siguen lo que tengas configurado en el sistema " +
                        "(Accesibilidad > Quitar animaciones). Si cambias esta opción, se usa tu elección.",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // ----- Recordatorios (aviso diario de racha) -----
            Spacer(Modifier.height(4.dp))
            SeccionRecordatorio()

            // ----- Información -----
            Spacer(Modifier.height(4.dp))
            EncabezadoSeccion("Información")
            TarjetaAjustes {
                FilaNavegacion(
                    titulo = "Acerca de Kronika",
                    descripcion = "Versión de la app y datos de contacto",
                    icono = Icons.Default.Info,
                    colorFondo = VerdeClaro,
                    colorIcono = Verde,
                    onClick = onAcercaDe
                )
            }

            // ----- Cuenta -----
            Spacer(Modifier.height(4.dp))
            EncabezadoSeccion("Cuenta")
            TarjetaAjustes {
                if (!esAlumno) {
                    FilaNavegacion(
                        titulo = "Premium",
                        descripcion = "Vidas infinitas, cursos anticipados y más",
                        icono = Icons.Default.WorkspacePremium,
                        colorFondo = NaranjaClaro,
                        colorIcono = Naranja,
                        onClick = onPremium
                    )
                    Divisor()
                }
                FilaNavegacion(
                    titulo = "Eliminar mi cuenta",
                    descripcion = "Borra tu perfil, progreso y cartas para siempre",
                    icono = Icons.Default.DeleteForever,
                    colorFondo = RojoClaro,
                    colorIcono = Rojo,
                    onClick = { mostrarEliminar = true }
                )
            }
        }
    }

    if (mostrarEliminar) {
        DialogoEliminarCuenta(
            onCancelar = { mostrarEliminar = false },
            onEliminada = onCuentaEliminada
        )
    }
}

/** Tres opciones: Sistema / Claro / Oscuro. Se hace a mano para no depender de componentes experimentales. */
@Composable
private fun SelectorTema(seleccionado: ModoTema, onElegir: (ModoTema) -> Unit) {
    val opciones = listOf(
        Triple(ModoTema.SISTEMA, "Sistema", Icons.Default.PhoneAndroid),
        Triple(ModoTema.CLARO, "Claro", Icons.Default.LightMode),
        Triple(ModoTema.OSCURO, "Oscuro", Icons.Default.DarkMode)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GrisClaro)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        opciones.forEach { (modo, etiqueta, icono) ->
            val activo = modo == seleccionado
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (activo) Superficie else Color.Transparent)
                    .selectable(selected = activo, role = Role.RadioButton, onClick = { onElegir(modo) })
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    icono,
                    contentDescription = null,
                    tint = if (activo) Azul else TextoSecundario,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    etiqueta,
                    color = if (activo) TextoOscuro else TextoSecundario,
                    fontSize = 14.sp,
                    fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

/** Tres tamaños: la "A" de cada opción ya viene en su tamaño, para entender de un vistazo cuál es cuál. */
@Composable
private fun SelectorTamanoFuente(seleccionado: TamanoFuente, onElegir: (TamanoFuente) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GrisClaro)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TamanoFuente.entries.forEach { tamano ->
            val activo = tamano == seleccionado
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (activo) Superficie else Color.Transparent)
                    .selectable(selected = activo, role = Role.RadioButton, onClick = { onElegir(tamano) })
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // La "A" se dibuja con un tamaño fijo propio (no escala con la preferencia)
                Text(
                    "A",
                    color = if (activo) Azul else TextoSecundario,
                    fontSize = when (tamano) {
                        TamanoFuente.PEQUENO -> 14.sp
                        TamanoFuente.NORMAL -> 17.sp
                        TamanoFuente.GRANDE -> 20.sp
                    },
                    fontWeight = FontWeight.Bold
                )
                Text(
                    tamano.etiqueta,
                    color = if (activo) TextoOscuro else TextoSecundario,
                    fontSize = 11.sp,
                    fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun IconoAjuste(icono: ImageVector, colorFondo: Color, colorIcono: Color) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colorFondo),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun FilaNavegacion(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    colorFondo: Color,
    colorIcono: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoAjuste(icono, colorFondo, colorIcono)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(descripcion, color = TextoSecundario, fontSize = 13.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextoSecundario)
    }
}

@Composable
private fun TarjetaAjustes(contenido: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { contenido() }
    }
}

@Composable
private fun Divisor() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(BordeClaro))
}

@Composable
private fun FilaInterruptor(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    colorFondo: Color,
    colorIcono: Color,
    activo: Boolean,
    onCambio: (Boolean) -> Unit
) {
    // Toda la fila es tocable (y accesible como un solo interruptor), no solo el Switch
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCambio(!activo) }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconoAjuste(icono, colorFondo, colorIcono)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, color = TextoOscuro, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(descripcion, color = TextoSecundario, fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = activo,
            onCheckedChange = null, // lo maneja el clic de la fila
            colors = SwitchDefaults.colors(
                checkedTrackColor = Azul,
                checkedThumbColor = Color.White,
                uncheckedTrackColor = GrisClaro,
                uncheckedThumbColor = Color.White,
                uncheckedBorderColor = GrisClaro
            )
        )
    }
}