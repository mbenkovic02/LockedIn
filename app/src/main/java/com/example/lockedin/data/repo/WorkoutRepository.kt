package com.example.lockedin.data.repo

import com.example.lockedin.data.model.WorkoutItem
import com.example.lockedin.data.model.WorkoutSet
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class WorkoutRepository {

    private val db = FirebaseFirestore.getInstance()

    private fun itemsRef(uid: String, dayId: String) =
        db.collection("users").document(uid)
            .collection("workouts").document(dayId)
            .collection("items")

    private fun setsRef(uid: String, dayId: String, itemId: String) =
        itemsRef(uid, dayId).document(itemId).collection("sets")

    fun ensureDayDoc(uid: String, dayId: String) {
        db.collection("users").document(uid)
            .collection("workouts").document(dayId)
            .set(mapOf("dayId" to dayId), SetOptions.merge())
    }

    fun listenItems(
        uid: String,
        dayId: String,
        onUpdate: (List<WorkoutItem>) -> Unit
    ): ListenerRegistration {
        return itemsRef(uid, dayId)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    WorkoutItem(
                        id = doc.id,
                        exerciseId = doc.getString("exerciseId") ?: "",
                        name = doc.getString("name") ?: "",
                        part = doc.getString("part") ?: "",
                        equipment = doc.getString("equipment") ?: "",
                        countType = doc.getString("countType") ?: ""
                    )
                } ?: emptyList()
                onUpdate(list)
            }
    }

    fun listenSets(
        uid: String,
        dayId: String,
        itemId: String,
        onUpdate: (List<WorkoutSet>) -> Unit
    ): ListenerRegistration {
        return setsRef(uid, dayId, itemId)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.map { doc ->
                    WorkoutSet(
                        id = doc.id,
                        weight = (doc.getDouble("weight") ?: 0.0),
                        reps = (doc.getLong("reps") ?: 0L).toInt()
                    )
                } ?: emptyList()
                onUpdate(list)
            }
    }

    suspend fun addWorkoutItem(
        uid: String,
        dayId: String,
        exerciseId: String,
        name: String,
        part: String,
        equipment: String,
        countType: String
    ) {
        ensureDayDoc(uid, dayId)

        itemsRef(uid, dayId)
            .add(
                mapOf(
                    "exerciseId" to exerciseId,
                    "name" to name,
                    "part" to part,
                    "equipment" to equipment,
                    "countType" to countType
                )
            )
            .await()
    }

    suspend fun addSet(
        uid: String,
        dayId: String,
        itemId: String,
        weight: Double,
        reps: Int
    ) {
        setsRef(uid, dayId, itemId)
            .add(mapOf("weight" to weight, "reps" to reps))
            .await()
    }

    suspend fun updateSet(
        uid: String,
        dayId: String,
        itemId: String,
        setId: String,
        weight: Double,
        reps: Int
    ) {
        setsRef(uid, dayId, itemId)
            .document(setId)
            .set(mapOf("weight" to weight, "reps" to reps), SetOptions.merge())
            .await()
    }

    suspend fun deleteSet(uid: String, dayId: String, itemId: String, setId: String) {
        setsRef(uid, dayId, itemId).document(setId).delete().await()
    }

    suspend fun deleteWorkoutItem(uid: String, dayId: String, itemId: String) {
        itemsRef(uid, dayId).document(itemId).delete().await()
        // NOTE: Firestore ne briše automatski podkolekcije (sets)
    }
}
