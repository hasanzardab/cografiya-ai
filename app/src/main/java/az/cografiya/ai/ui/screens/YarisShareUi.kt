package az.cografiya.ai.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import az.cografiya.ai.logic.YarisShare

/** Sistemin «Paylaş» pəncərəsi (WhatsApp, Telegram, e-poçt və s.). */
internal fun shareYaris(context: Context, title: String, code: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, YarisShare.message(title, code))
    context.startActivity(Intent.createChooser(send, "Yarışı paylaş"))
}

/** Müəllim üçün: 6 rəqəmli kod, qoşulma linki, kopyalama və paylaşma düymələri. */
@Composable
internal fun YarisShareCard(title: String, code: String) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    fun copy(text: String, done: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, done, Toast.LENGTH_SHORT).show()
    }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Qoşulma kodu", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer { Text(code, fontSize = 48.sp, letterSpacing = 6.sp, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary) }
            SelectionContainer { Text(YarisShare.link(code), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ copy(code, "Kod kopyalandı") }, Modifier.weight(1f)) { Text("Kodu kopyala") }
                OutlinedButton({ copy(YarisShare.link(code), "Link kopyalandı") }, Modifier.weight(1f)) { Text("Linki kopyala") }
            }
            Button({ shareYaris(context, title, code) }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) { Text("Paylaş", fontWeight = FontWeight.Bold) }
        }
    }
}
