package com.example.kronika.ui.institucion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.R
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import com.google.firebase.auth.FirebaseAuth

/**
 * Pantalla obligatoria para un alumno cuya cuenta todavía no está en una institución: pide el código y llama a
 * la function unirseInstitucion. No hay forma de salir hacia ningún inicio (ni con el botón atrás); lo único
 * que se puede hacer es ingresar el código o cerrar sesión.
 *
 * Cuando el servidor vincula la cuenta, el perfil se actualiza solo y la navegación manda al alumno a sus aulas.
 */
@Composable
fun UnirseInstitucionScreen(
    onCerrarSesion: () -> Unit,
    vm: UnirseInstitucionViewModel = viewModel()
) {
    val estado by vm.estado.collectAsStateWithLifecycle()
    val foco = LocalFocusManager.current
    var codigo by rememberSaveable { mutableStateOf("") }
    val email = remember { FirebaseAuth.getInstance().currentUser?.email.orEmpty() }

    // No hay a dónde volver: el botón atrás no hace nada
    BackHandler(enabled = true) { }

    val ocupado = estado.enviando || estado.unidoA != null
    val completo = codigo.length == LARGO_CODIGO_INSTITUCION
    val enviar = {
        foco.clearFocus()
        vm.unirse(codigo)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FondoApp)
            .systemBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_splash_grifo),
                contentDescription = null,
                modifier = Modifier.size(120.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Unite a tu institución",
                color = TextoOscuro,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Ingresá el código de $LARGO_CODIGO_INSTITUCION caracteres que te dio tu institución para empezar a usar Kronika.",
                color = TextoSecundario,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(28.dp))

            OutlinedTextField(
                value = codigo,
                onValueChange = {
                    // Solo letras y números, en mayúsculas, hasta el largo del código
                    codigo = it.uppercase().filter { c -> c.isLetterOrDigit() }.take(LARGO_CODIGO_INSTITUCION)
                    vm.limpiarError()
                },
                label = { Text("Código de institución") },
                singleLine = true,
                enabled = !ocupado,
                isError = estado.error != null,
                shape = RoundedCornerShape(16.dp),
                textStyle = TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp,
                    textAlign = TextAlign.Center
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { if (completo) enviar() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextoOscuro,
                    unfocusedTextColor = TextoOscuro,
                    disabledTextColor = TextoSecundario,
                    focusedContainerColor = Superficie,
                    unfocusedContainerColor = Superficie,
                    disabledContainerColor = Superficie,
                    errorContainerColor = Superficie,
                    focusedBorderColor = Naranja,
                    unfocusedBorderColor = BordeClaro,
                    errorBorderColor = Rojo,
                    focusedLabelColor = Naranja,
                    unfocusedLabelColor = TextoSecundario,
                    errorLabelColor = Rojo,
                    cursorColor = Naranja,
                    errorCursorColor = Rojo
                ),
                modifier = Modifier.fillMaxWidth()
            )

            when {
                estado.error != null -> {
                    Spacer(Modifier.height(10.dp))
                    Text(estado.error.orEmpty(), color = Rojo, fontSize = 14.sp, textAlign = TextAlign.Center)
                }

                estado.unidoA != null -> {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "¡Listo! Te uniste a ${estado.unidoA}. Entrando…",
                        color = TextoOscuro,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = enviar,
                enabled = completo && !ocupado,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Naranja,
                    contentColor = Color.White,
                    disabledContainerColor = Naranja.copy(alpha = 0.4f),
                    disabledContentColor = Color.White.copy(alpha = 0.8f)
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (ocupado) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Unirme", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Abajo: lo único que se puede hacer además de ingresar el código
        if (email.isNotBlank()) {
            Text(
                "Sesión iniciada como $email",
                color = TextoSecundario,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
        TextButton(onClick = onCerrarSesion, enabled = !estado.enviando, modifier = Modifier.padding(bottom = 12.dp)) {
            Text("Cerrar sesión", color = Rojo, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
