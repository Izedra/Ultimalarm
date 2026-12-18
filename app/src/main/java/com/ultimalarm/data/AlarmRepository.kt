package com.ultimalarm.data

import com.ultimalarm.core.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Punto de acceso a las alarmas guardadas para el resto de la app. */
class AlarmRepository(private val dao: AlarmDao) {

    val alarms: Flow<List<Alarm>> = dao.observeAll().map { rows -> rows.map { it.toAlarm() } }

    suspend fun getAll(): List<Alarm> = dao.getAll().map { it.toAlarm() }

    suspend fun get(id: Long): Alarm? = dao.getById(id)?.toAlarm()

    /** Guarda la alarma y devuelve su id. */
    suspend fun save(alarm: Alarm): Long {
        val result = dao.upsert(alarm.toEntity())
        return if (alarm.id == 0L) result else alarm.id
    }

    suspend fun delete(alarm: Alarm) = dao.delete(alarm.toEntity())
}
