package az.cografiya.ai.ui.screens

import az.cografiya.ai.data.goalOf
import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import az.cografiya.ai.logic.DailyFact
import az.cografiya.ai.notify.NotifPrefs
import az.cografiya.ai.notify.NotifScheduler
import az.cografiya.ai.notify.Notifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.AppUpdate
import az.cografiya.ai.ui.components.FeedbackForm
import az.cografiya.ai.data.fetchUpdate
import kotlinx.coroutines.launch

private val Shape = RoundedCornerShape(24.dp)

/** Telefon ayarlarındakı kimi sətir: toxunanda içi açılır. */
@Composable
private fun Panel(title: String, icon: String, hint: String, content: @Composable ColumnScope.() -> Unit) {
    var open by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    Column {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(icon, style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (open) "▾" else "›", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (open) Column(Modifier.padding(start = 40.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        HorizontalDivider()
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
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteErr by remember { mutableStateOf<String?>(null) }
    var showReport by remember { mutableStateOf(false) }

    // ---- Yeniləmə yoxlanışı ----
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<AppUpdate?>(null) }
    var syncing by remember { mutableStateOf(false) }
    var syncMsg by remember { mutableStateOf<String?>(null) }

    // ---- Bildirişlər ----
    val ctx = LocalContext.current
    val content by vm.content.collectAsStateWithLifecycle()
    var factOn by remember { mutableStateOf(NotifPrefs.dailyFact(ctx)) }
    var studyOn by remember { mutableStateOf(NotifPrefs.studyReminder(ctx)) }
    var updOn by remember { mutableStateOf(NotifPrefs.updates(ctx)) }
    var canPost by remember { mutableStateOf(Notifier.canPost(ctx)) }
    val askPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { canPost = Notifier.canPost(ctx) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canPost = Notifier.canPost(ctx) }
    fun needPermission() { if (Build.VERSION.SDK_INT >= 33 && !canPost) askPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Geri") }
                Text("Profil və sazlamalar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        item { ProfileHeader(name, st.email.ifBlank { st.username }, vm); HorizontalDivider() }
        item {
            Panel("Hesab", "👤", "Giriş, çıxış, hesabı silmək") {
                Text(if (guest) "Qeydiyyatsız istifadə (nəticələr yalnız bu telefondadır)" else st.email.ifBlank { "cografiya.org hesabı" }, style = MaterialTheme.typography.bodySmall)
                if (guest) {
                    Button(onClick = { vm.signOut() }, modifier = Modifier.fillMaxWidth()) { Text("Daxil ol / Qeydiyyatdan keç") }
                } else {
                    OutlinedButton(onClick = { confirmOut = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Çıxış")
                    }
                    TextButton(onClick = { deleteErr = null; confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Hesabı sil", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        item {
            Panel("Görünüş", "🎨", "Tema və mətn ölçüsü") {
                Text("Tema", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = st.darkMode == null, onClick = { vm.setDarkMode(null) }, label = { Text("Sistem") })
                    FilterChip(selected = st.darkMode == false, onClick = { vm.setDarkMode(false) }, label = { Text("Gündüz") })
                    FilterChip(selected = st.darkMode == true, onClick = { vm.setDarkMode(true) }, label = { Text("Gecə") })
                }
                Text("Oxu mətninin ölçüsü: ${(st.fontScale * 100).toInt()}%", style = MaterialTheme.typography.titleSmall)
                Slider(value = st.fontScale, onValueChange = { vm.setFontScale(it) }, valueRange = 0.8f..1.6f)
                TextButton(onClick = { vm.resetOnboarding() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Tanıtımı yenidən göstər")
                }
            }
        }
        if (BuildConfig.AI_CHAT_ENABLED) {
            item {
                Panel("Çat köməkçisi", "💬", "Coğrafiya AI qabarcığı") {
                    LaunchedEffect(Unit) { az.cografiya.ai.data.Chat.load(ctx) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Çat düyməsini göstər", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                        Switch(checked = az.cografiya.ai.data.Chat.enabled, onCheckedChange = { az.cografiya.ai.data.Chat.enable(ctx, it) })
                    }
                }
            }
        }
        item {
            Panel("Bildirişlər", "🔔", "Gündəlik məlumat və yeniləmə xəbəri") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Bilirsinizmi?", style = MaterialTheme.typography.titleSmall)
                        Text("Hər səhər saat 09:00-da", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = factOn, onCheckedChange = {
                        factOn = it; NotifPrefs.setDailyFact(ctx, it); NotifScheduler.sync(ctx); if (it) needPermission()
                    })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Öyrənmə xatırlatması", style = MaterialTheme.typography.titleSmall)
                        Text("Hər axşam saat 19:00-da səhv dəftəri və məşq", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = studyOn, onCheckedChange = {
                        studyOn = it; NotifPrefs.setStudyReminder(ctx, it); NotifScheduler.sync(ctx); if (it) needPermission()
                    })
                }
                if (BuildConfig.SELF_UPDATE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Yeniləmə", style = MaterialTheme.typography.titleSmall)
                            Text("Yeni versiya çıxanda xəbər ver", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = updOn, onCheckedChange = {
                            updOn = it; NotifPrefs.setUpdates(ctx, it); NotifScheduler.sync(ctx); if (it) needPermission()
                        })
                    }
                }
                if (!canPost && (factOn || studyOn || (BuildConfig.SELF_UPDATE && updOn))) {
                    Text(
                        "Bildirişlər telefonun sazlamalarında bağlıdır, ona görə heç nə göndərilmir.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                    )
                    OutlinedButton(
                        onClick = {
                            ctx.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Telefonda bildirişləri aç") }
                }
                OutlinedButton(
                    onClick = {
                        val fact = DailyFact.pick(content?.facts.orEmpty())
                        if (fact != null) Notifier.showDailyFact(ctx, fact)
                    },
                    enabled = canPost,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Sınaq bildirişi göndər") }
            }
        }
        item {
            Panel("Hədəf imtahan", "🎯", "Qəbul, Sertifikasiya, MİQ") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Qəbul", "Sertifikasiya", "MİQ").forEach { g ->
                        FilterChip(selected = goalOf(st.goal) == g, onClick = { vm.setGoal(g) }, label = { Text(g) })
                    }
                }
            }
        }
        item {
            Panel("Yeniləmələr", "🔄", "Versiya və məzmun") {
                Text("Versiya ${BuildConfig.VERSION_NAME.removeSuffix("-debug")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (BuildConfig.SELF_UPDATE) {
                    Button(
                        onClick = {
                            checking = true; checked = false
                            scope.launch {
                                found = fetchUpdate(BuildConfig.VERSION_CODE)
                                checking = false; checked = true
                            }
                        },
                        enabled = !checking,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (checking) "Yoxlanılır…" else "Yeniləmələri yoxla") }
                }
                OutlinedButton(
                    onClick = {
                        syncing = true; syncMsg = null
                        scope.launch {
                            val r = vm.refreshContent()
                            syncMsg = r.fold(
                                onSuccess = { if (it) "Test və məzmun yeniləndi." else "Məzmun artıq aktualdır." },
                                onFailure = { "Məzmun yenilənmədi. İnternet bağlantısını yoxlayın." },
                            )
                            syncing = false
                        }
                    },
                    enabled = !syncing,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (syncing) "Yüklənir…" else "Test və məzmunu yenilə") }
                syncMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                val u = found
                if (BuildConfig.SELF_UPDATE && checked && u != null) {
                    Text("Yeni versiya mövcuddur (${u.code}).", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { uri.openUri(u.url) }, modifier = Modifier.fillMaxWidth()) { Text("Yenilə") }
                } else if (BuildConfig.SELF_UPDATE && checked) {
                    Text("Yeni versiya tapılmadı. Ən son versiyadasınız (internet bağlantısı yoxdursa, yoxlamaq mümkün olmur).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Panel("Haqqında", "ℹ️", "Sayt, gizlilik, xəta bildirmək") {
                Text("Coğrafiya.org tətbiqi", style = MaterialTheme.typography.titleSmall)
                Text("cografiya.org coğrafiya üzrə dərsləri, testləri, xəritələri və interaktiv öyrənmə imkanlarını bir araya gətirən təhsil platformasıdır. Veb-sayt və mobil tətbiq eyni hesab sistemi ilə əlaqələndirilir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("cografiya.org saytını aç", color = AccentA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { uri.openUri("https://cografiya.org") })
                Text("Gizlilik siyasəti", color = AccentA, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { uri.openUri("https://cografiya.org/gizlilik.html") })
                OutlinedButton(onClick = { showReport = true }, modifier = Modifier.fillMaxWidth()) { Text("🐞 Xəta bildir (ekran şəkli ilə)") }
                Text("Developed by Hasan Hasanov", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    if (showReport) {
        AlertDialog(
            onDismissRequest = { showReport = false },
            title = { Text("Xəta bildir") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeedbackForm(defaultContact = st.email)
                }
            },
            confirmButton = { TextButton(onClick = { showReport = false }) { Text("Bağla") } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { if (!deleting) confirmDelete = false },
            title = { Text("Hesab həmişəlik silinsin?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Hesabınız cografiya.org serverindən silinəcək (sayt və tətbiq eyni hesabdan istifadə edir). Bu telefondakı test nəticələri və səhv dəftəri də təmizlənəcək. Bu əməliyyat geri qaytarılmır.")
                    deleteErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        deleting = true; deleteErr = null
                        scope.launch {
                            vm.deleteAccount()
                                .onSuccess { confirmDelete = false }
                                .onFailure { deleteErr = it.message ?: "Hesab silinmədi. Bir az sonra yenidən cəhd edin." }
                            deleting = false
                        }
                    },
                ) { Text(if (deleting) "Silinir…" else "Hesabı sil", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(enabled = !deleting, onClick = { confirmDelete = false }) { Text("Ləğv et") } },
        )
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
