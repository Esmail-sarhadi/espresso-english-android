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
 * Versioned tour progress in Preferences DataStore.
 *
 * `welcomeSeen` gates the first-launch personalisation screen; once true (or once the user has
 * completed any earlier tour version), opening the app never hijacks the screen with the tour.
 */
class TourStore(private val context: Context) {

    private object Keys {
        val VERSION = intPreferencesKey("version")
        val STEP = intPreferencesKey("step")
        val COMPLETED = booleanPreferencesKey("completed")
        val STARTED = booleanPreferencesKey("started")
        val WELCOME_SEEN = booleanPreferencesKey("welcome_seen")
    }

    @Volatile
    var resumeOffset: Int = 0
        private set

    val progress: Flow<TourProgress> = context.tourDataStore.data.map { p ->
        TourProgress(
            version = p[Keys.VERSION] ?: 0,
            stepIndex = p[Keys.STEP] ?: 0,
            completed = p[Keys.COMPLETED] ?: false,
            started = p[Keys.STARTED] ?: false,
            welcomeSeen = p[Keys.WELCOME_SEEN] ?: false,
        )
    }

    suspend fun current(): TourProgress = progress.first()

    suspend fun shouldShow(steps: List<TourStep>): Boolean {
        val p = current()
        if (p.completed && p.version >= TOUR_VERSION) return false
        return !p.welcomeSeen
    }

    /** Full tooltip queue (welcome marker excluded), plus where an unfinished run should resume. */
    suspend fun pending(steps: List<TourStep>): List<TourStep> {
        val p = current()
        val full = steps.filter { it.id != PERSONALISATION_STEP }
        resumeOffset = if (!p.completed && p.stepIndex in 1 until full.size) p.stepIndex else 0
        return full
    }

    suspend fun saveStep(step: TourStep, indexInQueue: Int) {
        context.tourDataStore.edit { p ->
            p[Keys.STEP] = indexInQueue
            p[Keys.STARTED] = true
            p[Keys.WELCOME_SEEN] = true
        }
    }

    suspend fun markWelcomeSeen() {
        context.tourDataStore.edit { p ->
            p[Keys.WELCOME_SEEN] = true
            p[Keys.STARTED] = false
            p[Keys.COMPLETED] = false
            p[Keys.STEP] = 0
        }
    }

    suspend fun markCompleted() {
        context.tourDataStore.edit { p ->
            p[Keys.VERSION] = TOUR_VERSION
            p[Keys.COMPLETED] = true
            p[Keys.WELCOME_SEEN] = true
            p[Keys.STEP] = 0
        }
    }

    /** Single atomic edit used by Settings "اجرای دوباره تور". */
    suspend fun prepareReplay() {
        context.tourDataStore.edit { p ->
            p[Keys.VERSION] = 0
            p[Keys.COMPLETED] = false
            p[Keys.WELCOME_SEEN] = true
            p[Keys.STARTED] = true
            p[Keys.STEP] = 0
        }
    }

    suspend fun reset() {
        context.tourDataStore.edit { p ->
            p[Keys.VERSION] = 0
            p[Keys.COMPLETED] = false
            p[Keys.STARTED] = false
            p[Keys.STEP] = 0
        }
    }
}
