package az.cografiya.ai.logic

import android.content.Context
import az.cografiya.ai.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Anonim sayğaclar: saytdakı eyni Supabase `site_stats` cədvəlinə (kind = 'app') yazılır,
 * admin paneldə Statistika bölməsində cədvəl kimi görünür. Cihaz identifikatoru göndərilmir.
 * Debug quraşdırmalar sayılmır. Xəta olarsa səssiz keçir, tətbiqə təsir etmir.
 */
object AppStats {
    private const val ENDPOINT = "https://rhdfijmephdocxksfsix.supabase.co/rest/v1/rpc/hit_stat"
    private const val ANON_KEY = "sb_publishable_GLEkQjz6m-XjYBF4u6lySA_feJMRsU8"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Tətbiq açılanda: ilk açılış (bir dəfə), gündəlik aktiv cihaz (gündə bir dəfə), versiya (versiya dəyişəndə). */
    fun opened(context: Context) {
        if (BuildConfig.DEBUG) return
        val prefs = context.applicationContext.getSharedPreferences("cg_stats", Context.MODE_PRIVATE)
        once(prefs, "first", "first-seen")
        once(prefs, "day", "dau-${LocalDate.now()}")
        once(prefs, "ver", "ver-" + BuildConfig.VERSION_NAME.replace('.', '-'))
    }

    /** Hər bitirilən test üçün +1. */
    fun testDone() {
        if (BuildConfig.DEBUG) return
        scope.launch { send("test-done") }
    }

    private fun once(prefs: android.content.SharedPreferences, slot: String, key: String) {
        if (prefs.getString(slot, null) == key) return
        prefs.edit().putString(slot, key).apply()
        scope.launch { if (!send(key)) prefs.edit().remove(slot).apply() } // alınmasa, növbəti açılışda yenidən cəhd
    }

    private fun send(key: String): Boolean = try {
        val c = URL(ENDPOINT).openConnection() as HttpURLConnection
        try {
            c.requestMethod = "POST"
            c.connectTimeout = 10_000
            c.readTimeout = 10_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("apikey", ANON_KEY)
            c.setRequestProperty("Authorization", "Bearer $ANON_KEY")
            c.outputStream.use { it.write("""{"p_kind":"app","p_key":"$key"}""".toByteArray(Charsets.UTF_8)) }
            c.responseCode in 200..299
        } finally {
            c.disconnect()
        }
    } catch (e: Exception) {
        false
    }
}
