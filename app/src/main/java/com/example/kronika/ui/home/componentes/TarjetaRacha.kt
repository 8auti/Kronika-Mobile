package com.example.kronika.ui.home.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.TextoSecundario

/**
 * Tarjeta naranja de la racha: llama blanca + días seguidos (`users/{uid}.racha_dias`, 0 si la racha se cortó)
 * y, a la derecha, un botón blanco con una flecha que lleva a la pantalla de la racha.
 */
@Composable
internal fun TarjetaRacha(
    dias: Int,
    nombre: String,
    onVerRachaClick: () -> Unit
) {
    val titulo = buildAnnotatedString {
        append("Racha de ")
        withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
            append(if (dias == 1) "1 día" else "$dias días")
        }
    }
    val mensaje = when {
        dias <= 0 -> "Completá un nodo hoy para empezar"
        nombre.isBlank() -> "¡Seguí así!"
        else -> "¡Seguí así, $nombre!"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Naranja),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_fire),
                contentDescription = null,
                tint = Color.White, // respeta los colores propios del drawable
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                )
                Text(
                    text = mensaje,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, color = Color.White)
                )
            }
            Spacer(Modifier.width(12.dp))
            // Botón blanco con flecha
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .clickable(onClick = onVerRachaClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Ver mi racha",
                    tint = TextoSecundario,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}