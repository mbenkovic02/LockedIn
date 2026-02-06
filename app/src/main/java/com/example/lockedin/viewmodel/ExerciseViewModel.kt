package com.example.lockedin.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.lockedin.data.model.CountType
import com.example.lockedin.data.model.Exercise
import com.example.lockedin.data.model.Instrument
import com.example.lockedin.data.model.Part
import com.example.lockedin.data.repo.AuthRepository
import com.example.lockedin.data.repo.ExerciseRepository

class ExerciseViewModel : ViewModel() {

    private val authRepo = AuthRepository()
    private val repo = ExerciseRepository()

    var allExercises by mutableStateOf<List<Exercise>>(emptyList())
        private set

    var search by mutableStateOf("")
    var selectedPart by mutableStateOf(Part.ALL)
    var selectedInstrument by mutableStateOf(Instrument.ALL)

    var errorMessage by mutableStateOf<String?>(null)
        private set

    private var removeListener: (() -> Unit)? = null

    fun startListening() {
        val uid = authRepo.getUserId() ?: return
        if (removeListener != null) return

        removeListener = repo.listenExercises(
            userId = uid,
            onResult = { list ->
                allExercises = list.sortedBy { it.name.lowercase() }
            },
            onError = { errorMessage = it }
        )
    }

    override fun onCleared() {
        removeListener?.invoke()
        removeListener = null
        super.onCleared()
    }

    fun clearError() { errorMessage = null }

    fun createExercise(
        name: String,
        part: Part,
        instrument: Instrument,
        countType: CountType,
        onSuccess: () -> Unit
    ) {
        val uid = authRepo.getUserId() ?: return

        if (name.isBlank()) {
            errorMessage = "Name is required"
            return
        }

        repo.createExercise(
            userId = uid,
            exercise = Exercise(
                name = name.trim(),
                part = part.label,
                instrument = instrument.label,
                countType = countType.label
            ),
            onSuccess = onSuccess,
            onError = { errorMessage = it }
        )
    }

    fun deleteExercise(exerciseId: String) {
        val uid = authRepo.getUserId() ?: return

        repo.deleteExercise(
            userId = uid,
            exerciseId = exerciseId,
            onSuccess = { },
            onError = { errorMessage = it }
        )
    }

    fun filtered(): List<Exercise> {
        val s = search.trim().lowercase()
        return allExercises.filter { ex ->
            val matchSearch = s.isEmpty() || ex.name.lowercase().contains(s)
            val matchPart = selectedPart == Part.ALL || ex.part.equals(selectedPart.label, true)
            val matchInstr = selectedInstrument == Instrument.ALL || ex.instrument.equals(selectedInstrument.label, true)
            matchSearch && matchPart && matchInstr
        }
    }
}
