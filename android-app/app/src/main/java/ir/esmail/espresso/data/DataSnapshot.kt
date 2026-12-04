package ir.esmail.espresso.data

import kotlinx.serialization.Serializable

/** Portable backup of everything the learner created. Shares cleanly as a JSON file. */
@Serializable
data class DataSnapshot(
    /** Bump whenever the shape changes; import refuses snapshots from a newer schema. */
    val schemaVersion: Int = LEGACY_SCHEMA_VERSION,
    val exportedAt: Long,
    val appVersion: String,
    val progress: List<ProgressEntity> = emptyList(),
    val words: List<SavedWordEntity> = emptyList(),
    val phrases: List<SavedPhraseEntity> = emptyList(),
    val quizzes: List<QuizResultEntity> = emptyList(),
    val days: List<DailyListenEntity> = emptyList(),
    val favorites: List<FavoriteEntity> = emptyList(),
    val attempts: List<PronunciationAttemptEntity> = emptyList(),
    val settings: List<SettingEntity> = emptyList(),
    // v2 (5.5.0)
    val quizAnswers: List<QuizAnswerEntity> = emptyList(),
    val reviewLogs: List<ReviewLogEntity> = emptyList(),
    val listenSessions: List<ListenSessionEntity> = emptyList(),
) {
    companion object {
        const val SCHEMA_VERSION = 2

        /** Backups written by 5.4.x have no schemaVersion field; treat a missing value as 1. */
        const val LEGACY_SCHEMA_VERSION = 1
    }
}
