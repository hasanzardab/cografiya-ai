package az.cografiya.ai.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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
import az.cografiya.ai.AppViewModel
import az.cografiya.ai.ui.components.LoadingBox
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import az.cografiya.ai.R

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Ana səhifə", Icons.Filled.Home),
    Tab("tests", "Testlər", Icons.Filled.Quiz),
    Tab("knowledge", "Məlumat", Icons.Filled.MenuBook),
    Tab("maps", "Xəritələr", Icons.Filled.Map),
)

@Composable
fun AppRoot(vm: AppViewModel = viewModel()) {
    val content by vm.content.collectAsStateWithLifecycle()
    val error by vm.loadError.collectAsStateWithLifecycle()
    val userState by vm.state.collectAsStateWithLifecycle()
    val sessionEntered by vm.sessionEntered.collectAsStateWithLifecycle()
    if (!userState.entered && !sessionEntered) {
        az.cografiya.ai.ui.screens.LoginScreen(vm)
        return
    }
    if (content == null) {
        if (error != null) androidx.compose.material3.Text("Xəta: $error") else LoadingBox()
        return
    }

    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val showBar = TABS.any { it.route == route }

    fun go(started: Boolean) { if (started) nav.navigate("run") { launchSingleTop = true } }
    fun openTopic(id: String) { nav.navigate("topic/${Uri.encode(id)}") }

    // Arxa fon: bulanıq vulkan püskürməsi. Ekranların öz fonu şəffaf edilir ki, görünsün.
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(scheme.background)) {
    Image(painterResource(R.drawable.bg_volcano), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
        alpha = if (scheme.background.luminance() < 0.5f) 0.45f else 0.35f)
    MaterialTheme(colorScheme = scheme.copy(background = Color.Transparent)) {
    CompositionLocalProvider(LocalContentColor provides scheme.onBackground) {
    Scaffold(
        containerColor = Color.Transparent,
        contentColor = scheme.onBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    TABS.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, contentDescription = t.label) },
                            label = { Text(t.label) },
                        )
                    }
                }
            }
        },
    ) { pad: PaddingValues ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad).consumeWindowInsets(pad)) {
            composable("home") {
                HomeScreen(
                    vm,
                    onMistakes = { nav.navigate("mistakes") },
                    onOpenTopic = ::openTopic,
                    onAllTopics = {
                        nav.navigate("knowledge") {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenGame = { id -> nav.navigate("game/${Uri.encode(id)}") },
                    onAllGames = { nav.navigate("games") },
                    onSettings = { nav.navigate("settings") },
                )
            }
            composable("games") {
                az.cografiya.ai.ui.screens.GamesScreen(onBack = { nav.popBackStack() }, onOpenGame = { id -> nav.navigate("game/${Uri.encode(id)}") })
            }
            composable("settings") { az.cografiya.ai.ui.screens.SettingsScreen(vm, onBack = { nav.popBackStack() }) }
            composable("tests") {
                TestsScreen(
                    vm,
                    onOpenSection = { key -> nav.navigate("testsection/${Uri.encode(key)}") },
                    onMistakes = { nav.navigate("mistakes") },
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
                        nav.navigate("tests") {
                            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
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
