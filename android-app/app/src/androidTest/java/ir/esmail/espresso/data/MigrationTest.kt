package ir.esmail.espresso.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Opens a database at an old schema (from the exported JSON in app/schemas), inserts learner rows
 * with raw SQL, runs the real migrations and validates the result against the v3 schema.
 * Runs on a device/emulator — MigrationTestHelper needs instrumentation.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Test
    @Throws(IOException::class)
    fun migrate1To3_keepsLearnerData() {
        helper.createDatabase(TEST_DB, 1).apply {
            execSQL("INSERT INTO progress (episodeId, positionMs, durationMs, completed, updatedAt) VALUES ('good-look', 12000, 26200, 0, 1700000000000)")
            execSQL("INSERT INTO saved_words (term, normalized, meaning, ipa, partOfSpeech, definition, example, createdAt, box, dueAt, reviews, lastReviewAt, mastered) VALUES ('brew', 'brew', 'دم کردن', '', 'verb', '', '', 1700000000000, 2, 1700086400000, 3, 1700000000000, 0)")
            execSQL("INSERT INTO quiz_results (episodeId, episodeTitle, score, total, takenAt) VALUES ('good-look', 'خوب نگاه کن', 6, 8, 1700000000000)")
            execSQL("INSERT INTO daily_listen (day, millis) VALUES ('2026-11-24', 600000)")
            execSQL("INSERT INTO settings (key, value) VALUES ('theme', 'DARK')")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true, Migrations.MIGRATION_1_2, Migrations.MIGRATION_2_3)

        db.query("SELECT positionMs, completed FROM progress WHERE episodeId = 'good-look'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(12000L, c.getLong(0))
            assertEquals(0, c.getInt(1))
        }
        db.query("SELECT box, reviews, meaning FROM saved_words WHERE normalized = 'brew'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(2, c.getInt(0))
            assertEquals(3, c.getInt(1))
            assertEquals("دم کردن", c.getString(2))
        }
        db.query("SELECT COUNT(*) FROM quiz_results").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT millis FROM daily_listen WHERE day = '2026-11-24'").use { c -> c.moveToFirst(); assertEquals(600000L, c.getLong(0)) }
        db.query("SELECT value FROM settings WHERE key = 'theme'").use { c -> c.moveToFirst(); assertEquals("DARK", c.getString(0)) }
        // new tables exist and are empty
        for (t in listOf("quiz_answers", "review_logs", "listen_sessions", "saved_phrases", "favorites", "pronunciation_attempts")) {
            db.query("SELECT COUNT(*) FROM $t").use { c -> c.moveToFirst(); assertEquals("table $t should start empty", 0, c.getInt(0)) }
        }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate2To3_keepsPhrasesAndFavourites() {
        helper.createDatabase(TEST_DB, 2).apply {
            execSQL("INSERT INTO saved_phrases (en, normalized, fa, note, createdAt, box, dueAt, reviews, lastReviewAt, mastered) VALUES ('take off', 'take off', 'بلند شدن', '', 1700000000000, 3, 1700086400000, 2, 1700000000000, 0)")
            execSQL("INSERT INTO favorites (episodeId, createdAt) VALUES ('good-look', 1700000000000)")
            execSQL("INSERT INTO pronunciation_attempts (target, recognized, score, createdAt) VALUES ('brew', 'broo', 80, 1700000000000)")
            close()
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true, Migrations.MIGRATION_2_3)
        db.query("SELECT box FROM saved_phrases WHERE normalized = 'take off'").use { c -> c.moveToFirst(); assertEquals(3, c.getInt(0)) }
        db.query("SELECT COUNT(*) FROM favorites").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.query("SELECT score FROM pronunciation_attempts").use { c -> c.moveToFirst(); assertEquals(80, c.getInt(0)) }
        db.close()
    }

    @Test
    @Throws(IOException::class)
    fun migrate2To3_newTablesAreWritable() {
        helper.createDatabase(TEST_DB, 2).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 3, true, Migrations.MIGRATION_2_3)
        db.execSQL("INSERT INTO review_logs (kind, term, termNormalized, rating, boxBefore, boxAfter, reviewedAt) VALUES ('word', 'brew', 'brew', 'GOOD', 0, 1, 1)")
        db.execSQL("INSERT INTO quiz_answers (quizResultId, episodeId, kind, prompt, correctAnswer, pickedAnswer, correct, answeredAt) VALUES (1, 'e', 'MEANING', 'p', 'a', 'a', 1, 1)")
        db.execSQL("INSERT INTO listen_sessions (episodeId, startedAt, endedAt, fromMs, toMs, listenedMs) VALUES ('e', 1, 2, 0, 9, 9)")
        db.query("SELECT COUNT(*) FROM review_logs").use { c -> c.moveToFirst(); assertEquals(1, c.getInt(0)) }
        db.close()
    }

    companion object {
        private const val TEST_DB = "migration-test.db"
    }
}
