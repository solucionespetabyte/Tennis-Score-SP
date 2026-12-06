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
    version = 2,
    exportSchema = false,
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

        fun getInstance(context: Context): TennisDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TennisDatabase::class.java,
                    "tennis_score_sp.db",
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
