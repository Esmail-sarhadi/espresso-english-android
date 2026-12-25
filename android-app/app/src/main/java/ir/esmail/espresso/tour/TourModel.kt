package ir.esmail.espresso.tour

import androidx.compose.ui.geometry.Rect

/**
 * One step of the interactive first-run tour.
 *
 * Steps never lock navigation and never play audio on their own: [expects] is an optional
 * hands-on action that advances the tour early when performed, while «بعدی» always works.
 */
data class TourStep(
    val id: String,
    val route: String,
    val title: String,
    val body: String,
    val anchor: String? = null,
    val expects: TourAction = TourAction.NONE,
    val cta: String = "بعدی",
    val version: Int = TOUR_VERSION,
)

enum class TourAction { NONE, TAP_ANCHOR, TAP_ANY_WORD, OPEN_LESSON, REVEAL_MEANING }

const val TOUR_VERSION = 6

data class TourProgress(
    val version: Int = 0,
    val stepIndex: Int = 0,
    val completed: Boolean = false,
    val started: Boolean = false,
    val welcomeSeen: Boolean = false,
)

data class TourFrame(
    val step: TourStep,
    val index: Int,
    val total: Int,
    val anchorBounds: Rect?,
    val actionDone: Boolean,
)
