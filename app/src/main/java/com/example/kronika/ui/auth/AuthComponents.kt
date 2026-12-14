package com.example.kronika.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.theme.elegirModo

internal val NaranjaKronika = Color(0xFFF9A825)
internal val TextoOscuroKronika: Color get() = elegirModo(Color(0xFF2B1D14), Color(0xFFF8F9FA))

/** Estructura común de login y registro: título, subtítulo y contenido centrado. */
@Composable
internal fun AuthLayout(
    subtitulo: String,
    contenido: @Composable ColumnScope.() -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "Kronika",
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = TextoOscuroKronika
            )
            Text(subtitulo, fontSize = 16.sp, color = TextoOscuroKronika)
            Spacer(Modifier.height(32.dp))
            contenido()
        }
    }
}

@Composable
internal fun CampoAuth(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    accion: ImeAction = ImeAction.Next,
    esPassword: Boolean = false,
    habilitado: Boolean = true
) {
    var visible by remember { mutableStateOf(false) }
    val iconoFinal: (@Composable () -> Unit)? = if (esPassword) {
        {
            TextButton(onClick = { visible = !visible }) {
                Text(if (visible) "Ocultar" else "Mostrar")
            }
        }
    } else null

    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        singleLine = true,
        enabled = habilitado,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (esPassword) KeyboardType.Password else tipoTeclado,
            imeAction = accion
        ),
        visualTransformation =
            if (esPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = iconoFinal,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun BotonAuth(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = NaranjaKronika,
            contentColor = Color.White
        ),
        modifier = Modifier.fillMaxWidth().height(52.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Text(texto, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun MensajeError(mensaje: String?) {
    if (mensaje != null) {
        Spacer(Modifier.height(8.dp))
        Text(mensaje, color = MaterialTheme.colorScheme.error, fontSize = 14.sp)
    }
}