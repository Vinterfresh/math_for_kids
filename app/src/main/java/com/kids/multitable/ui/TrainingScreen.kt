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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.withStyle
import com.kids.multitable.domain.DifferenceKind
import com.kids.multitable.domain.TextDifference
import com.kids.multitable.domain.TextDifferenceEngine
import com.kids.multitable.model.FeedbackStrategyId
import com.kids.multitable.model.PresentedQuestion
import com.kids.multitable.model.CardLessonResult

data class TrainingUiState(
    val deckTitle: String = "",
    val queue: List<PresentedQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val userInput: String = "",
    val isMemorizeMode: Boolean = false,
    val memorizePracticeInput: String = "",
    val wrongInput: String = "",
    val showErrorFeedback: Boolean = false,
    val showAnswerConfirmation: Boolean = false,
    val showSuccessFlash: Boolean = false,
    val sessionCompleted: Boolean = false,
    val totalCorrectFirstTry: Int = 0,
    val plannedCardCount: Int = 0,
    val fastCount: Int = 0,
    val slowCount: Int = 0,
    val wrongCount: Int = 0,
    val cardResults: Map<String, CardLessonResult> = emptyMap(),
    val superheroCount: Int = 0,
    val thinkingCount: Int = 0,
    val focusCount: Int = 0
)

@Composable
fun TrainingScreen(
    uiState: TrainingUiState,
    onTextInput: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmitAnswer: () -> Unit,
    onEndLesson: () -> Unit,
    onConfirmAnswer: () -> Unit,
    onStartNewSession: () -> Unit,
    onOpenParentScreen: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val question = uiState.queue.getOrNull(uiState.currentIndex)

    Scaffold(
        containerColor = BgWarm,
        topBar = {
            TopProgressBar(
                uiState = uiState,
                onEndLesson = onEndLesson,
                onOpenParentScreen = onOpenParentScreen
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            when {
                uiState.sessionCompleted -> SessionSummaryCard(
                    uiState = uiState,
                    onStartNewSession = onStartNewSession,
                    onOpenParentScreen = onOpenParentScreen
                )
                question != null -> {
                    if (uiState.showAnswerConfirmation) {
                        QuestionPanel(
                            question = question,
                            uiState = uiState,
                            onConfirmAnswer = onConfirmAnswer,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuestionPanel(
                                question = question,
                                uiState = uiState,
                                onConfirmAnswer = onConfirmAnswer,
                                modifier = Modifier.weight(1.1f).fillMaxHeight()
                            )
                            CardKeyboard(
                                keyboardType = question.keyboardType,
                                answerSubmissionId = question.answerSubmissionId,
                                onText = onTextInput,
                                onBackspace = onBackspace,
                                onSubmit = onSubmitAnswer,
                                enabled = !uiState.showSuccessFlash,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuestionPanel(
                                question = question,
                                uiState = uiState,
                                onConfirmAnswer = onConfirmAnswer,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            )
                            CardKeyboard(
                                keyboardType = question.keyboardType,
                                answerSubmissionId = question.answerSubmissionId,
                                onText = onTextInput,
                                onBackspace = onBackspace,
                                onSubmit = onSubmitAnswer,
                                enabled = !uiState.showSuccessFlash,
                                modifier = Modifier.weight(1.15f).fillMaxWidth()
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
    onEndLesson: () -> Unit,
    onOpenParentScreen: () -> Unit
) {
    val total = uiState.queue.size.coerceAtLeast(1)
    val currentDisplay = (uiState.currentIndex + 1).coerceAtMost(total)
    val progress = if (uiState.sessionCompleted) {
        1f
    } else {
        uiState.currentIndex.toFloat() / total.toFloat()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (uiState.sessionCompleted) "Тренировка завершена!" else uiState.deckTitle,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = if (uiState.sessionCompleted) {
                    "Готово"
                } else {
                    "Карточка $currentDisplay из $total"
                },
                fontSize = 13.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                color = PrimaryBlue,
                trackColor = Color(0xFFE2E8F0)
            )
        }
        if (!uiState.sessionCompleted) {
            TextButton(onClick = onEndLesson) {
                Text("Завершить", color = ErrorAccent)
            }
        }
        IconButton(
            onClick = onOpenParentScreen,
            modifier = Modifier
                .size(46.dp)
                .background(CardWhite, RoundedCornerShape(14.dp))
                .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
        ) {
            Icon(Icons.Default.Settings, contentDescription = "Прогресс и настройки", tint = TextMuted)
        }
    }
}

@Composable
private fun QuestionPanel(
    question: PresentedQuestion,
    uiState: TrainingUiState,
    onConfirmAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background by animateColorAsState(
        targetValue = when {
            uiState.showSuccessFlash -> StatusGreenBg
            uiState.isMemorizeMode -> ErrorSoftBg
            else -> CardWhite
        },
        label = "cardBackground"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            uiState.showSuccessFlash -> StatusGreenBorder
            uiState.isMemorizeMode -> ErrorAccent
            else -> Color(0xFFE2E8F0)
        },
        label = "cardBorder"
    )
    val input = if (uiState.isMemorizeMode) {
        uiState.memorizePracticeInput
    } else {
        uiState.userInput
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(26.dp),
        color = background,
        border = BorderStroke(3.dp, borderColor),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (uiState.isMemorizeMode) {
                Text("Запомни ответ:", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = ErrorAccent)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = question.answer,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )
                ErrorFeedback(question = question, uiState = uiState)
                if (!uiState.showAnswerConfirmation) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Набери ответ, чтобы продолжить",
                        fontSize = 15.sp,
                        color = TextMuted
                    )
                }
            } else {
                Text(
                    text = question.front,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = input.ifEmpty { " " },
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (uiState.showSuccessFlash) StatusGreenText else PrimaryBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF1F5F9), RoundedCornerShape(14.dp))
                        .padding(vertical = 12.dp, horizontal = 8.dp)
                )
                if (uiState.showErrorFeedback) {
                    ErrorFeedback(question = question, uiState = uiState)
                }
            }
            if (uiState.isMemorizeMode && !uiState.showAnswerConfirmation) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = input.ifEmpty { " " },
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryBlue,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CardWhite, RoundedCornerShape(12.dp))
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                )
            }
            if (uiState.showAnswerConfirmation) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onConfirmAnswer) { Text("Продолжить") }
            }
        }
    }
}

@Composable
private fun ErrorFeedback(question: PresentedQuestion, uiState: TrainingUiState) {
    when (question.feedbackStrategyId) {
        FeedbackStrategyId.STATIC_TEXT -> {
            question.feedbackText?.takeIf { it.isNotBlank() }?.let { feedback ->
                val lines = feedback.lines().filter { it.isNotBlank() }
                val equationPattern = Regex("""^\d+\s*\u00D7\s*\d+\s*=\s*\d+$""")
                val equations = lines.filter { equationPattern.matches(it.trim()) }
                val notes = lines - equations.toSet()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(8.dp))
                    equations.forEach { equation ->
                        Text(
                            text = equation,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (notes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = notes.joinToString("\n"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF92400E),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        FeedbackStrategyId.HIGHLIGHT_DIFFERENCES -> {
            if (uiState.showErrorFeedback && uiState.wrongInput.isNotEmpty()) {
                val differences = TextDifferenceEngine.compare(uiState.wrongInput, question.answer)
                Spacer(modifier = Modifier.height(8.dp))
                DifferenceLine(
                    label = "Введено:",
                    text = differences.toAnnotatedLine(enteredLine = true)
                )
                DifferenceLine(
                    label = "Правильно:",
                    text = differences.toAnnotatedLine(enteredLine = false)
                )
            }
        }
    }
}

@Composable
private fun DifferenceLine(label: String, text: AnnotatedString) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 13.sp, color = TextMuted)
        Text(text = text, fontSize = 18.sp, textAlign = TextAlign.Center)
    }
}

private fun List<TextDifference>.toAnnotatedLine(enteredLine: Boolean): AnnotatedString =
    buildAnnotatedString {
        this@toAnnotatedLine.forEach { difference ->
            val isMatch = difference.kind == DifferenceKind.MATCH
            val value = if (enteredLine) difference.entered else difference.expected
            val displayed = when {
                value.isNotEmpty() -> value
                difference.kind == DifferenceKind.MISSING_INPUT && enteredLine -> "·"
                difference.kind == DifferenceKind.EXTRA_INPUT && !enteredLine -> "·"
                else -> ""
            }
            val color = when {
                isMatch -> StatusGreenText
                enteredLine -> ErrorAccent
                else -> PrimaryBlue
            }
            withStyle(SpanStyle(color = color, background = if (isMatch) Color.Transparent else ErrorSoftBg)) {
                append(displayed)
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
        shape = RoundedCornerShape(26.dp),
        color = CardWhite,
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = StatusGreenBorder,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Отличная тренировка!",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextDark,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Быстро правильно: ${uiState.fastCount}",
                fontSize = 18.sp,
                color = StatusGreenText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Правильно, но долго: ${uiState.slowCount}",
                fontSize = 18.sp,
                color = StatusYellowText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Неправильно: ${uiState.wrongCount}",
                fontSize = 18.sp,
                color = ErrorAccent,
                textAlign = TextAlign.Center
            )
            val problemCard = uiState.cardResults.values
                .filter { it.wrongAttempts > 0 || it.slowAttempts > 0 }
                .maxWithOrNull(
                    compareBy<CardLessonResult> { it.problemScore }
                        .thenBy { it.wrongAttempts }
                )
            if (problemCard != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Проблемная карточка: ${problemCard.front}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "С первого раза верно: ${uiState.totalCorrectFirstTry} из ${uiState.plannedCardCount}",
                fontSize = 15.sp,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onStartNewSession,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ещё тренировка", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenParentScreen,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("Прогресс")
                }
            }
        }
    }
}
