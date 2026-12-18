package com.ultimalarm.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AlarmEntity::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "ultimalarm.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}

/**
 * Versión 2: la marca "cada año" pasa de la alarma a cada fecha. Las alarmas
 * anuales guardan sus fechas como --MM-DD y desaparece la columna `yearly`.
 */
internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.query("SELECT id, specificDates FROM alarms WHERE yearly = 1 AND specificDates IS NOT NULL").use { rows ->
            while (rows.moveToNext()) {
                db.execSQL(
                    "UPDATE alarms SET specificDates = ? WHERE id = ?",
                    arrayOf<Any>(yearlyDatesFromVersion1(rows.getString(1)), rows.getLong(0)),
                )
            }
        }
        // Android 14 trae SQLite 3.39, que ya admite DROP COLUMN.
        db.execSQL("ALTER TABLE alarms DROP COLUMN yearly")
    }
}
