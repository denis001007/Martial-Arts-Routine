package com.example.martialartsroutine.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val difficulty: String
)

@Entity(tableName = "routine_items")
data class RoutineItemEntity(
    @PrimaryKey val id: String,
    val routineId: String,
    val exerciseId: String,
    val durationSeconds: Int,
    val restSeconds: Int,
    val orderIndex: Int
)
