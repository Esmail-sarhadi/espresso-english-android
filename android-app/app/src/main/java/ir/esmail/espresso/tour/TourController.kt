package ir.esmail.espresso.tour

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Holds the window-space bounds of every element tagged with [tourAnchor].
 * Keyed by string so steps can refer to targets that are not composed yet.
 */
open class TourAnchorRegistry {
    val bounds = mutableStateMapOf<String, Rect>()

    fun rect(tag: String): Rect? = bounds[tag]?.takeIf { r -> !r.isEmpty }
}

/** The one registry every screen tags into; the controller reads from it. */
object TourAnchors : TourAnchorRegistry()

/** Registers this element as a tour target. Safe to leave in production code. */
/** Tag an element as a tour target using the shared registry. */
fun Modifier.tourAnchor(tag: String): Modifier = tourAnchor(tag, TourAnchors)

fun Modifier.tourAnchor(tag: String, registry: TourAnchorRegistry): Modifier = composed {
    onGloballyPositioned { coords ->
        // position-based measurement keeps a real rect for partially visible rows (boundsInWindow
        // clips and returns Rect.Zero for anything off-screen).
        val pos = coords.positionInWindow()
        val size = coords.size
        val r = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
        if (registry.bounds[tag] != r) registry.bounds[tag] = r
    }
}

/**
 * Drives the tour: current step, action completion, persistence through [TourStore], and a request
 * for the host to navigate to the step's route. Lives above the NavHost for the whole session.
 */
class TourController(
    val store: TourStore,
    val steps: List<TourStep>,
    val registry: TourAnchorRegistry = TourAnchors,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var queue by mutableStateOf<List<TourStep>>(emptyList())
        private set
    var index by mutableStateOf(0)
        private set
    var actionDone by mutableStateOf(false)
        private set
    var active by mutableStateOf(false)
        private set
    /** Route the host should navigate to for the current step (null = stay). */
    var requestedRoute by mutableStateOf<String?>(null)
        private set

    val current: TourStep? get() = queue.getOrNull(index)

    /** Absolute position of the first queued step, so a resumed tour says "گام ۵ از ۱۲". */
    var numberingOffset by mutableStateOf(0)
        private set

    fun start() = scope.launch {
        val pending = store.pending(steps)
        if (pending.isEmpty()) return@launch
        queue = pending
        index = 0
        numberingOffset = store.resumeOffset
        actionDone = false
        active = true
        requestedRoute = pending[0].route
    }

    fun replay() = scope.launch {
        store.reset()
        start()
    }

    /** «بعداً ادامه می‌دهم» on the welcome screen: don't ask again; replay lives in Settings. */
    fun skipWelcome() = scope.launch {
        store.markCompleted()
    }

    /** Called by hosts when the learner performed the action the current step asks for. */
    fun report(action: TourAction) {
        val step = current ?: return
        if (step.expects == action && !actionDone) actionDone = true
    }

    fun next() {
        val step = current ?: return
        if (index >= queue.lastIndex) {
            active = false
            queue = emptyList()
            requestedRoute = null
            scope.launch { store.markCompleted() }
        } else {
            index += 1
            actionDone = false
            requestedRoute = queue[index].route
            scope.launch { store.saveStep(step, numberingOffset + index) }
        }
    }

    fun later() {
        val cur = current
        active = false
        requestedRoute = null
        if (cur != null) scope.launch { store.saveStep(cur, numberingOffset + index) }
    }


    fun dispose() = scope.cancel()
}
