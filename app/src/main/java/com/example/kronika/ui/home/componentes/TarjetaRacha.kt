package com.example.kronika.ui.home.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.GrisClaro
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario
import java.util.Calendar

private val LETRAS_SEMANA = listOf("L", "M", "M", "J", "V", "S", "D")

/**
 * Tarjeta de la racha: llama + días seguidos (`users/{uid}.racha_dias`, 0 si la racha se cortó), un mensaje según
 * el estado del día y la fila de la semana (lunes a domingo) con los días practicados marcados.
 *
 * Los días marcados se calculan a partir de la racha y de si ya practicó hoy:
 *  - practicó hoy: los últimos `dias` días hasta hoy;
 *  - todavía no: los últimos `dias` días hasta ayer (la racha sigue viva hasta que termine el día).
 * Toda la tarjeta es tocable (lleva a la pantalla de la racha).
 */
@Composable
internal fun TarjetaRacha(
    dias: Int,
    nombre: String,
    practicoHoy: Boolean,
    onVerRachaClick: () -> Unit
) {
    val titulo = buildAnnotatedString {
        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
            append(if (dias == 1) "1 día" else "$dias días")
        }
        append(" de racha")
    }
    val mensaje = when {
        dias <= 0 -> "Completá un nodo hoy para empezar"
        practicoHoy -> if (nombre.isBlank()) "¡Listo por hoy!" else "¡Listo por hoy, $nombre!"
        else -> "Practicá hoy para no perder tu racha"
    }

    // Posición de hoy en la semana (lunes = 0 ... domingo = 6)
    val hoy = remember { (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) + 5) % 7 }

    Card(
        onClick = onVerRachaClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Superficie),
        elevation = CardDefaults.cardElevation(0.dp),
        border = BorderStroke(1.dp, BordeClaro),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(46.dp).background(Naranja, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_fire),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextoOscuro
                        )
                    )
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, color = TextoSecundario)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LETRAS_SEMANA.forEachIndexed { i, letra ->
                    val desfase = i - hoy   // <0 pasado, 0 hoy, >0 futuro
                    val practicado = dias > 0 && if (practicoHoy) desfase in -(dias - 1)..0 else desfase in -dias..-1
                    DiaSemana(letra = letra, practicado = practicado, esHoy = desfase == 0)
                }
            }
        }
    }
}

@Composable
private fun DiaSemana(letra: String, practicado: Boolean, esHoy: Boolean) {
    val descripcion = buildString {
        append(letra)
        if (esHoy) append(", hoy")
        append(if (practicado) ", practicado" else ", sin practicar")
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics { contentDescription = descripcion }
    ) {
        Text(
            text = letra,
            fontSize = 12.sp,
            fontWeight = if (esHoy) FontWeight.Bold else FontWeight.Medium,
            color = if (esHoy) Naranja else TextoSecundario
        )
        Spacer(Modifier.height(6.dp))
        val base = Modifier.size(32.dp)
        when {
            practicado -> Box(base.background(Naranja, CircleShape), Alignment.Center) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            esHoy -> Box(base.border(2.dp, Naranja, CircleShape))
            else -> Box(base.background(GrisClaro, CircleShape))
        }
    }
}