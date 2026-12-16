package com.example.kronika.ui.nodo

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.core.feedback.Sonido
import com.example.kronika.core.notifications.RecordatorioRacha
import com.example.kronika.data.model.Reto
import com.example.kronika.data.model.Usuario
import com.example.kronika.data.repository.ColeccionRepository
import com.example.kronika.data.repository.ProgresoRepository
import com.example.kronika.data.repository.RespuestaReto
import com.example.kronika.data.repository.UsuarioRepository
import com.example.kronika.ui.components.mensajeAmigable
import com.google.firebase.auth.FirebaseAuth
import com.kronika.app.data.repository.CursoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

private const val PAUSA_ERROR_MS = 900L // cuánto se ven las dos cartas equivocadas antes de taparse
private const val ESPERA_CARTAS_MS = 4_000L // si las cartas no llegan a tiempo, el duelo empieza sin mazo

// acá solo quedan las acciones, la carga de datos y el guardado.
//
// El repo va dentro del cuerpo (no como parámetro) para que viewModel() pueda
// instanciar esta clase con SavedStateHandle.
class NodoViewModel(savedStateHandle: SavedStateHandle) : ViewModel() {

    // Argumentos de navegación: la ruta debe declarar {cursoId} y {nodoId}
    private val cursoId: String = checkNotNull(savedStateHandle["cursoId"])
    private val nodoId: String = checkNotNull(savedStateHandle["nodoId"])

    private val cursoRepo = CursoRepository()
    private val usuarioRepo = UsuarioRepository()
    private val progresoRepo = ProgresoRepository()
    private val coleccionRepo = ColeccionRepository()

    // Un id por cada vez que se abre el nodo: el servidor lo usa para no cobrar dos veces los fallos
    private val intentoId: String = UUID.randomUUID().toString()

    private val _estado = MutableStateFlow(NodoUiState())
    val estado: StateFlow<NodoUiState> = _estado.asStateFlow()

    // Efectos de sonido puntuales (acierto, error, nodo completado, sin vidas). Son eventos de una sola vez:
    // la pantalla los reproduce y no se repiten al girar el teléfono.
    private val _sonidos = MutableSharedFlow<Sonido>(extraBufferCapacity = 4)
    private val _otraChance = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val otraChance: SharedFlow<Unit> = _otraChance.asSharedFlow()
    // Qué carta se acaba de aplicar (Descarte, 50/50, Visión): la pantalla muestra su animación
    private val _efectoCarta = MutableSharedFlow<EfectoCarta>(extraBufferCapacity = 1)
    val efectoCarta: SharedFlow<EfectoCarta> = _efectoCarta.asSharedFlow()
    val sonidos: SharedFlow<Sonido> = _sonidos.asSharedFlow()

    init {
        cargar()
    }

    // ---------- Carga ----------

    fun cargar() {
        viewModelScope.launch {
            _estado.value = NodoUiState(cargando = true)
            try {
                val nodo = cursoRepo.obtenerNodo(cursoId, nodoId)
                val tipo = nodo?.tipo.orEmpty()
                val retosNodo = nodo?.retos.orEmpty()
                val datosJefe = nodo?.jefe

                // Solo retos bien formados (mismas reglas que la function). Guardamos el índice ORIGINAL
                // de cada reto: la function lo necesita para validar.
                val validos: List<IndexedValue<Reto>> = when (tipo) {
                    TIPO_TRIVIA, TIPO_EMPAREJAR, TIPO_ORDENAR ->
                        retosNodo.withIndex().filter { retoValido(it.value, tipo) }
                    TIPO_JEFE ->
                        if (datosJefe != null && datosJefe.vida > 0) {
                            retosNodo.withIndex().filter { retoValido(it.value, tipo) }
                        } else {
                            emptyList()
                        }
                    else -> emptyList()
                }
                val bloques =
                    if (tipo == TIPO_LECTURA) nodo?.bloques.orEmpty().filter(::bloqueValido) else emptyList()

                // Duelo: el jefe arranca con toda su vida y se juegan los retos en orden
                val jefeInicial = if (tipo == TIPO_JEFE && datosJefe != null && validos.isNotEmpty()) {
                    JefeState(
                        nombre = datosJefe.nombre,
                        imagen = datosJefe.imagen,
                        vidaTotal = datosJefe.vida,
                        vidaActual = datosJefe.vida,
                        danio = datosJefe.danioDefinido ?: danioPorAcierto(datosJefe.vida, validos.size),
                        cola = validos.indices.toList()
                    )
                } else {
                    JefeState()
                }

                // Duelo: las cartas que el jugador puede llevar (si no tiene ninguna, se pelea sin mazo)
                val disponibles = if (jefeInicial.cola.isNotEmpty()) cartasDelJugador() else emptyList()

                val usuario = obtenerUsuario()
                // Vidas reales desde el servidor (ya con la regeneración aplicada); si falla, las guardadas
                val sync = try {
                    progresoRepo.sincronizarVidas()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    android.util.Log.w("Vidas", "sincronizarVidas falló", e)
                    null
                }
                val infinitas = sync?.ilimitadas ?: (usuario?.plan == "premium" || usuario?.rol == "alumno")
                val vidas = sync?.vidas ?: usuario?.vidas ?: VIDAS_POR_DEFECTO

                _estado.value = NodoUiState(
                    cargando = false,
                    tipo = tipo,
                    titulo = nodo?.titulo.orEmpty(),
                    retos = validos.map { it.value },
                    indicesRetos = validos.map { it.index },
                    lectura = LecturaState(bloques),
                    jefe = jefeInicial,
                    disponibles = disponibles,
                    eligiendoMazo = disponibles.isNotEmpty(),
                    vidas = vidas,
                    vidasInfinitas = infinitas,
                    // La lectura no gasta vidas: se puede leer aunque estén en 0
                    fin = if (tipo != TIPO_LECTURA && sinVidas(vidas, infinitas)) FinNodo.SIN_VIDAS else null
                ).paraReto(jefeInicial.cola.firstOrNull() ?: 0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.value = NodoUiState(
                    cargando = false,
                    error = mensajeAmigable(e, "No pudimos cargar el nodo.")
                )
            }
        }
    }

    // ---------- Trivia ----------

    /** Trivia: tocar una opción es responder; el resultado se ve al instante (sin botón "Comprobar"). */
    fun responder(indice: Int) {
        val previo = _estado.value
        // Mientras se elige el mazo, o sobre una opción quitada o ya fallada, no se responde
        if (previo.eligiendoMazo || indice in previo.trivia.descartadas || indice in previo.trivia.falladas) return

        // Otra chance: el error no cuesta vida ni se guarda, y se puede volver a elegir
        val conChance = previo.gastandoOtraChance(indice)
        if (conChance != null) {
            _estado.value = conChance
            _sonidos.tryEmit(Sonido.CARTA_OTRA_CHANCE)
            _otraChance.tryEmit(Unit)
            return
        }

        val antes = previo.vidas
        _estado.update { s ->
            if (s.tipoReto != TIPO_TRIVIA || s.comprobada || s.fin != null) s
            else s.copy(trivia = s.trivia.copy(seleccion = indice)).comprobado()
        }
        sonarResultado(previo)
        if (_estado.value.vidas < antes) reportarFallo()
    }

    // ---------- Cartas del duelo ----------

    /** El jugador confirma las cartas que lleva (hasta MAZO_MAXIMO). El duelo recién empieza ahora. */
    fun equipar(ids: Set<String>) {
        _estado.update { s ->
            if (!s.eligiendoMazo) s
            else s.copy(
                eligiendoMazo = false,
                mazo = s.disponibles.filter { it.id in ids }.take(s.mazoMaximo)
            )
        }
    }

    /** Toca una carta del mazo durante el duelo. */
    fun usarCarta(id: String) {
        val carta = _estado.value.mazo.firstOrNull { it.id == id && !it.usada } ?: return
        _estado.update { it.usandoCarta(id) }
        // Solo suena si se aplicó (si no había nada que quitar, la carta no se gasta y no suena)
        if (_estado.value.mazo.firstOrNull { it.id == id }?.usada == true) {
            _efectoCarta.tryEmit(carta.efecto)
            _sonidos.tryEmit(when (carta.efecto) {
                EfectoCarta.DESCARTE -> Sonido.CARTA_DESCARTE
                EfectoCarta.CINCUENTA -> Sonido.CARTA_CINCUENTA
                EfectoCarta.VISION -> Sonido.CARTA_VISION
                EfectoCarta.OTRA_CHANCE -> return
            })
        }
    }

    /** Las cartas que tiene el usuario, de la más fuerte a la más débil. Vacío si falla o tarda demasiado. */
    private suspend fun cartasDelJugador(): List<CartaEquipada> = try {
        withTimeoutOrNull(ESPERA_CARTAS_MS) {
            val catalogo = coleccionRepo.observarCatalogo().first()
            val obtenidos = coleccionRepo.observarObtenidos().first()
            catalogo
                .filter { it.id in obtenidos }
                .map { it.comoEquipada() }
                .sortedWith(compareByDescending<CartaEquipada> { it.efecto.ordinal }.thenBy { it.nombre.lowercase() })
        }.orEmpty()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.w("Duelo", "No se pudieron cargar las cartas del jugador", e)
        emptyList()
    }

    // ---------- Ordenar ----------

    /** La pantalla avisa cada vez que el usuario mueve un elemento (recibe el orden completo). */
    fun reordenar(nuevo: List<ItemOrdenar>) {
        _estado.update { s ->
            when {
                s.tipoReto != TIPO_ORDENAR || s.comprobada || s.fin != null -> s
                // Defensa: tienen que ser los mismos elementos, solo en otro orden
                nuevo.map { it.id }.sorted() != s.ordenar.items.map { it.id }.sorted() -> s
                else -> s.copy(ordenar = OrdenarState(items = nuevo))
            }
        }
    }

    // ---------- Comprobar y reintentar (ordenar) ----------

    fun comprobar() {
        val previo = _estado.value
        val antes = previo.vidas
        _estado.update { s -> if (s.tipoReto == TIPO_ORDENAR) s.comprobado() else s }
        sonarResultado(previo)
        if (_estado.value.vidas < antes) reportarFallo()
    }

    /** Ordenar: tras un error con vidas disponibles se reintenta el mismo reto, conservando el orden armado. */
    fun reintentar() {
        _estado.update { s ->
            val puede = s.tipoReto == TIPO_ORDENAR && s.comprobada && !s.esCorrecta &&
                    !sinVidas(s.vidas, s.vidasInfinitas) && s.fin == null
            if (puede) s.copy(comprobada = false) else s
        }
    }

    // ---------- Emparejar ----------

    /** Se toca una figura (columna izquierda): se da vuelta. */
    fun tocarIzquierda(i: Int) = elegirCarta(esIzquierda = true, i = i)

    /** Se toca una hazaña (columna derecha, siempre visible). */
    fun tocarDerecha(i: Int) = elegirCarta(esIzquierda = false, i = i)

    /**
     * Se elige una carta de cada columna (en cualquier orden):
     * - si son pareja, quedan emparejadas;
     * - si no, es un error: se resta una vida, se muestran un instante en rojo y se sueltan las dos.
     *   Si era la última vida, el nodo termina.
     * Elegir otra de la misma columna cambia la elección; tocar la elegida otra vez la suelta.
     * Cuando todas están emparejadas, el reto queda resuelto y se habilita "Continuar".
     */
    private fun elegirCarta(esIzquierda: Boolean, i: Int) {
        val s = _estado.value
        val e = s.emparejar
        if (s.tipoReto != TIPO_EMPAREJAR || s.fin != null || s.comprobada || e.bloqueado) return

        val columna = if (esIzquierda) e.izquierda else e.derecha
        val carta = columna.getOrNull(i) ?: return
        if (carta.parIndex in e.emparejados) return

        val elegidaAntes = if (esIzquierda) e.izquierdaElegida else e.derechaElegida
        val nueva = if (elegidaAntes == i) null else i
        val conEleccion = if (esIzquierda) e.copy(izquierdaElegida = nueva) else e.copy(derechaElegida = nueva)

        val iz = conEleccion.izquierdaElegida
        val de = conEleccion.derechaElegida
        if (iz == null || de == null) {
            _estado.update { it.copy(emparejar = conEleccion) }
            return
        }

        // Hay una carta elegida en cada columna: se comprueba
        if (sonPareja(e.izquierda[iz], e.derecha[de])) {
            _sonidos.tryEmit(Sonido.ACIERTO)

            val emparejados = e.emparejados + e.izquierda[iz].parIndex
            val completo = emparejados.size == e.izquierda.size
            val reto = s.retoActual
            val indiceOriginal = s.indicesRetos.getOrNull(s.indice)

            _estado.update { actual ->
                var nuevo = actual.copy(
                    emparejar = actual.emparejar.copy(
                        izquierdaElegida = null,
                        derechaElegida = null,
                        emparejados = emparejados
                    )
                )
                if (completo && reto != null && indiceOriginal != null) {
                    // Respuesta para la function: todos los pares del reto + los fallos que tuvo
                    nuevo = nuevo.copy(
                        comprobada = true,
                        aciertos = actual.aciertos + 1,
                        jefe = if (actual.tipo == TIPO_JEFE) actual.jefe.golpeado() else actual.jefe,
                        respuestas = actual.respuestas + RespuestaReto(
                            reto = indiceOriginal,
                            valor = valorEmparejarCompleto(reto),
                            fallos = actual.emparejar.fallos
                        )
                    )
                }
                nuevo
            }
        } else {
            // Error: cada par mal armado resta una vida
            _sonidos.tryEmit(Sonido.ERROR)
            val vidasNuevas = descontarVida(s.vidas, s.vidasInfinitas)
            val seAcabaron = sinVidas(vidasNuevas, s.vidasInfinitas)

            _estado.update {
                it.copy(
                    vidas = vidasNuevas,
                    emparejar = conEleccion.copy(bloqueado = true, fallos = e.fallos + 1)
                )
            }
            if (vidasNuevas < s.vidas) reportarFallo()
            viewModelScope.launch {
                delay(PAUSA_ERROR_MS)
                if (seAcabaron) {
                    terminarPorVidas()
                } else {
                    _estado.update {
                        it.copy(
                            emparejar = it.emparejar.copy(
                                izquierdaElegida = null,
                                derechaElegida = null,
                                bloqueado = false
                            )
                        )
                    }
                }
            }
        }
    }

    /** Se acabaron las vidas en medio de un emparejar: se manda lo avanzado y se termina el nodo. */
    private fun terminarPorVidas() {
        _estado.update { s ->
            val reto = s.retoActual
            val indiceOriginal = s.indicesRetos.getOrNull(s.indice)
            var nuevo = s.copy(
                fin = FinNodo.SIN_VIDAS,
                emparejar = s.emparejar.copy(izquierdaElegida = null, derechaElegida = null, bloqueado = false)
            )

            if (reto != null && indiceOriginal != null && !s.comprobada) {
                // Pares que alcanzó a armar (incompleto: la function lo cuenta como reto fallido)
                nuevo = nuevo.copy(
                    respuestas = s.respuestas + RespuestaReto(
                        reto = indiceOriginal,
                        valor = valorEmparejarParcial(reto, s.emparejar.emparejados),
                        fallos = s.emparejar.fallos
                    )
                )
            }
            nuevo
        }
        _sonidos.tryEmit(Sonido.SIN_VIDAS)
        guardar()
    }

    // ---------- Lectura ----------

    /** Termina la lectura: no hay respuestas que validar, solo se registra el nodo como completado. */
    fun terminarLectura() {
        val s = _estado.value
        if (s.tipo != TIPO_LECTURA || s.fin != null) return
        _estado.update { it.copy(fin = FinNodo.COMPLETADA) }
        _sonidos.tryEmit(Sonido.NODO_COMPLETADO)
        guardar()
    }

    // ---------- Común ----------

    fun continuar() {
        val s = _estado.value
        if (!s.comprobada) return
        // Ordenar con error y vidas: se reintenta el mismo reto, no se avanza
        if (s.tipoReto == TIPO_ORDENAR && !s.esCorrecta && !sinVidas(s.vidas, s.vidasInfinitas)) return

        val esDuelo = s.tipo == TIPO_JEFE
        val fin = when {
            esDuelo && s.jefe.vidaActual <= 0 -> FinNodo.COMPLETADA   // el jefe quedó sin vida
            sinVidas(s.vidas, s.vidasInfinitas) -> FinNodo.SIN_VIDAS
            esDuelo -> null                                            // el duelo sigue
            s.esUltima -> FinNodo.COMPLETADA
            else -> null
        }

        if (fin == null) {
            _estado.update { if (it.tipo == TIPO_JEFE) it.siguienteDelDuelo() else it.paraReto(it.indice + 1) }
        } else {
            _estado.update { it.copy(fin = fin) }
            _sonidos.tryEmit(if (fin == FinNodo.COMPLETADA) Sonido.NODO_COMPLETADO else Sonido.SIN_VIDAS)
            guardar()
        }
    }

    /** Envía las respuestas a la Cloud Function. También se usa como "Reintentar guardado". */
    fun guardar() {
        val s = _estado.value
        if (s.guardando || s.resultado != null) return

        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, errorGuardado = null) }
            try {
                val r = progresoRepo.completarNodo(cursoId, nodoId, s.respuestas, intentoId)
                _estado.update { it.copy(guardando = false, resultado = r) }
                // Nodo completado de verdad: hoy ya practicó, así que el recordatorio de la racha no le avisa
                if (s.fin == FinNodo.COMPLETADA) marcarPracticaDeHoy()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        errorGuardado = mensajeAmigable(e, "No pudimos guardar tu progreso.")
                    )
                }
            }
        }
    }

    /** Si con esta jugada el reto pasó a "comprobado", suena el acierto o el error. */
    private fun sonarResultado(previo: NodoUiState) {
        val ahora = _estado.value
        if (!previo.comprobada && ahora.comprobada) {
            _sonidos.tryEmit(if (ahora.esCorrecta) Sonido.ACIERTO else Sonido.ERROR)
        }
    }

    /** Avisa al servidor de un fallo ya (la llamada sale al instante, aunque después se salga del nodo). */
    private fun reportarFallo() {
        viewModelScope.launch { runCatching { progresoRepo.registrarFallo(intentoId) } }
    }

    /** Anota en el teléfono que hoy practicó (lo usa el recordatorio diario de la racha). Nunca rompe el guardado. */
    private fun marcarPracticaDeHoy() {
        runCatching {
            RecordatorioRacha.registrarPractica(FirebaseAuth.getInstance().app.applicationContext)
        }
    }

    private suspend fun obtenerUsuario(): Usuario? {
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return null
        return runCatching { usuarioRepo.observarUsuario(uid).first() }.getOrNull()
    }
}