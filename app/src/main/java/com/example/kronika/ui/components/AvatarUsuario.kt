package com.example.kronika.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro

/**
 * Avatar de un usuario, para usar en toda la app (perfil, ranking, etc.):
 * - con foto: la foto, recortada en círculo;
 * - sin foto: la inicial del nombre en azul sobre azul claro;
 * - sin foto y con [conIcono] (o sin nombre): el ícono de persona.
 */
@Composable
fun AvatarUsuario(
    fotoUrl: String,
    nombre: String,
    modifier: Modifier = Modifier,
    tamano: Dp = Dp.Unspecified,
    fondo: Color = AzulClaro,
    conIcono: Boolean = false
) {
    val inicial = nombre.trim().firstOrNull()?.uppercase()
    BoxWithConstraints(
        modifier = (if (tamano == Dp.Unspecified) modifier else modifier.size(tamano))
            .clip(CircleShape)
            .background(fondo),
        contentAlignment = Alignment.Center
    ) {
        // Sin tamaño explícito, el avatar se adapta al espacio que le da el contenedor
        val lado = if (tamano != Dp.Unspecified) tamano else minOf(maxWidth, maxHeight)
        when {
            fotoUrl.isNotBlank() -> AsyncImage(
                model = fotoUrl,
                contentDescription = "Foto de $nombre",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            conIcono || inicial == null -> Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Azul,
                modifier = Modifier.size(lado * 0.7f)
            )

            else -> Text(
                text = inicial,
                color = Azul,
                fontSize = (lado.value * 0.46f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}