package com.example.kronika

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.kronika.core.navigation.AppNavigation
import com.example.kronika.core.preferences.rememberModoOscuro
import com.example.kronika.ui.theme.KronikaTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.kronika.core.preferences.AplicarTamanoFuente

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        var listo = false
        splash.setKeepOnScreenCondition { !listo }
        Handler(Looper.getMainLooper()).postDelayed({ listo = true }, 900)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        super.onCreate(savedInstanceState)
        setContent {
            // Sistema / Claro / Oscuro, según lo que el usuario haya elegido en Configuración
            KronikaTheme(modoOscuro = rememberModoOscuro()){
                AplicarTamanoFuente {
                    AppNavigation()
                }
            }
        }
    }
}