package ir.esmail.espresso.tour

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/**
 * Holds the window-space bounds of every element tagged with [tourAnchor].
 * Keyed by string so steps can refer to targets that are not composed yet.
 */
class TourAnchorRegistry {
    val bounds = mutableStateMapOf<String, Rect>()

    fun rect(tag: String): Rect? = bounds[tag]?.takeIf { !it.isEmpty }
}

/** Registers this element as a tour target. Safe to leave in production code. */
fun Modifier.tourAnchor(tag: String, registry: TourAnchorRegistry): Modifier = composed {
    onGloballyPositioned { coords ->
        // boundsInWindow clips by default and returns Rect.Zero for off-screen items; position-based
        // measurement keeps a real rect for partially visible rows.
        val pos = coords.positionInWindow()
        val size = coords.size
        val r = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
        val previous = registry.bounds[tag]
        if (previous != r) registry.bounds[tag] = r
    }
}

/**
 * Drives the tour: current step, action completion, navigation to the step's route, and
 * persistence through [TourStore]. Lives for the whole app session above the NavHost.
 */
class TourController(
    val store: TourStore,
    val steps: List<TourStep>,
    val registry: TourAnchorRegistry = TourAnchorRegistry(),
) {
    var queue by mutableStateOf<List<TourStep>>(emptyList())
        private set
    var index by mutableStateOf(0)
        private set
    var actionDone by mutableStateOf(false)
        private set
    var active by mutableStateOf(false)
        private set

    val current: TourStep? get() = queue.getOrNull(index)

    suspend fun start() {
        val pending = store.pending(steps)
        if (pending.isEmpty()) return
        queue = pending
        index = 0
        actionDone = false
        active = true
    }

    fun stop() {
        active = false
    }

    /** Called by hosts when the learner performed the action the current step asks for. */
    fun report(action: TourAction) {
        val step = current ?: return
        if (step.expects == action && !actionDone) actionDone = true
    }

    fun next() {
        val step = current ?: return
        val atEnd = index >= queue.lastIndex
        if (atEnd) {
            active = false
            queue = emptyList()
            kotlinx.coroutines.runBlocking { store.markCompleted() }
        } else {
            index += 1
            actionDone = false
            kotlinx.coroutines.runBlocking { store.saveStep(step, index) }
        }
    }

    fun later() {
        active = false
        kotlinx.coroutines.runBlocking {
            // Remember where we paused so the next launch resumes at this step.
            val cur = current
            if (cur != null) store.saveStep(cur, index)
        }
    }
}
