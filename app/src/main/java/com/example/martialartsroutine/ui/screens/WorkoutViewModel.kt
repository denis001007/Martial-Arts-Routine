package com.example.martialartsroutine.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.martialartsroutine.domain.model.Exercise
import com.example.martialartsroutine.domain.model.RoutineItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.example.martialartsroutine.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

enum class WorkoutState {
    INITIAL, LOADING, EXERCISING, RESTING, FINISHED
}

data class WorkoutUiState(
    val state: WorkoutState = WorkoutState.LOADING,
    val currentExerciseIndex: Int = 0,
    val totalExercises: Int = 0,
    val currentExercise: Exercise? = null,
    val timeRemainingSeconds: Int = 0,
    val totalTimeForCurrentStage: Int = 0,
    val isPaused: Boolean = false,
    val routineName: String = "",
    val nextExercise: Exercise? = null
)

@HiltViewModel
class WorkoutViewModel @Inject constructor(
    private val repository: RoutineRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkoutUiState())
    val uiState: StateFlow<WorkoutUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    
    private var allExercises: Map<String, Exercise> = emptyMap()
    private var routineItems: List<RoutineItem> = emptyList()

    init {
        loadRoutineFromDb()
    }

    private fun loadRoutineFromDb() {
        viewModelScope.launch {
            // Инициализируем базу данных стартовыми упражнениями, если она пуста
            repository.initializeDatabase()
            
            // Загружаем все упражнения для быстрого доступа
            val exercisesList = repository.getAllExercises().first()
            allExercises = exercisesList.associateBy { it.id }

            // Загружаем первую тренировку
            val routines = repository.getAllRoutines().first()
            if (routines.isNotEmpty()) {
                val routine = routines.first()
                routineItems = routine.items
                
                val firstItem = routineItems.firstOrNull()
                val firstExercise = firstItem?.let { allExercises[it.exerciseId] }
                
                val secondItem = routineItems.getOrNull(1)
                val secondExercise = secondItem?.let { allExercises[it.exerciseId] }

                _uiState.value = _uiState.value.copy(
                    state = WorkoutState.INITIAL,
                    routineName = routine.name,
                    totalExercises = routineItems.size,
                    currentExercise = firstExercise,
                    nextExercise = secondExercise,
                    totalTimeForCurrentStage = firstItem?.durationSeconds ?: 0,
                    timeRemainingSeconds = firstItem?.durationSeconds ?: 0
                )
            } else {
                _uiState.value = _uiState.value.copy(state = WorkoutState.FINISHED)
            }
        }
    }

    fun startWorkout() {
        if (_uiState.value.state == WorkoutState.INITIAL) {
            _uiState.value = _uiState.value.copy(
                state = WorkoutState.EXERCISING,
                isPaused = false
            )
            startTimer()
        }
    }

    fun togglePause() {
        val currentState = _uiState.value
        if (currentState.state == WorkoutState.FINISHED || currentState.state == WorkoutState.INITIAL) return

        if (currentState.isPaused) {
            _uiState.value = currentState.copy(isPaused = false)
            startTimer()
        } else {
            _uiState.value = currentState.copy(isPaused = true)
            timerJob?.cancel()
        }
    }

    fun skipCurrentStage() {
        timerJob?.cancel()
        advanceToNextStage()
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.timeRemainingSeconds > 0) {
                delay(1000L)
                if (!_uiState.value.isPaused) {
                    _uiState.value = _uiState.value.copy(
                        timeRemainingSeconds = _uiState.value.timeRemainingSeconds - 1
                    )
                }
            }
            advanceToNextStage()
        }
    }

    private fun advanceToNextStage() {
        val currentState = _uiState.value
        if (routineItems.isEmpty()) return
        
        val currentItem = routineItems[currentState.currentExerciseIndex]

        when (currentState.state) {
            WorkoutState.EXERCISING -> {
                if (currentItem.restSeconds > 0) {
                    _uiState.value = currentState.copy(
                        state = WorkoutState.RESTING,
                        totalTimeForCurrentStage = currentItem.restSeconds,
                        timeRemainingSeconds = currentItem.restSeconds
                    )
                    startTimer()
                } else {
                    moveToNextExerciseOrFinish(currentState)
                }
            }
            WorkoutState.RESTING -> {
                moveToNextExerciseOrFinish(currentState)
            }
            else -> {}
        }
    }

    private fun moveToNextExerciseOrFinish(currentState: WorkoutUiState) {
        val nextIndex = currentState.currentExerciseIndex + 1
        if (nextIndex < routineItems.size) {
            val nextItem = routineItems[nextIndex]
            val nextExercise = allExercises[nextItem.exerciseId]
            
            val upcomingItem = routineItems.getOrNull(nextIndex + 1)
            val upcomingExercise = upcomingItem?.let { allExercises[it.exerciseId] }
            
            _uiState.value = currentState.copy(
                state = WorkoutState.EXERCISING,
                currentExerciseIndex = nextIndex,
                currentExercise = nextExercise,
                nextExercise = upcomingExercise,
                totalTimeForCurrentStage = nextItem.durationSeconds,
                timeRemainingSeconds = nextItem.durationSeconds
            )
            startTimer()
        } else {
            _uiState.value = currentState.copy(
                state = WorkoutState.FINISHED,
                timeRemainingSeconds = 0
            )
        }
    }

    fun resetWorkout() {
        timerJob?.cancel()
        val firstItem = routineItems.firstOrNull()
        val secondItem = routineItems.getOrNull(1)
        _uiState.value = _uiState.value.copy(
            state = WorkoutState.INITIAL,
            currentExerciseIndex = 0,
            currentExercise = firstItem?.let { allExercises[it.exerciseId] },
            nextExercise = secondItem?.let { allExercises[it.exerciseId] },
            totalTimeForCurrentStage = firstItem?.durationSeconds ?: 0,
            timeRemainingSeconds = firstItem?.durationSeconds ?: 0,
            isPaused = false
        )
    }
}
