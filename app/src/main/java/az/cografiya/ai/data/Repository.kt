package az.cografiya.ai.data

import android.content.Context
import az.cografiya.ai.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/** Məzmun assets-dən oxunur; istifadəçi vəziyyəti SharedPreferences-də JSON kimi saxlanır (Room/KSP lazım deyil). */
class AppRepository(private val context: Context) {
    private val prefs = context.getSharedPreferences("cografiya_ai", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<UserState> = _state.asStateFlow()

    private val contentDir get() = File(context.filesDir, "content")

    /** Yüklənmiş məzmun yalnız eyni APK versiyası üçün etibarlıdır; yeni APK gələndə assets-dəki daha təzə olur. */
    private fun overrideValid() = prefs.getInt(KEY_BASE, -1) == BuildConfig.VERSION_CODE

    private fun readBundled(name: String) =
        context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    private fun readDownloaded(name: String): String? =
        File(contentDir, name).takeIf { overrideValid() && it.isFile }?.readText(Charsets.UTF_8)

    private fun parse(read: (String) -> String?): Content {
        // tests-update.json yalnız tətbiqin içindən oxunur: bu testlər tətbiq yeniləndikdə görünür.
        val later = runCatching { AppJson.decodeFromString<TestsFile>(readBundled("tests-update.json")).tests }.getOrDefault(emptyList())
        val tests = (AppJson.decodeFromString<TestsFile>(read("tests.json")!!).tests + later).distinctBy { it.id }
        val kb = AppJson.decodeFromString<KnowledgeFile>(read("knowledge.json")!!)
        val facts = runCatching { AppJson.decodeFromString<FactsFile>(read("facts.json")!!).items }.getOrDefault(emptyList())
        val maps = runCatching { AppJson.decodeFromString<MapsFile>(read("maps.json")!!).items }.getOrDefault(emptyList())
        return Content(
            tests.filter { az.cografiya.ai.logic.Cfg.visible(it.id) }, kb.categories, kb.topics, facts,
            maps.map { m -> m.copy(src = m.src?.let { AssetSync.resolve(context, it) }) },
        )
    }

    suspend fun loadContent(): Content = withContext(Dispatchers.IO) {
        // Əvvəl yüklənmiş (yenilənmiş) məzmun; xətalı/yarımçıq olarsa APK-dakı məzmuna qayıdır.
        az.cografiya.ai.logic.Cfg.load(runCatching { AssetSync.open(context, "config.json").bufferedReader().use { it.readText() } }.getOrDefault("{}"))
        runCatching { parse { readDownloaded(it) ?: readBundled(it) } }
            .getOrElse { parse(::readBundled) }
    }

    /**
     * GitHub-dan test, bilik, fakt və xəritə siyahısı fayllarını yükləyir.
     * Əvvəl hamısını yoxlayır (parse), yalnız sonra diskə yazır — yarımçıq yükləmə mövcud məzmunu pozmur.
     * Nəticə: true = məzmun dəyişdi, false = artıq aktual idi. İnternet/server xətasında Result.failure.
     */
    suspend fun syncContent(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val fresh = FILES.associateWith { download(it) }
            parse { fresh[it] } // yararsız JSON olarsa burada istisna atılır, heç nə yazılmır
            val changed = FILES.any { fresh[it] != (readDownloaded(it) ?: readBundled(it)) }
            if (changed) {
                contentDir.mkdirs()
                FILES.forEach { name ->
                    val tmp = File(contentDir, "$name.tmp")
                    tmp.writeText(fresh.getValue(name), Charsets.UTF_8)
                    val dst = File(contentDir, name)
                    if (!tmp.renameTo(dst)) { tmp.copyTo(dst, overwrite = true); tmp.delete() }
                }
                prefs.edit().putInt(KEY_BASE, BuildConfig.VERSION_CODE).apply()
            }
            val files = runCatching { AssetSync.sync(context) }
            if (!changed) files.getOrThrow() else true
        }
    }

    private fun download(name: String): String {
        val c = URL("$RAW_BASE/$name").openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000
            c.readTimeout = 15000
            check(c.responseCode == 200) { "HTTP ${c.responseCode}: $name" }
            return c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { c.disconnect() }
    }

    fun update(transform: (UserState) -> UserState) {
        _state.update(transform)
        runCatching { prefs.edit().putString(KEY, AppJson.encodeToString(UserState.serializer(), _state.value)).apply() }
    }

    /**
     * Cihazdakı nəticələrin hansı hesaba aid olduğunu izləyir. Başqa hesaba keçəndə əvvəlkinin
     * məlumatı ayrıca saxlanılır ki, bir şagirdin nəticəsi o birinin hesabına yazılmasın.
     */
    fun adoptOwner(email: String) {
        val owner = prefs.getString(KEY_OWNER, null)
        if (owner == email) return
        if (owner != null) {
            val json = AppJson.encodeToString(Progress.serializer(), _state.value.progress())
            prefs.edit().putString(STASH + owner, json).apply()
            val mine = runCatching {
                AppJson.decodeFromString(Progress.serializer(), prefs.getString(STASH + email, null)!!)
            }.getOrDefault(Progress())
            update { it.with(mine) }
        }
        prefs.edit().putString(KEY_OWNER, email).apply()
    }

    /** Hesab silinəndə ona aid yerli qeydləri də silir. */
    fun forgetOwner() {
        val owner = prefs.getString(KEY_OWNER, null) ?: return
        prefs.edit().remove(STASH + owner).remove(KEY_OWNER).apply()
    }

    private fun loadState(): UserState = runCatching {
        prefs.getString(KEY, null)?.let { AppJson.decodeFromString(UserState.serializer(), it) }
    }.getOrNull() ?: UserState()

    private companion object {
        const val KEY = "user_state_v1"
        const val KEY_OWNER = "progress_owner"
        const val STASH = "progress_"
        const val KEY_BASE = "content_base_code"
        const val RAW_BASE = "https://raw.githubusercontent.com/hasanzardab/cografiya-content/main/app/src/main/assets"
        val FILES = listOf("tests.json", "knowledge.json", "facts.json", "maps.json")
    }
}
