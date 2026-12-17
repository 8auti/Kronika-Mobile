package com.example.kronika.ui.institucion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kronika.data.repository.InstitucionRepository
import com.google.firebase.functions.FirebaseFunctionsException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Largo del código de institución (el mismo que valida la function: 6 caracteres). */
internal const val LARGO_CODIGO_INSTITUCION = 6

data class UnirseInstitucionUi(
    val enviando: Boolean = false,
    val error: String? = null,
    /** Nombre de la institución a la que se unió; mientras llega el perfil actualizado se muestra "¡Listo!". */
    val unidoA: String? = null
)

class UnirseInstitucionViewModel(
    private val repo: InstitucionRepository = InstitucionRepository()
) : ViewModel() {

    private val _estado = MutableStateFlow(UnirseInstitucionUi())
    val estado: StateFlow<UnirseInstitucionUi> = _estado.asStateFlow()

    fun unirse(codigo: String) {
        val actual = _estado.value
        if (actual.enviando || actual.unidoA != null) return

        val limpio = codigo.trim().uppercase()
        if (limpio.length != LARGO_CODIGO_INSTITUCION) {
            _estado.value = UnirseInstitucionUi(error = "El código tiene que tener $LARGO_CODIGO_INSTITUCION caracteres.")
            return
        }

        _estado.value = UnirseInstitucionUi(enviando = true)
        viewModelScope.launch {
            _estado.value = try {
                val unida = repo.unirseInstitucion(limpio)
                UnirseInstitucionUi(unidoA = unida.institucionNombre.ifBlank { "tu institución" })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                android.util.Log.w("UnirseInstitucion", "unirseInstitucion falló", e)
                UnirseInstitucionUi(error = mensajeDeError(e))
            }
        }
    }

    /** Borra el error cuando el usuario vuelve a escribir. */
    fun limpiarError() {
        if (_estado.value.error != null) _estado.value = _estado.value.copy(error = null)
    }

    /**
     * Los mensajes que redactó el servidor ("Código inválido.", "Demasiados intentos, probá en una hora.", "La institución
     * alcanzó el máximo de cuentas de su plan."…) se muestran tal cual; cualquier otro error (sin conexión, función
     * caída) recibe un mensaje genérico.
     */
    private fun mensajeDeError(e: Exception): String {
        val generico = "No pudimos unirte a la institución. Revisá tu conexión e intentá de nuevo."
        val f = e as? FirebaseFunctionsException ?: return generico
        val deServidor = when (f.code) {
            FirebaseFunctionsException.Code.NOT_FOUND,
            FirebaseFunctionsException.Code.PERMISSION_DENIED,
            FirebaseFunctionsException.Code.RESOURCE_EXHAUSTED,
            FirebaseFunctionsException.Code.INVALID_ARGUMENT,
            FirebaseFunctionsException.Code.FAILED_PRECONDITION,
            FirebaseFunctionsException.Code.ALREADY_EXISTS,
            FirebaseFunctionsException.Code.ABORTED -> true
            else -> false
        }
        // Si la function no está desplegada, el mensaje es solo el nombre del código ("NOT_FOUND")
        return if (deServidor) f.message?.takeIf { it != f.code.name } ?: generico else generico
    }
}
