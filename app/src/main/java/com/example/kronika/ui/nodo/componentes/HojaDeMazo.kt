package com.example.kronika.ui.nodo.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kronika.ui.nodo.CartaEquipada
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoSecundario
import com.example.kronika.ui.theme.elegirModo
import kotlinx.coroutines.launch

private const val COLUMNAS_MAZO = 3

// ============================================================
//  Botón de mazo: va a la izquierda del botón de abajo, durante el duelo
// ============================================================

/**
 * Cuadradito con el ícono de cartas. Abre "Mis cartas".
 * `libres` = cuántas cartas todavía no se usaron (se ve como un numerito); `resaltado` = hay una carta
 * que se puede usar ahora mismo (el borde se pone naranja).
 */
@Composable
internal fun BotonMazo(libres: Int, resaltado: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val forma = RoundedCornerShape(16.dp)
    Box(modifier.size(54.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(forma)
                .background(Superficie)
                .border(1.5.dp, if (resaltado) Naranja else BordeClaro, forma)
                .clickable(role = Role.Button, onClickLabel = "Abrir mis cartas", onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Style,
                contentDescription = "Mis cartas",
                tint = if (resaltado) Naranja else TextoSecundario,
                modifier = Modifier.size(26.dp)
            )
        }
        if (libres > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 5.dp, y = (-5).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Naranja)
                    .border(2.dp, FondoApp, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = libres.toString(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp, color = Color.White)
                )
            }
        }
    }
}

// ============================================================
//  Hoja "Mis cartas"
// ============================================================

/**
 * Las cartas del mazo del duelo. Se toca una para elegirla y el botón de abajo la usa.
 * `motivoNoUsable` explica por qué no se puede usar ahora (null = se puede): por ejemplo, la pregunta
 * no es de opción múltiple o ya se respondió.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaDeMazo(
    mazo: List<CartaEquipada>,
    motivoNoUsable: String?,
    onUsar: (CartaEquipada) -> Unit,
    onCerrar: () -> Unit
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var elegidaId by remember { mutableStateOf<String?>(null) }
    val elegida = mazo.firstOrNull { it.id == elegidaId && it.sePuedeElegir() }

    // Cierra con la animación de bajada y recién después avisa
    fun cerrar() {
        scope.launch { estadoHoja.hide() }.invokeOnCompletion { onCerrar() }
    }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = estadoHoja,
        containerColor = FondoApp,
        tonalElevation = 0.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Mis cartas",
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, color = TextoSecundario),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = ::cerrar) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextoSecundario)
                }
            }
            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                mazo.chunked(COLUMNAS_MAZO).forEach { fila ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        fila.forEach { carta ->
                            CartaDelMazo(
                                carta = carta,
                                seleccionada = carta.id == elegida?.id,
                                modifier = Modifier.weight(1f),
                                onClick = { elegidaId = carta.id }
                            )
                        }
                        // Completa la fila para que las cartas no se estiren
                        repeat(COLUMNAS_MAZO - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            // Aviso: por qué no se puede usar nada ahora (o que ya no quedan cartas)
            val aviso = motivoNoUsable
                ?: if (mazo.none { it.sePuedeElegir() }) "No te quedan cartas por usar" else null
            if (aviso != null) {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = aviso,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(20.dp))
            BotonPildora(
                texto = when {
                    elegida == null -> "Selecciona una carta"
                    motivoNoUsable != null -> "Ahora no se puede usar"
                    else -> "Usar a ${elegida.nombre}"
                },
                habilitado = elegida != null && motivoNoUsable == null,
                onClick = {
                    if (elegida != null) {
                        onUsar(elegida)
                        cerrar()
                    }
                }
            )
        }
    }
}

/** Se puede elegir si todavía no se usó y no es automática. */
private fun CartaEquipada.sePuedeElegir() = !usada && !efecto.pasivo

@Composable
private fun CartaDelMazo(
    carta: CartaEquipada,
    seleccionada: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val elegible = carta.sePuedeElegir()
    val forma = RoundedCornerShape(16.dp)
    // Mismo marco gris que las cartas de "Mis cartas" (más grueso abajo)
    val marco = elegirModo(Color(0xFFE3E6EA), Color(0xFF373D43))

    Column(
        modifier = modifier
            .alpha(if (carta.usada) 0.35f else 1f)
            .selectable(selected = seleccionada, enabled = elegible, role = Role.RadioButton, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(forma)
                .background(marco)
                .border(if (seleccionada) 3.dp else 0.dp, if (seleccionada) Naranja else Color.Transparent, forma)
        ) {
            AsyncImage(
                model = carta.imagenUrl,
                contentDescription = carta.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 3.dp, top = 3.dp, end = 3.dp, bottom = 6.dp)
                    .clip(RoundedCornerShape(13.dp))
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = carta.nombre,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, color = TextoSecundario),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = if (carta.usada) "Ya usada" else carta.efecto.resumen,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (carta.efecto.pasivo && !carta.usada) Naranja else TextoSecundario
            )
        )
    }
}