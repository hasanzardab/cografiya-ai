package az.cografiya.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.notify.NotifPrefs
import az.cografiya.ai.notify.NotifScheduler
import az.cografiya.ai.ui.AppRoot
import az.cografiya.ai.ui.components.UpdatePrompt
import az.cografiya.ai.ui.theme.CografiyaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private val askNotifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Açılış loqosu yalnız ilk kadra qədərdir; sonra ekranların arxasında görünməsin.
        window.setBackgroundDrawableResource(R.color.window_background)
        if (CrashApp.show(this)) return
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        NotifScheduler.sync(this)
        az.cografiya.ai.logic.AppStats.opened(this)
        askNotifPermissionOnce()
        setContent {
            val st by vm.state.collectAsStateWithLifecycle()
            CografiyaTheme(darkOverride = st.darkMode) {
                // Qlobal şrift ölçüsü: Sazlamalardakı slider bütün ekranlara tətbiq olunur
                val base = androidx.compose.ui.platform.LocalDensity.current
                val scaled = androidx.compose.ui.unit.Density(
                    density = base.density,
                    fontScale = (base.fontScale * st.fontScale).coerceIn(0.8f, 1.8f),
                )
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalDensity provides scaled,
                ) {
                    AppRoot(vm)
                    if (BuildConfig.SELF_UPDATE) UpdatePrompt()
                    az.cografiya.ai.ui.components.ForceUpdate()
                }
            }
        }
    }

    /** Android 13+: bildiriş icazəsi ilk açılışda bir dəfə soruşulur (sonra Sazlamalardan idarə olunur). */
    private fun askNotifPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33 || NotifPrefs.permissionAsked(this)) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        NotifPrefs.setPermissionAsked(this)
        askNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val uri = intent?.data
        if (az.cografiya.ai.data.SupabaseAuth.isOAuthCallback(uri)) vm.handleAuthCallback(uri!!)
    }
}
