package com.example.kronika.ui.components.insignias

import androidx.compose.ui.graphics.Color
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.Naranja
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.Violeta

/**
 * Colores de cada liga: `fondo` pinta la cabecera y `insignia` la medalla con los puntos.
 * Los ids tienen que coincidir con LIGAS de functions/ranking.js.
 */
enum class LigaUi(val id: String, val nombre: String, val fondo: Color, val insignia: Color) {
    BRONCE("bronce", "Bronce", Naranja, Color(0xFFC97800)),
    PLATA("plata", "Plata", Color(0xFF9AA5B1), Color(0xFF6B7785)),
    ORO("oro", "Oro", Color(0xFFF2C230), Color(0xFFB88A00)),
    PLATINO("platino", "Platino", Azul, Color(0xFF1B6FC2)),
    DIAMANTE("diamante", "Diamante", Violeta, Color(0xFF5424B8));

    companion object {
        fun de(id: String): LigaUi = values().firstOrNull { it.id == id } ?: BRONCE
    }
}