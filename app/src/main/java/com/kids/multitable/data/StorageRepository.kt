package com.kids.multitable.data

import android.content.Context
import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.AppState
import com.kids.multitable.model.CardDeck
import com.kids.multitable.model.CardProgress
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.DeckProgress
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class StorageRepository(context: Context) {
    private companion object {
        const val DEFAULT_HISTORY_DAYS = 10
    }

    private val assets = context.assets
    private val file = File(context.filesDir, "card_learning_state_v0.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadDecks(): List<CardDeck> {
        val deckFiles = assets.list("decks")
            ?.filter { it.endsWith(".json", ignoreCase = true) }
            ?.sorted()
            ?: error("Unable to list deck resources")
        require(deckFiles.isNotEmpty()) { "No deck resources were found" }

        val decks = deckFiles.map { name ->
            assets.open("decks/$name").bufferedReader(Charsets.UTF_8).use {
                json.decodeFromString<CardDeck>(it.readText())
            }.also(::validateDeck)
        }
        require(decks.map { it.id }.distinct().size == decks.size) {
            "Deck IDs must be unique"
        }
        return decks
    }

    fun loadState(decks: List<CardDeck>): AppState {
        val storedState = if (file.exists()) {
            json.decodeFromString<AppState>(file.readText())
        } else {
            AppState()
        }
        val normalized = normalizeState(storedState, decks)
        if (!file.exists() || normalized != storedState) {
            saveState(normalized, decks)
        }
        return normalized
    }

    fun saveState(state: AppState, decks: List<CardDeck>) {
        file.writeText(json.encodeToString(normalizeState(state, decks)))
    }

    fun createInitialDeckProgress(
        deck: CardDeck,
        activeFocusSize: Int,
        totalSessionsCompleted: Int = 0
    ): DeckProgress {
        val orderedIds = deck.cards.map { it.id }.shuffled()
        val focusIds = orderedIds.take(activeFocusSize.coerceIn(0, orderedIds.size)).toSet()
        val cardProgress = orderedIds.associateWith { id ->
            CardProgress(
                status = BoxStatus.IN_PROGRESS,
                inActiveFocus = id in focusIds
            )
        }
        return DeckProgress(
            orderedCardIds = orderedIds,
            cards = cardProgress,
            totalSessionsCompleted = totalSessionsCompleted,
            historyDays = DEFAULT_HISTORY_DAYS
        )
    }

    fun normalizeState(state: AppState, decks: List<CardDeck>): AppState {
        val progress = decks.associate { deck ->
            val existing = state.deckProgress[deck.id]
            deck.id to normalizeDeckProgress(
                deck = deck,
                progress = existing,
                activeFocusSize = state.settings.activeFocusSize
            )
        }
        return state.copy(deckProgress = progress)
    }

    private fun normalizeDeckProgress(
        deck: CardDeck,
        progress: DeckProgress?,
        activeFocusSize: Int
    ): DeckProgress {
        if (progress == null) {
            return createInitialDeckProgress(deck, activeFocusSize)
        }

        val validIds = deck.cards.map { it.id }.toSet()
        val order = (progress.orderedCardIds.filter { it in validIds } +
            (validIds - progress.orderedCardIds.toSet()).shuffled()).distinct()
        val currentCards = progress.cards
            .filterKeys { it in validIds }
            .toMutableMap()
        validIds.forEach { id ->
            if (id !in currentCards) currentCards[id] = CardProgress()
        }

        val targetFocus = activeFocusSize.coerceIn(0, order.size)
        val existingFocus = order.filter { id ->
            val card = currentCards.getValue(id)
            card.status == BoxStatus.IN_PROGRESS && card.inActiveFocus
        }.take(targetFocus)
        val additionalFocus = order.filter { id ->
            val card = currentCards.getValue(id)
            card.status == BoxStatus.IN_PROGRESS && !card.inActiveFocus
        }.take(targetFocus - existingFocus.size)
        val focusIds = (existingFocus + additionalFocus).toSet()

        val normalizedCards = currentCards.mapValues { (id, card) ->
            card.copy(inActiveFocus = card.status == BoxStatus.IN_PROGRESS && id in focusIds)
        }
        return progress.copy(
            orderedCardIds = order,
            cards = normalizedCards,
            historyDays = progress.historyDays.coerceIn(1, 30),
            sessionHistory = progress.sessionHistory.sortedByDescending { it.completedAtMillis }
                .take(30)
        )
    }

    private fun validateDeck(deck: CardDeck) {
        require(deck.id.isNotBlank()) { "Deck ID must not be blank" }
        require(deck.title.isNotBlank()) { "Deck title must not be blank: ${deck.id}" }
        require(deck.superheroReviewDays in 1..30) {
            "Superhero review period must be from 1 to 30 days: ${deck.id}"
        }
        require(deck.cards.isNotEmpty()) { "Deck must contain cards: ${deck.id}" }
        require(deck.cards.all { it.id.isNotBlank() && it.front.isNotBlank() && it.answer.isNotBlank() }) {
            "Cards must have non-blank IDs, fronts, and answers: ${deck.id}"
        }
        require(deck.cards.map { it.id }.distinct().size == deck.cards.size) {
            "Card IDs must be unique within deck ${deck.id}"
        }
    }
}
