package com.example.martialartsroutine.domain.model

data class Routine(
    val id: String,
    val name: String,
    val difficulty: String,
    val items: List<RoutineItem>
)

data class RoutineItem(
    val id: String,
    val routineId: String,
    val exerciseId: String,
    val durationSeconds: Int,
    val restSeconds: Int,
    val order: Int
)
