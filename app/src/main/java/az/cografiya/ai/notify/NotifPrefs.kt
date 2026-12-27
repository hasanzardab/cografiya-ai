package az.cografiya.ai.notify

import android.content.Context

/** Bildiriş seçimləri (Sazlamalardakı açarlar) və təkrar göndərmənin qarşısını alan qeydlər. */
object NotifPrefs {
    private fun p(c: Context) = c.getSharedPreferences("notif_prefs", Context.MODE_PRIVATE)

    fun dailyFact(c: Context) = p(c).getBoolean("daily_fact", true)
    fun setDailyFact(c: Context, v: Boolean) = p(c).edit().putBoolean("daily_fact", v).apply()

    /** Zəng bölməsində artıq baxılmış yeniliklər. */
    fun seenNews(c: Context): Set<String> = p(c).getStringSet("seen_news", emptySet()).orEmpty().toSet()
    fun setSeenNews(c: Context, v: Set<String>) = p(c).edit().putStringSet("seen_news", v).apply()

    fun updates(c: Context) = p(c).getBoolean("updates", true)
    fun setUpdates(c: Context, v: Boolean) = p(c).edit().putBoolean("updates", v).apply()

    /** Son bildiriş göndərilən yeniləmənin versiya kodu (eyni yeniləmə üçün təkrar bildiriş getməsin). */
    fun lastUpdateCode(c: Context) = p(c).getInt("last_update_code", 0)
    fun setLastUpdateCode(c: Context, v: Int) = p(c).edit().putInt("last_update_code", v).apply()

    /** Faktın göndərildiyi son gün (yyyy-MM-dd). */
    fun lastFactDay(c: Context) = p(c).getString("last_fact_day", "") ?: ""
    fun setLastFactDay(c: Context, v: String) = p(c).edit().putString("last_fact_day", v).apply()

    /** İcazə dialoqu ilk açılışda yalnız bir dəfə avtomatik soruşulur. */
    fun permissionAsked(c: Context) = p(c).getBoolean("permission_asked", false)
    fun setPermissionAsked(c: Context) = p(c).edit().putBoolean("permission_asked", true).apply()

    /** Axşam öyrənmə xatırlatması (səhv dəftəri / gündəlik məşq). */
    fun studyReminder(c: Context) = p(c).getBoolean("study_reminder", true)
    fun setStudyReminder(c: Context, v: Boolean) = p(c).edit().putBoolean("study_reminder", v).apply()

    /** Son öyrənmə xatırlatmasının günü (yyyy-MM-dd). */
    fun lastStudyDay(c: Context) = p(c).getString("last_study_day", "") ?: ""
    fun setLastStudyDay(c: Context, v: String) = p(c).edit().putString("last_study_day", v).apply()
}
