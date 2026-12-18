package com.ultimalarm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Cómo se guarda el modo de una alarma en la base de datos. */
enum class AlarmMode { ONCE, WEEKLY, SPECIFIC_DATES }

/**
 * Fila de la tabla de alarmas. Se convierte a [com.ultimalarm.core.Alarm] con
 * [toAlarm] y desde ella con [toEntity].
 *
 * Solo se usan las columnas del modo de la alarma:
 * - ONCE: [onceDate], en formato ISO (2027-03-10).
 * - WEEKLY: [weekDays], una máscara de bits con lunes = 1, martes = 2, … domingo = 64.
 * - SPECIFIC_DATES: [specificDates], fechas separadas por comas: las de año fijo en
 *   ISO (2027-03-10) y las anuales sin año (--03-10).
 */
@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val enabled: Boolean = true,
    val mode: AlarmMode,
    val onceDate: String? = null,
    val weekDays: Int = 0,
    val specificDates: String? = null,
    /** URI del sonido elegido; null para el tono de alarma del sistema. */
    val ringtone: String? = null,
)
