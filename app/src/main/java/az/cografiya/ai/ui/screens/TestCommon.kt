package az.cografiya.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.data.TestDef

/** Saytdakı imtahan portalının (quizzes.html) ortaq elementləri. */

internal val ExamShape = RoundedCornerShape(20.dp)

internal fun testIcon(t: TestDef): String = when (t.id) {
    "ksq" -> "📘"; "bsq" -> "📗"; "bsq2" -> "📙"; "miq" -> "📕"
    else -> when (t.kind) { "KSQ" -> "📘"; "BSQ" -> "📗"; "MİQ" -> "📕"; "Sertifikasiya" -> "🏅"; else -> "📒" }
}

internal fun limitLabel(sec: Int) = if (sec > 0) "${sec / 60} dəq" else "Limitsiz"

@Composable
internal fun ExamCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val base = modifier.shadow(6.dp, ExamShape).clip(ExamShape).background(MaterialTheme.colorScheme.surfaceContainerLowest)
    Column(if (onClick != null) base.clickable(onClick = onClick) else base, content = content)
}

@Composable
internal fun LevelBadge(level: String) {
    val c = when (level) {
        "Asan" -> Color(0xFF059669)
        "Orta" -> Color(0xFFD97706)
        "Çətin", "Peşəkar" -> Color(0xFFE11D48)
        "Qarışıq" -> Color(0xFF7C3AED)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        level, color = c, fontSize = 11.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.14f)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
internal fun IconTile(emoji: String, size: Dp = 48.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, fontSize = (size.value * 0.5f).sp) }
}

@Composable
internal fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.titleMedium)
        Text(label.uppercase(), fontSize = 9.sp, letterSpacing = 0.6.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
