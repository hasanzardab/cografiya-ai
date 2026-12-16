package az.cografiya.ai.data

import android.content.Context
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

    suspend fun loadContent(): Content = withContext(Dispatchers.IO) {
        fun read(name: String) = context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val tests = AppJson.decodeFromString<TestsFile>(read("tests.json")).tests
        val kb = AppJson.decodeFromString<KnowledgeFile>(read("knowledge.json"))
        val facts = runCatching { AppJson.decodeFromString<FactsFile>(read("facts.json")).items }.getOrDefault(emptyList())
        val maps = runCatching { AppJson.decodeFromString<MapsFile>(read("maps.json")).items }.getOrDefault(emptyList())
        Content(tests, kb.categories, kb.topics, facts, maps)
    }

    fun update(transform: (UserState) -> UserState) {
        _state.update(transform)
        runCatching { prefs.edit().putString(KEY, AppJson.encodeToString(UserState.serializer(), _state.value)).apply() }
    }

    private fun loadState(): UserState = runCatching {
        prefs.getString(KEY, null)?.let { AppJson.decodeFromString(UserState.serializer(), it) }
    }.getOrNull() ?: UserState()

    private companion object { const val KEY = "user_state_v1" }
}
