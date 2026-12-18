package com.ultimalarm.data

import android.content.Context
import android.os.UserManager
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [AlarmEntity::class], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao

    companion object {
        private const val NAME = "ultimalarm.db"

        /**
         * La base de datos vive en el almacenamiento protegido por dispositivo,
         * que se puede leer antes de desbloquear el móvil tras un reinicio. Así
         * las alarmas se vuelven a programar y suenan aunque nadie haya
         * desbloqueado todavía.
         */
        fun create(context: Context): AppDatabase {
            val deviceContext = context.createDeviceProtectedStorageContext()
            moveFromCredentialStorage(context, deviceContext)
            return Room.databaseBuilder(deviceContext, AppDatabase::class.java, NAME)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }

        /** Las versiones anteriores guardaban la base de datos en el almacenamiento normal. */
        private fun moveFromCredentialStorage(context: Context, deviceContext: Context) {
            val userManager = context.getSystemService(UserManager::class.java)
            if (!userManager.isUserUnlocked) return
            if (deviceContext.getDatabasePath(NAME).exists()) return
            if (!context.getDatabasePath(NAME).exists()) return
            deviceContext.moveDatabaseFrom(context, NAME)
        }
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

/** Versión 3: cada alarma puede tener su propio sonido. */
internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE alarms ADD COLUMN ringtone TEXT")
    }
}
