package az.cografiya.ai.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import az.cografiya.ai.BuildConfig
import az.cografiya.ai.data.AppJson
import az.cografiya.ai.data.AppRepository
import az.cografiya.ai.data.FactsFile
import az.cografiya.ai.data.fetchUpdate
import az.cografiya.ai.logic.DailyFact
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Hər gün Bakı vaxtı ilə təxminən 09:00-da «Günün faktı» bildirişi. */
class DailyFactWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (!NotifPrefs.dailyFact(c)) return Result.success()
        val today = DailyFact.today()
        if (NotifPrefs.lastFactDay(c) == today.toString()) return Result.success()
        val facts = runCatching { AppRepository(c).loadContent().facts }.getOrDefault(emptyList())
        val fact = DailyFact.pick(facts, today) ?: return Result.success()
        if (Notifier.showDailyFact(c, fact, today)) NotifPrefs.setLastFactDay(c, today.toString())
        return Result.success()
    }
}

/** GitHub-da yeni versiya olub-olmadığını yoxlayır; hər yeniləmə üçün bir dəfə bildiriş göndərir. */
class UpdateCheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (!NotifPrefs.updates(c)) return Result.success()
        val u = fetchUpdate(BuildConfig.VERSION_CODE) ?: return Result.success()
        if (u.code <= NotifPrefs.lastUpdateCode(c)) return Result.success()
        if (Notifier.showUpdate(c, u)) NotifPrefs.setLastUpdateCode(c, u.code)
        return Result.success()
    }
}

/** Hər saat GitHub-dakı test və məzmunu yoxlayıb yükləyir. */
class HolidayWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runCatching {
            val c = applicationContext
            val now = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Baku"))
            val today = now.toLocalDate().toString()
            val prefs = c.getSharedPreferences("cg_holiday", Context.MODE_PRIVATE)
            if (now.hour < 9 || prefs.getString("sent", null) == today) return@runCatching
            val json = az.cografiya.ai.data.AssetSync.open(c, "holidays.json").bufferedReader().use { it.readText() }
            val o = org.json.JSONObject(json)
            val text = o.optString(today).ifEmpty { o.optString(today.substring(5)) }
            if (text.isNotEmpty() && Notifier.showHoliday(c, text)) prefs.edit().putString("sent", today).apply()
        }
        return Result.success()
    }
}

class ContentSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result =
        AppRepository(applicationContext).let { repo ->
            if (repo.syncContent().isFailure) return@let Result.retry()
            repo.loadContent()
            val cfg = az.cografiya.ai.logic.Cfg
            val prefs = applicationContext.getSharedPreferences("cg_notice", Context.MODE_PRIVATE)
            if (cfg.noticeText.isNotBlank() && prefs.getString("sent", "") != cfg.noticeId &&
                Notifier.showNotice(applicationContext, cfg.noticeTitle, cfg.noticeText)
            ) prefs.edit().putString("sent", cfg.noticeId).apply()
            Result.success()
        }
}


/** Hər gün Bakı vaxtı ilə təxminən 19:00-da öyrənmə xatırlatması. */
class StudyReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        if (!NotifPrefs.studyReminder(c)) return Result.success()
        val today = DailyFact.today().toString()
        if (NotifPrefs.lastStudyDay(c) == today) return Result.success()
        val state = withContext(Dispatchers.IO) {
            runCatching { AppRepository(c).state.value }.getOrNull()
        } ?: return Result.success()
        val mistakes = state.mistakes.count { !it.mastered }
        val todayActive = today in state.activeDays
        if (Notifier.showStudyReminder(c, mistakes, todayActive)) {
            NotifPrefs.setLastStudyDay(c, today)
        }
        return Result.success()
    }
}

object NotifScheduler {
    private const val FACT = "daily_fact_work"
    private const val UPDATE = "update_check_work"
    private const val CONTENT = "content_sync_work"
    private const val STUDY = "study_reminder_work"
    private val BAKU = ZoneId.of("Asia/Baku")

    private fun delayToNine(): Long {
        val now = ZonedDateTime.now(BAKU)
        var target = now.toLocalDate().atTime(9, 0).atZone(BAKU)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return Duration.between(now, target).toMillis()
    }

    /** Açar vəziyyətinə görə işləri qurur və ya ləğv edir. Tətbiq açılanda və açar dəyişəndə çağırılır. */
    fun sync(c: Context) {
        Notifier.ensureChannels(c)
        val wm = WorkManager.getInstance(c)
        val content = PeriodicWorkRequestBuilder<ContentSyncWorker>(1, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        wm.enqueueUniquePeriodicWork("holiday", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<HolidayWorker>(3, TimeUnit.HOURS).build())
        wm.enqueueUniquePeriodicWork(CONTENT, ExistingPeriodicWorkPolicy.KEEP, content)
        if (NotifPrefs.dailyFact(c)) {
            val req = PeriodicWorkRequestBuilder<DailyFactWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayToNine(), TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniquePeriodicWork(FACT, ExistingPeriodicWorkPolicy.KEEP, req)
        } else wm.cancelUniqueWork(FACT)

        if (BuildConfig.SELF_UPDATE && NotifPrefs.updates(c)) {
            val req = PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniquePeriodicWork(UPDATE, ExistingPeriodicWorkPolicy.KEEP, req)
        } else wm.cancelUniqueWork(UPDATE)

        if (NotifPrefs.studyReminder(c)) {
            val req = PeriodicWorkRequestBuilder<StudyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayToEvening(), TimeUnit.MILLISECONDS)
                .build()
            wm.enqueueUniquePeriodicWork(STUDY, ExistingPeriodicWorkPolicy.KEEP, req)
        } else wm.cancelUniqueWork(STUDY)
    }

    private fun delayToEvening(): Long {
        val now = ZonedDateTime.now(BAKU)
        var target = now.toLocalDate().atTime(19, 0).atZone(BAKU)
        if (!target.isAfter(now)) target = target.plusDays(1)
        return Duration.between(now, target).toMillis()
    }
}
