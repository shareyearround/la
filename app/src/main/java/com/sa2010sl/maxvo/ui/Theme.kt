package com.sa2010sl.maxvo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val sa2010slYellow = Color(0xFFFFC107)
val sa2010slBg = Color(0xFF111111)
val sa2010slCard = Color(0xFF1C1C1C)
val sa2010slKey = Color(0xFF2A2A2A)
val sa2010slText = Color(0xFFEDEDED)
val sa2010slMuted = Color(0xFF9A9A9A)
val sa2010slRed = Color(0xFFE5534B)

private val scheme = darkColorScheme(
    primary = sa2010slYellow,
    onPrimary = Color.Black,
    background = sa2010slBg,
    onBackground = sa2010slText,
    surface = sa2010slCard,
    onSurface = sa2010slText,
    surfaceVariant = sa2010slKey,
    onSurfaceVariant = sa2010slMuted,
)

@Composable
fun sa2010slBoostTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, content = content)
}
