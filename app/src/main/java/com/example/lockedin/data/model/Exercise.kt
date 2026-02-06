package com.example.lockedin.data.model

data class Exercise(
    val id: String = "",
    val name: String = "",
    val part: String = Part.CHEST.label,
    val instrument: String = Instrument.DUMBBELL.label,
    val countType: String = CountType.VOLUME_X_REPS.label
)


