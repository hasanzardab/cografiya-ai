package az.cografiya.ai.ui

import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Explore
import az.cografiya.ai.ui.components.CurvedNavBar
import az.cografiya.ai.ui.components.NavItem
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.ui.screens.HomeScreen
import az.cografiya.ai.ui.screens.KnowledgeScreen
import az.cografiya.ai.ui.screens.MapViewerScreen
import az.cografiya.ai.ui.screens.MapsScreen
import az.cografiya.ai.ui.screens.MistakesScreen
import az.cografiya.ai.ui.screens.ResultScreen
import az.cografiya.ai.ui.screens.RunnerScreen
import az.cografiya.ai.ui.screens.TestsScreen
import az.cografiya.ai.ui.screens.TopicScreen
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

private val TABS = listOf(
    NavItem("home", "Ana səhifə", Icons.Outlined.Home, Icons.Filled.Home),
    NavItem("tests", "Testlər", Icons.Outlined.Quiz, Icons.Filled.Quiz),
    NavItem("knowledge", "Məlumat", Icons.Outlined.MenuBook, Icons.Filled.MenuBook),
    NavItem("maps", "Xəritələr", Icons.Outlined.Explore, Icons.Filled.Explore),
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val content by vm.content.collectAsStateWithLifecycle()
    val error by vm.loadError.collectAsStateWithLifecycle()
    val userState by vm.state.collectAsStateWithLifecycle()
    val sessionEntered by vm.sessionEntered.collectAsStateWithLifecycle()
    var splashDone by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val ready = content != null || error != null
    if (!splashDone || !ready) {
        az.cografiya.ai.ui.screens.SplashScreen(ready) { splashDone = true }
        return
    }
    if (!userState.entered && !sessionEntered) {
        az.cografiya.ai.ui.screens.LoginScreen(vm)
        return
    }
    if (!userState.onboardingDone) {
        az.cografiya.ai.ui.screens.OnboardingScreen(vm)
        return
    }
    if (content == null) {
        androidx.compose.material3.Text("Xəta: $error")
        return
    }

    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = TABS.any { it.route == route }

    fun go(started: Boolean) { if (started) nav.navigate("run") { launchSingleTop = true } }
    fun openTopic(id: String) { nav.navigate("topic/${Uri.encode(id)}") }

    fun openTab(target: String) {
        nav.navigate(target) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // Oxunaqlılıq üçün bütün tətbiqdə vahid, tək rəngli fon.
    val scheme = MaterialTheme.colorScheme
    val backdrop = if (scheme.background.luminance() < 0.5f) Color(0xFF2A333B) else scheme.background
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to backdrop, 0.45f to scheme.background))) {
    MaterialTheme(colorScheme = scheme.copy(background = Color.Transparent)) {
    CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = scheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                CurvedNavBar(TABS, TABS.indexOfFirst { it.route == route }) { openTab(it.route) }
            }
        },
    ) { pad: PaddingValues ->
        CompositionLocalProvider(az.cografiya.ai.ui.components.LocalNavBarSpace provides pad.calculateBottomPadding()) {
        var refreshing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val context = androidx.compose.ui.platform.LocalContext.current
        androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = refreshing, onRefresh = {
            refreshing = true
            scope.launch {
                val message = vm.refreshContent().fold(
                    { if (it) "Məzmun yeniləndi" else "Məzmun aktualdır" },
                    { "Yeniləmək alınmadı. İnterneti yoxlayın." })
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                refreshing = false
            }
        }) {
        NavHost(nav, startDestination = "home") {
            composable("simulations") {
                az.cografiya.ai.ui.screens.SimulationsScreen(onBack = { nav.popBackStack() }, onOpen = { id -> nav.navigate("game/${Uri.encode(id)}") })
            }
            composable("home") {
                val uri = androidx.compose.ui.platform.LocalUriHandler.current
                HomeScreen(
                    vm,
                    onMistakes = { nav.navigate("mistakes") },
                    onOpenTopic = ::openTopic,
                    onAllGames = { nav.navigate("games") },
                    onTests = { openTab("tests") },
                    onKnowledge = { openTab("knowledge") },
                    onMaps = { openTab("maps") },
                    onExam = { nav.navigate("yaris") },
                    onSettings = { nav.navigate("settings") },
                    onSimulations = { nav.navigate("simulations") },
                    onLink = { link ->
                        val arg = Uri.encode(link.substringAfter('/', ""))
                        when (link.substringBefore('/')) {
                            "https:" -> runCatching { uri.openUri(link) }
                            "game" -> nav.navigate("game/$arg")
                            "map" -> nav.navigate("map/$arg")
                            "topic" -> nav.navigate("topic/$arg")
                            "tests", "knowledge", "maps" -> openTab(link)
                            "games", "simulations", "mistakes" -> nav.navigate(link)
                            "exam" -> nav.navigate("yaris")
                        }
                    },
                )
            }
            composable("notifications") {
                az.cografiya.ai.ui.screens.NotificationsScreen(vm, onBack = { nav.popBackStack() }, onOpenGame = { id -> nav.navigate("game/${Uri.encode(id)}") })
            }
            composable("games") {
                az.cografiya.ai.ui.screens.GamesScreen(onBack = { nav.popBackStack() }, onOpenGame = { id -> nav.navigate("game/${Uri.encode(id)}") })
            }
            composable("settings") { az.cografiya.ai.ui.screens.SettingsScreen(vm, onBack = { nav.popBackStack() }) }
            composable("yaris") { az.cografiya.ai.ui.screens.YarisScreen(vm, onBack = { nav.popBackStack() }) }
            composable("yaris-teacher") { az.cografiya.ai.ui.screens.YarisScreen(vm, onBack = { nav.popBackStack() }, startPage = "teacher") }
            composable("yaris-student") { az.cografiya.ai.ui.screens.YarisScreen(vm, onBack = { nav.popBackStack() }, startPage = "home") }
            composable("tests") {
                TestsScreen(
                    vm,
                    onOpenSection = { key -> nav.navigate("testsection/${Uri.encode(key)}") },
                    onMistakes = { nav.navigate("mistakes") },
                    onTeacher = { nav.navigate("yaris-teacher") },
                    onStudent = { nav.navigate("yaris-student") },
                )
            }
            composable("testsection/{key}", arguments = listOf(navArgument("key") { type = NavType.StringType })) { e ->
                az.cografiya.ai.ui.screens.TestSectionScreen(
                    vm, Uri.decode(e.arguments?.getString("key").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onOpen = { test -> nav.navigate("testintro/${Uri.encode(test.id)}") },
                )
            }
            composable("testintro/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                az.cografiya.ai.ui.screens.TestIntroScreen(
                    vm, Uri.decode(e.arguments?.getString("id").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onStart = { test -> go(vm.startTest(test, false, test.timeSec > 0)) },
                )
            }
            composable("knowledge") {
                KnowledgeScreen(vm, onOpen = ::openTopic, onOpenGroup = { key -> nav.navigate("knowledgegroup/${Uri.encode(key)}") })
            }
            composable("knowledgegroup/{key}", arguments = listOf(navArgument("key") { type = NavType.StringType })) { e ->
                az.cografiya.ai.ui.screens.KnowledgeGroupScreen(
                    vm, Uri.decode(e.arguments?.getString("key").orEmpty()),
                    onBack = { nav.popBackStack() },
                    onOpen = ::openTopic,
                )
            }
            composable("maps") { MapsScreen(vm, onOpen = { id -> nav.navigate("map/${Uri.encode(id)}") }) }
            composable("map/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                MapViewerScreen(vm, Uri.decode(e.arguments?.getString("id").orEmpty()), onBack = { nav.popBackStack() })
            }
            composable("game/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                az.cografiya.ai.ui.screens.GameScreen(Uri.decode(e.arguments?.getString("id").orEmpty()), onBack = { nav.popBackStack() })
            }
            composable("run") {
                RunnerScreen(
                    vm,
                    onFinished = { id -> nav.navigate("result/$id") { popUpTo("run") { inclusive = true } } },
                    onExit = { nav.popBackStack() },
                )
            }
            composable("result/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                ResultScreen(
                    vm, e.arguments?.getString("id").orEmpty(),
                    onHome = { nav.popBackStack("home", inclusive = false) },
                    onRetry = { nav.navigate("run") { launchSingleTop = true } },
                    onMistakes = { nav.navigate("mistakes") },
                    onTests = {
                        // saveState/restoreState olmaz: nəticə ekranı saxlanılıb dərhal geri qayıdırdı
                        nav.navigate("tests") {
                            popUpTo(nav.graph.findStartDestination().id)
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("topic/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { e ->
                TopicScreen(
                    vm, Uri.decode(e.arguments?.getString("id").orEmpty()),
                    onBack = { nav.popBackStack() },
                )
            }
            composable("mistakes") {
                MistakesScreen(vm, onBack = { nav.popBackStack() }, onStart = { nav.navigate("run") { launchSingleTop = true } })
            }
        }
        }
        }
    }
    }
    }
    // Test, yarış, oyun və xəritə zamanı çat gizlənir
    if (route != "run" && route?.startsWith("yaris") != true && route?.startsWith("game/") != true && route?.startsWith("map/") != true) {
        az.cografiya.ai.ui.components.ChatHead()
    }
    }
}
