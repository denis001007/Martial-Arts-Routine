package com.example.martialartsroutine.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.martialartsroutine.domain.model.Exercise

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val animationRes: String?,
    val category: String
) {
    fun toDomain() = Exercise(id, name, description, animationRes, category)
}
