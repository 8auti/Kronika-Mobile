package com.example.kronika.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.example.kronika.R

// ============================================================
//  FUENTES VARIABLES
//  Un solo archivo por fuente en res/font/ (ej: nunito_sans.ttf).
//  Los pesos listados en "pesos" son los que se pueden pedir desde la app.
//  Requiere API 26+ para aplicar los pesos.
// ============================================================

@OptIn(ExperimentalTextApi::class)
private fun familiaVariable(
    resId: Int,
    pesos: List<FontWeight> = listOf(
        FontWeight.Light,       // 300
        FontWeight.Normal,      // 400
        FontWeight.Medium,      // 500
        FontWeight.SemiBold,    // 600
        FontWeight.Bold,        // 700
        FontWeight.ExtraBold,   // 800
        FontWeight.Black        // 900
    )
): FontFamily = FontFamily(
    pesos.map { peso ->
        Font(
            resId = resId,
            weight = peso,
            variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight))
        )
    }
)

private val NunitoSans = familiaVariable(R.font.nunito_sans)
private val Baloo2 = familiaVariable(R.font.baloo2)


// Cuerpo y títulos. Hoy usan la misma fuente; para usar tu otra fuente variable
// en los títulos: val FuenteTitulos = familiaVariable(R.font.nombre_de_tu_otra_fuente)
val FuenteCuerpo: FontFamily = NunitoSans
val FuenteTitulos: FontFamily = Baloo2

// ============================================================
//  ESTILOS: fuente + peso de cada nivel de texto.
//  Cambiá el fontWeight de cualquier línea para ajustar la "gordura".
// ============================================================

private val base = Typography()

val KronikaTypography = Typography(
    // Títulos grandes
    displayLarge = base.displayLarge.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.ExtraBold),
    displayMedium = base.displayMedium.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.ExtraBold),
    displaySmall = base.displaySmall.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.Bold),

    // Encabezados de pantalla
    headlineLarge = base.headlineLarge.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.Bold),

    // Títulos de cards, barras superiores, filas
    titleLarge = base.titleLarge.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.Bold),
    titleSmall = base.titleSmall.copy(fontFamily = FuenteTitulos, fontWeight = FontWeight.SemiBold),

    // Texto corrido
    bodyLarge = base.bodyLarge.copy(fontFamily = FuenteCuerpo, fontWeight = FontWeight.Normal),
    bodyMedium = base.bodyMedium.copy(fontFamily = FuenteCuerpo, fontWeight = FontWeight.Normal),
    bodySmall = base.bodySmall.copy(fontFamily = FuenteCuerpo, fontWeight = FontWeight.Normal),

    // Botones, chips, etiquetas
    labelLarge = base.labelLarge.copy(fontFamily = FuenteCuerpo, fontWeight = FontWeight.Bold),
    labelMedium = base.labelMedium.copy(fontFamily = FuenteCuerpo, fontWeight = FontWeight.SemiBold),
    labelSmall = base.labelSmall.copy(fontFamily = FuenteCuerpo, fontWeight = FontWeight.Medium),
)