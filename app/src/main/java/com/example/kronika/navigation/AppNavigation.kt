package com.example.kronika

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.kronika.data.repository.AuthRepository
import com.example.kronika.ui.auth.LoginScreen
import com.example.kronika.ui.auth.RegistroScreen
import com.example.kronika.ui.components.PantallaPendiente
import com.example.kronika.ui.home.HomeScreen
import com.example.kronika.ui.leccion.LeccionScreen
import com.example.kronika.ui.curso.LeccionesScreen
import com.example.kronika.ui.perfil.PerfilScreen

/** Todas las rutas de la app en un solo lugar (evita errores de tipeo). */
object Rutas {
    const val LOGIN = "login"
    const val REGISTRO = "registro"

    // Pestañas de la barra inferior
    const val HOME = "home"
    const val RANKING = "ranking"
    const val COLECCION = "coleccion"
    const val PERFIL = "perfil"

    // Dentro de la pestaña Inicio
    const val LECCIONES = "lecciones/{cursoId}/{cursoNombre}"

    // Futura pantalla de preguntas: NO está en ninguna pestaña, así que la barra se oculta sola
    const val LECCION = "leccion/{leccionId}"

    fun lecciones(cursoId: String, nombre: String) = "lecciones/$cursoId/${Uri.encode(nombre)}"
    fun leccion(leccionId: String) = "leccion/$leccionId"
}

private data class TabItem(
    val ruta: String,
    val etiqueta: String,
    val icono: ImageVector,
    /** Otras rutas en las que esta pestaña debe verse seleccionada. */
    val tambienActivoEn: Set<String> = emptySet()
)

private val tabs = listOf(
    TabItem(Rutas.HOME, "Inicio", Icons.Default.Home, setOf(Rutas.LECCIONES)),
    TabItem(Rutas.RANKING, "Ranking", Icons.Default.Star),
    TabItem(Rutas.COLECCION, "Colección", Icons.Default.Favorite),
    TabItem(Rutas.PERFIL, "Perfil", Icons.Default.Person)
)

/** La barra se muestra solo en las rutas que pertenecen a alguna pestaña. */
private val rutasConBarra: Set<String> =
    tabs.flatMap { setOf(it.ruta) + it.tambienActivoEn }.toSet()

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val authRepo = remember { AuthRepository() }
    val inicio = if (authRepo.haySesion) Rutas.HOME else Rutas.LOGIN

    val cerrarSesion: () -> Unit = {
        authRepo.cerrarSesion()
        nav.navigate(Rutas.LOGIN) { popUpTo(Rutas.HOME) { inclusive = true } }
    }

    val entradaActual by nav.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    Scaffold(
        // Cada pantalla interna maneja sus propios insets (barra de estado, etc.)
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = rutaActual in rutasConBarra,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val seleccionado =
                            rutaActual == tab.ruta || rutaActual in tab.tambienActivoEn
                        NavigationBarItem(
                            selected = seleccionado,
                            onClick = {
                                if (seleccionado) {
                                    // Tocar la pestaña actual desde una pantalla interna vuelve a su raíz
                                    if (rutaActual != tab.ruta) {
                                        nav.popBackStack(tab.ruta, inclusive = false)
                                    }
                                } else {
                                    nav.navigate(tab.ruta) {
                                        popUpTo(Rutas.HOME)
                                        launchSingleTop = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icono, contentDescription = tab.etiqueta) },
                            label = { Text(tab.etiqueta) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = nav,
            startDestination = inicio,
            modifier = Modifier.padding(innerPadding)
        ) {

            composable(Rutas.LOGIN) {
                LoginScreen(
                    onLoginExitoso = {
                        nav.navigate(Rutas.HOME) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    onIrARegistro = { nav.navigate(Rutas.REGISTRO) }
                )
            }

            composable(Rutas.REGISTRO) {
                RegistroScreen(
                    onRegistroExitoso = {
                        nav.navigate(Rutas.HOME) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                    },
                    onVolver = { nav.popBackStack() }
                )
            }

            composable(Rutas.HOME) {
                HomeScreen(
                    onCursoClick = { curso ->
                        nav.navigate(Rutas.lecciones(curso.id, curso.nombre))
                    },
                )
            }

            composable(Rutas.RANKING) { PantallaPendiente("Ranking") }
            composable(Rutas.COLECCION) { PantallaPendiente("Colección") }
            composable(Rutas.PERFIL) {
                PerfilScreen(
                    onCerrarSesion = cerrarSesion,
                    onOpcion = { /* TODO: navegar a edición, progreso, insignias, configuración */ }
                )
            }

            composable(
                route = Rutas.LECCIONES,
                arguments = listOf(
                    navArgument("cursoId") { type = NavType.StringType },
                    navArgument("cursoNombre") { type = NavType.StringType }
                )
            ) {
                LeccionesScreen(
                    onBack = { nav.popBackStack() },
                    onLeccionClick = { leccion -> nav.navigate(Rutas.leccion(leccion.id)) }
                )
            }

            // Pantalla de preguntas: no pertenece a ninguna pestaña, así que la barra inferior se oculta sola
            composable(
                route = Rutas.LECCION,
                arguments = listOf(navArgument("leccionId") { type = NavType.StringType })
            ) {
                LeccionScreen(onSalir = { nav.popBackStack() })
            }
        }
    }
}