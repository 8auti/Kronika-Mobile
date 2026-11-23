package com.example.kronika.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Asignación de la paleta a los "roles" de Material 3.
// Los componentes (Button, Card, NavigationBar, AlertDialog...) toman estos colores solos.
//
// IMPORTANTE: se definen TAMBIÉN los roles surfaceContainer*, surfaceDim/Bright y surfaceTint.
// Si no, Material usa sus valores por defecto (los tonos lila/rosados) en la barra de
// navegación, los diálogos, los menús y los campos de texto.

private val EsquemaClaro = lightColorScheme(
    primary = Naranja,
    onPrimary = Color.White,
    primaryContainer = NaranjaClaro,
    onPrimaryContainer = TextoOscuro,

    secondary = Azul,
    onSecondary = Color.White,
    secondaryContainer = AzulClaro,
    onSecondaryContainer = TextoOscuro,

    tertiary = Violeta,
    onTertiary = Color.White,
    tertiaryContainer = VioletaClaro,
    onTertiaryContainer = TextoOscuro,

    background = FondoApp,
    onBackground = TextoOscuro,

    surface = Superficie,
    onSurface = TextoOscuro,
    surfaceVariant = GrisClaro,
    onSurfaceVariant = TextoSecundario,
    surfaceTint = Color.Transparent,          // sin velo de color al elevar una card

    surfaceDim = GrisClaro,
    surfaceBright = Superficie,
    surfaceContainerLowest = Superficie,
    surfaceContainerLow = FondoApp,
    surfaceContainer = Superficie,            // barra de navegación
    surfaceContainerHigh = Superficie,        // diálogos y menús
    surfaceContainerHighest = GrisClaro,      // campos de texto rellenos

    outline = BordeClaro,
    outlineVariant = BordeClaro,

    inverseSurface = TextoOscuro,
    inverseOnSurface = FondoApp,
    inversePrimary = NaranjaClaro,
    scrim = Color.Black,

    error = Rojo,
    onError = Color.White,
    errorContainer = RojoClaro,
    onErrorContainer = Rojo
)

// Modo oscuro con los colores de Figma. Todavía NO está activado (ver KronikaTheme).
private val EsquemaOscuro = darkColorScheme(
    primary = Naranja,
    onPrimary = Color.White,
    primaryContainer = NaranjaClaro,
    onPrimaryContainer = TextoOscuro,

    secondary = Azul,
    onSecondary = Color.White,
    secondaryContainer = AzulClaro,
    onSecondaryContainer = TextoOscuro,

    tertiary = Violeta,
    onTertiary = Color.White,
    tertiaryContainer = VioletaClaro,
    onTertiaryContainer = TextoOscuro,

    background = FondoAppOscuro,
    onBackground = TextoSobreOscuro,

    surface = SuperficieOscura,
    onSurface = TextoSobreOscuro,
    surfaceVariant = BordeOscuro,
    onSurfaceVariant = TextoSecundarioSobreOscuro,
    surfaceTint = Color.Transparent,

    surfaceDim = FondoAppOscuro,
    surfaceBright = BordeOscuro,
    surfaceContainerLowest = FondoAppOscuro,
    surfaceContainerLow = FondoAppOscuro,
    surfaceContainer = SuperficieOscura,
    surfaceContainerHigh = SuperficieOscura,
    surfaceContainerHighest = BordeOscuro,

    outline = BordeOscuro,
    outlineVariant = BordeOscuro,

    inverseSurface = FondoApp,
    inverseOnSurface = TextoOscuro,
    inversePrimary = Naranja,
    scrim = Color.Black,

    error = Rojo,
    onError = Color.White,
    errorContainer = RojoClaro,
    onErrorContainer = Rojo
)

private val KronikaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

/**
 * Tema de la app. Pinta el fondo de toda la ventana con el color de la app (FondoApp),
 * así ninguna pantalla muestra el fondo por defecto de Material.
 *
 * `modoOscuro` está apagado a propósito: las pantallas todavía usan colores fijos (cards
 * blancas, etc.) y se verían mal. Cuando todas lean sus colores de MaterialTheme.colorScheme,
 * se puede pasar `isSystemInDarkTheme()`.
 */
@Composable
fun KronikaTheme(
    modoOscuro: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
        typography = KronikaTypography,
        shapes = KronikaShapes
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            content = content
        )
    }
}
