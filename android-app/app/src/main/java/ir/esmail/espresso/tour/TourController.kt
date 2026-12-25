package ir.esmail.espresso.tour

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

open class TourAnchorRegistry {
    val bounds = mutableStateMapOf<String, Rect>()
    internal val owners = HashMap<String, Any>()

    fun rect(tag: String): Rect? = bounds[tag]?.takeIf { r -> !r.isEmpty && r.width > 0f && r.height > 0f }
}

object TourAnchors : TourAnchorRegistry()

fun Modifier.tourAnchor(tag: String): Modifier = tourAnchor(tag, TourAnchors)

fun Modifier.tourAnchor(tag: String, registry: TourAnchorRegistry): Modifier = composed {
    val owner = remember { Any() }
    DisposableEffect(tag, owner) {
        onDispose {
            if (registry.owners[tag] === owner) {
                registry.bounds.remove(tag)
                registry.owners.remove(tag)
            }
        }
    }
    onGloballyPositioned { coords ->
        if (!coords.isAttached) {
            if (registry.owners[tag] === owner) {
                registry.bounds.remove(tag)
                registry.owners.remove(tag)
            }
            return@onGloballyPositioned
        }
        val pos = coords.positionInWindow()
        val size = coords.size
        val r = Rect(pos.x, pos.y, pos.x + size.width, pos.y + size.height)
        registry.owners[tag] = owner
        if (registry.bounds[tag] != r) registry.bounds[tag] = r
    }
}

/**
 * Drives the tour. Non-blocking by design: «بعدی» is always available, Back pauses the tour
 * and hands control back to Android navigation, and screens stay interactive underneath.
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
    var requestedRoute by mutableStateOf<String?>(null)
        private set

    /** Increments on every explicit navigation request, even when repeating the same route. */
    var navRequestTick by mutableIntStateOf(0)
        private set

    val current: TourStep? get() = queue.getOrNull(index)

    val numberingOffset: Int get() = 0

    fun start() = scope.launch {
        val full = store.pending(steps)
        if (full.isEmpty()) return@launch
        val startIndex = store.resumeOffset.coerceIn(0, full.lastIndex)
        queue = full
        index = startIndex
        actionDone = false
        active = true
        requestedRoute = full[startIndex].route
        navRequestTick++
        store.saveStep(full[startIndex], startIndex)
    }

    fun replay() = scope.launch {
        store.prepareReplay()
        val full = steps.filter { it.id != PERSONALISATION_STEP }
        if (full.isEmpty()) return@launch
        queue = full
        index = 0
        actionDone = false
        active = true
        requestedRoute = full[0].route
        navRequestTick++
    }

    /** «فعلاً نه» on the welcome screen: never auto-open the tour again on this install. */
    fun skipWelcome() = scope.launch {
        active = false
        requestedRoute = null
        store.markWelcomeSeen()
    }

    fun report(action: TourAction) {
        val step = current ?: return
        if (step.expects == action && !actionDone) actionDone = true
    }

    fun goToCurrentStep() {
        val route = current?.route ?: return
        requestedRoute = route
        navRequestTick++
    }

    fun next() {
        val step = current ?: return
        if (index >= queue.lastIndex) {
            active = false
            requestedRoute = null
            scope.launch { store.markCompleted() }
        } else {
            index += 1
            actionDone = false
            val nextStep = queue[index]
            requestedRoute = nextStep.route
            navRequestTick++
            scope.launch { store.saveStep(nextStep, index) }
        }
    }

    fun previous() {
        if (index <= 0) return
        index -= 1
        actionDone = false
        val prevStep = queue[index]
        requestedRoute = prevStep.route
        navRequestTick++
        scope.launch { store.saveStep(prevStep, index) }
    }

    /** Pauses the overlay immediately and leaves the user on the screen they are on. */
    fun later() {
        val cur = current
        active = false
        requestedRoute = null
        if (cur != null) scope.launch { store.saveStep(cur, index) }
    }

    fun dispose() = scope.cancel()
}
