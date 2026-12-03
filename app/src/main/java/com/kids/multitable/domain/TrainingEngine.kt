package com.kids.multitable.domain

import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.FactCard
import com.kids.multitable.model.PresentedQuestion
import kotlin.random.Random

object TrainingEngine {
    private const val SEVEN_DAYS_MILLIS = 7L * 24 * 60 * 60 * 1000L

    fun buildSessionQueue(
        cards: List<FactCard>,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PresentedQuestion> {
        val total = settings.sessionLength
        val focusPool = cards.filter { it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus }
        val thinkingPool = cards.filter { it.status == BoxStatus.THINKING }
        val superheroPool = cards.filter { it.status == BoxStatus.SUPERHERO }
        val dueSuperheroes = superheroPool.filter { nowMillis - it.lastReviewedMillis >= SEVEN_DAYS_MILLIS }

        val sandwichPattern = listOf(false, true, false, false, true)
        val result = mutableListOf<PresentedQuestion>()

        var focusIdx = 0
        val shuffledFocus = focusPool.shuffled().toMutableList()
        var lastCardId: String? = null

        for (step in 0 until total) {
            val wantHard = sandwichPattern[step % sandwichPattern.size] && shuffledFocus.isNotEmpty()

            val chosenCard: FactCard = if (wantHard) {
                if (focusIdx >= shuffledFocus.size) {
                    shuffledFocus.shuffle()
                    focusIdx = 0
                }
                val candidate = shuffledFocus[focusIdx++]
                if (candidate.id == lastCardId && shuffledFocus.size > 1) {
                    shuffledFocus.firstOrNull { it.id != lastCardId } ?: candidate
                } else {
                    candidate
                }
            } else {
                pickEasyOrThinkingCard(
                    thinkingPool = thinkingPool,
                    dueSuperheroes = dueSuperheroes,
                    superheroPool = superheroPool,
                    focusPool = focusPool,
                    excludeId = lastCardId
                )
            }

            lastCardId = chosenCard.id
            result.add(toQuestion(chosenCard))
        }

        return result
    }

    private fun pickEasyOrThinkingCard(
        thinkingPool: List<FactCard>,
        dueSuperheroes: List<FactCard>,
        superheroPool: List<FactCard>,
        focusPool: List<FactCard>,
        excludeId: String?
    ): FactCard {
        val pool = when {
            dueSuperheroes.isNotEmpty() && Random.nextFloat() < 0.35f -> dueSuperheroes
            thinkingPool.isNotEmpty() && (superheroPool.isEmpty() || Random.nextFloat() < 0.70f) -> thinkingPool
            superheroPool.isNotEmpty() -> superheroPool
            thinkingPool.isNotEmpty() -> thinkingPool
            else -> focusPool
        }

        val filtered = pool.filter { it.id != excludeId }
        return (if (filtered.isNotEmpty()) filtered else pool).random()
    }

    fun toQuestion(card: FactCard): PresentedQuestion {
        val swap = card.a != card.b && Random.nextBoolean()
        return PresentedQuestion(
            cardId = card.id,
            left = if (swap) card.b else card.a,
            right = if (swap) card.a else card.b,
            answer = card.product,
            isFromFocus = card.status == BoxStatus.IN_PROGRESS && card.inActiveFocus
        )
    }

    fun evaluateAnswer(
        card: FactCard,
        isCorrect: Boolean,
        elapsedMillis: Long,
        settings: AppSettings,
        currentSessionNumber: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): FactCard {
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