package com.kids.multitable.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgWarm = Color(0xFFF6F8FC)
val CardWhite = Color(0xFFFFFFFF)
val PrimaryBlue = Color(0xFF2563EB)
val TextDark = Color(0xFF1E293B)
val TextMuted = Color(0xFF64748B)

val StatusGreenBg = Color(0xFFDCFCE7)
val StatusGreenBorder = Color(0xFF22C55E)
val StatusGreenText = Color(0xFF15803D)

val StatusYellowBg = Color(0xFFFEF9C3)
val StatusYellowBorder = Color(0xFFEAB308)
val StatusYellowText = Color(0xFFA16207)

val StatusBlueBg = Color(0xFFDBEAFE)
val StatusBlueBorder = Color(0xFF3B82F6)
val StatusBlueText = Color(0xFF1D4ED8)

val StatusGrayBg = Color(0xFFF1F5F9)
val StatusGrayBorder = Color(0xFFCBD5E1)
val StatusGrayText = Color(0xFF475569)

val ErrorSoftBg = Color(0xFFFFF1F2)
val ErrorAccent = Color(0xFFE11D48)

private val AppColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    background = BgWarm,
    surface = CardWhite,
    onBackground = TextDark,
    onSurface = TextDark
)

@Composable
fun MultiTableTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}