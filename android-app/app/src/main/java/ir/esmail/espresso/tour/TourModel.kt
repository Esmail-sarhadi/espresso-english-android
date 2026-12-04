package ir.esmail.espresso.tour

import androidx.compose.ui.geometry.Rect

/**
 * One step of the interactive first-run tour.
 *
 * [anchor] is a tag registered with `Modifier.tourAnchor(tag)`. Steps with `anchor = null` are
 * full-screen explainers (welcome, personalisation, permission-only features).
 *
 * [expects] is the small action the learner must perform on the real UI before "بعدی" unlocks.
 * The overlay passes taps inside the hole through to the app, and the host reports the action via
 * [TourController.report].
 */
data class TourStep(
    val id: String,
    val route: String,
    val title: String,
    val body: String,
    val anchor: String? = null,
    val expects: TourAction = TourAction.NONE,
    val cta: String = "بعدی",
    /** Steps added after the first release; `version` is compared with the stored tour version. */
    val version: Int = 1,
)

enum class TourAction { NONE, TAP_ANCHOR, TAP_ANY_WORD, OPEN_LESSON, REVEAL_MEANING }

/**
 * Bumped when a step is added or its meaning changes. Old users see only the steps whose
 * `version` is greater than the version they have completed.
 */
const val TOUR_VERSION = 1

/** Where the tour stands for this install. */
data class TourProgress(
    val version: Int = 0,
    val stepIndex: Int = 0,
    val completed: Boolean = false,
)

/** Everything the overlay needs to draw one step. */
data class TourFrame(
    val step: TourStep,
    val index: Int,
    val total: Int,
    /** Window-space bounds of the anchor, or null for a centred explainer. */
    val anchorBounds: Rect?,
    val actionDone: Boolean,
)
