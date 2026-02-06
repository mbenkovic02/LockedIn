package com.example.lockedin.data.repo

import com.example.lockedin.data.model.Exercise
import com.google.firebase.firestore.FirebaseFirestore

class ExerciseRepository {

    private val db = FirebaseFirestore.getInstance()

    fun listenExercises(
        userId: String,
        onResult: (List<Exercise>) -> Unit,
        onError: (String) -> Unit
    ): () -> Unit {
        val registration = db.collection("users")
            .document(userId)
            .collection("exercises")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    onError(e.message ?: "Firestore error")
                    return@addSnapshotListener
                }

                val list = snapshot?.documents?.map { doc ->
                    Exercise(
                        id = doc.id,
                        name = doc.getString("name") ?: "",
                        part = doc.getString("part") ?: "",
                        instrument = doc.getString("instrument") ?: "",
                        countType = doc.getString("countType") ?: ""
                    )
                } ?: emptyList()

                onResult(list)
            }

        return { registration.remove() }
    }

    fun createExercise(
        userId: String,
        exercise: Exercise,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val data = hashMapOf(
            "name" to exercise.name,
            "part" to exercise.part,
            "instrument" to exercise.instrument,
            "countType" to exercise.countType
        )

        db.collection("users")
            .document(userId)
            .collection("exercises")
            .add(data)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it.message ?: "Create failed") }
    }

    fun deleteExercise(
        userId: String,
        exerciseId: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        db.collection("users")
            .document(userId)
            .collection("exercises")
            .document(exerciseId)
            .delete()
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onError(it.message ?: "Delete failed") }
    }
}
