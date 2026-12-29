package az.cografiya.ai.notify

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import az.cografiya.ai.MainActivity
import az.cografiya.ai.R
import az.cografiya.ai.data.AppUpdate
import az.cografiya.ai.data.Fact
import az.cografiya.ai.logic.DailyFact
import java.time.LocalDate

/** Bildiriş kanalları və göndərmə. */
object Notifier {
    const val CH_FACT = "daily_fact"
    const val CH_UPDATE = "app_update"
    const val CH_STUDY = "study_reminder"
    private const val ID_FACT = 1001
    private const val ID_UPDATE = 1002
    private const val ID_STUDY = 1003

    fun ensureChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_FACT, "Bilirsinizmi?", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Hər səhər bir maraqlı coğrafiya faktı" },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_UPDATE, "Tətbiq yeniləmələri", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Yeni versiya çıxanda xəbər verir" },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_STUDY, "Öyrənmə xatırlatması", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "Səhv dəftəri və gündəlik məşq xatırlatması" },
        )
    }

    /** İcazə verilib və bildirişlər söndürülməyibsə true. */
    fun canPost(c: Context): Boolean = NotificationManagerCompat.from(c).areNotificationsEnabled()

    private fun openApp(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 0,
        Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    @SuppressLint("MissingPermission")
    fun showNotice(c: Context, title: String, text: String): Boolean {
        if (!canPost(c)) return false
        ensureChannels(c)
        val n = NotificationCompat.Builder(c, CH_FACT).setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title.ifBlank { "Coğrafiya.org" }).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(c)).setAutoCancel(true).build()
        NotificationManagerCompat.from(c).notify(7002, n)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showHoliday(c: Context, text: String): Boolean {
        if (!canPost(c)) return false
        ensureChannels(c)
        val n = NotificationCompat.Builder(c, CH_FACT)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Coğrafiya.org ailəsi")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(c))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(c).notify(7001, n)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showDailyFact(c: Context, fact: Fact, day: LocalDate = DailyFact.today()): Boolean {
        if (!canPost(c)) return false
        ensureChannels(c)
        val n = NotificationCompat.Builder(c, CH_FACT)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Bilirsinizmi? · ${DailyFact.label(day)}")
            .setContentText(fact.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(fact.text))
            .setContentIntent(openApp(c))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(c).notify(ID_FACT, n)
        return true
    }

    @SuppressLint("MissingPermission")
    fun showUpdate(c: Context, u: AppUpdate): Boolean {
        if (!canPost(c)) return false
        ensureChannels(c)
        val open = PendingIntent.getActivity(
            c, 1, Intent(Intent.ACTION_VIEW, Uri.parse(u.url)),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = u.notes.trim().ifBlank { "Tətbiqin yeni versiyasını yükləyin." }
        val n = NotificationCompat.Builder(c, CH_UPDATE)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle("Yeni versiya mövcuddur")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .addAction(0, "Yenilə", open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(c).notify(ID_UPDATE, n)
        return true
    }

    /** Axşam öyrənmə xatırlatması: səhv sayı və ya ümumi motivasiya. */
    @SuppressLint("MissingPermission")
    fun showStudyReminder(c: Context, mistakeCount: Int, todayActive: Boolean): Boolean {
        if (!canPost(c)) return false
        ensureChannels(c)
        val (title, text) = when {
            mistakeCount > 0 ->
                "Səhv dəftərində $mistakeCount sual var" to
                    "Bir neçə dəqiqə ayırıb səhvlərini təkrar et — zəif mövzularını gücləndir."
            !todayActive ->
                "Bu gün hələ məşq etməmisən" to
                    "10 sual həll et və ya bir mövzu oxu. Kiçik addımlar böyük nəticə verir."
            else ->
                "Günün təkrarı" to
                    "Bir az təkrar etmək istəyirsən? Testlər və səhv dəftəri səni gözləyir."
        }
        val n = NotificationCompat.Builder(c, CH_STUDY)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(c))
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(c).notify(ID_STUDY, n)
        return true
    }
}
