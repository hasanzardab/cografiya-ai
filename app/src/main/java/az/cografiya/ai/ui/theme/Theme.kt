package az.cografiya.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

private val Light = lightColorScheme(
    primary = Color(0xFF047857), onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5), onPrimaryContainer = Color(0xFF022C22),
    secondary = Color(0xFF9A4A2A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBE3D6), onSecondaryContainer = Color(0xFF3D1606),
    tertiary = Color(0xFFB45309), tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF451A03),
    // Gündüz rejimi: isti qum fonu
    background = Color(0xFFF6F2E9), onBackground = Color(0xFF17211D),
    surface = Color(0xFFF6F2E9), onSurface = Color(0xFF17211D),
    surfaceVariant = Color(0xFFEAE3D2), onSurfaceVariant = Color(0xFF5A6158),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFCFAF5),
    surfaceContainer = Color(0xFFF2EDE1), surfaceContainerHigh = Color(0xFFEDE7D8),
    surfaceContainerHighest = Color(0xFFE6DFCD),
    outline = Color(0xFF8A8A78), outlineVariant = Color(0xFFD5CDB8),
    errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF34D399), onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF065F46), onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFFF0A985), secondaryContainer = Color(0xFF6B2F17), onSecondaryContainer = Color(0xFFFBE3D6),
    tertiary = Color(0xFFFBBF24), tertiaryContainer = Color(0xFF78350F), onTertiaryContainer = Color(0xFFFEF3C7),
    // Gecə rejimi: qara fon, boz səthlər
    background = Color(0xFF0C1014), onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF12171C), onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF2A2A2C), onSurfaceVariant = Color(0xFFA1A1A6),
    surfaceContainerLowest = Color(0xFF161C22), surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF1C1C1E), surfaceContainerHigh = Color(0xFF2A2A2C),
    surfaceContainerHighest = Color(0xFF343437),
    outline = Color(0xFF8E8E93), outlineVariant = Color(0xFF3A3A3C),
    errorContainer = Color(0xFF7F1D1D), onErrorContainer = Color(0xFFFEE2E2),
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 25.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.2.sp),
)

@Composable
fun CografiyaTheme(darkOverride: Boolean? = null, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkOverride ?: isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp),
        ),
        content = content,
    )
}
