package ir.esmail.espresso.tour

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tourDataStore: DataStore<Preferences> by preferencesDataStore(name = "espresso_tour")

/**
 * Versioned, resumable tour progress in Preferences DataStore.
 *
 * - `version`      : highest TOUR_VERSION the learner has completed; steps with a higher version
 *                    are shown to them as "new" next time.
 * - `stepIndex`    : where "بعداً ادامه می‌دهم" paused; the tour resumes from here.
 * - `completed`    : the whole tour was finished for [version].
 */
class TourStore(private val context: Context) {

    private object Keys {
        val VERSION = intPreferencesKey("version")
        val STEP = intPreferencesKey("step")
        val COMPLETED = booleanPreferencesKey("completed")
    }

    /** Index (in the full unseen list) at which the last `pending()` resumed; for absolute numbering. */
    @Volatile
    var resumeOffset: Int = 0
        private set

    val progress: Flow<TourProgress> = context.tourDataStore.data.map { p ->
        TourProgress(
            version = p[Keys.VERSION] ?: 0,
            stepIndex = p[Keys.STEP] ?: 0,
            completed = p[Keys.COMPLETED] ?: false,
        )
    }

    suspend fun current(): TourProgress = progress.first()

    /** True when there is at least one step the learner has not completed yet. */
    suspend fun shouldShow(steps: List<TourStep>): Boolean {
        val p = current()
        if (p.version >= TOUR_VERSION && p.completed) return false
        return steps.any { it.version > p.version }
    }

    /** Steps still to show, in order, starting at the saved index when the version is unchanged. */
    suspend fun pending(steps: List<TourStep>): List<TourStep> {
        val p = current()
        // The welcome/personalisation is a full screen (TourWelcomeScreen); the matching step is a
        // marker for versioning only and is never shown as a tooltip.
        val unseen = steps.filter { it.version > p.version && it.id != PERSONALISATION_STEP }
        // Resume only when the saved index points inside the unseen list of the same version.
        resumeOffset = if (!p.completed && p.stepIndex in 1..unseen.size) p.stepIndex.coerceAtMost(unseen.size - 1) else 0
        return unseen.drop(resumeOffset)
    }

    /** Stores the absolute queue index to resume at (0-based), matching [pending]'s drop offset. */
    suspend fun saveStep(step: TourStep, indexInPending: Int) {
        context.tourDataStore.edit { p ->
            p[Keys.STEP] = indexInPending
        }
    }

    suspend fun markCompleted() {
        context.tourDataStore.edit { p ->
            p[Keys.VERSION] = TOUR_VERSION
            p[Keys.COMPLETED] = true
            p[Keys.STEP] = 0
        }
    }

    suspend fun reset() {
        context.tourDataStore.edit { p ->
            p[Keys.VERSION] = 0
            p[Keys.COMPLETED] = false
            p[Keys.STEP] = 0
        }
    }
}
