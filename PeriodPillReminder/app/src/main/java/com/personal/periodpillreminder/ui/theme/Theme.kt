package com.personal.periodpillreminder.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val RosePrimary = Color(0xFFBE123C)
val RoseOnPrimary = Color(0xFFFFFFFF)
val RoseContainer = Color(0xFFFFF1F2)
val RoseOnContainer = Color(0xFF881337)

val NeutralBackground = Color(0xFFF8FAFC)
val NeutralSurface = Color(0xFFFFFFFF)
val NeutralOnSurface = Color(0xFF0F172A)
val NeutralMuted = Color(0xFF475569)
val NeutralOutline = Color(0xFFE2E8F0)

val EmeraldActive = Color(0xFF047857)
val EmeraldContainer = Color(0xFFECFDF5)

private val AppColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = RoseOnPrimary,
    primaryContainer = RoseContainer,
    onPrimaryContainer = RoseOnContainer,
    background = NeutralBackground,
    onBackground = NeutralOnSurface,
    surface = NeutralSurface,
    onSurface = NeutralOnSurface,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = NeutralMuted,
    outline = NeutralOutline
)

@Composable
fun PeriodPillReminderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}
