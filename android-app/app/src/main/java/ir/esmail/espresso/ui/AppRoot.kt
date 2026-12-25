package ir.esmail.espresso.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.esmail.espresso.R
import ir.esmail.espresso.data.ContentBundle
import ir.esmail.espresso.tour.TourBridge
import ir.esmail.espresso.ui.components.CoverArt
import ir.esmail.espresso.ui.components.MiniPlayer
import ir.esmail.espresso.ui.screens.ConversationsScreen
import ir.esmail.espresso.ui.screens.HomeScreen
import ir.esmail.espresso.ui.screens.LibraryScreen
import ir.esmail.espresso.ui.screens.NotebookScreen
import ir.esmail.espresso.ui.screens.PlayerScreen
import ir.esmail.espresso.ui.screens.PodcastsScreen
import ir.esmail.espresso.ui.screens.QuizScreen
import ir.esmail.espresso.ui.screens.ReviewScreen
import ir.esmail.espresso.ui.screens.ScreenScanScreen
import ir.esmail.espresso.ui.screens.SearchScreen
import ir.esmail.espresso.ui.screens.SpeakScreen
import ir.esmail.espresso.ui.screens.StatsScreen
import ir.esmail.espresso.ui.screens.SongLyricsScreen
import ir.esmail.espresso.ui.screens.SettingsScreen
import ir.esmail.espresso.ui.screens.TranslateScreen
import ir.esmail.espresso.ui.theme.espresso

val LocalBottomInset = staticCompositionLocalOf { 0.dp }

private const val ROUTE_HOME = "home"
private const val ROUTE_LIBRARY = "library"
private const val ROUTE_REVIEW = "review"
private const val ROUTE_NOTEBOOK = "notebook"
private const val ROUTE_PODCASTS = "podcasts"
private const val ROUTE_EXPLORE = "explore"
private const val ROUTE_ROLEPLAY = "roleplay"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_PLAYER = "player"
private const val ROUTE_QUIZ = "quiz"
private const val ROUTE_TRANSLATE = "translate"
private const val ROUTE_SONG = "song"
private const val ROUTE_SCAN = "scan"
private const val ROUTE_SEARCH = "search"
private const val ROUTE_SPEAK = "speak"
private const val ROUTE_STATS = "stats"
private const val ROUTE_CONVERSATIONS = "conversations"

private data class Tab(val route: String, val label: String, val icon: ImageVector, val art: Int, val artLight: Int)

private val TABS = listOf(
    Tab(ROUTE_HOME, "خانه", Icons.Rounded.Home, R.drawable.ic3d_home, R.drawable.ic3d_home_light),
    Tab(ROUTE_EXPLORE, "کاوش", Icons.Rounded.Explore, R.drawable.ic3d_explore, R.drawable.ic3d_explore_light),
    Tab(ROUTE_LIBRARY, "کتابخانه", Icons.Rounded.LibraryBooks, R.drawable.ic3d_library, R.drawable.ic3d_library_light),
    Tab(ROUTE_REVIEW, "مرور", Icons.Rounded.Style, R.drawable.ic3d_review, R.drawable.ic3d_review_light),
    Tab(ROUTE_NOTEBOOK, "دفترچه", Icons.Rounded.Bookmarks, R.drawable.ic3d_notebook, R.drawable.ic3d_notebook_light),
)

@Composable
fun AppRoot(vm: AppViewModel) {
    val content by vm.content.collectAsStateWithLifecycle()
    var introduction by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(1350); introduction = false }
    if (introduction) { SplashScreen(); return }
    when (val state = content) {
        is ContentState.Loading -> SplashScreen()
        is ContentState.Failed -> ErrorScreen(message = state.message, onRetry = { vm.loadContent() })
        is ContentState.Ready -> {
            MainNavigation(vm = vm, bundle = state.bundle)
        }
    }
}

@Composable
private fun SplashScreen() {
    val palette = espresso
    Box(
        modifier = Modifier.fillMaxSize().background(palette.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BrandMotion(size = 150.dp)
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Espresso English",
                style = MaterialTheme.typography.headlineSmall,
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(20.dp))
            // A plain ring avoids the heavyweight Material animation progress on cold start.
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .border(2.dp, palette.accent, CircleShape),
            )
        }
    }
}

@Composable
private fun ErrorScreen(message: String, onRetry: () -> Unit) {
    val palette = espresso
    Box(
        modifier = Modifier.fillMaxSize().background(palette.background).statusBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "محتوای درس‌ها بارگذاری نشد",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textTertiary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accent)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "تلاش دوباره",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accentInk,
                )
            }
        }
    }
}

private fun NavHostController.navigateSafe(route: String, builder: NavOptionsBuilder.() -> Unit = {}) {
    navigate(route, builder)
}

private fun NavHostController.popSafe() {
    popBackStack()
}

private fun NavHostController.navigateTopLevel(route: String) {
    navigateSafe(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** Top-level navigation for the tour itself: never blocked by the guard. */
private fun NavHostController.navigateTopLevelRaw(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id)
        launchSingleTop = true
    }
}

@Composable
private fun MainNavigation(vm: AppViewModel, bundle: ContentBundle) {
    val palette = espresso
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route.orEmpty()
    // Route of the *visible* destination ("home", "library", "player", ...), used by the tour.
    val visibleRoute = route.substringBefore('/').substringBefore('?')
    val showChrome = TABS.any { it.route == visibleRoute } && !ir.esmail.espresso.tour.TourBridge.welcomeVisible

    val playerState by vm.player.state.collectAsStateWithLifecycle()
    val currentEpisode = bundle.episode(playerState.episodeId)

    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showChrome) {
                Column {
                    if (currentEpisode != null) {
                        MiniPlayer(
                            state = playerState,
                            title = currentEpisode.titleFa.ifBlank { currentEpisode.title },
                            subtitle = currentEpisode.title,
                            cover = {
                                CoverArt(
                                    episode = currentEpisode,
                                    index = bundle.episodes.indexOf(currentEpisode).coerceAtLeast(0),
                                    modifier = Modifier.size(42.dp),
                                    corner = 12.dp,
                                    numberFraction = 0.34f,
                                    showArcs = false,
                                )
                            },
                            onOpen = { navController.navigateSafe("$ROUTE_PLAYER/${currentEpisode.id}") },
                            onToggle = { vm.player.toggle() },
                            onClose = { vm.player.stopAndClear() },
                        )
                    }
                    BottomBar(
                        current = visibleRoute,
                        onNavigate = { target -> navController.navigateTopLevel(target) },
                    )
                }
            }
        },
    ) { innerPadding ->
        CompositionLocalProvider(LocalBottomInset provides innerPadding.calculateBottomPadding()) {
            Box(Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_HOME,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(ROUTE_HOME, enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                    HomeScreen(
                        vm = vm,
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onOpenEpisode = { navController.navigateSafe("$ROUTE_PLAYER/${it.id}") },
                        onOpenSettings = { navController.navigateSafe(ROUTE_SETTINGS) },
                        onOpenReview = { navController.navigateTopLevel(ROUTE_REVIEW) },
                        onOpenPodcasts = { navController.navigateSafe(ROUTE_PODCASTS) },
                        onOpenLibrary = { navController.navigateTopLevel(ROUTE_LIBRARY) },
                        onOpenTranslate = { navController.navigateSafe(ROUTE_TRANSLATE) },
                        onOpenSongs = { navController.navigateSafe(ROUTE_SONG) },
                        onOpenScan = { navController.navigateSafe(ROUTE_SCAN) },
                        onOpenSearch = { navController.navigateSafe(ROUTE_SEARCH) },
                        onOpenSpeak = { navController.navigateSafe(ROUTE_SPEAK) },
                        onOpenStats = { navController.navigateSafe(ROUTE_STATS) },
                        onOpenExplore = { navController.navigateTopLevel(ROUTE_EXPLORE) },
                        onOpenLibraryFilter = { key, value -> openLibraryFilter(navController, key, value) },
                        onOpenRoleplay = { navController.navigateSafe(ROUTE_ROLEPLAY) },
                        onOpenConversations = { navController.navigateSafe(ROUTE_CONVERSATIONS) },
                    )
                }

                composable(
                    route = "$ROUTE_LIBRARY?filter={filter}",
                    arguments = listOf(navArgument("filter") { type = NavType.StringType; nullable = true; defaultValue = null }),
                    enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) },
                ) { entry ->
                    LibraryScreen(
                        vm = vm,
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onOpenEpisode = { navController.navigateSafe("$ROUTE_PLAYER/${it.id}") },
                        initialFilter = entry.arguments?.getString("filter"),
                    )
                }

                composable(
                    route = ROUTE_ROLEPLAY,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    ir.esmail.espresso.ui.screens.RoleplayScreen(
                        vm = vm,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(ROUTE_EXPLORE, enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                    ir.esmail.espresso.ui.screens.ExploreScreen(
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onOpenLibraryFilter = { key, value -> openLibraryFilter(navController, key, value) },
                        onOpenSearch = { navController.navigateSafe(ROUTE_SEARCH) },
                        onOpenPodcasts = { navController.navigateSafe(ROUTE_PODCASTS) },
                        onOpenRoleplay = { navController.navigateSafe(ROUTE_ROLEPLAY) },
                        onOpenConversations = { navController.navigateSafe(ROUTE_CONVERSATIONS) },
                        onOpenSongs = { navController.navigateSafe(ROUTE_SONG) },
                        onOpenSpeak = { navController.navigateSafe(ROUTE_SPEAK) },
                        onOpenEpisode = { navController.navigateSafe("$ROUTE_PLAYER/${it.id}") },
                    )
                }

                composable(ROUTE_REVIEW, enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                    ReviewScreen(
                        vm = vm,
                        bottomInset = LocalBottomInset.current,
                        onGoToNotebook = { navController.navigateTopLevel(ROUTE_NOTEBOOK) },
                    )
                }

                composable(ROUTE_NOTEBOOK, enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                    NotebookScreen(
                        vm = vm,
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onReview = { navController.navigateTopLevel(ROUTE_REVIEW) },
                    )
                }

                composable(
                    route = ROUTE_PODCASTS,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    PodcastsScreen(
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                        onOpenLesson = { navController.navigateSafe("$ROUTE_PLAYER/${it.id}") },
                    )
                }

                composable(
                    route = ROUTE_CONVERSATIONS,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    ConversationsScreen(
                        vm = vm,
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(ROUTE_SETTINGS, enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) }) {
                    SettingsScreen(vm = vm, bottomInset = LocalBottomInset.current)
                }

                composable(
                    route = ROUTE_TRANSLATE,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    TranslateScreen(
                        vm = vm,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(
                    route = ROUTE_SEARCH,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    SearchScreen(
                        vm = vm,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                        onOpen = { episodeId, segmentId ->
                            navController.navigateSafe("$ROUTE_PLAYER/$episodeId?segment=${java.net.URLEncoder.encode(segmentId, "UTF-8")}")
                        },
                    )
                }

                composable(
                    route = ROUTE_SPEAK,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    SpeakScreen(
                        vm = vm,
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(
                    route = ROUTE_STATS,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    StatsScreen(
                        vm = vm,
                        bundle = bundle,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(
                    route = ROUTE_SONG,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    SongLyricsScreen(
                        vm = vm,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(
                    route = ROUTE_SCAN,
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(140)) },
                    popEnterTransition = { fadeIn(tween(140)) },
                    popExitTransition = { slideOutVertically(tween(220)) { it } },
                ) {
                    ScreenScanScreen(
                        vm = vm,
                        bottomInset = LocalBottomInset.current,
                        onClose = { navController.popSafe() },
                    )
                }

                composable(
                    route = "$ROUTE_PLAYER/{id}?segment={segment}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.StringType },
                        navArgument("segment") { type = NavType.StringType; nullable = true; defaultValue = null },
                    ),
                    enterTransition = { slideInVertically(tween(280)) { it } },
                    exitTransition = { slideOutVertically(tween(240)) { it } },
                    popEnterTransition = { slideInVertically(tween(240)) { it / 4 } },
                    popExitTransition = { slideOutVertically(tween(240)) { it } },
                ) { entry ->
                    val episode = bundle.episode(entry.arguments?.getString("id"))
                    if (episode == null) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        PlayerScreen(
                            vm = vm,
                            episode = episode,
                            bundle = bundle,
                            targetSegmentId = entry.arguments?.getString("segment"),
                            onClose = { navController.popSafe() },
                            onOpenQuiz = { navController.navigateSafe("$ROUTE_QUIZ/${episode.id}") },
                        )
                    }
                }

                composable(
                    route = "$ROUTE_QUIZ/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                    enterTransition = { slideInVertically(tween(260)) { it } },
                    exitTransition = { fadeOut(tween(160)) },
                    popEnterTransition = { fadeIn(tween(160)) },
                    popExitTransition = { slideOutVertically(tween(240)) { it } },
                ) { entry ->
                    val episode = bundle.episode(entry.arguments?.getString("id"))
                    if (episode == null) {
                        LaunchedEffect(Unit) { navController.popBackStack() }
                    } else {
                        QuizScreen(
                            vm = vm,
                            episode = episode,
                            bundle = bundle,
                            onClose = { navController.popSafe() },
                        )
                    }
                }
            }
            // Interactive, mandatory first-run tour (versioned, resumable); sits above every screen.
            ir.esmail.espresso.tour.TourHost(
                vm = vm,
                currentRoute = visibleRoute,
                navigate = { target ->
                    when {
                        target == ir.esmail.espresso.tour.R_LESSON_FIRST -> {
                            val firstId = bundle.episodes.firstOrNull()?.id
                            if (firstId != null) {
                                vm.player.pause()
                                navController.navigate("$ROUTE_PLAYER/$firstId") { launchSingleTop = true }
                            } else {
                                navController.navigateTopLevelRaw(ROUTE_LIBRARY)
                            }
                        }
                        target == ir.esmail.espresso.tour.R_PODCASTS -> navController.navigate(ROUTE_PODCASTS) { launchSingleTop = true }
                        target == ir.esmail.espresso.tour.R_SONG -> navController.navigate(ROUTE_SONG) { launchSingleTop = true }
                        target == ir.esmail.espresso.tour.R_SCAN -> navController.navigate(ROUTE_SCAN) { launchSingleTop = true }
                        target == ir.esmail.espresso.tour.R_ROLEPLAY -> navController.navigate(ROUTE_ROLEPLAY) { launchSingleTop = true }
                        target == ir.esmail.espresso.tour.R_CONVERSATIONS -> navController.navigate(ROUTE_CONVERSATIONS) { launchSingleTop = true }
                        target == ROUTE_SETTINGS -> navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                        TABS.any { it.route == target } -> navController.navigateTopLevelRaw(target)
                        else -> navController.navigate(target) { launchSingleTop = true }
                    }
                },
            )
            }
        }
    }
}

private fun openLibraryFilter(nav: NavHostController, key: String, value: String) {
    nav.navigateTopLevel(ROUTE_LIBRARY)
    nav.navigateSafe("$ROUTE_LIBRARY?filter=$key=$value")
}

/**
 * Floating glass pill — the signature bottom navigation: translucent dark glass, a soft amber
 * glow behind the active tab and an animated label/icon colour.
 */
@Composable
private fun BottomBar(current: String, onNavigate: (String) -> Unit) {
    val palette = espresso
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 10.dp)
            .navigationBarsPadding()
            .shadow(
                elevation = 18.dp,
                shape = RoundedCornerShape(30.dp),
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.verticalGradient(
                    0f to palette.surfaceHigh.copy(alpha = 0.94f),
                    1f to palette.surface.copy(alpha = 0.88f),
                ),
            )
            .border(
                1.dp,
                Color.White.copy(alpha = if (palette.isDark) 0.07f else 0.6f),
                RoundedCornerShape(30.dp),
            ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TABS.forEach { tab ->
                val active = current == tab.route
                val tint by animateColorAsState(
                    if (active) palette.accent else palette.textTertiary,
                    animationSpec = tween(220),
                    label = "tabTint",
                )
                val glow by animateFloatAsState(if (active) 1f else 0f, animationSpec = tween(260), label = "tabGlow")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onNavigate(tab.route) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        palette.accent.copy(alpha = 0.34f * glow),
                                        palette.accent.copy(alpha = 0.10f * glow),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    ) {
                        Image(
                            painter = painterResource(if (palette.isDark) tab.art else tab.artLight),
                            contentDescription = tab.label,
                            modifier = Modifier
                                .size(if (active) 30.dp else 26.dp)
                                .alpha(if (active) 1f else 0.62f),
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
