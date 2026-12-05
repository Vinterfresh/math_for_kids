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
    val totalSessionsCompleted: Int = 0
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
    val isFromFocus: Boolean
)
