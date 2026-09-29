package com.example.kronika.data.repository

import com.example.kronika.data.model.Curso
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await

class CursosRepository(
    private val db: FirebaseFirestore = Firebase.firestore
) {
    suspend fun getCursos(): List<Curso> =
        db.collection("cursos").get().await().toObjects(Curso::class.java)

    //suspend fun agregarCurso(curso: Curso) {
    //    db.collection("cursos").add(curso).await()
    //}

    //suspend fun borrarCurso(id: String) {
    //    db.collection("cursos").document(id).delete().await()
    //}
}