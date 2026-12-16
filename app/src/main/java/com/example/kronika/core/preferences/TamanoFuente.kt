package com.example.kronika.core.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * Tamaño del texto que elige el usuario en Configuración. El factor se MULTIPLICA con el tamaño de
 * fuente del sistema, así que quien ya tiene el texto grande en el teléfono no pierde esa preferencia.
 */
enum class TamanoFuente(val etiqueta: String, val factor: Float) {
    PEQUENO("Pequeño", 0.85f),
    NORMAL("Normal", 1f),
    GRANDE("Grande", 1.15f);

    companion object {
        fun desde(nombre: String?): TamanoFuente = entries.firstOrNull { it.name == nombre } ?: NORMAL
    }
}

/**
 * Envuelve la app (dentro del tema, en MainActivity) para que todo el texto en `sp` use el tamaño elegido.
 * Cambia solo la escala de fuente: las medidas en `dp` no se tocan.
 */
@Composable
fun AplicarTamanoFuente(contenido: @Composable () -> Unit) {
    val tamano by rememberPreferencias().tamanoFuente.collectAsStateWithLifecycle()
    val densidad = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = densidad.density,
            fontScale = (densidad.fontScale * tamano.factor).coerceIn(0.7f, 2f)
        )
    ) { contenido() }
}