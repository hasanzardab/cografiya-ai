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
    private const val ID_FACT = 1001
    private const val ID_UPDATE = 1002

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
    }

    /** İcazə verilib və bildirişlər söndürülməyibsə true. */
    fun canPost(c: Context): Boolean = NotificationManagerCompat.from(c).areNotificationsEnabled()

    private fun openApp(c: Context): PendingIntent = PendingIntent.getActivity(
        c, 0,
        Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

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
}
