package com.example.kronika.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun LoginScreen(
    onLoginExitoso: () -> Unit,
    onIrARegistro: () -> Unit,
    onOlvideContrasena: () -> Unit,
    vm: AuthViewModel = viewModel()
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val estado by vm.estado.collectAsStateWithLifecycle()

    AuthLayout(subtitulo = "Tu aventura por la historia") {
        CampoAuth(
            valor = email,
            onCambio = { email = it },
            etiqueta = "Email",
            tipoTeclado = KeyboardType.Email,
            habilitado = !estado.cargando
        )
        Spacer(Modifier.height(12.dp))
        CampoAuth(
            valor = password,
            onCambio = { password = it },
            etiqueta = "Contraseña",
            esPassword = true,
            accion = ImeAction.Done,
            habilitado = !estado.cargando
        )

        TextButton(onClick = onOlvideContrasena, enabled = !estado.cargando) {
            Text("¿Olvidaste tu contraseña?")
        }

        MensajeError(estado.error)

        Spacer(Modifier.height(12.dp))
        BotonAuth(texto = "Iniciar sesión", cargando = estado.cargando) {
            vm.login(email, password, onLoginExitoso)
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onIrARegistro, enabled = !estado.cargando) {
            Text("¿No tenés cuenta? Registrate")
        }
    }
}