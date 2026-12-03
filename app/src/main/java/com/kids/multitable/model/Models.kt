package com.kids.multitable.model

import kotlinx.serialization.Serializable

@Serializable
enum class BoxStatus {
    SUPERHERO,
    THINKING,
    IN_PROGRESS
}

@Serializable
data class FactCard(
    val a: Int,
    val b: Int,
    val status: BoxStatus = BoxStatus.IN_PROGRESS,
    val inActiveFocus: Boolean = false,
    val consecutiveSuccesses: Int = 0,
    val lastReviewedMillis: Long = 0L,
    val lastSessionId: Int = -1
) {
    val id: String get() = "${a}x${b}"
    val product: Int get() = a * b
    val expectedDigits: Int get() = product.toString().length
}

@Serializable
data class AppSettings(
    val tFastSec: Int = 6,
    val tSlowSec: Int = 12,
    val sessionLength: Int = 15,
    val activeFocusSize: Int = 3,
    val measureOnFirstDigit: Boolean = true
)

@Serializable
data class AppState(
    val cards: List<FactCard> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val totalSessionsCompleted: Int = 0
)

data class PresentedQuestion(
    val cardId: String,
    val left: Int,
    val right: Int,
    val answer: Int,
    val isFromFocus: Boolean
)