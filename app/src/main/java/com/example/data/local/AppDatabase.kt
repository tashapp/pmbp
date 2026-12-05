package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BeverageEntity::class, ProductionLogEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun palmMetricDao(): PalmMetricDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS production_logs_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date TEXT NOT NULL,
                        staffName TEXT NOT NULL,
                        shift TEXT NOT NULL,
                        totalLiters REAL NOT NULL,
                        notes TEXT NOT NULL,
                        itemsJson TEXT NOT NULL,
                        savedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO production_logs_new (id, date, staffName, shift, totalLiters, notes, itemsJson, savedAtMillis)
                    SELECT id, date, staffName, shift, totalLiters, notes, itemsJson, savedAtMillis FROM production_logs
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE production_logs")
                db.execSQL("ALTER TABLE production_logs_new RENAME TO production_logs")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "palm_metric_db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
