package hu.kadam.boomerang.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Thought::class], version = 4, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun thoughtDao(): ThoughtDao

    companion object {
        /** v2 adds the time code column; existing thoughts simply have none. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE thoughts ADD COLUMN timeCodeMinutes INTEGER")
            }
        }

        /** v3 adds a per-thought repeat interval; existing thoughts follow the default. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE thoughts ADD COLUMN repeatMinutes INTEGER")
            }
        }

        /**
         * v4 turns the per-thought interval of v3 into recurrence ("-1d"), which means something
         * different, so old values are cleared; it also adds the occurrence time.
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE thoughts SET repeatMinutes = NULL")
                db.execSQL("ALTER TABLE thoughts ADD COLUMN occurrenceAt INTEGER")
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "boomerang.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
