package com.kids.multitable.data

import android.content.Context
import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.AppState
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.FactCard
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class StorageRepository(context: Context) {
    private val file = File(context.filesDir, "multitable_state_v1.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadState(): AppState {
        if (!file.exists()) {
            val initial = createInitialState()
            saveState(initial)
            return initial
        }
        return try {
            val parsed = json.decodeFromString<AppState>(file.readText())
            if (parsed.cards.size != 36) createInitialState() else normalizeFocus(parsed)
        } catch (e: Exception) {
            val initial = createInitialState()
            saveState(initial)
            initial
        }
    }

    fun saveState(state: AppState) {
        val normalized = normalizeFocus(state)
        val tmpFile = File(file.parentFile, "${file.name}.tmp")
        tmpFile.writeText(json.encodeToString(normalized))
        tmpFile.renameTo(file)
    }

    fun createInitialState(): AppState {
        val allCards = mutableListOf<FactCard>()
        for (a in 2..9) {
            for (b in a..9) {
                allCards.add(FactCard(a = a, b = b))
            }
        }

        val thinkingIds = allCards
            .groupBy { it.a }
            .values
            .map { row -> row.random() }
            .shuffled()
            .take(4)
            .map { it.id }
            .toSet()
        val cards = allCards.map { card ->
            card.copy(status = if (card.id in thinkingIds) BoxStatus.THINKING else BoxStatus.IN_PROGRESS)
        }

        return normalizeFocus(AppState(cards = cards, settings = AppSettings()))
    }

    fun normalizeFocus(state: AppState): AppState {
        val targetFocus = state.settings.activeFocusSize.coerceIn(2, 5)
        val cards = state.cards.map {
            if (it.status != BoxStatus.IN_PROGRESS && it.inActiveFocus) {
                it.copy(inActiveFocus = false)
            } else {
                it
            }
        }.toMutableList()

        val currentFocusCount = cards.count { it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus }
        if (currentFocusCount > targetFocus) {
            val toRemove = currentFocusCount - targetFocus
            cards.indices
                .filter { cards[it].status == BoxStatus.IN_PROGRESS && cards[it].inActiveFocus }
                .shuffled()
                .take(toRemove)
                .forEach { index ->
                    cards[index] = cards[index].copy(inActiveFocus = false)
                }
        } else if (currentFocusCount < targetFocus) {
            val toAdd = targetFocus - currentFocusCount
            cards.indices
                .filter { cards[it].status == BoxStatus.IN_PROGRESS && !cards[it].inActiveFocus }
                .shuffled()
                .take(toAdd)
                .forEach { index ->
                    cards[index] = cards[index].copy(inActiveFocus = true, consecutiveSuccesses = 0)
                }
        }

        return state.copy(cards = cards)
    }
}