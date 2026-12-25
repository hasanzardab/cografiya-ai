package az.cografiya.ai.ui.components

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDate(ts: Long): String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.forLanguageTag("az")).format(Date(ts))

fun formatClock(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    return "%02d:%02d".format(s / 60, s % 60)
}
