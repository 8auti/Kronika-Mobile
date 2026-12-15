package com.example.kronika.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.theme.TextoSecundario
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.functions.FirebaseFunctionsException
import java.io.IOException

const val MENSAJE_SIN_CONEXION = "Sin conexión. Revisá tu internet y probá de nuevo."

/** true si el error se debe a que no hay internet (o el servidor no se pudo alcanzar). */
fun esSinConexion(e: Throwable): Boolean = generateSequence(e) { it.cause }.any {
    it is FirebaseNetworkException ||
            it is IOException ||
            (it is FirebaseFirestoreException && it.code == FirebaseFirestoreException.Code.UNAVAILABLE) ||
            (it is FirebaseFunctionsException && it.code == FirebaseFunctionsException.Code.UNAVAILABLE)
}

/**
 * Convierte cualquier error en un texto que el usuario entienda, sin mensajes técnicos en inglés.
 * `porDefecto` es lo que se muestra si no es un caso conocido (por ejemplo "No pudimos cargar los cursos").
 */
fun mensajeAmigable(e: Throwable, porDefecto: String = "Algo salió mal. Probá de nuevo."): String = when {
    esSinConexion(e) -> MENSAJE_SIN_CONEXION
    e is FirebaseFirestoreException -> when (e.code) {
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> MENSAJE_SIN_CONEXION
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> "No tenés permiso para ver esto."
        FirebaseFirestoreException.Code.UNAUTHENTICATED -> "Tu sesión venció. Volvé a iniciar sesión."
        else -> porDefecto
    }
    e is FirebaseFunctionsException -> when (e.code) {
        FirebaseFunctionsException.Code.DEADLINE_EXCEEDED -> MENSAJE_SIN_CONEXION
        FirebaseFunctionsException.Code.UNAUTHENTICATED -> "Tu sesión venció. Volvé a iniciar sesión."
        else -> porDefecto
    }
    else -> porDefecto
}

/**
 * Pantalla (o sección) de error con ícono, mensaje y botón "Reintentar". Reemplaza a los
 * `Column { Text(error); Button("Reintentar") }` que cada pantalla armaba a mano.
 * Centrada: usala con `Modifier.align(Alignment.Center)` dentro de un Box, o con `fillMaxSize()`.
 */
@Composable
fun PantallaError(
    mensaje: String,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier.fillMaxSize(),
    sinConexion: Boolean = mensaje == MENSAJE_SIN_CONEXION
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (sinConexion) Icons.Default.CloudOff else Icons.Default.ErrorOutline,
            contentDescription = null,
            tint = TextoSecundario,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = mensaje,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = TextoSecundario),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onReintentar) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Reintentar")
        }
    }
}