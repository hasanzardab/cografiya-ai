package az.cografiya.ai.ui.screens

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.data.YarisApi
import kotlinx.serialization.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Fields = listOf("name" to "Ad və soyad", "school" to "Məktəb", "grade" to "Sinif / vəzifə", "city" to "Şəhər və ya rayon", "about" to "Haqqımda")

/** Profil sətri. Hesaba daxil olubsa, məlumatlar serverlə sinxronlaşır (supabase/profile.sql). */
@Composable
internal fun ProfileHeader(fallbackName: String, account: String, vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Hər hesabın öz yaddaşı var ki, bir istifadəçinin profili başqasına yazılmasın.
    val prefs = remember(account) { context.getSharedPreferences("cg_profile_$account", Context.MODE_PRIVATE) }
    var status by remember(account) { mutableStateOf("") }
    var data by remember(account) { mutableStateOf((Fields.map { it.first } + "photo").associateWith { prefs.getString(it, "").orEmpty() }) }
    var editing by remember { mutableStateOf(false) }
    fun put(key: String, value: String) { data = data + (key to value); prefs.edit().putString(key, value).putBoolean("dirty", true).apply() }
    // Göndərilməmiş dəyişiklik varsa serverə yazır, yoxdursa serverdəkini götürür.
    suspend fun sync() {
        if (account.isEmpty()) return
        status = runCatching {
            val token = vm.teacherToken() ?: error("token")
            if (prefs.getBoolean("dirty", false)) {
                YarisApi.rpc("profile_set", token) { put("p_data", JsonObject(data.mapValues { JsonPrimitive(it.value) })) }
                prefs.edit().putBoolean("dirty", false).apply()
            } else {
                val remote = YarisApi.rpc("profile_get", token) {}.jsonObject
                if (remote.isNotEmpty()) {
                    data = data.mapValues { remote[it.key]?.jsonPrimitive?.contentOrNull.orEmpty() }
                    prefs.edit().apply { data.forEach { putString(it.key, it.value) } }.apply()
                }
            }
            "☁️ Hesabla sinxrondur"
        }.getOrDefault("⚠️ Sinxronlaşmadı, bu telefonda saxlanıldı")
    }
    LaunchedEffect(account) { sync() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { withContext(Dispatchers.IO) { encodeAvatar(context, uri) }?.let { put("photo", it) } }
    }
    val name = data["name"].orEmpty().ifBlank { fallbackName }

    @Composable
    fun Avatar(size: Int) = Box(Modifier.size(size.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
        val photo = data["photo"].orEmpty()
        if (photo.isEmpty()) Text(name.take(1).uppercase(), fontSize = (size / 2).sp)
        else AsyncImage(remember(photo) { imageModel(photo) }, "Profil şəkli", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }

    Row(Modifier.fillMaxWidth().clickable { editing = true }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Avatar(64)
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            val info = listOf("school", "grade", "city").mapNotNull { data[it]?.takeIf(String::isNotBlank) }.joinToString(" · ")
            Text(info.ifEmpty { "Profili doldurmaq üçün toxunun" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text("✏️")
    }
    if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.labelSmall)
    if (editing) AlertDialog(
        onDismissRequest = { editing = false; scope.launch { sync() } },
        title = { Text("Profil") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(96)
                TextButton({ picker.launch("image/*") }) { Text("Şəkil seç") }
                if (data["photo"].orEmpty().isNotEmpty()) TextButton({ put("photo", "") }) { Text("Şəkli sil") }
                Fields.forEach { (key, label) -> OutlinedTextField(data[key].orEmpty(), { put(key, it.take(if (key == "about") 300 else 120)) }, Modifier.fillMaxWidth(), label = { Text(label) }) }
            }
        },
        confirmButton = { TextButton({ editing = false; scope.launch { sync() } }) { Text("Hazırdır") } },
    )
}

private val Tips = listOf(
    "🌍 cografiya.org" to "Coğrafiya üzrə dərslər, testlər, xəritələr və interaktiv öyrənmə imkanlarını bir araya gətirən təhsil portalıdır.",
    "📱 Tətbiq haqqında" to "Coğrafiyanı telefonda rahat öyrənmək üçün hazırlanıb. Müəllif: Hasan Hasanov.",
    "📝 Testlər" to "Test işlə, səhvlərini təkrarla və nəticələrini izlə.",
    "🗺️ Xəritələr və oyunlar" to "Xəritələrə bax, oyunlarla biliyini möhkəmləndir.",
    "🏆 Yarış" to "Müəllim yarış yaradır, şagirdlər 6 rəqəmli kodla qoşulur.",
)

/** Gözləmə pəncərəsi: məlumatlar 6 saniyədən bir dəyişir, toxunanda növbətisinə keçir. */
@Composable
internal fun WaitingInfo() {
    var i by remember { mutableIntStateOf(0) }
    LaunchedEffect(i) { delay(6000); i = (i + 1) % Tips.size }
    Card(Modifier.fillMaxWidth().clickable { i = (i + 1) % Tips.size }) {
        Column(Modifier.padding(20.dp).heightIn(min = 110.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(Tips[i].first, style = MaterialTheme.typography.titleMedium)
            Text(Tips[i].second)
            Text("${i + 1} / ${Tips.size}", style = MaterialTheme.typography.labelSmall)
        }
    }
}
