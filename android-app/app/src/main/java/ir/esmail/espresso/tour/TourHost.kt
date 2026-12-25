package ir.esmail.espresso.tour

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsOwner
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.esmail.espresso.ui.AppViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs

private fun visibleRouteFor(stepRoute: String): String =
    if (stepRoute == R_LESSON_FIRST) "player" else stepRoute

/**
 * Sits above the NavHost and drives the tour without ever trapping the user:
 *  - First launch only: shows the personalisation screen once.
 *  - Back button pauses the tour (never locks navigation).
 *  - Navigating elsewhere leaves the tour active with a «برو به این صفحه» chip instead of hiding
 *    or swallowing touches.
 *  - Never starts lesson playback; pauses anything already playing when entering a lesson step.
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

    SideEffect { TourBridge.welcomeVisible = showWelcome }

    DisposableEffect(Unit) {
        onDispose {
            TourBridge.welcomeVisible = false
            controller.dispose()
            TourBridge.controller = null
        }
    }

    BackHandler(enabled = controller.active && controller.current != null) {
        controller.later()
    }

    LaunchedEffect(Unit) {
        val p = controller.store.current()
        if (!p.welcomeSeen && p.version == 0) {
            showWelcome = true
        }
    }

    LaunchedEffect(controller.active, controller.index, controller.navRequestTick, showWelcome) {
        if (showWelcome || !controller.active) return@LaunchedEffect
        val step = controller.current ?: return@LaunchedEffect
        val targetVisible = visibleRouteFor(step.route)
        if (currentRoute != targetVisible) {
            navigate(if (step.route == R_LESSON_FIRST) R_LESSON_FIRST else step.route)
        }
    }

    LaunchedEffect(currentRoute, controller.active, controller.index) {
        if (controller.active && currentRoute == "player") {
            vm.player.pause()
        }
    }

    val localView = LocalView.current
    val density = LocalDensity.current
    val screenHpx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val bandTopPx = with(density) { 112.dp.toPx() }
    val bandBottomPx = with(density) { (LocalConfiguration.current.screenHeightDp - 190).coerceAtLeast(360).dp.toPx() }

    LaunchedEffect(controller.active, controller.index, controller.navRequestTick, currentRoute, showWelcome) {
        val step = controller.current ?: return@LaunchedEffect
        val tag = step.anchor ?: return@LaunchedEffect
        if (!controller.active || showWelcome) return@LaunchedEffect
        if (currentRoute != visibleRouteFor(step.route)) return@LaunchedEffect

        val getter = runCatching { localView.javaClass.getMethod("getSemanticsOwner") }.getOrNull()
            ?: return@LaunchedEffect
        delay(420)
        var posSign = 1f
        var probeDone = false
        var searchDir = 1f
        var stuckCount = 0

        val marginInsideVp = with(density) { 12.dp.toPx() }
        val stepBandPx = with(density) { 56.dp.toPx() }

        repeat(36) {
            val rect = controller.registry.rect(tag)
            val owner = runCatching { getter.invoke(localView) as? SemanticsOwner }.getOrNull() ?: return@LaunchedEffect
            val root = runCatching { owner.rootSemanticsNode }.getOrNull() ?: return@LaunchedEffect
            val candidates = findVerticalScrollables(root)
            if (candidates.isEmpty()) return@LaunchedEffect
            val centerY = screenHpx * 0.45f
            val fallbackNode = candidates.filter { it.boundsInWindow.top <= centerY && it.boundsInWindow.bottom >= centerY }
                .minByOrNull { it.boundsInWindow.height } ?: candidates.maxByOrNull { it.boundsInWindow.height }!!
            val node = if (rect != null) {
                candidates.filter { it.boundsInWindow.top <= rect.center.y && it.boundsInWindow.bottom >= rect.center.y }
                    .minByOrNull { it.boundsInWindow.height } ?: fallbackNode
            } else {
                fallbackNode
            }

            val vpTop = node.boundsInWindow.top.toFloat()
            val vpBottom = node.boundsInWindow.bottom.toFloat()
            val bandTopEff = maxOf(bandTopPx, vpTop + marginInsideVp)
            val bandBotEff = minOf(bandBottomPx, vpBottom - marginInsideVp)
            if (bandBotEff - bandTopEff < 80f) return@LaunchedEffect
            val anchorH = rect?.height ?: 0f
            val maxAnchorH = minOf(bandBotEff - bandTopEff - 16f, screenHpx * 0.25f).coerceAtLeast(120f)
            val desiredTopMin = bandTopEff
            val desiredTopMax = minOf(
                bandTopEff + stepBandPx,
                bandBotEff - minOf(anchorH, bandBotEff - bandTopEff - 16f) - 8f,
            ).coerceAtLeast(desiredTopMin)
            val notClippedVertically = rect == null ||
                (rect.top >= vpTop - 2f && rect.bottom <= vpBottom + 2f && rect.top >= bandTopPx - 60f && rect.bottom <= bandBottomPx + 60f)
            if (rect != null && notClippedVertically && rect.height <= maxAnchorH && rect.top in desiredTopMin..desiredTopMax) {
                return@LaunchedEffect
            }
            val action = runCatching { node.config[SemanticsActions.ScrollBy].action }.getOrNull()
                ?: return@LaunchedEffect
            fun scrollPos(): Float? =
                runCatching { node.config[SemanticsProperties.VerticalScrollAxisRange].value.invoke() }.getOrNull()

            if (!probeDone) {
                val s0 = scrollPos()
                runCatching { action.invoke(0f, 60f) }
                delay(180)
                val s1 = scrollPos()
                if (s0 != null && s1 != null && abs(s1 - s0) > 1f) posSign = if (s1 > s0) 1f else -1f
                probeDone = true
            }

            val beforePos = scrollPos()
            val deltaOffset: Float
            if (rect != null) {
                val targetTop = (desiredTopMin + desiredTopMax) * 0.5f
                deltaOffset = (rect.top - targetTop).coerceIn(-520f, 520f)
                if (abs(deltaOffset) < 10f) return@LaunchedEffect
            } else {
                deltaOffset = searchDir * (node.boundsInWindow.height * 0.20f).coerceIn(240f, 420f)
            }

            runCatching { action.invoke(0f, deltaOffset * posSign) }
            delay(220)
            val afterPos = scrollPos()
            if (beforePos != null && afterPos != null) {
                val actualDelta = afterPos - beforePos
                if (rect != null) {
                    val movedInWantedDirection = (actualDelta > 0f) == (deltaOffset > 0f) && abs(actualDelta) > 1f
                    if (!movedInWantedDirection) posSign = -posSign
                    stuckCount = 0
                } else {
                    if (abs(actualDelta) < 2f) {
                        stuckCount++
                        if (stuckCount >= 2) { searchDir = -searchDir; stuckCount = 0 }
                    } else stuckCount = 0
                }
            } else if (rect != null) {
                val afterTop = controller.registry.rect(tag)?.top
                if (afterTop != null && abs(afterTop - rect.top) > 4f) {
                    val wantUp = deltaOffset > 0f
                    val movedUp = afterTop < rect.top
                    if (wantUp != movedUp) posSign = -posSign
                } else {
                    posSign = -posSign
                }
            }
        }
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
    if (controller.active && step != null) {
        val onStepRoute = currentRoute == visibleRouteFor(step.route)
        val bounds = if (onStepRoute) step.anchor?.let { controller.registry.rect(it) } else null
        TourOverlay(
            frame = TourFrame(
                step = step,
                index = controller.index,
                total = controller.queue.size,
                anchorBounds = bounds,
                actionDone = controller.actionDone,
            ),
            boundsProvider = { controller.registry.rect(it) },
            onNext = { controller.next() },
            onLater = { controller.later() },
            onPrevious = { controller.previous() },
            onGoToStep = { controller.goToCurrentStep() },
            offRoute = !onStepRoute,
            canPrevious = controller.index > 0,
        )
    }
}

private fun findVerticalScrollables(root: SemanticsNode): List<SemanticsNode> {
    val out = ArrayList<SemanticsNode>()
    val stack = ArrayDeque<SemanticsNode>()
    stack.add(root)
    var guard = 0
    while (stack.isNotEmpty() && guard < 4000) {
        guard++
        val node = stack.removeFirst()
        val cfg = runCatching { node.config }.getOrNull() ?: continue
        val b = runCatching { node.boundsInWindow }.getOrNull()
        if (cfg.contains(SemanticsActions.ScrollBy) &&
            cfg.contains(SemanticsProperties.VerticalScrollAxisRange) &&
            b != null && b.height > 160f && b.width > 200f
        ) {
            out.add(node)
        }
        val children = runCatching { node.children }.getOrDefault(emptyList())
        stack.addAll(children)
    }
    return out
}

@Composable
fun rememberTourActionReporter(): (TourAction) -> Unit = { action -> TourBridge.report(action) }

object TourBridge {
    @Volatile
    var controller: TourController? = null

    var welcomeVisible by mutableStateOf(false)

    fun report(action: TourAction) { controller?.report(action) }
}
