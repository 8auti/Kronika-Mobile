package com.example.kronika.ui.nodo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.kronika.core.feedback.Sonido
import com.example.kronika.core.feedback.rememberEfectosDeSonido
import com.example.kronika.core.feedback.rememberVibracion
import com.example.kronika.ui.nodo.componentes.BarraJefe
import com.example.kronika.ui.nodo.componentes.EfectoDeCarta
import com.example.kronika.ui.nodo.componentes.EscudoOtraChance
import com.example.kronika.ui.nodo.componentes.MarcoNodo
import com.example.kronika.ui.nodo.componentes.TextoAyuda
import com.example.kronika.ui.nodo.componentes.Mensaje
import com.example.kronika.ui.nodo.componentes.PanelInferior
import com.example.kronika.ui.cartas.CartaDesbloqueadaScreen
import com.example.kronika.ui.cartas.Rareza
import com.example.kronika.core.preferences.rememberReducirAnimaciones
import com.example.kronika.ui.nodo.componentes.AnimacionUsoCarta
import com.example.kronika.ui.nodo.componentes.HojaDeMazo
//import com.example.com.company.com.company.kronika.core.vibracion.rememberVibracion
import com.example.kronika.ui.nodo.componentes.PantallaFin
import com.example.kronika.ui.nodo.componentes.SelectorDeMazo
import com.example.kronika.ui.nodo.tipos.Lectura
import com.example.kronika.ui.nodo.tipos.PreguntaEmparejar
import com.example.kronika.ui.nodo.tipos.PreguntaMultipleChoice
import com.example.kronika.ui.nodo.tipos.PreguntaOrdenar
import com.example.kronika.ui.theme.Rojo
import com.example.kronika.ui.theme.FondoApp


@Composable
fun NodoActivity(
    onSalir: () -> Unit,
    vm: NodoViewModel = viewModel()
) {
    val estado = vm.estado.collectAsStateWithLifecycle().value

    // Efectos de sonido: el ViewModel avisa cuándo, la pantalla los reproduce
    val efectos = rememberEfectosDeSonido()
    val vibracion = rememberVibracion()
    val reducirAnimaciones = rememberReducirAnimaciones()
    // Cada evento del juego suena y vibra (la vibración se apaga sola si el usuario la desactivó)
    LaunchedEffect(vm, efectos, vibracion) {
        vm.sonidos.collect {
            efectos.reproducir(it)
            vibracion.vibrar(it)
        }
    }
    var confirmarSalida by rememberSaveable { mutableStateOf(false) }
    var viendoCartas by rememberSaveable { mutableStateOf(false) }   // ya pasó a la pantalla de cartas ganadas

    // Escudo de "Otra chance": cada vez que se gasta una, el ViewModel avisa y se reinicia la animación
    var escudo by remember { mutableIntStateOf(0) }
    var mostrarEscudo by remember { mutableStateOf(false) }
    LaunchedEffect(vm) {
        vm.otraChance.collect {
            escudo++
            mostrarEscudo = true
        }
    }

    // Animación de la carta usada (Descarte, 50/50, Visión): cada vez que se aplica una, el ViewModel avisa
    var efectoCarta by remember { mutableStateOf<EfectoCarta?>(null) }
    var contadorEfecto by remember { mutableIntStateOf(0) }
    LaunchedEffect(vm) {
        vm.efectoCarta.collect {
            contadorEfecto++
            efectoCarta = it
        }
    }

    val enJuego = !estado.cargando && estado.error == null &&
            estado.fin == null && estado.hayContenido

    // El botón "atrás" del sistema también pide confirmación mientras se juega
    BackHandler(enabled = enJuego) { confirmarSalida = true }

    // Mientras se guarda el progreso, "atrás" no hace nada (evita perder el guardado)
    BackHandler(enabled = estado.fin != null && estado.guardando) { }

    Box(Modifier.fillMaxSize().background(FondoApp)) {
        when {
            estado.cargando ->
                CircularProgressIndicator(Modifier.align(Alignment.Center))

            estado.error != null ->
                Mensaje(estado.error, onReintentar = vm::cargar, onSalir = onSalir)

            estado.fin != null -> {
                // Si al completar el nodo ganó cartas (por ejemplo, al vencer a un jefe), se muestran
                // antes de salir: "¡Derrotaste a…!" -> carta desbloqueada -> salir.
                val cartasNuevas = estado.resultado?.cartasNuevas.orEmpty()
                if (viendoCartas && cartasNuevas.isNotEmpty()) {
                    CartaDesbloqueadaScreen(
                        cartas = cartasNuevas,
                        onContinuar = onSalir,
                        // Cada carta que aparece suena (y vibra) según su rareza
                        onRevelada = { rareza ->
                            val sonido = when (rareza) {
                                Rareza.COMUN -> Sonido.REVELA_COMUN
                                Rareza.RARA -> Sonido.REVELA_RARA
                                Rareza.EPICA -> Sonido.REVELA_EPICA
                                Rareza.LEGENDARIA -> Sonido.REVELA_LEGENDARIA
                            }
                            efectos.reproducir(sonido)
                            vibracion.vibrar(sonido)
                        },
                        // Loop de intriga mientras el sobre está cerrado; se acelera al rasgarlo
                        onSuspenso = { activo ->
                            if (activo) efectos.iniciarSuspenso() else efectos.detenerSuspenso()
                        },
                        onAvanceRasgado = efectos::acelerarSuspenso
                    )
                } else {
                    PantallaFin(
                        estado = estado,
                        onSalir = {
                            if (estado.fin == FinNodo.COMPLETADA && cartasNuevas.isNotEmpty()) viendoCartas = true
                            else onSalir()
                        },
                        onReintentar = vm::guardar,
                        reducirAnimaciones = reducirAnimaciones,
                        // Cada estrella suena un poco más aguda que la anterior
                        onEstrella = { i ->
                            efectos.reproducir(Sonido.ESTRELLA, velocidad = 1f + 0.25f * i)
                            vibracion.vibrar(Sonido.ESTRELLA)
                        }
                    )
                }
            }

            !estado.hayContenido ->
                Mensaje("Este nodo todavía no tiene contenido disponible", null, onSalir)

            estado.tipo == TIPO_LECTURA -> Lectura(
                estado = estado,
                onCerrar = { confirmarSalida = true },
                onTerminar = vm::terminarLectura
            )

            else -> Juego(
                estado = estado,
                onCerrar = { confirmarSalida = true },
                onResponder = vm::responder,
                onReordenar = vm::reordenar,
                onTocarIzquierda = vm::tocarIzquierda,
                onTocarDerecha = vm::tocarDerecha,
                onComprobar = vm::comprobar,
                onContinuar = vm::continuar,
                onReintentar = vm::reintentar,
                onUsarCarta = vm::usarCarta,
                reducirAnimaciones = reducirAnimaciones,
                // Sonido y vibración de la animación de usar una carta
                onSonido = { sonido, velocidad ->
                    efectos.reproducir(sonido, velocidad = velocidad)
                    vibracion.vibrar(sonido)
                }
            )
        }

        // Por encima de todo el juego; no bloquea los toques
        if (mostrarEscudo) {
            key(escudo) {
                EscudoOtraChance(
                    reducirAnimaciones = reducirAnimaciones,
                    onTerminado = { mostrarEscudo = false }
                )
            }
        }
        efectoCarta?.let { efecto ->
            key(contadorEfecto) {
                EfectoDeCarta(
                    efecto = efecto,
                    reducirAnimaciones = reducirAnimaciones,
                    onTerminado = { efectoCarta = null }
                )
            }
        }
    }

    if (estado.eligiendoMazo) {
        SelectorDeMazo(
            disponibles = estado.disponibles,
            maximo = estado.mazoMaximo,
            preguntas = estado.retos.size,
            onConfirmar = vm::equipar
        )
    }

    if (confirmarSalida) {
        AlertDialog(
            onDismissRequest = { confirmarSalida = false },
            title = { Text("¿Salir del nodo?") },
            text = { Text("Si salís ahora, perdés el progreso de este nodo.") },
            confirmButton = {
                TextButton(onClick = { confirmarSalida = false; onSalir() }) {
                    Text("Salir", color = Rojo)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarSalida = false }) { Text("Seguir") }
            }
        )
    }
}

/** Estructura común de los retos (trivia, emparejar, ordenar): cabecera, contenido y panel inferior. */
@Composable
private fun Juego(
    estado: NodoUiState,
    onCerrar: () -> Unit,
    onResponder: (Int) -> Unit,
    onReordenar: (List<ItemOrdenar>) -> Unit,
    onTocarIzquierda: (Int) -> Unit,
    onTocarDerecha: (Int) -> Unit,
    onComprobar: () -> Unit,
    onContinuar: () -> Unit,
    onReintentar: () -> Unit,
    onUsarCarta: (String) -> Unit,
    reducirAnimaciones: Boolean,
    onSonido: (Sonido, Float) -> Unit
) {
    val reto = estado.retoActual ?: return

    // La consigna del reto va en la cabecera azul
    val titulo = when (estado.tipoReto) {
        TIPO_EMPAREJAR -> "Empareja la figura con su pareja"
        TIPO_ORDENAR -> reto.consigna
        else -> reto.texto
    }

    // Duelo: las cartas se ven y se usan desde la hoja "Mis cartas" (botón de mazo a la izquierda de abajo)
    val hayMazo = estado.tipo == TIPO_JEFE && estado.mazo.isNotEmpty()
    var mostrandoMazo by rememberSaveable { mutableStateOf(false) }
    // La carta que se está usando ahora mismo (mientras dura la animación); null = ninguna
    var cartaEnUso by remember { mutableStateOf<CartaEquipada?>(null) }
    // Por qué no se puede usar una carta ahora mismo (null = se puede)
    val motivoNoUsable = when {
        estado.tipoReto != TIPO_TRIVIA -> "Las cartas se usan en las preguntas de opción múltiple"
        estado.comprobada -> "Ya respondiste esta pregunta"
        else -> null
    }

    MarcoNodo(
        estado = estado,
        titulo = titulo,
        onCerrar = onCerrar,
        pie = {
            PanelInferior(
                estado = estado,
                onComprobar = onComprobar,
                onContinuar = onContinuar,
                onReintentar = onReintentar,
                onAbrirMazo = if (hayMazo) ({ mostrandoMazo = true }) else null,
                cartasLibres = estado.mazo.count { !it.usada },
                mazoResaltado = motivoNoUsable == null && estado.mazo.any { !it.usada && !it.efecto.pasivo }
            )
        }
    ) {
        if (estado.tipo == TIPO_JEFE) {
            // Duelo: el jefe y su vida van arriba de cada reto
            BarraJefe(estado.jefe)
            Spacer(Modifier.height(28.dp))
        }

        // Para sumar otro tipo de nodo: agregar una rama acá (y su archivo en tipos/).
        when (estado.tipoReto) {
            TIPO_EMPAREJAR -> PreguntaEmparejar(estado, onTocarIzquierda, onTocarDerecha)
            TIPO_ORDENAR -> PreguntaOrdenar(reto, estado, onReordenar)
            else -> PreguntaMultipleChoice(
                reto = reto,
                seleccion = estado.trivia.seleccion,
                comprobada = estado.comprobada,
                onResponder = onResponder,
                descartadas = estado.trivia.descartadas,
                falladas = estado.trivia.falladas,
                revelada = estado.trivia.revelada,
                reducirAnimaciones = reducirAnimaciones
            )
        }

        // Pista mientras se juega y resultado al comprobar
        TextoAyuda(estado, reto)
    }

    if (mostrandoMazo && hayMazo) {
        HojaDeMazo(
            mazo = estado.mazo,
            motivoNoUsable = motivoNoUsable,
            // Al usar una carta no se aplica enseguida: primero la animación, que aplica el efecto en su momento
            onUsar = { carta -> cartaEnUso = carta },
            onCerrar = { mostrandoMazo = false }
        )
    }

    cartaEnUso?.let { carta ->
        key(carta.id) {
            AnimacionUsoCarta(
                carta = carta,
                reducirAnimaciones = reducirAnimaciones,
                onPresentada = { onSonido(Sonido.CARTA_DESBLOQUEADA, 1f) },
                onImpacto = {
                    onUsarCarta(carta.id)
                    onSonido(Sonido.ESTRELLA, 1.5f)
                },
                onTerminar = { cartaEnUso = null }
            )
        }
    }
}