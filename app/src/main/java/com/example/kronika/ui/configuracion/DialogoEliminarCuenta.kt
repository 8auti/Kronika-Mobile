package com.example.kronika.ui.configuracion

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Confirmación para eliminar la cuenta: explica qué se pierde y pide la contraseña.
 * `onEliminada` se llama cuando ya se borró todo; ahí hay que ir al login (ver AppNavigation).
 */
@Composable
fun DialogoEliminarCuenta(
    onCancelar: () -> Unit,
    onEliminada: () -> Unit,
    vm: EliminarCuentaViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    var contrasena by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!estado.cargando) onCancelar() },
        title = { Text("¿Eliminar tu cuenta?") },
        text = {
            Column {
                Text(
                    "Se borran para siempre tu perfil, tu progreso, tus cartas y tu racha. " +
                            "Esta acción no se puede deshacer."
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = { contrasena = it; if (estado.error != null) vm.limpiarError() },
                    label = { Text("Tu contraseña") },
                    singleLine = true,
                    enabled = !estado.cargando,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = estado.error != null,
                    modifier = Modifier.fillMaxWidth()
                )
                estado.error?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { vm.eliminar(contrasena, onEliminada) },
                enabled = !estado.cargando
            ) {
                Text(
                    if (estado.cargando) "Eliminando…" else "Eliminar",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar, enabled = !estado.cargando) { Text("Cancelar") }
        }
    )
}