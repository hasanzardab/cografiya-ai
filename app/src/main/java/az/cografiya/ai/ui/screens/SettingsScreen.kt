package az.cografiya.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel

private val Shape = RoundedCornerShape(24.dp)

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(
            Modifier.fillMaxWidth().shadow(6.dp, Shape).clip(Shape).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), content = content,
        )
    }
}

/** Profil və sazlamalar: hesab, görünüş, mətn ölçüsü, hədəf, çıxış. */
@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val st by vm.state.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val guest = st.email.isBlank() && st.username.isBlank()
    val name = st.username.ifBlank { "Qonaq" }
    var confirmOut by remember { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
                Text("Profil və sazlamalar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Panel("Hesab") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Brush.linearGradient(listOf(BlueA, BlueB))), contentAlignment = Alignment.Center) {
                        if (guest) Icon(Icons.Filled.Person, null, tint = Color.White)
                        else Text(name.first().uppercase(), color = Color.White, style = MaterialTheme.typography.titleLarge)
                    }
                    Column {
                        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (guest) "Qeydiyyatsız istifadə (nəticələr yalnız bu telefondadır)" else st.email.ifBlank { "cografiya.org hesabı" },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (guest) {
                    Button(onClick = { vm.signOut() }, modifier = Modifier.fillMaxWidth()) { Text("Daxil ol / Qeydiyyatdan keç") }
                } else {
                    OutlinedButton(onClick = { confirmOut = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Çıxış")
                    }
                }
            }
        }
        item {
            Panel("Görünüş") {
                Text("Tema", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = st.darkMode == null, onClick = { vm.setDarkMode(null) }, label = { Text("Sistem") })
                    FilterChip(selected = st.darkMode == false, onClick = { vm.setDarkMode(false) }, label = { Text("Gündüz") })
                    FilterChip(selected = st.darkMode == true, onClick = { vm.setDarkMode(true) }, label = { Text("Gecə") })
                }
                Text("Oxu mətninin ölçüsü: ${(st.fontScale * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(value = st.fontScale, onValueChange = { vm.setFontScale(it) }, valueRange = 0.8f..1.6f)
            }
        }
        item {
            Panel("Hədəf imtahan") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MİQ", "KSQ", "BSQ").forEach { g ->
                        FilterChip(selected = st.goal == g, onClick = { vm.setGoal(g) }, label = { Text(g) })
                    }
                }
            }
        }
        item {
            Panel("Haqqında") {
                Text("Coğrafiya.org tətbiqi", style = MaterialTheme.typography.titleSmall)
                Text("Sayt və tətbiq eyni hesabdan istifadə edir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("cografiya.org saytını aç", color = BlueA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { uri.openUri("https://cografiya.org") })
            }
        }
    }

    if (confirmOut) {
        AlertDialog(
            onDismissRequest = { confirmOut = false },
            title = { Text("Hesabdan çıxılsın?") },
            text = { Text("Test nəticələriniz bu telefonda qalır. Yenidən daxil ola bilərsiniz.") },
            confirmButton = { TextButton(onClick = { confirmOut = false; vm.signOut() }) { Text("Çıx") } },
            dismissButton = { TextButton(onClick = { confirmOut = false }) { Text("Ləğv et") } },
        )
    }
}
