package ir.esmail.espresso.tour

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ir.esmail.espresso.ui.AppViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.esmail.espresso.ui.theme.espresso

/**
 * Sits above the NavHost and drives the whole tour:
 *  1. decides on launch whether the tour should show (DataStore),
 *  2. shows the welcome/personalisation screen,
 *  3. navigates to each step's route and draws the spotlight overlay,
 *  4. persists pause/progress.
 *
 * [navigate] performs top-level navigation for tab routes and pushes player/settings for others.
 * [currentRoute] is read to skip steps whose route cannot be reached (e.g. no lesson yet).
 */
@Composable
fun TourHost(
    vm: AppViewModel,
    currentRoute: String,
    navigate: (route: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val controller = remember {
        TourController(TourStore(context), tourSteps()).also { TourBridge.controller = it }
    }
    val settings by vm.settings.collectAsStateWithLifecycle()
    var showWelcome by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    val palette = espresso

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { controller.dispose(); TourBridge.controller = null }
    }

    // The tour is a lock: while it runs, back navigation is swallowed so the spotlight can never
    // be stranded on a screen the learner left. «بعداً ادامه می‌دهم» in the overlay is the exit.
    androidx.activity.compose.BackHandler(enabled = controller.active && controller.current != null) { }

    LaunchedEffect(Unit) {
        val store = controller.store
        val p = store.current()
        val needs = controller.steps.any { it.version > p.version } && !p.completed
        ready = true
        if (needs) {
            // Welcome + personalisation only on a true first launch (nothing saved yet). A paused
            // tour (stepIndex > 0) resumes straight at its step.
            showWelcome = p.version == 0 && p.stepIndex == 0
            if (!showWelcome) controller.start()
        }
    }

    // Follow the controller's route requests.
    LaunchedEffect(controller.requestedRoute) {
        val target = controller.requestedRoute ?: return@LaunchedEffect
        val step = controller.current ?: return@LaunchedEffect
        // Steps that need a lesson assume the first lesson is openable from Home.
        navigate(if (step.route == R_LESSON_FIRST) R_LESSON_FIRST else target)
    }

    if (showWelcome) {
        val initial = Personalisation(
            cefr = settings.cefrLevel.ifBlank { "B1" },
            accent = settings.accent.ifBlank { "us" },
            topics = settings.topics.split(',').filter { it.isNotBlank() }.toSet().ifEmpty { setOf("daily") },
            goalMinutes = settings.dailyGoalMinutes,
        )
        Box(modifier.fillMaxSize()) {
            TourWelcomeScreen(
                initial = initial,
                onDone = { p ->
                    vm.setPersonalisation(p.cefr, p.accent, p.topics.joinToString(","))
                    if (p.goalMinutes != settings.dailyGoalMinutes) vm.setDailyGoal(p.goalMinutes)
                    showWelcome = false
                    controller.start()
                },
                onLater = {
                    showWelcome = false
                    controller.skipWelcome()
                },
            )
        }
        return
    }

    val step = controller.current
    // Hide the spotlight while the learner has navigated somewhere else (e.g. opened a tool from a
    // highlighted card): a tooltip for the Library makes no sense on top of the Role-play screen.
    // The tour stays active and re-appears when they come back to the step's route.
    val onStepRoute = step?.route == currentRoute || (step?.route == R_LESSON_FIRST && currentRoute == "player")
    if (controller.active && step != null && onStepRoute) {
        val bounds = step.anchor?.let { controller.registry.rect(it) }
        TourOverlay(
            frame = TourFrame(
                step = step,
                index = controller.index + controller.numberingOffset,
                total = controller.queue.size + controller.numberingOffset,
                anchorBounds = bounds,
                // Never lock "بعدی" behind a target that is not on screen.
                actionDone = controller.actionDone ||
                    (step.expects == TourAction.TAP_ANCHOR && bounds == null),
            ),
            boundsProvider = { controller.registry.rect(it) },
            onNext = { controller.next() },
            onLater = { controller.later() },
        )
    }
}

/** True while the tour is running so screens can report the actions the current step expects. */
@Composable
fun rememberTourActionReporter(): (TourAction) -> Unit {
    val context = LocalContext.current
    // The controller is a singleton-per-process for simplicity; screens reach it via this accessor.
    return remember { { action -> TourBridge.report(action) } }
}

/** Process-wide bridge so screens can report tour actions without threading a controller down. */
object TourBridge {
    @Volatile
    var controller: TourController? = null

    fun report(action: TourAction) { controller?.report(action) }
}
