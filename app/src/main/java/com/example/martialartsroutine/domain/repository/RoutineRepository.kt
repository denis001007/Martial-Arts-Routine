package com.example.martialartsroutine.domain.repository

import com.example.martialartsroutine.domain.model.Exercise
import com.example.martialartsroutine.domain.model.Routine
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun getAllExercises(): Flow<List<Exercise>>
    fun getAllRoutines(): Flow<List<Routine>>
    suspend fun getRoutineById(id: String): Routine?
    suspend fun initializeDatabase() // To prepopulate data
}
