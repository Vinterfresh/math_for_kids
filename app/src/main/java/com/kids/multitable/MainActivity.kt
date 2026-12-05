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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kids.multitable.data.StorageRepository
import com.kids.multitable.domain.TrainingEngine
import com.kids.multitable.model.AppState
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.CardDeck
import com.kids.multitable.model.CardProgress
import com.kids.multitable.model.DeckProgress
import com.kids.multitable.model.WrongAnswerActionId
import com.kids.multitable.model.PresentedQuestion
import com.kids.multitable.ui.DeckSelectionScreen
import com.kids.multitable.ui.MultiTableTheme
import com.kids.multitable.ui.ParentScreen
import com.kids.multitable.ui.TrainingScreen
import com.kids.multitable.ui.TrainingUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope

class MainActivity : ComponentActivity() {
    private lateinit var repository: StorageRepository
    private lateinit var decks: List<CardDeck>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        repository = StorageRepository(applicationContext)
        decks = repository.loadDecks()

        setContent {
            MultiTableTheme {
                var appState by remember { mutableStateOf(repository.loadState(decks)) }
                var selectedDeckId by remember { mutableStateOf<String?>(null) }
                var showParentScreen by remember { mutableStateOf(false) }
                var questionStartMillis by remember { mutableStateOf(System.currentTimeMillis()) }
                var firstInputMillis by remember { mutableStateOf(0L) }
                var failedCardIdsInSession by remember { mutableStateOf(setOf<String>()) }
                var trainingState by remember { mutableStateOf(TrainingUiState()) }

                val selectedDeck = decks.firstOrNull { it.id == selectedDeckId }

                fun getProgress(state: AppState, deck: CardDeck): DeckProgress =
                    state.deckProgress[deck.id] ?: repository.createInitialDeckProgress(
                        deck,
                        state.settings.activeFocusSize
                    )

                fun createFreshTrainingState(deck: CardDeck, state: AppState): TrainingUiState {
                    val progress = getProgress(state, deck)
                    val queue = TrainingEngine.buildSessionQueue(deck, progress, state.settings)
                    questionStartMillis = System.currentTimeMillis()
                    firstInputMillis = 0L
                    failedCardIdsInSession = emptySet()
                    return TrainingUiState(
                        deckTitle = deck.title,
                        queue = queue,
                        superheroCount = progress.cards.values.count { it.status == BoxStatus.SUPERHERO },
                        thinkingCount = progress.cards.values.count { it.status == BoxStatus.THINKING },
                        focusCount = progress.cards.values.count {
                            it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus
                        }
                    )
                }

                fun persistState(newState: AppState) {
                    val normalized = repository.normalizeState(newState, decks)
                    repository.saveState(normalized, decks)
                    appState = normalized
                    selectedDeck?.let { deck ->
                        val progress = getProgress(normalized, deck)
                        trainingState = trainingState.copy(
                            superheroCount = progress.cards.values.count { it.status == BoxStatus.SUPERHERO },
                            thinkingCount = progress.cards.values.count { it.status == BoxStatus.THINKING },
                            focusCount = progress.cards.values.count {
                                it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus
                            }
                        )
                    }
                }

                fun vibrateSuccess() {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                        manager.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                }

                fun advanceToNextQuestion(updatedQueue: List<PresentedQuestion>, wasFirstTrySuccess: Boolean) {
                    val nextIndex = trainingState.currentIndex + 1
                    val firstTryCount = trainingState.totalCorrectFirstTry +
                        if (wasFirstTrySuccess) 1 else 0

                    if (nextIndex >= updatedQueue.size) {
                        val deck = selectedDeck ?: return
                        val progress = getProgress(appState, deck)
                        val completedProgress = progress.copy(
                            totalSessionsCompleted = progress.totalSessionsCompleted + 1
                        )
                        persistState(
                            appState.copy(
                                deckProgress = appState.deckProgress + (deck.id to completedProgress)
                            )
                        )
                        trainingState = trainingState.copy(
                            queue = updatedQueue,
                            sessionCompleted = true,
                            showSuccessFlash = false,
                            userInput = "",
                            isMemorizeMode = false,
                            memorizePracticeInput = "",
                            wrongInput = "",
                            showErrorFeedback = false,
                            showAnswerConfirmation = false,
                            totalCorrectFirstTry = firstTryCount
                        )
                    } else {
                        questionStartMillis = System.currentTimeMillis()
                        firstInputMillis = 0L
                        trainingState = trainingState.copy(
                            queue = updatedQueue,
                            currentIndex = nextIndex,
                            userInput = "",
                            isMemorizeMode = false,
                            memorizePracticeInput = "",
                            wrongInput = "",
                            showErrorFeedback = false,
                            showAnswerConfirmation = false,
                            showSuccessFlash = false,
                            totalCorrectFirstTry = firstTryCount
                        )
                    }
                }

                fun updateCardProgress(deck: CardDeck, cardId: String, cardProgress: CardProgress) {
                    val deckProgress = getProgress(appState, deck)
                    val updatedDeckProgress = deckProgress.copy(
                        cards = deckProgress.cards + (cardId to cardProgress)
                    )
                    persistState(
                        appState.copy(
                            deckProgress = appState.deckProgress + (deck.id to updatedDeckProgress)
                        )
                    )
                }

                fun triggerErrorOrHint(question: PresentedQuestion, incorrectInput: String? = null) {
                    val deck = selectedDeck ?: return
                    val deckProgress = getProgress(appState, deck)
                    val oldProgress = deckProgress.cards[question.cardId] ?: CardProgress()
                    updateCardProgress(
                        deck,
                        question.cardId,
                        TrainingEngine.evaluateAnswer(
                            card = oldProgress,
                            isCorrect = false,
                            elapsedMillis = Long.MAX_VALUE,
                            settings = appState.settings,
                            currentSessionNumber = deckProgress.totalSessionsCompleted
                        )
                    )
                    failedCardIdsInSession = failedCardIdsInSession + question.cardId

                    val definition = deck.cards.first { it.id == question.cardId }
                    val currentProgress = getProgress(appState, deck).cards[question.cardId] ?: CardProgress()
                    val updatedQueue = trainingState.queue.toMutableList()
                    val repeatQuestion = TrainingEngine.toQuestion(definition, currentProgress, deck)
                    val insertPosition = (trainingState.currentIndex + 3).coerceAtMost(updatedQueue.size)
                    updatedQueue.add(insertPosition, repeatQuestion)

                    trainingState = trainingState.copy(
                        queue = updatedQueue,
                        userInput = "",
                        isMemorizeMode = question.wrongAnswerActionId != WrongAnswerActionId.RETRY_INPUT,
                        memorizePracticeInput = "",
                        wrongInput = incorrectInput.orEmpty(),
                        showErrorFeedback = incorrectInput != null,
                        showAnswerConfirmation =
                            question.wrongAnswerActionId == WrongAnswerActionId.REVEAL_AND_CONFIRM
                    )
                }

                fun handleTextInput(text: String) {
                    val question = trainingState.queue.getOrNull(trainingState.currentIndex) ?: return
                    val expected = question.answer
                    val currentInput = if (trainingState.isMemorizeMode) {
                        trainingState.memorizePracticeInput
                    } else {
                        trainingState.userInput
                    }
                    val candidate = currentInput + text
                    if (candidate.length > expected.length) return

                    if (trainingState.isMemorizeMode) {
                        if (TrainingEngine.matchesAnswer(question, candidate)) {
                            vibrateSuccess()
                            trainingState = trainingState.copy(
                                memorizePracticeInput = candidate,
                                showSuccessFlash = true
                            )
                            lifecycleScope.launch {
                                delay(350L)
                                advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = false)
                            }
                        } else if (candidate.length == expected.length) {
                            trainingState = trainingState.copy(memorizePracticeInput = "")
                        } else {
                            trainingState = trainingState.copy(memorizePracticeInput = candidate)
                        }
                        return
                    }

                    val now = System.currentTimeMillis()
                    if (currentInput.isEmpty()) firstInputMillis = now
                    if (candidate.length < expected.length) {
                        trainingState = trainingState.copy(userInput = candidate)
                        return
                    }
                    if (!TrainingEngine.matchesAnswer(question, candidate)) {
                        triggerErrorOrHint(question, incorrectInput = candidate)
                        return
                    }

                    val elapsed = when {
                        !appState.settings.measureOnFirstInput -> now - questionStartMillis
                        question.keyboardType == com.kids.multitable.model.KeyboardType.NUMERIC &&
                            firstInputMillis > 0L -> {
                            val reaction = firstInputMillis - questionStartMillis
                            val typing = (now - firstInputMillis - 3000L).coerceAtLeast(0L)
                            reaction + typing
                        }
                        firstInputMillis > 0L -> now - firstInputMillis
                        else -> now - questionStartMillis
                    }
                    val deck = selectedDeck ?: return
                    val deckProgress = getProgress(appState, deck)
                    val oldProgress = deckProgress.cards[question.cardId] ?: CardProgress()
                    updateCardProgress(
                        deck,
                        question.cardId,
                        TrainingEngine.evaluateAnswer(
                            card = oldProgress,
                            isCorrect = true,
                            elapsedMillis = elapsed,
                            settings = appState.settings,
                            currentSessionNumber = deckProgress.totalSessionsCompleted
                        )
                    )
                    vibrateSuccess()
                    trainingState = trainingState.copy(userInput = candidate, showSuccessFlash = true)

                    val firstTry = question.cardId !in failedCardIdsInSession
                    lifecycleScope.launch {
                        delay(380L)
                        advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = firstTry)
                    }
                }

                when {
                    selectedDeck == null -> DeckSelectionScreen(
                        decks = decks,
                        onDeckSelected = { deck ->
                            selectedDeckId = deck.id
                            trainingState = createFreshTrainingState(deck, appState)
                        }
                    )
                    showParentScreen -> ParentScreen(
                        deck = selectedDeck,
                        progress = getProgress(appState, selectedDeck),
                        settings = appState.settings,
                        onUpdateSettings = { newSettings ->
                            persistState(appState.copy(settings = newSettings))
                        },
                        onChangeCardStatus = { cardId, status, inFocus ->
                            val progress = getProgress(appState, selectedDeck)
                            val oldCard = progress.cards[cardId] ?: CardProgress()
                            updateCardProgress(
                                selectedDeck,
                                cardId,
                                oldCard.copy(
                                    status = status,
                                    inActiveFocus = inFocus,
                                    consecutiveSuccesses = 0
                                )
                            )
                        },
                        onResetBoxes = {
                            val progress = getProgress(appState, selectedDeck)
                            val reset = repository.createInitialDeckProgress(
                                selectedDeck,
                                appState.settings.activeFocusSize,
                                progress.totalSessionsCompleted
                            )
                            persistState(
                                appState.copy(
                                    deckProgress = appState.deckProgress + (selectedDeck.id to reset)
                                )
                            )
                            trainingState = createFreshTrainingState(selectedDeck, appState)
                        },
                        onBackToTraining = {
                            showParentScreen = false
                            trainingState = createFreshTrainingState(selectedDeck, appState)
                        },
                        onSwitchDeck = {
                            showParentScreen = false
                            selectedDeckId = null
                        }
                    )
                    else -> TrainingScreen(
                        uiState = trainingState,
                        onTextInput = ::handleTextInput,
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
                            trainingState.queue.getOrNull(trainingState.currentIndex)?.let {
                                triggerErrorOrHint(it)
                            }
                        },
                        onConfirmAnswer = {
                            advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = false)
                        },
                        onStartNewSession = {
                            selectedDeck?.let { trainingState = createFreshTrainingState(it, appState) }
                        },
                        onOpenParentScreen = { showParentScreen = true }
                    )
                }
            }
        }
    }
}
