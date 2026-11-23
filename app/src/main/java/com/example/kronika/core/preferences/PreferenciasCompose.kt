package com.example.kronika.core.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun rememberPreferencias(): PreferenciasDeJuego {
    val contexto = LocalContext.current.applicationContext
    return remember { PreferenciasDeJuego.obtener(contexto) }
}

/** true si hay que evitar las animaciones decorativas. Se actualiza solo si el usuario lo cambia. */
@Composable
fun rememberReducirAnimaciones(): Boolean {
    val reducir by rememberPreferencias().reducirAnimaciones.collectAsStateWithLifecycle()
    return reducir
}