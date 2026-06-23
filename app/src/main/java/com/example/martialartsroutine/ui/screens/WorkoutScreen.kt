package com.example.martialartsroutine.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.martialartsroutine.ui.utils.KeepScreenOn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    modifier: Modifier = Modifier,
    viewModel: WorkoutViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Экран должен оставаться включенным во время упражнения и отдыха
    if (uiState.state == WorkoutState.EXERCISING || uiState.state == WorkoutState.RESTING) {
        KeepScreenOn()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (uiState.state) {
                WorkoutState.INITIAL -> InitialStateView(onStart = { viewModel.startWorkout() })
                WorkoutState.FINISHED -> FinishedStateView(onRestart = { viewModel.resetWorkout() })
                else -> ActiveWorkoutView(
                    uiState = uiState,
                    onPauseToggle = { viewModel.togglePause() },
                    onSkip = { viewModel.skipCurrentStage() }
                )
            }
        }
    }
}

@Composable
fun InitialStateView(onStart: () -> Unit) {
    Text(
        text = "Боевая тренировка",
        fontSize = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Подготовьтесь. Мы начинаем с боя с тенью.",
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(64.dp))
    Button(
        onClick = onStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Text("НАЧАТЬ ТРЕНИРОВКУ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ColumnScope.ActiveWorkoutView(
    uiState: WorkoutUiState,
    onPauseToggle: () -> Unit,
    onSkip: () -> Unit
) {
    val isResting = uiState.state == WorkoutState.RESTING
    val progress = if (uiState.totalTimeForCurrentStage > 0) {
        uiState.timeRemainingSeconds.toFloat() / uiState.totalTimeForCurrentStage.toFloat()
    } else 0f

    val mainColor = if (isResting) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

    // Progress Indicator & Timer
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(280.dp)
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
            color = mainColor,
            strokeWidth = 12.dp,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatTime(uiState.timeRemainingSeconds),
                fontSize = 72.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground
            )
            AnimatedContent(targetState = isResting, label = "StateLabel") { rest ->
                Text(
                    text = if (rest) "ОТДЫХ" else "РАБОТА",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = mainColor,
                    letterSpacing = 2.sp
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(48.dp))

    val displayExercise = if (isResting) uiState.nextExercise else uiState.currentExercise

    // Exercise Info
    Text(
        text = if (isResting) "Следующее:" else displayExercise?.name ?: "",
        fontSize = 20.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (isResting) {
        Text(
            text = displayExercise?.name ?: "Завершение",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
    } else {
        Text(
            text = displayExercise?.description ?: "",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
    
    // Показ анимации Lottie
    val animResString = displayExercise?.animationRes
    if (!animResString.isNullOrEmpty()) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val resId = context.resources.getIdentifier(animResString, "raw", context.packageName)
        if (resId != 0) {
            val composition by com.airbnb.lottie.compose.rememberLottieComposition(com.airbnb.lottie.compose.LottieCompositionSpec.RawRes(resId))
            com.airbnb.lottie.compose.LottieAnimation(
                composition = composition,
                iterations = com.airbnb.lottie.compose.LottieConstants.IterateForever,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(top = 16.dp)
            )
        }
    }

    Spacer(modifier = Modifier.weight(1f))

    // Controls
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        IconButton(
            onClick = onPauseToggle,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Icon(
                imageVector = if (uiState.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                contentDescription = "Пауза/Старт",
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.width(32.dp))
        IconButton(
            onClick = onSkip,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Пропустить",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
fun FinishedStateView(onRestart: () -> Unit) {
    Text(
        text = "\uD83C\uDF89",
        fontSize = 80.sp
    )
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "Тренировка завершена!",
        fontSize = 28.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = "Отличная работа, чемпион.",
        fontSize = 16.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(modifier = Modifier.height(64.dp))
    Button(
        onClick = onRestart,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = MaterialTheme.shapes.large
    ) {
        Text("НА ГЛАВНУЮ", fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}
