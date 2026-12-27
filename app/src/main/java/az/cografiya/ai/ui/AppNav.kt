package az.cografiya.ai.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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

private data class Tab(val route: String, val label: String, val icon: ImageVector, val from: Color, val to: Color)

private val TabAccent = Color(0xFF0B6B57)

private val TABS = listOf(
    Tab("home", "Ana səhifə", Icons.Filled.Home, TabAccent, TabAccent),
    Tab("tests", "Testlər", Icons.Filled.Quiz, TabAccent, TabAccent),
    Tab("knowledge", "Məlumat", Icons.Filled.MenuBook, TabAccent, TabAccent),
    Tab("maps", "Xəritələr", Icons.Filled.Explore, TabAccent, TabAccent),
)

/**
 * Rəngli, animasiyalı naviqasiya ikonu. Seçilməyəndə solğun rəngli lövhə üzərində öz rəngində,
 * seçiləndə gradient lövhə + ağ ikon: zıplayır (spring) və hər bölmənin öz hərəkəti var
 * (ev yuxarı-aşağı, test yırğalanır, kitab səhifə çevirir, kompas əyilir).
 */
@Composable
private fun AnimatedTabIcon(tab: Tab, index: Int, selected: Boolean) {
    val pop by animateFloatAsState(
        if (selected) 1.14f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "pop",
    )
    val fill by animateFloatAsState(if (selected) 1f else 0f, tween(280), label = "fill")
    val idle = rememberInfiniteTransition(label = "idle")
    val phase by idle.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "phase",
    )
    val k = phase * fill
    val density = LocalDensity.current.density
    val shape = RoundedCornerShape(16.dp)
    val bgFrom = tab.from.copy(alpha = fill)
    val bgTo = tab.to.copy(alpha = fill)
    Box(
        Modifier
            .graphicsLayer { scaleX = pop; scaleY = pop }
            .shadow((8 * fill).dp, shape, ambientColor = tab.from, spotColor = tab.from)
            .size(width = 54.dp, height = 34.dp)
            .clip(shape)
            .background(Brush.linearGradient(listOf(bgFrom, bgTo))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            tab.icon, contentDescription = tab.label,
            tint = lerp(MaterialTheme.colorScheme.onSurfaceVariant, Color.White, fill),
            modifier = Modifier.size(24.dp).graphicsLayer {
                when (index) {
                    0 -> translationY = -3f * density * k
                    1 -> rotationZ = 14f * k
                    2 -> { cameraDistance = 12f * density; rotationY = 28f * k }
                    else -> rotationZ = 22f * k
                }
            },
        )
    }
}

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
                NavigationBar(
                    containerColor = scheme.surfaceContainerLowest,
                    tonalElevation = 0.dp,
                    modifier = Modifier.shadow(16.dp),
                ) {
                    TABS.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { openTab(t.route) },
                            icon = { AnimatedTabIcon(t, i, route == t.route) },
                            label = {
                                // Ad bir sətirdə qalsın («Ana səhifə» iki yerə bölünürdü)
                                Text(t.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, fontWeight = if (route == t.route) FontWeight.Bold else FontWeight.Medium)
                            },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = Color.Transparent),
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
                    onAllGames = { nav.navigate("games") },
                    onTests = { openTab("tests") },
                    onKnowledge = { openTab("knowledge") },
                    onMaps = { openTab("maps") },
                    onExam = { nav.navigate("yaris") },
                    onSettings = { nav.navigate("settings") },
                    onNotifications = { nav.navigate("notifications") },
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
    // Test, yarış, oyun və xəritə zamanı çat gizlənir
    if (route != "run" && route?.startsWith("yaris") != true && route?.startsWith("game/") != true && route?.startsWith("map/") != true) {
        az.cografiya.ai.ui.components.ChatHead()
    }
    }
}
