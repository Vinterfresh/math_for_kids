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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentScreen(
    deck: CardDeck,
    progress: DeckProgress,
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onUpdateHistoryDays: (Int) -> Unit,
    onChangeCardStatus: (String, BoxStatus, Boolean) -> Unit,
    onResetBoxes: () -> Unit,
    onBackToTraining: () -> Unit,
    onSwitchDeck: () -> Unit
) {
    var selectedCardId by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val card = deck.cards.firstOrNull { it.id == selectedCardId }
    val historyCutoffMillis = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, -(progress.historyDays - 1))
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val recentLessons = progress.sessionHistory.filter { it.completedAtMillis >= historyCutoffMillis }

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

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Период истории: ${progress.historyDays} дн.",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = TextDark
                    )
                    Slider(
                        value = progress.historyDays.toFloat(),
                        onValueChange = { onUpdateHistoryDays(it.roundToInt().coerceIn(1, 30)) },
                        valueRange = 1f..30f,
                        steps = 28
                    )

                    val recentLessons = progress.sessionHistory.filter { it.completedAtMillis >= historyCutoffMillis }
                    val dayFormat = SimpleDateFormat("dd.MM", Locale.getDefault())
                    val byDay = recentLessons.groupBy {
                        dayFormat.format(Date(it.completedAtMillis))
                    }
                    val totalScreenTime = recentLessons.sumOf { it.screenTimeMillis }

                    Text(
                        text = "Занятий за ${progress.historyDays} дн.: ${recentLessons.size}",
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "Экранное время: ${formatScreenTime(totalScreenTime)}",
                        color = TextMuted
                    )

                    byDay.forEach { (day, lessons) ->
                        val dayTime = lessons.sumOf { it.screenTimeMillis }
                        Text(
                            text = "$day · занятий: ${lessons.size} · ${formatScreenTime(dayTime)}",
                            fontSize = 14.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Text(
                text = "Последние уроки",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            if (recentLessons.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Нет уроков за выбранный период",
                        modifier = Modifier.padding(14.dp),
                        color = TextMuted
                    )
                }
            } else {
                progress.sessionHistory.filter { it.completedAtMillis >= historyCutoffMillis }.forEach { lesson ->
                    val date = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
                        .format(Date(lesson.completedAtMillis))
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "$date · ${lesson.plannedCardCount} карточек" +
                                    if (lesson.interrupted) " · Прерван" else "",
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Быстро: ${lesson.fastCount} · Долго: ${lesson.slowCount} · Ошибки: ${lesson.wrongCount}",
                                fontSize = 14.sp,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Экранное время: ${formatScreenTime(lesson.screenTimeMillis)}",
                                fontSize = 14.sp,
                                color = TextMuted
                            )
                            lesson.problemCard?.let { problem ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Проблемная: ${problem.front}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextDark
                                )
                            }
                        }
                    }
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

private fun formatScreenTime(totalMillis: Long): String {
    val totalSeconds = (totalMillis / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes > 0L) "${minutes} мин ${seconds} сек" else "${seconds} сек"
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
