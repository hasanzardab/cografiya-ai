package az.cografiya.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Coğrafi fon: okean/səma gradienti, yuxarı sağda qlobus (en və uzunluq dairələri),
 * aşağı solda topoqrafik xəritə kimi izohips (hündürlük) xətləri.
 * Gündüz: açıq mavi-yaşıl, gecə: tünd dəniz mavisi.
 */
@Composable
fun GeoBackdrop(dark: Boolean, modifier: Modifier = Modifier) {
    val sky = if (dark) listOf(Color(0xFF020A14), Color(0xFF06243D), Color(0xFF0A3350))
              else listOf(Color(0xFFB7E0F7), Color(0xFFDCEEFB), Color(0xFFCFEBD9))
    val grid = if (dark) Color(0xFF5FB4E6).copy(alpha = 0.20f) else Color(0xFF1D6FA5).copy(alpha = 0.20f)
    val contour = if (dark) Color(0xFF34D399).copy(alpha = 0.22f) else Color(0xFF047857).copy(alpha = 0.24f)
    val land = if (dark) Color(0xFF34D399).copy(alpha = 0.09f) else Color(0xFF16A34A).copy(alpha = 0.13f)
    val ocean = if (dark) Color(0xFF38BDF8).copy(alpha = 0.07f) else Color(0xFF0EA5E9).copy(alpha = 0.10f)

    Canvas(modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(sky))

        // --- qlobus (yuxarı sağ)
        val c = Offset(size.width * 0.92f, size.height * 0.10f)
        val r = size.width * 0.66f
        val sw = 1.2.dp.toPx()
        drawCircle(ocean, radius = r, center = c)
        drawCircle(grid, radius = r, center = c, style = Stroke(width = sw * 1.6f))
        for (i in -2..2) {                         // paralellər
            val y = c.y + r * i / 3f
            val dy = y - c.y
            val half = sqrt(max(r * r - dy * dy, 0f))
            drawLine(grid, Offset(c.x - half, y), Offset(c.x + half, y), strokeWidth = sw)
        }
        for (k in 1..3) {                          // meridianlar
            val rx = r * k / 4f
            drawOval(grid, topLeft = Offset(c.x - rx, c.y - r), size = Size(2 * rx, 2 * r), style = Stroke(width = sw))
        }
        drawLine(grid, Offset(c.x, c.y - r), Offset(c.x, c.y + r), strokeWidth = sw)

        // --- izohips xətləri (aşağı sol)
        val base = Offset(size.width * 0.05f, size.height * 0.97f)
        val maxR = size.width * 0.95f
        val rings = 9
        for (j in rings downTo 1) {
            val rr = maxR * j / rings
            val path = Path()
            val steps = 140
            for (s in 0..steps) {
                val t = 2.0 * PI * s / steps
                val wob = 1.0 + 0.07 * sin(3.0 * t + j * 0.55) + 0.045 * sin(5.0 * t - j * 0.8) + 0.025 * cos(9.0 * t + j)
                val x = base.x + (rr * wob * cos(t)).toFloat()
                val y = base.y + (rr * 0.72f * wob * sin(t)).toFloat()
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            if (j <= 4) drawPath(path, land)
            drawPath(path, contour, style = Stroke(width = if (j % 3 == 0) sw * 1.5f else sw))
        }
    }
}
