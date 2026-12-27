package az.cografiya.ai.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

data class NavItem(val route: String, val label: String, val icon: ImageVector, val accent: Color)

private val Bar = 56.dp
private val Dot = 48.dp

/**
 * Düz naviqasiya paneli — əyri qabar yoxdur, ona görə ana ekran rəngində zolaq yaranmır.
 * Seçilmiş tab rəngli dairədə bir qədər yuxarı qalxır.
 */
@Composable
fun CurvedNavBar(items: List<NavItem>, selected: Int, onSelect: (NavItem) -> Unit) {
    val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barColor = if (isDark) Color(0xF012151A) else Color(0xF01E1D27)
    val idleIcon = if (isDark) Color(0xFFB0B4BA) else Color(0xFFE8E8EC)

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(Bar + inset)
            .background(barColor),
    ) {
        val slot = maxWidth / items.size

        items.forEachIndexed { i, item ->
            val on = i == selected
            val p by animateFloatAsState(
                if (on) 1f else 0f,
                if (on) spring(0.65f, Spring.StiffnessLow) else tween(160),
                label = "dot",
            )
            Box(
                Modifier
                    .offset(x = slot * i)
                    .width(slot)
                    .height(Bar)
                    .selectable(on, remember { MutableInteractionSource() }, null, role = Role.Tab) {
                        onSelect(item)
                    },
                contentAlignment = Alignment.Center,
            ) {
                // Seçilmiş ikon bir az yuxarı + rəngli dairə
                Box(
                    Modifier
                        .offset(y = (-10).dp * p)
                        .size(Dot),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 0.85f + 0.15f * p
                                scaleY = 0.85f + 0.15f * p
                                alpha = p.coerceIn(0f, 1f)
                            }
                            .background(item.accent, CircleShape),
                    )
                    Icon(
                        item.icon,
                        contentDescription = item.label,
                        tint = if (on) Color.White else idleIcon,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
