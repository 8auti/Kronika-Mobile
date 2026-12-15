package com.example.kronika.ui.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** "Olvidé mi contraseña": pide el email y manda el enlace de Firebase para elegir una nueva. */
@Composable
fun RecuperarContrasenaScreen(
    emailInicial: String = "",
    onVolver: () -> Unit,
    vm: RecuperarContrasenaViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf(emailInicial) }

    AuthLayout(subtitulo = "Recuperá tu contraseña") {
        if (estado.enviado) {
            Text(
                "Si ${email.trim()} tiene una cuenta, te mandamos un correo con el enlace para elegir una contraseña nueva. Revisá también la carpeta de spam.",
                fontSize = 15.sp,
                color = TextoOscuroKronika,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            BotonAuth("Volver a iniciar sesión", cargando = false, onClick = onVolver)
            TextButton(onClick = vm::reiniciar) { Text("Usar otro email") }
        } else {
            Text(
                "Ingresá el email de tu cuenta y te mandamos un enlace para crear una contraseña nueva.",
                fontSize = 15.sp,
                color = TextoOscuroKronika,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            CampoAuth(
                valor = email,
                onCambio = { email = it },
                etiqueta = "Email",
                tipoTeclado = KeyboardType.Email,
                accion = ImeAction.Done,
                habilitado = !estado.cargando
            )
            MensajeError(estado.error)
            Spacer(Modifier.height(16.dp))
            BotonAuth("Enviar enlace", estado.cargando) { vm.enviar(email) }
            TextButton(onClick = onVolver) { Text("Volver") }
        }
    }
}