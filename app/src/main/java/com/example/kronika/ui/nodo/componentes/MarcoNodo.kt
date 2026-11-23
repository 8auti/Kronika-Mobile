package com.example.kronika.ui.nodo.componentes

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.nodo.NodoUiState
import com.example.kronika.ui.nodo.TIPO_JEFE
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp

/**
 * Marco común de todos los nodos:
 *  - arriba, una cabecera azul con la X, las vidas, el contador "2 / 4" y el título (la consigna);
 *  - debajo, una hoja clara con esquinas redondeadas donde va el contenido (con scroll);
 *  - al final, una línea divisoria y el `pie` (el botón inferior).
 */
@Composable
internal fun MarcoNodo(
    estado: NodoUiState,
    titulo: String,
    onCerrar: () -> Unit,
    pie: @Composable () -> Unit,
    scroll: ScrollState = rememberScrollState(),
    contenido: @Composable ColumnScope.() -> Unit
) {
    val tenue = Color.White.copy(alpha = 0.7f)
    // En el duelo con jefe el avance se ve en la barra de vida; en la lectura no hay retos que contar
    val mostrarContador = estado.tipo != TIPO_JEFE && estado.retos.isNotEmpty()

    Column(Modifier.fillMaxSize().background(Azul)) {
        // ---------- Cabecera azul ----------
        Column(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(start = 4.dp, end = 17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCerrar) {
                    Icon(Icons.Default.Close, contentDescription = "Salir del nodo", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = "Vidas",
                    tint = tenue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (estado.vidasInfinitas) "∞" else estado.vidas.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = tenue)
                )
            }

            if (mostrarContador) {
                Text(
                    text = "${estado.indice + 1} / ${estado.retos.size}",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp, color = tenue),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (titulo.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 28.sp,
                        lineHeight = 40.sp,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                )
            }
        }

        // ---------- Hoja con el contenido ----------
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(FondoApp)
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(28.dp))
                contenido()
                Spacer(Modifier.height(24.dp))
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
            pie()
        }
    }
}
