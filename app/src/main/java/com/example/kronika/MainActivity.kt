package com.example.kronika

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.kronika.core.navigation.AppNavigation
import com.example.kronika.core.preferences.rememberModoOscuro
import com.example.kronika.ui.theme.KronikaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        super.onCreate(savedInstanceState)
        setContent {
            // Sistema / Claro / Oscuro, según lo que el usuario haya elegido en Configuración
            KronikaTheme(modoOscuro = rememberModoOscuro()) {
                AppNavigation()
            }
        }
    }
}