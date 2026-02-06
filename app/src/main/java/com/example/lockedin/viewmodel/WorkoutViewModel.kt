package com.example.lockedin.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.lockedin.data.model.UiWorkoutItem
import com.example.lockedin.data.model.WorkoutStats
import com.example.lockedin.data.repo.WorkoutRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class WorkoutViewModel : ViewModel() {

    private val repo = WorkoutRepository()
    private val auth = FirebaseAuth.getInstance()

    private val dayIdFormatter = DateTimeFormatter.ISO_LOCAL_DATE // yyyy-MM-dd

    var selectedDate by mutableStateOf(LocalDate.now())
        private set

    var uiItems by mutableStateOf<List<UiWorkoutItem>>(emptyList())
        private set

    var stats by mutableStateOf(WorkoutStats())
        private set

    private var itemsListener: ListenerRegistration? = null
    private val setsListeners = mutableMapOf<String, ListenerRegistration>()

    fun setDate(date: LocalDate) {
        selectedDate = date
        startListening()
    }

    fun setToday() {
        setDate(LocalDate.now())
    }

    fun startListening() {
        val uid = auth.currentUser?.uid ?: return
        val dayId = selectedDate.format(dayIdFormatter)

        itemsListener?.remove()
        setsListeners.values.forEach { it.remove() }
        setsListeners.clear()
        uiItems = emptyList()
        stats = WorkoutStats()

        repo.ensureDayDoc(uid, dayId)

        itemsListener = repo.listenItems(uid, dayId) { items ->
            val base = items.map { UiWorkoutItem(item = it, sets = emptyList()) }
            uiItems = base
            recomputeStats()

            val currentIds = items.map { it.id }.toSet()

            val toRemove = setsListeners.keys.filter { it !in currentIds }
            toRemove.forEach { id ->
                setsListeners[id]?.remove()
                setsListeners.remove(id)
            }

            items.forEach { item ->
                if (!setsListeners.containsKey(item.id)) {
                    setsListeners[item.id] = repo.listenSets(uid, dayId, item.id) { sets ->
                        uiItems = uiItems.map { ui ->
                            if (ui.item.id == item.id) ui.copy(sets = sets) else ui
                        }
                        recomputeStats()
                    }
                }
            }
        }
    }

    fun addSet(itemId: String, weight: Double, reps: Int) {
        val uid = auth.currentUser?.uid ?: return
        val dayId = selectedDate.format(dayIdFormatter)

        viewModelScope.launch {
            repo.addSet(uid, dayId, itemId, weight, reps)
        }
    }

    fun updateSet(itemId: String, setId: String, weight: Double, reps: Int) {
        val uid = auth.currentUser?.uid ?: return
        val dayId = selectedDate.format(dayIdFormatter)

        viewModelScope.launch {
            repo.updateSet(uid, dayId, itemId, setId, weight, reps)
        }
    }

    fun deleteSet(itemId: String, setId: String) {
        val uid = auth.currentUser?.uid ?: return
        val dayId = selectedDate.format(dayIdFormatter)

        viewModelScope.launch {
            repo.deleteSet(uid, dayId, itemId, setId)
        }
    }


    fun deleteWorkoutItem(itemId: String) {
        val uid = auth.currentUser?.uid ?: return
        val dayId = selectedDate.format(dayIdFormatter)

        viewModelScope.launch {
            repo.deleteWorkoutItem(uid, dayId, itemId)
        }
    }

    fun addExerciseToDay(
        exerciseId: String,
        name: String,
        part: String,
        equipment: String,
        countType: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        val dayId = selectedDate.format(dayIdFormatter)

        viewModelScope.launch {
            repo.addWorkoutItem(uid, dayId, exerciseId, name, part, equipment, countType)
        }
    }

    private fun recomputeStats() {
        val exercises = uiItems.size
        val sets = uiItems.sumOf { it.setCount }
        val reps = uiItems.sumOf { it.repsCount }
        val volume = uiItems.sumOf { it.volume }

        stats = WorkoutStats(
            totalVolume = volume,
            exercises = exercises,
            sets = sets,
            reps = reps
        )
    }

    override fun onCleared() {
        itemsListener?.remove()
        setsListeners.values.forEach { it.remove() }
        setsListeners.clear()
        super.onCleared()
    }
}
