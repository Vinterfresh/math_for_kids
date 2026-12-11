package com.kids.multitable.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kids.multitable.model.KeyboardType

@Composable
fun CardKeyboard(
    keyboardType: KeyboardType,
    answerSubmissionId: com.kids.multitable.model.AnswerSubmissionId,
    onText: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    when (keyboardType) {
        KeyboardType.NUMERIC -> NumericKeypad(onText, onBackspace, enabled, modifier)
        KeyboardType.GERMAN,
        KeyboardType.ENGLISH -> TextKeypad(
            keyboardType,
            answerSubmissionId,
            onText,
            onBackspace,
            onSubmit,
            enabled,
            modifier
        )
    }
}

@Composable
private fun NumericKeypad(
    onText: (String) -> Unit,
    onBackspace: () -> Unit,
    enabled: Boolean,
    modifier: Modifier
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    KeyboardButton(
                        text = key,
                        enabled = enabled,
                        onClick = { onText(key) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fontSize = 30.sp
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
            KeyboardButton(
                text = "0",
                enabled = enabled,
                onClick = { onText("0") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                fontSize = 30.sp
            )
            BackspaceButton(
                enabled = enabled,
                onClick = onBackspace,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun TextKeypad(
    keyboardType: KeyboardType,
    answerSubmissionId: com.kids.multitable.model.AnswerSubmissionId,
    onText: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    enabled: Boolean,
    modifier: Modifier
) {
    var shifted by remember(keyboardType) { mutableStateOf(false) }
    val rows = when (keyboardType) {
        KeyboardType.GERMAN -> listOf(
            "qwertzuiop".toList(),
            "asdfghjkläöü".toList(),
            "yxcvbnmß".toList()
        )
        KeyboardType.ENGLISH -> listOf(
            "qwertyuiop".toList(),
            "asdfghjkl".toList(),
            "zxcvbnm".toList()
        )
        KeyboardType.NUMERIC -> emptyList()
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (index == 2) {
                    KeyboardButton(
                        text = "⇧",
                        enabled = enabled,
                        onClick = { shifted = !shifted },
                        modifier = Modifier.weight(1.15f).fillMaxHeight(),
                        fontSize = 19.sp
                    )
                }
                row.forEach { letter ->
                    val key = if (shifted) letter.uppercase() else letter.toString()
                    KeyboardButton(
                        text = key,
                        enabled = enabled,
                        onClick = {
                            onText(key)
                            shifted = false
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        fontSize = if (rows[1].size > 10 && index == 1) 15.sp else 18.sp
                    )
                }
                if (index == 2) {
                    BackspaceButton(
                        enabled = enabled,
                        onClick = onBackspace,
                        modifier = Modifier.weight(1.15f).fillMaxHeight()
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (answerSubmissionId == com.kids.multitable.model.AnswerSubmissionId.BUTTON) {
                KeyboardButton(
                    text = "Ответить",
                    enabled = enabled,
                    onClick = onSubmit,
                    modifier = Modifier.weight(1.2f).fillMaxHeight(),
                    fontSize = 13.sp
                )
            } else {
                Spacer(modifier = Modifier.weight(1.2f).fillMaxHeight())
            }
            KeyboardButton(
                text = "Пробел",
                enabled = enabled,
                onClick = { onText(" ") },
                modifier = Modifier.weight(2.2f).fillMaxHeight(),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun KeyboardButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    ElevatedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        elevation = ButtonDefaults.elevatedButtonElevation(defaultElevation = 2.dp),
        colors = ButtonDefaults.elevatedButtonColors(
            containerColor = CardWhite,
            contentColor = TextDark
        ),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
        modifier = modifier
    ) {
        Text(text = text, fontSize = fontSize, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun BackspaceButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Color(0xFFE2E8F0),
            contentColor = TextDark
        ),
        contentPadding = PaddingValues(4.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "Стереть",
            modifier = Modifier.size(24.dp)
        )
    }
}
