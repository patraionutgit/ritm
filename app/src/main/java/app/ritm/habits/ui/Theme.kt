package app.ritm.habits.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.ritm.habits.R

/** The colors a habit can have; [app.ritm.habits.domain.Habit.color] is an index into this list. */
val HabitColors = listOf(
    Color(0xFFFF7A59), // coral
    Color(0xFFFFA62B), // orange
    Color(0xFFF4C430), // saffron
    Color(0xFF4CC38A), // green
    Color(0xFF2EB5B5), // teal
    Color(0xFF4F8EF7), // blue
    Color(0xFF7C6CF2), // violet
    Color(0xFFE85D9E), // pink
)

fun habitColor(index: Int): Color = HabitColors[index.mod(HabitColors.size)]

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

private val Light = lightColorScheme(
    primary = Color(0xFF5B4FE0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E2FF),
    onPrimaryContainer = Color(0xFF1D1564),
    background = Color(0xFFF7F6FB),
    onBackground = Color(0xFF16151C),
    surface = Color(0xFFF7F6FB),
    onSurface = Color(0xFF16151C),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEFEDF6),
    surfaceContainerHigh = Color(0xFFE8E6F0),
    surfaceContainerHighest = Color(0xFFE1DFEA),
    surfaceVariant = Color(0xFFE6E4EE),
    onSurfaceVariant = Color(0xFF65637A),
    outline = Color(0xFFCAC7D6),
    outlineVariant = Color(0xFFE2E0EA),
    error = Color(0xFFD93A3A),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA79EFF),
    onPrimary = Color(0xFF1D1564),
    primaryContainer = Color(0xFF3A3190),
    onPrimaryContainer = Color(0xFFE6E2FF),
    background = Color(0xFF111016),
    onBackground = Color(0xFFEDEBF4),
    surface = Color(0xFF111016),
    onSurface = Color(0xFFEDEBF4),
    surfaceContainerLowest = Color(0xFF0C0B10),
    surfaceContainerLow = Color(0xFF1A1921),
    surfaceContainer = Color(0xFF201F28),
    surfaceContainerHigh = Color(0xFF2A2933),
    surfaceContainerHighest = Color(0xFF35343E),
    surfaceVariant = Color(0xFF2A2933),
    onSurfaceVariant = Color(0xFFA9A6BA),
    outline = Color(0xFF4A4856),
    outlineVariant = Color(0xFF2E2D37),
    error = Color(0xFFFF8A80),
)

private val base = Typography()
private fun TextStyle.inter() = copy(fontFamily = Inter)

private val RitmTypography = Typography(
    displaySmall = base.displaySmall.inter().copy(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp),
    headlineMedium = base.headlineMedium.inter().copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.inter().copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.inter().copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.inter().copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.inter().copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.inter(),
    bodyMedium = base.bodyMedium.inter(),
    bodySmall = base.bodySmall.inter(),
    labelLarge = base.labelLarge.inter().copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.inter().copy(fontWeight = FontWeight.Medium),
    labelSmall = base.labelSmall.inter().copy(fontWeight = FontWeight.Medium),
)

@Composable
fun RitmTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = RitmTypography,
        content = content,
    )
}
