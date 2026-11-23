package com.example.kronika.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================
//  PALETA DE KRONIKA — mismos valores que en Figma.
//  Cambiá los valores acá y se actualiza toda la app.
//  Las pantallas importan estos nombres: no escriban Color(0x...) a mano.
// ============================================================

// ---- Marca ----
val Naranja = Color(0xFFF5A93C)          // Figma: Primary — botones principales, nodo actual
val NaranjaClaro = Color(0xFFFFE6B5)     // Figma: Primary-Light
val Azul = Color(0xFF2797FF)             // Figma: Blue — unidades, etiquetas, nodos completados
val AzulClaro = Color(0xFFB3DAFF)        // Figma: Blue-Light
val Violeta = Color(0xFF7A3FF7)          // Figma: Purple
val VioletaClaro = Color(0xFFCCB4FF)     // Figma: Purple-Light

// ---- Estados ----
val Verde = Color(0xFF2D912D)            // Figma: Green — progreso, correcto
val VerdeClaro = Color(0xFFCEEFCE)       // Figma: Green-Light
val Rojo = Color(0xFFB5282D)             // Figma: Red — vidas, incorrecto
val RojoClaro = Color(0xFFFBCDCF)        // Figma: Red-Light

// ---- Texto (modo claro) ----
val TextoOscuro = Color(0xFF212529)      // Figma: text-light-primary
val TextoSecundario = Color(0xFF6C757D)  // Figma: text-light-secondary
val TextoDeshabilitado = Color(0xFFADB5BD)

// ---- Fondos y bordes (modo claro) ----
val FondoApp = Color(0xFFF8F9FA)         // Figma: bg-light (White) — fondo de todas las pantallas
val Superficie = Color(0xFFFFFFFF)       // Figma: card-light — cards
val BordeClaro = Color(0xFFDEE2E6)       // Figma: border-light — bordes de cards
val GrisClaro = Color(0xFFDEE2E6)        // Figma: White-Light — pistas de barras, botón deshabilitado, estrellas vacías
val GrisPista = GrisClaro                // nombre anterior, se mantiene para no romper otras pantallas

// ---- Modo oscuro (ya definido en Figma; todavía no está activado en la app) ----
val FondoAppOscuro = Color(0xFF212529)   // Figma: bg-dark
val SuperficieOscura = Color(0xFF2B3035) // Figma: card-dark
val BordeOscuro = Color(0xFF373D43)      // Figma: border-dark
val TextoSobreOscuro = Color(0xFFF8F9FA)             // Figma: text-dark-primary
val TextoSecundarioSobreOscuro = Color(0xFFADB5BD)   // Figma: text-dark-secondary

// ---- Colores puntuales (de la cabecera anterior) ----
val AmarilloCabecera = NaranjaClaro
val BordeCabecera = Color(0xFFF8D675)    // no existe en Figma: se mantiene hasta rediseñar esa cabecera
