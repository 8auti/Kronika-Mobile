package com.example.kronika.ui.ranking.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.data.repository.FilaRanking
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

/** Fondo de la fila del usuario actual (azul claro de la referencia). */
internal val FondoFilaYo: Color get() = AzulClaro

@Composable
internal fun FilaItem(fila: FilaRanking, fondo: Color = Color.Transparent, onClick: () -> Unit = {}) {
    val colorPosicion = if (fila.esYo) Azul else TextoSecundario
    val colorNombre = if (fila.esYo) Azul else TextoOscuro
    val colorPuntos = if (fila.esYo) Azul else TextoOscuro

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = "Ver perfil de ${fila.nombre}", onClick = onClick)
            .background(if (fila.esYo) FondoFilaYo else fondo)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${fila.posicion}",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colorPosicion
            ),
            modifier = Modifier.width(32.dp)
        )
        AvatarRanking(fila)
        Spacer(Modifier.width(16.dp))
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = fila.nombre.ifBlank { "Jugador" },
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorNombre
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (fila.esYo) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Vos",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Azul)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        // Puntos en una píldora suave, igual que en el podio pero sin color de medalla
        Text(
            text = "${fila.puntos}p",
            color = colorPuntos,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (fila.esYo) Azul.copy(alpha = 0.15f) else FondoApp)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}

/** Parte de arriba de la hoja donde empieza la lista: esquinas redondeadas que tapan un poco la base del podio. */
@Composable
internal fun BordeHoja() {
    val forma = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    // La hoja mide 80 dp pero el ítem solo ocupa 12 dp de la lista y la hoja sube 10 dp sobre el podio: las filas,
    // que se dibujan encima, tapan el resto, y de la hoja solo se ve el borde de arriba.
    Box(
        Modifier
            .fillMaxWidth()
            .layout { medible, restricciones ->
                val colocable = medible.measure(restricciones.copy(minHeight = 80.dp.roundToPx(), maxHeight = 80.dp.roundToPx()))
                layout(colocable.width, 12.dp.roundToPx()) { colocable.place(0, (-10).dp.roundToPx()) }
            }
            .clip(forma)
            .background(Superficie)
            .border(1.5.dp, BordeClaro, forma)
    )
}

/** Mi propia fila, fija abajo, cuando mi puesto quedó fuera de la pantalla. */
@Composable
internal fun BarraMiPuesto(fila: FilaRanking, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(modifier.fillMaxWidth().background(FondoApp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(BordeClaro))
        FilaItem(fila, onClick = onClick)
    }
}