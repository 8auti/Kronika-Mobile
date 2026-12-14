package com.example.kronika.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

/**
 * Cabecera de las pestañas principales (Inicio, Progreso, Perfil): fondo de superficie a todo el ancho
 * (incluida la zona de la barra de estado), el título a la izquierda, los botones de notificaciones y
 * ajustes a la derecha y una línea abajo. Con `subtitulo` el título se achica un poco (es el saludo de Inicio).
 */
@Composable
fun EncabezadoPrincipal(
    titulo: String,
    onNotificacionesClick: () -> Unit,
    onAjustesClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitulo: String? = null
) {
    Column(modifier.fillMaxWidth().background(Superficie).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = if (subtitulo == null) 22.sp else 20.sp,
                        color = TextoOscuro
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitulo != null) {
                    Text(
                        text = subtitulo,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            BotonCircular(Icons.Default.Notifications, "Notificaciones", onNotificacionesClick)
            Spacer(Modifier.width(8.dp))
            BotonCircular(Icons.Default.Settings, "Ajustes", onAjustesClick)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
    }
}

@Composable
fun BotonCircular(icono: ImageVector, descripcion: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(GrisClaro)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icono, contentDescription = descripcion, tint = TextoSecundario, modifier = Modifier.size(22.dp))
    }
}