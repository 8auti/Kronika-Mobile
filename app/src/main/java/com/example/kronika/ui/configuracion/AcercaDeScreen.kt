package com.example.kronika.ui.configuracion

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kronika.R
import com.example.kronika.ui.progreso.BarraAtras
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.AzulClaro
import com.example.kronika.ui.theme.BordeClaro
import com.example.kronika.ui.theme.FondoApp
import com.example.kronika.ui.theme.Superficie
import com.example.kronika.ui.theme.TextoOscuro
import com.example.kronika.ui.theme.TextoSecundario

// Completar con los datos reales. Las filas cuyo valor esté vacío no se muestran.
private const val URL_SITIO = "https://kronika-web.vercel.app"
private const val URL_TERMINOS = ""        // p. ej. "https://kronika.app/terminos"
private const val URL_PRIVACIDAD = ""      // p. ej. "https://kronika.app/privacidad"
private const val CORREO_SOPORTE = ""      // p. ej. "soporte@kronika.app"


/** Acerca de: logo, nombre, versión y, si están cargados, términos, privacidad y contacto. */
@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    val contexto = LocalContext.current
    val version = remember { versionDeLaApp(contexto) }

    Column(Modifier.fillMaxSize().background(FondoApp)) {
        BarraAtras(titulo = "Acerca de", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.kronos),
                contentDescription = null,
                modifier = Modifier.size(120.dp)
            )
            Text(
                "Kronika",
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp, color = TextoOscuro)
            )
            Text(
                text = if (version.isBlank()) "Versión desconocida" else "Versión $version",
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, color = TextoSecundario)
            )
            Text(
                text = "Aprende historia jugando: completa nodos, gana cartas y mantén tu racha.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, color = TextoSecundario),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            val hayEnlaces = URL_SITIO.isNotBlank() || URL_TERMINOS.isNotBlank() || URL_PRIVACIDAD.isNotBlank() || CORREO_SOPORTE.isNotBlank()
            if (hayEnlaces) {
                Spacer(Modifier.height(8.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Superficie),
                    border = BorderStroke(1.dp, BordeClaro),
                    elevation = CardDefaults.cardElevation(0.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        if (URL_SITIO.isNotBlank()) {
                            FilaEnlace("Sitio web", Icons.Default.Domain) {
                                abrir(contexto, Intent(Intent.ACTION_VIEW, Uri.parse(URL_SITIO)))
                            }
                        }
                        if (URL_TERMINOS.isNotBlank()) {
                            FilaEnlace("Términos y condiciones", Icons.Default.Description) {
                                abrir(contexto, Intent(Intent.ACTION_VIEW, Uri.parse(URL_TERMINOS)))
                            }
                        }
                        if (URL_PRIVACIDAD.isNotBlank()) {
                            FilaEnlace("Política de privacidad", Icons.Default.Lock) {
                                abrir(contexto, Intent(Intent.ACTION_VIEW, Uri.parse(URL_PRIVACIDAD)))
                            }
                        }
                        if (CORREO_SOPORTE.isNotBlank()) {
                            FilaEnlace("Contactar a soporte", Icons.Default.Email) {
                                abrir(contexto, Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CORREO_SOPORTE")))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaEnlace(titulo: String, icono: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icono, contentDescription = null, tint = Azul, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(
            titulo,
            color = TextoOscuro,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextoSecundario)
    }
}

/** Abre el enlace o el correo; si el teléfono no tiene con qué, no hace nada en vez de cerrarse. */
private fun abrir(contexto: android.content.Context, intent: Intent) {
    try {
        contexto.startActivity(intent)
    } catch (e: android.content.ActivityNotFoundException) {
        android.util.Log.w("AcercaDe", "No hay app para abrir ${intent.data}")
    }
}

private fun versionDeLaApp(contexto: android.content.Context): String = try {
    val pm = contexto.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(contexto.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(contexto.packageName, 0)
    }
    info.versionName.orEmpty()
} catch (e: Exception) {
    ""
}
