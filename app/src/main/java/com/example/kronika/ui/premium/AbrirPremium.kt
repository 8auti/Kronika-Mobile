package com.example.kronika.ui.premium

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Acción "abrir la pantalla de Premium". AppNavigation la provee para todo el NavHost, así cualquier
 * pantalla (la hoja de vidas, "sin vidas", etc.) puede ofrecer Premium sin recibir lambdas de navegación.
 * Vale null fuera de la navegación (previews).
 */
val LocalAbrirPremium = staticCompositionLocalOf<(() -> Unit)?> { null }
