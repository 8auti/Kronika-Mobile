package com.example.kronika.ui.perfil

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.data.model.Usuario
import com.example.kronika.ui.components.AvatarUsuario
import com.example.kronika.ui.components.BannerPerfil
import com.example.kronika.ui.components.BarraProgreso
import com.example.kronika.ui.components.EncabezadoPrincipal
import com.example.kronika.ui.components.rememberControlRecordatorio
import com.example.kronika.ui.theme.FondoApp
import androidx.compose.material.icons.filled.Star
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Violeta
import com.example.kronika.ui.theme.VioletaClaro
import com.example.kronika.ui.theme.PaletaOscura
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.elegirModo

// Colores propios de esta pantalla: cada uno tiene su versión para modo claro y para modo oscuro
private val NaranjaXp = Color(0xFFF9A825)
private val Texto: Color get() = elegirModo(Color(0xFF2B1D14), PaletaOscura.texto)
private val TextoSecundario: Color get() = elegirModo(Color(0xFF6B6259), PaletaOscura.textoSecundario)
private val BordeClaro: Color get() = elegirModo(Color(0xFFE3E0DA), PaletaOscura.borde)
private val Rojo: Color get() = elegirModo(Color(0xFFD93636), PaletaOscura.rojo)

// TODO: definir la curva real de niveles. Por ahora, cada nivel pide 800 XP.
private const val XP_POR_NIVEL = 800

enum class OpcionPerfil { EDITAR, INFO_PERSONAL, PROGRESO, INSIGNIAS, CONFIGURACION }

@Composable
fun PerfilScreen(
    onCerrarSesion: () -> Unit,
    onOpcion: (OpcionPerfil) -> Unit = {},
    @Suppress("UNUSED_PARAMETER")
    onNotificacionesClick: () -> Unit = {},   // ya no se usa: la campanita prende/apaga el recordatorio
    vm: PerfilViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    // La campanita de la cabecera prende y apaga el recordatorio diario
    val recordatorio = rememberControlRecordatorio()

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        EncabezadoPrincipal(
            titulo = "Mi perfil",
            notificacionesActivas = recordatorio.activo,
            onNotificacionesClick = recordatorio.alternar,
            onAjustesClick = { onOpcion(OpcionPerfil.CONFIGURACION) }
        )

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (val s = estado) {
                PerfilUiState.Cargando ->
                    CircularProgressIndicator(Modifier.align(Alignment.Center))

                is PerfilUiState.Error ->
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(s.mensaje)
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = vm::cargar) { Text("Reintentar") }
                        TextButton(onClick = onCerrarSesion) { Text("Cerrar sesión") }
                    }

                is PerfilUiState.Exito ->
                    ContenidoPerfil(s.usuario, onCerrarSesion, onOpcion)
            }
        }
    }
}

@Composable
private fun ContenidoPerfil(
    usuario: Usuario,
    onCerrarSesion: () -> Unit,
    onOpcion: (OpcionPerfil) -> Unit
) {
    // El alumno no tiene progreso ni insignias propios: "Mi progreso" lo lleva a sus aulas
    val esAlumno = usuario.rol.lowercase() == "alumno"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TarjetaUsuario(usuario) { onOpcion(OpcionPerfil.EDITAR) }

        FilaOpcion(
            titulo = "Información personal",
            subtitulo = "Cambia tu nombre, ícono y contraseña",
            icono = Icons.Default.Person,
            colorFondo = elegirModo(Color(0xFFDCEBFF), PaletaOscura.azulClaro),
            colorIcono = Color(0xFF2F80ED),
            onClick = { onOpcion(OpcionPerfil.INFO_PERSONAL) }
        )
        FilaOpcion(
            titulo = if (esAlumno) "Mis aulas" else "Mi progreso",
            subtitulo = if (esAlumno) "Entra a tus aulas y cursos" else "Revisa tus cursos y logros",
            icono = Icons.Default.School,
            colorFondo = elegirModo(Color(0xFFFFE9B0), PaletaOscura.naranjaClaro),
            colorIcono = Color(0xFFF2A900),
            onClick = { onOpcion(OpcionPerfil.PROGRESO) }
        )
        if (!esAlumno) {
            FilaOpcion(
                titulo = "Mis insignias",
                subtitulo = "Consulta tus medallas y reconocimientos",
                icono = Icons.Default.EmojiEvents,
                colorFondo = elegirModo(Color(0xFFD9F7DD), PaletaOscura.verdeClaro),
                colorIcono = Color(0xFF2E9E4F),
                onClick = { onOpcion(OpcionPerfil.INSIGNIAS) }
            )
        }
        FilaOpcion(
            titulo = "Configuración",
            subtitulo = "Personaliza tu experiencia",
            icono = Icons.Default.Settings,
            colorFondo = elegirModo(Color(0xFFE8DEFA), PaletaOscura.violetaClaro),
            colorIcono = Color(0xFF6B4FC8),
            onClick = { onOpcion(OpcionPerfil.CONFIGURACION) }
        )

        BotonCerrarSesion(onCerrarSesion)
    }
}

// ---------- Tarjeta del usuario ----------

private val ALTO_BANNER = 84.dp

private val TAM_AVATAR = 104.dp

/**
 * Card del usuario, de arriba hacia abajo:
 *  - un banner con degradado y el avatar centrado, apoyado a mitad sobre el borde del banner
 *    (con el botón de editar como una insignia en la esquina de la foto);
 *  - nombre, correo y chips (rol y plan);
 *  - el nivel, con su barra de XP y cuánto falta para el siguiente.
 */
@Composable
private fun TarjetaUsuario(usuario: Usuario, onEditar: () -> Unit) {
    val nivel = usuario.xp / XP_POR_NIVEL + 1
    val xpEnNivel = usuario.xp % XP_POR_NIVEL
    val (etiqueta, icono) = etiquetaRol(usuario.rol)
    // El alumno de un aula no compra nada, así que no se le muestra como Premium
    val esPremium = usuario.rol.lowercase() != "alumno" && usuario.plan.lowercase() == "premium"

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // ----- Banner + avatar -----
        Box(Modifier.fillMaxWidth().height(ALTO_BANNER + TAM_AVATAR / 2)) {
            BannerPerfil(esPremium = esPremium, esAlumno = usuario.rol == "alumno", modifier = Modifier.fillMaxWidth().height(ALTO_BANNER))
            Box(Modifier.align(Alignment.BottomCenter).size(TAM_AVATAR)) {
                Avatar(usuario, Modifier.fillMaxSize())
                // Botón de editar: una insignia redonda en la esquina inferior de la foto
                Surface(
                    onClick = onEditar,
                    shape = CircleShape,
                    color = Naranja,
                    border = BorderStroke(3.dp, Superficie),
                    modifier = Modifier.align(Alignment.BottomEnd).size(36.dp)
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Editar perfil",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = usuario.nombre.ifBlank { "Sin nombre" },
                color = Texto,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = usuario.email,
                color = TextoSecundario,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ChipRol(etiqueta, icono)
                // El alumno de un aula no compra nada: su plan no se muestra
                if (usuario.rol.lowercase() != "alumno") ChipPlan(esPremium = esPremium)
            }

            // ----- Nivel -----
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Nivel $nivel", color = Texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("$xpEnNivel / $XP_POR_NIVEL XP", color = TextoSecundario, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
            BarraProgreso(
                progreso = xpEnNivel / XP_POR_NIVEL.toFloat(),
                colorRelleno = NaranjaXp,
                colorPista = GrisClaro,
                alto = 10.dp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Te faltan ${XP_POR_NIVEL - xpEnNivel} XP para el nivel ${nivel + 1}",
                color = TextoSecundario,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ChipPlan(esPremium: Boolean) {
    val fondo = if (esPremium) VioletaClaro else GrisClaro
    val contenido = if (esPremium) Violeta else TextoSecundario
    Surface(shape = RoundedCornerShape(50), color = fondo) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (esPremium) Icons.Default.Star else Icons.Default.Person,
                contentDescription = null,
                tint = contenido,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (esPremium) "Premium" else "Plan gratis",
                color = contenido,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Foto de perfil: el avatar común de la app (foto o inicial) dentro de un aro del color de la tarjeta.
 * Se adapta al tamaño que le dé quien lo llama.
 */
@Composable
internal fun Avatar(usuario: Usuario, modifier: Modifier = Modifier) {
    Box(modifier.clip(CircleShape).background(Superficie).padding(4.dp)) {
        AvatarUsuario(
            fotoUrl = usuario.fotoUrl,
            nombre = usuario.nombre,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun ChipRol(texto: String, icono: ImageVector) {
    Surface(shape = RoundedCornerShape(50), color = Color(0xFFFFD36A)) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icono, contentDescription = null, tint = Color(0xFF7A4B00), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(texto, color = Color(0xFF7A4B00), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun etiquetaRol(rol: String): Pair<String, ImageVector> = when (rol.lowercase()) {
    "alumno", "estudiante" -> "Estudiante" to Icons.Default.School
    "profesor" -> "Profesor" to Icons.Default.School
    "editor" -> "Editor" to Icons.Default.Edit
    "admin" -> "Administrador" to Icons.Default.Settings
    else -> "Usuario" to Icons.Default.Person
}

// ---------- Opciones y cerrar sesión ----------

@Composable
private fun FilaOpcion(
    titulo: String,
    subtitulo: String,
    icono: ImageVector,
    colorFondo: Color,
    colorIcono: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorFondo),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, color = Texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(subtitulo, color = TextoSecundario, fontSize = 13.sp)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF9AA0A6)
            )
        }
    }
}

@Composable
private fun BotonCerrarSesion(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = elegirModo(Color(0xFFFFE1E1), PaletaOscura.rojoClaro),
        border = BorderStroke(1.dp, elegirModo(Color(0xFFF2B8B8), Color(0xFF7A2E33))),
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) {
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Rojo)
            Spacer(Modifier.width(8.dp))
            Text("Cerrar sesión", color = Rojo, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}