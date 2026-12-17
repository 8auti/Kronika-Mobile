package com.example.kronika.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.kronika.core.preferences.OnboardingPreferencias
import com.example.kronika.data.repository.AuthRepository
import com.example.kronika.ui.onboarding.OnboardingScreen
import com.example.kronika.ui.premium.LocalAbrirPremium
import com.example.kronika.ui.premium.PremiumScreen
import com.google.firebase.auth.FirebaseAuth
import com.example.kronika.ui.auth.LoginScreen
import com.example.kronika.ui.auth.RecuperarContrasenaScreen
import com.example.kronika.ui.auth.RegistroScreen
import com.example.kronika.ui.components.BannerSinConexion
import com.example.kronika.ui.aulas.AulaScreen
import com.example.kronika.ui.aulas.AulasScreen
import com.example.kronika.ui.aulas.MensajesScreen
import com.example.kronika.ui.progreso.MisCartasScreen
import com.example.kronika.ui.progreso.MisLogrosScreen
import com.example.kronika.ui.progreso.ProgresoScreen
import com.example.kronika.ui.home.HomeScreen
import com.example.kronika.ui.home.TodosLosCursosScreen
import com.example.kronika.ui.inicio.InicioScreen
import com.example.kronika.core.session.SesionViewModel
import com.example.kronika.ui.nodo.NodoActivity
import com.example.kronika.ui.perfil.EditarPerfilScreen
import com.example.kronika.ui.perfil.OpcionPerfil
import com.example.kronika.ui.perfil.PerfilScreen
import com.example.kronika.ui.ranking.AscensoLigaScreen
import com.example.kronika.ui.components.insignias.LigaUi
import com.example.kronika.ui.ranking.RankingScreen
import androidx.compose.ui.graphics.Color
import com.example.kronika.ui.configuracion.AcercaDeScreen
import com.example.kronika.ui.configuracion.ConfiguracionScreen
import com.example.kronika.ui.curso.CursoScreen
import com.example.kronika.ui.racha.RachaScreen
import com.example.kronika.ui.institucion.UnirseInstitucionScreen
import com.example.kronika.ui.theme.Azul
import com.example.kronika.ui.theme.TextoSecundario

private data class TabItem(
    val ruta: String,
    val etiqueta: String,
    val icono: ImageVector,
    /** Otras rutas en las que esta pestaña debe verse seleccionada. */
    val tambienActivoEn: Set<String> = emptySet()
)

/** Pestañas del usuario común. */
private val tabsUsuario = listOf(
    TabItem(Rutas.HOME, "Inicio", Icons.Default.Home, setOf(Rutas.CURSO)),
    TabItem(Rutas.RANKING, "Ranking", Icons.Default.Star),
    TabItem(Rutas.PROGRESO, "Progreso", Icons.Default.EmojiEvents),
    TabItem(Rutas.PERFIL, "Perfil", Icons.Default.Person)
)

/** Pestañas del alumno institucional: sus aulas (y los cursos de cada aula) y el perfil. */
private val tabsAlumno = listOf(
    TabItem(Rutas.AULAS, "Aulas", Icons.Default.School, setOf(Rutas.AULA, Rutas.CURSO, Rutas.MENSAJES)),
    TabItem(Rutas.PERFIL, "Perfil", Icons.Default.Person)
)

/** La barra se muestra solo en las rutas que pertenecen a alguna pestaña. */
private fun rutasDeBarra(tabs: List<TabItem>): Set<String> =
    tabs.flatMap { setOf(it.ruta) + it.tambienActivoEn }.toSet()

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val authRepo = remember { AuthRepository() }
    val contexto = LocalContext.current
    fun uidActual() = FirebaseAuth.getInstance().currentUser?.uid
    // La introducción se muestra una sola vez por cuenta, antes de entrar a la app
    fun destinoDeEntrada() =
        if (OnboardingPreferencias.visto(contexto, uidActual())) Rutas.INICIO else Rutas.ONBOARDING
    val inicio = if (authRepo.haySesion) destinoDeEntrada() else Rutas.LOGIN

    // El rol decide qué pestañas se ven: el alumno solo trabaja dentro de sus aulas
    val sesion: SesionViewModel = viewModel()
    val rol by sesion.rol.collectAsStateWithLifecycle()
    val requiereInstitucion by sesion.requiereInstitucion.collectAsStateWithLifecycle()
    val esAlumno = rol == "alumno"
    val tabs = if (esAlumno) tabsAlumno else tabsUsuario
    val rutasConBarra = remember(tabs) { rutasDeBarra(tabs) }
    val raiz = if (esAlumno) Rutas.AULAS else Rutas.HOME

    val cerrarSesion: () -> Unit = {
        authRepo.cerrarSesion()
        nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
    }

    // Tras eliminar la cuenta la sesión ya está cerrada: solo queda volver al login
    val cuentaEliminada: () -> Unit = {
        nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } }
    }

    val entradaActual by nav.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    LaunchedEffect(requiereInstitucion, rutaActual) {
        when {
            requiereInstitucion == true && rutaActual != null &&
                    rutaActual != Rutas.UNIRSE_INSTITUCION && rutaActual != Rutas.LOGIN && rutaActual != Rutas.REGISTRO ->
                nav.navigate(Rutas.UNIRSE_INSTITUCION) {
                    popUpTo(nav.graph.id) { inclusive = true }
                    launchSingleTop = true
                }
            // Ya se unió: vuelve al arranque, que lo manda a sus aulas
            requiereInstitucion == false && rutaActual == Rutas.UNIRSE_INSTITUCION ->
                nav.navigate(Rutas.INICIO) { popUpTo(nav.graph.id) { inclusive = true } }
        }
    }


    Scaffold(
        // Cada pantalla interna maneja sus propios insets (barra de estado, etc.)
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column {
                // Aviso de "sin conexión": se ve sobre la barra inferior (o sobre el borde si no hay barra)
                BannerSinConexion(
                    modifier = if (rutaActual in rutasConBarra) Modifier else Modifier.navigationBarsPadding()
                )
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
                                            popUpTo(raiz)
                                            launchSingleTop = true
                                        }
                                    }
                                },
                                icon = { Icon(tab.icono, contentDescription = tab.etiqueta) },
                                label = { Text(tab.etiqueta) },
                                // Sin "píldora" de fondo: la pestaña activa se marca con el color azul
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Azul,
                                    selectedTextColor = Azul,
                                    unselectedIconColor = TextoSecundario,
                                    unselectedTextColor = TextoSecundario,
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        // Cualquier pantalla puede ofrecer Premium con LocalAbrirPremium, sin recibir lambdas de navegación
        CompositionLocalProvider(LocalAbrirPremium provides { nav.navigate(Rutas.PREMIUM) { launchSingleTop = true } }) {
            NavHost(
                navController = nav,
                startDestination = inicio,
                modifier = Modifier.padding(innerPadding)
            ) {

                composable(Rutas.LOGIN) {
                    LoginScreen(
                        onLoginExitoso = {
                            nav.navigate(destinoDeEntrada()) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                        },
                        onIrARegistro = { nav.navigate(Rutas.REGISTRO) },
                        onOlvideContrasena = { nav.navigate(Rutas.RECUPERAR) }
                    )
                }

                // Recuperar contraseña: manda el correo de Firebase y vuelve al login
                composable(Rutas.RECUPERAR) {
                    RecuperarContrasenaScreen(onVolver = { nav.popBackStack() })
                }

                composable(Rutas.REGISTRO) {
                    RegistroScreen(
                        onRegistroExitoso = {
                            nav.navigate(destinoDeEntrada()) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                        },
                        onVolver = { nav.popBackStack() }
                    )
                }

                composable(Rutas.ONBOARDING) {
                    OnboardingScreen(
                        onTerminar = {
                            OnboardingPreferencias.marcarVisto(contexto, uidActual())
                            nav.navigate(Rutas.INICIO) { popUpTo(Rutas.ONBOARDING) { inclusive = true } }
                        }
                    )
                }

                composable(Rutas.INICIO) {
                    InicioScreen(
                        rol = rol,
                        onAlumno = {
                            nav.navigate(Rutas.AULAS) { popUpTo(Rutas.INICIO) { inclusive = true } }
                        },
                        onUsuario = {
                            nav.navigate(Rutas.HOME) { popUpTo(Rutas.INICIO) { inclusive = true } }
                        },
                        onCerrarSesion = cerrarSesion
                    )
                }

                // ----- Versión institucional (alumno) -----
                composable(Rutas.AULAS) {
                    AulasScreen(
                        onAulaClick = { aulaId, nombre -> nav.navigate(Rutas.aula(aulaId, nombre)) }
                    )
                }

                composable(
                    route = Rutas.AULA,
                    arguments = listOf(
                        navArgument("aulaId") { type = NavType.StringType },
                        navArgument("aulaNombre") { type = NavType.StringType }
                    )
                ) { entrada ->
                    val aulaId = entrada.arguments?.getString("aulaId").orEmpty()
                    val aulaNombre = entrada.arguments?.getString("aulaNombre").orEmpty()
                    AulaScreen(
                        onBack = { nav.popBackStack() },
                        // El camino de nodos es el mismo que el del contenido general
                        onCursoClick = { curso -> nav.navigate(Rutas.curso(curso.id, curso.titulo)) },
                        onMensajesClick = { nav.navigate(Rutas.mensajes(aulaId, aulaNombre)) }
                    )
                }

                composable(
                    route = Rutas.MENSAJES,
                    arguments = listOf(
                        navArgument("aulaId") { type = NavType.StringType },
                        navArgument("aulaNombre") { type = NavType.StringType }
                    )
                ) {
                    MensajesScreen(onBack = { nav.popBackStack() })
                }

                composable(Rutas.HOME) {
                    HomeScreen(
                        onCursoClick = { curso ->
                            nav.navigate(Rutas.curso(curso.id, curso.titulo))
                        },
                        onVerRachaClick = { nav.navigate(Rutas.RACHA) },
                        onVerTodosClick = { nav.navigate(Rutas.TODOS_LOS_CURSOS) { launchSingleTop = true } },
                        onAjustesClick = { nav.navigate(Rutas.CONFIGURACION) { launchSingleTop = true } }
                    )
                }

                // Todos los cursos: sin barra inferior. Atrás vuelve a Inicio o a Progreso, según desde dónde se abrió.
                composable(Rutas.TODOS_LOS_CURSOS) {
                    TodosLosCursosScreen(
                        onBack = { nav.popBackStack() },
                        onCursoClick = { curso -> nav.navigate(Rutas.curso(curso.id, curso.titulo)) }
                    )
                }

                // Mi Racha: cuelga de la pestaña Inicio. "Completar nodo diario" abre directamente el próximo
                // nodo del último curso jugado (o el camino del curso si ya no queda ninguno jugable).
                composable(Rutas.RACHA) {
                    RachaScreen(
                        onVolverClick = { nav.popBackStack() },
                        onCompletarNodoClick = { destino ->
                            if (destino.nodoId != null) nav.navigate(Rutas.nodo(destino.cursoId, destino.nodoId))
                            else nav.navigate(Rutas.curso(destino.cursoId, destino.cursoNombre))
                        }
                    )
                }

                composable(Rutas.RANKING) {
                    RankingScreen(
                        onBack = { nav.popBackStack() },
                        onAscenso = { liga -> nav.navigate(Rutas.ascensoLiga(liga.id)) }
                    )
                }

                // Felicitación por subir de liga: no pertenece a ninguna pestaña, así que la barra se oculta sola.
                // "Ver Liga" (o atrás) vuelve al ranking, que ya muestra la liga nueva.
                composable(
                    route = Rutas.ASCENSO_LIGA,
                    arguments = listOf(navArgument("ligaId") { type = NavType.StringType })
                ) { entrada ->
                    val ligaId = entrada.arguments?.getString("ligaId").orEmpty()
                    AscensoLigaScreen(
                        liga = LigaUi.de(ligaId),
                        onVerLigaClick = { nav.popBackStack() }
                    )
                }
                composable(Rutas.PROGRESO) {
                    ProgresoScreen(
                        onCursoClick = { curso -> nav.navigate(Rutas.curso(curso.id, curso.titulo)) },
                        onVerCursos = { nav.navigate(Rutas.TODOS_LOS_CURSOS) { launchSingleTop = true } },
                        onVerCartas = { nav.navigate(Rutas.PROGRESO_CARTAS) },
                        onVerLogros = { nav.navigate(Rutas.PROGRESO_LOGROS) },
                        onAjustesClick = { nav.navigate(Rutas.CONFIGURACION) { launchSingleTop = true } }
                    )
                }
                composable(Rutas.PROGRESO_CARTAS) {
                    MisCartasScreen(onBack = { nav.popBackStack() })
                }
                composable(Rutas.PROGRESO_LOGROS) {
                    MisLogrosScreen(onBack = { nav.popBackStack() })
                }
                composable(Rutas.PERFIL) {
                    PerfilScreen(
                        onCerrarSesion = cerrarSesion,
                        onOpcion = { opcion ->
                            when (opcion) {
                                // La configuración es para todos los roles
                                OpcionPerfil.CONFIGURACION ->
                                    nav.navigate(Rutas.CONFIGURACION) { launchSingleTop = true }
                                OpcionPerfil.PROGRESO ->
                                    if (esAlumno) nav.navigate(Rutas.AULAS) { popUpTo(raiz); launchSingleTop = true }
                                    else nav.navigate(Rutas.PROGRESO) { popUpTo(raiz); launchSingleTop = true }
                                OpcionPerfil.INSIGNIAS -> if (!esAlumno) nav.navigate(Rutas.PROGRESO_LOGROS)
                                // El lápiz de la foto y "Información personal" abren la misma pantalla de edición
                                OpcionPerfil.EDITAR, OpcionPerfil.INFO_PERSONAL ->
                                    nav.navigate(Rutas.EDITAR_PERFIL) { launchSingleTop = true }
                            }
                        }
                    )
                }

                // Editar perfil: sin barra inferior. Atrás vuelve al perfil.
                composable(Rutas.EDITAR_PERFIL) {
                    EditarPerfilScreen(onBack = { nav.popBackStack() })
                }

                // Configuración: sin barra inferior (no pertenece a ninguna pestaña). Atrás vuelve a donde se abrió.
                composable(Rutas.CONFIGURACION) {
                    ConfiguracionScreen(
                        onBack = { nav.popBackStack() },
                        onAcercaDe = { nav.navigate(Rutas.ACERCA_DE) { launchSingleTop = true } },
                        onPremium = { nav.navigate(Rutas.PREMIUM) { launchSingleTop = true } },
                        onCuentaEliminada = cuentaEliminada
                    )
                }
                // Premium: sin barra inferior. Atrás vuelve a donde se abrió.
                composable(Rutas.PREMIUM) {
                    PremiumScreen(onBack = { nav.popBackStack() })
                }
                composable(Rutas.ACERCA_DE) {
                    AcercaDeScreen(onBack = { nav.popBackStack() })
                }

                // Camino de nodos de un curso (CursoActivity)
                composable(
                    route = Rutas.CURSO,
                    arguments = listOf(
                        navArgument("cursoId") { type = NavType.StringType },
                        navArgument("cursoNombre") { type = NavType.StringType }
                    )
                ) { entrada ->
                    val cursoId = entrada.arguments?.getString("cursoId").orEmpty()
                    CursoScreen(
                        onBack = { nav.popBackStack() },
                        onNodoClick = { nodo -> nav.navigate(Rutas.nodo(cursoId, nodo.id)) }
                    )
                }

                // Retos de un nodo: no pertenece a ninguna pestaña, así que la barra inferior se oculta sola
                composable(
                    route = Rutas.NODO,
                    arguments = listOf(
                        navArgument("cursoId") { type = NavType.StringType },
                        navArgument("nodoId") { type = NavType.StringType }
                    )
                ) {
                    NodoActivity(onSalir = { nav.popBackStack() })
                }

                composable(Rutas.UNIRSE_INSTITUCION) {
                    UnirseInstitucionScreen(onCerrarSesion = cerrarSesion)
                }
            }
        }
    }
}