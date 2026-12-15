package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        OpponentEntity::class,
        MatchEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
@TypeConverters(MatchSetTypeConverter::class)
abstract class TennisDatabase : RoomDatabase() {
    abstract fun tennisDao(): TennisDao

    companion object {
        @Volatile
        private var INSTANCE: TennisDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE opponents ADD COLUMN deletedAtMillis INTEGER")
                db.execSQL("ALTER TABLE matches ADD COLUMN deletedAtMillis INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS opponents_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        firstName TEXT NOT NULL,
                        lastName TEXT NOT NULL,
                        club TEXT,
                        phone TEXT,
                        notes TEXT,
                        deletedAtMillis INTEGER,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO opponents_new (
                        id, userId, firstName, lastName, club, phone, notes, deletedAtMillis, createdAtMillis, updatedAtMillis
                    )
                    SELECT id, userId, firstName, lastName, club, phone, notes, deletedAtMillis, createdAtMillis, updatedAtMillis
                    FROM opponents
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE opponents")
                db.execSQL("ALTER TABLE opponents_new RENAME TO opponents")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_opponents_userId ON opponents (userId)")
                db.execSQL("ALTER TABLE matches ADD COLUMN decidedByTieBreak INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS opponents_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        userId TEXT NOT NULL,
                        firstName TEXT NOT NULL,
                        lastName TEXT NOT NULL,
                        club TEXT,
                        notes TEXT,
                        deletedAtMillis INTEGER,
                        createdAtMillis INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO opponents_new (
                        id, userId, firstName, lastName, club, notes, deletedAtMillis, createdAtMillis, updatedAtMillis
                    )
                    SELECT id, userId, firstName, lastName, club, notes, deletedAtMillis, createdAtMillis, updatedAtMillis
                    FROM opponents
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE opponents")
                db.execSQL("ALTER TABLE opponents_new RENAME TO opponents")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_opponents_userId ON opponents (userId)")
            }
        }

        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_matches_opponentId ON matches (opponentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_matches_teammateId ON matches (teammateId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_matches_opponent2Id ON matches (opponent2Id)")
            }
        }

        internal val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE opponents ADD COLUMN nationality TEXT")
                db.execSQL("ALTER TABLE user_profiles ADD COLUMN nationality TEXT")
            }
        }

        fun getInstance(context: Context): TennisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TennisDatabase::class.java,
                    "tennis_score_sp.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
