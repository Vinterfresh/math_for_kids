package com.kids.multitable.model

import kotlinx.serialization.Serializable

@Serializable
enum class KeyboardType {
    NUMERIC,
    GERMAN,
    ENGLISH
}

@Serializable
enum class AnswerMatcherId {
    EXACT
}

@Serializable
enum class FeedbackStrategyId {
    STATIC_TEXT,
    HIGHLIGHT_DIFFERENCES
}

@Serializable
enum class WrongAnswerActionId {
    RETRY_INPUT,
    REVEAL_AND_CONFIRM,
    REVEAL_AND_RETYPE
}

@Serializable
enum class AnswerSubmissionId {
    BY_LENGTH,
    BUTTON
}

@Serializable
enum class BoxStatus {
    SUPERHERO,
    THINKING,
    IN_PROGRESS
}

@Serializable
data class CardDefinition(
    val id: String,
    val front: String,
    val answer: String,
    val feedbackText: String? = null
)

@Serializable
data class CardDeck(
    val id: String,
    val title: String,
    val keyboardType: KeyboardType,
    val answerMatcherId: AnswerMatcherId = AnswerMatcherId.EXACT,
    val feedbackStrategyId: FeedbackStrategyId = FeedbackStrategyId.STATIC_TEXT,
    val wrongAnswerActionId: WrongAnswerActionId = WrongAnswerActionId.REVEAL_AND_RETYPE,
    val answerSubmissionId: AnswerSubmissionId? = null,
    val superheroReviewDays: Int = 7,
    val cards: List<CardDefinition>
)

@Serializable
data class CardProgress(
    val status: BoxStatus = BoxStatus.IN_PROGRESS,
    val inActiveFocus: Boolean = false,
    val consecutiveSuccesses: Int = 0,
    val lastReviewedMillis: Long = 0L,
    val lastSessionId: Int = -1
)

@Serializable
data class DeckProgress(
    val orderedCardIds: List<String> = emptyList(),
    val cards: Map<String, CardProgress> = emptyMap(),
    val totalSessionsCompleted: Int = 0,
    val historyDays: Int = 10,
    val sessionHistory: List<LessonRecord> = emptyList(),
    val activeLesson: ActiveLessonSnapshot? = null
)

@Serializable
data class ActiveLessonSnapshot(
    val deckId: String,
    val cardIds: List<String>,
    val currentIndex: Int = 0,
    val totalCorrectFirstTry: Int = 0,
    val fastCount: Int = 0,
    val slowCount: Int = 0,
    val wrongCount: Int = 0,
    val cardResults: Map<String, CardLessonResult> = emptyMap(),
    val failedCardIds: Set<String> = emptySet(),
    val screenTimeMillis: Long = 0L,
    val userInput: String = "",
    val isMemorizeMode: Boolean = false,
    val memorizePracticeInput: String = "",
    val wrongInput: String = "",
    val showErrorFeedback: Boolean = false,
    val showAnswerConfirmation: Boolean = false,
    val startedAtMillis: Long
)

@Serializable
data class CardLessonResult(
    val cardId: String,
    val front: String,
    val answer: String,
    val fastAttempts: Int = 0,
    val slowAttempts: Int = 0,
    val wrongAttempts: Int = 0
) {
    val problemScore: Int
        get() = wrongAttempts * 10 + slowAttempts
}

@Serializable
data class LessonRecord(
    val id: String,
    val completedAtMillis: Long,
    val plannedCardCount: Int,
    val screenTimeMillis: Long = 0L,
    val fastCount: Int,
    val slowCount: Int,
    val wrongCount: Int,
    val interrupted: Boolean = false,
    val problemCard: CardLessonResult? = null
)

@Serializable
data class AppSettings(
    val tFastSec: Int = 6,
    val tSlowSec: Int = 12,
    val sessionLength: Int = 15,
    val activeFocusSize: Int = 3,
    val measureOnFirstInput: Boolean = true
)

@Serializable
data class AppState(
    val deckProgress: Map<String, DeckProgress> = emptyMap(),
    val settings: AppSettings = AppSettings()
)

data class PresentedQuestion(
    val cardId: String,
    val front: String,
    val answer: String,
    val feedbackText: String?,
    val keyboardType: KeyboardType,
    val answerMatcherId: AnswerMatcherId,
    val feedbackStrategyId: FeedbackStrategyId,
    val wrongAnswerActionId: WrongAnswerActionId,
    val answerSubmissionId: AnswerSubmissionId,
    val isFromFocus: Boolean
)
