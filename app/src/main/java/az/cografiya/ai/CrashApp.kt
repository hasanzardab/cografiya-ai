package az.cografiya.ai

import android.app.Activity
import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** Çökmə mətnini yadda saxlayır ki, növbəti açılışda kompütersiz görmək mümkün olsun. */
class CrashApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Compose state saxlayan obyektlər ilk kadrdan əvvəl yaradılmalıdır. Arxa planda və ya
        // kompozisiya zamanı yaranarsa, oxunanda "Reading a state that was created..." xətası verir.
        az.cografiya.ai.logic.Cfg.minApk
        az.cografiya.ai.data.AssetSync.version
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                file(this).writeText(
                    "Versiya: ${BuildConfig.VERSION_NAME}\nAndroid: ${Build.VERSION.SDK_INT}\n" +
                        "Cihaz: ${Build.MODEL}\n\n" + error.stackTraceToString(),
                )
            }
            previous?.uncaughtException(thread, error)
        }
    }

    companion object {
        private fun file(c: Context) = File(c.filesDir, "crash.txt")

        /** Əvvəlki çökmə varsa onu göstərir və true qaytarır. Compose işlətmir. */
        fun show(activity: Activity): Boolean {
            val f = file(activity)
            if (!f.isFile) return false
            val text = runCatching { f.readText() }.getOrDefault("")
            val copy = Button(activity).apply {
                this.text = "Kopyala"
                setOnClickListener {
                    activity.getSystemService(ClipboardManager::class.java)
                        .setPrimaryClip(ClipData.newPlainText("crash", text))
                    Toast.makeText(activity, "Kopyalandı", Toast.LENGTH_SHORT).show()
                }
            }
            val retry = Button(activity).apply {
                this.text = "Yenidən aç"
                setOnClickListener { f.delete(); activity.recreate() }
            }
            val body = TextView(activity).apply { this.text = text; setTextIsSelectable(true) }
            activity.setContentView(
                LinearLayout(activity).apply {
                    orientation = LinearLayout.VERTICAL
                    fitsSystemWindows = true
                    setPadding(32, 32, 32, 32)
                    addView(copy)
                    addView(retry)
                    addView(ScrollView(activity).apply { addView(body) })
                },
            )
            return true
        }
    }
}
