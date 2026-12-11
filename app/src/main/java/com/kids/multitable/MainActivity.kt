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
import androidx.compose.runtime.DisposableEffect
import com.kids.multitable.data.StorageRepository
import com.kids.multitable.domain.TrainingEngine
import com.kids.multitable.model.AppState
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.CardDeck
import com.kids.multitable.model.CardProgress
import com.kids.multitable.model.DeckProgress
import com.kids.multitable.model.WrongAnswerActionId
import com.kids.multitable.model.PresentedQuestion
import com.kids.multitable.model.CardLessonResult
import com.kids.multitable.model.LessonRecord
import com.kids.multitable.model.ActiveLessonSnapshot
import com.kids.multitable.model.AnswerSubmissionId
import com.kids.multitable.ui.DeckSelectionScreen
import com.kids.multitable.ui.MultiTableTheme
import com.kids.multitable.ui.ParentScreen
import com.kids.multitable.ui.TrainingScreen
import com.kids.multitable.ui.TrainingUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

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
                var lessonScreenTimeMillis by remember { mutableStateOf(0L) }
                var screenTimeSegmentStartMillis by remember { mutableStateOf(0L) }
                var lessonStartedAtMillis by remember { mutableStateOf(System.currentTimeMillis()) }

                val selectedDeck = decks.firstOrNull { it.id == selectedDeckId }

                fun startLessonScreenTime() {
                    if (screenTimeSegmentStartMillis == 0L) {
                        screenTimeSegmentStartMillis = System.currentTimeMillis()
                    }
                }

                fun stopLessonScreenTime(): Long {
                    val now = System.currentTimeMillis()
                    if (screenTimeSegmentStartMillis > 0L) {
                        lessonScreenTimeMillis += (now - screenTimeSegmentStartMillis).coerceAtLeast(0L)
                        screenTimeSegmentStartMillis = 0L
                    }
                    return lessonScreenTimeMillis
                }

                fun getProgress(state: AppState, deck: CardDeck): DeckProgress =
                    state.deckProgress[deck.id] ?: repository.createInitialDeckProgress(
                        deck,
                        state.settings.activeFocusSize
                    )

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

                fun persistActiveLesson(deckOverride: CardDeck? = null) {
                    val deck = deckOverride ?: selectedDeck ?: return
                    val progress = getProgress(appState, deck)
                    val snapshot = ActiveLessonSnapshot(
                        deckId = deck.id,
                        cardIds = trainingState.queue.map { it.cardId },
                        currentIndex = trainingState.currentIndex,
                        totalCorrectFirstTry = trainingState.totalCorrectFirstTry,
                        fastCount = trainingState.fastCount,
                        slowCount = trainingState.slowCount,
                        wrongCount = trainingState.wrongCount,
                        cardResults = trainingState.cardResults,
                        failedCardIds = failedCardIdsInSession,
                        screenTimeMillis = lessonScreenTimeMillis +
                            if (screenTimeSegmentStartMillis > 0L) {
                                (System.currentTimeMillis() - screenTimeSegmentStartMillis).coerceAtLeast(0L)
                            } else {
                                0L
                            },
                        userInput = trainingState.userInput,
                        isMemorizeMode = trainingState.isMemorizeMode,
                        memorizePracticeInput = trainingState.memorizePracticeInput,
                        wrongInput = trainingState.wrongInput,
                        showErrorFeedback = trainingState.showErrorFeedback,
                        showAnswerConfirmation = trainingState.showAnswerConfirmation,
                        startedAtMillis = lessonStartedAtMillis
                    )
                    persistState(
                        appState.copy(
                            deckProgress = appState.deckProgress +
                                (deck.id to progress.copy(activeLesson = snapshot))
                        )
                    )
                }

                DisposableEffect(selectedDeckId, showParentScreen, trainingState.sessionCompleted) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME ->
                                if (selectedDeckId != null && !showParentScreen && !trainingState.sessionCompleted) {
                                    startLessonScreenTime()
                                }
                            Lifecycle.Event.ON_PAUSE -> {
                                stopLessonScreenTime()
                                persistActiveLesson()
                            }
                            else -> Unit
                        }
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }

                fun createFreshTrainingState(deck: CardDeck, state: AppState): TrainingUiState {
                    val progress = getProgress(state, deck)
                    val queue = TrainingEngine.buildSessionQueue(deck, progress, state.settings)
                    questionStartMillis = System.currentTimeMillis()
                    firstInputMillis = 0L
                    failedCardIdsInSession = emptySet()
                    lessonScreenTimeMillis = 0L
                    screenTimeSegmentStartMillis = System.currentTimeMillis()
                    lessonStartedAtMillis = System.currentTimeMillis()
                    return TrainingUiState(
                        deckTitle = deck.title,
                        queue = queue,
                        plannedCardCount = queue.size,
                        superheroCount = progress.cards.values.count { it.status == BoxStatus.SUPERHERO },
                        thinkingCount = progress.cards.values.count { it.status == BoxStatus.THINKING },
                        focusCount = progress.cards.values.count {
                            it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus
                        }
                    )
                }

                fun restoreTrainingState(deck: CardDeck, state: AppState): TrainingUiState? {
                    val snapshot = getProgress(state, deck).activeLesson ?: return null
                    val snapshotIds = snapshot.cardIds.filter { id ->
                        deck.cards.any { it.id == id }
                    }.distinct()
                    if (snapshotIds.isEmpty()) return null
                    val progress = getProgress(state, deck)
                    val queue = snapshotIds.mapNotNull { id ->
                        val card = deck.cards.firstOrNull { it.id == id } ?: return@mapNotNull null
                        TrainingEngine.toQuestion(card, progress.cards[id] ?: CardProgress(), deck)
                    }
                    lessonStartedAtMillis = snapshot.startedAtMillis
                    lessonScreenTimeMillis = snapshot.screenTimeMillis
                    screenTimeSegmentStartMillis = System.currentTimeMillis()
                    questionStartMillis = System.currentTimeMillis()
                    firstInputMillis = 0L
                    failedCardIdsInSession = snapshot.failedCardIds
                    return TrainingUiState(
                        deckTitle = deck.title,
                        queue = queue,
                        currentIndex = snapshot.currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)),
                        plannedCardCount = snapshot.cardIds.size,
                        totalCorrectFirstTry = snapshot.totalCorrectFirstTry,
                        fastCount = snapshot.fastCount,
                        slowCount = snapshot.slowCount,
                        wrongCount = snapshot.wrongCount,
                        cardResults = snapshot.cardResults,
                        userInput = snapshot.userInput,
                        isMemorizeMode = snapshot.isMemorizeMode,
                        memorizePracticeInput = snapshot.memorizePracticeInput,
                        wrongInput = snapshot.wrongInput,
                        showErrorFeedback = snapshot.showErrorFeedback,
                        showAnswerConfirmation = snapshot.showAnswerConfirmation,
                        superheroCount = progress.cards.values.count { it.status == BoxStatus.SUPERHERO },
                        thinkingCount = progress.cards.values.count { it.status == BoxStatus.THINKING },
                        focusCount = progress.cards.values.count {
                            it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus
                        }
                    )
                }

                fun recordAttempt(question: PresentedQuestion, isFast: Boolean?, isWrong: Boolean) {
                    val deck = selectedDeck ?: return
                    val oldResult = trainingState.cardResults[question.cardId]
                    val definition = deck.cards.firstOrNull { it.id == question.cardId }
                    val result = (oldResult ?: CardLessonResult(
                        cardId = question.cardId,
                        front = definition?.front.orEmpty(),
                        answer = definition?.answer.orEmpty()
                    )).copy(
                        fastAttempts = oldResult?.fastAttempts?.plus(if (isWrong == false && isFast == true) 1 else 0)
                            ?: if (isWrong == false && isFast == true) 1 else 0,
                        slowAttempts = oldResult?.slowAttempts?.plus(if (isWrong == false && isFast == false) 1 else 0)
                            ?: if (isWrong == false && isFast == false) 1 else 0,
                        wrongAttempts = oldResult?.wrongAttempts?.plus(if (isWrong) 1 else 0)
                            ?: if (isWrong) 1 else 0
                    )
                    trainingState = trainingState.copy(
                        cardResults = trainingState.cardResults + (question.cardId to result),
                        fastCount = trainingState.fastCount + if (isWrong == false && isFast == true) 1 else 0,
                        slowCount = trainingState.slowCount + if (isWrong == false && isFast == false) 1 else 0,
                        wrongCount = trainingState.wrongCount + if (isWrong) 1 else 0
                    )
                    persistActiveLesson()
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
                        val finalScreenTimeMillis = stopLessonScreenTime()
                        val progress = getProgress(appState, deck)
                        val completedProgress = progress.copy(
                            totalSessionsCompleted = progress.totalSessionsCompleted + 1
                        )
                        val newSessionNumber = completedProgress.totalSessionsCompleted
                        val problemCard = trainingState.cardResults.values
                            .filter { it.wrongAttempts > 0 || it.slowAttempts > 0 }
                            .maxWithOrNull(
                                compareBy<CardLessonResult> { it.problemScore }
                                    .thenBy { it.wrongAttempts }
                            )
                        val lesson = LessonRecord(
                            id = "${deck.id}-$newSessionNumber",
                            completedAtMillis = System.currentTimeMillis(),
                            plannedCardCount = trainingState.plannedCardCount,
                            screenTimeMillis = finalScreenTimeMillis,
                            fastCount = trainingState.fastCount,
                            slowCount = trainingState.slowCount,
                            wrongCount = trainingState.wrongCount,
                            problemCard = problemCard
                        )
                        val withHistory = completedProgress.copy(
                            sessionHistory = (listOf(lesson) + progress.sessionHistory)
                                .sortedByDescending { it.completedAtMillis }
                                .take(30),
                            activeLesson = null
                        )
                        persistState(
                            appState.copy(
                                deckProgress = appState.deckProgress + (deck.id to withHistory)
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
                        persistActiveLesson()
                    }
                }

                fun finalizeInterruptedLesson() {
                    val deck = selectedDeck ?: return
                    val finalScreenTimeMillis = stopLessonScreenTime()
                    val progress = getProgress(appState, deck)
                    val completedProgress = progress.copy(
                        totalSessionsCompleted = progress.totalSessionsCompleted + 1,
                        activeLesson = null
                    )
                    val newSessionNumber = completedProgress.totalSessionsCompleted
                    val problemCard = trainingState.cardResults.values
                        .filter { it.wrongAttempts > 0 || it.slowAttempts > 0 }
                        .maxWithOrNull(
                            compareBy<CardLessonResult> { it.problemScore }
                                .thenBy { it.wrongAttempts }
                        )
                    val lesson = LessonRecord(
                        id = "${deck.id}-$newSessionNumber",
                        completedAtMillis = System.currentTimeMillis(),
                        plannedCardCount = trainingState.plannedCardCount,
                        screenTimeMillis = finalScreenTimeMillis,
                        fastCount = trainingState.fastCount,
                        slowCount = trainingState.slowCount,
                        wrongCount = trainingState.wrongCount,
                        interrupted = true,
                        problemCard = problemCard
                    )
                    val withHistory = completedProgress.copy(
                        sessionHistory = (listOf(lesson) + progress.sessionHistory)
                            .sortedByDescending { it.completedAtMillis }
                            .take(30)
                    )
                    persistState(
                        appState.copy(
                            deckProgress = appState.deckProgress + (deck.id to withHistory)
                        )
                    )
                    trainingState = trainingState.copy(
                        sessionCompleted = true,
                        showSuccessFlash = false,
                        userInput = "",
                        isMemorizeMode = false,
                        memorizePracticeInput = "",
                        wrongInput = "",
                        showErrorFeedback = false,
                        showAnswerConfirmation = false
                    )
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
                    recordAttempt(question, isFast = null, isWrong = true)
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

                    trainingState = trainingState.copy(
                        userInput = "",
                        isMemorizeMode = question.wrongAnswerActionId != WrongAnswerActionId.RETRY_INPUT,
                        memorizePracticeInput = "",
                        wrongInput = incorrectInput.orEmpty(),
                        showErrorFeedback = incorrectInput != null,
                        showAnswerConfirmation =
                            question.wrongAnswerActionId == WrongAnswerActionId.REVEAL_AND_CONFIRM
                    )
                    persistActiveLesson()
                }

                fun submitTypedAnswer(question: PresentedQuestion, candidate: String) {
                    val now = System.currentTimeMillis()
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
                    val isFast = elapsed <= appState.settings.tFastSec * 1000L
                    recordAttempt(question, isFast = isFast, isWrong = false)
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
                    persistActiveLesson()

                    val firstTry = question.cardId !in failedCardIdsInSession
                    lifecycleScope.launch {
                        delay(380L)
                        advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = firstTry)
                    }
                }

                fun submitCurrentAnswer() {
                    val question = trainingState.queue.getOrNull(trainingState.currentIndex) ?: return
                    if (trainingState.isMemorizeMode) {
                        val candidate = trainingState.memorizePracticeInput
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
                        } else if (candidate.isNotEmpty()) {
                            trainingState = trainingState.copy(memorizePracticeInput = "")
                        }
                        return
                    }
                    if (trainingState.userInput.isEmpty()) return
                    submitTypedAnswer(question, trainingState.userInput)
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
                        if (question.answerSubmissionId == AnswerSubmissionId.BY_LENGTH) {
                            if (TrainingEngine.matchesAnswer(question, candidate)) {
                                submitCurrentAnswer()
                            } else if (candidate.length == expected.length) {
                                trainingState = trainingState.copy(memorizePracticeInput = "")
                            } else {
                                trainingState = trainingState.copy(memorizePracticeInput = candidate)
                            }
                        } else {
                            trainingState = trainingState.copy(memorizePracticeInput = candidate)
                        }
                        persistActiveLesson()
                        return
                    }

                    if (currentInput.isEmpty()) firstInputMillis = System.currentTimeMillis()
                    if (question.answerSubmissionId == AnswerSubmissionId.BUTTON) {
                        trainingState = trainingState.copy(userInput = candidate)
                        persistActiveLesson()
                        return
                    }
                    if (candidate.length < expected.length) {
                        trainingState = trainingState.copy(userInput = candidate)
                        persistActiveLesson()
                        return
                    }
                    submitTypedAnswer(question, candidate)
                }

                when {
                    selectedDeck == null -> DeckSelectionScreen(
                        decks = decks,
                        onDeckSelected = { deck ->
                            selectedDeckId = deck.id
                            trainingState = restoreTrainingState(deck, appState)
                                ?: createFreshTrainingState(deck, appState)
                            persistActiveLesson(deck)
                        }
                    )
                    showParentScreen -> ParentScreen(
                        deck = selectedDeck,
                        progress = getProgress(appState, selectedDeck),
                        settings = appState.settings,
                        onUpdateSettings = { newSettings ->
                            persistState(appState.copy(settings = newSettings))
                        },
                        onUpdateHistoryDays = { historyDays ->
                            val progress = getProgress(appState, selectedDeck)
                            persistState(
                                appState.copy(
                                    deckProgress = appState.deckProgress +
                                        (selectedDeck.id to progress.copy(
                                            historyDays = historyDays.coerceIn(1, 30)
                                        ))
                                )
                            )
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
                            ).copy(
                                historyDays = progress.historyDays,
                                sessionHistory = progress.sessionHistory,
                                activeLesson = null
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
                            startLessonScreenTime()
                            trainingState = restoreTrainingState(selectedDeck, appState)
                                ?: createFreshTrainingState(selectedDeck, appState)
                        },
                        onSwitchDeck = {
                            showParentScreen = false
                            stopLessonScreenTime()
                            persistActiveLesson()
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
                            persistActiveLesson()
                        },
                        onSubmitAnswer = ::submitCurrentAnswer,
                        onEndLesson = ::finalizeInterruptedLesson,
                        onConfirmAnswer = {
                            advanceToNextQuestion(trainingState.queue, wasFirstTrySuccess = false)
                        },
                        onStartNewSession = {
                            selectedDeck?.let { deck ->
                                val progress = getProgress(appState, deck)
                                persistState(
                                    appState.copy(
                                        deckProgress = appState.deckProgress +
                                            (deck.id to progress.copy(activeLesson = null))
                                    )
                                )
                                trainingState = createFreshTrainingState(deck, appState)
                                persistActiveLesson()
                            }
                        },
                        onOpenParentScreen = {
                            stopLessonScreenTime()
                            persistActiveLesson()
                            showParentScreen = true
                        }
                    )
                }
            }
        }
    }
}
