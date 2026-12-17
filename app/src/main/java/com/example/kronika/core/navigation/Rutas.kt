package com.example.kronika.core.navigation

import android.net.Uri

object Rutas {
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTRO = "registro"
    const val RECUPERAR = "recuperar"

    // Arranque: espera el rol del usuario y lo manda a su lugar (alumno -> AULAS, el resto -> HOME)
    const val INICIO = "inicio"

    // Pestañas de la barra inferior
    const val HOME = "home"
    const val RANKING = "ranking"
    const val PERFIL = "perfil"

    // Pestaña Progreso. Las dos pantallas internas no están en ninguna pestaña: la barra se oculta sola.
    const val PROGRESO = "progreso"
    const val TODOS_LOS_CURSOS = "cursos"
    const val PROGRESO_CARTAS = "progreso/cartas"
    const val PROGRESO_LOGROS = "progreso/logros"

    // Configuración: se abre desde la tuerca de Inicio y Progreso y desde Perfil. No está en ninguna pestaña: la barra se oculta sola.
    const val EDITAR_PERFIL = "perfil/editar"
    const val CONFIGURACION = "configuracion"
    const val PREMIUM = "premium"
    const val ACERCA_DE = "configuracion/acerca"

    // Versión institucional (alumno): pestaña Aulas y el interior de un aula
    const val UNIRSE_INSTITUCION = "unirse_institucion"
    const val AULAS = "aulas"
    const val AULA = "aula/{aulaId}/{aulaNombre}"
    const val MENSAJES = "aula/{aulaId}/{aulaNombre}/mensajes"

    // Dentro de la pestaña Inicio
    const val CURSO = "curso/{cursoId}/{cursoNombre}"
    const val RACHA = "racha"

    // Felicitación al subir de liga (cuelga de Ranking; sin barra inferior). Recibe el id de la liga nueva.
    const val ASCENSO_LIGA = "ascenso/{ligaId}"

    // Pantalla de retos de un nodo: NO está en ninguna pestaña, así que la barra se oculta sola.
    // Los nombres de los argumentos deben coincidir con los que lee NodoViewModel.
    const val NODO = "nodo/{cursoId}/{nodoId}"

    fun aula(aulaId: String, nombre: String) = "aula/$aulaId/${Uri.encode(nombre)}"
    fun mensajes(aulaId: String, nombre: String) = "aula/$aulaId/${Uri.encode(nombre)}/mensajes"
    fun curso(cursoId: String, nombre: String) = "curso/$cursoId/${Uri.encode(nombre)}"
    fun nodo(cursoId: String, nodoId: String) = "nodo/$cursoId/$nodoId"
    fun ascensoLiga(ligaId: String) = "ascenso/$ligaId"
}