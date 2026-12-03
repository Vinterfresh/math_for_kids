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
    onResetAllProgress: () -> Unit,
    onBackToTraining: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    var selectedCard by remember { mutableStateOf<FactCard?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val cardMap = remember(cards) { cards.associateBy { it.id } }

    Scaffold(
        containerColor = BgWarm,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "РџСЂРѕРіСЂРµСЃСЃ Рё РЅР°СЃС‚СЂРѕР№РєРё РґР»СЏ СЂРѕРґРёС‚РµР»СЏ",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackToTraining) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "РќР°Р·Р°Рґ Рє С‚СЂРµРЅРёСЂРѕРІРєРµ"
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
                    text = "РЎРІСЏР·РєР° ${card.a} Г— ${card.b} = ${card.product}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Р’С‹Р±РµСЂРёС‚Рµ РЅРѕРІС‹Р№ СЃС‚Р°С‚СѓСЃ РґР»СЏ СЌС‚РѕР№ РєР°СЂС‚РѕС‡РєРё:")
                    StatusOptionButton(
                        label = "РЎСѓРїРµСЂРіРµСЂРѕР№ (РІС‹СѓС‡РµРЅРѕ)",
                        bg = StatusGreenBg,
                        text = StatusGreenText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.SUPERHERO, false)
                            selectedCard = null
                        }
                    )
                    StatusOptionButton(
                        label = "Р”СѓРјР°СЋ (РІ РµР¶РµРґРЅРµРІРЅРѕР№ С‚СЂРµРЅРёСЂРѕРІРєРµ)",
                        bg = StatusYellowBg,
                        text = StatusYellowText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.THINKING, false)
                            selectedCard = null
                        }
                    )
                    StatusOptionButton(
                        label = "Р’ С„РѕРєСѓСЃРµ СЃРµР№С‡Р°СЃ (Р°РєС‚РёРІРЅРѕ СѓС‡РёРј)",
                        bg = StatusBlueBg,
                        text = StatusBlueText,
                        onClick = {
                            onChangeCardStatus(card.id, BoxStatus.IN_PROGRESS, true)
                            selectedCard = null
                        }
                    )
                    StatusOptionButton(
                        label = "РќР° СЃРєР»Р°РґРµ (РІ СЂР°Р·СЂР°Р±РѕС‚РєРµ)",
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
                    Text("РћС‚РјРµРЅР°")
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("РЎР±СЂРѕСЃРёС‚СЊ РІРµСЃСЊ РїСЂРѕРіСЂРµСЃСЃ?") },
            text = { Text("Р’СЃРµ 36 РєР°СЂС‚РѕС‡РµРє РІРµСЂРЅСѓС‚СЃСЏ РІ РЅР°С‡Р°Р»СЊРЅРѕРµ СЃРѕСЃС‚РѕСЏРЅРёРµ.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetAllProgress()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorAccent)
                ) {
                    Text("РЎР±СЂРѕСЃРёС‚СЊ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("РћС‚РјРµРЅР°")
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
                text = "РўР°Р±Р»РёС†Р° РџРёС„Р°РіРѕСЂР° (РЅР°Р¶РјРёС‚Рµ РЅР° СЏС‡РµР№РєСѓ, С‡С‚РѕР±С‹ РёР·РјРµРЅРёС‚СЊ СЃС‚Р°С‚СѓСЃ)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LegendChip("РЎСѓРїРµСЂРіРµСЂРѕР№: $greenCount", StatusGreenBg, StatusGreenText, Modifier.weight(1f))
                LegendChip("Р”СѓРјР°СЋ: $yellowCount", StatusYellowBg, StatusYellowText, Modifier.weight(1f))
                LegendChip("Р’ С„РѕРєСѓСЃРµ: $blueCount", StatusBlueBg, StatusBlueText, Modifier.weight(1f))
                LegendChip("РЎРєР»Р°Рґ: $grayCount", StatusGrayBg, StatusGrayText, Modifier.weight(1f))
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    HeaderCell("Г—", Modifier.weight(1f))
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
                text = "РџР°СЂР°РјРµС‚СЂС‹ С‚СЂРµРЅРёСЂРѕРІРєРё",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Column {
                Text(
                    text = "РџРѕСЂРѕРі В«РЎСѓРїРµСЂРіРµСЂРѕР№В» (T_fast): ${settings.tFastSec} СЃРµРє",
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
                    text = "РџРѕСЂРѕРі В«Р”СѓРјР°СЋВ» (T_slow): ${settings.tSlowSec} СЃРµРє",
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
                    text = "РљР°СЂС‚ РІ Р°РєС‚РёРІРЅРѕРј С„РѕРєСѓСЃРµ РѕРґРЅРѕРІСЂРµРјРµРЅРЅРѕ: ${settings.activeFocusSize}",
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
                    text = "Р’РѕРїСЂРѕСЃРѕРІ РІ РѕРґРЅРѕР№ С‚СЂРµРЅРёСЂРѕРІРєРµ:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(10, 15, 20).forEach { len ->
                        FilterChip(
                            selected = settings.sessionLength == len,
                            onClick = { onUpdateSettings(settings.copy(sessionLength = len)) },
                            label = { Text("$len РїСЂРёРјРµСЂРѕРІ", fontSize = 15.sp) }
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
                        text = "Р—Р°РјРµСЂСЏС‚СЊ РІСЂРµРјСЏ РїРѕ РїРµСЂРІРѕР№ С†РёС„СЂРµ",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Р¤РёРєСЃРёСЂСѓРµС‚ РІСЂРµРјСЏ СЂРµР°РєС†РёРё РїСЂРё РЅР°Р¶Р°С‚РёРё РїРµСЂРІРѕР№ С†РёС„СЂС‹ (+3 СЃРµРє РЅР° РІРІРѕРґ РІС‚РѕСЂРѕР№)",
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
                onClick = onRequestReset,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("РЎР±СЂРѕСЃРёС‚СЊ РІРµСЃСЊ РїСЂРѕРіСЂРµСЃСЃ")
            }
        }
    }
}