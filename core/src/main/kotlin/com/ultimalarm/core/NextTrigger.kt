package com.ultimalarm.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Día que se propone para una alarma única nueva: hoy si [time] todavía no ha
 * llegado, y mañana si ya ha pasado (o es justo ahora).
 */
fun defaultOnceDate(time: LocalTime, now: LocalDateTime): LocalDate {
    val today = now.toLocalDate()
    return if (normalize(time) > now.toLocalTime()) today else today.plusDays(1)
}

/**
 * Próximo momento, estrictamente posterior a [now], en que debe sonar [alarm],
 * o null si ya no volverá a sonar (alarma desactivada, o única o de fechas
 * concretas cuyas fechas ya han pasado).
 *
 * Si la hora cae en el salto de horario de verano (por ejemplo, las 2:30 del
 * día en que se pasa de las 2:00 a las 3:00), suena en el primer instante
 * válido después del salto.
 */
fun nextTrigger(alarm: Alarm, now: ZonedDateTime): ZonedDateTime? {
    if (!alarm.enabled) return null
    val zone = now.zone
    val time = normalize(alarm.time)
    val today = now.toLocalDate()

    fun at(date: LocalDate): ZonedDateTime = ZonedDateTime.of(date, time, zone)
    fun upcoming(date: LocalDate): ZonedDateTime? = at(date).takeIf { it.isAfter(now) }

    return when (val schedule = alarm.schedule) {
        is AlarmSchedule.Once -> upcoming(schedule.date)

        is AlarmSchedule.Weekly ->
            // Siete días cubren todos los días de la semana desde hoy; el octavo
            // cubre el caso de que hoy sea el único día marcado y la hora ya haya pasado.
            (0L..7L).asSequence()
                .map { today.plusDays(it) }
                .filter { it.dayOfWeek in schedule.days }
                .firstNotNullOfOrNull { upcoming(it) }

        is AlarmSchedule.SpecificDates ->
            schedule.dates
                .mapNotNull { date ->
                    when (date) {
                        is AlarmDate.Fixed -> upcoming(date.date)
                        is AlarmDate.Yearly -> nextYearlyOccurrence(date.monthDay, time, now, zone)
                    }
                }
                .minOrNull()
    }
}

/** Atajo para usar la zona horaria del sistema. */
fun nextTrigger(alarm: Alarm, now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime? =
    nextTrigger(alarm, now.atZone(zone))

private fun nextYearlyOccurrence(
    monthDay: MonthDay,
    time: LocalTime,
    now: ZonedDateTime,
    zone: ZoneId,
): ZonedDateTime? {
    // Un 29 de febrero puede tardar hasta 8 años en repetirse (por ejemplo, de 2096 a 2104).
    for (year in now.year..now.year + 8) {
        if (!monthDay.isValidYear(year)) continue
        val candidate = ZonedDateTime.of(monthDay.atYear(year), time, zone)
        if (candidate.isAfter(now)) return candidate
    }
    return null
}

/** Las alarmas suenan al principio del minuto. */
private fun normalize(time: LocalTime): LocalTime = time.withSecond(0).withNano(0)


/**
 * Cómo queda [this] después de sonar: una alarma única se desactiva y las de
 * repetición siguen activas para su próxima vez. Unas fechas concretas sin
 * más fechas futuras también se desactivan.
 */
fun Alarm.afterRinging(now: ZonedDateTime): Alarm =
    if (nextTrigger(this, now) == null) copy(enabled = false) else this

/**
 * Activa o desactiva la alarma. Al reactivar una alarma única cuyo día ya pasó,
 * se mueve al día por defecto (hoy o mañana, según la hora), como hace el reloj
 * de Android; si no, se activaría sin volver a sonar nunca.
 */
fun Alarm.withEnabled(enabled: Boolean, now: ZonedDateTime): Alarm {
    val updated = copy(enabled = enabled)
    if (!enabled || schedule !is AlarmSchedule.Once || nextTrigger(updated, now) != null) return updated
    return updated.copy(schedule = AlarmSchedule.Once(defaultOnceDate(time, now.toLocalDateTime())))
}
