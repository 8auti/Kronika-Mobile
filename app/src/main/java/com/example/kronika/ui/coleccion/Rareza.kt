package com.example.kronika.ui.coleccion

import androidx.compose.ui.graphics.Color

/** Rareza de una carta: define los colores del marco y cuánto brilla el holograma. */
enum class Rareza(
    val etiqueta: String,
    val marco: List<Color>,
    val arte: List<Color>,
    val acento: Color,
    val holo: Float          // 0 = sin holograma, 1 = holograma completo
) {
    COMUN(
        "Común",
        listOf(Color(0xFFB8C2CC), Color(0xFF7D8A96)),
        listOf(Color(0xFFF1F4F7), Color(0xFFD9E0E7)),
        Color(0xFF6C757D),
        0f
    ),
    RARA(
        "Rara",
        listOf(Color(0xFF7CC0FF), Color(0xFF2797FF)),
        listOf(Color(0xFFEAF5FF), Color(0xFFB3DAFF)),
        Color(0xFF2797FF),
        0.55f
    ),
    EPICA(
        "Épica",
        listOf(Color(0xFFC590FF), Color(0xFF8A3DFF)),
        listOf(Color(0xFFF3E8FF), Color(0xFFD9BDFF)),
        Color(0xFF8A3DFF),
        0.8f
    ),
    LEGENDARIA(
        "Legendaria",
        listOf(Color(0xFFFFE680), Color(0xFFF5A93C), Color(0xFFB8741A)),
        listOf(Color(0xFFFFF6D6), Color(0xFFFFD98A)),
        Color(0xFFB8741A),
        1f
    );

    companion object {
        /** Acepta "legendaria" y "legendario", "rara"/"raro"; cualquier otra cosa es común. */
        fun desde(texto: String): Rareza {
            val t = texto.lowercase()
            return when {
                "legend" in t -> LEGENDARIA
                "epic" in t -> EPICA
                "rar" in t -> RARA
                else -> COMUN
            }
        }
    }
}