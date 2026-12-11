package com.kids.multitable.domain

import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.AnswerMatcherId
import com.kids.multitable.model.AnswerSubmissionId
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.CardDeck
import com.kids.multitable.model.CardDefinition
import com.kids.multitable.model.CardProgress
import com.kids.multitable.model.DeckProgress
import com.kids.multitable.model.PresentedQuestion
import kotlin.random.Random

object TrainingEngine {
    fun buildSessionQueue(
        deck: CardDeck,
        progress: DeckProgress,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PresentedQuestion> {
        val total = settings.sessionLength.coerceAtLeast(1).coerceAtMost(deck.cards.size)
        val focusPool = deck.cards.filter {
            val cardProgress = progress.cards[it.id] ?: CardProgress()
            cardProgress.status == BoxStatus.IN_PROGRESS && cardProgress.inActiveFocus
        }
        val thinkingPool = deck.cards.filter {
            (progress.cards[it.id] ?: CardProgress()).status == BoxStatus.THINKING
        }
        val superheroPool = deck.cards.filter {
            (progress.cards[it.id] ?: CardProgress()).status == BoxStatus.SUPERHERO
        }
        val superheroReviewMillis =
            deck.superheroReviewDays.coerceIn(1, 30) * 24L * 60L * 60L * 1000L
        val dueSuperheroes = superheroPool.filter {
            val lastReviewedMillis = progress.cards[it.id]?.lastReviewedMillis ?: 0L
            nowMillis - lastReviewedMillis >= superheroReviewMillis
        }

        val sandwichPattern = listOf(false, true, false, false, true)
        val result = mutableListOf<PresentedQuestion>()
        val shuffledFocus = focusPool.shuffled().toMutableList()
        var lastCardId: String? = null
        val remainingCardIds = deck.cards.map { it.id }.toMutableSet()

        repeat(total) { step ->
            val availableFocus = shuffledFocus.filter { it.id in remainingCardIds }
            val wantFocus = sandwichPattern[step % sandwichPattern.size] && shuffledFocus.isNotEmpty()
            val chosen = if (wantFocus && availableFocus.isNotEmpty()) {
                val candidatePool = availableFocus.filter { it.id != lastCardId }.ifEmpty { availableFocus }
                candidatePool.random()
            } else {
                val chosenOther = pickOtherCard(
                    deck = deck,
                    thinkingPool = thinkingPool,
                    dueSuperheroes = dueSuperheroes,
                    superheroPool = superheroPool,
                    focusPool = focusPool,
                    excludeId = lastCardId,
                    availableIds = remainingCardIds
                )
                chosenOther
            }

            remainingCardIds.remove(chosen.id)
            lastCardId = chosen.id
            result += toQuestion(
                card = chosen,
                progress = progress.cards[chosen.id] ?: CardProgress(),
                deck = deck
            )
        }
        return result
    }
    private fun pickOtherCard(
        deck: CardDeck,
        thinkingPool: List<CardDefinition>,
        dueSuperheroes: List<CardDefinition>,
        superheroPool: List<CardDefinition>,
        focusPool: List<CardDefinition>,
        excludeId: String?,
        availableIds: Set<String>
    ): CardDefinition {
        val pool = when {
            dueSuperheroes.isNotEmpty() && Random.nextFloat() < 0.35f -> dueSuperheroes
            thinkingPool.isNotEmpty() && (superheroPool.isEmpty() || Random.nextFloat() < 0.70f) -> thinkingPool
            superheroPool.isNotEmpty() -> superheroPool
            thinkingPool.isNotEmpty() -> thinkingPool
            focusPool.isNotEmpty() -> focusPool
            else -> deck.cards
        }
        val availablePool = pool.filter { it.id in availableIds }
        val filtered = availablePool.filter { it.id != excludeId }.ifEmpty { availablePool }
        val deckFiltered = filtered.ifEmpty {
            deck.cards.filter { it.id in availableIds && it.id != excludeId }
                .ifEmpty { deck.cards.filter { it.id in availableIds }.ifEmpty { deck.cards } }
        }
        return deckFiltered.random()
    }

    fun toQuestion(
        card: CardDefinition,
        progress: CardProgress,
        deck: CardDeck
    ): PresentedQuestion = PresentedQuestion(
        cardId = card.id,
        front = card.front,
        answer = card.answer,
        feedbackText = card.feedbackText,
        keyboardType = deck.keyboardType,
        answerMatcherId = deck.answerMatcherId,
        feedbackStrategyId = deck.feedbackStrategyId,
        wrongAnswerActionId = deck.wrongAnswerActionId,
        answerSubmissionId = deck.answerSubmissionId ?: when (deck.keyboardType) {
            com.kids.multitable.model.KeyboardType.NUMERIC -> AnswerSubmissionId.BY_LENGTH
            com.kids.multitable.model.KeyboardType.GERMAN,
            com.kids.multitable.model.KeyboardType.ENGLISH -> AnswerSubmissionId.BUTTON
        },
        isFromFocus = progress.status == BoxStatus.IN_PROGRESS && progress.inActiveFocus
    )

    fun matchesAnswer(question: PresentedQuestion, entered: String): Boolean =
        when (question.answerMatcherId) {
            AnswerMatcherId.EXACT -> entered == question.answer
        }

    fun evaluateAnswer(
        card: CardProgress,
        isCorrect: Boolean,
        elapsedMillis: Long,
        settings: AppSettings,
        currentSessionNumber: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): CardProgress {
        val tFastMs = settings.tFastSec * 1000L
        val tSlowMs = settings.tSlowSec * 1000L

        if (!isCorrect || elapsedMillis > tSlowMs) {
            return card.copy(
                status = BoxStatus.IN_PROGRESS,
                consecutiveSuccesses = 0,
                lastReviewedMillis = nowMillis,
                lastSessionId = currentSessionNumber
            )
        }

        val isFast = elapsedMillis <= tFastMs
        return when (card.status) {
            BoxStatus.IN_PROGRESS -> {
                val newStreak = card.consecutiveSuccesses + 1
                if (newStreak >= 3) {
                    card.copy(
                        status = BoxStatus.THINKING,
                        inActiveFocus = false,
                        consecutiveSuccesses = 0,
                        lastReviewedMillis = nowMillis,
                        lastSessionId = currentSessionNumber
                    )
                } else {
                    card.copy(
                        consecutiveSuccesses = newStreak,
                        lastReviewedMillis = nowMillis,
                        lastSessionId = currentSessionNumber
                    )
                }
            }

            BoxStatus.THINKING -> {
                if (isFast) {
                    val newStreak = card.consecutiveSuccesses + 1
                    if (newStreak >= 3) {
                        card.copy(
                            status = BoxStatus.SUPERHERO,
                            inActiveFocus = false,
                            consecutiveSuccesses = 0,
                            lastReviewedMillis = nowMillis,
                            lastSessionId = currentSessionNumber
                        )
                    } else {
                        card.copy(
                            consecutiveSuccesses = newStreak,
                            lastReviewedMillis = nowMillis,
                            lastSessionId = currentSessionNumber
                        )
                    }
                } else {
                    card.copy(
                        consecutiveSuccesses = 0,
                        lastReviewedMillis = nowMillis,
                        lastSessionId = currentSessionNumber
                    )
                }
            }

            BoxStatus.SUPERHERO -> {
                if (isFast) {
                    card.copy(
                        lastReviewedMillis = nowMillis,
                        lastSessionId = currentSessionNumber
                    )
                } else {
                    card.copy(
                        status = BoxStatus.THINKING,
                        consecutiveSuccesses = 0,
                        lastReviewedMillis = nowMillis,
                        lastSessionId = currentSessionNumber
                    )
                }
            }
        }
    }
}
