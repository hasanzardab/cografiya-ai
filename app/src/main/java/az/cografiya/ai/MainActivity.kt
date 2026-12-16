package az.cografiya.ai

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
        setContent {
            val st by vm.state.collectAsStateWithLifecycle()
            CografiyaTheme(darkOverride = st.darkMode) {
                AppRoot(vm)
                UpdatePrompt()
            }
        }
    }
}
