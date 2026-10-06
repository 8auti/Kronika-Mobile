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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.kronika.data.model.Usuario
import com.example.kronika.ui.components.BarraProgreso

private val FondoCabecera = Color(0xFFFFEDB5)
private val BordeCabecera = Color(0xFFF8D675)
private val NaranjaXp = Color(0xFFF9A825)
private val Texto = Color(0xFF2B1D14)
private val TextoSecundario = Color(0xFF6B6259)
private val BordeClaro = Color(0xFFE3E0DA)
private val Rojo = Color(0xFFD93636)

// TODO: definir la curva real de niveles. Por ahora, cada nivel pide 800 XP.
private const val XP_POR_NIVEL = 800

enum class OpcionPerfil { EDITAR, INFO_PERSONAL, PROGRESO, INSIGNIAS, CONFIGURACION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerfilScreen(
    onCerrarSesion: () -> Unit,
    onOpcion: (OpcionPerfil) -> Unit = {},
    vm: PerfilViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mi perfil", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { onOpcion(OpcionPerfil.CONFIGURACION) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Configuración")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Cabecera(usuario) { onOpcion(OpcionPerfil.EDITAR) }

        FilaOpcion(
            titulo = "Información personal",
            subtitulo = "Edita tus datos y foto de perfil",
            icono = Icons.Default.Person,
            colorFondo = Color(0xFFDCEBFF),
            colorIcono = Color(0xFF2F80ED),
            onClick = { onOpcion(OpcionPerfil.INFO_PERSONAL) }
        )
        FilaOpcion(
            titulo = "Mi progreso",
            subtitulo = "Revisa tus cursos y logros",
            icono = Icons.Default.School,
            colorFondo = Color(0xFFFFE9B0),
            colorIcono = Color(0xFFF2A900),
            onClick = { onOpcion(OpcionPerfil.PROGRESO) }
        )
        FilaOpcion(
            titulo = "Mis insignias",
            subtitulo = "Consulta tus medallas y reconocimientos",
            icono = Icons.Default.EmojiEvents,
            colorFondo = Color(0xFFD9F7DD),
            colorIcono = Color(0xFF2E9E4F),
            onClick = { onOpcion(OpcionPerfil.INSIGNIAS) }
        )
        FilaOpcion(
            titulo = "Configuración",
            subtitulo = "Personaliza tu experiencia",
            icono = Icons.Default.Settings,
            colorFondo = Color(0xFFE8DEFA),
            colorIcono = Color(0xFF6B4FC8),
            onClick = { onOpcion(OpcionPerfil.CONFIGURACION) }
        )

        BotonCerrarSesion(onCerrarSesion)
    }
}

// ---------- Cabecera ----------

@Composable
private fun Cabecera(usuario: Usuario, onEditar: () -> Unit) {
    val nivel = usuario.xp / XP_POR_NIVEL + 1
    val xpEnNivel = usuario.xp % XP_POR_NIVEL
    val (etiqueta, icono) = etiquetaRol(usuario.rol)

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = FondoCabecera),
        border = BorderStroke(1.dp, BordeCabecera),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(usuario, Modifier.size(96.dp))
            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = usuario.nombre.ifBlank { "Sin nombre" },
                        color = Texto,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onEditar,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, BordeCabecera),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "Editar perfil",
                                tint = Texto,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Text(
                    text = usuario.email,
                    color = TextoSecundario,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))
                ChipRol(etiqueta, icono)

                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Nivel $nivel", color = Texto, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("$xpEnNivel / $XP_POR_NIVEL XP", color = TextoSecundario, fontSize = 12.sp)
                }
                Spacer(Modifier.height(6.dp))
                BarraProgreso(
                    progreso = xpEnNivel / XP_POR_NIVEL.toFloat(),
                    colorRelleno = NaranjaXp,
                    colorPista = Color.White.copy(alpha = 0.7f),
                    alto = 10.dp
                )
            }
        }
    }
}

/** Foto de perfil; si no hay, muestra la inicial del nombre. */
@Composable
private fun Avatar(usuario: Usuario, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.White)
            .padding(4.dp)
            .clip(CircleShape)
            .background(Color(0xFFFFD36A)),
        contentAlignment = Alignment.Center
    ) {
        if (usuario.fotoUrl.isNotBlank()) {
            AsyncImage(
                model = usuario.fotoUrl,
                contentDescription = "Foto de perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = usuario.nombre.trim().firstOrNull()?.uppercase() ?: "?",
                color = Texto,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold
            )
        }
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

@Composable
private fun TarjetaStat(
    icono: ImageVector,
    colorIcono: Color,
    valor: Int,
    etiqueta: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BordeClaro),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(6.dp))
            Text(valor.toString(), color = Texto, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                text = etiqueta,
                color = TextoSecundario,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center
            )
        }
    }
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
        colors = CardDefaults.cardColors(containerColor = Color.White),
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
        color = Color(0xFFFFE1E1),
        border = BorderStroke(1.dp, Color(0xFFF2B8B8)),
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