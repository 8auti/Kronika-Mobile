package com.example.kronika.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.kronika.R

/** Fondo del banner para los usuarios Premium (azul con destellos). */
private val BANNER_PREMIUM = R.drawable.ic_banner_premium

/** Fondo del banner para los usuarios sin Premium (amarillo con destellos). */
private val BANNER_GRATIS = R.drawable.ic_banner_gratis

/**
 * Banner de la parte de arriba de una tarjeta de perfil (el propio o el de otro jugador):
 * azul con destellos si el usuario es Premium, amarillo con destellos si no.
 * El alto lo define quien lo usa, con [modifier].
 */
@Composable
fun BannerPerfil(esPremium: Boolean, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(if (esPremium) BANNER_PREMIUM else BANNER_GRATIS),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = modifier
    )
}