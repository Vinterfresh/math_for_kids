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
        val cards = mutableListOf<FactCard>()
        for (a in 2..9) {
            for (b in a..9) {
                val isEasyStart = (a == 2 && b <= 5)
                cards.add(
                    FactCard(
                        a = a,
                        b = b,
                        status = if (isEasyStart) BoxStatus.THINKING else BoxStatus.IN_PROGRESS,
                        inActiveFocus = false
                    )
                )
            }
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
            var toRemove = currentFocusCount - targetFocus
            for (i in cards.indices.reversed()) {
                if (toRemove <= 0) break
                if (cards[i].status == BoxStatus.IN_PROGRESS && cards[i].inActiveFocus) {
                    cards[i] = cards[i].copy(inActiveFocus = false)
                    toRemove--
                }
            }
        } else if (currentFocusCount < targetFocus) {
            var toAdd = targetFocus - currentFocusCount
            val candidates = cards.indices
                .filter { cards[it].status == BoxStatus.IN_PROGRESS && !cards[it].inActiveFocus }
                .sortedWith(compareBy({ cards[it].a * cards[it].b }, { cards[it].a }))

            for (idx in candidates) {
                if (toAdd <= 0) break
                cards[idx] = cards[idx].copy(inActiveFocus = true, consecutiveSuccesses = 0)
                toAdd--
            }
        }

        return state.copy(cards = cards)
    }
}