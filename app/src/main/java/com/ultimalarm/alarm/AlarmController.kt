package com.ultimalarm.alarm

import com.ultimalarm.core.Alarm
import com.ultimalarm.core.afterRinging
import com.ultimalarm.data.AlarmRepository
import kotlinx.coroutines.flow.Flow
import java.time.ZonedDateTime

/**
 * Único sitio que cambia alarmas: guarda en la base de datos y mantiene el
 * sistema al día, para que lo guardado y lo programado no se separen.
 */
class AlarmController(
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler,
) {
    val alarms: Flow<List<Alarm>> = repository.alarms

    suspend fun get(id: Long): Alarm? = repository.get(id)

    /** Guarda la alarma y la programa (o la anula si está desactivada). Devuelve su id. */
    suspend fun save(alarm: Alarm): Long {
        val id = repository.save(alarm)
        val saved = alarm.copy(id = id)
        if (saved.enabled) scheduler.schedule(saved) else scheduler.cancel(id)
        return id
    }

    suspend fun delete(alarm: Alarm) {
        scheduler.cancel(alarm.id)
        repository.delete(alarm)
    }

    /**
     * La alarma [id] está sonando: programa su próxima vez, o la desactiva si
     * no va a volver a sonar. Devuelve la alarma, o null si ya no existe.
     */
    suspend fun onRinging(id: Long, now: ZonedDateTime = ZonedDateTime.now()): Alarm? {
        val alarm = repository.get(id) ?: return null
        val updated = alarm.afterRinging(now)
        if (updated != alarm) repository.save(updated)
        if (updated.enabled) scheduler.schedule(updated, now)
        return alarm
    }

    fun snooze(id: Long, minutes: Long) = scheduler.snooze(id, minutes)

    /**
     * Vuelve a programar todas las alarmas, tras reiniciar el móvil o cambiar la
     * hora o la zona horaria. Las alarmas que ya no pueden sonar (una alarma única
     * cuya hora pasó con el móvil apagado) se desactivan.
     */
    suspend fun rescheduleAll(now: ZonedDateTime = ZonedDateTime.now()) {
        for (alarm in repository.getAll()) {
            if (!alarm.enabled) {
                scheduler.cancel(alarm.id)
                continue
            }
            if (scheduler.schedule(alarm, now) == null) repository.save(alarm.copy(enabled = false))
        }
    }
}
