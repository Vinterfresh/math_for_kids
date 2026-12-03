package com.kids.multitable.ui

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kids.multitable.domain.Mnemonics
import com.kids.multitable.model.PresentedQuestion

data class TrainingUiState(
    val queue: List<PresentedQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val userInput: String = "",
    val isMemorizeMode: Boolean = false,
    val memorizePracticeInput: String = "",
    val showSuccessFlash: Boolean = false,
    val sessionCompleted: Boolean = false,
    val totalCorrectFirstTry: Int = 0,
    val superheroCount: Int = 0,
    val thinkingCount: Int = 0,
    val focusCount: Int = 0
)

@Composable
fun TrainingScreen(
    uiState: TrainingUiState,
    onDigit: (Int) -> Unit,
    onBackspace: () -> Unit,
    onHintRequested: () -> Unit,
    onStartNewSession: () -> Unit,
    onOpenParentScreen: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    Scaffold(
        containerColor = BgWarm,
        topBar = {
            TopProgressBar(
                uiState = uiState,
                onOpenParentScreen = onOpenParentScreen
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            if (uiState.sessionCompleted) {
                SessionSummaryCard(
                    uiState = uiState,
                    onStartNewSession = onStartNewSession,
                    onOpenParentScreen = onOpenParentScreen
                )
            } else {
                val question = uiState.queue.getOrNull(uiState.currentIndex)
                if (question != null) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuestionOrMemorizePanel(
                                question = question,
                                uiState = uiState,
                                modifier = Modifier
                                    .weight(1.15f)
                                    .fillMaxHeight()
                            )
                            NumericKeypad(
                                onDigitClick = onDigit,
                                onBackspace = onBackspace,
                                onHintClick = if (uiState.isMemorizeMode) null else onHintRequested,
                                enabled = !uiState.showSuccessFlash,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            QuestionOrMemorizePanel(
                                question = question,
                                uiState = uiState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            )
                            NumericKeypad(
                                onDigitClick = onDigit,
                                onBackspace = onBackspace,
                                onHintClick = if (uiState.isMemorizeMode) null else onHintRequested,
                                enabled = !uiState.showSuccessFlash,
                                modifier = Modifier
                                    .weight(1.1f)
                                    .fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopProgressBar(
    uiState: TrainingUiState,
    onOpenParentScreen: () -> Unit
) {
    val total = uiState.queue.size.coerceAtLeast(1)
    val currentDisplay = (uiState.currentIndex + 1).coerceAtMost(total)
    val progress = if (uiState.sessionCompleted) 1f else uiState.currentIndex.toFloat() / total.toFloat()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (uiState.sessionCompleted) "РўСЂРµРЅРёСЂРѕРІРєР° Р·Р°РІРµСЂС€РµРЅР°!" else "Р’РѕРїСЂРѕСЃ $currentDisplay РёР· $total",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "РЎСѓРїРµСЂРіРµСЂРѕР№: ${uiState.superheroCount}/36",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = StatusGreenText
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = PrimaryBlue,
                trackColor = Color(0xFFE2E8F0)
            )
        }

        IconButton(
            onClick = onOpenParentScreen,
            modifier = Modifier
                .size(48.dp)
                .background(CardWhite, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "РџСЂРѕРіСЂРµСЃСЃ Рё РЅР°СЃС‚СЂРѕР№РєРё",
                tint = TextMuted
            )
        }
    }
}

@Composable
private fun QuestionOrMemorizePanel(
    question: PresentedQuestion,
    uiState: TrainingUiState,
    modifier: Modifier = Modifier
) {
    val cardBg by animateColorAsState(
        targetValue = when {
            uiState.showSuccessFlash -> StatusGreenBg
            uiState.isMemorizeMode -> ErrorSoftBg
            else -> CardWhite
        },
        label = "cardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            uiState.showSuccessFlash -> StatusGreenBorder
            uiState.isMemorizeMode -> ErrorAccent
            else -> Color(0xFFE2E8F0)
        },
        label = "borderColor"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = cardBg,
        border = BorderStroke(3.dp, borderColor),
        shadowElevation = 4.dp
    ) {
        if (uiState.isMemorizeMode) {
            MemorizeContent(
                question = question,
                practiceInput = uiState.memorizePracticeInput
            )
        } else {
            NormalQuestionContent(
                question = question,
                userInput = uiState.userInput,
                showSuccessFlash = uiState.showSuccessFlash
            )
        }
    }
}

@Composable
private fun NormalQuestionContent(
    question: PresentedQuestion,
    userInput: String,
    showSuccessFlash: Boolean
) {
    val expectedDigits = question.answer.toString().length

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${question.left} Г— ${question.right}",
            fontSize = 72.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextDark
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until expectedDigits) {
                val char = userInput.getOrNull(i)?.toString() ?: ""
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 88.dp)
                        .background(
                            color = if (showSuccessFlash) StatusGreenBg else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .border(
                            width = 2.5.dp,
                            color = when {
                                showSuccessFlash -> StatusGreenBorder
                                char.isNotEmpty() -> PrimaryBlue
                                else -> Color(0xFFCBD5E1)
                            },
                            shape = RoundedCornerShape(18.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = char,
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (showSuccessFlash) StatusGreenText else PrimaryBlue
                    )
                }
            }
        }
    }
}

@Composable
private fun MemorizeContent(
    question: PresentedQuestion,
    practiceInput: String
) {
    val mnemonic = Mnemonics.getHint(question.left, question.right)
    val expectedDigits = question.answer.toString().length

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = "Р—Р°РїРѕРјРЅРё РѕС‚РІРµС‚:",
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = ErrorAccent
        )

        Text(
            text = "${question.answer}",
            fontSize = 68.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextDark
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${question.left} Г— ${question.right} = ${question.answer}",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            if (question.left != question.right) {
                Text(
                    text = "${question.right} Г— ${question.left} = ${question.answer}",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
        }

        if (mnemonic != null) {
            Surface(
                color = Color(0xFFFEF3C7),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = mnemonic,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF92400E),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "РќР°Р±РµСЂРё ${question.answer} РЅР° РєРЅРѕРїРєР°С…, С‡С‚РѕР±С‹ РїСЂРѕРґРѕР»Р¶РёС‚СЊ:",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (i in 0 until expectedDigits) {
                    val ch = practiceInput.getOrNull(i)?.toString() ?: ""
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 64.dp)
                            .background(CardWhite, RoundedCornerShape(14.dp))
                            .border(2.dp, PrimaryBlue, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ch,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionSummaryCard(
    uiState: TrainingUiState,
    onStartNewSession: () -> Unit,
    onOpenParentScreen: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(28.dp),
        color = CardWhite,
        shadowElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusGreenBorder,
                modifier = Modifier.size(80.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "РћС‚Р»РёС‡РЅР°СЏ С‚СЂРµРЅРёСЂРѕРІРєР°!",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "РЎ РїРµСЂРІРѕРіРѕ СЂР°Р·Р° РІРµСЂРЅРѕ: ${uiState.totalCorrectFirstTry} РёР· ${uiState.queue.size}",
                fontSize = 22.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Р’ РєРѕСЂРѕР±РєРµ В«РЎСѓРїРµСЂРіРµСЂРѕР№В»: ${uiState.superheroCount} РёР· 36 РїСЂРёРјРµСЂРѕРІ",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = StatusGreenText
            )
            Spacer(modifier = Modifier.height(32.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Button(
                    onClick = onStartNewSession,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(60.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Р•С‰С‘ РѕРґРЅР° С‚СЂРµРЅРёСЂРѕРІРєР°", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenParentScreen,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.height(60.dp)
                ) {
                    Text("РўР°Р±Р»РёС†Р° РџРёС„Р°РіРѕСЂР°", fontSize = 20.sp)
                }
            }
        }
    }
}