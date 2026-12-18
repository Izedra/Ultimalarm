package com.ultimalarm.data

import com.ultimalarm.core.Alarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** Punto de acceso a las alarmas guardadas para el resto de la app. */
class AlarmRepository(private val dao: AlarmDao) {

    /**
     * Las alarmas, ordenadas por hora. La conversión se hace fuera del hilo
     * principal, y no se emite nada si una escritura deja la lista igual.
     */
    val alarms: Flow<List<Alarm>> = dao.observeAll()
        .distinctUntilChanged()
        .map { rows -> rows.map { it.toAlarm() } }
        .flowOn(Dispatchers.Default)

    suspend fun getAll(): List<Alarm> = dao.getAll().map { it.toAlarm() }

    suspend fun get(id: Long): Alarm? = dao.getById(id)?.toAlarm()

    /** Guarda la alarma y devuelve su id. */
    suspend fun save(alarm: Alarm): Long {
        val result = dao.upsert(alarm.toEntity())
        return if (alarm.id == 0L) result else alarm.id
    }

    suspend fun delete(alarm: Alarm) = dao.delete(alarm.toEntity())
}
