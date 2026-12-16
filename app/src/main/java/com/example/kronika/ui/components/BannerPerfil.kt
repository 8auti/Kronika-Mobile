package com.example.kronika.ui.components

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.kronika.R

private val BANNER_PREMIUM = R.drawable.ic_banner_premium

private val BANNER_GRATIS = R.drawable.ic_banner_gratis

private val BANNER_INSTITUCIONAL = R.drawable.ic_banner_institucional

@Composable
fun BannerPerfil(
    esPremium: Boolean,
    modifier: Modifier = Modifier,
    esAlumno: Boolean = false
) {
    val fondo = when {
        esAlumno -> BANNER_INSTITUCIONAL
        esPremium -> BANNER_PREMIUM
        else -> BANNER_GRATIS
    }
    Image(
        painter = painterResource(fondo),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = Alignment.TopCenter,
        modifier = modifier
    )
}