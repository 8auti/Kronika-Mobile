package com.example.kronika.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kronika.ui.theme.GrisClaro

/** Barra de progreso reutilizable (progreso entre 0f y 1f). */
@Composable
fun BarraProgreso(
    progreso: Float,
    modifier: Modifier = Modifier,
    colorRelleno: Color = Color(0xFF4F8A5B),
    colorPista: Color = GrisClaro,
    alto: Dp = 12.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(alto)
            .clip(RoundedCornerShape(50))
            .background(colorPista)
    ) {
        Box(
            Modifier
                .fillMaxWidth(progreso.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(colorRelleno)
        )
    }
}