package com.example.kronika.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.model.Coleccionable
import com.example.kronika.data.model.Usuario
import com.example.kronika.data.repository.AuthRepository
import com.example.kronika.data.repository.ColeccionRepository
import com.example.kronika.data.repository.ContrasenaActualIncorrectaException
import com.example.kronika.data.repository.UsuarioRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

const val LARGO_MAXIMO_NOMBRE = 30
const val LARGO_MINIMO_NOMBRE = 2
const val LARGO_MINIMO_CLAVE = 6

/** Todo lo que necesita la pantalla de edición. */
data class EdicionUi(
    val usuario: Usuario? = null,
    /** Las cartas que el usuario tiene (las más nuevas primero): son las que puede usar de ícono. */
    val cartas: List<Coleccionable> = emptyList(),
    val cargando: Boolean = true,
    val guardandoNombre: Boolean = false,
    val guardandoIcono: Boolean = false,
    val guardandoClave: Boolean = false
)

/** Avisos que la pantalla muestra una sola vez. */
sealed interface EventoEdicion {
    data class Mensaje(val texto: String) : EventoEdicion
    /** La contraseña se cambió bien: la pantalla vacía los tres campos. */
    data object ClaveCambiada : EventoEdicion
}

class EditarPerfilViewModel(
    private val usuarioRepo: UsuarioRepository = UsuarioRepository(),
    private val coleccionRepo: ColeccionRepository = ColeccionRepository(),
    private val authRepo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val uid: String? = FirebaseAuth.getInstance().currentUser?.uid

    private data class Guardando(val nombre: Boolean = false, val icono: Boolean = false, val clave: Boolean = false)

    private val guardando = MutableStateFlow(Guardando())

    private val _eventos = MutableSharedFlow<EventoEdicion>(extraBufferCapacity = 8)
    val eventos: SharedFlow<EventoEdicion> = _eventos.asSharedFlow()

    private val usuario = (uid?.let { usuarioRepo.observarUsuario(it) } ?: flowOf(null))
        .catch { emit(null) }

    // Solo las cartas que el usuario ya consiguió (aunque hoy estén inactivas en el catálogo) y que tienen imagen
    private val cartas = combine(
        coleccionRepo.observarCatalogo().catch { emit(emptyList()) },
        coleccionRepo.observarObtenidos().catch { emit(emptyMap()) }
    ) { catalogo, obtenidos ->
        catalogo
            .filter { it.id in obtenidos && it.imagenUrl.isNotBlank() }
            .sortedWith(
                compareByDescending<Coleccionable> { obtenidos[it.id] ?: 0L }
                    .thenBy { it.nombreVisible.lowercase() }
            )
    }

    val estado: StateFlow<EdicionUi> = combine(usuario, cartas, guardando) { u, c, g ->
        EdicionUi(
            usuario = u,
            cartas = c,
            cargando = false,
            guardandoNombre = g.nombre,
            guardandoIcono = g.icono,
            guardandoClave = g.clave
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EdicionUi())

    // ---------- Nombre ----------

    fun guardarNombre(nombre: String) {
        val uid = uid ?: return
        // Espacios de más (al borde o repetidos) afuera
        val limpio = nombre.trim().replace(Regex("\\s+"), " ")
        if (limpio.length < LARGO_MINIMO_NOMBRE) {
            avisar("El nombre debe tener al menos $LARGO_MINIMO_NOMBRE letras")
            return
        }
        viewModelScope.launch {
            guardando.update { it.copy(nombre = true) }
            try {
                val confirmado = escribir { usuarioRepo.actualizarNombre(uid, limpio) }
                avisar(if (confirmado) "Nombre actualizado" else AVISO_SIN_CONEXION)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar("No se pudo guardar el nombre. Inténtalo de nuevo")
            } finally {
                guardando.update { it.copy(nombre = false) }
            }
        }
    }

    // ---------- Ícono ----------

    /** `carta` = null: volver a usar la inicial del nombre. */
    fun elegirIcono(carta: Coleccionable?) {
        val uid = uid ?: return
        viewModelScope.launch {
            guardando.update { it.copy(icono = true) }
            try {
                val confirmado = escribir { usuarioRepo.actualizarFoto(uid, carta?.imagenUrl.orEmpty()) }
                avisar(
                    when {
                        !confirmado -> AVISO_SIN_CONEXION
                        carta == null -> "Ahora usas la inicial de tu nombre"
                        else -> "Ícono actualizado"
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                avisar("No se pudo cambiar el ícono. Inténtalo de nuevo")
            } finally {
                guardando.update { it.copy(icono = false) }
            }
        }
    }

    // ---------- Contraseña ----------

    fun cambiarContrasena(actual: String, nueva: String, repetida: String) {
        when {
            actual.isBlank() -> avisar("Escribe tu contraseña actual")
            nueva.length < LARGO_MINIMO_CLAVE -> avisar("La contraseña nueva debe tener al menos $LARGO_MINIMO_CLAVE caracteres")
            nueva != repetida -> avisar("Las contraseñas nuevas no coinciden")
            nueva == actual -> avisar("La contraseña nueva debe ser distinta de la actual")
            else -> viewModelScope.launch {
                guardando.update { it.copy(clave = true) }
                try {
                    authRepo.cambiarContrasena(actual, nueva)
                    avisar("Contraseña actualizada")
                    _eventos.tryEmit(EventoEdicion.ClaveCambiada)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    avisar(mensajeDeClave(e))
                } finally {
                    guardando.update { it.copy(clave = false) }
                }
            }
        }
    }

    // ---------- Internos ----------

    /**
     * Firestore guarda primero en el teléfono y solo termina la tarea cuando el servidor confirma, así que sin
     * internet quedaría "guardando" para siempre. Pasado un rato se da por guardado en el teléfono: se sube solo
     * cuando vuelve la conexión. Devuelve false si venció el tiempo sin confirmación.
     */
    private suspend fun escribir(accion: suspend () -> Unit): Boolean =
        withTimeoutOrNull(TIEMPO_CONFIRMACION_MS.milliseconds) { accion(); true } ?: false

    private fun avisar(texto: String) {
        _eventos.tryEmit(EventoEdicion.Mensaje(texto))
    }

    private fun mensajeDeClave(e: Exception): String = when (e) {
        is ContrasenaActualIncorrectaException -> "La contraseña actual no es correcta"
        is FirebaseAuthWeakPasswordException -> "La contraseña nueva es demasiado débil"
        is FirebaseTooManyRequestsException -> "Demasiados intentos. Prueba de nuevo en unos minutos"
        is FirebaseNetworkException -> "Sin conexión. Revisa tu internet"
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthRecentLoginRequiredException -> "Tu sesión venció. Cierra sesión y vuelve a entrar"
        else -> e.message ?: "No se pudo cambiar la contraseña"
    }

    private companion object {
        const val TIEMPO_CONFIRMACION_MS = 8_000L
        const val AVISO_SIN_CONEXION = "Sin conexión: se guardará cuando vuelvas a tener internet"
    }
}