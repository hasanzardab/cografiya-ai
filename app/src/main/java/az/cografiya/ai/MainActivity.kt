package az.cografiya.ai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import az.cografiya.ai.ui.AppRoot
import az.cografiya.ai.ui.components.UpdatePrompt
import az.cografiya.ai.ui.theme.CografiyaTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val st by vm.state.collectAsStateWithLifecycle()
            CografiyaTheme(darkOverride = st.darkMode) {
                AppRoot(vm)
                UpdatePrompt()
            }
        }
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
