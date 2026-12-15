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
    secondary = Color(0xFF0E7490), onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE), onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFFB45309), tertiaryContainer = Color(0xFFFEF3C7), onTertiaryContainer = Color(0xFF451A03),
    // Gündüz rejimi: açıq mavi fon
    background = Color(0xFFDCEEFB), onBackground = Color(0xFF0B1220),
    surface = Color(0xFFDCEEFB), onSurface = Color(0xFF0B1220),
    surfaceVariant = Color(0xFFC5E0F5), onSurfaceVariant = Color(0xFF3B556B),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF4FAFF),
    surfaceContainer = Color(0xFFEAF5FD), surfaceContainerHigh = Color(0xFFE0EFFA),
    surfaceContainerHighest = Color(0xFFD3E8F8),
    outline = Color(0xFF6B8CA6), outlineVariant = Color(0xFFB0CDE3),
    errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF34D399), onPrimary = Color(0xFF022C22),
    primaryContainer = Color(0xFF065F46), onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF67E8F9), secondaryContainer = Color(0xFF155E75), onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFFBBF24), tertiaryContainer = Color(0xFF78350F), onTertiaryContainer = Color(0xFFFEF3C7),
    // Gecə rejimi: qara fon, boz səthlər
    background = Color(0xFF000000), onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF121212), onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF2A2A2C), onSurfaceVariant = Color(0xFFA1A1A6),
    surfaceContainerLowest = Color(0xFF000000), surfaceContainerLow = Color(0xFF1C1C1E),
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
