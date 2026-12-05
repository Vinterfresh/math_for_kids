package com.kids.multitable.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.CardDeck
import com.kids.multitable.model.DeckProgress
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentScreen(
    deck: CardDeck,
    progress: DeckProgress,
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onChangeCardStatus: (String, BoxStatus, Boolean) -> Unit,
    onResetBoxes: () -> Unit,
    onBackToTraining: () -> Unit,
    onSwitchDeck: () -> Unit
) {
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val card = deck.cards.firstOrNull { it.id == selectedCardId }

    Scaffold(
        containerColor = BgWarm,
        topBar = {
            TopAppBar(
                title = { Text("Прогресс: ${deck.title}", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackToTraining) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    TextButton(onClick = onSwitchDeck) { Text("Колоды") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgWarm)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val focusCount = progress.cards.values.count {
                it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus
            }
            val warehouseCount = progress.cards.values.count {
                it.status == BoxStatus.IN_PROGRESS && !it.inActiveFocus
            }
            val thinkingCount = progress.cards.values.count { it.status == BoxStatus.THINKING }
            val superheroCount = progress.cards.values.count { it.status == BoxStatus.SUPERHERO }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Тренировок завершено: ${progress.totalSessionsCompleted}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("В фокусе: $focusCount · Склад: $warehouseCount")
                    Text("Думаю: $thinkingCount · Супергерой: $superheroCount")
                }
            }

            SettingsSection(settings = settings, onUpdateSettings = onUpdateSettings)

            Text(
                text = "Карточки (нажмите, чтобы изменить коробку)",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            deck.cards.forEach { definition ->
                val cardProgress = progress.cards[definition.id]
                val statusLabel = when {
                    cardProgress == null -> "Склад"
                    cardProgress.status == BoxStatus.SUPERHERO -> "Супергерой"
                    cardProgress.status == BoxStatus.THINKING -> "Думаю"
                    cardProgress.inActiveFocus -> "В фокусе"
                    else -> "Склад"
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    modifier = Modifier.fillMaxWidth().clickable { selectedCardId = definition.id }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(definition.front, fontWeight = FontWeight.SemiBold, color = TextDark)
                            Text(definition.answer, fontSize = 13.sp, color = TextMuted)
                        }
                        Text(
                            text = statusLabel,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = { showResetConfirm = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сбросить прогресс этой колоды")
            }
        }
    }

    if (card != null) {
        AlertDialog(
            onDismissRequest = { selectedCardId = null },
            title = { Text(card.front, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Правильный ответ: ${card.answer}")
                    StatusOption("Супергерой", StatusGreenText) {
                        onChangeCardStatus(card.id, BoxStatus.SUPERHERO, false)
                        selectedCardId = null
                    }
                    StatusOption("Думаю", StatusYellowText) {
                        onChangeCardStatus(card.id, BoxStatus.THINKING, false)
                        selectedCardId = null
                    }
                    StatusOption("В фокусе", StatusBlueText) {
                        onChangeCardStatus(card.id, BoxStatus.IN_PROGRESS, true)
                        selectedCardId = null
                    }
                    StatusOption("На складе", StatusGrayText) {
                        onChangeCardStatus(card.id, BoxStatus.IN_PROGRESS, false)
                        selectedCardId = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedCardId = null }) { Text("Закрыть") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Сбросить прогресс колоды?") },
            text = {
                Text("Карточки колоды вернутся в начальное состояние. Настройки и счётчик тренировок сохранятся.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetBoxes()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorAccent)
                ) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun StatusOption(label: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(10.dp)
    )
}

@Composable
private fun SettingsSection(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Параметры тренировки", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("Быстрый ответ: ${settings.tFastSec} сек", fontWeight = FontWeight.SemiBold)
            Slider(
                value = settings.tFastSec.toFloat(),
                onValueChange = {
                    val fast = it.roundToInt().coerceIn(3, 10)
                    onUpdateSettings(settings.copy(tFastSec = fast, tSlowSec = maxOf(settings.tSlowSec, fast + 2)))
                },
                valueRange = 3f..10f,
                steps = 6
            )
            Text("Верхний порог ответа: ${settings.tSlowSec} сек", fontWeight = FontWeight.SemiBold)
            Slider(
                value = settings.tSlowSec.toFloat(),
                onValueChange = {
                    val slow = it.roundToInt().coerceIn(8, 20)
                    onUpdateSettings(settings.copy(tFastSec = minOf(settings.tFastSec, slow - 2), tSlowSec = slow))
                },
                valueRange = 8f..20f,
                steps = 11
            )
            Text("Размер фокуса: ${settings.activeFocusSize}", fontWeight = FontWeight.SemiBold)
            Slider(
                value = settings.activeFocusSize.toFloat(),
                onValueChange = { onUpdateSettings(settings.copy(activeFocusSize = it.roundToInt().coerceIn(2, 5))) },
                valueRange = 2f..5f,
                steps = 2
            )
            Text("Вопросов в сессии", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 20).forEach { length ->
                    FilterChip(
                        selected = settings.sessionLength == length,
                        onClick = { onUpdateSettings(settings.copy(sessionLength = length)) },
                        label = { Text("$length") }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Замерять время по первому символу", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Для текстового ввода время считается от первого символа",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
                Switch(
                    checked = settings.measureOnFirstInput,
                    onCheckedChange = {
                        onUpdateSettings(settings.copy(measureOnFirstInput = it))
                    }
                )
            }
        }
    }
}
