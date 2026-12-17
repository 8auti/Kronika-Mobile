package com.example.kronika.ui.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.TextoSecundario
import kotlinx.coroutines.delay

private const val ESPERA_PERFIL_MS = 8_000L

/**
 * Pantalla de arranque: espera el rol del usuario y lo manda a su lugar. Un alumno va a sus aulas;
 * cualquier otro rol va al Inicio de siempre. Si el perfil no aparece, avisa y permite salir.
 */
@Composable
fun InicioScreen(
    rol: String?,
    requiereInstitucion: Boolean = false,   // alumno sin institución: lo manda a ingresar el código la navegación
    onAlumno: () -> Unit,
    onUsuario: () -> Unit,
    onCerrarSesion: () -> Unit
) {
    var sinPerfil by remember { mutableStateOf(false) }

    LaunchedEffect(rol, requiereInstitucion) {
        when (rol) {
            null -> {
                delay(ESPERA_PERFIL_MS)
                sinPerfil = true
            }
            // Sin institución no entra a sus aulas: la navegación lo lleva a la pantalla del código
            "alumno" -> { if (!requiereInstitucion) onAlumno() }
            else -> onUsuario()
        }
    }

    Box(Modifier.fillMaxSize().background(FondoApp), contentAlignment = Alignment.Center) {
        if (sinPerfil && rol == null) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No pudimos cargar tu perfil. Revisá tu conexión o volvé a iniciar sesión.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, color = TextoSecundario),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onCerrarSesion,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Naranja, contentColor = Color.White)
                ) { Text("Volver a iniciar sesión") }
            }
        } else {
            CircularProgressIndicator(color = Naranja)
        }
    }
}