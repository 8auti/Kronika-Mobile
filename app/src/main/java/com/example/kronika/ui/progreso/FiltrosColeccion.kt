package com.example.kronika.ui.progreso

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.cartas.Rareza
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

/** Qué cartas mostrar según las tenga o no el usuario. */
enum class EstadoCarta(val etiqueta: String) {
    TODAS("Todas"), OBTENIDAS("Obtenidas"), FALTAN("Faltan")
}

/** Rareza de una carta del catálogo, con la misma lectura que usa el resto de la app. */
internal fun ItemColeccion.rareza(): Rareza = Rareza.desde(carta.rareza)

/** Aplica los dos filtros. `rareza == null` significa todas las rarezas. */
internal fun List<ItemColeccion>.filtrar(estado: EstadoCarta, rareza: Rareza?): List<ItemColeccion> =
    filter { item ->
        val porEstado = when (estado) {
            EstadoCarta.TODAS -> true
            EstadoCarta.OBTENIDAS -> item.obtenida
            EstadoCarta.FALTAN -> !item.obtenida
        }
        porEstado && (rareza == null || item.rareza() == rareza)
    }

/**
 * Filtros de la colección: arriba "Todas / Obtenidas / Faltan" y abajo una fila de rarezas con cuántas
 * tiene de cada una ("Rara 3/8"). Solo aparecen las rarezas que existen en el catálogo.
 */
@Composable
internal fun FiltrosDeColeccion(
    items: List<ItemColeccion>,
    estado: EstadoCarta,
    rareza: Rareza?,
    onEstado: (EstadoCarta) -> Unit,
    onRareza: (Rareza?) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Estado: control segmentado, se hace a mano como en Configuración
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(GrisClaro).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EstadoCarta.values().toList().forEach { opcion ->
                val activo = opcion == estado
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (activo) Superficie else Color.Transparent)
                        .selectable(selected = activo, role = Role.RadioButton, onClick = { onEstado(opcion) })
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        opcion.etiqueta,
                        color = if (activo) TextoOscuro else TextoSecundario,
                        fontSize = 14.sp,
                        fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Rareza
        val presentes = Rareza.values().toList().filter { r -> items.any { it.rareza() == r } }
        if (presentes.size > 1) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                ChipRareza("Todas", null, rareza == null, Naranja) { onRareza(null) }
                presentes.forEach { r ->
                    Spacer(Modifier.width(8.dp))
                    val delTipo = items.filter { it.rareza() == r }
                    ChipRareza(
                        texto = "${r.etiqueta} ${delTipo.count { it.obtenida }}/${delTipo.size}",
                        rareza = r,
                        activo = rareza == r,
                        color = r.acento
                    ) { onRareza(if (rareza == r) null else r) }
                }
            }
        }
    }
}

@Composable
private fun ChipRareza(texto: String, rareza: Rareza?, activo: Boolean, color: Color, onClick: () -> Unit) {
    val forma = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(forma)
            .background(if (activo) color else Superficie)
            .selectable(selected = activo, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            texto,
            color = if (activo) Color.White else if (rareza == null) TextoSecundario else color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}