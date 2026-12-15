package com.example.kronika.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** true mientras el teléfono tenga alguna red con internet. Necesita el permiso ACCESS_NETWORK_STATE. */
@Composable
fun rememberHayConexion(): Boolean {
    val contexto = LocalContext.current.applicationContext
    var hay by remember { mutableStateOf(hayRedAhora(contexto)) }

    DisposableEffect(contexto) {
        val cm = contexto.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        // Puede haber varias redes a la vez (wifi + datos): se está sin conexión solo cuando se pierden todas
        val redes = mutableSetOf<Network>()
        val oyente = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { synchronized(redes) { redes += network; hay = true } }
            override fun onLost(network: Network) { synchronized(redes) { redes -= network; hay = redes.isNotEmpty() } }
        }
        val registrado = runCatching {
            cm?.registerNetworkCallback(
                NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
                oyente
            )
        }.isSuccess
        onDispose { if (registrado) runCatching { cm?.unregisterNetworkCallback(oyente) } }
    }
    return hay
}

private fun hayRedAhora(contexto: Context): Boolean = runCatching {
    val cm = contexto.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    cm.getNetworkCapabilities(cm.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}.getOrDefault(true)   // si no se puede saber, no se molesta al usuario

/** Franja que aparece sola cuando no hay internet y se va cuando vuelve. Sin conexión no ocupa lugar. */
@Composable
fun BannerSinConexion(modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = !rememberHayConexion(),
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(Color(0xFF495057))
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.CloudOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sin conexión · algunas cosas pueden no cargar", color = Color.White, fontSize = 12.sp)
        }
    }
}
