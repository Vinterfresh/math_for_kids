package com.kids.multitable.ui

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kids.multitable.model.AppSettings
import com.kids.multitable.model.BoxStatus
import com.kids.multitable.model.FactCard
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentScreen(
    cards: List<FactCard>,
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onChangeCardStatus: (String, BoxStatus, Boolean) -> Unit,
    onResetBoxes: () -> Unit,
    onResetAllProgress: () -> Unit,
    onBackToTraining: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var selectedCard by remember { mutableStateOf<FactCard?>(null) }
    var showResetBoxesConfirm by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val cardMap = remember(cards) { cards.associateBy { it.id } }

    Scaffold(
        containerColor = BgWarm,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Прогресс и настройки для родителя",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackToTraining) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад к тренировке"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgWarm)
            )
        }
    ) { padding ->
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                PythagorasSection(
                    cards = cards,
                    cardMap = cardMap,
                    onCellClick = { selectedCard = it },
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                )
                SettingsSection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onRequestBoxReset = { showResetBoxesConfirm = true },
                    onRequestReset = { showResetConfirm = true },
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                PythagorasSection(
                    cards = cards,
                    cardMap = cardMap,
                    onCellClick = { selectedCard = it },
                    modifier = Modifier.fillMaxWidth()
                )
                SettingsSection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onRequestBoxReset = { showResetBoxesConfirm = true },
                    onRequestReset = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    selectedCard?.let { card ->
        AlertDialog(
            onDismissRequest = { selectedCard = null },
            title = {
                Text(
                    text = "Связка ${card.a} × ${card.b} = ${card.product}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Выберите новый статус для этой карточки:")
                    StatusOptionButton(
                        label = "Супергерой (выучено)",
                        bg = StatusGreenBg,
                        text = StatusGreenText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.SUPERHERO, false)
                            selectedCard = null
                        }
                    )
                    StatusOptionButton(
                        label = "Думаю (в ежедневной тренировке)",
                        bg = StatusYellowBg,
                        text = StatusYellowText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.THINKING, false)
                            selectedCard = null
                        }
                    )
                    StatusOptionButton(
                        label = "В фокусе сейчас (активно учим)",
                        bg = StatusBlueBg,
                        text = StatusBlueText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.IN_PROGRESS, true)
                            selectedCard = null
                        }
                    )
                    StatusOptionButton(
                        label = "На складе (в разработке)",
                        bg = StatusGrayBg,
                        text = StatusGrayText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.IN_PROGRESS, false)
                            selectedCard = null
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedCard = null }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showResetBoxesConfirm) {
        AlertDialog(
            onDismissRequest = { showResetBoxesConfirm = false },
            title = { Text("Сбросить коробки?") },
            text = {
                Text("Статусы всех карточек вернутся в начальное состояние. Настройки и счётчик тренировок сохранятся.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onResetBoxes()
                        showResetBoxesConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorAccent)
                ) {
                    Text("Сбросить коробки")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetBoxesConfirm = false }) {
                    Text("Отмена")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Сбросить весь прогресс?") },
            text = { Text("Все 36 карточек вернутся в начальное состояние.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllProgress()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorAccent)
                ) {
                    Text("Сбросить")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun StatusOptionButton(
    label: String,
    bg: Color,
    text: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            color = text,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun PythagorasSection(
    cards: List<FactCard>,
    cardMap: Map<String, FactCard>,
    onCellClick: (FactCard) -> Unit,
    modifier: Modifier = Modifier
) {
    val greenCount = cards.count { it.status == BoxStatus.SUPERHERO }
    val yellowCount = cards.count { it.status == BoxStatus.THINKING }
    val blueCount = cards.count { it.status == BoxStatus.IN_PROGRESS && it.inActiveFocus }
    val grayCount = cards.count { it.status == BoxStatus.IN_PROGRESS && !it.inActiveFocus }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Таблица Пифагора (нажмите на ячейку, чтобы изменить статус)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegendChip("Супергерой: $greenCount", StatusGreenBg, StatusGreenText, Modifier.weight(1f))
                LegendChip("Думаю: $yellowCount", StatusYellowBg, StatusYellowText, Modifier.weight(1f))
                LegendChip("В фокусе: $blueCount", StatusBlueBg, StatusBlueText, Modifier.weight(1f))
                LegendChip("Склад: $grayCount", StatusGrayBg, StatusGrayText, Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HeaderCell("×", Modifier.weight(1f))
                    for (col in 2..9) {
                        HeaderCell(col.toString(), Modifier.weight(1f))
                    }
                }
                for (row in 2..9) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HeaderCell(row.toString(), Modifier.weight(1f))
                        for (col in 2..9) {
                            val min = minOf(row, col)
                            val max = maxOf(row, col)
                            val card = cardMap["${min}x${max}"]
                            if (card != null) {
                                PythagorasCell(
                                    card = card,
                                    onClick = { onCellClick(card) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(text: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(bg, RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(1.15f)
            .background(Color(0xFFE2E8F0), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
    }
}

@Composable
private fun PythagorasCell(
    card: FactCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, border, fg) = when {
        card.status == BoxStatus.SUPERHERO -> Triple(StatusGreenBg, StatusGreenBorder, StatusGreenText)
        card.status == BoxStatus.THINKING -> Triple(StatusYellowBg, StatusYellowBorder, StatusYellowText)
        card.inActiveFocus -> Triple(StatusBlueBg, StatusBlueBorder, StatusBlueText)
        else -> Triple(StatusGrayBg, StatusGrayBorder, StatusGrayText)
    }

    Box(
        modifier = modifier
            .aspectRatio(1.15f)
            .background(bg, RoundedCornerShape(6.dp))
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = card.product.toString(),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = fg
        )
    }
}

@Composable
private fun SettingsSection(
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onRequestBoxReset: () -> Unit,
    onRequestReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = CardWhite,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Параметры тренировки",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Column {
                Text(
                    text = "Порог «Супергерой» (T_fast): ${settings.tFastSec} сек",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Slider(
                    value = settings.tFastSec.toFloat(),
                    onValueChange = {
                        val newFast = it.roundToInt().coerceIn(3, 10)
                        val adjustedSlow = maxOf(settings.tSlowSec, newFast + 2)
                        onUpdateSettings(settings.copy(tFastSec = newFast, tSlowSec = adjustedSlow))
                    },
                    valueRange = 3f..10f,
                    steps = 6
                )
            }

            Column {
                Text(
                    text = "Порог «Думаю» (T_slow): ${settings.tSlowSec} сек",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Slider(
                    value = settings.tSlowSec.toFloat(),
                    onValueChange = {
                        val newSlow = it.roundToInt().coerceIn(8, 20)
                        val adjustedFast = minOf(settings.tFastSec, newSlow - 2)
                        onUpdateSettings(settings.copy(tFastSec = adjustedFast, tSlowSec = newSlow))
                    },
                    valueRange = 8f..20f,
                    steps = 11
                )
            }

            Column {
                Text(
                    text = "Карт в активном фокусе одновременно: ${settings.activeFocusSize}",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Slider(
                    value = settings.activeFocusSize.toFloat(),
                    onValueChange = {
                        onUpdateSettings(settings.copy(activeFocusSize = it.roundToInt().coerceIn(2, 5)))
                    },
                    valueRange = 2f..5f,
                    steps = 2
                )
            }

            Column {
                Text(
                    text = "Вопросов в одной тренировке:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(10, 15, 20).forEach { len ->
                        FilterChip(
                            selected = settings.sessionLength == len,
                            onClick = { onUpdateSettings(settings.copy(sessionLength = len)) },
                            label = { Text("$len примеров", fontSize = 15.sp) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Замерять время по первой цифре",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Фиксирует время реакции при нажатии первой цифры (+3 сек на ввод второй)",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
                Switch(
                    checked = settings.measureOnFirstDigit,
                    onCheckedChange = {
                        onUpdateSettings(settings.copy(measureOnFirstDigit = it))
                    }
                )
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = onRequestBoxReset,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сбросить коробки")
            }

            OutlinedButton(
                onClick = onRequestReset,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Сбросить весь прогресс")
            }
        }
    }
}