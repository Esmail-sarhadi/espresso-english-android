package ir.esmail.espresso.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.serialization.Serializable

/* ------------------------------------------------------------------------------------------
 * v3 (5.5.0): the full activity memory. Everything the learner does is written row by row so the
 * Stats screen, Import/Export and future features never have to infer history from aggregates.
 * ------------------------------------------------------------------------------------------ */

/** One answered quiz question. `quizResultId` ties it to the aggregate row in quiz_results. */
@Serializable
@Entity(
    tableName = "quiz_answers",
    indices = [Index(value = ["quizResultId"])],
)
data class QuizAnswerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val quizResultId: Long,
    val episodeId: String,
    val kind: String,
    val prompt: String,
    val correctAnswer: String,
    val pickedAnswer: String,
    val correct: Boolean,
    val answeredAt: Long = 0L,
)

/**
 * One flash-card rating. `boxBefore`/`boxAfter` make the Leitner movement auditable and let a
 * future Import merge pick the more recent of two ratings.
 */
@Serializable
@Entity(
    tableName = "review_logs",
    indices = [Index(value = ["kind", "termNormalized"]), Index(value = ["reviewedAt"])],
)
data class ReviewLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** "word" or "phrase" — mirrors the two notebook tabs. */
    val kind: String,
    val term: String,
    val termNormalized: String,
    val rating: String,
    val boxBefore: Int,
    val boxAfter: Int,
    val reviewedAt: Long = 0L,
)

/** A completed listening session on one lesson (for "resume from the exact second" + analytics). */
@Serializable
@Entity(
    tableName = "listen_sessions",
    indices = [Index(value = ["episodeId", "startedAt"])],
)
data class ListenSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val episodeId: String,
    val startedAt: Long,
    val endedAt: Long,
    val fromMs: Long,
    val toMs: Long,
    val listenedMs: Long,
)

@Dao
interface ActivityDao {
    @Insert
    suspend fun insertQuizAnswer(answer: QuizAnswerEntity): Long

    @Query("SELECT * FROM quiz_answers WHERE quizResultId = :quizResultId ORDER BY id")
    suspend fun answersOf(quizResultId: Long): List<QuizAnswerEntity>

    @Query("SELECT * FROM quiz_answers ORDER BY answeredAt DESC LIMIT :limit")
    fun recentAnswersFlow(limit: Int): kotlinx.coroutines.flow.Flow<List<QuizAnswerEntity>>

    @Query("SELECT * FROM quiz_answers")
    suspend fun allAnswers(): List<QuizAnswerEntity>

    @Query("DELETE FROM quiz_answers")
    suspend fun clearAnswers()

    @Insert
    suspend fun insertReviewLog(log: ReviewLogEntity): Long

    @Query("SELECT * FROM review_logs ORDER BY reviewedAt DESC LIMIT :limit")
    fun recentReviewLogsFlow(limit: Int): kotlinx.coroutines.flow.Flow<List<ReviewLogEntity>>

    @Query("SELECT * FROM review_logs WHERE kind = :kind AND termNormalized = :term ORDER BY reviewedAt DESC LIMIT 1")
    suspend fun lastReviewOf(kind: String, term: String): ReviewLogEntity?

    @Query("SELECT COUNT(*) FROM review_logs WHERE reviewedAt >= :since")
    suspend fun reviewsSince(since: Long): Int

    @Query("SELECT * FROM review_logs")
    suspend fun allReviewLogs(): List<ReviewLogEntity>

    @Query("DELETE FROM review_logs")
    suspend fun clearReviewLogs()

    @Insert
    suspend fun insertListenSession(session: ListenSessionEntity): Long

    @Query("SELECT * FROM listen_sessions")
    suspend fun allListenSessions(): List<ListenSessionEntity>

    @Query("DELETE FROM listen_sessions")
    suspend fun clearListenSessions()
}
