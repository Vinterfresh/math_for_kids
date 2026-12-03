package com.kids.multitable

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.kids.multitable.data.StorageRepository
import com.kids.multitable.domain.TrainingEngine
import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.AppState
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.PresentedQuestion
import com.kids.multitable.ui.MultiTableTheme
import com.kids.multitable.ui.ParentScreen
import com.kids.multitable.ui.TrainingScreen
import com.kids.multitable.ui.TrainingUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var repository: StorageRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = StorageRepository(applicationContext)

        setContent {
            MultiTableTheme {
                var appState by remember { mutableStateOf(repository.loadState()) }
                var showParentScreen by remember { mutableStateOf(false) }

                var questionStartMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
                var firstDigitMillis by remember { mutableLongStateOf(0L) }
                var failedCardIdsInSession by remember { mutableStateOf(setOf<String>()) }

                fun createFreshTrainingState(state: AppState): TrainingUiState {
                    val queue = TrainingEngine.buildSessionQueue(state.cards, state.settings)
                    questionStartMillis = System.currentTimeMillis()
                    firstDigitMillis = 0L
                    failedCardIdsInSession = emptySet()
                    return TrainingUiState(
                        queue = queue,
                        currentIndex = 0,
                        superheroCount = state.cards.count { it.status == BoxStatus.SUPERHERO },
                        thinkingCount = state.cards.count { it.status == BoxStatus.THINKING },
                        focusCount = state.cards.count { it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus }
                    )
                }

                var trainingState by remember { mutableStateOf(createFreshTrainingState(appState)) }

                fun persistState(newState: AppState) {
                    val normalized = repository.normalizeFocus(newState)
                    appState = normalized
                    repository.saveState(normalized)
                    trainingState = trainingState.copy(
                        superheroCount = normalized.cards.count { it.status == BoxStatus.SUPERHERO },
                        thinkingCount = normalized.cards.count { it.status == BoxStatus.THINKING },
                        focusCount = normalized.cards.count { it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus }
                    )
                }

                fun vibrateSuccess() {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        manager.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    vibrator.vibrate(VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE))
                }

                fun advanceToNextQuestion(updatedQueue: List<PresentedQuestion>, wasFirstTrySuccess: Boolean) {
                    val nextIdx = trainingState.currentIndex + 1
                    val newFirstTryCount = if (wasFirstTrySuccess) {
                        trainingState.totalCorrectFirstTry + 1
                    } else {
                        trainingState.totalCorrectFirstTry
                    }

                    if (nextIdx >= updatedQueue.size) {
                        val completedState = appState.copy(
                            totalSessionsCompleted = appState.totalSessionsCompleted + 1
                        )
                        persistState(completedState)
                        trainingState = trainingState.copy(
                            queue = updatedQueue,
                            sessionCompleted = true,
                            showSuccessFlash = false,
                            userInput = "",
                            isMemorizeMode = false,
                            memorizePracticeInput = "",
                            totalCorrectFirstTry = newFirstTryCount
                        )
                    } else {
                        questionStartMillis = System.currentTimeMillis()
                        firstDigitMillis = 0L
                        trainingState = trainingState.copy(
                            queue = updatedQueue,
                            currentIndex = nextIdx,
                            userInput = "",
                            isMemorizeMode = false,
                            memorizePracticeInput = "",
                            showSuccessFlash = false,
                            totalCorrectFirstTry = newFirstTryCount
                        )
                    }
                }

                fun triggerErrorOrHint(question: PresentedQuestion) {
                    val updatedCards = appState.cards.map { card ->
                        if (card.id == question.cardId) {
                            TrainingEngine.evaluateAnswer(
                                card = card,
                                isCorrect = false,
                                elapsedMillis = 999_999L,
                                settings = appState.settings,
                                currentSessionNumber = appState.totalSessionsCompleted
                            )
                        } else {
                            card
                        }
                    }
                    persistState(appState.copy(cards = updatedCards))
                    failedCardIdsInSession = failedCardIdsInSession + question.cardId

                    val mutableQueue = trainingState.queue.toMutableList()
                    val cardObj = appState.cards.first { it.id == question.cardId }
                    val repeatQuestion = TrainingEngine.toQuestion(cardObj)
                    val insertPos = (trainingState.currentIndex + 3).coerceAtMost(mutableQueue.size)
                    mutableQueue.add(insertPos, repeatQuestion)

                    trainingState = trainingState.copy(
                        queue = mutableQueue,
                        userInput = "",
                        isMemorizeMode = true,
                        memorizePracticeInput = ""
                    )
                }

                fun handleDigitInput(digit: Int) {
                    val question = trainingState.queue.getOrNull(trainingState.currentIndex) ?: return
                    val expectedStr = question.answer.toString()
                    val expectedLen = expectedStr.length

                    if (trainingState.isMemorizeMode) {
                        val candidate = trainingState.memorizePracticeInput + digit.toString()
                        if (!expectedStr.startsWith(candidate)) {
                            trainingState = trainingState.copy(memorizePracticeInput = "")
                            return
                        }
                        if (candidate.length == expectedLen) {
                            vibrateSuccess()
                            trainingState = trainingState.copy(
                                memorizePracticeInput = candidate,
                                showSuccessFlash = true
                            )
                            lifecycleScope.launch {
                                delay(350L)
                                advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = false)
                            }
                        } else {
                            trainingState = trainingState.copy(memorizePracticeInput = candidate)
                        }
                        return
                    }

                    val now = System.currentTimeMillis()
                    if (trainingState.userInput.isEmpty()) {
                        firstDigitMillis = now
                    }

                    val newInput = trainingState.userInput + digit.toString()
                    if (newInput.length < expectedLen) {
                        trainingState = trainingState.copy(userInput = newInput)
                        return
                    }

                    val isCorrect = (newInput == expectedStr)
                    if (!isCorrect) {
                        triggerErrorOrHint(question)
                        return
                    }

                    val effectiveElapsed = if (appState.settings.measureOnFirstDigit && firstDigitMillis > 0L) {
                        val reactionToFirst = firstDigitMillis - questionStartMillis
                        val secondDigitExtra = (now - firstDigitMillis - 3000L).coerceAtLeast(0L)
                        reactionToFirst + secondDigitExtra
                    } else {
                        now - questionStartMillis
                    }

                    val updatedCards = appState.cards.map { card ->
                        if (card.id == question.cardId) {
                            TrainingEngine.evaluateAnswer(
                                card = card,
                                isCorrect = true,
                                elapsedMillis = effectiveElapsed,
                                settings = appState.settings,
                                currentSessionNumber = appState.totalSessionsCompleted
                            )
                        } else {
                            card
                        }
                    }
                    persistState(appState.copy(cards = updatedCards))

                    vibrateSuccess()
                    trainingState = trainingState.copy(
                        userInput = newInput,
                        showSuccessFlash = true
                    )

                    val wasFirstTry = question.cardId !in failedCardIdsInSession
                    lifecycleScope.launch {
                        delay(380L)
                        advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = wasFirstTry)
                    }
                }

                if (showParentScreen) {
                    ParentScreen(
                        cards = appState.cards,
                        settings = appState.settings,
                        onUpdateSettings = { newSettings: AppSettings ->
                            persistState(appState.copy(settings = newSettings))
                        },
                        onChangeCardStatus = { cardId, newStatus, inFocus ->
                            val updatedCards = appState.cards.map { card ->
                                if (card.id == cardId) {
                                    card.copy(
                                        status = newStatus,
                                        inActiveFocus = inFocus,
                                        consecutiveSuccesses = 0
                                    )
                                } else {
                                    card
                                }
                            }
                            persistState(appState.copy(cards = updatedCards))
                        },
                        onResetBoxes = {
                            val reset = repository.createInitialState().copy(
                                settings = appState.settings,
                                totalSessionsCompleted = appState.totalSessionsCompleted
                            )
                            persistState(reset)
                            trainingState = createFreshTrainingState(reset)
                        },
                        onResetAllProgress = {
                            val fresh = repository.createInitialState()
                            persistState(fresh)
                            trainingState = createFreshTrainingState(fresh)
                        },
                        onBackToTraining = {
                            showParentScreen = false
                            trainingState = createFreshTrainingState(appState)
                        }
                    )
                } else {
                    TrainingScreen(
                        uiState = trainingState,
                        onDigit = { handleDigitInput(it) },
                        onBackspace = {
                            if (trainingState.isMemorizeMode) {
                                trainingState = trainingState.copy(
                                    memorizePracticeInput = trainingState.memorizePracticeInput.dropLast(1)
                                )
                            } else {
                                trainingState = trainingState.copy(
                                    userInput = trainingState.userInput.dropLast(1)
                                )
                            }
                        },
                        onHintRequested = {
                            val question = trainingState.queue.getOrNull(trainingState.currentIndex)
                            if (question != null && !trainingState.isMemorizeMode) {
                                triggerErrorOrHint(question)
                            }
                        },
                        onStartNewSession = {
                            trainingState = createFreshTrainingState(appState)
                        },
                        onOpenParentScreen = {
                            showParentScreen = true
                        }
                    )
                }
            }
        }
    }
}