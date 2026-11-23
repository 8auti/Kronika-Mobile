package com.example.kronika.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.TextoSecundario

@Composable
fun EncabezadoSeccion(
    titulo: String,
    modifier: Modifier = Modifier,
    onVerTodos: (() -> Unit)? = null   // null = sin link (ej. "Continuar Aprendiendo")
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = titulo,
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, color = TextoSecundario),
            modifier = Modifier.weight(1f)
        )
        if (onVerTodos != null) {
            Text(
                text = "Ver Todos →",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, color = Naranja),
                modifier = Modifier.clickable(onClick = onVerTodos).padding(vertical = 8.dp)
            )
        }
    }
}