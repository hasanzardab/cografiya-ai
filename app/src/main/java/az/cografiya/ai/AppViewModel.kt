package az.cografiya.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import az.cografiya.ai.data.AppJson
import az.cografiya.ai.data.AppRepository
import az.cografiya.ai.data.Progress
import az.cografiya.ai.data.YarisApi
import az.cografiya.ai.data.mergeProgress
import az.cografiya.ai.data.progress
import az.cografiya.ai.data.with
import az.cografiya.ai.data.Content
import az.cografiya.ai.data.Question
import az.cografiya.ai.data.TestDef
import az.cografiya.ai.data.TestResult
import az.cografiya.ai.data.UserState
import az.cografiya.ai.logic.Analytics
import az.cografiya.ai.logic.AppStats
import az.cografiya.ai.logic.TestEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.put
import java.time.LocalDate

/** Aktiv test sessiyası (məşq və ya imtahan rejimi). */
data class Session(
    val title: String,
    val testId: String?,
    val questions: List<Question>,
    val instant: Boolean,                 // true = cavabdan dərhal sonra nəticə + AI izahı
    val timeSec: Int,                     // 0 = limitsiz
    val index: Int = 0,
    val chosen: Map<Int, Int> = emptyMap(),
    val startedAt: Long = System.currentTimeMillis(),
    val code: String = "",               // testin qısa kodu (KSQ, BSQ 1...)
    val optionOrders: List<List<Int>> = questions.map { TestEngine.optionOrder(it) },
) {
    val current: Question get() = questions[index]
    val isLast: Boolean get() = index == questions.lastIndex
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = AppRepository(app)
    val state: StateFlow<UserState> = repo.state

    private val _content = MutableStateFlow<Content?>(null)
    val content: StateFlow<Content?> = _content.asStateFlow()
    private val _loadError = MutableStateFlow<String?>(null)
    val loadError: StateFlow<String?> = _loadError.asStateFlow()

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private var accountEmail = ""
    private var accessToken: String = "" // yalnız yaddaşda saxlanır, diskə yazılmır
    private var tokenAt = 0L
    private val tokenLock = Mutex()
    private val syncLock = Mutex()

    init {
        syncProgress()
        viewModelScope.launch {
            try {
                val c = repo.loadContent()
                _content.value = c
            } catch (e: Exception) {
                _loadError.value = e.message ?: "Məlumat yüklənmədi"
            }
            refreshContent() // açılışda yeni testləri yoxlayır; internet yoxdursa səssiz keçir
        }
    }

    /** Test/bilik/fakt məzmununu GitHub-dan yeniləyir (APK lazım deyil). true = dəyişiklik oldu. */
    suspend fun refreshContent(): Result<Boolean> {
        val r = repo.syncContent()
        if (r.getOrNull() == true) runCatching { repo.loadContent() }.onSuccess { _content.value = it }
        return r
    }

    // ---------- Giriş (cografiya.org ilə eyni Supabase hesabı və ya qonaq) ----------
    private val _sessionEntered = MutableStateFlow(false)
    val sessionEntered: StateFlow<Boolean> = _sessionEntered.asStateFlow()

    /** Qonaq: account == null. remember == false → hesab yalnız bu açılış üçün (diskdə saxlanmır). */
    fun enter(account: az.cografiya.ai.data.SupabaseAuth.Account?, remember: Boolean) {
        accessToken = account?.accessToken.orEmpty()
        tokenAt = System.currentTimeMillis()
        accountEmail = account?.email.orEmpty()
        if (accountEmail.isNotBlank()) repo.adoptOwner(accountEmail)
        _sessionEntered.value = true
        repo.update {
            it.copy(
                entered = remember,
                username = account?.name.orEmpty(),
                email = if (remember) account?.email.orEmpty() else "",
                refreshToken = if (remember) account?.refreshToken.orEmpty() else "",
            )
        }
        syncProgress()
    }

    private fun currentEmail() = accountEmail.ifBlank { state.value.email }

    /** Serverdəki və cihazdakı nəticələri birləşdirir. İnternet yoxdursa növbəti dəfə cəhd edilir. */
    fun syncProgress() {
        viewModelScope.launch {
            syncLock.withLock {
                runCatching {
                    val email = currentEmail()
                    if (email.isBlank()) return@runCatching
                    repo.adoptOwner(email)
                    val token = teacherToken() ?: return@runCatching
                    val remote = AppJson.decodeFromJsonElement(Progress.serializer(), YarisApi.rpc("progress_get", token) {})
                    if (currentEmail() != email) return@runCatching // bu arada hesab dəyişib
                    repo.update { it.with(mergeProgress(it.progress(), remote)) }
                    val merged = AppJson.encodeToJsonElement(Progress.serializer(), state.value.progress())
                    YarisApi.rpc("progress_set", token) { put("p_data", merged) }
                }
            }
        }
    }

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()
    fun clearAuthMessage() { _authMessage.value = null }

    /** Google girişindən qayıdan ünvan (az.cografiya.ai://auth-callback?code=...). */
    fun handleAuthCallback(uri: android.net.Uri) {
        viewModelScope.launch {
            az.cografiya.ai.data.SupabaseAuth.completeOAuth(getApplication<Application>(), uri)
                .onSuccess { (account, remember) -> enter(account, remember) }
                .onFailure { _authMessage.value = it.message ?: "Google ilə giriş alınmadı." }
        }
    }

    /** Müəllim əməliyyatları üçün etibarlı token; yoxdursa null. */
    suspend fun teacherToken(): String? = tokenLock.withLock {
        if (accessToken.isNotBlank() && System.currentTimeMillis() - tokenAt < 50 * 60_000) return@withLock accessToken
        val refresh = state.value.refreshToken
        if (refresh.isBlank()) return@withLock accessToken.ifBlank { null }
        val (access, next) = az.cografiya.ai.data.YarisApi.refresh(refresh) ?: return@withLock null
        accessToken = access
        tokenAt = System.currentTimeMillis()
        repo.update { it.copy(refreshToken = next) }
        access
    }

    fun setDarkMode(dark: Boolean?) = repo.update { it.copy(darkMode = dark) }

    // ---------- Ayarlar ----------
    fun setGoal(goal: String) = repo.update { it.copy(goal = goal) }
    fun setFontScale(v: Float) = repo.update { it.copy(fontScale = v.coerceIn(0.8f, 1.6f)) }
    fun completeOnboarding() = repo.update { it.copy(onboardingDone = true) }
    fun resetOnboarding() = repo.update { it.copy(onboardingDone = false) }
    fun setReadProgress(topicId: String, p: Float) = repo.update {
        val old = it.readProgress[topicId] ?: 0f
        val moved = if (p > old + 0.04f || (p >= 0.999f && old < 0.999f)) it.copy(readProgress = it.readProgress + (topicId to p.coerceAtMost(1f))) else it
        if (moved.lastTopicId != topicId) moved.copy(lastTopicId = topicId) else moved
    }

    /** Hesabı serverdən silir və telefondakı bütün yerli məlumatı sıfırlayır. Uğurlu olsa giriş ekranı açılır. */
    suspend fun deleteAccount(): Result<Unit> {
        val r = az.cografiya.ai.data.SupabaseAuth.deleteAccount(accessToken, state.value.refreshToken)
        if (r.isSuccess) {
            accessToken = ""
            accountEmail = ""
            _sessionEntered.value = false
            repo.forgetOwner()
            repo.update { UserState() }
        }
        return r
    }

    /** Hesabdan çıxış: giriş ekranı yenidən açılır. */
    fun signOut() {
        accessToken = ""
        accountEmail = ""
        _sessionEntered.value = false
        repo.update { it.copy(entered = false, username = "", email = "", refreshToken = "") }
    }

    // ---------- Test sessiyası ----------
    private fun begin(title: String, testId: String?, qs: List<Question>, instant: Boolean, timeSec: Int, code: String = ""): Boolean {
        if (qs.isEmpty()) return false
        _session.value = Session(title, testId, qs, instant, timeSec, code = code)
        return true
    }

    fun startTest(test: TestDef, instant: Boolean, timed: Boolean): Boolean =
        begin(test.title, test.id, test.questions, instant, TestEngine.timeLimit(test, test.questions.size, timed), test.code)

    /** "Sürətli 10 sual": hədəf (Qəbul/Sertifikasiya/MİQ) üzrə təsadüfi 10 sual. */
    fun startQuick(count: Int = 10): Boolean {
        val c = _content.value ?: return false
        // Qəbula KSQ və BSQ testləri daxildir
        val goal = az.cografiya.ai.data.goalOf(state.value.goal)
        val kinds = if (goal == "Qəbul") listOf("KSQ", "BSQ") else listOf(goal)
        val pool = c.tests.filter { it.kind in kinds }.flatMap { it.questions }.ifEmpty { c.allQuestions }
        return begin("Sürətli $count sual", null, TestEngine.pickQuick(pool, count), true, 0)
    }

    fun startCategoryQuiz(category: String, count: Int = 5): Boolean {
        val c = _content.value ?: return false
        val title = c.categoryTitle(category)
        return begin("$title: $count sual", null, TestEngine.forCategory(c.allQuestions, category, count), true, 0)
    }

    fun startMistakeQuiz(count: Int = 10): Boolean {
        val c = _content.value ?: return false
        val qs = state.value.mistakes.filter { !it.mastered }.sortedByDescending { it.count }
            .mapNotNull { c.questionIndex[it.questionId] }.take(count)
        return begin("Səhv dəftəri: mini-test", null, qs, true, 0)
    }

    fun startFromQuestions(ids: List<String>, title: String): Boolean {
        val c = _content.value ?: return false
        return begin(title, null, ids.mapNotNull { c.questionIndex[it] }, true, 0)
    }

    fun choose(option: Int) = _session.update { s ->
        if (s == null || (s.instant && s.chosen.containsKey(s.index))) s
        else if (!s.instant && s.chosen[s.index] == option) s.copy(chosen = s.chosen - s.index)   // imtahan rejimi: eyni variantı təkrar basmaq seçimi ləğv edir
        else s.copy(chosen = s.chosen + (s.index to option))
    }

    fun goTo(i: Int) = _session.update { s -> if (s != null && i in s.questions.indices) s.copy(index = i) else s }

    fun previous() = _session.update { s -> if (s != null && s.index > 0) s.copy(index = s.index - 1) else s }

    /** Növbəti suala keç; sonuncudursa testi bitir və nəticə id-sini qaytar. */
    fun advance(onFinished: (String) -> Unit) {
        val s = _session.value ?: return
        if (s.isLast) finish(onFinished) else _session.value = s.copy(index = s.index + 1)
    }

    fun finish(onFinished: (String) -> Unit) {
        val s = _session.value ?: return
        val now = System.currentTimeMillis()
        val result = TestEngine.buildResult("r$now", s.testId, s.title, s.questions, s.chosen, s.startedAt, now)
        repo.update { st ->
            st.copy(
                results = (listOf(result) + st.results).take(60),
                mistakes = TestEngine.applyMistakes(st.mistakes, result.answers, now),
                activeDays = Analytics.addDay(st.activeDays, LocalDate.now()),
            )
        }
        _session.value = null
        AppStats.testDone()
        syncProgress()
        s.testId?.let { sendToSite(it, result) }
        onFinished(result.id)
    }

    /** Bitmiş testi saytda da görünsün deyə göndərir (yalnız hesabla daxil olanda). */
    private fun sendToSite(testId: String, result: TestResult) {
        if (currentEmail().isBlank()) return
        val test = _content.value?.tests?.firstOrNull { it.id == testId }
        viewModelScope.launch {
            runCatching {
                val token = teacherToken() ?: return@runCatching
                YarisApi.saveExamResult(
                    token, testId, result.correct, result.total,
                    TestEngine.isPassed(test, result), result.durationSec,
                )
            }.onFailure { android.util.Log.w("ExamResult", it) }
        }
    }

    fun discardSession() { _session.value = null }
}
