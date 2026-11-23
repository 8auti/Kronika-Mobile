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
fun RegistroScreen(
    onRegistroExitoso: () -> Unit,
    onVolver: () -> Unit,
    vm: AuthViewModel = viewModel()
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val estado by vm.estado.collectAsStateWithLifecycle()

    AuthLayout(subtitulo = "Creá tu cuenta") {
        CampoAuth(
            valor = nombre,
            onCambio = { nombre = it },
            etiqueta = "Nombre",
            habilitado = !estado.cargando
        )
        Spacer(Modifier.height(12.dp))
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
            etiqueta = "Contraseña (mínimo 6 caracteres)",
            esPassword = true,
            accion = ImeAction.Done,
            habilitado = !estado.cargando
        )

        MensajeError(estado.error)

        Spacer(Modifier.height(20.dp))
        BotonAuth(texto = "Crear cuenta", cargando = estado.cargando) {
            vm.registrar(nombre, email, password, onRegistroExitoso)
        }

        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onVolver, enabled = !estado.cargando) {
            Text("Ya tengo cuenta")
        }
    }
}