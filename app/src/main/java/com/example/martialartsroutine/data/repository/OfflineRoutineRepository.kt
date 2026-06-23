package com.example.martialartsroutine.data.repository

import com.example.martialartsroutine.data.local.ExerciseEntity
import com.example.martialartsroutine.data.local.RoutineDao
import com.example.martialartsroutine.data.local.RoutineEntity
import com.example.martialartsroutine.data.local.RoutineItemEntity
import com.example.martialartsroutine.domain.model.Exercise
import com.example.martialartsroutine.domain.model.Routine
import com.example.martialartsroutine.domain.model.RoutineItem
import com.example.martialartsroutine.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext

data class ExerciseListDto(val exercises: List<ExerciseDto>)
data class ExerciseDto(
    val id: String,
    val name: String,
    val description: String,
    val animationRes: String?,
    val category: String
)

class OfflineRoutineRepository @Inject constructor(
    private val dao: RoutineDao,
    @ApplicationContext private val context: Context
) : RoutineRepository {

    override fun getAllExercises(): Flow<List<Exercise>> {
        return dao.getAllExercises().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun getAllRoutines(): Flow<List<Routine>> {
        return dao.getAllRoutines().map { routinesWithItems ->
            routinesWithItems.map { wrapper ->
                Routine(
                    id = wrapper.routine.id,
                    name = wrapper.routine.name,
                    difficulty = wrapper.routine.difficulty,
                    items = wrapper.items.map { item ->
                        RoutineItem(
                            id = item.id,
                            routineId = item.routineId,
                            exerciseId = item.exerciseId,
                            durationSeconds = item.durationSeconds,
                            restSeconds = item.restSeconds,
                            order = item.orderIndex
                        )
                    }.sortedBy { it.order }
                )
            }
        }
    }

    override suspend fun getRoutineById(id: String): Routine? {
        val wrapper = dao.getRoutineById(id) ?: return null
        return Routine(
            id = wrapper.routine.id,
            name = wrapper.routine.name,
            difficulty = wrapper.routine.difficulty,
            items = wrapper.items.map { item ->
                RoutineItem(
                    id = item.id,
                    routineId = item.routineId,
                    exerciseId = item.exerciseId,
                    durationSeconds = item.durationSeconds,
                    restSeconds = item.restSeconds,
                    order = item.orderIndex
                )
            }.sortedBy { it.order }
        )
    }

    override suspend fun initializeDatabase() {
        // 1. Читаем из JSON-файла в assets всегда
        val exercisesJson = try {
            context.assets.open("exercises.json").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            null
        }

        val parsedExercises = exercisesJson?.let {
            Gson().fromJson(it, ExerciseListDto::class.java).exercises
        } ?: emptyList()

        if (parsedExercises.isNotEmpty()) {
            val exerciseEntities = parsedExercises.map {
                ExerciseEntity(it.id, it.name, it.description, it.animationRes, it.category)
            }
            
            // 2. Умная синхронизация: удаляем те, которых больше нет в JSON
            val existing = dao.getAllExercises().first()
            val jsonIds = exerciseEntities.map { it.id }.toSet()
            val toDelete = existing.filter { it.id !in jsonIds }
            
            if (toDelete.isNotEmpty()) {
                dao.deleteRoutineItemsByExerciseIds(toDelete.map { it.id })
                dao.deleteExercises(toDelete)
            }
            
            // 3. Обновляем или добавляем новые (и заменяем измененные)
            dao.insertExercises(exerciseEntities)
        }

        // 4. Создаем дефолтную тренировку только если база тренировок пуста
        val existingRoutines = dao.getAllRoutines().first()
        if (existingRoutines.isEmpty()) {
            val currentExercises = dao.getAllExercises().first()
            if (currentExercises.isNotEmpty()) {
                val routine = RoutineEntity("r1", "Собственная тренировка", "Средний")
                dao.insertRoutine(routine)

                val routineItems = currentExercises.mapIndexed { index, exercise ->
                    RoutineItemEntity(
                        id = "i${index + 1}",
                        routineId = "r1",
                        exerciseId = exercise.id,
                        durationSeconds = 60,
                        restSeconds = 20,
                        orderIndex = index + 1
                    )
                }
                dao.insertRoutineItems(routineItems)
            }
        }
    }
}
