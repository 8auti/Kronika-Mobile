package com.example.kronika.ui.ranking.componentes

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.ui.components.AvatarUsuario
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.elegirModo

/**
 * Avatar de una fila del ranking: el avatar común de la app. Sin foto, yo veo el ícono de persona
 * (como en el diseño) y los demás la inicial de su nombre.
 */
@Composable
internal fun AvatarRanking(fila: FilaRanking, tamano: Dp = 48.dp) {
    AvatarUsuario(
        fotoUrl = fila.fotoUrl,
        nombre = fila.nombre,
        tamano = tamano,
        fondo = if (fila.esYo) elegirModo(Color(0xFFD6E9FF), AzulClaro) else AzulClaro,
        conIcono = fila.esYo
    )
}