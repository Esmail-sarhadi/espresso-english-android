package ir.esmail.espresso.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Every schema change ships with an explicit Migration. `fallbackToDestructiveMigration` was
 * removed in 5.5.0: a learner who updates must never lose words, progress or streaks.
 *
 * The SQL must match the exported schema JSON byte-for-byte in column order, types, NOT NULL and
 * DEFAULT — `MigrationTestHelper` validates against `app/schemas/.../<version>.json`.
 */
object Migrations {

    /** 5.0.0 (v1) -> 5.1.0 (v2): phrases, favourites and pronunciation attempts were added. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `saved_phrases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`en` TEXT NOT NULL, `normalized` TEXT NOT NULL, `fa` TEXT NOT NULL, `note` TEXT NOT NULL, " +
                    "`episodeId` TEXT, `episodeTitle` TEXT, `createdAt` INTEGER NOT NULL, `box` INTEGER NOT NULL, " +
                    "`dueAt` INTEGER NOT NULL, `reviews` INTEGER NOT NULL, `lastReviewAt` INTEGER NOT NULL, " +
                    "`mastered` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_phrases_normalized` ON `saved_phrases` (`normalized`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `favorites` (`episodeId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`episodeId`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `pronunciation_attempts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`target` TEXT NOT NULL, `recognized` TEXT NOT NULL, `score` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
            )
        }
    }

    /** 5.4.x (v2) -> 5.5.0 (v3): per-question quiz answers, Leitner review logs, listen sessions. */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `quiz_answers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`quizResultId` INTEGER NOT NULL, `episodeId` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                    "`prompt` TEXT NOT NULL, `correctAnswer` TEXT NOT NULL, `pickedAnswer` TEXT NOT NULL, " +
                    "`correct` INTEGER NOT NULL, `answeredAt` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_quiz_answers_quizResultId` ON `quiz_answers` (`quizResultId`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `review_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`kind` TEXT NOT NULL, `term` TEXT NOT NULL, `termNormalized` TEXT NOT NULL, `rating` TEXT NOT NULL, " +
                    "`boxBefore` INTEGER NOT NULL, `boxAfter` INTEGER NOT NULL, `reviewedAt` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_kind_termNormalized` ON `review_logs` (`kind`, `termNormalized`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_review_logs_reviewedAt` ON `review_logs` (`reviewedAt`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `listen_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "`episodeId` TEXT NOT NULL, `startedAt` INTEGER NOT NULL, `endedAt` INTEGER NOT NULL, " +
                    "`fromMs` INTEGER NOT NULL, `toMs` INTEGER NOT NULL, `listenedMs` INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_listen_sessions_episodeId_startedAt` ON `listen_sessions` (`episodeId`, `startedAt`)")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
}
