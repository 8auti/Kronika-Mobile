package com.example.kronika.data.repository

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

/** Respuesta de la function unirseInstitucion. */
data class InstitucionUnida(val institucionId: String, val institucionNombre: String)

/** Une al usuario con sesión iniciada a una institución usando el código que esta le dio. */
class InstitucionRepository(
    private val functions: FirebaseFunctions = FirebaseFunctions.getInstance("southamerica-east1")
) {

    /**
     * Llama a la function unirseInstitucion. El servidor valida el código, el cupo del plan y vincula la cuenta
     * (la app no puede escribir `institucionId`). Si algo falla, lanza FirebaseFunctionsException.
     *
     * Solo se manda el código: la cuenta ya tiene perfil, así que la function toma el rol del perfil.
     */
    suspend fun unirseInstitucion(codigo: String): InstitucionUnida {
        val data = functions.getHttpsCallable("unirseInstitucion")
            .call(hashMapOf("codigo" to codigo.trim().uppercase()))
            .await().data as Map<*, *>
        return InstitucionUnida(
            institucionId = data["institucionId"] as? String ?: "",
            institucionNombre = data["institucionNombre"] as? String ?: ""
        )
    }
}
