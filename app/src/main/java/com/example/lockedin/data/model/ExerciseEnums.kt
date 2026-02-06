package com.example.lockedin.data.model

enum class Part(val label: String) {
    ALL("ALL"),
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    LEGS("Legs"),
    CORE("Core");

    companion object {
        fun fromLabel(label: String): Part =
            entries.firstOrNull { it.label.equals(label, true) } ?: ALL
    }
}

enum class Instrument(val label: String) {
    ALL("ALL"),
    BODYWEIGHT("Bodyweight"),
    DUMBBELL("Dumbbell"),
    BARBELL("Barbell"),
    MACHINE("Machine"),
    CABLE("Cable"),
    OTHER("Other");

    companion object {
        fun fromLabel(label: String): Instrument =
            entries.firstOrNull { it.label.equals(label, true) } ?: ALL
    }
}

enum class CountType(val label: String) {
    VOLUME_X_REPS("Volume×Reps"),
    REPS_ONLY("Reps only"),
    BODYWEIGHT_X_REPS("BodyWeight×Reps"),
    TIME("Time");

    companion object {
        fun fromLabel(label: String): CountType =
            entries.firstOrNull { it.label.equals(label, true) } ?: VOLUME_X_REPS
    }
}
